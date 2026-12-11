package dev.PLACEHOLDER.app.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.common.UiText.text as tr

@Composable
internal fun OfflineHome(onDownloads: () -> Unit, onSettings: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val viewportHeight = maxHeight
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = viewportHeight)
            .padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(WiIcons.Download, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        Text(tr("offline_home_title"), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(10.dp))
        Text(tr("offline_home_body"), style = MaterialTheme.typography.bodyMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(26.dp))
        Surface(onClick = onDownloads, modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(WiIcons.Download, null, Modifier.size(24.dp))
                Text(tr("offline_home_downloads"), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                Icon(WiIcons.Next, null, Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onSettings) { Text(tr("offline_home_settings")) }
    }
    }
}
