package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.CommentOperation
import dev.PLACEHOLDER.app.model.CommentItem

internal fun ownComment(authorUrl: String?, channelId: String?): Boolean {
    if (authorUrl == null || channelId.isNullOrBlank()) return false
    return runCatching { val uri = java.net.URI(authorUrl)
        uri.host in setOf("www.youtube.com", "youtube.com", "m.youtube.com") && uri.path.trimEnd('/') == "/channel/$channelId"
    }.getOrDefault(false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommentMoreMenu(comment: CommentItem, plainText: String, url: String?, own: Boolean, busy: Boolean,
    operation: ((CommentItem, CommentOperation, String?, () -> Unit) -> Unit)?,
    translate: ((String, (String) -> Unit) -> Unit)?) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var draft by remember(comment.text) { mutableStateOf(plainText) }
    var translation by remember(comment.text) { mutableStateOf<String?>(null) }
    Box {
        IconButton({ menu = true }, Modifier.size(36.dp)) { Icon(WiIcons.More, tr("comment_options"), Modifier.size(20.dp)) }
        DropdownMenu(menu, { menu = false }) {
            DropdownMenuItem(text = { Text(tr("comment_copy")) }, onClick = {
                clipboard.setText(AnnotatedString(plainText)); menu = false
            })
            if (url != null) DropdownMenuItem(text = { Text(tr("comment_share")) }, onClick = {
                menu = false
                context.openExternalSafely(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, url), tr("comment_share")))
            })
            if (translate != null) DropdownMenuItem(text = { Text(tr("comment_translate")) }, enabled = !busy, onClick = {
                menu = false; translate(plainText) { translation = it }
            })
            if (own && operation != null) {
                DropdownMenuItem(text = { Text(tr("comment_edit")) }, enabled = !busy,
                    onClick = { menu = false; draft = plainText; editor = true })
                DropdownMenuItem(text = { Text(tr("comment_delete")) }, enabled = !busy,
                    onClick = { menu = false; deleting = true })
            }
        }
    }
    if (editor) ContentPanel({ if (!busy) editor = false }) {
        PanelHeading(tr("comment_edit"), { if (!busy) editor = false })
        Column(Modifier.fillMaxWidth().imePadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TextField(draft, { if (it.length <= 10_000) draft = it }, Modifier.fillMaxWidth(),
                minLines = 3, maxLines = 6, shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                    cursorColor = MaterialTheme.colorScheme.onSurface))
            Button({ operation?.invoke(comment, CommentOperation.EDIT, draft.trim()) { editor = false } },
                enabled = !busy && draft.isNotBlank() && draft.trim() != plainText,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.surface)) {
                Text(tr("comment_save"))
            }
        }
    }
    if (deleting) ActionConfirmationSheet(tr("comment_delete"), tr("comment_delete_confirm"), { deleting = false },
        { operation?.invoke(comment, CommentOperation.DELETE, null) { deleting = false } }, enabled = !busy)
    translation?.let { text -> ContentPanel({ translation = null }) {
        PanelHeading(tr("comment_translate"), { translation = null })
        androidx.compose.foundation.text.selection.SelectionContainer {
            Text(text, Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding(), style = MaterialTheme.typography.bodyLarge)
        }
    } }
}
