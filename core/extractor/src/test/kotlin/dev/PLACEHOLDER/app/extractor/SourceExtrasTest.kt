package dev.PLACEHOLDER.app.extractor

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.*
import org.junit.Test

class SourceExtrasTest {
    @Test fun discussionLikeStateUsesTheMatchingToolbar() {
        val root = Json.parseToJsonElement("""{"commentViewModel":{"commentId":"UgWanted","commentKey":"key","toolbarStateKey":"toolbar"},"commentEntityPayload":{"key":"key","properties":{"content":{"content":"Hello"}},"author":{"displayName":"Name"},"toolbar":{"likeCountNotliked":"12"}},"engagementToolbarStateEntityPayload":{"key":"toolbar","likeState":"TOOLBAR_LIKE_STATE_LIKED"}}""")
        val comment = communityDiscussion(root, null).page.items.single()
        assertTrue(comment.viewerLiked)
        assertEquals(12, comment.likeCount)
    }

    @Test fun postNavigationAndSubmitButtonCommandsArePreserved() {
        val root = Json.parseToJsonElement("""{"backstagePostRenderer":{"postId":"Ugkx1234567890","navigationEndpoint":{"browseEndpoint":{"browseId":"FEpost_detail","params":"detail-source"}},"voteButton":{"buttonRenderer":{"navigationEndpoint":{"performCommentActionEndpoint":{"action":"like-source"}}}}},"commentSimpleboxRenderer":{"submitButton":{"buttonRenderer":{"navigationEndpoint":{"createCommentEndpoint":{"createCommentParams":"create-source"}}}}}}""")
        val post = communityPage(root).items.single()
        assertEquals("detail-source", post.detailParams)
        assertEquals("FEpost_detail", post.detailBrowseId)
        assertNotNull(post.likeAction)
        val create = communityDiscussion(root, null).createAction!!
        assertEquals("comment/create_comment", create.endpoint)
        assertEquals("create-source", (Json.parseToJsonElement(create.payload) as JsonObject)["createCommentParams"].str())
    }

    @Test fun modernDiscussionUsesActionableIdInsteadOfEntityKey() {
        val root = Json.parseToJsonElement("""{"commentViewModel":{"commentViewModel":{"commentId":"UgRealComment","commentKey":"encoded-entity-key","pinnedText":"Pinned"}},"commentEntityPayload":{"key":"encoded-entity-key","properties":{"content":{"content":"Hello"}},"author":{"displayName":"@Creator","channelId":"UCabcdefghijklmnopqrstuv","isCreator":true}}}""")
        val comment = communityDiscussion(root, null).page.items.single()
        assertEquals("UgRealComment", comment.id)
        assertTrue(comment.isPinned)
        assertTrue(comment.isChannelOwner)
        assertEquals("https://www.youtube.com/channel/UCabcdefghijklmnopqrstuv", comment.authorUrl)
    }

