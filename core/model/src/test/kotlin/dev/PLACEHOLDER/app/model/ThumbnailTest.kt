package dev.PLACEHOLDER.app.model

import org.junit.Assert.*
import org.junit.Test

class ThumbnailTest {
    @Test fun onlyKnownVideoCoversUseOriginalWithNoSizingQuery() {
        assertEquals("https://i.ytimg.com/vi/abcdefghijk/maxresdefault.jpg",
            originalThumbnailUrl("https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg?sqp=small"))
        assertEquals("https://i.ytimg.com/vi_webp/abcdefghijk/maxresdefault.webp",
            originalThumbnailUrl("https://i.ytimg.com/vi_webp/abcdefghijk/mqdefault.webp"))
        for (url in listOf("https://example.test/cover.jpg", "https://i.ytimg.com/avatar.jpg", "http://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg"))
            assertEquals(url, originalThumbnailUrl(url))
        assertNull(originalThumbnailUrl(null))
    }
}
