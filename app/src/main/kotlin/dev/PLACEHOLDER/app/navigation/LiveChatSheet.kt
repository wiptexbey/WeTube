package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.PLACEHOLDER.app.*
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveChatSheet(video: VideoItem, account: AccountViewModel, session: LinkedAccountState,
    dismiss: () -> Unit, connect: () -> Unit) {
    var messages by remember(video.id) { mutableStateOf(emptyList<LiveChatMessage>()) }
    var cursor by remember(video.id, session.sessionVersion) { mutableStateOf<LiveChatCursor?>(null) }
    var retry by remember(video.id, session.sessionVersion) { mutableIntStateOf(0) }
    var params by remember(video.id, session.sessionVersion) { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var updatedAt by remember { mutableLongStateOf(0L) }
    var polling by remember { mutableStateOf(false) }
    var newMessages by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var draft by rememberSaveable(video.id) { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val scroll = rememberLazyListState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    fun append(page: LiveChatPage) {
        val follow = scroll.layoutInfo.visibleItemsInfo.lastOrNull()?.index.let { it == null || it >= messages.lastIndex - 2 }
        val previousIds = messages.mapTo(hashSetOf()) { it.id }
        val additions = page.messages.count { it.id !in previousIds }
        messages = mergeLiveChat(messages, page)
        if (follow) newMessages = 0 else newMessages += additions
        updatedAt = android.os.SystemClock.elapsedRealtime()
        params = page.sendParams ?: params
        if (follow && messages.isNotEmpty()) scope.launch { scroll.animateScrollToItem(messages.lastIndex) }
    }
    LaunchedEffect(video.id, session.sessionVersion, lifecycle, retry) {
        loading = messages.isEmpty()
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            polling = true
            try {
                pollLiveChat(cursor, { account.readLiveChat(video.id, it) }, page = { page ->
                    append(page)
                    cursor = page.cursor
                    error = if (cursor == null) "Sohbet sona erdi." else null
                    if (cursor == null) params = null
                    loading = false
                }, failure = { failure ->
                    error = (failure as? AccountFailure)?.message ?: tr("ui_7b67cae11d25")
                    loading = false
                })
            } finally { polling = false }
        }
    }
    ModalBottomSheet(onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.78f).imePadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("ui_fd1ae02c4803"), style = MaterialTheme.typography.titleMedium)
                    Text(if (!polling && error != null) tr("ui_d869ae43c9e4") else if (error != null) tr("ui_d9637448ce4d") else if (updatedAt > 0) tr("ui_643432e12c2c") else tr("ui_f6e851c8ad93"),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                WiActionIcon(WiIcons.Close, tr("ui_9e6ecd59558f"), dismiss)
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = scroll, contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (loading && messages.isEmpty()) items(5) {
                    val pulse = dev.PLACEHOLDER.app.ui.component.rememberSkeletonPulse()
                    Row {
                        SkeletonTile(pulse, Modifier.size(28.dp))
                        dev.PLACEHOLDER.app.ui.component.SkeletonLine(pulse, Modifier.padding(start = 10.dp).fillMaxWidth(0.8f))
                    }
                }
                items(messages, key = { it.id }) { message ->
                    Row(verticalAlignment = Alignment.Top) {
                        AccountAvatar(message.author, message.avatar, Modifier.size(28.dp))
                        Column(Modifier.padding(start = 10.dp).weight(1f)) {
                            Text(message.author, style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(message.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (newMessages > 0) TextButton({
                newMessages = 0
                if (messages.isNotEmpty()) scope.launch { scroll.animateScrollToItem(messages.lastIndex) }
            }, Modifier.align(Alignment.CenterHorizontally)) { Text(tr("ui_e98282ae02a0", newMessages), color = MaterialTheme.colorScheme.onSurface) }
            error?.let { message -> Row(Modifier.padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(dev.PLACEHOLDER.app.common.UiText.source(message), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                WiActionIcon(WiIcons.Refresh, tr("ui_8043a5ca61b6"), { cursor = null; params = null; error = null; retry++ }, enabled = !sending)
            } }
            if (!session.canUseAccount || !session.nativeSession) {
                TextButton(connect, Modifier.fillMaxWidth().padding(8.dp)) { Text(tr("ui_092bd91bdfc9"), color = MaterialTheme.colorScheme.onSurface) }
            } else Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                AccountAvatar(session.title, session.avatarUrl, Modifier.size(32.dp))
                TextField(draft, { draft = it.take(200) }, Modifier.weight(1f).padding(horizontal = 8.dp),
                    placeholder = { Text(if (loading) tr("ui_b41414cd41b2") else if (params == null) tr("ui_398843452ecc") else "Mesaj yaz…") },
                    maxLines = 3, enabled = !sending && params != null, shape = RoundedCornerShape(20.dp),
                    colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
                WiActionIcon(WiIcons.Send, tr("ui_6a23eb2b9de8"), {
                    val endpoint = params
                    val conversation = cursor
                    if (endpoint != null && conversation != null && draft.isNotBlank() && !sending) {
                        val text = draft.trim()
                        sending = true
                        scope.launch {
                            try { append(account.sendLiveChat(conversation, endpoint, text)); draft = ""; error = null }
                            catch (cancelled: CancellationException) { throw cancelled }
                            catch (failure: Exception) { error = (failure as? AccountFailure)?.message ?: tr("ui_b687659777a6") }
                            finally { sending = false }
                        }
                    }
                }, enabled = params != null && cursor != null && draft.isNotBlank() && !sending)
            }
        }
    }
}
