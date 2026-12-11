package dev.PLACEHOLDER.app.media

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.upstream.BandwidthMeter
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.PLACEHOLDER.app.data.download.DownloadCoordinator
import dev.PLACEHOLDER.app.data.library.LocalLibrary
import dev.PLACEHOLDER.app.data.repository.MusicListeningStore
import dev.PLACEHOLDER.app.data.repository.isUnavailableContent
import dev.PLACEHOLDER.app.model.audioDownloadId
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import dev.PLACEHOLDER.app.data.repository.RecommendationFeedbackStore
import dev.PLACEHOLDER.app.data.repository.HistoryKind
import dev.PLACEHOLDER.app.data.repository.HistoryRecording
import dev.PLACEHOLDER.app.data.repository.VideoRepository
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.SelectedStream
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.VideoQuality
import java.io.File
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** State and commands belong to the service; activities only connect to that service's player. */
data class PlaybackQueueState(val videos: List<VideoItem> = emptyList(), val currentIndex: Int = -1, val music: Boolean = false, val playlist: Boolean = false)
data class PlaybackOptions(
    val repeat: PlaybackRepeat = PlaybackRepeat.OFF,
    val shuffle: Boolean = false,
    val autoplay: Boolean = true,
    val nextVideoCountdown: Boolean = true,
    val background: Boolean = true,
    val seekSeconds: Int = 10,
    val shortBreakMinutes: Int = 0,
    val sponsorBlock: Boolean = true,
    val skipIntroOutro: Boolean = false,
    val sleepDeadlineMs: Long? = null,
    val sleepAtEnd: Boolean = false,
    val playerShortcuts: Set<String> = setOf("captions"),
    val captionStyle: CaptionStyle = CaptionStyle(),
    val captionLanguage: String? = null,
    val preferredCaptionLanguage: String? = null,
    val audioLanguage: String? = null,
    val dataSaver: Boolean = false,
    val mobileQualityHeight: Int = 480,
    val prefetchOnMobile: Boolean = false,
)

