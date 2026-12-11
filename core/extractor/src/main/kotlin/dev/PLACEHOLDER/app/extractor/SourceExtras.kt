package dev.PLACEHOLDER.app.extractor

import dev.PLACEHOLDER.app.model.*
import kotlinx.serialization.json.*

internal fun JsonElement?.obj() = this as? JsonObject
internal fun JsonElement?.str() = (this as? JsonPrimitive)?.contentOrNull.orEmpty()
internal fun JsonElement?.label(): String = obj()?.let { node ->
    node["simpleText"].str().ifBlank {
        (node["runs"] as? JsonArray).orEmpty().joinToString("") { it.obj()?.get("text").str() }
    }
}.orEmpty()
internal fun JsonElement?.image(): String? = (obj()?.get("thumbnails") as? JsonArray)
    .orEmpty().mapNotNull { it.obj() }.filter { it["url"].str().let { url -> url.startsWith("https://") || url.startsWith("//") } }
    .maxByOrNull { it["width"].str().toIntOrNull() ?: 0 }?.get("url").str()
    .let { if (it.startsWith("//")) "https:$it" else it }.takeIf { it.isNotBlank() }
internal fun JsonElement.objects(key: String): List<JsonObject> = buildList {
    fun visit(node: JsonElement) {
        when (node) {
            is JsonObject -> { node[key].obj()?.let(::add); node.values.forEach(::visit) }
            is JsonArray -> node.forEach(::visit)
            else -> Unit
        }
    }
    visit(this@objects)
}

// Decode one JSON object without letting braces in quoted text terminate it.
internal fun embeddedObject(html: String, variable: String): JsonObject? {
    val marker = Regex("(?:var\\s+)?" + Regex.escape(variable) + "\\s*=\\s*").find(html) ?: return null
    val start = marker.range.last + 1
    if (html.getOrNull(start) in listOf('\'', '"')) {
        val quote = html[start]
        val decoded = StringBuilder()
        var i = start + 1
        while (i < html.length) {
            val c = html[i++]
            if (c == quote) return runCatching { Json.parseToJsonElement(decoded.toString()).obj() }.getOrNull()
            if (c != '\\') { decoded.append(c); continue }
            val escape = html.getOrNull(i++) ?: return null
            when (escape) {
                'x', 'u' -> {
                    val count = if (escape == 'x') 2 else 4
                    val code = html.substring(i, minOf(i + count, html.length)).takeIf { it.length == count }?.toIntOrNull(16) ?: return null
                    decoded.append(code.toChar()); i += count
                }
                'n' -> decoded.append('\n')
                'r' -> decoded.append('\r')
                't' -> decoded.append('\t')
                '\\', '\'', '"', '/' -> decoded.append(escape)
                else -> return null
            }
        }
        return null
    }
    if (html.getOrNull(start) != '{') return null
    var depth = 0; var quoted = false; var escaped = false
    for (i in start until html.length) {
        val c = html[i]
        if (quoted) {
            if (escaped) escaped = false else if (c == '\\') escaped = true else if (c == '"') quoted = false
        } else when (c) {
            '"' -> quoted = true
            '{' -> depth++
            '}' -> { depth--; if (depth == 0) return runCatching { Json.parseToJsonElement(html.substring(start, i + 1)).obj() }.getOrNull() }
        }
    }
    return null
}

