package dev.PLACEHOLDER.app.innertube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoAddressTest {
    @Test fun `playback links retain only a validated start time`() {
        val id = "abcdefghijk"
        val canonical = VideoAddress.canonical(id)
        assertEquals("$canonical&t=3723", VideoAddress.playbackLink("youtu.be/$id?t=1h2m3s&si=private"))
        assertEquals(45_000L, VideoAddress.startMillis("$canonical#t=45s"))
        assertEquals(0L, VideoAddress.startMillis("$canonical&start=0"))
        assertEquals(1_234_000L, VideoAddress.startMillis(VideoAddress.atTime(id, 1_234)))
        assertEquals(canonical, VideoAddress.playbackLink("$canonical&t=1&t=2"))
        assertNull(VideoAddress.startMillis("$canonical&t=-10"))
        assertNull(VideoAddress.startMillis("$canonical&t=${Long.MAX_VALUE}"))
        assertNull(VideoAddress.startMillis("https://youtu.be.example.test/$id?t=30"))
    }
    @Test
    fun `watch links lose tracking parameters and normalize to canonical url`() {
        assertEquals(
            "https://www.youtube.com/watch?v=abcdefghijk",
            VideoAddress.normalize("https://m.youtube.com/watch?v=abcdefghijk&si=private&t=10"),
        )
    }

    @Test
    fun `short links and shorts are accepted`() {
        assertEquals("abcdefghijk", VideoAddress.id("https://youtu.be/abcdefghijk?si=tracking"))
        assertEquals("abcdefghijk", VideoAddress.id("https://www.youtube.com/shorts/abcdefghijk"))
    }

    @Test
    fun `host suffix tricks credentials and unsupported schemes are rejected`() {
        listOf(
            "https://youtube.com.attacker.test/watch?v=abcdefghijk",
            "https://youtube.com@attacker.test/watch?v=abcdefghijk",
            "https://attacker@www.youtube.com/watch?v=abcdefghijk",
            "file:///watch?v=abcdefghijk",
            "https://youtu.be/short",
            "https://www.youtube.com/watch?v=abcdefghijk&v=lmnopqrstuv",
        ).forEach { assertNull(it, VideoAddress.normalize(it)) }
    }

    @Test
    fun `raw video ids are supported without treating search queries as links`() {
        assertEquals("abcdefghijk", VideoAddress.id("abcdefghijk"))
        assertNull(VideoAddress.normalize("kotlin android videos"))
    }
}
