package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import dev.PLACEHOLDER.app.media.PlaybackConnection
import dev.PLACEHOLDER.app.media.TranscriptLine
import dev.PLACEHOLDER.app.model.SubtitleTrack
import dev.PLACEHOLDER.app.ui.component.formatDuration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TranscriptSheet(
    playback: PlaybackConnection,
    videoId: String,
    tracks: List<SubtitleTrack>,
    dismiss: () -> Unit,
) {
    val controller by playback.controller.collectAsStateWithLifecycle()
    val language = playback.options.value.captionLanguage
    val preferred = tracks.firstOrNull { it.language == language }
    var track by remember(videoId, tracks) { mutableStateOf(preferred ?: tracks.first()) }
    var lines by remember(videoId, track) { mutableStateOf(emptyList<TranscriptLine>()) }
    var loading by remember(videoId, track) { mutableStateOf(true) }
    var failed by remember(videoId, track) { mutableStateOf(false) }
    var attempt by remember(videoId, track) { mutableIntStateOf(0) }
    var active by remember(videoId, track) { mutableIntStateOf(-1) }
    var follow by remember(videoId) { mutableStateOf(true) }
    val list = key(videoId, track) { rememberLazyListState() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(videoId, track, attempt) {
        loading = true
        failed = false
        try {
            lines = playback.transcript(videoId, track)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }
    LaunchedEffect(list) {
        list.interactionSource.interactions.collect {
            if (it is DragInteraction.Start) follow = false
        }
    }
    val player = controller
    LaunchedEffect(player, videoId, lines, follow, lifecycle) {
        if (player == null || lines.isEmpty()) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive && player.currentMediaItem?.mediaId == videoId) {
                val index = transcriptIndex(lines, player.currentPosition)
                if (active != index) active = index
                val visible = list.layoutInfo.visibleItemsInfo
                if (follow && index >= 0 && visible.isNotEmpty() && visible.none { it.index == index }) {
                    list.scrollToItem(index)
                }
                delay(500)
            }
        }
    }

    ModalBottomSheet(onDismissRequest = dismiss) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.8f)) {
            Row(Modifier.fillMaxWidth().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { SectionTitle(tr("ui_67c8c5496672")) }
                TextButton({ follow = !follow }) {
                    Text(if (follow) tr("ui_b13a76d53b65") else tr("ui_ee0dc8144db8"))
                }
                TextButton(dismiss) { Text(tr("ui_9e6ecd59558f")) }
            }
            if (tracks.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(tracks, key = { it.language }) { choice ->
                        FilterChip(track == choice, { track = choice },
                            label = { Text(choice.label.ifBlank { choice.language }) })
                    }
                }
            }
            when {
                loading -> LinearProgressIndicator(Modifier.fillMaxWidth().padding(16.dp))
                failed -> ErrorPanel(tr("ui_1b39cdb57714")) { attempt++ }
                lines.isEmpty() -> EmptyPanel(tr("ui_d8dd0d08f17d"), tr("ui_d3c0161e203e"))
                else -> LazyColumn(state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
                    itemsIndexed(lines) { index, line ->
                        Row(
                            Modifier.fillMaxWidth()
                                .background(if (index == active) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface)
                                .clickable(enabled = player != null) {
                                    if (player?.currentMediaItem?.mediaId == videoId) player.seekTo(line.positionMs)
                                }.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                formatDuration(line.positionMs / 1_000),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Text(line.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

internal fun transcriptIndex(lines: List<TranscriptLine>, positionMs: Long): Int {
    var low = 0
    var high = lines.size
    while (low < high) {
        val middle = (low + high) / 2
        if (lines[middle].positionMs <= positionMs) low = middle + 1 else high = middle
    }
    return low - 1
}
