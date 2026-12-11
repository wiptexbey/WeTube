package dev.PLACEHOLDER.app.navigation

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.PLACEHOLDER.app.VideoAppViewModel
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.ui.component.VideoArtwork
import dev.PLACEHOLDER.app.common.UiText.text as tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
internal fun ChannelShortsViewer(videos: List<VideoItem>, initialId: String, model: VideoAppViewModel,
    back: () -> Unit, onMore: () -> Unit, hasMore: Boolean, onLike: (VideoItem) -> Unit,
    onComments: (VideoItem) -> Unit, onSave: (VideoItem) -> Unit, savedIds: Set<String>, visible: Boolean) {
    if (videos.isEmpty()) return
    val pager = rememberPagerState(initialPage = videos.indexOfFirst { it.id == initialId }.coerceAtLeast(0), pageCount = { videos.size })
    val status by model.playback.status.collectAsStateWithLifecycle()
    val opening by model.openState.collectAsStateWithLifecycle()
    val currentVideos by rememberUpdatedState(videos)
    val loadMore by rememberUpdatedState(onMore)
    val canLoadMore by rememberUpdatedState(hasMore)
    val context = LocalContext.current
    LaunchedEffect(pager, initialId, visible) {
        if (!visible) return@LaunchedEffect
        // A newly opened Short must override the pager position restored by navigation.
        pager.scrollToPage(currentVideos.indexOfFirst { it.id == initialId }.coerceAtLeast(0))
        snapshotFlow { pager.settledPage }.distinctUntilChanged().collect { page ->
            currentVideos.getOrNull(page)?.let(model::openShort)
            model.prepareShortWindow(currentVideos, page)
        }
    }
    LaunchedEffect(pager.settledPage, videos.size, visible) {
        if (visible && canLoadMore && pager.settledPage >= videos.size - 3) loadMore()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { model.playback.controller.value?.pause() }
    // Shorts loop locally; the main player's queue never advances behind this pager.
    DisposableEffect(visible) {
        if (!visible) model.playback.controller.value?.pause()
        onDispose { }
    }
    Box(Modifier.fillMaxSize().background(Color.Black).navigationBarsPadding()) {
        VerticalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1, key = { videos[it].id }) { page ->
            val video = videos[page]
            val active = visible && page == pager.settledPage && status.video?.id == video.id
            val liked = localVideoLiked(video.id)
            val currentLiked by rememberUpdatedState(liked)
            val likeAction by rememberUpdatedState(onLike)
            val heart = remember(video.id) { androidx.compose.animation.core.Animatable(0f) }
            val scope = rememberCoroutineScope()
            BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().pointerInput(video.id, active) {
                detectTapGestures(
                    onTap = { if (active) model.playback.toggle() },
                    onDoubleTap = {
                        if (active) {
                            if (!currentLiked) likeAction(video)
                            scope.launch {
                                heart.snapTo(1f)
                                delay(350)
                                heart.animateTo(0f, androidx.compose.animation.core.tween(250))
                            }
                        }
                    },
                )
            }) {
                // Attach before the first frame; waiting for it prevents the decoder from rendering.
                if (active) {
                    val ratio = status.aspectRatio.takeIf { it.isFinite() && it > 0 } ?: (9f / 16f)
                    val fit = if (ratio >= maxWidth / maxHeight) Modifier.fillMaxWidth().aspectRatio(ratio)
                        else Modifier.fillMaxHeight().aspectRatio(ratio)
                    LocalPlaybackVideoSurface.current(fit.align(Alignment.Center), status.playing)
                }
                if (!active || !status.hasVideoFrame) VideoArtwork(video.thumbnailUrl, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.6f to Color.Transparent, 1f to Color.Black.copy(alpha = .75f))))
                val error = if (page == pager.settledPage) opening.error ?: status.error?.takeIf { status.video?.id == video.id } else null
                if (error != null) Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(tr("ui_609c4f5916f2"), color = Color.White)
                    IconButton({ model.openShort(video, refresh = true) }) { Icon(WiIcons.Refresh, tr("ui_7ba41f54b2fe"), tint = Color.White) }
                } else if (page == pager.settledPage && (!active || status.buffering)) Box(Modifier.align(Alignment.Center)) { PreviewLoadingIndicator() }
                if (active && !status.playing && !status.buffering && error == null) Icon(WiIcons.Play, null, Modifier.align(Alignment.Center).size(48.dp), tint = Color.White)
                Column(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, end = 76.dp, bottom = 30.dp)) {
                    Text(video.channel, color = Color.White, style = MaterialTheme.typography.titleSmall)
                    Text(video.title, color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                }
                Column(Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton({ onLike(video) }) { Icon(if (liked) WiIcons.Liked else WiIcons.Like, tr("ui_86145fbd1098"), tint = Color.White, modifier = Modifier.size(28.dp)) }
                    IconButton({ onComments(video) }) { Icon(WiIcons.Comment, tr("ui_d4c0de2d9200"), tint = Color.White, modifier = Modifier.size(28.dp)) }
                    IconButton({ context.openExternalSafely(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, video.url) }, null)) }) {
                        Icon(WiIcons.Share, tr("ui_474eee76d12b"), tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    IconButton({ onSave(video) }) { Icon(if (video.id in savedIds) WiIcons.Saved else WiIcons.Bookmark, tr("ui_05fa4daffc06"), tint = Color.White, modifier = Modifier.size(28.dp)) }
                    AccountAvatar(video.channel, video.channelAvatarUrl, Modifier.size(36.dp).align(Alignment.CenterHorizontally))
                }
                Icon(WiIcons.Liked, null, Modifier.align(Alignment.Center).size(88.dp).graphicsLayer {
                    alpha = heart.value
                    scaleX = .8f + .2f * heart.value
                    scaleY = scaleX
                }, tint = Color.White)
                if (active) ShortsTimeline(model, video.id)
            }
        }
        IconButton(back, Modifier.align(Alignment.TopStart).padding(8.dp)) { Icon(WiIcons.Back, tr("ui_4928cfc92f64"), tint = Color.White) }
    }
}

@Composable
private fun BoxScope.ShortsTimeline(model: VideoAppViewModel, id: String) {
    var position by remember(id) { mutableLongStateOf(0) }
    var duration by remember(id) { mutableLongStateOf(0) }
    LaunchedEffect(id) {
        while (true) {
            model.playback.controller.value?.let { player ->
                position = player.currentPosition.coerceAtLeast(0)
                duration = player.duration.coerceAtLeast(0)
            }
            delay(200)
        }
    }
    if (duration > 0) LinearProgressIndicator(progress = { (position.toFloat() / duration).coerceIn(0f, 1f) },
        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp), color = Color.White, trackColor = Color.White.copy(alpha = .25f))
}

@Composable
internal fun ChannelShortsSkeleton() {
    val pulse = dev.PLACEHOLDER.app.ui.component.rememberSkeletonPulse()
    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(2) {
            Column(Modifier.weight(1f)) {
                dev.PLACEHOLDER.app.ui.component.SkeletonLine(pulse, Modifier.fillMaxWidth().aspectRatio(9f / 16f))
                Spacer(Modifier.height(8.dp))
                dev.PLACEHOLDER.app.ui.component.SkeletonLine(pulse, Modifier.fillMaxWidth(.85f).height(12.dp))
            }
        }
    }
}
