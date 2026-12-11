package dev.PLACEHOLDER.app.media

import org.junit.Assert.assertEquals
import org.junit.Test

class TranscriptReaderTest {
    @Test fun ordersTimestampsAndDropsNearbyRepeatedCaptions() {
        val beginning = TranscriptLine(1_000, "Bir")
        val next = TranscriptLine(8_000, "İki")
        val later = TranscriptLine(12_000, "İki")
        assertEquals(listOf(beginning, next, later),
            normalizeTranscript(listOf(later, next, beginning, beginning.copy(positionMs = 1_030))))
    }
}
