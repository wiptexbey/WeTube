package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.navigation.playbackErrorCopy
import org.junit.Assert.*
import org.junit.Test

class PlaybackErrorScreenTest {
    @Test fun verifiedAgeAndRegionRestrictionsGetTheirOwnExplanation() {
        assertEquals("Yaş kısıtlamalı video (18+)", playbackErrorCopy("restricted", false, dev.PLACEHOLDER.app.data.repository.ContentIssue.AGE_RESTRICTED).title)
        assertEquals("Bu video özel", playbackErrorCopy("private", false, dev.PLACEHOLDER.app.data.repository.ContentIssue.PRIVATE).title)
        assertEquals("Video açılamadı", playbackErrorCopy("unknown 18+ message", false).title)
    }
    @Test fun failuresHaveSeparateReadablePresentationsWithoutRawServerDetails() {
        assertTrue(playbackErrorCopy("Ağ bağlantısı kesildi 503", false).network)
        assertFalse(playbackErrorCopy("Bağlantı reddedildi 403", true).network)
        assertEquals("Bu videoya erişilemiyor", playbackErrorCopy("HTTP 403", true).title)
        assertEquals("Video açılamadı", playbackErrorCopy("Decoder failed", false).title)
        assertFalse(playbackErrorCopy("HTTP 403", true).description.contains("403"))
    }
}
