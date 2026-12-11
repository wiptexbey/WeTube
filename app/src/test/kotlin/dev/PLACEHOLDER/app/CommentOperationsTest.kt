package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.navigation.ownComment
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class CommentOperationsTest {
    @Test fun focusedRequestCarriesBothTheVideoAndSelectedComment() {
        val bytes = java.util.Base64.getDecoder().decode(java.net.URLDecoder.decode(focusedCommentToken("abcdefghijk", "UgwSelectedComment"), "UTF-8"))
        val text = bytes.toString(Charsets.UTF_8)
        assertTrue(text.contains("abcdefghijk"))
        assertTrue(text.contains("UgwSelectedComment"))
        assertTrue(text.contains("comments-section"))
        assertTrue(runCatching { focusedCommentToken("invalid", "UgwSelectedComment") }.isFailure)
    }
    @Test fun commandsAreBoundToTheSelectedCommentToolbar() {
        val root = Json.parseToJsonElement("""{"items":[{"commentViewModel":{"commentId":"wanted","toolbarSurfaceKey":"wanted-toolbar"}},{"engagementToolbarSurfaceEntityPayload":{"key":"other-toolbar","likeCommand":{"performCommentActionEndpoint":{"action":"wrong"}}}},{"engagementToolbarSurfaceEntityPayload":{"key":"wanted-toolbar","likeCommand":{"innertubeCommand":{"performCommentActionEndpoint":{"action":"correct"}}}}}]}""")
        val action = commentCommand(root, "wanted", CommentOperation.LIKE)!!
        assertEquals("comment/perform_comment_action", action.endpoint)
        assertEquals("[\"correct\"]", action.payload["actions"].toString())
        assertNull(commentCommand(root, "missing", CommentOperation.LIKE))
        assertNull(commentCommand(root, "wanted", CommentOperation.DELETE))
    }
    @Test fun ownCommentNeverTrustsAnotherHostOrAnotherChannel() {
        assertTrue(ownComment("https://www.youtube.com/channel/UCown", "UCown"))
        assertFalse(ownComment("https://evil.example/channel/UCown", "UCown"))
        assertFalse(ownComment("https://www.youtube.com/channel/UCother", "UCown"))
        assertFalse(ownComment(null, "UCown"))
    }
    @Test fun translationEncodesUtf8AndRejectsInvalidLanguagesOrEmptyText() {
        val decoded = java.util.Base64.getDecoder().decode(java.net.URLDecoder.decode(commentTranslationParams("Merhaba dünya 😀", "en"), "UTF-8"))
        assertTrue(decoded.toList().windowed("Merhaba dünya".encodeToByteArray().size).any { it.toByteArray().contentEquals("Merhaba dünya".encodeToByteArray()) })
        assertEquals(22, decoded[1].toInt())
        assertTrue(runCatching { commentTranslationParams("😀", "en") }.isFailure)
        assertTrue(runCatching { commentTranslationParams("Hello", "../") }.isFailure)
    }
}
