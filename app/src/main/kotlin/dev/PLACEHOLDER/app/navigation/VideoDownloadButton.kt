package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.PLACEHOLDER.app.LibraryViewModel
import dev.PLACEHOLDER.app.database.DownloadRecord
import dev.PLACEHOLDER.app.model.VideoItem

internal fun downloadFraction(record: DownloadRecord): Float? = when {
    record.state == "COMPLETE" -> 1f
    record.totalBytes > 0 -> (record.downloadedBytes.toDouble() / record.totalBytes).toFloat().coerceIn(0f, 1f)
    else -> null
}

internal enum class DownloadTransferAction { PAUSE, RESUME }
internal fun downloadTransferAction(state: String): DownloadTransferAction? = when (state) {
    "QUEUED", "RUNNING", "FINALIZING" -> DownloadTransferAction.PAUSE
    "PAUSED", "FAILED" -> DownloadTransferAction.RESUME
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoDownloadButton(video: VideoItem?, enabled: Boolean, download: (VideoItem) -> Unit) {
    val library: LibraryViewModel = hiltViewModel()
    val records by library.downloads.collectAsStateWithLifecycle()
    val record = records.firstOrNull { it.videoId == video?.id }
        ?: records.firstOrNull { it.videoId == "${video?.id}:mp3" }
    var details by remember(video?.id) { mutableStateOf(false) }
    val active = record?.state in listOf("QUEUED", "RUNNING", "FINALIZING", "PAUSED")
    Box(Modifier.size(44.dp).clip(MaterialTheme.shapes.small), contentAlignment = Alignment.Center) {
        VideoActionButton(WiIcons.Download,
            if (record?.state == "COMPLETE") tr("ui_f9c5262f71da") else if (record == null) tr("ui_70c79ed9e48f") else tr("ui_c04bcbd3612c"), enabled,
            selected = record?.state == "COMPLETE") {
                if (record != null) details = true else video?.let(download)
            }
        if (active && record != null) {
            val fraction = downloadFraction(record) ?: 0f.takeIf { record.state == "PAUSED" }
            val progressModifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp)
            if (fraction == null) LinearProgressIndicator(progressModifier, color = MaterialTheme.colorScheme.onSurface)
            else LinearProgressIndicator(progress = { fraction }, modifier = progressModifier,
                color = MaterialTheme.colorScheme.onSurface)
        }
    }
    if (details && record != null) ContentPanel({ details = false }) {
        val context = LocalContext.current
        val colors = MaterialTheme.colorScheme
        val close = animatedPanelAction { details = false }
        val remove = animatedPanelAction { library.removeDownload(record.videoId); details = false }
        PanelHeading(tr("ui_c04bcbd3612c"), { details = false })
        Column(Modifier.fillMaxWidth().heightIn(max = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.82f).dp).navigationBarsPadding()) {
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                dev.PLACEHOLDER.app.ui.component.VideoArtwork(video?.thumbnailUrl,
                    Modifier.width(112.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)))
                Text(video?.title.orEmpty(), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 3)
            }
            Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerHigh.copy(alpha = 0.6f)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(WiIcons.Download, null, Modifier.size(22.dp))
            Text(when (record.state) {
                "COMPLETE" -> tr("ui_f9c5262f71da"); "RUNNING" -> tr("ui_205e281d5163"); "FINALIZING" -> tr("ui_7b0c9900735b")
                "PAUSED" -> tr("ui_0cf0c04e4f84"); "FAILED" -> tr("ui_c2aad9627d26"); else -> tr("ui_e667b7ab0cd6")
            }, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            downloadFraction(record)?.let { Text("${(it * 100).toInt()}%", style = MaterialTheme.typography.labelLarge) }
            }
            downloadFraction(record)?.let { fraction ->
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)), color = colors.onSurface,
                    trackColor = colors.onSurface.copy(alpha = 0.1f))
            }
            val downloaded = android.text.format.Formatter.formatShortFileSize(context, record.downloadedBytes.coerceAtLeast(0))
            val total = record.totalBytes.takeIf { it > 0 }?.let { android.text.format.Formatter.formatShortFileSize(context, it) }
            Text(if (total == null) downloaded else "$downloaded / $total", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            record.error?.let { Text(dev.PLACEHOLDER.app.common.UiText.source(it), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
            } }
            Spacer(Modifier.height(16.dp))
        }
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val action = downloadTransferAction(record.state)
                FilledTonalButton({
                    when (action) {
                        DownloadTransferAction.PAUSE -> library.pauseDownload(record.videoId)
                        DownloadTransferAction.RESUME -> library.resumeDownload(record.videoId)
                        null -> close()
                    }
                }, Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp)) {
                    Icon(if (action == DownloadTransferAction.PAUSE) WiIcons.Pause else if (action == DownloadTransferAction.RESUME) WiIcons.Play else WiIcons.Close,
                        null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(when (action) {
                        DownloadTransferAction.PAUSE -> tr("ui_37568733f25e")
                        DownloadTransferAction.RESUME -> tr("ui_ba789d8b04af")
                        null -> tr("ui_9e6ecd59558f")
                    })
                }
                Button(remove,
                    Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.onSurface, contentColor = colors.surface)) {
                    Icon(WiIcons.Trash, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (record.state == "COMPLETE") tr("ui_d38bc7b3ddd2") else tr("ui_192abb051b7f"))
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
