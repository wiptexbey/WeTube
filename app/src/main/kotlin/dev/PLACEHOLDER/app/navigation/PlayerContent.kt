package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import dev.PLACEHOLDER.app.model.visibleRecommendations
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.PLACEHOLDER.app.media.PlaybackConnection
import dev.PLACEHOLDER.app.model.publicationLabel
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.VideoQuality
import dev.PLACEHOLDER.app.ui.component.VideoCard
import dev.PLACEHOLDER.app.ui.component.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest

@Composable
internal fun PlayerContent(
    playback: PlaybackConnection,
    saved: Boolean,
    onSave: () -> Unit,
    onQuality: (VideoQuality) -> Unit,
    fullscreen: Boolean = false,
    expandFrom: MiniFrame? = null,
    onFullscreen: () -> Unit = {},
    onBack: () -> Unit = {},
    relatedVideos: List<VideoItem> = emptyList(),
    hiddenRecommendations: Set<String> = emptySet(),
    recommendationActions: (VideoItem) -> List<Pair<String, () -> Unit>> = { emptyList() },
    onOpenVideo: (VideoItem) -> Unit = {},
    onSearchChannel: (String) -> Unit = {},
    onDownload: (VideoItem) -> Unit = {},
    onAddToPlaylist: (VideoItem) -> Unit = {},
    onComments: (VideoItem) -> Unit = {},
    onLike: (VideoItem) -> Unit = {},
    onOpenChannel: (String) -> Unit = {},
    playbackFailure: (@Composable () -> Unit)? = null,
) {
    val controller by playback.controller.collectAsStateWithLifecycle()
    val nextCountdown by playback.nextCountdown.collectAsStateWithLifecycle()
    val nextPreview by playback.nextPreview.collectAsStateWithLifecycle()
    val status by playback.status.collectAsStateWithLifecycle()
    val video = status.video ?: return
    val inPip by playback.inPictureInPicture.collectAsStateWithLifecycle()
    val queue by playback.queue.collectAsStateWithLifecycle()
    val options by playback.options.collectAsStateWithLifecycle()
    var controlsVisible by remember(video.id) { mutableStateOf(true) }
    var sponsorNoticeVisible by remember(video.id) { mutableStateOf(false) }
    LaunchedEffect(video.id) {
        playback.sponsorSkips.collectLatest {
            controlsVisible = false
            sponsorNoticeVisible = true
            delay(3_000)
            sponsorNoticeVisible = false
        }
    }
    var pinned by remember { mutableStateOf(false) }
    var screenLocked by remember(video.id, fullscreen) { mutableStateOf(false) }
    var lockTouch by remember { mutableIntStateOf(0) }
    var lockVisible by remember { mutableStateOf(false) }
    LaunchedEffect(screenLocked, lockTouch) {
        lockVisible = screenLocked
        if (screenLocked) { delay(3_000); lockVisible = false }
    }
    var seekEvent by remember(video.id) { mutableIntStateOf(0) }
    var rewind by remember(video.id) { mutableStateOf(false) }
    var speedBoost by remember(video.id) { mutableStateOf(false) }
    var showTranscript by remember(video.id) { mutableStateOf(false) }
    var zoom by remember(video.id) { mutableFloatStateOf(1f) }
    var zooming by remember(video.id) { mutableStateOf(false) }
    var collapse by remember { mutableFloatStateOf(0f) }
    var fullscreenDrag by remember { mutableFloatStateOf(0f) }
    val fullscreenGestureActive by remember { derivedStateOf { fullscreenDrag != 0f } }
    val expansion = remember { Animatable(if (expandFrom != null && !fullscreen && !inPip) 1f else 0f) }
    var expanding by remember { mutableStateOf(expansion.value > 0f) }
    val transition = { if (expanding) expansion.value else collapse }
    val collapsing by remember { derivedStateOf { collapse > 0f || expansion.value > 0f } }
    LaunchedEffect(Unit) {
        if (expanding) {
            expansion.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
            expanding = false
        }
    }
    val transcriptTracks = remember(video.id, playback.currentPlan) { playback.transcriptTracks(video.id) }
    LaunchedEffect(seekEvent) {
        if (seekEvent != 0) {
            delay(650)
            seekEvent = 0
        }
    }
    LaunchedEffect(status.playing, status.buffering, sponsorNoticeVisible, controlsVisible, pinned) {
        if (!status.playing && !status.buffering && !sponsorNoticeVisible) controlsVisible = true
        if (status.playing && controlsVisible && !pinned) {
            delay(4_000)
            controlsVisible = false
        }
    }
    WatchLayout(
        fullscreen || inPip,
        Modifier.playerSwipeDown(
            !fullscreen && !inPip && !screenLocked && !speedBoost && !pinned,
            onCollapse = if (status.hasVideoFrame) ({ collapse = it }) else null, action = onBack,
        ),
        collapse = if (status.hasVideoFrame) transition else ({ 0f }),
        fullscreenDrag = { fullscreenDrag },
        miniOrigin = if (expanding) expandFrom else null,
        videoRatio = status.aspectRatio,
     ) { surfaceModifier, fullscreenProgress ->
        BoxWithConstraints(
            surfaceModifier.background(Color.Black)
                .clipToBounds()
                .playerFullscreenSwipe(playbackFailure == null && !inPip && !screenLocked && !speedBoost && !pinned && zoom <= 1.01f,
                    fullscreen, { fullscreenDrag = it }, onFullscreen)
                .playerPinch(!inPip && !screenLocked && status.hasVideoFrame, zoom, { zoom = it }, { zooming = it })
                .pointerInput(controller, video.id, inPip, options.seekSeconds, screenLocked) {
                if (inPip) return@pointerInput
                if (screenLocked) {
                    detectTapGestures(onTap = { lockTouch++ })
                    return@pointerInput
                }
                var normalSpeed: Float? = null
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onPress = {
                        try {
                            tryAwaitRelease()
                        } finally {
                            val player = controller
                            val restore = normalSpeed
                            if (restore != null && player?.playbackParameters?.speed == 2f) {
                                player.setPlaybackSpeed(restore)
                            }
                            normalSpeed = null
                            speedBoost = false
                        }
                    },
                    onLongPress = {
                        controller?.takeIf { it.isPlaying && it.playbackParameters.speed < 2f }?.let { player ->
                            normalSpeed = player.playbackParameters.speed
                            player.setPlaybackSpeed(2f)
                            speedBoost = true
                        }
                    },
                    onDoubleTap = { offset ->
                        controller?.let { player ->
                            rewind = offset.x < size.width / 2f
                            val shift = options.seekSeconds * if (rewind) -1_000L else 1_000L
                            val end = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
                            player.seekTo((player.currentPosition + shift).coerceIn(0, end))
                            seekEvent++
                        }
                        controlsVisible = true
                    },
                )
            },
        ) {
            val containerRatio = maxWidth / maxHeight
            val ratio = status.aspectRatio.takeIf { it.isFinite() && it > 0 } ?: (16f / 9f)
            val fillZoom = maxOf(ratio / containerRatio, containerRatio / ratio).coerceIn(1f, 4f)
            LaunchedEffect(status.zoomToFill, fillZoom, inPip) {
                zoom = if (!inPip && status.zoomToFill) fillZoom else 1f
            }
            val fit = if (ratio >=
                containerRatio
            ) {
                Modifier.fillMaxWidth().aspectRatio(ratio)
            } else {
                Modifier.fillMaxHeight().aspectRatio(ratio)
            }
            if (queue.music) MusicArtwork(video, Modifier.fillMaxHeight(0.85f).aspectRatio(1f).align(Alignment.Center))
            else LocalPlaybackVideoSurface.current(
                fit.align(Alignment.Center).graphicsLayer { scaleX = zoom; scaleY = zoom }, status.playing)

            if (status.buffering && !status.hasVideoFrame && !queue.music) {
                Box(Modifier.fillMaxSize().background(Color.Black))
            }
            val captionBottom by androidx.compose.animation.core.animateDpAsState(
                if (controlsVisible && !inPip && !screenLocked) 64.dp else 8.dp,
                animationSpec = androidx.compose.animation.core.tween(180), label = "caption controls inset")
            if (options.captionLanguage != null && !collapsing) {
                PlaybackCaptions(playback, options.captionStyle,
                    Modifier.fillMaxSize().padding(horizontal = 12.dp).padding(bottom = captionBottom))
            }
            PlayerFade(
                visible = controlsVisible && nextCountdown == null && !inPip && !collapsing && !screenLocked && !fullscreenGestureActive,
            ) {
                PlaybackControls(
                    playback = playback,
                    fullscreen = fullscreen,
                    onFullscreen = onFullscreen,
                    onQuality = onQuality,
                    showTransport = !status.buffering,
                    onMenuVisibility = { pinned = it },
                    onLock = { screenLocked = true },
                )
            }
            if (!inPip && !collapsing && !screenLocked && nextCountdown == null && playbackFailure == null)
                CreatorCards(playback.currentPlan?.creatorCards.orEmpty(), { controller?.currentPosition ?: 0L }, onOpenVideo)
            if (!inPip && !collapsing) nextCountdown?.let { seconds ->
                NextVideoOverlay(nextPreview, seconds, playback::cancelNextCountdown, playback::playNextNow)
            }
            PlayerFade(screenLocked && lockVisible && !inPip, Modifier.align(Alignment.BottomCenter).padding(20.dp)) {
                IconButton({ screenLocked = false; controlsVisible = true },
                    Modifier.background(Color.Black.copy(alpha = 0.25f), CircleShape)) {
                    Icon(Icons.Default.Lock, tr("ui_732a9a493553"), tint = Color.White.copy(alpha = 0.85f))
                }
            }
            if (!inPip) {
                PlayerFade(zooming, Modifier.align(Alignment.TopCenter).padding(top = 16.dp)) {
                    Text(
                        if (zoom <= 1.01f) tr("ui_6e9758fd33f0") else "%.1f×".format(zoom),
                        color = Color.White,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.25f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                PlayerFade(speedBoost, Modifier.align(Alignment.TopCenter).padding(top = 16.dp)) {
                    Text(
                        "2×", color = Color.White,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.25f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
                if (status.buffering && status.error == null) {
                    PlaybackWaiting(true, Modifier.align(Alignment.Center))
                }
                PlayerFade(
                    seekEvent != 0,
                    Modifier.align(if (rewind) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 16.dp),
                ) {
                    Text(
                        if (rewind) "−${options.seekSeconds} sn" else "+${options.seekSeconds} sn",
                        Modifier.background(Color.Black.copy(alpha = 0.25f), CircleShape)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        color = Color.White,
                    )
                }
            }
            if (!inPip && !collapsing) SponsorSkipNotice(sponsorNoticeVisible, {
                sponsorNoticeVisible = false
                playback.undoSponsorSkip()
            }, Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 12.dp))
            if (playbackFailure != null) Box(Modifier.fillMaxSize().background(Color.Black)
                .pointerInput(playbackFailure) { detectTapGestures { } }) { playbackFailure() }
        }
        if (!inPip) {
            val plan = playback.currentPlan
            val planRelated by playback.relatedVideos.collectAsStateWithLifecycle()
            val upcoming = remember(relatedVideos, planRelated, video.id, hiddenRecommendations) {
                planRelated.visibleRecommendations(hiddenRecommendations)
                    .ifEmpty { relatedVideos.visibleRecommendations(hiddenRecommendations) }
                    .filter { it.id != video.id && (plan?.isLive == true || video.isLive || !it.isLive) }.distinctBy { it.id }
            }
            val detailsScroll = key(video.id) { rememberLazyListState() }
            val relatedStatus by playback.relatedStatus.collectAsStateWithLifecycle()
            LaunchedEffect(video.id, upcoming.size, relatedStatus, status.buffering, status.offline) {
                if (relatedStatus.loading || relatedStatus.failed || !relatedStatus.hasMore || status.buffering || status.offline) return@LaunchedEffect
                androidx.compose.runtime.snapshotFlow {
                    val layout = detailsScroll.layoutInfo
                    layout.totalItemsCount > 0 && (layout.visibleItemsInfo.lastOrNull()?.index ?: -1) >= layout.totalItemsCount - 6
                }.collect { nearEnd -> if (nearEnd) playback.loadMoreRelated() }
            }
            dev.PLACEHOLDER.app.ui.component.PrefetchVideoCovers(upcoming, detailsScroll, !status.buffering)
            androidx.compose.runtime.CompositionLocalProvider(dev.PLACEHOLDER.app.ui.component.LocalArtworkScrollState provides detailsScroll) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).graphicsLayer {
                    alpha = (1f - transition() * 3f).coerceAtLeast(0f) * (1f - fullscreenProgress())
                },
                state = detailsScroll,
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                item(key = "details", contentType = "details") {
                    VideoDetails(
                        video, plan, status.offline, saved, onSave, onSearchChannel,
                        onOpenChannel, onDownload, onAddToPlaylist, onLike, onComments,
                        onTranscript = if (transcriptTracks.isEmpty()) null else ({ showTranscript = true }),
                        sharePositionMs = controller?.takeUnless { plan?.isLive == true || video.isLive }
                            ?.let { player -> { player.currentPosition } },
                    ) { position -> controller?.seekTo(position) }
                }
                if (upcoming.isNotEmpty()) {
                    item(key = "upcoming-heading", contentType = "heading") { UpcomingHeading() }
                    items(upcoming, key = { "upcoming:${it.id}" }, contentType = { "video" }) { next ->
                        Column(Modifier.animateItem()) {
                            VideoCard(
                                next, { onOpenVideo(next) }, Modifier.padding(horizontal = 16.dp),
                                actions = recommendationActions(next),
                            )
                        }
                    }
                }
                if (relatedStatus.loading && !status.offline) item("related-loading", contentType = "loading") {
                    dev.PLACEHOLDER.app.ui.component.VideoSkeleton(Modifier.padding(horizontal = 16.dp))
                }
                if (relatedStatus.failed) item("related-retry", contentType = "action") {
                    TextButton(onClick = playback::loadMoreRelated, modifier = Modifier.fillMaxWidth()) { Text(tr("ui_7ba41f54b2fe")) }
                }
            }
            }
        }
    }
    if (showTranscript && transcriptTracks.isNotEmpty() && !fullscreen && !inPip) {
        TranscriptSheet(playback, video.id, transcriptTracks) { showTranscript = false }
    }
}

