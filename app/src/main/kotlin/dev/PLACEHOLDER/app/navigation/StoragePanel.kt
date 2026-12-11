package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun StoragePanel() {
    val context = LocalContext.current
    val memory = remember { SingletonImageLoader.get(context).memoryCache }
    val avatars = remember { context.avatarImageLoader().diskCache }
    val scope = rememberCoroutineScope()
    var avatarBytes by remember { mutableLongStateOf(0) }
    var used by remember { mutableLongStateOf(memory?.size ?: 0) }
    var downloads by remember { mutableLongStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        avatarBytes = withContext(Dispatchers.IO) { avatars?.size ?: 0 }
        val result = withContext(Dispatchers.IO) { runCatching {
            context.filesDir.resolve("downloads").walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } }
        result.onSuccess { downloads = it }.onFailure { error = tr("ui_c835f74ab64d") }
    }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("ui_061822a9c487").format(used / 1048576.0), style = MaterialTheme.typography.bodyMedium)
        Text(tr("ui_03070d93b2e7").format(avatarBytes / 1048576.0), style = MaterialTheme.typography.bodyMedium)
        Text(tr("ui_8982373cf47b").format(downloads / 1048576.0), style = MaterialTheme.typography.bodyMedium)
        Text(tr("ui_37998e523d05"),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        error?.let { Text(dev.PLACEHOLDER.app.common.UiText.source(it), style = MaterialTheme.typography.bodySmall) }
        TextButton({ scope.launch { withContext(Dispatchers.IO) { avatars?.clear() }; avatarBytes = avatars?.size ?: 0 } }) { Text(tr("ui_36afc8d6786f")) }
        TextButton({ memory?.clear(); used = memory?.size ?: 0 }) { Text(tr("ui_0b6b93259724")) }
    }
}
