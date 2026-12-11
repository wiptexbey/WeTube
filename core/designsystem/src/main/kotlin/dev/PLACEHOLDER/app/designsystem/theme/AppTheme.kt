package dev.PLACEHOLDER.app.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

private val graphite = darkColorScheme(
    background = Color(0xFF111213),
    surface = Color(0xFF111213),
    surfaceContainerLowest = Color(0xFF0B0C0D),
    surfaceContainerLow = Color(0xFF191A1B),
    surfaceContainer = Color(0xFF202122),
    surfaceContainerHigh = Color(0xFF28292B),
    surfaceContainerHighest = Color(0xFF303133),
    onSurface = Color(0xFFF4F4F4),
    onSurfaceVariant = Color(0xFFC3C3C4),
    outline = Color(0xFF898A8C),
    outlineVariant = Color(0xFF414244),
)
private val daylight = lightColorScheme(
    background = Color(0xFFF9F9F8),
    surface = Color(0xFFF9F9F8),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F2F1),
    surfaceContainer = Color(0xFFECECEB),
    surfaceContainerHigh = Color(0xFFE6E6E5),
    surfaceContainerHighest = Color(0xFFDFDFDE),
)

enum class ThemeMode(val label: String) {
    DARK("Koyu"), LIGHT("Açık"), SYSTEM("Sistem"),
}

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

const val DefaultAccentArgb = 0xFFB9B7FF.toInt()
const val DefaultSurfaceArgb = 0xFF424582.toInt()

@Composable
fun AppTheme(
    mode: ThemeMode = ThemeMode.DARK,
    accent: Color = Color(DefaultAccentArgb),
    surfaceTint: Color? = Color(DefaultSurfaceArgb),
    amoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val base = if (dark) graphite else daylight
    val tint = surfaceTint ?: base.surface
    val themedSurface = if (amoled && dark) Color.Black else lerp(base.surface, tint, 0.10f)
    val accessibleAccent = contrastingAccent(accent, themedSurface, dark)
    val container = lerp(base.surfaceContainerHigh, accessibleAccent, 0.14f)
    val colors = base.copy(
        primary = accessibleAccent,
        onPrimary = if (accessibleAccent.luminance() > 0.179f) Color.Black else Color.White,
        primaryContainer = container,
        onPrimaryContainer = base.onSurface,
        secondary = base.onSurfaceVariant,
        secondaryContainer = lerp(base.surfaceContainerHigh, tint, 0.12f),
        onSecondaryContainer = base.onSurface,
        background = themedSurface,
        surface = themedSurface,
        surfaceTint = accessibleAccent,
    )
    MaterialTheme(colorScheme = colors, shapes = shapes) {
        CompositionLocalProvider(LocalContentColor provides colors.onSurface, content = content)
    }
}

internal fun contrastingAccent(accent: Color, surface: Color, dark: Boolean): Color {
    val surfaceLight = surface.luminance()
    fun contrast(color: Color): Float {
        val light = color.luminance()
        return (max(light, surfaceLight) + 0.05f) / (min(light, surfaceLight) + 0.05f)
    }
    if (contrast(accent) >= 4.5f) return accent
    val target = if (dark) Color.White else Color.Black
    var low = 0f
    var high = 1f
    repeat(8) {
        val middle = (low + high) / 2f
        if (contrast(lerp(accent, target, middle)) >= 4.5f) high = middle else low = middle
    }
    return lerp(accent, target, high)
}
