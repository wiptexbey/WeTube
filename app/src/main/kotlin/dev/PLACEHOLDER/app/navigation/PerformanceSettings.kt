package dev.PLACEHOLDER.app.navigation

import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.R
import dev.PLACEHOLDER.app.restartForPreferences
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

@Composable
internal fun PerformanceSettings() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("performance", 0) }
    val active = remember { prefs.getBoolean("potato", false) }
    var pending by remember { mutableStateOf<Boolean?>(null) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.potato_title))
            Text(stringResource(R.string.potato_summary), style = MaterialTheme.typography.bodySmall)
        }
        Switch(active, { pending = it; failed = false }, enabled = !saving)
    }
    pending?.let { value ->
        RestartNotice(stringResource(R.string.performance_title), { if (!saving) pending = null }, {
            if (!saving) {
                saving = true
                scope.launch {
                    val stored = withContext(Dispatchers.IO) { prefs.edit().putBoolean("potato", value).commit() }
                    pending = null
                    if (stored) restartForPreferences(context) else { saving = false; failed = true }
                }
            }
        }, enabled = !saving)
    }
    if (failed) Text(stringResource(R.string.restart_failed), Modifier.padding(16.dp))
}
