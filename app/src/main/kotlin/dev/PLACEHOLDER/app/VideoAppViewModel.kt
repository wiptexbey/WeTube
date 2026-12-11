package dev.PLACEHOLDER.app

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.PLACEHOLDER.app.data.download.DownloadCoordinator
import dev.PLACEHOLDER.app.data.library.LocalLibrary
import dev.PLACEHOLDER.app.data.repository.ShortFeedMemory
import dev.PLACEHOLDER.app.data.repository.isUnavailableContent
import dev.PLACEHOLDER.app.data.repository.VideoRepository
import dev.PLACEHOLDER.app.data.repository.userMessage
import dev.PLACEHOLDER.app.data.repository.ContentIssue
import dev.PLACEHOLDER.app.data.repository.contentIssue
import dev.PLACEHOLDER.app.innertube.VideoAddress
import dev.PLACEHOLDER.app.media.PlaybackConnection
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.VideoQuality
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OpenVideoState(
    val unavailable: Boolean = false,
    val issue: ContentIssue? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val url: String? = null,
    val preview: VideoItem? = null,
    val offlinePath: String? = null,
    val startPositionMs: Long? = null,
)

@HiltViewModel
class VideoAppViewModel @Inject constructor(
    private val repository: VideoRepository,
    val playback: PlaybackConnection,
    private val library: LocalLibrary,
    private val downloads: DownloadCoordinator,
    private val shortMemory: ShortFeedMemory,
) : ViewModel() {
    val saved = repository.saved.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
    val history = repository.history.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
    private val mutableOpen = MutableStateFlow(OpenVideoState())
    val openState = mutableOpen.asStateFlow()
    private var opening: Job? = null
    private var openingWarm: Deferred<PlaybackPlan?>? = null
    private var generation = 0
    private var openingShort = false
    private var playingShort = false
    private val shortPrefetch = ShortPrefetchQueue(
        viewModelScope, SystemClock::elapsedRealtime, { repository.resolveBackground(it.url) },
        { plan, full -> playback.prepareShort(plan, full) },
        { combine(mutableOpen, playback.status) { opening, state ->
            !opening.loading && (state.video == null || (state.hasVideoFrame && !state.buffering))
        }.first { it } }, playback::retainShorts,
    )

    init {
        viewModelScope.launch {
            combine(mutableOpen, playback.status) { opening, state ->
                !opening.loading && (state.video == null || (state.hasVideoFrame && !state.buffering))
            }.distinctUntilChanged().collect(shortPrefetch::setPlaybackReady)
        }
        viewModelScope.launch {
            var previousId: String? = null
            playback.status.collect { status ->
                val video = status.video
                if (video != null && video.id != previousId && status.playing &&
                    !mutableOpen.value.loading && mutableOpen.value.error == null
                ) {
                    previousId = video.id
                    if (mutableOpen.value.url != video.url) {
                        mutableOpen.value = OpenVideoState(url = video.url)
                    }
                }
            }
        }
    }

    fun playAll(videos: List<VideoItem>, startIndex: Int = 0, music: Boolean = false, shuffle: Boolean = false) {
        clearOpening()
        val start = if (shuffle) videos.take(200).indices.randomOrNull() ?: 0 else startIndex
        mutableOpen.value = OpenVideoState(url = videos.getOrNull(start)?.url)
        playback.playAll(videos, start, music, shuffle)
    }

    fun normalizedLink(value: String): String? =
        if (VideoAddress.looksLikeLink(value)) VideoAddress.normalize(value) else null

    fun openLink(value: String) {
        val url = VideoAddress.normalize(value) ?: return
        open(url, startPositionMs = VideoAddress.startMillis(value))
    }

    fun openShort(video: VideoItem, refresh: Boolean = false) {
        if (!refresh && playback.currentPlan?.video?.id == video.id &&
            playback.status.value.error == null
        ) {
            clearOpening()
            playingShort = true
            playback.enterShortsPlayback()
            playback.controller.value?.play()
        } else {
            playback.controller.value?.pause()
            open(video.url, refresh, video, fromShorts = true)
        }
    }

    fun leaveShorts() {
        cancelShortPreparation()
        if (playingShort) {
            stop()
        } else if (openingShort) {
            clearOpening()
        }
    }

    fun cancelShortPreparation() = shortPrefetch.cancel()

    internal suspend fun warmLaunchVideo(video: VideoItem) {
        if (video.isLive || video.isShort || mutableOpen.value.loading || playback.status.value.video != null) return
        repository.resolveBackground(video.url)
    }

    fun prepareShort(video: VideoItem) = shortPrefetch.update(listOf(video), null, full = false)

    fun prepareShortWindow(videos: List<VideoItem>, position: Int) {
        val window = shortPrefetchWindow(videos, position)
        shortPrefetch.update(window, window.firstOrNull()?.id)
    }

    fun open(
        url: String,
        refresh: Boolean = false,
        preview: VideoItem? = null,
        fromShorts: Boolean = false,
        startPositionMs: Long? = null,
    ) {
        if (!refresh && !playback.queue.value.music && openingShort == fromShorts &&
            mutableOpen.value.let { it.loading && it.url == url && it.startPositionMs == startPositionMs }
        ) return
        if (!refresh && !playback.queue.value.music && playback.currentPlan?.video?.url == url &&
            playback.status.value.error == null
        ) {
            generation++
            playback.setResolvingVideo(false)
            opening?.cancel()
            openingWarm?.cancel()
            openingWarm = null
            val current = mutableOpen.value
            mutableOpen.value = if (current.url == url && current.offlinePath != null) {
                current.copy(loading = false, error = null)
            } else {
                OpenVideoState(url = url)
            }
            if (startPositionMs != null && playback.currentPlan?.isLive != true) {
                playback.controller.value?.let { controller ->
                    val position = startPositionMs.takeIf { controller.duration <= 0 || it < controller.duration } ?: 0
                    controller.seekTo(position)
                    controller.play()
                }
            }
            return
        }
        if (playback.status.value.video?.url != url) playback.controller.value?.pause()
        val request = ++generation
        opening?.cancel()
        openingWarm?.cancel()
        openingWarm = null
        openingShort = fromShorts
        val shortId = preview?.id?.takeIf { fromShorts }
        if (refresh && shortId != null) shortPrefetch.invalidate(shortId)
        val warmed = shortId?.takeIf { !refresh }?.let(shortPrefetch::forPlayback)
        openingWarm = warmed
        if (!fromShorts) cancelShortPreparation()
        playback.setResolvingVideo(true)
        mutableOpen.value = OpenVideoState(loading = true, url = url, preview = preview, startPositionMs = startPositionMs)
        opening = viewModelScope.launch {
            try {
                if (!fromShorts && !refresh) {
                    val id = preview?.id ?: VideoAddress.id(url)
                    val path = id?.let { downloads.offlinePath(it, videoOnly = true) }
                    val local = if (path != null && id != null) preview ?: library.downloadVideo(id) else null
                    if (path != null && local != null) {
                        if (request != generation) return@launch
                        playback.playOffline(local, path, startPositionMs)
                        if (request == generation) {
                            playingShort = false
                            mutableOpen.value = OpenVideoState(url = url, startPositionMs = startPositionMs)
                            repository.markWatched(local)
                        }
                        return@launch
                    }
                }
                val started = SystemClock.elapsedRealtime()
                val current = playback.currentPlan?.takeIf { !refresh && it.video.url == url }
                val plan = current ?: shortId?.let(shortPrefetch::cached) ?: warmed?.await() ?: (if (refresh) repository.resolve(url) else repository.resolveForPlayback(url)).also {
                    if (shortId != null) shortPrefetch.remember(it)
                }
                val elapsed = SystemClock.elapsedRealtime() - started
                Log.d("WiTubePlayback", "Source resolved in ${elapsed}ms")
                if (request != generation) return@launch
                val position = when {
                    fromShorts || plan.isLive -> 0
                    startPositionMs != null -> startPositionMs.takeIf {
                        plan.video.durationSeconds <= 0 || it / 1_000 < plan.video.durationSeconds
                    } ?: 0
                    current != null -> playback.controller.value?.currentPosition?.coerceAtLeast(0) ?: library.progress(plan.video.id)
                    else -> library.progress(plan.video.id)
                }
                if (request != generation) return@launch
                val selectedPlan = if (fromShorts && !plan.video.isShort) {
                    plan.copy(video = plan.video.copy(isShort = true))
                } else {
                    plan
                }
                playback.play(
                    selectedPlan,
                    selectedQuality = if (fromShorts) VideoQuality.AUTO else playback.quality,
                    positionMs = position,
                    fromShorts = fromShorts,
                )
                if (request != generation) return@launch
                openingShort = false
                playingShort = fromShorts
                mutableOpen.value = OpenVideoState(url = url)
                if (fromShorts) shortMemory.record(selectedPlan.video)
                repository.markWatched(plan.video)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                android.util.Log.e("WeTubeSource", generateSequence<Throwable>(error) { it.cause }.take(8).joinToString(" -> ") { it.javaClass.simpleName + ": " + it.message.orEmpty().replace(Regex("https?://\\S+"), "[url]").take(240) })
                if (request ==
                    generation
                ) {
                    val unavailable = error.isUnavailableContent() || error is dev.PLACEHOLDER.app.model.NoPlayableStreamException
                    if (fromShorts && unavailable && preview != null) shortMemory.record(preview, failed = true)
                    mutableOpen.value =
                        OpenVideoState(unavailable = unavailable, issue = error.contentIssue(), error = error.userMessage(), url = url, preview = preview, startPositionMs = startPositionMs)
                }
            } finally {
                warmed?.cancel()
                if (request == generation) { openingWarm = null; playback.setResolvingVideo(false) }
            }
        }
    }

    fun openOffline(video: VideoItem, path: String, startPositionMs: Long? = null) {
        playback.setResolvingVideo(false)
        val request = ++generation
        opening?.cancel()
        openingWarm?.cancel()
        openingWarm = null
        val pending = OpenVideoState(
            loading = true,
            url = video.url,
            preview = video,
            offlinePath = path,
            startPositionMs = startPositionMs,
        )
        mutableOpen.value = pending
        opening = viewModelScope.launch {
            try {
                playback.playOffline(video, path, startPositionMs)
                if (request == generation) mutableOpen.value = pending.copy(loading = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (request ==
                    generation
                ) {
                    mutableOpen.value = pending.copy(loading = false, error = error.userMessage(), issue = ContentIssue.LOCAL_FILE)
                }
            }
        }
    }

    fun retryOpen() {
        val pending = mutableOpen.value
        val preview = pending.preview
        val path = pending.offlinePath
        val status = playback.status.value
        val url = pending.url ?: status.video?.url ?: return
        val position = playback.controller.value?.currentPosition?.takeIf {
            pending.error == null && status.error != null && status.video?.url == url &&
                playback.currentPlan?.isLive == false && it >= 0
        } ?: pending.startPositionMs
        if (path != null && preview != null) {
            openOffline(preview, path, position)
        } else {
            open(url, refresh = true, preview = preview ?: status.video?.takeIf { it.url == url },
                startPositionMs = position)
        }
    }

    private val mutablePendingSaves = kotlinx.coroutines.flow.MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val pendingSaves = mutablePendingSaves.asStateFlow()
    private val mutableSaveFailures = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 1)
    val saveFailures: kotlinx.coroutines.flow.SharedFlow<String> = mutableSaveFailures
    private val saveJobs = mutableMapOf<String, Job>()
    fun toggleSaved(video: VideoItem) {
        val desired = nextSaveChoice(saved.value.any { it.id == video.id }, mutablePendingSaves.value[video.id])
        mutablePendingSaves.value = mutablePendingSaves.value + (video.id to desired)
        if (saveJobs[video.id]?.isActive == true) return
        saveJobs[video.id] = viewModelScope.launch {
            try {
                while (video.id in mutablePendingSaves.value) {
                    kotlinx.coroutines.delay(180)
                    val choice = mutablePendingSaves.value[video.id] ?: break
                    if (repository.saved.first().any { it.id == video.id } != choice) repository.toggleSaved(video)
                    kotlinx.coroutines.withTimeoutOrNull(1_500) { saved.first { entries -> entries.any { it.id == video.id } == choice } }
                    mutablePendingSaves.value = settledSaveChoices(mutablePendingSaves.value, video.id, choice)
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { mutableSaveFailures.tryEmit("Kaydetme işlemi tamamlanamadı. Yeniden deneyebilirsin.") }
            finally { mutablePendingSaves.value = mutablePendingSaves.value - video.id; saveJobs.remove(video.id) }
        }
    }

    suspend fun previewSource(video: VideoItem, refresh: Boolean = false): dev.PLACEHOLDER.app.model.SelectedStream? {
        if (video.isLive) return null
        val plan = if (refresh) repository.resolveBackground(video.url, refresh = true) else
            playback.currentPlan?.takeIf { it.video.id == video.id }
                ?: shortPrefetch.cached(video.id) ?: repository.resolveForPlayback(video.url)
        if (plan.isLive) return null
        return previewSelection(plan)
    }
    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }
    fun quality(value: VideoQuality) {
        viewModelScope.launch {
            try {
                playback.changeQuality(value)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                mutableOpen.value = mutableOpen.value.copy(error = error.userMessage())
            }
        }
    }

    fun clearPrivatePlayback() {
        clearOpening()
        playingShort = false
        playback.stop(clearQueue = true)
    }

    fun stop() {
        clearOpening()
        playingShort = false
        playback.stop()
    }

    private fun clearOpening() {
        generation++
        playback.setResolvingVideo(false)
        opening?.cancel()
        openingWarm?.cancel()
        openingWarm = null
        openingShort = false
        mutableOpen.value = OpenVideoState()
    }
}
