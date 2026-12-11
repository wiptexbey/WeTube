package dev.PLACEHOLDER.app

import org.junit.Assert.*
import org.junit.Test

class PictureInPictureTest {
    @Test fun closingTheFloatingWindowPausesButScreenOffAndRotationDoNot() {
        assertTrue(shouldPauseDismissedPip(true, true, false))
        assertFalse(shouldPauseDismissedPip(false, true, false))
        assertFalse(shouldPauseDismissedPip(true, false, false))
        assertFalse(shouldPauseDismissedPip(true, true, true))
    }
}
