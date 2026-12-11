package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.abs
import dev.PLACEHOLDER.app.media.PlaybackConnection
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
internal fun FloatingMiniPlayer(playback: PlaybackConnection, open: (MiniFrame) -> Unit, close: () -> Unit) {
    val status by playback.status.collectAsStateWithLifecycle()
    val controller by playback.controller.collectAsStateWithLifecycle()
    val queue by playback.queue.collectAsStateWithLifecycle()
    val video = status.video ?: return
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var x by remember { mutableFloatStateOf(1f) }
    var y by remember { mutableFloatStateOf(1f) }
    var large by remember { mutableStateOf(false) }
    var hidden by remember { mutableIntStateOf(0) }
    var resumeOnRestore by remember { mutableStateOf(false) }
    var resizeAnchor by remember { mutableStateOf<Offset?>(null) }
    var settling by remember { mutableStateOf<Job?>(null) }
    val entry = remember(video.id) { Animatable(1f) }
    BoxWithConstraints(
        Modifier.fillMaxSize().safeDrawingPadding().padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 70.dp),
    ) {
        val ratio = if (queue.music) 1f else status.aspectRatio.takeIf { it.isFinite() && it > 0f } ?: (16f / 9f)
        val targetWidth = miniWindowWidth(maxWidth, maxHeight, ratio, large)
        val width by animateDpAsState(targetWidth, spring(dampingRatio = 1f), label = "mini size")
        val height = width / ratio
        val maxX = with(density) { (maxWidth - width).toPx().coerceAtLeast(1f) }
        val maxY = with(density) { (maxHeight - height).toPx().coerceAtLeast(1f) }
        val widthPx = with(density) { width.toPx() }
        val resize by rememberUpdatedState<(Boolean) -> Unit>({ value ->
            if (large != value) {
                settling?.cancel()
                resizeAnchor = Offset(x * maxX, y * maxY)
                large = value
            }
        })
        fun settle(target: Offset = miniDock(x, y, large)) {
            settling?.cancel()
            val start = Offset(x, y)
            settling = scope.launch {
                animate(0f, 1f, animationSpec = spring<Float>(dampingRatio = 1f, stiffness = 450f)) { value, _ ->
                    val position = lerp(start, target, value)
                    x = position.x
                    y = position.y
                }
            }
        }
        LaunchedEffect(maxX, maxY) {
            resizeAnchor?.let { anchor ->
                x = (anchor.x / maxX).coerceIn(0f, 1f)
                y = (anchor.y / maxY).coerceIn(0f, 1f)
            }
        }
        fun hide(side: Int) {
            settling?.cancel()
            resumeOnRestore = controller?.isPlaying == true
            controller?.pause()
            val start = x
            val target = if (side < 0) -widthPx / maxX else 1f + widthPx / maxX
            settling = scope.launch {
                animate(0f, 1f, animationSpec = tween<Float>(200)) { progress, _ ->
                    x = start + (target - start) * progress
                }
                hidden = side
                x = if (side < 0) 0f else 1f
                y = y.coerceIn(0f, 1f)
            }
        }
        fun restore() {
            scope.launch {
                entry.snapTo(0f)
                hidden = 0
                settle()
                if (resumeOnRestore) controller?.play()
                resumeOnRestore = false
                entry.animateTo(1f, tween(180))
            }
        }
        if (hidden != 0) {
            IconButton(
                ::restore,
                Modifier.offset {
                    val edgeX = if (hidden < 0) 0f else with(density) { (maxWidth - 44.dp).toPx() }
                    val edgeY = y * maxY + with(density) { (height / 2 - 22.dp).toPx() }
                    androidx.compose.ui.unit.IntOffset(edgeX.roundToInt(), edgeY.coerceAtLeast(0f).roundToInt())
                }.pointerInput(hidden) {
                    var travel = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { travel = 0f },
                        onDragEnd = { if (travel > 16.dp.toPx()) restore() },
                    ) { change, delta ->
                        change.consume()
                        travel += delta * if (hidden < 0) 1 else -1
                    }
                }
                    .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape),
            ) {
                Icon(WiIcons.Back, tr("ui_adb164c7d4ec"),
                    Modifier.graphicsLayer { rotationZ = if (hidden < 0) 180f else 0f })
            }
        } else {
            val shape = MaterialTheme.shapes.medium
            Box(
                Modifier.offset {
                    val anchor = resizeAnchor
                    val left = anchor?.x?.coerceIn(0f, maxX) ?: (x * maxX)
                    val top = anchor?.y?.coerceIn(0f, maxY) ?: (y * maxY)
                    androidx.compose.ui.unit.IntOffset(left.roundToInt(), top.roundToInt())
                }.width(width).height(height)
                    .graphicsLayer {
                        alpha = entry.value
                        scaleX = 0.92f + entry.value * 0.08f
                        scaleY = scaleX
                        translationY = (1f - entry.value) * 16.dp.toPx()
                    }
                    .shadow(8.dp, shape).clip(shape).background(Color.Black)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            var zoom = 1f
                            var pinching = false
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.count { it.pressed } >= 2) {
                                    pinching = true
                                    zoom *= event.calculateZoom()
                                    if (zoom > 1.15f) resize(true)
                                    if (zoom < 0.85f) resize(false)
                                }
                                if (pinching) event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                    .pointerInput(maxX, maxY, widthPx) {
                        var verticalTravel = 0f
                        var horizontalTravel = 0f
                        var startX = x
                        detectDragGestures(
                            onDragStart = {
                                settling?.cancel()
                                resizeAnchor = null
                                verticalTravel = 0f
                                horizontalTravel = 0f
                                startX = x
                            },
                            onDragCancel = { settle() },
                            onDragEnd = {
                                val side = miniSideSwipe(horizontalTravel / density.density, verticalTravel / density.density, startX)
                                    .takeUnless { it == 0 } ?: when {
                                    startX < 0.5f && x * maxX < -widthPx * 0.45f -> -1
                                    startX >= 0.5f && x * maxX > maxX + widthPx * 0.45f -> 1
                                    else -> 0
                                }
                                if (side != 0) hide(side)
                                else settle(miniDock(x, y, large, verticalTravel / density.density))
                            },
                        ) { change, delta ->
                            change.consume()
                            verticalTravel += delta.y
                            horizontalTravel += delta.x
                            val overflow = widthPx * 0.6f / maxX
                            x = (x + delta.x / maxX).coerceIn(-overflow, 1f + overflow)
                            y = (y + delta.y / maxY).coerceIn(0f, 1f)
                        }
                    }
                    .pointerInput(open, maxWidth, maxHeight, width, height) {
                        detectTapGestures(
                            onTap = { open(miniFrame(x, y, maxWidth, maxHeight, width, height)) },
                            onDoubleTap = { resize(!large) },
                        )
                    },
            ) {
                if (queue.music) MusicArtwork(video, Modifier.fillMaxSize())
                else LocalPlaybackVideoSurface.current(Modifier.fillMaxSize(), status.playing)
                if (status.buffering) PlaybackWaiting(true, Modifier.align(Alignment.Center))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiniControl(if (status.playing) WiIcons.Pause else WiIcons.Play,
                        if (status.playing) tr("ui_37568733f25e") else tr("ui_6025c18889fc"), playback::toggle)
                    MiniControl(WiIcons.Close, tr("ui_20861cc8eb56"), {
                        scope.launch { entry.animateTo(0f, tween(160)); close() }
                    })
                }
            }
        }
    }
}

