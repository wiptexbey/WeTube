package dev.PLACEHOLDER.app.navigation

import org.junit.Assert.*
import org.junit.Test

class WeakLinkTest {
    @Test fun unknownBandwidthIsNotReportedAsWeak() {
        assertFalse(weakLink(0))
        assertFalse(weakLink(-1))
        assertTrue(weakLink(512))
        assertTrue(weakLink(1499))
        assertFalse(weakLink(1500))
        assertFalse(weakLink(10000))
    }
}
