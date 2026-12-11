package dev.PLACEHOLDER.app

import org.junit.Assert.*
import org.junit.Test

class IncomingVideoLinkTest {
    @Test fun externalVideoFormatsPreserveTheirTimestamp() {
        for (url in listOf("https://www.youtube.com/watch?v=abcdefghijk&t=30", "https://youtu.be/abcdefghijk?t=30", "https://m.youtube.com/shorts/abcdefghijk?t=30", "https://youtube.com/live/abcdefghijk?t=30", "https://music.youtube.com/watch?v=abcdefghijk&t=30")) {
            assertEquals("https://www.youtube.com/watch?v=abcdefghijk&t=30", incomingVideoLink(url, null))
        }
    }
    @Test fun sharedTextAndInternalPlayerLinksStillWork() {
        assertEquals("https://www.youtube.com/watch?v=abcdefghijk", incomingVideoLink(null, "Watch this https://youtu.be/abcdefghijk."))
        assertEquals("https://www.youtube.com/watch?v=abcdefghijk", incomingVideoLink(null, "abcdefghijk"))
    }
    @Test fun unsupportedOrSpoofedDomainsAreNotTreatedAsVideos() {
        for (url in listOf("https://youtube.com.attacker.test/watch?v=abcdefghijk", "https://attacker@youtube.com/watch?v=abcdefghijk", "file:///watch?v=abcdefghijk", "https://youtube.com/channel/abcdefghijk", "https://example.test/watch?v=abcdefghijk")) {
            assertNull(incomingVideoLink(url, "https://youtu.be/abcdefghijk"))
        }
        assertNull(incomingVideoLink("https://youtu.be/abcdefghijk?x=" + "a".repeat(10000), null))
    }
}
