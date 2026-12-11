package dev.PLACEHOLDER.app

import org.junit.Assert.*
import org.junit.Test

class LibraryContinuationTest {
    @Test fun duplicateAndEmptyPagesStopInsteadOfLeavingAnEndlessFooter() {
        assertNull(libraryContinuation("old", "fresh", true, setOf("a", "b"), setOf("a", "b")))
        assertNull(libraryContinuation("old", "fresh", true, setOf("a"), emptySet()))
        assertNull(libraryContinuation("old", "old", true, setOf("a"), setOf("b")))
        assertEquals("fresh", libraryContinuation("old", "fresh", true, setOf("a"), setOf("b")))
        assertEquals("fresh", libraryContinuation(null, "fresh", false, emptySet(), emptySet()))
    }
}
