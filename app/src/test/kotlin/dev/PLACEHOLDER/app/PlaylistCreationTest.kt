package dev.PLACEHOLDER.app

import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class PlaylistCreationTest {
    @Test fun deletionAcceptsContextOnlySuccessButNeverExplicitFailures() {
        fun accepted(body: String) = playlistDeletionConfirmed(Json.parseToJsonElement(body))
        assertTrue(accepted("""{"responseContext":{}}"""))
        assertTrue(accepted("""{"status":"STATUS_SUCCEEDED"}"""))
        assertFalse(accepted("""{"responseContext":{},"status":"STATUS_FAILED"}"""))
        assertFalse(accepted("""{"responseContext":{},"error":{}}"""))
        assertFalse(accepted("{}"))
    }

    @Test fun emptyPlaylistIncludesVideoArrayAndSelectedPrivacy() {
        val body = playlistCreationBody("  Listem  ", "UNLISTED", null)
        assertEquals("Listem", body.getValue("title").jsonPrimitive.content)
        assertEquals("UNLISTED", body.getValue("privacyStatus").jsonPrimitive.content)
        assertTrue(body.getValue("videoIds").jsonArray.isEmpty())
    }
    @Test fun videoIsIncludedAndInvalidInputIsRejected() {
        assertEquals("abcdefghijk", playlistCreationBody("Liste", "PRIVATE", "abcdefghijk")
            .getValue("videoIds").jsonArray.single().jsonPrimitive.content)
        assertThrows(IllegalArgumentException::class.java) { playlistCreationBody(" ", "PRIVATE", null) }
        assertThrows(IllegalArgumentException::class.java) { playlistCreationBody("Liste", "invalid", null) }
        assertThrows(IllegalArgumentException::class.java) { playlistCreationBody("Liste", "PUBLIC", "bad") }
    }
    @Test fun onlyExplicitBadRequestsCanBeRetriedWithAnotherClient() {
        assertTrue(retryPlaylistCreation(400, true))
        assertFalse(retryPlaylistCreation(400, false))
        for (status in listOf(null, 401, 403, 408, 429, 500, 503)) assertFalse(retryPlaylistCreation(status, true))
    }
}
