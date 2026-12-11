package dev.PLACEHOLDER.app

import androidx.compose.ui.graphics.Color
import dev.PLACEHOLDER.app.navigation.*
import org.junit.Assert.*
import org.junit.Test

class DescriptionActionsTest {
    @Test fun commentTimestampsSeekOnlyWithinTheOpenVideo() {
        assertEquals(90_000L, commentSeekPosition("/watch?v=abcdefghijk&t=90", "abcdefghijk"))
        assertEquals(90_000L, commentSeekPosition("https://youtu.be/abcdefghijk?t=1m30s", "abcdefghijk"))
        assertNull(commentSeekPosition("https://www.youtube.com/watch?v=otherVideo1&t=90", "abcdefghijk"))
        assertNull(commentSeekPosition("https://evil.example/watch?v=abcdefghijk&t=90", "abcdefghijk"))
        assertNull(commentSeekPosition("/watch?v=abcdefghijk", "abcdefghijk"))
        assertEquals(90_000L, commentSeekPosition("/watch?v=abcdefghijk&amp;t=90", "abcdefghijk"))
    }

    @Test fun saveStateAppearsImmediatelyAndFallsBackWhenPendingIsCleared() {
        val stored = setOf("old")
        assertEquals(setOf("new"), pendingSavedIds(stored, mapOf("old" to false, "new" to true)))
        assertEquals(stored, pendingSavedIds(stored, emptyMap()))
    }
    @Test fun relativeAnchorsResolveButNonWebSchemesAreRejected() {
        assertEquals("https://www.youtube.com/watch?v=abcdefghijk&t=30", descriptionTarget("/watch?v=abcdefghijk&amp;t=30"))
        assertEquals("https://example.org/", descriptionTarget("https://example.org/"))
        assertNull(descriptionTarget("javascript:alert(1)"))
        assertNull(descriptionTarget("file:///private"))
        assertNull(descriptionTarget("https://user:password@example.org/"))
        assertEquals("https://example.org/path", descriptionTarget("https://www.youtube.com/redirect?q=https%3A%2F%2Fexample.org%2Fpath"))
        assertNull(descriptionTarget("https://www.youtube.com/redirect?q=javascript%3Aalert(1)"))
    }
    @Test fun timestampsUseHoursMinutesSecondsAndRejectInvalidSeconds() {
        assertEquals(90L, descriptionTimestamp("1:30"))
        assertEquals(3723L, descriptionTimestamp("1:02:03"))
        assertNull(descriptionTimestamp("1:99"))
        val annotated = descriptionLinks("Bölüm 1:30", Color.Magenta, "abcdefghijk") {}
        val link = annotated.getLinkAnnotations(0, annotated.length).single()
        assertEquals(androidx.compose.ui.text.style.TextDecoration.None, (link.item as androidx.compose.ui.text.LinkAnnotation.Url).styles?.style?.textDecoration)
        assertEquals("1:30", annotated.text.substring(link.start, link.end))
        val url = descriptionLinks("https://example.org/1:30", Color.Magenta, "abcdefghijk") {}
        assertEquals(1, url.getLinkAnnotations(0, url.length).size)
    }
}
