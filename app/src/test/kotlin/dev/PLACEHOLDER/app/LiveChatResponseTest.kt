package dev.PLACEHOLDER.app

import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class LiveChatResponseTest {
    @Test fun parsesMessagesContinuationsAndServerProvidedWriteParams() {
        val page = liveChatPage(Json.parseToJsonElement("""{
          "continuations":[{"timedContinuationData":{"continuation":"next","timeoutMs":1}}],
          "actions":[{"addChatItemAction":{"item":{"liveChatTextMessageRenderer":{
            "id":"m1","authorName":{"simpleText":"Ayşe"},"authorExternalChannelId":"uc1",
            "message":{"runs":[{"text":"Merhaba "},{"text":"dünya"}]},
            "authorPhoto":{"thumbnails":[{"url":"https://example.test/avatar"}]}
          }}}}],"sendLiveChatMessageEndpoint":{"params":"server-params"}
        }"""))
        assertEquals("next", page.token)
        assertEquals(2000L, page.delayMs)
        assertEquals("server-params", page.sendParams)
        assertEquals("Ayşe", page.messages.single().author)
        assertEquals("Merhaba dünya", page.messages.single().text)
        assertEquals("https://example.test/avatar", page.messages.single().avatar)
    }
    @Test fun deletedMessagesDisappearAndMemoryIsBounded() {
        val previous = (0..210).map { LiveChatMessage("m$it", "User", null, "text", "a$it") }
        val page = liveChatPage(Json.parseToJsonElement("""{"actions":[
            {"markChatItemAsDeletedAction":{"targetItemId":"m210"}},
            {"markChatItemsByAuthorAsDeletedAction":{"externalChannelId":"a209"}}
        ]}"""))
        val result = mergeLiveChat(previous, page)
        assertEquals(200, result.size)
        assertFalse(result.any { it.id == "m210" || it.authorId == "a209" })
    }
    @Test fun filterMenuContinuationsCannotReplaceTheActualChatToken() {
        val initial = Json.parseToJsonElement("""{
            "header":{"menu":{"timedContinuationData":{"continuation":"wrong-filter"}}},
            "continuations":[{"reloadContinuationData":{"continuation":"initial-chat"}}]
        }""")
        assertEquals("initial-chat", liveChatPage(initial).token)
        val poll = Json.parseToJsonElement("""{
            "continuationContents":{"liveChatContinuation":{
                "header":{"menu":{"timedContinuationData":{"continuation":"wrong-menu"}}},
                "continuations":[{"invalidationContinuationData":{"continuation":"next-chat","timeoutMs":5000}}]
            }}
        }""")
        assertEquals("next-chat", liveChatPage(poll).token)
        assertEquals(5000L, liveChatPage(poll).delayMs)
        assertNull(liveChatPage(Json.parseToJsonElement("""{"header":{"reloadContinuationData":{"continuation":"not-a-chat-token"}}}""")).token)
    }
    @Test fun sendParamsMatchThePublishedWireLayoutAndDoubleEncoding() {
        val channel = "UC" + "a".repeat(22)
        val video = "abcdefghijk"
        val outer = java.util.Base64.getDecoder().decode(liveChatSendParams(video, channel)).decodeToString()
        val wire = java.util.Base64.getDecoder().decode(java.net.URLDecoder.decode(outer, "UTF-8"))
        val expected = byteArrayOf(10, 41, 42, 39, 10, 24) + channel.encodeToByteArray() +
            byteArrayOf(18, 11) + video.encodeToByteArray() + byteArrayOf(16, 1, 24, 4)
        assertArrayEquals(expected, wire)
    }
    @Test fun ownerAndVisitorRemainBoundToTheActualVideo() {
        val owner = "UC" + "a".repeat(22)
        val unrelated = "UC" + "b".repeat(22)
        val response = Json.parseToJsonElement("""{
            "responseContext":{"visitorData":"visitor"},
            "recommendation":{"videoOwnerRenderer":{"browseEndpoint":{"browseId":"$unrelated"}}}
        }""")
        assertEquals("visitor", liveChatVisitor(response))
        assertNull(liveChatOwner(response, null))
        assertEquals(owner, liveChatOwner(response, "https://www.youtube.com/channel/$owner"))
    }
}
