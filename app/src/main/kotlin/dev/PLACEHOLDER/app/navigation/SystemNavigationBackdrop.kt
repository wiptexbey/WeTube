package dev.PLACEHOLDER.app.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection

/** Cover the system button area without moving content or intercepting touches. */
@Composable
internal fun SystemNavigationBackdrop() {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val insets = WindowInsets.navigationBars
    val bottom = insets.getBottom(density).toFloat()
    val left = insets.getLeft(density, direction).toFloat()
    val right = insets.getRight(density, direction).toFloat()
    val color = MaterialTheme.colorScheme.background
    Canvas(Modifier.fillMaxSize()) {
        if (bottom > 0) drawRect(color, Offset(0f, size.height - bottom), Size(size.width, bottom))
        if (left > 0) drawRect(color, size = Size(left, size.height))
        if (right > 0) drawRect(color, Offset(size.width - right, 0f), Size(right, size.height))
    }
}
