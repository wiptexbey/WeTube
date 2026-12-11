package dev.PLACEHOLDER.app.media

import org.junit.Assert.*
import org.junit.Test

class PlaybackPreferencesTest {
    @Test fun seekIntervalsRejectCorruptOrUnsupportedPreferences() {
        listOf(5, 10, 15, 30).forEach { assertEquals(it, validSeekSeconds(it)) }
        listOf(-1, 0, 7, Int.MAX_VALUE).forEach { assertEquals(10, validSeekSeconds(it)) }
    }
    @Test fun extendedSpeedsRemainBoundedAndFinite() {
        assertEquals(2.5f, validPlaybackSpeed(2.5f), 0f)
        assertEquals(3f, validPlaybackSpeed(3f), 0f)
        assertEquals(3f, validPlaybackSpeed(10f), 0f)
        assertEquals(0.5f, validPlaybackSpeed(0f), 0f)
        assertEquals(1f, validPlaybackSpeed(Float.NaN), 0f)
        assertEquals(1f, validPlaybackSpeed(Float.POSITIVE_INFINITY), 0f)
    }
}
