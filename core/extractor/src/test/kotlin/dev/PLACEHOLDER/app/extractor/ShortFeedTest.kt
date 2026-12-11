package dev.PLACEHOLDER.app.extractor

import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortFeedTest {
    @Test
    fun `shorts alternate creators and cap repeated creators per page`() {
        val dominant = (1..8).map { short("a$it", "A") }
        val mixed = mixShorts(dominant + short("b1", "B") + short("c1", "C") + dominant.first())
        assertEquals(listOf("a1", "b1", "c1", "a2"), mixed.map { it.id })
        assertFalse(shortsPageReady(dominant))
        assertTrue(shortsPageReady(dominant + short("b1", "B")))
    }

    private fun short(id: String, channel: String) =
        VideoItem(id, id, channel, "https://example.test/$id", isShort = true)
}
