package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

internal object ExternalLinkRequest {
    var url by mutableStateOf<String?>(null)
}

@Composable
internal fun ExternalLinkPrompt() {
    val context = LocalContext.current
    val url = ExternalLinkRequest.url ?: return
    val colors = MaterialTheme.colorScheme
    Dialog(onDismissRequest = { ExternalLinkRequest.url = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = 440.dp).fillMaxWidth().padding(24.dp), shape = RoundedCornerShape(28.dp),
            color = colors.surface, tonalElevation = 0.dp) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(WiIcons.Share, null, Modifier.size(28.dp), tint = colors.onSurface)
                    Spacer(Modifier.weight(1f))
                    IconButton({ ExternalLinkRequest.url = null }, Modifier.size(40.dp)) { Icon(WiIcons.Close, tr("ui_9e6ecd59558f")) }
                }
                Text(tr("external_link_title"), style = MaterialTheme.typography.titleLarge)
                Text(tr("external_link_message"), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                Surface(shape = RoundedCornerShape(14.dp), color = colors.surfaceContainerHigh) {
                    Text(Uri.parse(url).host.orEmpty(), Modifier.fillMaxWidth().padding(14.dp), style = MaterialTheme.typography.labelLarge)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalButton({ ExternalLinkRequest.url = null }, Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp)) {
                        Text(tr("ui_14d2482077ea"))
                    }
                    Button({
                        ExternalLinkRequest.url = null
                        val target = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        val external = if (dev.PLACEHOLDER.app.innertube.VideoAddress.id(url) != null) {
                            Intent.createChooser(target, null).putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS,
                                arrayOf(android.content.ComponentName(context, dev.PLACEHOLDER.app.MainActivity::class.java),
                                    android.content.ComponentName(context, dev.PLACEHOLDER.app.VideoLinkRouterActivity::class.java)))
                        } else target
                        context.openExternalSafely(external)
                    }, Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.onSurface, contentColor = colors.surface)) {
                        Text(tr("external_link_open"))
                    }
                }
            }
        }
    }
}