@Composable
private fun SponsorSkipNotice(visible: Boolean, onUndo: () -> Unit, modifier: Modifier) {
    PlayerFade(visible, modifier) {
        Row(Modifier.background(Color(0xDD252528), RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(androidx.compose.ui.res.stringResource(dev.PLACEHOLDER.app.R.string.sponsor_skipped),
                color = Color.White, style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = onUndo, modifier = Modifier.height(36.dp),
                shape = RoundedCornerShape(10.dp),
                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                    containerColor = Color.White, contentColor = Color(0xFF202024)),
                contentPadding = PaddingValues(horizontal = 10.dp)) {
                Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.padding(end = 4.dp).size(16.dp))
                Text(tr("ui_78f0bc80e2b8"),
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun WatchLayout(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    collapse: () -> Float = { 0f },
    fullscreenDrag: () -> Float = { 0f },
    videoRatio: Float = 16f / 9f,
    miniOrigin: MiniFrame? = null,
    content: @Composable ColumnScope.(Modifier, () -> Float) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fullHeight = maxHeight
        val inlineHeight = inlinePlayerHeight(maxWidth, fullHeight)
        val ratio = videoRatio.takeIf { it.isFinite() && it > 0f } ?: (16f / 9f)
        val miniWidth = miniOrigin?.width ?: miniWindowWidth((maxWidth - 20.dp).coerceAtLeast(1.dp),
            (maxHeight - 80.dp).coerceAtLeast(1.dp), ratio, false)
        val miniHeight = miniWidth / ratio
        val imageWidth = minOf(maxWidth, inlineHeight * ratio).coerceAtLeast(1.dp)
        val imageHeight = imageWidth / ratio
        val insetX = (maxWidth - imageWidth) / 2
        val insetY = (inlineHeight - imageHeight) / 2
        val targetScale = miniWidth / imageWidth
        val targetX = miniOrigin?.left ?: (maxWidth - miniWidth - 10.dp).coerceAtLeast(0.dp)
        val targetY = miniOrigin?.top ?: (maxHeight - miniHeight - 70.dp).coerceAtLeast(0.dp)
        val background = MaterialTheme.colorScheme.surface
        Column(modifier.fillMaxSize().drawBehind {
            drawRect(background.copy(alpha = (1f - collapse() * 3f).coerceAtLeast(0f)))
        }) {
            val gestureFinished by remember(fullscreenDrag) { derivedStateOf { kotlin.math.abs(fullscreenDrag()) >= 0.99f } }
            val expansion = androidx.compose.animation.core.animateFloatAsState(if (expanded) 1f else 0f,
                animationSpec = if (gestureFinished) androidx.compose.animation.core.snap()
                    else tween(240, easing = FastOutSlowInEasing), label = "fullscreen expansion")
            val shownExpansion = remember(expanded, fullscreenDrag, expansion) {
                { if (fullscreenDrag() != 0f) fullscreenExpansion(expanded, fullscreenDrag()) else expansion.value }
            }
            val video = run {
                Modifier.fillMaxWidth().layout { measurable, constraints ->
                    val height = (inlineHeight.toPx() + (fullHeight - inlineHeight).toPx() * shownExpansion())
                        .toInt().coerceIn(0, constraints.maxHeight)
                    val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                    layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
                }.zIndex(1f).graphicsLayer {
                    val progress = collapse().coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = 1f + (targetScale - 1f) * progress
                    scaleY = scaleX
                    translationX = (targetX - insetX * targetScale).toPx() * progress
                    translationY = (targetY - insetY * targetScale).toPx() * progress
                }.drawWithContent {
                    val progress = collapse().coerceIn(0f, 1f)
                    val horizontal = insetX.toPx() * progress
                    val vertical = insetY.toPx() * progress
                    clipRect(horizontal, vertical, size.width - horizontal, size.height - vertical) {
                        this@drawWithContent.drawContent()
                    }
                }
            }
            content(video, shownExpansion)
        }
    }
}

internal fun inlinePlayerHeight(width: Dp, height: Dp): Dp = minOf(width * (9f / 16f), height * 0.60f)

@Composable
private fun Modifier.playerPinch(
    enabled: Boolean,
    zoom: Float,
    setZoom: (Float) -> Unit,
    setActive: (Boolean) -> Unit,
): Modifier {
    val currentZoom by rememberUpdatedState(zoom)
    val changeZoom by rememberUpdatedState(setZoom)
    val changeActive by rememberUpdatedState(setActive)
    return pointerInput(enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var pinching = false
            var gestureZoom = currentZoom
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.count { it.pressed } >= 2) {
                        pinching = true
                        changeActive(true)
                        gestureZoom = playerZoom(gestureZoom, event.calculateZoom())
                        changeZoom(gestureZoom)
                    }
                    if (pinching) event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            } finally {
                changeActive(false)
            }
        }
    }
}

