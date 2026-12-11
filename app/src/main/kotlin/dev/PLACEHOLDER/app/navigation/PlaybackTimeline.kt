package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import dev.PLACEHOLDER.app.model.Chapter
import dev.PLACEHOLDER.app.model.SeekStoryboard
import dev.PLACEHOLDER.app.ui.component.formatDuration
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaybackTimeline(
    controller: MediaController?,
    chapters: List<Chapter>,
    storyboard: SeekStoryboard?,
    liveHint: Boolean,
    height: Int,
    modifier: Modifier,
    onInteraction: (Boolean) -> Unit,
    fullscreenButton: @Composable () -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val interaction by rememberUpdatedState(onInteraction)
    var position by remember { mutableLongStateOf(0) }
    var duration by remember { mutableLongStateOf(0) }
    var buffered by remember { mutableLongStateOf(0) }
    var seekable by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var chaptersOpen by remember { mutableStateOf(false) }
    var preciseStart by remember { mutableStateOf<Long?>(null) }
    var live by remember(liveHint) { mutableStateOf(liveHint) }
    var livePosition by remember { mutableLongStateOf(-1) }
    var canReturnLive by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { interaction(false) } }
    LaunchedEffect(dragging, chaptersOpen, preciseStart != null) {
        interaction(dragging || chaptersOpen || preciseStart != null)
    }
    LaunchedEffect(controller, lifecycle, liveHint) {
        val window = Timeline.Window()
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                if (!dragging) position = controller?.currentPosition?.coerceAtLeast(0) ?: 0
                duration = controller?.duration?.coerceAtLeast(0) ?: 0
                buffered = controller?.bufferedPosition?.coerceAtLeast(0) ?: 0
                seekable = controller != null && controller.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM) &&
                    controller.isCurrentMediaItemSeekable && duration > 0
                val timeline = controller?.takeIf { it.isCommandAvailable(Player.COMMAND_GET_TIMELINE) }
                    ?.currentTimeline
                val currentWindow = if (controller != null && timeline != null &&
                    controller.currentMediaItemIndex in 0 until timeline.windowCount
                ) timeline.getWindow(controller.currentMediaItemIndex, window) else null
                live = if (currentWindow?.isLive == true) currentWindow.isDynamic else liveHint
                livePosition = currentWindow?.defaultPositionMs?.takeIf { live && it >= 0 } ?: -1
                canReturnLive = live && seekable &&
                    controller?.isCommandAvailable(Player.COMMAND_SEEK_TO_DEFAULT_POSITION) == true
                if (!seekable) {
                    dragging = false
                    preciseStart = null
                }
                delay(500)
            }
        }
    }
    val markers = remember(chapters, duration, live) {
        if (live) emptyList() else timelineChapters(chapters, duration)
    }
    LaunchedEffect(markers.isEmpty()) { if (markers.isEmpty()) chaptersOpen = false }
    val currentChapter = markers.getOrNull(chapterIndexAt(markers, position))
    val elapsed = formatDuration(position / 1_000)
    val total = formatDuration(duration / 1_000)
    val accent = MaterialTheme.colorScheme.primary
    val liveDelay = if (live) liveDelayMs(livePosition, position) else 0
    val frameCount = remember(storyboard, duration) { storyboard?.frameCountWithin(duration) ?: 0 }
    val canSeekPrecisely = !live && seekable && frameCount > 1
    val startPreciseSeek by rememberUpdatedState({
        preciseStart = position
        dragging = false
    })
    Column(modifier) {
        if (dragging && storyboard != null) {
            val frame = remember(storyboard, position / storyboard.intervalMs.coerceAtLeast(1)) {
                storyboard.frameAt(position)
            }
            if (frame != null) SeekFramePreview(storyboard, frame, Modifier.align(Alignment.CenterHorizontally))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (live) Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(6.dp)) {
                    drawCircle(if (liveDelay == 0L) Color(0xFFFF4F60) else Color.White.copy(alpha = 0.55f))
                }
                Text(
                when {
                    liveDelay == 0L -> tr("ui_37859c3a549f")
                    canReturnLive -> tr("ui_8f887bef6ec4", formatDuration(liveDelay / 1_000))
                    else -> tr("ui_3e1662fd9338", formatDuration(liveDelay / 1_000))
                },
                modifier = if (canReturnLive && liveDelay > 0) Modifier.padding(start = 6.dp).clickable(
                    role = Role.Button, onClickLabel = tr("ui_7272dabb0f86"),
                ) {
                    controller?.seekToDefaultPosition()
                    position = livePosition.coerceAtLeast(0)
                    controller?.play()
                }.padding(vertical = 8.dp) else Modifier.padding(start = 6.dp),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                textDecoration = TextDecoration.Underline.takeIf { canReturnLive && liveDelay > 0 },
                )
            } else Text(
                "$elapsed / $total",
                modifier = if (canSeekPrecisely) Modifier.clickable(role = Role.Button,
                    onClickLabel = tr("ui_95f091674454")) { startPreciseSeek() }.padding(vertical = 8.dp)
                else Modifier,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                textDecoration = TextDecoration.Underline.takeIf { canSeekPrecisely },
            )
            if (markers.isEmpty()) Spacer(Modifier.weight(1f))
            else Text(
                    currentChapter?.title ?: tr("ui_8a55c431e68f"),
                    modifier = Modifier.weight(1f)
                        .clickable(role = Role.Button, onClickLabel = tr("ui_72ae697d10cc")) { chaptersOpen = true }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    textDecoration = TextDecoration.Underline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            if (height > 0) Text("${height}p", color = Color.White, style = MaterialTheme.typography.labelSmall)
            fullscreenButton()
        }
        val range = duration.toFloat().coerceAtLeast(1f)
        if (live) Canvas(Modifier.fillMaxWidth().height(24.dp)
            .clickable(enabled = canReturnLive, onClickLabel = tr("ui_7272dabb0f86")) {
                controller?.seekToDefaultPosition()
                controller?.play()
            }.semantics { contentDescription = tr("ui_a4d321393ee9") }) {
            val end = if (layoutDirection == LayoutDirection.Rtl) 0f else size.width
            drawLine(accent, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 3.dp.toPx())
            drawCircle(accent, 4.dp.toPx(), Offset(end.coerceIn(4.dp.toPx(), size.width - 4.dp.toPx()), size.height / 2))
        }
        if (!live) Slider(
            value = position.toFloat().coerceIn(0f, range),
            onValueChange = {
                if (preciseStart == null) {
                    dragging = true
                    position = it.toLong()
                }
            },
            onValueChangeFinished = {
                if (seekable && dragging && preciseStart == null) controller?.seekTo(position.coerceIn(0, duration))
                dragging = false
            },
            valueRange = 0f..range,
            enabled = seekable,
            modifier = Modifier.fillMaxWidth().height(24.dp)
                .pointerInput(canSeekPrecisely) {
                    if (canSeekPrecisely) awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val swipe = awaitVerticalTouchSlopOrCancellation(down.id) { change, overshoot ->
                            if (overshoot < 0) change.consume()
                        }
                        if (swipe != null) startPreciseSeek()
                    }
                }
                .semantics { contentDescription = tr("ui_a7f88b4a386d") },
            colors = SliderDefaults.colors(thumbColor = accent),
            thumb = {
                Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(if (dragging) 12.dp else 8.dp)) { drawCircle(accent) }
                }
            },
            track = {
                Canvas(Modifier.fillMaxWidth().height(3.dp)) {
                    val direction = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                    scale(scaleX = direction, scaleY = 1f) {
                        drawRect(Color.White.copy(alpha = 0.22f))
                        drawRect(Color.White.copy(alpha = 0.43f), size = Size(size.width * (buffered / range).coerceIn(0f, 1f), size.height))
                        drawRect(accent, size = Size(size.width * (position / range).coerceIn(0f, 1f), size.height))
                        for (chapter in markers) {
                            if (chapter.startSeconds == 0L) continue
                            val x = size.width * (chapter.startSeconds * 1_000 / range)
                            drawLine(Color.Black, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
                        }
                    }
                }
            },
        )
    }
    val selectedStart = preciseStart
    if (storyboard != null && selectedStart != null && canSeekPrecisely) {
        PreciseSeekSheet(storyboard, selectedStart, frameCount, onDismiss = { preciseStart = null }) { time ->
            position = time
            controller?.seekTo(time)
            controller?.play()
            preciseStart = null
        }
    }
    if (chaptersOpen && markers.isNotEmpty()) {
        ModalBottomSheet(onDismissRequest = { chaptersOpen = false }) {
            val listState = rememberLazyListState(initialFirstVisibleItemIndex = markers.indexOf(currentChapter).coerceAtLeast(0))
            SectionTitle(tr("ui_8a55c431e68f"))
            LazyColumn(state = listState, modifier = Modifier.padding(bottom = 16.dp)) {
                items(markers, key = { it.startSeconds }) { chapter ->
                    ListItem(
                        headlineContent = { Text(chapter.title) },
                        supportingContent = { Text(formatDuration(chapter.startSeconds)) },
                        modifier = Modifier.semantics { selected = chapter == currentChapter }
                            .clickable(enabled = seekable) {
                                position = chapter.startSeconds * 1_000
                                controller?.seekTo(position)
                                chaptersOpen = false
                            },
                    )
                }
            }
        }
    }
}

internal fun liveDelayMs(defaultPositionMs: Long, positionMs: Long): Long {
    if (defaultPositionMs < 0 || positionMs < 0) return 0
    return (defaultPositionMs - positionMs).takeIf { it >= 5_000 } ?: 0
}

internal fun timelineChapters(chapters: List<Chapter>, durationMs: Long): List<Chapter> =
    if (durationMs <= 0) emptyList() else chapters.filter {
        it.title.isNotBlank() && it.startSeconds in 0..(durationMs - 1) / 1_000
    }.distinctBy { it.startSeconds }.sortedBy { it.startSeconds }

internal fun chapterIndexAt(chapters: List<Chapter>, positionMs: Long): Int {
    val index = chapters.binarySearchBy(positionMs.coerceAtLeast(0) / 1_000) { it.startSeconds }
    return if (index >= 0) index else -index - 2
}
