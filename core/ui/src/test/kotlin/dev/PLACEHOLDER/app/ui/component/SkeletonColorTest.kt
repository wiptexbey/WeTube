package dev.PLACEHOLDER.app.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test

class SkeletonColorTest {
    @Test fun amoledSkeletonHasAVisibleBaseWithoutBecomingBright() {
        val color = skeletonBaseColor(Color.Black, Color.White)
        assertTrue(color.red >= 0.10f)
        assertTrue(color.red <= 0.12f)
        assertTrue(color.luminance() < 0.03f)
    }
    @Test fun lightThemeStillUsesASubtleDarkerPlaceholder() {
        val color = skeletonBaseColor(Color.White, Color.Black)
        assertTrue(color.red > 0.8f && color.red < 1f)
    }
}
