package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActionConfirmationSheet(title: String, message: String, dismiss: () -> Unit, confirm: () -> Unit,
    confirmLabel: String = tr("ui_353ad5e3937a"), enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    ContentPanel(dismiss) {
        val close = animatedPanelAction(dismiss)
        val accept = animatedPanelAction(confirm)
        Column(Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.85f).dp).padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(18.dp), color = colors.errorContainer.copy(alpha = 0.5f)) {
                    Icon(Icons.Outlined.DeleteOutline, null, Modifier.padding(14.dp).size(28.dp), tint = colors.onSurface)
                }
                Spacer(Modifier.weight(1f))
                IconButton(close) { Icon(WiIcons.Close, tr("ui_9e6ecd59558f")) }
            }
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(dev.PLACEHOLDER.app.common.UiText.source(message), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(close, Modifier.weight(1f).heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp)) { Text(tr("ui_14d2482077ea")) }
                Button(accept, Modifier.weight(1f).heightIn(min = 52.dp), enabled = enabled, shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.onSurface, contentColor = colors.surface)) { Text(confirmLabel) }
            }
        }
    }
}
