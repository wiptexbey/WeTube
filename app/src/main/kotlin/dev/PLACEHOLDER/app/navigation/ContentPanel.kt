package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val LocalPanelClose = staticCompositionLocalOf<((() -> Unit) -> Unit)?> { null }

@Composable
internal fun animatedPanelAction(action: () -> Unit): () -> Unit {
    val close = LocalPanelClose.current
    return { if (close == null) action() else close(action) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContentPanel(dismiss: () -> Unit, compact: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = !compact)
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    val close: (() -> Unit) -> Unit = { action ->
        if (!closing) {
            closing = true
            scope.launch { sheet.hide(); action() }
        }
    }
    CompositionLocalProvider(LocalPanelClose provides close) {
        ModalBottomSheet(onDismissRequest = dismiss, sheetState = sheet,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = colors.background, contentColor = colors.onSurface, tonalElevation = 0.dp,
            dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(width = 34.dp, height = 4.dp)
                .clip(CircleShape).background(colors.onSurface.copy(alpha = 0.2f))) }, content = content)
    }
}

@Composable
internal fun PanelHeading(title: String, dismiss: () -> Unit, back: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (back != null) IconButton(back, Modifier.padding(end = 8.dp).size(40.dp)) { Icon(WiIcons.Back, tr("ui_0edfb9e14730")) }
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        WiPressIcon(WiIcons.Close, tr("ui_9e6ecd59558f"), animatedPanelAction(dismiss),
            Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)), iconSize = 20.dp)

    }
}
