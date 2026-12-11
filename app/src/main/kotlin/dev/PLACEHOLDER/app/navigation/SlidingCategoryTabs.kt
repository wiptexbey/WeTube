package dev.PLACEHOLDER.app.navigation

import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

@Composable
internal fun SlidingCategoryTabs(labels: List<String>, selected: Int, change: (Int) -> Unit, modifier: Modifier = Modifier, large: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val (selection, selectionText) = highlightColors()
    ScrollableTabRow(selected, modifier.fillMaxWidth(), containerColor = colors.surface,
        contentColor = colors.onSurface, edgePadding = 12.dp, divider = {},
        indicator = { positions ->
            positions.getOrNull(selected)?.let { position ->
                Box(Modifier.tabIndicatorOffset(position).padding(vertical = 6.dp, horizontal = 3.dp)
                    .height(if (large) 44.dp else 36.dp).clip(CircleShape).background(selection))
            }
        }) {
        labels.forEachIndexed { index, label ->
            Box(Modifier.zIndex(1f).height(if (large) 56.dp else 48.dp)
                .selectable(selected = selected == index, role = androidx.compose.ui.semantics.Role.Tab,
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null, onClick = { change(index) })
                .padding(horizontal = 16.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                Text(dev.PLACEHOLDER.app.common.UiText.source(label),
                    color = if (selected == index) selectionText else colors.onSurface,
                    style = if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
