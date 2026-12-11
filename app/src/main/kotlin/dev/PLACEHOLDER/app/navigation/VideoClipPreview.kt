package dev.PLACEHOLDER.app.navigation

import android.view.TextureView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import dev.PLACEHOLDER.app.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.PLACEHOLDER.app.VideoAppViewModel
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun VideoClipPreview(video: VideoItem, model: VideoAppViewModel) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var source by remember(video.id) { mutableStateOf<dev.PLACEHOLDER.app.model.SelectedStream?>(null) }
    var muted by remember(video.id) { mutableStateOf(!context.getSharedPreferences("previews", 0).getBoolean("sound", true)) }
    var resolving by remember(video.id) { mutableStateOf(true) }
    var attempt by remember(video.id) { androidx.compose.runtime.mutableIntStateOf(0) }
    val gestureMuted = dev.PLACEHOLDER.app.ui.component.LocalPreviewMuteRequest.current
    LaunchedEffect(gestureMuted) { gestureMuted?.let { muted = it.muted } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        resolving = false
        source = null
    }
    LaunchedEffect(video.id, attempt) {
        resolving = true
        source = try {
            withTimeoutOrNull(8_000) { model.previewSource(video, refresh = attempt > 0) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            android.util.Log.w("WeTubePreview", "Resolve failed: ${error.javaClass.simpleName}")
            null
        }
        resolving = false
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) source = null
    }
    val stream = source
    if (stream == null) {
        if (resolving) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PreviewLoadingIndicator()
        }
        return
    }
    val player = remember(stream) {
        val http = DefaultHttpDataSource.Factory().setUserAgent("Mozilla/5.0")
        val buffer = DefaultLoadControl.Builder()
            .setBufferDurationsMsForStreaming(15_000, 15_000, 1_500, 3_000)
            .setTargetBufferBytes(8 * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()
        ExoPlayer.Builder(context.applicationContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(http))
            .setLoadControl(buffer)
            .build()
    }
    var videoRatio by remember(player) { androidx.compose.runtime.mutableFloatStateOf(16f / 9f) }
    var hasFrame by remember(player) { mutableStateOf(false) }
    var buffering by remember(player) { mutableStateOf(true) }
    LaunchedEffect(player, hasFrame) {
        if (!hasFrame) {
            delay(15_000L)
            if (source == stream) { source = null; if (attempt == 0) attempt++ }
        }
    }
    var resumeMainId by remember(player) { mutableStateOf<String?>(null) }
    fun restoreMainPlayback() {
        val previous = resumeMainId
        resumeMainId = null
        if (previous != null && model.playback.status.value.video?.id == previous && model.playback.status.value.error == null &&
            (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) || model.playback.options.value.background))
            model.playback.controller.value?.play()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        player.pause()
        player.clearMediaItems()
        source = null
        restoreMainPlayback()
    }
    LaunchedEffect(player, muted) {
        player.setAudioAttributes(androidx.media3.common.AudioAttributes.DEFAULT, !muted)
        player.volume = if (muted) 0f else 1f
        if (!muted && model.playback.status.value.playing) {
            resumeMainId = model.playback.status.value.video?.id
            model.playback.controller.value?.pause()
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(size: androidx.media3.common.VideoSize) {
                if (size.width > 0 && size.height > 0) videoRatio = size.width * size.pixelWidthHeightRatio / size.height
            }
            override fun onRenderedFirstFrame() { hasFrame = true }
            override fun onPlayerError(error: PlaybackException) {
                android.util.Log.w("WeTubePreview", "Playback error code=${error.errorCode} cause=${error.cause?.javaClass?.simpleName}")
                source = null
                if (attempt == 0) attempt++
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                buffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_ENDED) source = null
            }
        }
        player.addListener(listener)
        player.volume = if (muted) 0f else 1f
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false).build()
        val factory = DefaultMediaSourceFactory(DefaultHttpDataSource.Factory().setUserAgent("Mozilla/5.0"))
        val videoSource = factory.createMediaSource(MediaItem.fromUri(stream.url))
        val mediaSource = stream.audioUrl?.let { audio ->
            androidx.media3.exoplayer.source.MergingMediaSource(videoSource, factory.createMediaSource(MediaItem.fromUri(audio)))
        } ?: videoSource
        player.setMediaSource(mediaSource)
        player.prepare()
        player.play()
        onDispose {
            player.removeListener(listener)
            player.release()
            restoreMainPlayback()
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        key(player) { AndroidView(
            factory = { viewContext ->
                TextureView(viewContext).also {
                    it.alpha = 0f
                    player.setVideoTextureView(it)
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                view.alpha = if (hasFrame) 1f else 0f
                applyPreviewCrop(view, videoRatio)
                (view.tag as? android.view.View.OnLayoutChangeListener)?.let(view::removeOnLayoutChangeListener)
                val listener = android.view.View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> applyPreviewCrop(view, videoRatio) }
                view.tag = listener
                view.addOnLayoutChangeListener(listener)
            },
        ) }
        if (!hasFrame || buffering) PreviewLoadingIndicator()
        PreviewTimeline(player, video.durationSeconds)
        IconButton({ muted = !muted }, Modifier.align(Alignment.TopEnd).padding(4.dp).size(48.dp)
            .background(Color.Black.copy(alpha = .6f), CircleShape)) {
            Icon(if (muted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                stringResource(if (muted) R.string.preview_unmute else R.string.preview_mute),
                Modifier.size(22.dp), tint = Color.White)
        }
    }
}

private fun applyPreviewCrop(view: TextureView, ratio: Float) {
    if (view.width <= 0 || view.height <= 0) return
    val (x, y) = previewCropScale(ratio, view.width.toFloat() / view.height)
    view.setTransform(android.graphics.Matrix().apply { setScale(x, y, view.width / 2f, view.height / 2f) })
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun androidx.compose.foundation.layout.BoxScope.PreviewTimeline(player: Player, fallbackSeconds: Long) {
    var position by remember(player) { androidx.compose.runtime.mutableLongStateOf(0L) }
    var duration by remember(player) { androidx.compose.runtime.mutableLongStateOf(fallbackSeconds * 1000) }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0)
            duration = player.duration.takeIf { it > 0 } ?: fallbackSeconds * 1000
            delay(200)
        }
    }
    androidx.compose.material3.Text(dev.PLACEHOLDER.app.ui.component.formatDuration(duration / 1000),
        color = Color.White, style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 8.dp)
            .background(Color.Black.copy(alpha = .7f), androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp))
    androidx.compose.foundation.Canvas(Modifier.align(Alignment.BottomCenter)
        .fillMaxWidth().height(3.dp)) {
        drawRect(Color.White.copy(alpha = .35f))
        drawRect(Color.White, size = androidx.compose.ui.geometry.Size(size.width *
            (position.toFloat() / duration.coerceAtLeast(1)).coerceIn(0f, 1f), size.height))
    }
}
