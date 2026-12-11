package dev.PLACEHOLDER.app.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.PLACEHOLDER.app.R

@Composable
internal fun RestartNotice(purpose: String, dismiss: () -> Unit, restart: () -> Unit, enabled: Boolean = true) {
    Dialog(onDismissRequest = dismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Outlined.RestartAlt, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                Text(purpose, style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.restart_message), style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(dismiss) { Text(stringResource(R.string.restart_cancel)) }
                    Button(restart, shape = RoundedCornerShape(14.dp), enabled = enabled) { Text(stringResource(R.string.restart_title)) }
                }
            }
        }
    }
}
