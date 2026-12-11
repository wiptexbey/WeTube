package dev.PLACEHOLDER.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentReplyTest {
    @Test fun acceptsCommentIdsAndRejectsUrlsOrUnexpectedPunctuation() {
        assertTrue(isReplyParentId("Ugz_A.bc-123"))
        assertFalse(isReplyParentId("https://example.test/watch?lc=abc"))
        assertFalse(isReplyParentId("a".repeat(257)))
        assertFalse(isReplyParentId(""))
    }
}
