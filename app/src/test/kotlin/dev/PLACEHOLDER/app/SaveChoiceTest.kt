package dev.PLACEHOLDER.app

import org.junit.Assert.*
import org.junit.Test

class SaveChoiceTest {
    @Test fun rapidTapsUseThePendingChoiceInsteadOfStaleServerState() {
        var pending: Boolean? = null
        repeat(1001) { pending = nextSaveChoice(false, pending) }
        assertEquals(true, pending)
        assertEquals(false, nextSaveChoice(false, pending))
    }
    @Test fun anOlderResponseCannotEraseTheLatestDecision() {
        var pending = mapOf("video" to false)
        pending = settledSaveChoices(pending, "video", true)
        assertEquals(false, pending["video"])
        pending = pending + ("video" to nextSaveChoice(true, pending["video"]))
        assertEquals(true, pending["video"])
        assertEquals(true, settledSaveChoices(pending, "video", false)["video"])
        assertTrue(settledSaveChoices(pending, "video", true).isEmpty())
    }
}