@Singleton
class PlaybackQueue @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: VideoRepository,
    private val browse: dev.PLACEHOLDER.app.data.repository.BrowseRepository,
    private val library: LocalLibrary,
    private val downloads: DownloadCoordinator,
    private val sponsorBlock: SponsorBlockClient,
    private val recommendations: RecommendationFeedbackStore,
    private val recommendationEngine: dev.PLACEHOLDER.app.data.repository.RecommendationEngine,
    private val historyRecording: HistoryRecording,
    private val listening: MusicListeningStore,
    private val analytics: dev.PLACEHOLDER.app.data.repository.WatchAnalyticsStore,
    private val networkMonitor: PlaybackNetworkMonitor,
) {
    private val finished = MutableSharedFlow<VideoItem>(extraBufferCapacity = 16)
    val completedVideos = finished.asSharedFlow()
    private val skippedSponsors = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sponsorSkips = skippedSponsors.asSharedFlow()
    private val mutableQueue = MutableStateFlow(PlaybackQueueState())
    val queue = mutableQueue.asStateFlow()
    private val mutableOptions = MutableStateFlow(PlaybackOptions())
    val options = mutableOptions.asStateFlow()
    val network = networkMonitor.state
    val restrictPrefetch: Boolean get() = options.value.dataSaver && network.value.limitedData && !options.value.prefetchOnMobile
    private val mutableStatus = MutableStateFlow(PlaybackStatus())
    val status = mutableStatus.asStateFlow()
    private val mutableNextCountdown = MutableStateFlow<Int?>(null)
    val nextCountdown = mutableNextCountdown.asStateFlow()
    private val mutableNextPreview = MutableStateFlow<VideoItem?>(null)
    val nextPreview = mutableNextPreview.asStateFlow()
    private var nextCountdownAction: (() -> Unit)? = null
    private var nextCountdownJob: Job? = null
    private var nextCountdownGeneration = 0
    private val mutableRelated = MutableStateFlow(emptyList<VideoItem>())
    val relatedVideos = mutableRelated.asStateFlow()
    private var relatedRanking: Job? = null
    private var relatedPage: Job? = null
    private var relatedFeed: RelatedFeed? = null
    private val mutableRelatedStatus = MutableStateFlow(RelatedFeedStatus())
    val relatedStatus = mutableRelatedStatus.asStateFlow()

    fun loadMoreRelated() {
        val plan = currentPlan ?: return
        val feed = relatedFeed ?: return
        if (relatedRanking?.isActive == true || relatedPage?.isActive == true || !feed.hasMore || offlinePath != null) return
        mutableRelatedStatus.value = RelatedFeedStatus(loading = true)
        relatedPage = scope.launch {
            try {
                val fresh = kotlinx.coroutines.withTimeout(10_000) {
                    feed.next { url ->
                        try { browse.relatedVideos(url) }
                        catch (cancelled: CancellationException) { throw cancelled }
                        catch (error: Exception) { if (error.isUnavailableContent()) emptyList() else throw error }
                    }
                }
                val ranked = recommendationEngine.rank(fresh, anchor = plan.video.copy(isLive = plan.isLive))
                if (relatedFeed !== feed) return@launch
                mutableRelated.value = (mutableRelated.value + ranked).distinctBy { it.id }
                currentPlan = currentPlan?.copy(relatedVideos = mutableRelated.value)
                mutableRelatedStatus.value = RelatedFeedStatus(hasMore = feed.hasMore)
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                if (relatedFeed === feed) mutableRelatedStatus.value = RelatedFeedStatus(failed = true)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                if (relatedFeed === feed) mutableRelatedStatus.value = RelatedFeedStatus(failed = true)
            }
        }
    }
    var currentPlan: PlaybackPlan? = null
        private set
    private var player: Player? = null
    private val mutableCaptionPlayer = MutableStateFlow<Player?>(null)
    val captionPlayer = mutableCaptionPlayer.asStateFlow()
    private var bandwidthMeter: BandwidthMeter? = null
    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val storageScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val storageMutex = Mutex()
    private var persistedVideos: List<VideoItem>? = null
    private var persistedMusic: Boolean? = null
    private var lastRecordedMusic: String? = null
    private var musicWarm: Pair<String, Deferred<PlaybackPlan?>>? = null
    private var persistedIndex = -2
    private var persistedPosition = -1L
    private var persistedProgress: Pair<String, Long>? = null
    private var resolving: Job? = null
    private var resolvingVideoId: String? = null
    private var sponsorLookup: Job? = null
    private var revision = 0
    private var optionsRevision = 0
    private var restoredVideoId: String? = null
    private var inBackground = false
    private var pipDismissed = false
    internal val holdsDismissedPip: Boolean get() = pipDismissed && currentPlan != null
    private var offlinePath: String? = null
    private var segments = emptyList<SponsorSegment>()
    private var skipPolicy = SponsorSkipPolicy()
    private val shuffleVisited = mutableSetOf<String>()
    private val ready = CompletableDeferred<Unit>()
    private var restoredPosition = 0L
    private var lastPosition = 0L

    @Volatile private var deviceProfile: DevicePlaybackProfile? = null
    @Volatile private var automaticQuality = VideoQuality.P720
    private val startupQuality: VideoQuality
        get() = dataSaverQuality(startupPlaybackQuality(automaticQuality), options.value.dataSaver, network.value.limitedData, options.value.mobileQualityHeight)
    private var adaptiveFailed = false
    private var startupFallback: Job? = null
    private var sourceStartedAt = 0L
    private var firstFrameMs: Long? = null
    private var playingShortsFeed = false
    private var recoveringLiveWindow = false
    private var networkRecovery: Job? = null
    private var networkAttempts = 0
    private var sourceRefreshAttempts = 0
    private var sourceRevision = 0

    private val listener = object : Player.Listener {
        override fun onTracksChanged(tracks: Tracks) {
            val heights = tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }
                .flatMap { group ->
                    (0 until group.length).filter { group.isTrackSupported(it) }.map { index ->
                        val format = group.getTrackFormat(index)
                        currentPlan.qualityForDimensions(format.width, format.height)
                    }
                }.filter { it > 0 }.toSet()
            mutableStatus.value = status.value.copy(availableVideoHeights = heights)
            val active = player ?: return
            if (!active.usesAdaptiveStream() || active.hasFixedDashQuality()) return
            val quality = status.value.quality
            if (quality == VideoQuality.AUTO) return
            tracks.videoOverride(quality.maxHeight)?.let { override ->
                val parameters = active.trackSelectionParameters
                val updated = parameters.buildUpon().setOverrideForType(override).build()
                if (parameters != updated) active.trackSelectionParameters = updated
            }
        }

        override fun onRenderedFirstFrame() {
            recoveringLiveWindow = false
            startupFallback?.cancel()
            if (sourceStartedAt != 0L) {
                val elapsed = SystemClock.elapsedRealtime() - sourceStartedAt
                firstFrameMs = elapsed
                Log.d("WiTubePlayback", "First frame in ${elapsed}ms")
                sourceStartedAt = 0L
            }
            mutableStatus.value = mutableStatus.value.copy(hasVideoFrame = true)
        }

        override fun onPlayerError(error: PlaybackException) {
            val active = player ?: return
            // The previous item can still emit errors while the next queue entry resolves.
            if (resolvingVideoId != null) return
            Log.w("WiTubePlayback", "Playback error: ${error.errorCodeName}")
            scope.launch(Dispatchers.Main.immediate) {
                if (player !== active || active.playerError !== error) return@launch
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW &&
                    currentPlan?.isLive == true && !recoveringLiveWindow
                ) {
                    recoveringLiveWindow = true
                    active.seekToDefaultPosition()
                    active.prepare()
                    if (active.playerError == null) mutableStatus.value = status.value.copy(error = null)
                } else {
                    if (recoverPlayback(active, error)) return@launch
                    if (!fallbackToDirect(active)) reportError(playbackFailureMessage(error))
                }
            }
        }

        override fun onEvents(player: Player, events: Player.Events) {
            updateStatus(player)
            if ((player.playbackState != Player.STATE_ENDED || !player.playWhenReady) && mutableNextCountdown.value != null) cancelNextCountdown()
            if (player.isPlaying) {
                val video = status.value.video
                if (queue.value.music && video != null && currentPlan?.video?.id == video.id && video.id != lastRecordedMusic) {
                    lastRecordedMusic = video.id
                    storageScope.launch {
                        try { if (!historyRecording.incognito.value) listening.record(video) }
                        catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) { Log.w("WiTubePlayback", "Music history could not be saved") }
                    }
                }
            }
            if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) &&
                player.playbackState == Player.STATE_ENDED
            ) {
                saveSnapshot()
                status.value.video?.takeIf { shouldCleanCompletedWatchLater(it.isLive, playingShortsFeed, historyRecording.incognito.value) }?.let { video ->
                    finished.tryEmit(video)
                    storageScope.launch {
                        try { library.removeCompletedWatchLater(video.id) }
                        catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) { Log.w("WiTubePlayback", "Watch Later cleanup could not be saved") }
                    }
                }
                when (playbackEndAction(options.value.sleepAtEnd, playingShortsFeed)) {
                    PlaybackEndAction.STOP -> { changeOptions(options.value.copy(sleepAtEnd = false)); player.pause() }
                    PlaybackEndAction.SHORT -> { player.seekTo(0); player.play() }
                    PlaybackEndAction.NEXT -> scheduleNextVideo()
                }
            }
        }
    }

    init {
        storageScope.launch {
            val profile = readDevicePlaybackProfile(context)
            deviceProfile = profile
            automaticQuality = profile.automaticQuality
        }
        val initialRevision = revision
        val initialOptionsRevision = optionsRevision
        storageScope.launch {
            try {
                val restored = withContext(Dispatchers.IO) { library.loadQueue() }
                persistedVideos = restored.videos
                persistedIndex = restored.index
                persistedPosition = restored.positionMs
                val prefs =
                    withContext(Dispatchers.IO) {
                        context.getSharedPreferences("playback-options", Context.MODE_PRIVATE).also { values ->
                            if (!values.getBoolean("autoplayDefaultEnabled", false)) values.edit()
                                .putBoolean("autoplay", autoplayAfterUpgrade(false, if (values.contains("autoplay")) values.getBoolean("autoplay", true) else null))
                                .putBoolean("nextVideoCountdown", true).putBoolean("autoplayDefaultEnabled", true).apply()
                        }
                    }
                withContext(Dispatchers.Main.immediate) {
                    if (revision == initialRevision && mutableQueue.value.videos.isEmpty()) {
                        mutableQueue.value =
                            PlaybackQueueState(
                                restored.videos.distinctBy {
                                    it.id
                                },
                                restored.index.coerceIn(-1, restored.videos.lastIndex), prefs.getBoolean("musicQueue", false), prefs.getBoolean("playlistQueue", false),
                            )
                        restoredPosition = restored.positionMs
                        lastPosition = restored.positionMs
                        restoredVideoId = restored.videos.getOrNull(restored.index)?.id
                    }
                    if (optionsRevision ==
                        initialOptionsRevision
                    ) {
                        mutableOptions.value = mutableOptions.value.copy(
                            repeat = PlaybackRepeat.entries.getOrElse(prefs.getInt("repeat", 0)) {
                                PlaybackRepeat.OFF
                            },
                            shuffle = prefs.getBoolean("shuffle", false),
                            autoplay = prefs.getBoolean("autoplay", true),
                            nextVideoCountdown = prefs.getBoolean("nextVideoCountdown", true),
                            background = prefs.getBoolean("background", true),
                            playerShortcuts = validPlayerShortcuts(prefs.getStringSet("playerShortcuts", setOf("captions")) ?: setOf("captions")),
                            seekSeconds = validSeekSeconds(prefs.getInt("seekSeconds", 10)),
                            shortBreakMinutes = prefs.getInt("shortBreakMinutes", 0).takeIf { it in listOf(0, 15, 30, 60) } ?: 0,
                            sponsorBlock = prefs.getBoolean("sponsor", true),
                            skipIntroOutro = prefs.getBoolean("skipIntroOutro", false),
                            audioLanguage = prefs.getString("audio", null),
                            dataSaver = prefs.getBoolean("dataSaver", false),
                            mobileQualityHeight = prefs.getInt("mobileQualityHeight", 480).takeIf { it in listOf(360,480,720) } ?: 480,
                            prefetchOnMobile = prefs.getBoolean("prefetchOnMobile", false),
                            captionLanguage = prefs.getString("caption", null),
                            preferredCaptionLanguage = prefs.getString("preferredCaption", prefs.getString("caption", null)),
                            captionStyle = CaptionStyle(
                                prefs.getString("captionFont", "sans") ?: "sans",
                                prefs.getInt("captionSize", 18),
                                prefs.getLong("captionTextColor", 0xFFFFFFFF),
                                prefs.getLong("captionBackgroundColor", 0xFF000000),
                                prefs.getFloat("captionOpacity", 0.6f),
                                bold = prefs.getBoolean("captionBold", false),
                                italic = prefs.getBoolean("captionItalic", false),
                                edge = prefs.getString("captionEdge", "outline") ?: "outline",
                                textOpacity = prefs.getFloat("captionTextOpacity", 1f),
                            ).validated(),
                        )
                    }
                }
            } catch (_: Exception) {
                // A corrupt local queue must not prevent starting fresh playback.
            } finally {
                ready.complete(Unit)
            }
        }
    }

    suspend fun awaitRestored() = ready.await()

    fun attach(value: Player, bandwidth: BandwidthMeter) {
        musicWarm?.second?.cancel(); musicWarm = null
        player = value
        mutableCaptionPlayer.value = value
        bandwidthMeter = bandwidth
        scope.cancel()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        value.addListener(listener)
        scope.launch {
            var lastCeiling: Int? = null
            kotlinx.coroutines.flow.combine(network, options) { connection, settings ->
                Triple(settings.dataSaver && connection.limitedData && connection.online, settings.mobileQualityHeight, settings.prefetchOnMobile)
            }.distinctUntilChanged().collect { policy ->
                if (restrictPrefetch) { musicWarm?.second?.cancel(); musicWarm = null }
                if (network.value.online) {
                    val ceiling = if (policy.first) policy.second else 1080
                    val changed = lastCeiling != null && lastCeiling != ceiling
                    lastCeiling = ceiling
                    if (changed && value.mediaItemCount > 0 && value.playerError == null && !inBackground && !queue.value.music && status.value.quality == VideoQuality.AUTO && !status.value.offline) changeQuality(VideoQuality.AUTO)
                }
            }
        }
        scope.launch {
            var ticks = 0
            var analyticsTick = SystemClock.elapsedRealtime()
            while (true) {
                val active = player ?: break
                val config = options.value
                val now = SystemClock.elapsedRealtime()
                val elapsed = (now - analyticsTick).coerceIn(0, 2_000)
                analyticsTick = now
                val watched = status.value.video
                if (!active.isPlaying || historyRecording.incognito.value || watched?.id != analyticsVideo?.id) flushAnalytics()
                if (active.isPlaying && !historyRecording.incognito.value && watched != null) {
                    analyticsVideo = watched
                    analyticsMillis += elapsed
                    if (analyticsMillis >= 5_000) flushAnalytics()
                }
                if (active.isPlaying && active.totalBufferedDuration >= 8_000) networkAttempts = 0
                if (active.isPlaying && active.totalBufferedDuration >= 8_000 && musicWarm == null &&
                    (queue.value.music || active.duration - active.currentPosition in 1..30_000)) warmNextMedia()
                val deadline = options.value.sleepDeadlineMs
                if (deadline != null && System.currentTimeMillis() >= deadline) {
                    active.pause()
                    setSleepTimer(null)
                }
                if (active.isPlaying && options.value.sponsorBlock && !status.value.offline &&
                    currentPlan?.isLive != true
                ) {
                    skipPolicy.skipAt(active.currentPosition, segments)?.let { segment ->
                        val exo = active as? ExoPlayer
                        val previousSeek = exo?.seekParameters
                        exo?.setSeekParameters(sponsorSeekParameters)
                        try {
                            active.seekTo(segment.endMs)
                        } finally {
                            if (previousSeek != null) exo?.setSeekParameters(previousSeek)
                        }
                        mutableStatus.value = mutableStatus.value.copy(canUndoSponsorSkip = true)
                        skippedSponsors.tryEmit(Unit)
                    }
                }
                val interval = 500
                ticks += interval
                if (ticks >= 5_000) {
                    saveSnapshot()
                    ticks = 0
                }
                delay(interval.toLong())
            }
        }
    }

    private fun recoverPlayback(active: Player, error: PlaybackException): Boolean {
        if (offlinePath != null || currentPlan == null || networkRecovery?.isActive == true) return false
        val http = generateSequence(error.cause) { it.cause }
            .filterIsInstance<androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException>()
            .firstOrNull()?.responseCode
        val refresh = http in setOf(403, 410) && sourceRefreshAttempts < 1
        val wait = if (refresh) 0L else playbackRetryDelay(error.errorCode, http, networkAttempts, handover = !networkMonitor.hasInternetNow()) ?: return false
        if (refresh) sourceRefreshAttempts++ else networkAttempts++
        val plan = currentPlan ?: return false
        val request = revision
        val source = sourceRevision
        val position = active.currentPosition.coerceAtLeast(0)
        mutableStatus.value = status.value.copy(error = null, buffering = true)
        networkRecovery = scope.launch {
            try {
                delay(wait)
                if (player !== active || request != revision || source != sourceRevision || currentPlan?.video?.id != plan.video.id) return@launch
                if (refresh) {
                    val updated = kotlinx.coroutines.withTimeout(20_000) { repository.resolve(plan.video.url) }
                    if (player !== active || request != revision || source != sourceRevision) return@launch
                    currentPlan = updated
                    adaptiveFailed = false
                    render(updated, status.value.quality, if (updated.isLive) C.TIME_UNSET else position, active.playWhenReady)
                } else {
                    active.prepare()
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                if (request == revision && player === active) reportError("Video bağlantısı yenilenemedi. Yeniden deneyebilirsin.")
            }
        }
        return true
    }

    private fun fallbackToDirect(active: Player): Boolean {
        val directHeights = currentPlan?.availableHeights.orEmpty()
        val quality = status.value.quality
        if (adaptiveFailed || resolvingVideoId != null || inBackground ||
            !active.usesAdaptiveStream() || currentPlan?.isLive != false ||
            directHeights.isEmpty() ||
            (quality != VideoQuality.AUTO && quality.maxHeight !in directHeights)
        ) {
            return false
        }
        adaptiveFailed = true
        Log.d("WiTubePlayback", "Adaptive source unavailable, switching to direct playback")
        return rebuildCurrent()
    }

    private fun Player.usesAdaptiveStream(): Boolean =
        when (currentMediaItem?.localConfiguration?.mimeType) {
            "application/x-mpegURL", "application/dash+xml" -> true
            else -> false
        }

    private fun Player.hasFixedDashQuality(): Boolean =
        (currentMediaItem?.localConfiguration?.tag as? LocalDash)?.fixedHeight != null

    fun detach() {
        cancelNextCountdown()
        saveSnapshot()
        player?.removeListener(listener)
        mutableCaptionPlayer.value = null
        player = null
        bandwidthMeter = null
        scope.cancel()
        mutableStatus.value = mutableStatus.value.copy(
            playing = false,
            buffering = false,
            hasVideoFrame = false,
            hasVideoTrack = false,
        )
    }

    suspend fun playPlan(
        plan: PlaybackPlan,
        quality: VideoQuality,
        positionMs: Long,
        playWhenReady: Boolean,
        fromShorts: Boolean = false,
    ) {
        saveSnapshot()
        resolving?.cancel()
        revision++
        playingShortsFeed = fromShorts
        mutableQueue.value = mutableQueue.value.openPlan(plan.video)
        offlinePath = null
        beginPlan(plan, quality, positionMs, playWhenReady)
        saveSnapshot()
    }

    private fun beginPlan(
        plan: PlaybackPlan,
        quality: VideoQuality,
        positionMs: Long,
        playWhenReady: Boolean,
    ) {
        cancelNextCountdown()
        networkRecovery?.cancel(); networkRecovery = null
        networkAttempts = 0; sourceRefreshAttempts = 0
        adaptiveFailed = false
        recoveringLiveWindow = false
        val changed = currentPlan?.video?.id != plan.video.id
        currentPlan = if (changed) plan else plan.copy(relatedVideos = mutableRelated.value)
        if (changed) {
            relatedRanking?.cancel()
            relatedPage?.cancel()
            relatedFeed = null
            mutableRelatedStatus.value = RelatedFeedStatus(loading = true)
            mutableRelated.value = emptyList()
            relatedRanking = scope.launch {
                val ranked = recommendationEngine.rank(plan.relatedVideos.filter { plan.isLive || !it.isLive }, anchor = plan.video.copy(isLive = plan.isLive))
                if (currentPlan?.video?.id == plan.video.id) {
                    currentPlan = currentPlan?.copy(relatedVideos = ranked)
                    mutableRelated.value = ranked
                    relatedFeed = RelatedFeed(plan.video, ranked, plan.isLive)
                    mutableRelatedStatus.value = RelatedFeedStatus()
                }
            }
            changeOptions(options.value.copy(sleepAtEnd = false))
            segments = emptyList()
            skipPolicy = SponsorSkipPolicy()
            shuffleVisited.add(plan.video.id)
            reloadSponsorSegments()
        }
        render(plan, quality, if (plan.isLive) C.TIME_UNSET else positionMs, playWhenReady)
    }

    private fun render(
        sourcePlan: PlaybackPlan,
        requestedQuality: VideoQuality,
        positionMs: Long,
        playWhenReady: Boolean,
        preferDirect: Boolean = false,
    ) {
        val active = player ?: return
        val plan = sourcePlan.copy(videoTracks = sourcePlan.videoTracks.filter {
            it.qualityHeight <= 1080
        })
        val quality = if (requestedQuality != VideoQuality.AUTO && offlinePath == null && !plan.isLive &&
            sourcePlan.videoTracks.isNotEmpty() && plan.videoTracks.none { it.qualityHeight == requestedQuality.maxHeight }) VideoQuality.AUTO else releasedPlaybackQuality(requestedQuality)
        sourceRevision++
        startupFallback?.cancel()
        resolvingVideoId = null
        val deviceLanguage = runCatching { android.content.res.Resources.getSystem().configuration.locales[0] }
            .getOrNull()?.toLanguageTag() ?: Locale.getDefault().toLanguageTag()
        val audioLanguage = options.value.audioLanguage ?: plan.deviceAudioLanguage(deviceLanguage)
        val automatic = quality == VideoQuality.AUTO
        val fastShort = automatic && plan.video.isShort && !plan.isLive
        val effectiveQuality = when {
            fastShort -> dataSaverQuality(VideoQuality.P480, options.value.dataSaver, network.value.limitedData, options.value.mobileQualityHeight)
            automatic -> startupQuality
            else -> quality
        }
        val localDash = if (offlinePath == null && !fastShort &&
            !adaptiveFailed && !preferDirect && !inBackground && !queue.value.music
        ) {
            plan.localDash(audioLanguage, effectiveQuality.maxHeight.takeUnless { automatic })
        } else {
            null
        }
        val adaptive = if (automatic && !fastShort && !adaptiveFailed && !queue.value.music &&
            audioLanguage == null
        ) {
            plan.adaptiveStream()
        } else {
            null
        }
        val audio = plan.preferredAudio(audioLanguage)
        var selected = if (offlinePath == null && !(queue.value.music && audio != null)) {
            if (fastShort) plan.copy(videoTracks = plan.videoTracks.filter { it.qualityHeight <= effectiveQuality.maxHeight }.ifEmpty { plan.videoTracks }).selectShort(audioLanguage)
            else localDash?.let { SelectedStream(it.baseUrl, "application/dash+xml") }
                ?: adaptive ?: plan.select(if (automatic) directAutomaticQuality(plan, startupQuality, bandwidthMeter?.bitrateEstimate) else effectiveQuality, preferCombined = automatic)
        } else {
            null
        }
        if (!queue.value.music && !plan.isLive && !fastShort && localDash == null && audioLanguage != null && audio != null && offlinePath == null) {
            val alternatives = plan.videoTracks.filter {
                it.videoOnly &&
                    Uri.parse(it.url).scheme == "https"
            }
            val video =
                if (automatic) {
                    alternatives.filter { it.qualityHeight <= effectiveQuality.maxHeight }
                        .maxByOrNull { it.qualityHeight }
                        ?: alternatives.minByOrNull { it.qualityHeight }
                } else {
                    alternatives.firstOrNull { it.qualityHeight == effectiveQuality.maxHeight }
                }
            if (video !=
                null
            ) {
                selected =
                    SelectedStream(
                        video.url,
                        video.mimeType,
                        audio.url,
                        video.qualityHeight,
                    )
            }
        }
        val audioFile = offlinePath?.endsWith(".mp3", ignoreCase = true) == true
        val audioOnly = audioOnlyPlayback(queue.value.music, inBackground, options.value.background,
            audio != null && offlinePath == null, audioFile)
        val adaptiveSelected = !audioOnly &&
            selected?.mimeType in setOf("application/x-mpegURL", "application/dash+xml")
        val maxHeight = if (automatic && adaptiveSelected) {
            startupQuality.maxHeight
        } else {
            effectiveQuality.maxHeight
        }
        val portrait = plan.video.isShort || plan.videoTracks.any { it.width in 1 until it.height }
        val extras = Bundle().apply {
            putBoolean("short_cache", fastShort && !adaptiveSelected && !audioOnly && !historyRecording.incognito.value)
            if (!audioOnly &&
                selected?.audioUrl != null
            ) {
                putString("audio_url", if (fastShort) selected.audioUrl else audio?.url ?: selected.audioUrl)
            }
        }
        val metadata = MediaMetadata.Builder().setTitle(
            plan.video.title,
        ).setArtist(plan.video.channel)
            .setArtworkUri(plan.video.thumbnailUrl?.let(Uri::parse)).setExtras(extras).build()
        val uri =
            offlinePath?.let { Uri.fromFile(File(it)) }
                ?: Uri.parse(if (audioOnly) audio!!.url else selected!!.url)
        val item = MediaItem.Builder().setMediaId(plan.video.id).setUri(uri)
            .setTag(localDash.takeUnless { audioOnly })
            .setMimeType(
                if (offlinePath !=
                    null
                ) {
                    if (audioFile) "audio/mpeg" else "video/mp4"
                } else if (audioOnly) {
                    audio!!.mimeType
                } else {
                    selected!!.mimeType
                },
            )
            .setMediaMetadata(metadata)
            .setSubtitleConfigurations(
                preferredCaptionTracks(plan.subtitles.filter {
                    Uri.parse(it.url).scheme == if (offlinePath == null) "https" else "file"
                }).map {
                    MediaItem.SubtitleConfiguration.Builder(
                        Uri.parse(it.url),
                    ).setId(if (it.autoGenerated) "wetube:caption:auto:${it.language}" else "wetube:caption:manual:${it.language}")
                        .setMimeType(it.mimeType).setLanguage(it.language).setLabel(it.label).build()
                },
            ).build()
        val previous = mutableStatus.value
        mutableStatus.value = previous.copy(
            video = plan.video, buffering = true, error = null, quality = quality,
            hasVideoFrame = false, hasVideoTrack = false, availableVideoHeights = emptySet(),
            height = 0, audioOnly = audioOnly, offline = offlinePath != null,
            canUndoSponsorSkip = if (previous.video?.id ==
                plan.video.id
            ) {
                previous.canUndoSponsorSkip
            } else {
                false
            },
            captionText = "",
        )
        val qualitySize = plan.sizeForQuality(maxHeight, portrait)
        val caption = resolvedCaption(plan.subtitles, options.value.captionLanguage, Locale.getDefault().toLanguageTag())
        active.trackSelectionParameters = active.trackSelectionParameters.buildUpon()
            .setPreferredAudioLanguage(audioLanguage ?: deviceLanguage)
            .setPreferredTextLanguage(caption)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, caption == null)
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, queue.value.music || (inBackground && !audioOnly))
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            .setMinVideoSize(if (!automatic && adaptiveSelected) qualitySize.minWidth else 0,
                if (!automatic && adaptiveSelected) qualitySize.minHeight else 0)
            .setMaxVideoSize(qualitySize.maxWidth, qualitySize.maxHeight).build()
        lastPosition = positionMs.coerceAtLeast(0)
        sourceStartedAt = SystemClock.elapsedRealtime()
        firstFrameMs = null
        val source = if (localDash != null) "local DASH" else item.localConfiguration?.mimeType
        Log.d("WiTubePlayback", "Preparing $source")
        active.setMediaItem(item, if (positionMs == C.TIME_UNSET) C.TIME_UNSET else lastPosition)
        active.prepare()
        active.setPlaybackSpeed(previous.speed)
        active.volume = 1f
        active.playWhenReady = playWhenReady && !pipDismissed
        if (adaptiveSelected && localDash?.fixedHeight == null && !plan.isLive && playWhenReady &&
            plan.availableHeights.isNotEmpty()
        ) {
            startupFallback = scope.launch {
                delay(5_000)
                if (active.playWhenReady && active.playbackState == Player.STATE_BUFFERING &&
                    !status.value.hasVideoFrame
                ) {
                    fallbackToDirect(active)
                }
            }
        }
    }

    fun enqueue(video: VideoItem) {
        if (queue.value.videos.any { it.id == video.id } || queue.value.videos.size >= 200) return
        mutableQueue.value = queue.value.copy(videos = queue.value.videos + video, playlist = true)
        saveSnapshot()
    }

    fun replaceQueue(videos: List<VideoItem>, startIndex: Int = 0, music: Boolean = false, shuffle: Boolean = false) {
        saveSnapshot()
        revision++
        resolving?.cancel()
        shuffleVisited.clear()
        musicWarm?.second?.cancel(); musicWarm = null
        lastRecordedMusic = null
        setShuffle(shuffle)
        val entries = videos.distinctBy { it.id }.take(200)
        val selected = entries.indexOfFirst { it.id == videos.getOrNull(startIndex)?.id }.coerceAtLeast(0)
        mutableQueue.value = PlaybackQueueState(entries, if (entries.isEmpty()) -1 else selected, music, playlist = true)
        if (entries.isEmpty()) stop(clearQueue = true) else selectQueue(selected, startPosition = 0)
    }

    fun selectQueue(index: Int, startPosition: Long? = 0L) {
        cancelNextCountdown()
        val video = queue.value.videos.getOrNull(index) ?: return
        if (startPosition != null) { restoredPosition = 0; restoredVideoId = null }
        playingShortsFeed = false
        saveSnapshot()
        val request = ++revision
        resolving?.cancel()
        val warmed = musicWarm?.takeIf { it.first == video.id && !it.second.isCancelled }?.second
        if (warmed == null) musicWarm?.second?.cancel()
        musicWarm = null
        resolvingVideoId = video.id
        mutableQueue.value = queue.value.copy(currentIndex = index)
        player?.pause()
        mutableStatus.value = status.value.copy(video = video, buffering = true, error = null,
            hasVideoFrame = false, hasVideoTrack = false, captionText = "", canUndoSponsorSkip = false)
        resolving = scope.launch {
            try {
                val saved =
                    startPosition ?: withContext(Dispatchers.IO) { library.progress(video.id) }
                val local =
                    withContext(Dispatchers.IO) {
                        ((if (queue.value.music) downloads.offlinePath(audioDownloadId(video.id)) else null)
                            ?: downloads.offlinePath(video.id, videoOnly = true))?.let {
                            OfflineFiles.resolve(File(context.filesDir, "downloads"), it)
                        }
                    }
                val plan = if (local !=
                    null
                ) {
                    PlaybackPlan(video, emptyList(), emptyList(), subtitles = downloads.offlineCaptions(local))
                } else {
                    warmed?.await() ?: repository.resolveForPlayback(video.url)
                }
                if (request != revision) return@launch
                offlinePath = local?.path
                beginPlan(
                    plan,
                    status.value.quality,
                    queueTrackPosition(startPosition, saved,
                        restoredPosition.takeIf { restoredVideoId == video.id }).also {
                            if (startPosition == null && restoredVideoId == video.id) {
                                restoredPosition = 0; restoredVideoId = null
                            }
                        },
                    true,
                )
                repository.markWatched(plan.video)
                saveSnapshot()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (request == revision) {
                    resolvingVideoId = null
                    player?.stop()
                    player?.clearMediaItems()
                    currentPlan = null
                    offlinePath = null
                    lastPosition = 0
                    mutableStatus.value = PlaybackStatus(
                        video = video,
                        error = "Sıradaki video açılamadı. Yeniden deneyin.",
                        quality = status.value.quality,
                        speed = status.value.speed,
                    )
                    saveSnapshot()
                }
            } finally { warmed?.cancel() }
        }
    }

    private fun warmNextMedia() {
        if (restrictPrefetch) return
        val current = queue.value
        if (!shouldWarmNextMedia(current.music, current.playlist, options.value.autoplay, options.value.shuffle,
            playingShortsFeed, currentPlan?.isLive == true, status.value.offline)) return
        val video = current.videos.getOrNull(current.currentIndex + 1)
            ?: currentPlan?.relatedVideos?.let { nextRelatedVideo(it, current.videos, recommendations.hidden.value) } ?: return
        musicWarm = video.id to scope.async(Dispatchers.IO) {
            try { repository.resolveBackground(video.url) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { if (error.isUnavailableContent()) throw error else null }
        }
    }
    fun enterShortsPlayback() { playingShortsFeed = true }

    fun next(automatic: Boolean = false) {
        cancelNextCountdown()
        val queue = queue.value
        val config = options.value
        if (queue.videos.isEmpty() ||
            (automatic && !config.autoplay && !queue.music && !queue.playlist && config.repeat == PlaybackRepeat.OFF)
        ) {
            return
        }
        val rawTarget = if (config.shuffle && !(automatic && config.repeat == PlaybackRepeat.ONE)) {
            val candidates = queue.videos.indices.filter {
                it != queue.currentIndex &&
                    queue.videos[it].id !in shuffleVisited
            }
            if (candidates.isEmpty()) {
                if (config.repeat == PlaybackRepeat.ALL) {
                    shuffleVisited.clear()
                    queue.videos.indices.filter { it != queue.currentIndex }.randomOrNull()
                        ?: queue.currentIndex
                } else null
            } else {
                candidates.random()
            }
        } else {
            nextQueueIndex(
                queue.videos.size,
                queue.currentIndex,
                config.repeat,
                automatic,
                queueAutoplay(config.autoplay, queue.music),
                playlist = queue.playlist,
            )
        }
        val target = rawTarget?.takeUnless { automatic && !queue.playlist && currentPlan?.isLive != true && queue.videos[it].isLive }
        if (target == null) {
            if (!queue.playlist && (!automatic || queueAutoplay(config.autoplay, queue.music))) continueWithRelatedVideo(automatic)
            return
        }
        if (target == queue.currentIndex && currentPlan != null) {
            player?.seekTo(0)
            player?.play()
        } else {
            selectQueue(target, startPosition = 0)
        }
    }

    private fun continueWithRelatedVideo(automatic: Boolean) {
        val plan = currentPlan ?: return
        if (plan.isLive || plan.video.isShort || offlinePath != null || plan.relatedVideos.isEmpty()) return
        val request = revision
        val originalQueue = queue.value
        scope.launch {
            val hidden = recommendations.current()
            val active = player ?: return@launch
            val queue = queue.value
            if (request != revision || resolvingVideoId != null ||
                !canContinueRelatedPlayback(automatic, queueAutoplay(options.value.autoplay, queue.music), options.value.repeat,
                    active.playWhenReady, active.playbackState == Player.STATE_ENDED) || (queue.videos.size >= 200 && !queue.music)
            ) return@launch
            if (queue != originalQueue) {
                next(automatic = automatic)
                return@launch
            }
            val selected = nextRelatedVideo(plan.relatedVideos, queue.videos, hidden) ?: return@launch
            val entries = queue.videos.takeLast(199) + selected
            mutableQueue.value = queue.copy(videos = entries)
            selectQueue(entries.lastIndex, startPosition = 0)
        }
    }

    fun previous() {
        cancelNextCountdown()
        if ((player?.currentPosition ?: 0) > 3_000) {
            player?.seekTo(0)
            return
        }
        val target = queue.value.currentIndex - 1
        if (target >=
            0
        ) {
            selectQueue(target)
        } else if (options.value.repeat ==
            PlaybackRepeat.ALL
        ) {
            selectQueue(queue.value.videos.lastIndex)
        }
    }

    fun remove(index: Int) {
        val previous = queue.value
        val order = QueueOrder(previous.videos.map { it.id }, previous.currentIndex).remove(index)
        if (order.ids.size == previous.videos.size) return
        mutableQueue.value =
            PlaybackQueueState(
                order.ids.map { id ->
                    previous.videos.first { it.id == id }
                },
                order.currentIndex, previous.music, previous.playlist,
            )
        if (index == previous.currentIndex) {
            if (order.currentIndex >=
                0
            ) {
                selectQueue(order.currentIndex)
            } else {
                stop(clearQueue = true)
            }
        }
        saveSnapshot()
    }

    fun move(from: Int, to: Int) {
        val previous = queue.value
        val order = QueueOrder(previous.videos.map { it.id }, previous.currentIndex).move(from, to)
        mutableQueue.value =
            PlaybackQueueState(
                order.ids.map { id ->
                    previous.videos.first { it.id == id }
                },
                order.currentIndex, previous.music, previous.playlist,
            )
        saveSnapshot()
    }

    fun setRepeat(value: PlaybackRepeat) = changeOptions(options.value.copy(repeat = value))
    fun setShuffle(value: Boolean) {
        shuffleVisited.clear()
        status.value.video?.let { shuffleVisited.add(it.id) }
        changeOptions(options.value.copy(shuffle = value))
    }
    fun setAutoplay(value: Boolean) {
        if (!value) cancelNextCountdown()
        changeOptions(options.value.copy(autoplay = value))
    }
    fun setNextVideoCountdown(value: Boolean) {
        val pending = mutableNextCountdown.value != null
        changeOptions(options.value.copy(nextVideoCountdown = value))
        if (!value && pending) { cancelNextCountdown(); next(automatic = true) }
    }
    fun cancelNextCountdown() {
        nextCountdownGeneration++
        nextCountdownJob?.cancel()
        nextCountdownJob = null
        mutableNextCountdown.value = null
        mutableNextPreview.value = null
        nextCountdownAction = null
    }
    fun playNextNow() {
        val action = nextCountdownAction
        cancelNextCountdown()
        action?.invoke()
    }

    private fun scheduleNextVideo() {
        cancelNextCountdown()
        val state = queue.value
        val config = options.value
        if (!config.nextVideoCountdown || state.music || config.repeat == PlaybackRepeat.ONE || currentPlan?.isLive == true) {
            next(automatic = true)
            return
        }
        val rawIndex = if (config.shuffle) state.videos.indices.filter {
            it != state.currentIndex && (state.videos[it].id !in shuffleVisited || config.repeat == PlaybackRepeat.ALL)
        }.randomOrNull() else nextQueueIndex(state.videos.size, state.currentIndex, config.repeat, true,
            config.autoplay, state.playlist)
        val targetIndex = rawIndex?.takeUnless { !state.playlist && currentPlan?.isLive != true && state.videos[it].isLive }
        val related = if (!state.playlist && config.autoplay && offlinePath == null)
            nextRelatedVideo(currentPlan?.relatedVideos.orEmpty(), state.videos, recommendations.hidden.value) else null
        val target = targetIndex?.let(state.videos::get) ?: related ?: return
        if ((!config.autoplay && !state.playlist && config.repeat == PlaybackRepeat.OFF) ||
            (!state.playlist && currentPlan?.isLive != true && target.isLive)) return
        val action: () -> Unit = {
            if (queue.value == state) {
                if (targetIndex != null) selectQueue(targetIndex, startPosition = 0)
                else if (state.videos.size < 200) {
                    mutableQueue.value = state.copy(videos = state.videos + target)
                    selectQueue(state.videos.size, startPosition = 0)
                }
            }
        }
        // Resolve metadata during the countdown; no video is downloaded or decoded ahead of time.
        musicWarm?.second?.cancel()
        musicWarm = target.id to scope.async(Dispatchers.IO) {
            try {
                if (downloads.offlinePath(target.id, videoOnly = true) != null) null else repository.resolveBackground(target.url)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { null }
        }
        mutableNextPreview.value = target
        nextCountdownAction = action
        val request = revision
        val generation = nextCountdownGeneration
        nextCountdownJob = scope.launch {
            runNextVideoCountdown(valid = {
                revision == request && queue.value == state && player?.playbackState == Player.STATE_ENDED && player?.playWhenReady == true &&
                    options.value.nextVideoCountdown && !options.value.sleepAtEnd
            }, tick = { if (generation == nextCountdownGeneration) mutableNextCountdown.value = it }, finish = {
                nextCountdownJob = null
                cancelNextCountdown()
                action()
            })
        }
    }
    fun setSeekSeconds(value: Int) = changeOptions(options.value.copy(seekSeconds = validSeekSeconds(value)))
    fun setDataSaver(value: Boolean) = changeOptions(options.value.copy(dataSaver = value))
    fun setMobileQualityHeight(value: Int) = changeOptions(options.value.copy(mobileQualityHeight = value.takeIf { it in listOf(360,480,720) } ?: 480))
    fun setPrefetchOnMobile(value: Boolean) = changeOptions(options.value.copy(prefetchOnMobile = value))

    fun setBackgroundEnabled(value: Boolean) {
        changeOptions(options.value.copy(background = value))
        setInBackground(inBackground, force = true)
    }
    fun setShortBreakMinutes(value: Int) { require(value in listOf(0, 15, 30, 60)); changeOptions(options.value.copy(shortBreakMinutes = value)) }
    fun setSleepAtEnd() = changeOptions(options.value.copy(sleepAtEnd = true, sleepDeadlineMs = null))
    fun setPlayerShortcuts(value: Set<String>) = changeOptions(options.value.copy(playerShortcuts = validPlayerShortcuts(value)))
    fun setSleepTimer(minutes: Int?) = changeOptions(
        options.value.copy(
            sleepAtEnd = false,
            sleepDeadlineMs = minutes?.coerceIn(1, 720)?.let {
                System.currentTimeMillis() +
                    it * 60_000L
            },
        ),
    )
    fun setSponsorBlockEnabled(value: Boolean) {
        changeOptions(options.value.copy(sponsorBlock = value))
        reloadSponsorSegments()
    }
    fun setSkipIntroOutro(value: Boolean) {
        changeOptions(options.value.copy(skipIntroOutro = value))
        reloadSponsorSegments()
    }
    private fun reloadSponsorSegments() {
        sponsorLookup?.cancel()
        segments = emptyList()
        val plan = currentPlan ?: return
        val config = options.value
        if (plan.isLive || offlinePath != null || !config.sponsorBlock) return
        sponsorLookup = scope.launch {
            val result = sponsorBlock.segments(plan.video.id, config.skipIntroOutro)
            if (currentPlan?.video?.id == plan.video.id) segments = result
        }
    }
    fun undoSponsorSkip() {
        skipPolicy.undo()?.let { player?.seekTo(it) }
        mutableStatus.value =
            status.value.copy(canUndoSponsorSkip = false)
    }
    fun setCaptionStyle(value: CaptionStyle) = changeOptions(options.value.copy(captionStyle = value.validated()))

    fun toggleCaptions() {
        if (options.value.captionLanguage != null) setCaption(null)
        else setCaption(options.value.preferredCaptionLanguage ?: "auto", rememberPreference = false)
    }

    fun setCaption(language: String?, rememberPreference: Boolean = true) {
        changeOptions(options.value.copy(captionLanguage = language, preferredCaptionLanguage = if (rememberPreference && language != null) language else options.value.preferredCaptionLanguage))
        val caption = resolvedCaption(currentPlan?.subtitles.orEmpty(), language, Locale.getDefault().toLanguageTag())
        player?.let { active ->
            active.trackSelectionParameters =
                active.trackSelectionParameters.buildUpon().setPreferredTextLanguage(
                    caption,
                ).setTrackTypeDisabled(
                    C.TRACK_TYPE_TEXT,
                    caption == null,
                ).build()
        }
    }
    fun setAudioLanguage(language: String?) {
        changeOptions(options.value.copy(audioLanguage = language))
        rebuildCurrent()
    }
    fun dismissPictureInPicture() {
        pipDismissed = true
        cancelNextCountdown()
        player?.pause()
        saveSnapshot()
    }

    fun setInBackground(value: Boolean, force: Boolean = false) {
        if (pipDismissed) {
            inBackground = value
            if (!value) {
                pipDismissed = false
                if (player?.trackSelectionParameters?.disabledTrackTypes?.contains(C.TRACK_TYPE_VIDEO) == true) rebuildCurrent()
            }
            return
        }
        if (inBackground == value && !force) return
        inBackground = value
        if (value && !options.value.background) {
            player?.pause()
            return
        }
        if (queue.value.music) return
        val active = player
        if (active != null && active.usesAdaptiveStream()) {
            active.trackSelectionParameters = active.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, value).build()
        } else if (resolvingVideoId == null) {
            rebuildCurrent()
        }
    }
    private fun rebuildCurrent(): Boolean {
        val active = player ?: return false
        val plan = currentPlan ?: return false
        return runCatching {
            render(plan, status.value.quality, active.currentPosition, active.playWhenReady)
        }.onFailure { reportError("Oynatma akışı yenilenemedi.") }.isSuccess
    }
    fun supportsVideoHeight(height: Int): Boolean = currentPlan?.videoTracks.orEmpty().any {
        height <= 1080 && it.qualityHeight == height
    } || (currentPlan?.videoTracks.isNullOrEmpty() && height in status.value.availableVideoHeights)

    fun changeQuality(requested: VideoQuality) {
        val value = releasedPlaybackQuality(requested)
        if (offlinePath != null) return
        val active = player ?: return
        val plan = currentPlan ?: return
        val current = status.value
        if (value == current.quality && current.error == null) {
            if (active.usesAdaptiveStream() && active.currentTracks.videoOverride(value.maxHeight) != null) return
            if (value == VideoQuality.AUTO || !current.hasVideoFrame || current.height <= 0 ||
                current.height == value.maxHeight
            ) return

            // A previous selection may have opened a lower rendition. Retry the exact source.
            if (!plan.isLive && value.maxHeight in plan.availableHeights) {
                render(plan, value, active.currentPosition, active.playWhenReady,
                    preferDirect = active.hasFixedDashQuality())
                return
            }
        }
        networkRecovery?.cancel(); networkRecovery = null
        sourceRefreshAttempts = 0; networkAttempts = 0
        if (active.playerError != null) {
            render(plan, value, active.currentPosition, active.playWhenReady)
            return
        }
        if (value == VideoQuality.AUTO && active.hasFixedDashQuality()) {
            render(plan, value, active.currentPosition, active.playWhenReady)
            return
        }
        if (active.usesAdaptiveStream() && status.value.error == null) {
            val target = if (value == VideoQuality.AUTO) startupQuality else value
            val override = if (value == VideoQuality.AUTO) null
            else active.currentTracks.videoOverride(target.maxHeight)
            if (value != VideoQuality.AUTO && override == null) {
                if (value.maxHeight in plan.availableHeights) {
                    render(plan, value, active.currentPosition, active.playWhenReady)
                }
                return
            }
            mutableStatus.value = status.value.copy(quality = value)
            val portrait = plan.video.isShort || status.value.aspectRatio < 1f
            val size = plan.sizeForQuality(target.maxHeight, portrait)
            active.trackSelectionParameters = active.trackSelectionParameters.buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                .setMinVideoSize(0, 0)
                .setMaxVideoSize(size.maxWidth, size.maxHeight)
                .apply { if (override != null) setOverrideForType(override) }
                .build()
            return
        }
        if (value == VideoQuality.AUTO || value.maxHeight in plan.availableHeights) {
            render(plan, value, active.currentPosition, active.playWhenReady)
        }
    }

    private fun Tracks.videoOverride(height: Int): TrackSelectionOverride? {
        for (group in groups) {
            if (group.type != C.TRACK_TYPE_VIDEO) continue
            val index = (0 until group.length).firstOrNull {
                val format = group.getTrackFormat(it)
                group.isTrackSupported(it) && currentPlan.qualityForDimensions(format.width, format.height) == height
            } ?: continue
            return TrackSelectionOverride(group.mediaTrackGroup, index)
        }
        return null
    }
    fun setZoomToFill(value: Boolean) {
        (player as? androidx.media3.exoplayer.ExoPlayer)?.videoScalingMode =
            if (value) {
                C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            } else {
                C.VIDEO_SCALING_MODE_SCALE_TO_FIT
            }
        mutableStatus.value = status.value.copy(zoomToFill = value)
    }
    fun setSpeed(value: Float) {
        player?.setPlaybackSpeed(validPlaybackSpeed(value))
    }
    fun toggle() {
        val active = player ?: return
        if (active.mediaItemCount ==
            0
        ) {
            selectQueue(queue.value.currentIndex.coerceAtLeast(0), startPosition = null)
            return
        }
        if (active.playWhenReady) {
            active.pause()
        } else {
            if (active.playbackState ==
                Player.STATE_ENDED
            ) {
                active.seekTo(0)
            }
            active.play()
        }
    }
    suspend fun playOffline(video: VideoItem, path: String, startPositionMs: Long? = null) {
        val file =
            withContext(Dispatchers.IO) {
                OfflineFiles.resolve(File(context.filesDir, "downloads"), path)
            }
                ?: throw IllegalArgumentException(
                    "Çevrimdışı dosya uygulamanın indirme klasöründe bulunamadı.",
                )
        val position = if (startPositionMs == null) withContext(Dispatchers.IO) { library.progress(video.id) }
        else startPositionMs.takeIf { video.durationSeconds <= 0 || it / 1_000 < video.durationSeconds } ?: 0
        val captions = downloads.offlineCaptions(file)
        playingShortsFeed = false
        saveSnapshot()
        resolving?.cancel()
        revision++
        val entries = if (queue.value.videos.any { it.id == video.id }) {
            queue.value.videos.map { if (it.id == video.id) video else it }
        } else {
            (queue.value.videos + video).takeLast(200)
        }
        mutableQueue.value = PlaybackQueueState(entries, entries.indexOfFirst { it.id == video.id })
        offlinePath = file.path
        beginPlan(
            PlaybackPlan(video, emptyList(), emptyList(), subtitles = captions),
            status.value.quality,
            position,
            true,
        )
        saveSnapshot()
    }
    fun stop(clearQueue: Boolean = false) {
        pipDismissed = false
        relatedRanking?.cancel()
        relatedPage?.cancel()
        relatedFeed = null
        mutableRelated.value = emptyList()
        mutableRelatedStatus.value = RelatedFeedStatus(hasMore = false)
        cancelNextCountdown()
        playingShortsFeed = false
        musicWarm?.second?.cancel(); musicWarm = null
        startupFallback?.cancel()
        networkRecovery?.cancel(); networkRecovery = null
        saveSnapshot()
        revision++
        resolving?.cancel()
        resolvingVideoId = null
        sponsorLookup?.cancel()
        player?.stop()
        player?.clearMediaItems()
        currentPlan = null
        offlinePath = null
        mutableStatus.value = PlaybackStatus()
        if (clearQueue) {
            mutableQueue.value = PlaybackQueueState()
            lastPosition = 0
            saveSnapshot()
        }
    }
    fun reportError(message: String) {
        mutableStatus.value =
            status.value.copy(error = message, buffering = false)
    }

    internal fun diagnostics(): PlaybackDiagnostics? {
        val active = player as? ExoPlayer ?: return null
        if (active.mediaItemCount == 0) return null
        val format = active.videoFormat
        val counters = active.videoDecoderCounters?.apply { ensureUpdated() }
        val size = active.videoSize
        return PlaybackDiagnostics(
            width = size.width,
            height = size.height,
            frameRate = format?.frameRate?.takeIf { it.isFinite() && it > 0 },
            videoCodec = format?.codecs ?: format?.sampleMimeType,
            audioCodec = active.audioFormat?.let { it.codecs ?: it.sampleMimeType },
            renderedFrames = counters?.renderedOutputBufferCount,
            droppedFrames = counters?.droppedBufferCount,
            bandwidthBps = bandwidthMeter?.bitrateEstimate
                ?.takeIf { !status.value.offline && it > 0 },
            bufferedMs = active.totalBufferedDuration.coerceAtLeast(0),
            firstFrameMs = firstFrameMs,
        )
    }
    private fun updateStatus(active: Player) {
        mutableStatus.value = status.value.copy(
            playing = active.isPlaying,
            buffering = resolvingVideoId != null || active.playbackState == Player.STATE_BUFFERING || networkRecovery?.isActive == true,
            hasVideoTrack = active.currentTracks.containsType(C.TRACK_TYPE_VIDEO),
            // Only onPlayerError publishes terminal failures, after retry/fallback decisions.
            error = visiblePlaybackFailure(resolvingVideoId != null, networkRecovery?.isActive == true, status.value.error),
            height = currentPlan.qualityForDimensions(active.videoSize.width, active.videoSize.height),
            aspectRatio = active.videoSize.let {
                if (it.width > 0 &&
                    it.height > 0
                ) {
                    it.width * it.pixelWidthHeightRatio / it.height
                } else {
                    status.value.aspectRatio
                }
            },
            speed = active.playbackParameters.speed,
        )
    }
    private fun changeOptions(value: PlaybackOptions) {
        optionsRevision++
        mutableOptions.value = value
        storageScope.launch {
            context.getSharedPreferences("playback-options", Context.MODE_PRIVATE).edit()
                .putInt(
                    "repeat",
                    value.repeat.ordinal,
                ).putBoolean("dataSaver", value.dataSaver).putInt("mobileQualityHeight", value.mobileQualityHeight)
                .putBoolean("prefetchOnMobile", value.prefetchOnMobile).putBoolean("shuffle", value.shuffle).putBoolean("autoplay", value.autoplay)
                .putBoolean("nextVideoCountdown", value.nextVideoCountdown)
                .putBoolean(
                    "background",
                    value.background,
                ).putBoolean("sponsor", value.sponsorBlock)
                .putBoolean("skipIntroOutro", value.skipIntroOutro)
                .putStringSet("playerShortcuts", value.playerShortcuts)
                .remove("swipeAdjustments").putInt("seekSeconds", value.seekSeconds).putInt("shortBreakMinutes", value.shortBreakMinutes)
                .putString(
                    "audio",
                    value.audioLanguage,
                ).putString("caption", value.captionLanguage).putString("preferredCaption", value.preferredCaptionLanguage)
                .putString("captionFont", value.captionStyle.font).putInt("captionSize", value.captionStyle.size)
                .putLong("captionTextColor", value.captionStyle.textColor)
                .putLong("captionBackgroundColor", value.captionStyle.backgroundColor)
                .putFloat("captionOpacity", value.captionStyle.backgroundOpacity)
                .putBoolean("captionBold", value.captionStyle.bold).putBoolean("captionItalic", value.captionStyle.italic)
                .putString("captionEdge", value.captionStyle.edge).putFloat("captionTextOpacity", value.captionStyle.textOpacity).apply()
        }
    }
    private var analyticsVideo: VideoItem? = null
    private var analyticsMillis = 0L
    private fun flushAnalytics() {
        val video = analyticsVideo
        val millis = analyticsMillis
        analyticsVideo = null; analyticsMillis = 0
        if (video != null && !historyRecording.incognito.value) analytics.record(video, millis)
    }
    private fun saveSnapshot() {
        flushAnalytics()
        if (historyRecording.incognito.value) return
        val snapshot = queue.value
        val playingPosition =
            player?.takeIf { it.mediaItemCount > 0 }?.currentPosition?.coerceAtLeast(0)
                ?: lastPosition
        lastPosition = playingPosition
        val video = status.value.video
        val live = currentPlan?.isLive == true
        val canSaveProgress = currentPlan?.video?.id == video?.id && !live
        val playingIndex = snapshot.videos.indexOfFirst { it.id == video?.id }
        val actualIndex = playingIndex.takeIf { it >= 0 } ?: snapshot.currentIndex
        val position = if (live || (video != null && playingIndex < 0)) 0 else playingPosition
        storageScope.launch {
            runCatching {
                storageMutex.withLock {
                    if (historyRecording.incognito.value) return@withLock
                    if (persistedMusic != snapshot.music) {
                        context.getSharedPreferences("playback-options", Context.MODE_PRIVATE).edit().putBoolean("musicQueue", snapshot.music).putBoolean("playlistQueue", snapshot.playlist).apply()
                        persistedMusic = snapshot.music
                    }
                    if (persistedVideos != snapshot.videos) {
                        library.saveQueue(snapshot.videos, actualIndex, position)
                        persistedVideos = snapshot.videos
                        persistedIndex = actualIndex
                        persistedPosition = position
                    } else if (persistedIndex != actualIndex || persistedPosition != position) {
                        library.updateQueuePosition(actualIndex, position)
                        persistedIndex = actualIndex
                        persistedPosition = position
                    }
                    if (video != null && canSaveProgress &&
                        persistedProgress != (video.id to playingPosition)
                    ) {
                        historyRecording.record(HistoryKind.WATCH) {
                            library.saveProgress(video.id, playingPosition)
                            persistedProgress = video.id to playingPosition
                        }
                    }
                }
            }.onFailure {
                android.util.Log.w("WiTubePlayback", "Playback state could not be persisted", it)
            }
        }
    }
}
