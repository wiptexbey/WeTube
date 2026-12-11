package dev.PLACEHOLDER.app

import kotlinx.serialization.json.*

internal data class LiveChatMessage(val id: String, val author: String, val avatar: String?, val text: String, val authorId: String)
internal data class LiveChatCursor(val videoId: String, val token: String, val visitor: String?, val channelId: String?, val authenticated: Boolean)
internal data class LiveChatPage(val messages: List<LiveChatMessage>, val token: String?, val delayMs: Long,
    val sendParams: String?, val deleted: Set<String>, val deletedAuthors: Set<String>, val cursor: LiveChatCursor? = null)

internal fun liveChatPage(value: JsonElement): LiveChatPage {
    val nodes = nativeNodes(value).toList()
    fun field(key: String) = nodes.firstNotNullOfOrNull { it[key] as? JsonObject }
    val root = value as? JsonObject
    val contents = ((root?.get("continuationContents") as? JsonObject)?.get("liveChatContinuation") as? JsonObject) ?: root
    // Menu/filter tokens must never replace the chat's own polling continuation.
    val entry = (contents?.get("continuations") as? JsonArray)?.firstOrNull() as? JsonObject
    val continuation = (entry?.get("timedContinuationData") ?: entry?.get("invalidationContinuationData")
        ?: entry?.get("reloadContinuationData")) as? JsonObject
    val messages = nodes.mapNotNull { node ->
        val item = (node["liveChatTextMessageRenderer"] ?: node["liveChatPaidMessageRenderer"]) as? JsonObject ?: return@mapNotNull null
        val id = nativeText(item["id"])
        val text = nativeText(item["message"])
        if (id.isBlank() || text.isBlank()) return@mapNotNull null
        val photo = nativeNodes(item["authorPhoto"] ?: JsonNull).mapNotNull { nativeText(it["url"]).takeIf { url -> url.startsWith("https://") } }.lastOrNull()
        LiveChatMessage(id, nativeText(item["authorName"]), photo, text, nativeText(item["authorExternalChannelId"]))
    }.distinctBy { it.id }
    return LiveChatPage(messages, nativeText(continuation?.get("continuation")).takeIf(String::isNotBlank),
        nativeText(continuation?.get("timeoutMs")).toLongOrNull()?.coerceIn(2_000, 15_000) ?: 5_000,
        field("sendLiveChatMessageEndpoint")?.let { nativeText(it["params"]).takeIf(String::isNotBlank) },
        nodes.mapNotNull { (it["markChatItemAsDeletedAction"] as? JsonObject)?.let { action -> nativeText(action["targetItemId"]).takeIf(String::isNotBlank) } }.toSet(),
        nodes.mapNotNull { (it["markChatItemsByAuthorAsDeletedAction"] as? JsonObject)?.let { action -> nativeText(action["externalChannelId"]).takeIf(String::isNotBlank) } }.toSet())
}

internal fun mergeLiveChat(previous: List<LiveChatMessage>, page: LiveChatPage): List<LiveChatMessage> =
    (previous + page.messages).associateBy { it.id }.values
        .filterNot { it.id in page.deleted || it.authorId in page.deletedAuthors }.takeLast(200)

internal fun liveChatVisitor(value: JsonElement): String? = nativeText(
    ((value as? JsonObject)?.get("responseContext") as? JsonObject)?.get("visitorData")).takeIf(String::isNotBlank)

internal fun liveChatOwner(value: JsonElement, channelUrl: String?): String? {
    val pattern = Regex("UC[A-Za-z0-9_-]{22}")
    val known = channelUrl?.substringAfter("/channel/", "")?.substringBefore('/')?.substringBefore('?')
    if (known?.matches(pattern) == true) return known
    val secondary = nativeNodes(value).firstNotNullOfOrNull { it["videoSecondaryInfoRenderer"] as? JsonObject }
    val owner = secondary?.get("owner") ?: return null
    return nativeNodes(owner).firstNotNullOfOrNull {
        (it["browseEndpoint"] as? JsonObject)?.get("browseId")?.let(::nativeText)?.takeIf(pattern::matches)
    }
}

// Wire layout verified against YouTube.js protos/misc/params.proto: LiveMessageParams.
internal fun liveChatSendParams(videoId: String, channelId: String): String {
    require(videoId.matches(Regex("[A-Za-z0-9_-]{11}")))
    require(channelId.matches(Regex("UC[A-Za-z0-9_-]{22}")))
    fun varint(value: Int): ByteArray {
        var number = value
        val bytes = java.io.ByteArrayOutputStream()
        do { val next = number and 127; number = number ushr 7; bytes.write(next or if (number > 0) 128 else 0) } while (number > 0)
        return bytes.toByteArray()
    }
    fun field(id: Int, bytes: ByteArray) = varint(id * 8 + 2) + varint(bytes.size) + bytes
    val ids = field(1, channelId.encodeToByteArray()) + field(2, videoId.encodeToByteArray())
    val payload = field(1, field(5, ids)) + byteArrayOf(16, 1, 24, 4)
    val encoded = java.util.Base64.getEncoder().encodeToString(payload)
    return java.util.Base64.getEncoder().encodeToString(java.net.URLEncoder.encode(encoded, "UTF-8").encodeToByteArray())
}