internal fun playerZoom(current: Float, factor: Float): Float =
    if (!factor.isFinite() || factor <= 0f) current else (current * factor).coerceIn(1f, 4f)

@Composable
private fun Modifier.playerFullscreenSwipe(
    enabled: Boolean,
    fullscreen: Boolean,
    onProgress: (Float) -> Unit,
    onToggle: () -> Unit,
): Modifier {
    val progress by rememberUpdatedState(onProgress)
    val toggle by rememberUpdatedState(onToggle)
    val scope = rememberCoroutineScope()
    var settling by remember { mutableStateOf<Job?>(null) }
    LaunchedEffect(enabled, fullscreen) { settling?.cancel(); progress(0f) }
    return pointerInput(enabled, fullscreen) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!playerDismissRegion(down.position.y / size.height)) return@awaitEachGesture
            settling?.cancel()
            val direction = if (fullscreen) 1f else -1f
            val range = (size.height * 0.65f).coerceAtLeast(1f)
            var distance = 0f
            fun move(value: Float) { progress((value / range).coerceIn(0f, 0.45f) * -direction) }
            val velocity = VelocityTracker()
            velocity.addPosition(down.uptimeMillis, down.position)
            val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                if (overSlop * direction > 0) {
                    distance = overSlop * direction
                    move(distance)
                    change.consume()
                }
            }
            if (drag == null) { progress(0f); return@awaitEachGesture }
            val completed = verticalDrag(drag.id) { change ->
                distance = (distance + change.positionChange().y * direction).coerceAtLeast(0f)
                move(distance)
                velocity.addPosition(change.uptimeMillis, change.position)
                change.consume()
            }
            val commit = completed && shouldToggleFullscreen(distance / density, velocity.calculateVelocity().y * direction / density)
            if (commit) {
                settling = scope.launch {
                    animate((distance / range).coerceIn(0f, 0.45f), 1f,
                        animationSpec = tween(180, easing = FastOutSlowInEasing)) { value, _ -> progress(value * -direction) }
                    androidx.compose.runtime.withFrameNanos { }
                    toggle()
                }
            } else settling = scope.launch {
                animate(distance, 0f, animationSpec = spring(dampingRatio = 1f, stiffness = 500f)) { value, _ -> move(value) }
                progress(0f)
            }
        }
    }
}

