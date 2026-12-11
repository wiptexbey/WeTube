package dev.PLACEHOLDER.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeekStoryboardTest {
    private val first = "https://i.ytimg.com/sb/video/first.jpg"
    private val second = "https://i.ytimg.com/sb/video/second.jpg"
    private val storyboard = SeekStoryboard(listOf(first, second), 160, 90, 3, 2, 8, 1_000)

    @Test fun selectsTheRightTileInRectangularPages() {
        assertEquals(SeekFrame(first, 0, 0), storyboard.frameAt(0))
        assertEquals(SeekFrame(first, 320, 0), storyboard.frameAt(2_999))
        assertEquals(SeekFrame(first, 0, 90), storyboard.frameAt(3_000))
        assertEquals(SeekFrame(second, 0, 0), storyboard.frameAt(6_000))
        assertEquals(SeekFrame(second, 160, 0), storyboard.frameAt(Long.MAX_VALUE))
    }

    @Test fun ignoresMissingPagesAndUntrustedOrInvalidMetadata() {
        assertNull(storyboard.copy(pages = listOf(first)).frameAt(6_000))
        assertNull(storyboard.copy(pages = listOf("https://i.ytimg.com.example.test/sb")).frameAt(0))
        assertNull(storyboard.copy(intervalMs = 0).frameAt(0))
        assertNull(storyboard.copy(columns = Int.MAX_VALUE).frameAt(0))
    }

    @Test fun seekStripStopsAtTheFirstUnavailableFrameOrTheVideoEnd() {
        assertEquals(0, storyboard.frameCountWithin(0))
        assertEquals(3, storyboard.frameCountWithin(3_000))
        assertEquals(4, storyboard.frameCountWithin(3_001))
        assertEquals(8, storyboard.frameCountWithin(Long.MAX_VALUE))
        assertEquals(6, storyboard.copy(pages = listOf(first)).frameCountWithin(10_000))
    }
}
