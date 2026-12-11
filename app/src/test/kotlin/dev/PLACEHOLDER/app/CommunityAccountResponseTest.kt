package dev.PLACEHOLDER.app

import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class CommunityAccountResponseTest {
    @Test fun postAndCommentsParametersUseTheirOwnProtocolFields() {
        val channel = "UCabcdefghijklmnopqrstuv"
        val post = "Ugkx1234567890"
        val request = communityPostRequest(post, channel)
        assertEquals("FEpost_detail", nativeText(request["browseId"]))
        val detail = java.util.Base64.getUrlDecoder().decode(java.net.URLDecoder.decode(nativeText(request["params"]), "UTF-8"))
        assertEquals(0xc2, detail[0].toInt() and 255)
        assertEquals(3, detail[1].toInt())
        assertTrue(detail.toString(Charsets.UTF_8).contains(post))
        assertEquals(2, Regex(channel).findAll(detail.toString(Charsets.UTF_8)).count())
        val comments = java.util.Base64.getDecoder().decode(java.net.URLDecoder.decode(communityPostCommentsToken(post, channel), "UTF-8"))
        assertTrue(comments.toString(Charsets.UTF_8).contains("FEcomment_post_detail_page_web_top_level"))
        assertFalse(detail.contentEquals(comments))
    }
    @Test(expected = IllegalArgumentException::class) fun malformedChannelIsRejectedBeforeNetworkAccess() {
        communityPostRequest("Ugkx1234567890", "not-a-channel")
    }

    @Test fun postsTabUsesItsSourceEndpointAndRejectsAnotherChannel() {
        val root = Json.parseToJsonElement("""{"tabRenderer":{"title":"Posts","endpoint":{"browseEndpoint":{"browseId":"UC123","params":"source-posts-tab"},"commandMetadata":{"webCommandMetadata":{"url":"/@channel/posts"}}}}}""")
        assertEquals("source-posts-tab", nativeText(communityPostsRequest(root, "UC123")?.get("params")))
        assertNull(communityPostsRequest(root, "UCother"))
    }
    private fun cursor(token: String, request: String = "CONTINUATION_REQUEST_TYPE_BROWSE") =
        """{"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"$token","request":"$request"}}}}"""
    @Test fun usesAuthenticatedCommentSectionRatherThanAnotherShelf() {
        val root = Json.parseToJsonElement("""{"contents":[${cursor("wrong-shelf")},{"itemSectionRenderer":{"sectionIdentifier":"comment-item-section","contents":[${cursor("account-comments")}]}}]}""")
        assertEquals(CommunityCommentsCursor("account-comments", "browse"), communityCommentsCursor(root))
    }
    @Test fun ambiguousMissingOrUnknownCursorsAreRejected() {
        assertNull(communityCommentsCursor(Json.parseToJsonElement("[${cursor("one")},${cursor("two")}]")))
        assertNull(communityCommentsCursor(Json.parseToJsonElement(cursor("one", "UNKNOWN"))))
        assertEquals("next", communityCommentsCursor(Json.parseToJsonElement(cursor("one", "CONTINUATION_REQUEST_TYPE_WATCH_NEXT")))?.endpoint)
    }
}