internal fun communityPage(root: JsonElement): Page<CommunityPost> {
    val channelTab = root.objects("tabRenderer").firstOrNull { it["selected"].str() == "true" }
        ?.get("endpoint").obj()?.get("browseEndpoint").obj()
    val posts = (root.objects("backstagePostRenderer") + root.objects("postRenderer")).mapNotNull { post ->
        val id = post["postId"].str().takeIf { it.matches(Regex("[A-Za-z0-9_-]{10,200}")) } ?: return@mapNotNull null
        val attachment = post["backstageAttachment"].obj()
        val poll = attachment?.get("pollRenderer").obj()
        val images = attachment?.objects("backstageImageRenderer").orEmpty().mapNotNull { it["image"].image() }
        val buttons = post["actionButtons"].obj()?.get("commentActionButtonsRenderer").obj()
        val like = buttons?.get("likeButton").obj()?.get("toggleButtonRenderer").obj()
        val liked = like?.get("isToggled").str() == "true" || post["voteStatus"].str() in setOf("LIKE", "LIKED")
        val voteAction = communityAction(post["voteButton"])
        val detail = buttons?.get("replyButton")?.objects("browseEndpoint")?.firstOrNull()
            ?: post["publishedTimeText"]?.objects("browseEndpoint")?.firstOrNull()
            ?: post["navigationEndpoint"]?.objects("browseEndpoint")?.firstOrNull()
        val choices = (poll?.get("choices") as? JsonArray).orEmpty().mapNotNull { raw ->
            val choice = raw.obj() ?: return@mapNotNull null
            val text = choice["text"].label()
            CommunityPollChoice(text, choice["image"].image(), choice["votePercentageIfNotSelected"].label().ifBlank { null },
                choice["isSelected"].str() == "true", communityAction(choice["selectServiceEndpoint"]))
        }
        CommunityPost(id, post["authorText"].label(), post["authorThumbnail"].image(),
            post["contentText"].label(), post["publishedTimeText"].label(), images.distinct(),
            (poll?.get("choices") as? JsonArray).orEmpty().mapNotNull { choice -> choice.obj()?.get("text").label().takeIf { !it.isNullOrBlank() } },
            poll?.get("totalVotes").label().takeIf { !it.isNullOrBlank() },
            likeCount = post["voteCount"].label(),
            commentCount = buttons?.get("replyButton").obj()?.get("buttonRenderer").obj()?.get("text").label(),
            liked = liked,
            detailParams = detail?.get("params").str().ifBlank { null },
            likeAction = communityAction(like?.get("defaultServiceEndpoint")) ?: voteAction?.takeUnless { liked },
            unlikeAction = communityAction(like?.get("toggledServiceEndpoint")) ?: voteAction?.takeIf { liked }, choices = choices,
            channelId = post["authorEndpoint"].obj()?.get("browseEndpoint").obj()?.get("browseId").str()
                .takeIf { it.matches(Regex("UC[A-Za-z0-9_-]{22}")) },
            channelPostsParams = channelTab?.get("params").str().ifBlank { null },
            detailBrowseId = detail?.get("browseId").str().ifBlank { "FEpost_detail" })
    }.distinctBy { it.id }
    val token = root.objects("continuationItemRenderer").firstOrNull()
        ?.get("continuationEndpoint").obj()?.get("continuationCommand").obj()?.get("token").str().ifBlank { null }
    return Page(posts, token)
}

internal fun communityAction(value: JsonElement?): CommunityAction? {
    val root = value.obj() ?: return null
    val nested = listOf("navigationEndpoint", "serviceEndpoint", "innertubeCommand", "onTap", "command", "performOnceCommand").flatMap { root.objects(it) }
    for (node in listOf(root) + nested) {
    node["performCommentActionEndpoint"].obj()?.let { action ->
        val actions = action["actions"] as? JsonArray ?: action["action"]?.let { JsonArray(listOf(it)) }
        if (actions != null && actions.isNotEmpty() && actions.all { it.str().isNotBlank() })
            return CommunityAction("comment/perform_comment_action", buildJsonObject { put("actions", actions) }.toString())
    }
    node["createCommentEndpoint"].obj()?.get("createCommentParams").str().takeIf { it.isNotBlank() }?.let {
        return CommunityAction("comment/create_comment", buildJsonObject { put("createCommentParams", it) }.toString())
    }
    node["likeEndpoint"].obj()?.let { action ->
        val (path, paramsKey) = when (action["status"].str()) {
            "LIKE" -> "like/like" to "likeParams"
            "DISLIKE" -> "like/dislike" to "dislikeParams"
            "INDIFFERENT" -> "like/removelike" to "removeLikeParams"
            else -> return@let
        }
        val target = action["target"].obj() ?: return@let
        val payload = buildJsonObject {
            put("target", target)
            action[paramsKey]?.let { put("params", it) }
        }
        return CommunityAction(path, payload.toString())
    }
    }
    return null
}

