package dev.PLACEHOLDER.app.navigation

import org.junit.Assert.*
import org.junit.Test

class LoadingDismissTest {
    @Test fun offlineCapableDestinationsDoNotDisplayNetworkWarnings() {
        for (screen in listOf("home", "downloads", "you", "localPlaylist")) {
            assertFalse(dev.PLACEHOLDER.app.networkNoticeNeeded(screen, false))
        }
        assertFalse(dev.PLACEHOLDER.app.networkNoticeNeeded("player", true))
        assertTrue(dev.PLACEHOLDER.app.networkNoticeNeeded("player", false))
        assertTrue(dev.PLACEHOLDER.app.networkNoticeNeeded("search", false))
    }

    @Test fun loadingOrFailedVideoIsDiscardedWhileReadyRebufferingVideoCanStayMini() {
        assertTrue(discardUnstartedVideo(true, false, false, true))
        assertTrue(discardUnstartedVideo(false, true, false, false))
        assertTrue(discardUnstartedVideo(false, false, true, false))
        assertFalse(discardUnstartedVideo(false, false, true, true))
        assertFalse(discardUnstartedVideo(false, false, false, true))
    }
    @Test fun rouletteContinuesFromCurrentFractionalPosition() {
        assertEquals(875f, rouletteSpinDistance(100f, 10, 1, 25))
        assertEquals(400f, rouletteSpinDistance(100f, 10, 6, 0))
        assertEquals(0f, rouletteSpinDistance(100f, 1, 4, 0))
    }
}
