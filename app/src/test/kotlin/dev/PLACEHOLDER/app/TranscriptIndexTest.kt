package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.media.TranscriptLine
import dev.PLACEHOLDER.app.navigation.transcriptIndex
import org.junit.Assert.assertEquals
import org.junit.Test

class TranscriptIndexTest {
    @Test fun findsTheMostRecentLineWhenSeekingForwardAndBackward() {
        val lines = listOf(800L, 1_900L, 6_300L).map { TranscriptLine(it, "Satır") }
        assertEquals(-1, transcriptIndex(lines, 0))
        assertEquals(2, transcriptIndex(lines, 90_000))
        assertEquals(0, transcriptIndex(lines, 1_899))
        assertEquals(1, transcriptIndex(lines, 1_900))
    }
}
