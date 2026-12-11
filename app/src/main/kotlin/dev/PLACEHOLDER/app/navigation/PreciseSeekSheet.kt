package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.model.SeekStoryboard
import dev.PLACEHOLDER.app.ui.component.formatDuration
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PreciseSeekSheet(
    storyboard: SeekStoryboard,
    initialPosition: Long,
    frameCount: Int,
    onDismiss: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    if (frameCount <= 0) return
    val step = storyboard.intervalMs.toLong()
    val initial = (initialPosition / step).coerceIn(0, frameCount.toLong() - 1).toInt()
    val list = rememberLazyListState(initialFirstVisibleItemIndex = initial)
    val scope = rememberCoroutineScope()
    val focused by remember(list, initial) {
        derivedStateOf {
            val layout = list.layoutInfo
            val center = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }?.index ?: initial
        }
    }
    val urls by remember(list, storyboard, frameCount) {
        derivedStateOf {
            val visible = list.layoutInfo.visibleItemsInfo.map { it.index }.ifEmpty { listOf(initial) }
            visible.sortedBy { abs(it - focused) }.mapNotNull { storyboard.frameAt(it * step)?.url }
                .distinct().take(3)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        SectionTitle(tr("ui_95f091674454"))
        val pages = urls.associateWith { url -> key(url) { storyboardPage(storyboard, url) } }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cardWidth = minOf(maxWidth * 0.46f, 136.dp)
            LazyRow(
                state = list,
                flingBehavior = rememberSnapFlingBehavior(list),
                contentPadding = PaddingValues(horizontal = (maxWidth - cardWidth) / 2),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(frameCount) { index ->
                    val time = index * step
                    val frame = storyboard.frameAt(time)
                    val page = frame?.let { pages[it.url] }
                    val shape = MaterialTheme.shapes.small
                    Column(
                        Modifier.width(cardWidth).clip(shape).semantics { selected = index == focused }
                            .clickable(role = Role.Button) { scope.launch { list.animateScrollToItem(index) } },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(storyboard.frameWidth.toFloat() / storyboard.frameHeight)
                                .clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .then(if (index == focused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier),
                        ) {
                            if (frame != null && page != null) StoryboardTile(page, storyboard, frame, Modifier.fillMaxWidth())
                        }
                        Text(formatDuration(time / 1_000), Modifier.padding(4.dp), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text(tr("ui_14d2482077ea")) }
            Button(onClick = { onSeek(focused * step) }, enabled = !list.isScrollInProgress) { Text(tr("ui_33447a30ff02")) }
        }
    }
}
