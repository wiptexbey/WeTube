package dev.PLACEHOLDER.app

import kotlinx.serialization.json.*

internal data class CommunityCommentsCursor(val token: String, val endpoint: String)

internal fun communityPostsRequest(response: JsonElement, channelId: String): JsonObject? = nativeNodes(response)
    .mapNotNull { it["tabRenderer"] as? JsonObject }.firstNotNullOfOrNull { tab ->
        val endpoint = tab["endpoint"] as? JsonObject ?: return@firstNotNullOfOrNull null
        val metadata = (endpoint["commandMetadata"] as? JsonObject)?.get("webCommandMetadata") as? JsonObject
        val url = nativeText(metadata?.get("url")).substringBefore('?').trimEnd('/')
        val title = nativeText(tab["title"]).lowercase(java.util.Locale.ROOT)
        if (!url.endsWith("/posts") && !url.endsWith("/community") && title !in setOf("posts", "community", "gönderiler", "topluluk")) return@firstNotNullOfOrNull null
        val browse = endpoint["browseEndpoint"] as? JsonObject ?: return@firstNotNullOfOrNull null
        if (nativeText(browse["browseId"]) != channelId || nativeText(browse["params"]).isBlank()) return@firstNotNullOfOrNull null
        JsonObject(browse.filterKeys { it in setOf("browseId", "params") })
    }

internal fun communityCommentsCursor(response: JsonElement): CommunityCommentsCursor? {
    val sections = nativeNodes(response).mapNotNull { it["itemSectionRenderer"] as? JsonObject }
        .filter { nativeText(it["sectionIdentifier"]).contains("comment", true) || nativeText(it["targetId"]).contains("comment", true) }.toList()
    val candidates = (if (sections.isEmpty()) nativeNodes(response) else sections.asSequence().flatMap(::nativeNodes))
        .mapNotNull { it["continuationItemRenderer"] as? JsonObject }.mapNotNull { item ->
            val endpoint = item["continuationEndpoint"] as? JsonObject ?: return@mapNotNull null
            val command = endpoint["continuationCommand"] as? JsonObject ?: return@mapNotNull null
            val token = nativeText(command["token"]).takeIf { it.length in 1..32_768 } ?: return@mapNotNull null
            val path = when (nativeText(command["request"])) {
                "CONTINUATION_REQUEST_TYPE_WATCH_NEXT" -> "next"
                "CONTINUATION_REQUEST_TYPE_BROWSE" -> "browse"
                else -> return@mapNotNull null
            }
            CommunityCommentsCursor(token, path)
        }.distinct().toList()
    // Never mistake another shelf's continuation for the comment section.
    return candidates.singleOrNull()
}

private fun postVarint(value: Int): ByteArray {
    var number = value
    return java.io.ByteArrayOutputStream().apply {
        do { val next = number and 127; number = number ushr 7; write(next or if (number > 0) 128 else 0) } while (number > 0)
    }.toByteArray()
}
private fun postField(number: Int, value: ByteArray) = postVarint(number * 8 + 2) + postVarint(value.size) + value
private fun postText(number: Int, value: String) = postField(number, value.encodeToByteArray())
private fun postEncoded(value: ByteArray, urlSafe: Boolean = true): String = java.net.URLEncoder.encode(
    (if (urlSafe) java.util.Base64.getUrlEncoder() else java.util.Base64.getEncoder()).encodeToString(value), "UTF-8")

// Field definitions match YouTube.js CommunityPostParams and CommunityPostCommentsParam.
internal fun communityPostRequest(postId: String, channelId: String): JsonObject {
    require(postId.matches(Regex("[A-Za-z0-9_-]{10,200}")) && channelId.matches(Regex("UC[A-Za-z0-9_-]{22}")))
    val params = postEncoded(postField(56, postText(2, channelId) + postText(3, postId) + postText(11, channelId)))
    return buildJsonObject { put("browseId", "FEpost_detail"); put("params", params) }
}
internal fun communityPostCommentsToken(postId: String, channelId: String): String {
    communityPostRequest(postId, channelId) // Validate before building a continuation.
    val data = byteArrayOf(120, 2) + postText(29, postId) + postText(30, channelId)
    val section = postText(2, "posts") + postField(53, postField(4, data) + postText(8, "comments-section"))
    val container = postText(2, "FEcomment_post_detail_page_web_top_level") + postText(3, postEncoded(section))
    return postEncoded(postField(80226972, container), false)
}