internal fun communityDiscussion(root: JsonElement, initialToken: String?): CommunityDiscussion {
    val legacy = root.objects("commentRenderer").mapNotNull { c ->
        val id = c["commentId"].str().ifBlank { return@mapNotNull null }
        CommentItem(id, c["authorText"].label(), c["contentText"].label(), avatarUrl = c["authorThumbnail"].image(),
            publishedText = c["publishedTimeText"].label(), likeCount = c["likeCount"].str().toIntOrNull() ?: -1)
    }
    val views = root.objects("commentViewModel")
    val commentIds = views.mapNotNull { view ->
        val key = view["commentKey"].str()
        val id = view["commentId"].str()
        if (key.isBlank() || id.isBlank()) null else key to id
    }.toMap()
    val modern = root.objects("commentEntityPayload").mapNotNull { c ->
        val properties = c["properties"].obj() ?: return@mapNotNull null
        val id = properties["commentId"].str().ifBlank { commentIds[c["key"].str()].orEmpty() }.ifBlank { c["key"].str() }.ifBlank { return@mapNotNull null }
        val author = c["author"].obj()
        val view = views.firstOrNull { it["commentId"].str() == id }
        val toolbarKey = view?.get("toolbarStateKey").str()
        val toolbarState = root.objects("engagementToolbarStateEntityPayload").firstOrNull {
            toolbarKey.isNotEmpty() && it["key"].str() == toolbarKey
        }
        val toolbar = c["toolbar"].obj()
        val avatar = author?.get("avatarThumbnailUrl").str().let { if (it.startsWith("//")) "https:$it" else it }.takeIf { it.startsWith("https://") }
        CommentItem(id, author?.get("displayName").str(), properties["content"].obj()?.get("content").str(),
            avatarUrl = avatar, publishedText = properties["publishedTime"].str(),
            authorUrl = author?.get("channelId").str().takeIf { it.matches(Regex("UC[A-Za-z0-9_-]{22}")) }?.let { "https://www.youtube.com/channel/$it" },
            isPinned = views.any { it["commentId"].str() == id && it["pinnedText"] != null },
            isChannelOwner = author?.get("isCreator").str() == "true",
            viewerLiked = toolbarState?.get("likeState").str() == "TOOLBAR_LIKE_STATE_LIKED",
            likeCount = toolbar?.get("likeCountNotliked").str().toIntOrNull() ?: -1)
    }
    val token = root.objects("continuationItemRenderer").lastOrNull()?.get("continuationEndpoint").obj()
        ?.get("continuationCommand").obj()?.get("token").str().ifBlank { null }
    val create = root.objects("createCommentEndpoint").asSequence()
        .firstOrNull()?.let { communityAction(buildJsonObject { put("createCommentEndpoint", it) }) }
    return CommunityDiscussion(Page((legacy + modern).distinctBy { it.id }, token), initialToken, create)
}

internal fun creatorCards(root: JsonObject): Pair<String, List<CreatorVideoCard>>? {
    val source = root["videoDetails"].obj()?.get("videoId").str().takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) } ?: return null
    val duration = root["videoDetails"].obj()?.get("lengthSeconds").str().toLongOrNull()?.takeIf { it in 1..86_400 }?.times(1000)
    val endscreen = root.objects("endscreenRenderer").firstOrNull()
    val screenStart = endscreen?.get("startMs").str().toLongOrNull() ?: duration?.let { (it - 20_000).coerceAtLeast(0) }
    fun card(node: JsonObject, start: Long, end: Long): CreatorVideoCard? {
        val id = node.objects("watchEndpoint").firstOrNull()?.get("videoId").str()
        val stop = duration?.let { minOf(it, end) } ?: end
        if (!id.matches(Regex("[A-Za-z0-9_-]{11}")) || id == source || start < 0 || stop <= start) return null
        return CreatorVideoCard(VideoItem(id, node["title"].label().ifBlank { "Video" }, "",
            "https://www.youtube.com/watch?v=$id", node["image"].image() ?: node["thumbnail"].image()
                ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg"), start, stop)
    }
    val results = root.objects("endscreenElementRenderer").mapNotNull { node ->
        val start = node["startMs"].str().toLongOrNull() ?: screenStart ?: return@mapNotNull null
        val end = node["endMs"].str().toLongOrNull() ?: duration ?: return@mapNotNull null
        card(node, start, end)
    } + root.objects("cardRenderer").flatMap { node ->
        val content = node["content"].obj()?.get("videoInfoCardContentRenderer").obj() ?: return@flatMap emptyList()
        (node["cueRanges"] as? JsonArray).orEmpty().mapNotNull { cue ->
            val start = cue.obj()?.get("startCardActiveMs").str().toLongOrNull() ?: return@mapNotNull null
            val end = cue.obj()?.get("endCardActiveMs").str().toLongOrNull() ?: (start + 8_000)
            card(content, start, minOf(end, start + 10_000))
        }
    }
    return source to results.distinctBy { it.video.id to it.startMs }.take(12)
}
