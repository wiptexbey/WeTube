package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import android.media.RingtoneManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationToneSheet(name: String, current: String, dismiss: () -> Unit, choose: (String) -> Unit) {
    val context = LocalContext.current
    var tones by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    LaunchedEffect(context) {
        tones = withContext(Dispatchers.IO) {
            runCatching {
                val manager = RingtoneManager(context).apply { setType(RingtoneManager.TYPE_NOTIFICATION) }
                manager.cursor.use { cursor ->
                    buildList {
                        while (size < 256 && cursor.moveToNext()) {
                            add(cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX) to manager.getRingtoneUri(cursor.position).toString())
                        }
                    }.distinctBy { it.second }
                }
            }.getOrDefault(emptyList())
        }
    }
    ModalBottomSheet(dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().heightIn(max = 560.dp)) {
            Text(tr("ui_b131a174340c"), Modifier.padding(horizontal = 20.dp, vertical = 8.dp), style = MaterialTheme.typography.titleLarge)
            Text(name, Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodySmall)
            LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(listOf("Varsayılan" to "default", "Sessiz" to "silent") + tones.orEmpty(), key = { it.second }) { (title, uri) ->
                    ListItem(headlineContent = { Text(title) }, leadingContent = { RadioButton(current == uri, null) },
                        modifier = Modifier.clickable { choose(uri) })
                }
                if (tones == null) item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(16.dp)) }
            }
        }
    }
}