internal fun shouldToggleFullscreen(distanceDp: Float, velocityDp: Float): Boolean =
    distanceDp >= 64f || (distanceDp >= 24f && velocityDp >= 700f)

internal fun fullscreenExpansion(fullscreen: Boolean, drag: Float): Float =
    ((if (fullscreen) 1f else 0f) + if (drag.isFinite()) drag else 0f).coerceIn(0f, 1f)

@Composable
internal fun Modifier.playerSwipeDown(
    enabled: Boolean,
    upward: Boolean = false,
    lowerStartOnly: Boolean = false,
    onCollapse: ((Float) -> Unit)? = null,
    action: () -> Unit,
): Modifier {
    val onDismiss by rememberUpdatedState(action)
    val reportCollapse by rememberUpdatedState(onCollapse)
    var offset by remember { mutableFloatStateOf(0f) }
    var settling by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(enabled) { if (!enabled) { settling?.cancel(); offset = 0f } }
    return graphicsLayer {
        if (onCollapse != null) return@graphicsLayer
        val progress = (offset / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
        translationY = if (upward) -offset else offset
        scaleX = if (upward) 1f else 1f - progress * 0.12f
        scaleY = scaleX
        alpha = (1f - progress * 1.5f).coerceAtLeast(0f)
    }.pointerInput(enabled, upward, lowerStartOnly) {
        if (!enabled) return@pointerInput
        fun move(value: Float) {
            offset = value
            reportCollapse?.invoke((value / (size.height * 0.72f).coerceAtLeast(1f)).coerceIn(0f, 1f))
        }
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (lowerStartOnly && !playerDismissRegion(down.position.y / size.height)) return@awaitEachGesture
            settling?.cancel()
            var distance = 0f
            val velocity = VelocityTracker()
            velocity.addPosition(down.uptimeMillis, down.position)
            val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                val directedSlop = if (upward) -overSlop else overSlop
                if (directedSlop > 0) {
                    distance = directedSlop
                    move(distance)
                    change.consume()
                }
            }
            if (drag == null) {
                settling = scope.launch {
                    animate(offset, 0f, animationSpec = spring(dampingRatio = 1f, stiffness = 650f)) { value, _ ->
                        move(value)
                    }
                }
                return@awaitEachGesture
            }
            val completed = verticalDrag(drag.id) { change ->
                val delta = change.positionChange().y * if (upward) -1 else 1
                distance = (distance + delta).coerceAtLeast(0f)
                move(distance.coerceAtMost(size.height.toFloat() * 2))
                velocity.addPosition(change.uptimeMillis, change.position)
                change.consume()
            }
            val speed = velocity.calculateVelocity().y * if (upward) -1 else 1
            val dismiss = completed && shouldDismissPlayer(distance / density, speed / density)
            settling = scope.launch {
                val target = if (dismiss) maxOf(offset, size.height * 0.72f) else 0f
                animate(offset, target,
                    animationSpec = if (dismiss) tween(220, easing = FastOutSlowInEasing)
                    else spring(dampingRatio = 1f, stiffness = 400f)) { value, _ -> move(value) }
                if (dismiss) onDismiss()
                if (!dismiss || reportCollapse == null) move(0f)
            }
        }
    }
}

