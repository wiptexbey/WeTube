package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.FilledTonalButton
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.PLACEHOLDER.app.LibraryViewModel
import dev.PLACEHOLDER.app.AccountViewModel
import dev.PLACEHOLDER.app.accountChannelId
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
internal fun localVideoLiked(id: String?): Boolean {
    val account: AccountViewModel = hiltViewModel()
    val session by account.state.collectAsStateWithLifecycle()
    val library: LibraryViewModel = hiltViewModel()
    val liked by library.likedVideoIds.collectAsStateWithLifecycle()
    return if (session.canUseAccount) session.ratings[id] ?: (session.collections["LL"]?.videos?.any { it.id == id } == true) else id in liked
}

@Composable
internal fun LocalSubscribeButton(channelUrl: String?, name: String) {
    if (channelUrl == null) return
    val library: LibraryViewModel = hiltViewModel()
    val account: AccountViewModel = hiltViewModel()
    val session by account.state.collectAsStateWithLifecycle()
    val follows by library.follows.collectAsStateWithLifecycle()
    val channelId = accountChannelId(channelUrl)
    val online = session.title != null
    val following = if (online) channelId in session.subscriptions
        else follows.any { it.channelUrl.trimEnd('/') == channelUrl.trimEnd('/') }
    val interaction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.92f else 1f,
        androidx.compose.animation.core.spring(dampingRatio = 0.85f), label = "subscribe press")
    val (selection, selectionText) = highlightColors()
    FilledTonalButton(
        interactionSource = interaction,
        colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
            containerColor = if (following) MaterialTheme.colorScheme.surfaceContainerHigh else selection,
            contentColor = if (following) MaterialTheme.colorScheme.onSurface else selectionText),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        onClick = {
            if (online && channelId != null) account.setSubscribed(channelId, name, !following)
            else if (following) library.unfollow(channelUrl) else library.follow(channelUrl, name)
        },
        enabled = !online || (channelId != null && session.canUseAccount && !session.connectingGmsCore &&
            (following || session.subscriptionsReady)),
        modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale }.animateContentSize(),
        shape = CircleShape,
    ) {
        Text(if (following) tr("ui_6231fcb9a05a") else tr("ui_be0af096d497"), maxLines = 1)
    }
}

@Composable
internal fun WiChoice(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(if (pressed) .90f else 1f, label = "choice press")
    Box(
        Modifier.graphicsLayer { scaleX = scale; scaleY = scale }.clip(MaterialTheme.shapes.small)
            .background(if (selected) colors.primaryContainer else colors.surfaceContainer)
            .selectable(selected, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 44.dp).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(
            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        ), content = label)
    }
}

@Composable
internal fun WiSettingRow(
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(MaterialTheme.shapes.medium).then(modifier),
        color = colors.surfaceContainer,
    ) {
        Row(
            Modifier.heightIn(min = 54.dp).padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leadingContent?.let {
                Box(Modifier.size(34.dp).background(colors.primaryContainer, MaterialTheme.shapes.small),
                    contentAlignment = Alignment.Center) { it() }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ProvideTextStyle(MaterialTheme.typography.bodyMedium, content = headlineContent)
                supportingContent?.let {
                    ProvideTextStyle(MaterialTheme.typography.bodySmall.copy(color = colors.onSurfaceVariant), content = it)
                }
            }
            trailingContent?.invoke()
        }
    }
}

@Composable
internal fun WiToolbarButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    WiPressIcon(icon, label, onClick, Modifier.size(48.dp))
}

@Composable
internal fun FeedLoadNotice(error: String, hasContent: Boolean, retry: () -> Unit) {
    val message = dev.PLACEHOLDER.app.feedLoadMessage(error, hasContent)
    if (hasContent) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(dev.PLACEHOLDER.app.common.UiText.source(message), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            androidx.compose.material3.TextButton(retry) { Text(tr("ui_255b90eda4ce")) }
        }
    } else ErrorPanel(message, retry)
}
