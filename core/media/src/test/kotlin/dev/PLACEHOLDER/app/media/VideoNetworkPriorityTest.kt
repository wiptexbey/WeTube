package dev.PLACEHOLDER.app.media

import org.junit.Assert.*
import org.junit.Test

class VideoNetworkPriorityTest {
    @Test fun accountReadsWaitOnlyWhileVideoNeedsTheNetwork() {
        assertTrue(videoNeedsNetworkPriority(true, false, false))
        assertTrue(videoNeedsNetworkPriority(false, true, false))
        assertFalse(videoNeedsNetworkPriority(false, false, false))
        assertFalse(videoNeedsNetworkPriority(false, true, true))
        assertTrue(videoNeedsNetworkPriority(true, true, true))
    }
}
