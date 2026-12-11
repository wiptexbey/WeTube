package dev.PLACEHOLDER.app.data.library

import org.junit.Assert.*
import org.junit.Test

class FollowNotificationChannelsTest {
    @Test fun inAppSoundSelectionUsesDistinctStableAndroidChannelsAndRejectsUnsafeSources() {
        val url = "https://www.youtube.com/channel/one"
        assertNotEquals(followNotificationChannelId(url, "default"), followNotificationChannelId(url, "silent"))
        assertEquals(followNotificationChannelId(url, "default"), followNotificationChannelId("https://www.youtube.com/channel/two", "default"))
        assertEquals(followNotificationChannelId(url, "content://media/internal/audio/media/1"), followNotificationChannelId(url, "content://media/internal/audio/media/1"))
        assertEquals("default", normalizedFollowSound("https://example.org/sound"))
        assertEquals("default", normalizedFollowSound("file:///private/sound"))
        assertEquals("content://media/internal/audio/media/1", normalizedFollowSound("content://media/internal/audio/media/1"))
    }
    @Test fun soundPreferencesStayWithTheSameChannelAndDoNotCollideAcrossChannels() {
        val first = followNotificationChannelId("https://www.youtube.com/channel/one")
        assertEquals(first, followNotificationChannelId(" https://www.youtube.com/channel/one/ "))
        assertNotEquals(first, followNotificationChannelId("https://www.youtube.com/channel/two"))
        assertEquals(40, first.length)
        assertTrue(first.matches(Regex("uploads_[0-9a-f]{32}")))
    }
}
