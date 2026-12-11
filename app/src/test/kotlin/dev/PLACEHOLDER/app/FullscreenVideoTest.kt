package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.navigation.isPortraitVideo
import org.junit.Assert.*
import org.junit.Test

class FullscreenVideoTest {
    @Test fun onlyValidPortraitVideoSelectsPortraitFullscreen() {
        assertTrue(isPortraitVideo(9f / 16f))
        assertFalse(isPortraitVideo(16f / 9f))
        assertFalse(isPortraitVideo(1f))
        assertFalse(isPortraitVideo(0f))
        assertFalse(isPortraitVideo(Float.NaN))
        assertFalse(isPortraitVideo(Float.POSITIVE_INFINITY))
    }
}
