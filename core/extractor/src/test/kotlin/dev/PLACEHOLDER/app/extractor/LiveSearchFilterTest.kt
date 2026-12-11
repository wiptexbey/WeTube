package dev.PLACEHOLDER.app.extractor

import org.junit.Assert.*
import org.junit.Test

class LiveSearchFilterTest {
    @Test fun liveFilterOnlyChangesTheScopedInitialSearch() {
        val url = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false"
        val bytes = """{"query":"Minecraft","params":"videos"}""".toByteArray()
        val live = liveSearchBody(url, bytes, true)!!.toString(Charsets.UTF_8)
        assertTrue(live.contains("EgJAAQ%3D%3D"))
        assertTrue(live.contains("Minecraft"))
        assertArrayEquals(bytes, liveSearchBody(url, bytes, false))
        assertArrayEquals(bytes, liveSearchBody("https://example.test/youtubei/v1/search", bytes, true))
        val continuation = """{"continuation":"cursor"}""".toByteArray()
        assertArrayEquals(continuation, liveSearchBody(url, continuation, true))
    }
}
