package dev.PLACEHOLDER.app.data.library
import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test
class DownloadMetadataTest {
    @Test fun aPartialCardCannotEraseAnAlreadyDownloadedChannelProfile() {
        val full = VideoItem("a", "Video", "Channel", "https://example.test/a", channelUrl = "https://channel.test/a", channelAvatarUrl = "https://image.test/a")
        val merged = mergeDownloadMetadata(full, full.copy(channelUrl = null, channelAvatarUrl = null))
        assertEquals(full.channelUrl, merged.channelUrl)
        assertEquals(full.channelAvatarUrl, merged.channelAvatarUrl)
    }
}
