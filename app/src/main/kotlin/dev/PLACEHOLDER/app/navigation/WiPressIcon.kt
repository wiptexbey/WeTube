package dev.PLACEHOLDER.app.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp

@Composable
internal fun WiPressIcon(icon: ImageVector, label: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, isSelected: Boolean? = null, iconSize: Dp = 28.dp) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.82f else 1f,
        spring(dampingRatio = 0.82f, stiffness = 600f), label = "button press")
    val colors = MaterialTheme.colorScheme
    Box(modifier.graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = null,
            role = if (isSelected == null) Role.Button else Role.Tab, onClick = onClick)
        .semantics { contentDescription = label; if (isSelected != null) selected = isSelected },
        contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(iconSize),
            tint = if (isSelected == true) readableHighlightIcon(highlightColors().first, colors.surfaceContainerLow, colors.onSurface) else colors.onSurface)
    }
}

@Composable
internal fun WiActionIcon(icon: ImageVector, label: String, action: () -> Unit, modifier: Modifier = Modifier,
    prominent: Boolean = false, selected: Boolean? = null, enabled: Boolean = true, compact: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.91f else 1f,
        spring(dampingRatio = 0.9f, stiffness = 600f), label = "action press")
    val bright = prominent || selected == true
    val (highlight, highlightText) = highlightColors()
    Box(modifier.size(48.dp)
        .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = action)
        .semantics { contentDescription = label; if (selected != null) this.selected = selected }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(if (compact) 34.dp else 44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.4f }
            .clip(RoundedCornerShape(if (compact) 11.dp else 15.dp))
            .background(if (bright) highlight else colors.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(if (compact) 18.dp else 23.dp), tint = if (bright) highlightText else colors.onSurface)
        }
    }
}
