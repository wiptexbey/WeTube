package dev.PLACEHOLDER.app.media
import org.junit.Assert.*
import org.junit.Test
class PlayerFeaturePolicyTest {
    @Test fun sleepAlwaysWinsOverShorts() {
        assertEquals(PlaybackEndAction.STOP, playbackEndAction(true, true))
        assertEquals(PlaybackEndAction.SHORT, playbackEndAction(false, true))
        assertEquals(PlaybackEndAction.NEXT, playbackEndAction(false, false))
    }
    @Test fun shortcutsRejectUnknownAndReservedButtons() {
        assertEquals(setOf("captions", "sleep"), validPlayerShortcuts(setOf("captions", "sleep", "more", "lock", "unknown")))
        assertTrue(validPlayerShortcuts(emptySet()).isEmpty())
        assertEquals(setOf("captions"), PlaybackOptions().playerShortcuts)
    }
}