internal data class MiniFrame(val left: Dp, val top: Dp, val width: Dp, val height: Dp)

internal fun miniFrame(x: Float, y: Float, boundsWidth: Dp, boundsHeight: Dp, width: Dp, height: Dp) =
    MiniFrame(
        10.dp + (boundsWidth - width).coerceAtLeast(0.dp) * x.coerceIn(0f, 1f),
        10.dp + (boundsHeight - height).coerceAtLeast(0.dp) * y.coerceIn(0f, 1f),
        width, height,
    )

internal fun miniSideSwipe(horizontalDp: Float, verticalDp: Float, startX: Float): Int =
    if (abs(horizontalDp) >= 24f && abs(horizontalDp) > abs(verticalDp) * 1.3f) {
        when {
            startX < 0.5f && horizontalDp < 0f -> -1
            startX >= 0.5f && horizontalDp > 0f -> 1
            else -> 0
        }
    } else 0

internal fun miniDock(x: Float, y: Float, free: Boolean = false, verticalMotionDp: Float = 0f): Offset =
    if (free) Offset(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
    else Offset(if (x < 0.5f) 0f else 1f, when {
        verticalMotionDp <= -12f -> 0f
        verticalMotionDp >= 12f -> 1f
        y < 0.5f -> 0f
        else -> 1f
    })

internal fun miniWindowWidth(
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    ratio: Float,
    large: Boolean,
): androidx.compose.ui.unit.Dp = minOf(
    if (large) width * 0.96f else 204.dp, width, height * (if (large) 0.8f else 0.5f) * ratio,
)

@Composable
private fun MiniControl(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, click: () -> Unit) {
    IconButton(click, Modifier.size(44.dp)) {
        Box(Modifier.size(28.dp).background(Color.Black.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center) {
            Icon(icon, label, Modifier.size(18.dp), tint = Color.White)
        }
    }
}