internal fun shouldDismissPlayer(distanceDp: Float, velocityDp: Float): Boolean =
    distanceDp >= 80f || (distanceDp >= 24f && velocityDp >= 700f)

internal fun playerDismissRegion(yFraction: Float): Boolean = yFraction in 0.12f..0.88f

@Composable
internal fun VideoDetails(
    video: VideoItem,
    plan: PlaybackPlan?,
    offline: Boolean,
    saved: Boolean,
    onSave: () -> Unit,
    onSearchChannel: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onDownload: (VideoItem) -> Unit,
    onAddToPlaylist: (VideoItem) -> Unit,
    onLike: (VideoItem) -> Unit,
    onComments: (VideoItem) -> Unit,
    onTranscript: (() -> Unit)? = null,
    sharePositionMs: (() -> Long)? = null,
    onSeek: (Long) -> Unit,
) {
    var expanded by remember(video.id) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val linkContext = androidx.compose.ui.platform.LocalContext.current
    Column(
        Modifier.fillMaxWidth().animateContentSize().padding(horizontal = 8.dp, vertical = 8.dp)
            .background(
                colors.surface,
                MaterialTheme.shapes.large,
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable {
                expanded = !expanded
            },
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                video.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                if (expanded) tr("ui_df65739f4926") else tr("ui_4ea3aef68186"),
                Modifier.padding(start = 8.dp, top = 2.dp),
            )
        }
        val details = buildList {
            if (video.viewCount >= 0) add(tr("ui_ea962e76dd58").format(video.viewCount))
            if (video.durationSeconds > 0) add(formatDuration(video.durationSeconds))
            if (offline) add(tr("ui_cf6cb23c8c18"))
            if (video.isLive || plan?.isLive == true) add(tr("ui_4bdbc2a805e8"))
        }.joinToString(" · ")
        if (details.isNotEmpty()) {
            Text(
                details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        publicationLabel(video)?.let { date ->
            Text(date, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(modifier = Modifier.weight(1f), onClick = {
            val channelUrl =
                plan?.channelUrl ?: video.channelUrl
            if (channelUrl !=
                null
            ) {
                onOpenChannel(channelUrl)
            } else {
                onSearchChannel(video.channel)
            }
        }, contentPadding = PaddingValues(end = 12.dp, top = 6.dp, bottom = 6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(colors.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    val avatar = video.channelAvatarUrl
                    if (avatar != null) {
                        AsyncImage(avatar, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Icon(WiIcons.Profile, null, Modifier.size(18.dp), tint = colors.onSecondaryContainer)
                    }
                }
                Text(
                    video.channel,
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        LocalSubscribeButton(plan?.channelUrl ?: video.channelUrl, video.channel)
        }
        VideoActions(
            video, saved, !offline, onLike, onComments, { onSave() }, onDownload, onAddToPlaylist, sharePositionMs,
        )
        if (expanded) {
            publicationLabel(video, detailed = true)?.let { date ->
                Text(tr("ui_7a86bc46275a", date), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodyMedium)
            }
            if (onTranscript != null) {
                TextButton(onTranscript) { Text(tr("ui_b6ed01bfe63d")) }
            }
            if (!plan?.description.isNullOrBlank()) {
                SelectionContainer {
                    Text(
                        remember(video.id, plan.description, colors.primary, linkContext) {
                            descriptionLinks(plan.description, colors.primary, video.id) { url ->
                                val position = dev.PLACEHOLDER.app.innertube.VideoAddress.startMillis(url)
                                if (position != null && dev.PLACEHOLDER.app.innertube.VideoAddress.id(url) == video.id) onSeek(position)
                                else linkContext.openWebLink(url)
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
            plan?.chapters?.forEach { chapter ->
                TextButton(onClick = {
                    onSeek(chapter.startSeconds * 1_000)
                }) { Text("${formatDuration(chapter.startSeconds)}  ${chapter.title}") }
            }
            Text(
                tr("ui_b6b21ab5470d"),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 14.dp),
            )
            Text(
                video.url,
                style = MaterialTheme.typography.bodySmall,
                color = colors.primary,
                modifier = Modifier.padding(top = 4.dp).clickable { linkContext.openWebLink(video.url) },
            )
        }
    }
}
