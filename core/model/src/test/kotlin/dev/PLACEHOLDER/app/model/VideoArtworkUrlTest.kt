package dev.PLACEHOLDER.app.model

import org.junit.Assert.*
import org.junit.Test

class VideoArtworkUrlTest {
    @Test fun smallAlbumArtworkUsesTheLargeSourceWithoutChangingOtherOptions() {
        val url = "https://yt3.googleusercontent.com/artwork=w120-h120-l90-rj"
        assertEquals("https://yt3.googleusercontent.com/artwork=w1280-h1280-l90-rj", videoArtworkUrl(url))
        assertEquals(url, videoArtworkUrl(url, 96))
        val other = "https://example.test/artwork=w120-h120"
        assertEquals(other, videoArtworkUrl(other))
        assertEquals(null, videoArtworkUrl(null))
    }
    @Test fun videoCoversTryFullResolutionThenKeepTheOriginalAsFallback() {
        val original = "https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg?sqp=small"
        assertEquals(listOf("https://i.ytimg.com/vi/abcdefghijk/maxresdefault.jpg",
            "https://i.ytimg.com/vi/abcdefghijk/hq720.jpg", original), videoArtworkCandidates(original))
        assertEquals("https://i.ytimg.com/vi_webp/abcdefghijk/maxresdefault.webp",
            videoArtworkCandidates("https://i.ytimg.com/vi_webp/abcdefghijk/mqdefault.webp").first())
        assertEquals(listOf("https://example.test/cover.jpg"), videoArtworkCandidates("https://example.test/cover.jpg"))
        assertEquals(listOf("https://i.ytimg.com/vi/abcdefghijk/hq720.jpg?sqp=small", "https://i.ytimg.com/vi/abcdefghijk/maxresdefault.jpg", "https://i.ytimg.com/vi/abcdefghijk/hq720.jpg", "https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg"),
            videoArtworkCandidates("https://i.ytimg.com/vi/abcdefghijk/hq720.jpg?sqp=small"))
        assertTrue(videoArtworkCandidates(null).isEmpty())
    }
}
