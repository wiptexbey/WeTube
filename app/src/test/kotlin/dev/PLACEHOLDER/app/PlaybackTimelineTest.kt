package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.Chapter
import dev.PLACEHOLDER.app.navigation.chapterIndexAt
import dev.PLACEHOLDER.app.navigation.liveDelayMs
import dev.PLACEHOLDER.app.navigation.timelineChapters
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackTimelineTest {
    @Test fun liveDelayUsesTheSourceDefaultAndIgnoresSmallDrift() {
        assertEquals(0L, liveDelayMs(60_000, 60_000))
        assertEquals(0L, liveDelayMs(60_000, 55_001))
        assertEquals(5_000L, liveDelayMs(60_000, 55_000))
        assertEquals(41_000L, liveDelayMs(60_000, 19_000))
        assertEquals(0L, liveDelayMs(-1, 19_000))
        assertEquals(0L, liveDelayMs(60_000, 61_000))
    }

    @Test fun markersStayInsideTheVideoAndHaveUniquePositions() {
        val intro = Chapter("Intro", 0)
        val chapter = Chapter("Chapter", 5)
        val input = listOf(chapter, intro, Chapter("Duplicate", 5), Chapter("Before start", -1),
            Chapter(" ", 2), Chapter("At end", 10), Chapter("Outside", Long.MAX_VALUE))

        assertEquals(listOf(intro, chapter), timelineChapters(input, 10_000))
        assertEquals(0, timelineChapters(input, 0).size)
    }

    @Test fun seekingUsesChapterAtOrBeforeTheScrubber() {
        val chapters = listOf(Chapter("First", 2), Chapter("Second", 5))

        assertEquals(-1, chapterIndexAt(chapters, 1_999))
        assertEquals(0, chapterIndexAt(chapters, 4_999))
        assertEquals(1, chapterIndexAt(chapters, 5_000))
        assertEquals(1, chapterIndexAt(chapters, 24_000))
        assertEquals(-1, chapterIndexAt(emptyList(), 5_000))
    }
}