    @Test fun activeVoteButtonsAndNestedCommandsExposeTheCorrectLikeState() {
        fun root(status: String) = Json.parseToJsonElement("""{"postRenderer":{"postId":"Ugkx1234567890","voteStatus":"$status","voteButton":{"buttonRenderer":{"serviceEndpoint":{"performCommentActionEndpoint":{"action":"source-vote-token"}}}}}}""")
        val unliked = communityPage(root("INDIFFERENT")).items.single()
        assertNotNull(unliked.likeAction)
        assertNull(unliked.unlikeAction)
        val liked = communityPage(root("LIKE")).items.single()
        assertTrue(liked.liked)
        assertNotNull(liked.unlikeAction)
        assertNull(liked.likeAction)
        assertNull(communityAction(Json.parseToJsonElement("""{"performCommentActionEndpoint":{"action":null}}""")))
    }
    @Test fun likeCommandsSendOnlyTargetAndTheParamsForTheirStatus() {
        for ((status, path, field) in listOf(Triple("LIKE", "like/like", "likeParams"),
            Triple("INDIFFERENT", "like/removelike", "removeLikeParams"), Triple("DISLIKE", "like/dislike", "dislikeParams"))) {
            val action = communityAction(Json.parseToJsonElement("""{"likeEndpoint":{"status":"$status","target":{"postId":"Ugkx1234567890"},"$field":"required-token","unused":"wrong"}}"""))!!
            assertEquals(path, action.endpoint)
            val payload = Json.parseToJsonElement(action.payload) as JsonObject
            assertEquals(setOf("target", "params"), payload.keys)
            assertEquals("required-token", payload["params"].str())
        }
    }
    @Test fun relativeAvatarsImagePollsAndActionCountsAreKept() {
        val root = Json.parseToJsonElement("""{"postRenderer":{"postId":"Ugkx1234567890","authorThumbnail":{"thumbnails":[{"url":"//yt3.example.org/avatar","width":76}]},"voteCount":{"simpleText":"25"},"actionButtons":{"commentActionButtonsRenderer":{"replyButton":{"buttonRenderer":{"text":{"simpleText":"8"}}}}},"backstageAttachment":{"pollRenderer":{"choices":[{"text":{"simpleText":"Choice"},"image":{"thumbnails":[{"url":"//img.example.org/poll","width":300}]},"selectServiceEndpoint":{"performCommentActionEndpoint":{"action":"source-token"}}}]}}}}""")
        val post = communityPage(root).items.single()
        assertEquals("https://yt3.example.org/avatar", post.avatarUrl)
        assertEquals("25", post.likeCount)
        assertEquals("8", post.commentCount)
        assertEquals("https://img.example.org/poll", post.choices.single().imageUrl)
        assertEquals("comment/perform_comment_action", post.choices.single().action?.endpoint)
        assertNull(communityAction(Json.parseToJsonElement("""{"commandMetadata":{"webCommandMetadata":{"apiUrl":"https://evil.example/"}},"likeEndpoint":{"target":{}}}""")))
    }
    @Test fun modernDiscussionKeepsAuthorAndCommentBody() {
        val root = Json.parseToJsonElement("""{"payload":{"commentEntityPayload":{"key":"comment-one","properties":{"content":{"content":"Hello"},"publishedTime":"Today"},"author":{"displayName":"User","avatarThumbnailUrl":"//yt3.example.org/user"}}}}""")
        val comment = communityDiscussion(root, "initial").page.items.single()
        assertEquals("User", comment.author)
        assertEquals("Hello", comment.text)
        assertEquals("https://yt3.example.org/user", comment.avatarUrl)
    }
    @Test fun postsKeepPollTextImagesAndContinuationWithoutDuplicates() {
        val post = """{"postId":"Ugkx1234567890","authorText":{"runs":[{"text":"Artist"}]},"contentText":{"runs":[{"text":"Choose a song"}]},"backstageAttachment":{"pollRenderer":{"choices":[{"text":{"runs":[{"text":"One"}]}},{"text":{"simpleText":"Two"}}],"totalVotes":{"simpleText":"100 votes"}}}}"""
        val root = Json.parseToJsonElement("""{"contents":[{"backstagePostRenderer":$post},{"backstagePostRenderer":$post},{"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"next"}}}}]}""")
        val page = communityPage(root)
        assertEquals(1, page.items.size)
        assertEquals(listOf("One", "Two"), page.items.single().poll)
        assertEquals("Choose a song", page.items.single().text)
        assertEquals("100 votes", page.items.single().voteCount)
        assertEquals("next", page.nextPageToken)
    }
    @Test fun embeddedJsonRespectsQuotedBracesAndRejectsMalformedData() {
        assertEquals("a } { b", embeddedObject("var ytInitialData = {\"text\":\"a } { b\"};", "ytInitialData")?.get("text").str())
        assertNull(embeddedObject("var ytInitialData = {\"text\":", "ytInitialData"))
        assertEquals("ok", embeddedObject("var ytInitialData = '\\x7b\\x22text\\x22:\\x22ok\\x22\\x7d';", "ytInitialData")?.get("text").str())
    }
    @Test fun creatorCardsUseActualVideoEndpointsAndValidTimeRanges() {
        val root = Json.parseToJsonElement("""{"videoDetails":{"videoId":"source12345"},"endscreen":{"elements":[{"endscreenElementRenderer":{"startMs":"10000","endMs":"20000","title":{"simpleText":"Next"},"endpoint":{"watchEndpoint":{"videoId":"target12345"}}}},{"endscreenElementRenderer":{"startMs":"10000","endMs":"9000","endpoint":{"watchEndpoint":{"videoId":"invalid1234"}}}}]}}""") as JsonObject
        val result = creatorCards(root)!!
        assertEquals("source12345", result.first)
        assertEquals("target12345", result.second.single().video.id)
        assertEquals(10_000L, result.second.single().startMs)
        assertTrue(creatorCards(Json.parseToJsonElement("""{"videoDetails":{"videoId":"source12345"}}""") as JsonObject)!!.second.isEmpty())
    }
    @Test fun creatorCardsInheritEndscreenTimingAndIncludeEarlierVideoCues() {
        val root = Json.parseToJsonElement("""{"videoDetails":{"videoId":"source12345","lengthSeconds":"120"},
          "endscreen":{"endscreenRenderer":{"startMs":"100000","elements":[{"endscreenElementRenderer":{
            "title":{"simpleText":"Next"},"endpoint":{"watchEndpoint":{"videoId":"target12345"}}
          }}]}},"cards":{"cardRenderer":{"cueRanges":[{"startCardActiveMs":"30000","endCardActiveMs":"120000"},
            {"startCardActiveMs":"60000","endCardActiveMs":"65000"}],"content":{"videoInfoCardContentRenderer":{
            "title":{"simpleText":"Earlier"},"action":{"watchEndpoint":{"videoId":"other123456"}}}}}}}""") as JsonObject
        val cards = creatorCards(root)!!.second
        assertEquals(3, cards.size)
        assertEquals(100000L, cards[0].startMs)
        assertEquals(120000L, cards[0].endMs)
        assertEquals(30000L, cards[1].startMs)
        assertEquals(40000L, cards[1].endMs)
        assertEquals(60000L, cards[2].startMs)
        assertEquals("https://i.ytimg.com/vi/target12345/hqdefault.jpg", cards[0].video.thumbnailUrl)
    }
}
