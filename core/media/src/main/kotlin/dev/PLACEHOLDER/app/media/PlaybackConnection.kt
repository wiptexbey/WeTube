package dev.PLACEHOLDER.app.media

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.PLACEHOLDER.app.media.service.PlaybackService
import dev.PLACEHOLDER.app.media.cache.ShortPlaybackCache
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.SubtitleTrack
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.VideoQuality
import java.io.File
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class PlaybackStatus(
    val video: VideoItem? = null,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val hasVideoFrame: Boolean = false,
    val hasVideoTrack: Boolean = false,
    val error: String? = null,
    val quality: VideoQuality = VideoQuality.AUTO,
    val height: Int = 0,
    val availableVideoHeights: Set<Int> = emptySet(),
    val aspectRatio: Float = 16f / 9f,
    val speed: Float = 1f,
    val captionText: String = "",
    val canUndoSponsorSkip: Boolean = false,
    val audioOnly: Boolean = false,
    val offline: Boolean = false,
    val zoomToFill: Boolean = false,
)

@Singleton
class PlaybackConnection @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playbackQueue: PlaybackQueue,
    private val shortsCache: ShortPlaybackCache,
) {
    fun retainShorts(ids: Set<String>) {
        shortsCache.setWindow(ids)
        scope.launch(Dispatchers.IO) { runCatching { shortsCache.pruneWindow() } }
    }
    suspend fun prepareShort(plan: PlaybackPlan, full: Boolean = false) {
        if (playbackQueue.restrictPrefetch) return
        shortsCache.prepare(
        plan, options.value.audioLanguage ?: plan.deviceAudioLanguage(
            runCatching { android.content.res.Resources.getSystem().configuration.locales[0] }
                .getOrNull()?.toLanguageTag() ?: Locale.getDefault().toLanguageTag(),
        ), full,
    )
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutableController = MutableStateFlow<MediaController?>(null)
    val controller = mutableController.asStateFlow()
    val captionPlayer = playbackQueue.captionPlayer
    val status = playbackQueue.status
    val sponsorSkips = playbackQueue.sponsorSkips
    val relatedVideos = playbackQueue.relatedVideos
    val relatedStatus = playbackQueue.relatedStatus
    fun loadMoreRelated() = playbackQueue.loadMoreRelated()
    val nextCountdown = playbackQueue.nextCountdown
    val nextPreview = playbackQueue.nextPreview
    fun cancelNextCountdown() = playbackQueue.cancelNextCountdown()
    fun playNextNow() = playbackQueue.playNextNow()
    fun setNextVideoCountdown(value: Boolean) = playbackQueue.setNextVideoCountdown(value)
    private val resolvingVideo = MutableStateFlow(false)
    fun setResolvingVideo(value: Boolean) { resolvingVideo.value = value }
    suspend fun awaitVideoNetworkPriority() {
        // Give initial playback a head start, without starving the feed or account reads.
        kotlinx.coroutines.withTimeoutOrNull(1_000) {
            combine(resolvingVideo, status) { resolving, state ->
                !videoNeedsNetworkPriority(resolving, state.buffering, state.error != null)
            }.first { it }
        }
    }
    val completedVideos = playbackQueue.completedVideos
    val queue = playbackQueue.queue
    val options = playbackQueue.options
    val network = playbackQueue.network
    fun setDataSaver(value: Boolean) = playbackQueue.setDataSaver(value)
    fun setMobileQualityHeight(value: Int) = playbackQueue.setMobileQualityHeight(value)
    fun setPrefetchOnMobile(value: Boolean) = playbackQueue.setPrefetchOnMobile(value)
    private val mutablePip = MutableStateFlow(false)
    val inPictureInPicture = mutablePip.asStateFlow()
    val currentPlan: PlaybackPlan? get() = playbackQueue.currentPlan
    fun transcriptTracks(videoId: String): List<SubtitleTrack> =
        currentPlan?.takeIf { it.video.id == videoId }?.subtitles.orEmpty()
            .filter { it.mimeType.substringBefore(';') in transcriptMimeTypes }
            .sortedBy { it.autoGenerated }
            .distinctBy { it.language }

    @UnstableApi
    suspend fun transcript(videoId: String, track: SubtitleTrack): List<TranscriptLine> {
        require(track in transcriptTracks(videoId))
        val offline = status.value.offline
        return withContext(Dispatchers.IO) {
            readTranscriptTrack(track, offline, File(context.filesDir, "downloads"))
        }
    }
    val quality: VideoQuality get() = status.value.quality
    private var pending: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null
    private val connectionMutex = Mutex()
    private var connectionGeneration = 0

    private suspend fun connect(): MediaController = connectionMutex.withLock {
        mutableController.value?.let { return@withLock it }
        val generation = connectionGeneration
        val future = MediaController.Builder(
            context,
            SessionToken(context, ComponentName(context, PlaybackService::class.java)),
        )
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    if (mutableController.value === controller) {
                        mutableController.value = null
                        pending = null
                        playbackQueue.reportError("Oynatıcı bağlantısı kapandı. Yeniden deneyin.")
                        controller.release()
                    }
                }
            }).buildAsync()
        pending = future
        try {
            val controller = suspendCancellableCoroutine { continuation ->
                future.addListener({
                    if (continuation.isActive) {
                        runCatching {
                            future.get()
                        }.fold(continuation::resume, continuation::resumeWithException)
                    }
                }, ContextCompat.getMainExecutor(context))
            }
            if (generation !=
                connectionGeneration
            ) {
                throw CancellationException("Connection superseded")
            }
            playbackQueue.awaitRestored()
            if (generation != connectionGeneration) {
                throw CancellationException("Connection superseded")
            }
            mutableController.value = controller
            pending = null
            controller
        } catch (error: Throwable) {
            if (pending === future) pending = null
            MediaController.releaseFuture(future)
            throw error
        }
    }

    suspend fun play(
        plan: PlaybackPlan,
        selectedQuality: VideoQuality = quality,
        positionMs: Long = 0,
        playWhenReady: Boolean = true,
        fromShorts: Boolean = false,
    ) = withContext(Dispatchers.Main.immediate) {
        connect()
        playbackQueue.playPlan(plan, selectedQuality, positionMs, playWhenReady, fromShorts)
    }
    suspend fun playOffline(video: VideoItem, filePath: String, startPositionMs: Long? = null) =
        withContext(Dispatchers.Main.immediate) {
            connect()
            playbackQueue.playOffline(video, filePath, startPositionMs)
        }
    fun supportsVideoHeight(height: Int) = playbackQueue.supportsVideoHeight(height)
    suspend fun changeQuality(value: VideoQuality) =
        withContext(Dispatchers.Main.immediate) { playbackQueue.changeQuality(value) }
    fun setZoomToFill(value: Boolean) = playbackQueue.setZoomToFill(value)
    fun diagnostics(): PlaybackDiagnostics? = playbackQueue.diagnostics()
    fun setSpeed(value: Float) = playbackQueue.setSpeed(value)
    fun toggle() = command { playbackQueue.toggle() }
    fun playAll(videos: List<VideoItem>, startIndex: Int = 0, music: Boolean = false, shuffle: Boolean = false) = command { playbackQueue.replaceQueue(videos, startIndex, music, shuffle) }
    fun enqueue(video: VideoItem) = command { playbackQueue.enqueue(video) }
    fun selectQueue(index: Int) = command { playbackQueue.selectQueue(index) }
    fun enterShortsPlayback() = playbackQueue.enterShortsPlayback()
    fun next() = command { playbackQueue.next() }
    fun previous() = command { playbackQueue.previous() }
    fun removeQueue(index: Int) = playbackQueue.remove(index)
    fun moveQueue(from: Int, to: Int) = playbackQueue.move(from, to)
    fun setRepeat(value: PlaybackRepeat) = playbackQueue.setRepeat(value)
    fun setShuffle(value: Boolean) = playbackQueue.setShuffle(value)
    fun setAutoplay(value: Boolean) = playbackQueue.setAutoplay(value)
    fun setBackgroundEnabled(value: Boolean) = playbackQueue.setBackgroundEnabled(value)
    fun setSeekSeconds(value: Int) = playbackQueue.setSeekSeconds(value)
    fun shortCacheBytes() = shortsCache.bytesUsed()
    fun shortCacheLimitMb() = shortsCache.limitMb
    fun setShortCacheLimitMb(value: Int) = shortsCache.setLimitMb(value)
    fun clearShortCache() = shortsCache.clear()
    fun setShortBreakMinutes(value: Int) = playbackQueue.setShortBreakMinutes(value)
    fun setPlayerShortcuts(value: Set<String>) = playbackQueue.setPlayerShortcuts(value)
    fun setSleepAtEnd() = playbackQueue.setSleepAtEnd()
    fun setSleepTimer(minutes: Int?) = playbackQueue.setSleepTimer(minutes)
    fun setSponsorBlockEnabled(value: Boolean) = playbackQueue.setSponsorBlockEnabled(value)
    fun setSkipIntroOutro(value: Boolean) = playbackQueue.setSkipIntroOutro(value)
    fun undoSponsorSkip() = playbackQueue.undoSponsorSkip()
    fun setCaptionStyle(value: CaptionStyle) = playbackQueue.setCaptionStyle(value)
    fun toggleCaptions() = playbackQueue.toggleCaptions()
    fun setCaption(language: String?) = playbackQueue.setCaption(language)
    fun setAudioLanguage(language: String?) = playbackQueue.setAudioLanguage(language)
    fun setInBackground(value: Boolean) = playbackQueue.setInBackground(value)
    fun setPictureInPicture(value: Boolean) {
        mutablePip.value = value
        if (value) playbackQueue.setInBackground(false)
    }
    fun dismissPictureInPicture() {
        mutablePip.value = false
        playbackQueue.dismissPictureInPicture()
    }
    private fun command(block: () -> Unit) {
        val generation = connectionGeneration
        scope.launch {
            try {
                if (generation != connectionGeneration) return@launch
                connect()
                if (generation == connectionGeneration) block()
            } catch (
                cancelled: CancellationException,
            ) {
                throw cancelled
            } catch (
                _: Exception,
            ) {
                playbackQueue.reportError("Oynatma komutu uygulanamadı.")
            }
        }
    }
    fun stop(clearQueue: Boolean = false) {
        connectionGeneration++
        pending?.let(MediaController::releaseFuture)
        playbackQueue.stop(clearQueue)
        mutableController.value?.release()
        mutableController.value = null
        pending = null
        context.stopService(android.content.Intent(context, PlaybackService::class.java))
    }
}

internal fun videoNeedsNetworkPriority(resolving: Boolean, buffering: Boolean, failed: Boolean): Boolean =
    resolving || (buffering && !failed)
