package dev.PLACEHOLDER.app.extractor

import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test

class ChannelIdentityTest {
    @Test fun uploadsKeepTheRequestedChannelIdentityWhenSourceUsesAHandle() {
        val requested = "https://www.youtube.com/channel/UCaaaaaaaaaaaaaaaaaaaaaa"
        val item = VideoItem("id", "Title", "Artist", "https://example.test/video", channelUrl = "https://www.youtube.com/@artist")
        assertEquals(requested, withChannelIdentity(item, requested, "Artist", null).channelUrl)
    }

    @Test fun missingChannelImagesAreInheritedWithoutOverwritingExistingIdentity() {
        val video = VideoItem("id", "title", "", "https://example.test/video")
        val filled = withChannelIdentity(video, "channel", "Artist", "https://example.test/avatar")
        assertEquals("Artist", filled.channel)
        assertEquals("channel", filled.channelUrl)
        assertEquals("https://example.test/avatar", filled.channelAvatarUrl)
        assertEquals(filled.copy(channelUrl = "other"), withChannelIdentity(filled, "other", "Other", "https://example.test/other"))
    }
}
