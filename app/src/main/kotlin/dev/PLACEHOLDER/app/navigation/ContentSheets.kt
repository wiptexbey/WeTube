package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.outlined.Send
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import coil3.compose.AsyncImage
import dev.PLACEHOLDER.app.LinkedAccountState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.HubState
import dev.PLACEHOLDER.app.isReplyParentId
import dev.PLACEHOLDER.app.model.CommentItem
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.ui.component.SkeletonLine
import dev.PLACEHOLDER.app.ui.component.rememberSkeletonPulse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommentsSheet(
    state: HubState,
    session: LinkedAccountState,
    feedback: String?,
    dismiss: () -> Unit,
    more: () -> Unit,
    replies: (String, Boolean) -> Unit,
    connect: () -> Unit,
    post: (String?, String, () -> Unit) -> Unit,
    author: (String) -> Unit,
    link: String? = null,
    allowReplies: Boolean = true,
    readOnly: Boolean = false,
    retry: (() -> Unit)? = null,
    seek: ((Long) -> Unit)? = null,
    operation: ((CommentItem, dev.PLACEHOLDER.app.CommentOperation, String?, () -> Unit) -> Unit)? = null,
    translate: ((String, (String) -> Unit) -> Unit)? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = MaterialTheme.colorScheme
    val linkColor = colors.primary
    var parent by remember(link) { mutableStateOf<CommentItem?>(null) }
    val replyOpen = parent != null
    val requestedPages = remember(link, parent?.id) { mutableSetOf<String>() }
    val mainList = rememberLazyListState()
    val replyList = remember(parent?.id) { LazyListState() }
    val comments = remember(state.comments, state.replies, replyOpen) {
        if (replyOpen) state.replies else orderedComments(state.comments)
    }
    val loadKey = if (replyOpen) "replies" else "comments"
    val loading = loadKey in state.loading
    val nextToken = if (replyOpen) state.repliesToken else state.commentsToken
    var draft by rememberSaveable(link) { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(session.busy) { if (!session.busy) submitting = false }
    LaunchedEffect(state.comments.firstOrNull { it.postedByViewer }?.id) {
        if (!replyOpen && state.comments.any { it.postedByViewer }) mainList.animateScrollToItem(0)
    }
    ContentPanel(dismiss, compact = true) {
        val fraction = if (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 500) 0.9f else 0.68f
        Column(Modifier.fillMaxWidth().fillMaxHeight(fraction).imePadding()) {
            PanelHeading(if (replyOpen) tr("ui_efa9d6076178") else tr("ui_d4c0de2d9200"), dismiss,
                back = if (replyOpen) ({ parent = null }) else null)
            HorizontalDivider(color = colors.onSurface.copy(alpha = 0.05f))
            LazyColumn(Modifier.weight(1f), state = if (replyOpen) replyList else mainList,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
                if (comments.isEmpty() && loading) items(3) { CommentSkeletonRow() }
                items(comments, key = { it.id }) { comment ->
                    val formatted = remember(comment.text, linkColor, context, link, seek) {
                        val videoId = link?.let(dev.PLACEHOLDER.app.innertube.VideoAddress::id)
                        descriptionLinks(comment.text, linkColor, videoId) { target ->
                            val position = commentSeekPosition(target, videoId)
                            if (position != null && seek != null) seek(position) else context.openWebLink(target)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val avatar = Modifier.size(32.dp).clip(CircleShape)
                            .clickable(enabled = comment.authorUrl != null) { comment.authorUrl?.let(author) }
                        AccountAvatar(comment.author, comment.avatarUrl, avatar)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).clickable(enabled = comment.authorUrl != null) { comment.authorUrl?.let(author) }) {
                                    Text(displayCommentAuthor(comment.author), style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    comment.publishedText?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant) }
                                }
                                CommentMoreMenu(comment, formatted.text, link?.takeIf { isReplyParentId(comment.id) }?.let { base ->
                                    "$base${if ('?' in base) '&' else '?'}lc=${java.net.URLEncoder.encode(comment.id, "UTF-8")}"
                                }, !readOnly && session.canUseAccount && isReplyParentId(comment.id) && ownComment(comment.authorUrl, session.commentAuthorChannelId),
                                    session.busy, if (readOnly) null else operation, translate)
                            }
                            var expanded by remember(comment.id) { mutableStateOf(comment.postedByViewer) }
                            var overflowing by remember(comment.id) { mutableStateOf(false) }
                            Text(formatted, style = MaterialTheme.typography.bodyMedium,
                                maxLines = if (expanded) Int.MAX_VALUE else 4, overflow = TextOverflow.Ellipsis,
                                onTextLayout = { if (!expanded) overflowing = it.hasVisualOverflow })
                            if (overflowing || expanded && !comment.postedByViewer) CommentAction({ expanded = !expanded }, prominent = true) {
                                Text(if (expanded) tr("comment_show_less") else tr("comment_show_more"), style = MaterialTheme.typography.labelSmall)
                            }
                            if (allowReplies && !replyOpen) comment.repliesToken?.let { token ->
                                CommentAction({ parent = comment; replies(token, false) }) {
                                    Icon(WiIcons.Comment, null, Modifier.size(15.dp))
                                    Text(tr("ui_036888411415", comment.replyCount), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                item {
                    LaunchedEffect(nextToken, loading) {
                        if (nextToken != null && !loading && state.errors[loadKey] == null && requestedPages.add(nextToken)) {
                            if (replyOpen) replies(nextToken, true) else more()
                        }
                    }
                    if (loading && comments.isNotEmpty()) CommentSkeletonRow()
                    if (!loading && nextToken != null) CommentAction({ if (replyOpen) replies(nextToken, true) else more() }) {
                        Text(tr("ui_4a97783ed441"))
                    }
                    state.errors[loadKey]?.let { message ->
                        Text(dev.PLACEHOLDER.app.common.UiText.source(message), Modifier.padding(vertical = 12.dp),
                            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        retry?.let { action -> CommentAction(action) { Text(tr("ui_7ba41f54b2fe")) } }
                    }
                    if (comments.isEmpty() && !loading && state.errors[loadKey] == null)
                        Text(tr("ui_e79f8781b230"), Modifier.padding(vertical = 24.dp), style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant)
                }
            }
            if (!readOnly && !replyOpen) {
                HorizontalDivider(color = colors.onSurface.copy(alpha = 0.05f))
                if (draft.isNotBlank()) (session.message ?: feedback)?.let { Text(it,
                    Modifier.padding(horizontal = 18.dp, vertical = 6.dp), style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant) }
                if (!session.canUseAccount) CommentAction(connect, Modifier.padding(12.dp)) { Text(tr("ui_87104e456c7e")) }
                else Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccountAvatar(session.title, session.avatarUrl, Modifier.size(30.dp))
                    TextField(draft, { if (it.length <= 10_000) draft = it }, Modifier.weight(1f),
                        placeholder = { Text(tr("comment_add"), style = MaterialTheme.typography.bodyMedium) },
                        textStyle = MaterialTheme.typography.bodyMedium, shape = RoundedCornerShape(18.dp), maxLines = 3,
                        colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                            focusedContainerColor = colors.onSurface.copy(alpha = 0.06f), unfocusedContainerColor = colors.onSurface.copy(alpha = 0.04f),
                            cursorColor = colors.onSurface))
                    IconButton({
                        submitting = true
                        keyboard?.hide()
                        post(null, draft.trim()) { draft = ""; submitting = false }
                    }, enabled = draft.isNotBlank() && !session.busy && !submitting) {
                        Icon(WiIcons.Send, tr("ui_524b9438c944"), Modifier.size(20.dp), tint = colors.onSurface.copy(alpha = if (draft.isNotBlank()) 1f else 0.3f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentSkeletonRow() {
    val pulse = rememberSkeletonPulse()
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        androidx.compose.foundation.layout.Box(Modifier.size(32.dp).clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonLine(pulse, Modifier.fillMaxWidth(0.3f))
            SkeletonLine(pulse, Modifier.fillMaxWidth(0.9f))
            SkeletonLine(pulse, Modifier.fillMaxWidth(0.6f))
        }
    }
}

@Composable
private fun CommentAction(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    selected: Boolean = false, prominent: Boolean = false, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    androidx.compose.material3.Surface(onClick = onClick, enabled = enabled, modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.onSurface.copy(alpha = if (prominent) 0.13f else if (selected) 0.13f else 0.035f),
        border = if (prominent) androidx.compose.foundation.BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.18f)) else null,
        contentColor = colors.onSurface.copy(alpha = if (enabled) 1f else 0.4f)) {
        androidx.compose.material3.ProvideTextStyle(MaterialTheme.typography.labelMedium) {
            Row(Modifier.padding(horizontal = 10.dp).heightIn(min = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically, content = content)
        }
    }
}
