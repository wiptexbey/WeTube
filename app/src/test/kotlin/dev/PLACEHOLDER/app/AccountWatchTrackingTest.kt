package dev.PLACEHOLDER.app

import java.net.URI
import org.junit.Assert.*
import org.junit.Test

class AccountWatchTrackingTest {
    private val nonce = "abcdefghijklmnop"

    @Test fun trackingUsesTheClientThatActuallySuppliedThePlayerResponse() {
        val web = accountWatchUrl("https://s.youtube.com/api/stats/playback", nonce, clientKind = "WEB")
        assertTrue(web.contains("c=web&"))
        assertTrue(web.contains("cver=${accountClientVersion("WEB")}"))
        val android = accountWatchUrl("https://s.youtube.com/api/stats/playback", nonce, clientKind = "ANDROID")
        assertTrue(android.contains("c=android&"))
        assertTrue(android.contains("cver=${accountClientVersion("ANDROID")}"))
        assertThrows(IllegalStateException::class.java) { accountClientVersion("unknown") }
    }

    @Test fun keepsSignedTrackingParametersAndUsesOnlyTheTrustedYoutubeHost() {
        val result = URI(accountWatchUrl("https://s.youtube.com/api/stats/playback?ei=signed%2Bvalue&cpn=old", nonce))
        assertEquals("www.youtube.com", result.host)
        assertTrue(result.rawQuery.contains("ei=signed%2Bvalue"))
        assertTrue(result.rawQuery.contains("cpn=$nonce"))
        assertFalse(result.rawQuery.contains("cpn=old"))
    }

    @Test fun rejectsForeignHostsAndUnexpectedTrackingPathsBeforeSendingCredentials() {
        for (url in listOf("https://youtube.com.evil.test/api/stats/playback", "http://www.youtube.com/api/stats/playback",
            "https://www.youtube.com/redirect", "https://user@www.youtube.com/api/stats/playback")) {
            assertThrows(IllegalArgumentException::class.java) { accountWatchUrl(url, nonce) }
        }
    }

    @Test fun watchTimeUsesTheRealPositionAndTheSamePlaybackNonce() {
        val result = accountWatchUrl("https://s.youtube.com/api/stats/watchtime?ei=x", nonce, 24L)
        assertTrue(result.contains("cmt=24.000"))
        assertTrue(result.contains("final=1"))
        assertTrue(result.contains("cpn=$nonce"))
    }
}
