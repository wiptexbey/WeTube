package dev.PLACEHOLDER.app.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class AppThemeTest {
    @Test fun darkAccentRemainsReadableOnDarkTheme() {
        val surface = Color(0xFF111213)
        assertTrue(contrast(contrastingAccent(Color.Black, surface, dark = true), surface) >= 4.5f)
    }

    @Test fun lightAccentRemainsReadableOnLightTheme() {
        val surface = Color(0xFFF9F9F8)
        assertTrue(contrast(contrastingAccent(Color.White, surface, dark = false), surface) >= 4.5f)
    }

    private fun contrast(a: Color, b: Color): Float {
        val first = a.luminance()
        val second = b.luminance()
        return (max(first, second) + 0.05f) / (min(first, second) + 0.05f)
    }
}
