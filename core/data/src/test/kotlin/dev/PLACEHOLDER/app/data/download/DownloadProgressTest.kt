package dev.PLACEHOLDER.app.data.download
import org.junit.Assert.*
import org.junit.Test
class DownloadProgressTest {
    @Test fun outOfOrderCallbacksAndRangeRetriesCannotMoveProgressBackwards() {
        var displayed = 0L
        listOf(100L, 400L, 200L, 0L, 500L).forEach {
            val previous = displayed
            displayed = stableTransferredBytes(displayed, it, 1000, 1000)
            assertTrue(displayed >= previous)
        }
        assertEquals(500L, displayed)
    }
    @Test fun resumedWorkKeepsItsSavedProgressUntilBothTrackSizesAreKnown() {
        var displayed = stableTransferredBytes(600, 0, 1000, -1)
        assertEquals(600L, displayed)
        displayed = stableTransferredBytes(displayed, 250, 1000, 1000)
        assertEquals(600L, displayed)
        assertEquals(700L, stableTransferredBytes(displayed, 700, 1000, 1000))
    }
    @Test fun aChangedEntityUsesItsOwnByteCount() {
        assertEquals(10L, stableTransferredBytes(500, 10, 1000, 2000))
    }
}
