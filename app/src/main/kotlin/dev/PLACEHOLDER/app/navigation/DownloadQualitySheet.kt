package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.MP3_DOWNLOAD
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DownloadQualitySheet(
    video: VideoItem,
    load: suspend () -> List<Int>,
    dismiss: () -> Unit,
    confirm: (Int, Boolean, Boolean) -> Unit,
) {
    var heights by remember(video.id) { mutableStateOf<List<Int>?>(null) }
    var selected by remember(video.id) { mutableIntStateOf(0) }
    var includeAudio by remember(video.id) { mutableStateOf(true) }
    var includeSubtitles by remember(video.id) { mutableStateOf(true) }
    var retry by remember(video.id) { mutableIntStateOf(0) }
    var qualityMenu by remember(video.id) { mutableStateOf(false) }
    var failed by remember(video.id) { mutableStateOf(false) }
    LaunchedEffect(video.id, retry) {
        heights = null
        failed = false
        try {
            val options = load()
            heights = options
            selected = recommendedDownloadQuality(options)
            if (selected == MP3_DOWNLOAD) { includeAudio = false; includeSubtitles = false }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }
    ContentPanel(dismiss) {
        val startDownload = animatedPanelAction { confirm(selected, includeAudio, includeSubtitles) }
        Column(Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.82f).dp).padding(bottom = 20.dp)) {
            Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            PanelHeading(tr("ui_60e57f5bc018"), dismiss)
            Text(
                video.title,
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val options = heights
            when {
                failed -> ErrorPanel(tr("ui_ca24bd4987ac")) { retry++ }

                options == null -> LinearProgressIndicator(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                )

                options.isEmpty() -> EmptyPanel(
                    tr("ui_ad912fd7a876"),
                    tr("ui_30a1a9629843"),
                )

                else -> {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        ListItem(
                            headlineContent = { Text(downloadLabel(selected)) },
                            supportingContent = { Text(if (selected == recommendedDownloadQuality(options)) tr("ui_d992e40237c1") else tr("ui_8337e7bcc7fa")) },
                            trailingContent = { Text("▾") },
                            modifier = Modifier.clickable { qualityMenu = true },
                            colors = androidx.compose.material3.ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        )
                        DropdownMenu(qualityMenu, { qualityMenu = false }) {
                            options.forEach { height ->
                                DropdownMenuItem(text = { Text(downloadLabel(height) + if (height == recommendedDownloadQuality(options)) tr("ui_66b3a569392d") else "") },
                                    onClick = {
                                        selected = height; qualityMenu = false
                                        if (height == MP3_DOWNLOAD) { includeAudio = false; includeSubtitles = false }
                                    })
                            }
                        }
                    }
                    SettingToggle(tr("ui_680e1c6a55b2"), includeAudio, { includeAudio = it }, enabled = selected != MP3_DOWNLOAD)
                    SettingToggle(tr("ui_32a54828da5e"), includeSubtitles, { includeSubtitles = it }, enabled = selected != MP3_DOWNLOAD)

                }
            }
            }
            if (heights?.contains(selected) == true) Button(
                startDownload,
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            ) { Text(tr("ui_9118a0d38533", downloadLabel(selected))) }
        }
    }
}

internal fun downloadLabel(height: Int): String =
    if (height == MP3_DOWNLOAD) tr("ui_e8bff35eaed7") else "${height}p"

internal fun recommendedDownloadQuality(options: List<Int>): Int =
    options.filter { it in 1..1080 }.maxOrNull() ?: options.firstOrNull() ?: 0
