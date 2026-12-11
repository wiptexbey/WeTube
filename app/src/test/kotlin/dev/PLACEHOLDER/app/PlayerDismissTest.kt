package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.navigation.fullscreenExpansion
import dev.PLACEHOLDER.app.navigation.shouldToggleFullscreen
import dev.PLACEHOLDER.app.navigation.playerTopActions
import dev.PLACEHOLDER.app.navigation.shouldDismissPlayer
import dev.PLACEHOLDER.app.navigation.playerZoom
import dev.PLACEHOLDER.app.navigation.playerDismissRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerDismissTest {
    @Test fun inlineToolbarOnlyShowsMoreAndFullscreenKeepsMoreLast() {
        assertEquals(listOf("more"), playerTopActions(false, setOf("captions", "sleep")))
        assertEquals(listOf("lock", "captions", "sleep", "more"), playerTopActions(true, setOf("sleep", "captions", "unknown")))
    }
    @Test fun fullscreenGestureKeepsTheVideoWithinItsTwoSizes() {
        assertEquals(0.5f, fullscreenExpansion(false, 0.5f), 0f)
        assertEquals(0.5f, fullscreenExpansion(true, -0.5f), 0f)
        assertEquals(1f, fullscreenExpansion(false, 3f), 0f)
        assertEquals(0f, fullscreenExpansion(true, -3f), 0f)
        assertEquals(1f, fullscreenExpansion(true, Float.NaN), 0f)
        assertFalse(shouldToggleFullscreen(8f, 1000f))
        assertFalse(shouldToggleFullscreen(30f, 100f))
        assertTrue(shouldToggleFullscreen(64f, 0f))
        assertTrue(shouldToggleFullscreen(30f, 800f))
    }
    @Test fun fullscreenRegionsLeaveNotificationsAndTimelineFree() {
        assertFalse(playerDismissRegion(0.01f))
        assertTrue(playerDismissRegion(0.5f))
        assertTrue(playerDismissRegion(0.8f))
        assertFalse(playerDismissRegion(0.95f))
    }
    @Test fun pinchKeepsAspectScaleWithinBoundsAndIgnoresInvalidEvents() {
        assertEquals(1.5f, playerZoom(1.2f, 1.25f), 0.001f)
        assertEquals(1f, playerZoom(1.2f, 0.1f), 0f)
        assertEquals(4f, playerZoom(3f, 2f), 0f)
        assertEquals(2f, playerZoom(2f, Float.NaN), 0f)
    }
    @Test fun releaseNeedsIntentionalDistanceOrDownwardFling() {
        assertTrue(shouldDismissPlayer(80f, 0f))
        assertTrue(shouldDismissPlayer(30f, 900f))
        assertFalse(shouldDismissPlayer(5f, 900f))
        assertFalse(shouldDismissPlayer(30f, -900f))
        assertFalse(shouldDismissPlayer(30f, 100f))
    }
}
