package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.serialization.json.*

internal fun retryNativeAccountRead(status: Int?, hasAnotherClient: Boolean): Boolean =
    status == 400 && hasAnotherClient

internal fun nativeBrowseRedirect(response: JsonElement): JsonObject? = nativeNodes(response).firstNotNullOfOrNull {
    val action = it["navigateAction"] as? JsonObject ?: return@firstNotNullOfOrNull null
    val endpoint = action["endpoint"] as? JsonObject ?: return@firstNotNullOfOrNull null
    val browse = endpoint["browseEndpoint"] as? JsonObject ?: return@firstNotNullOfOrNull null
    val id = nativeText(browse["browseId"])
    if (id.isBlank() || id.length > 256) null else JsonObject(browse.filterKeys { key -> key == "browseId" || key == "params" })
}

internal fun nativeNodes(value: JsonElement): Sequence<JsonObject> = sequence {
    val pending = ArrayDeque<JsonElement>()
    pending.add(value)
    while (pending.isNotEmpty()) {
        when (val item = pending.removeFirst()) {
            is JsonObject -> { yield(item); pending.addAll(item.values) }
            is JsonArray -> pending.addAll(item)
            else -> Unit
        }
    }
}

internal fun nativeText(value: JsonElement?): String = when (value) {
    is JsonPrimitive -> value.contentOrNull.orEmpty()
    is JsonObject -> nativeText(value["simpleText"] ?: value["content"]).ifBlank {
        (value["runs"] as? JsonArray)?.joinToString("") { nativeText((it as? JsonObject)?.get("text")) }.orEmpty()
    }
    else -> ""
}

internal data class NativeAccountProfile(val title: String, val photo: String?, val handle: String?)

internal fun nativeAccountProfile(response: JsonElement): NativeAccountProfile? {
    if (nativeNodes(response).any { it["loggedOut"] == JsonPrimitive(true) }) return null
    val accounts = nativeNodes(response).filter { "accountName" in it && it["isDisabled"] != JsonPrimitive(true) }.toList()
    val selected = accounts.singleOrNull { it["isSelected"] == JsonPrimitive(true) }
        ?: accounts.singleOrNull() ?: return null
    val title = nativeText(selected["accountName"]).takeIf(String::isNotBlank) ?: return null
    return NativeAccountProfile(title, nativeImageUrl(selected["accountPhoto"]),
        nativeText(selected["channelHandle"]).takeIf(String::isNotBlank))
}

internal fun nativeAccountTitle(response: JsonElement): String? = nativeAccountProfile(response)?.title

private val nativeChannelId = Regex("UC[A-Za-z0-9_-]{22}")
private val nativeVideoId = Regex("[A-Za-z0-9_-]{11}")
private val nativePlaylistId = Regex("[A-Za-z0-9_-]{2,128}")

internal fun isAccountPlaylistId(id: String): Boolean = id == "LL" || nativePlaylistId.matches(id)

internal fun nativePlaylistVideos(response: JsonElement): List<VideoItem> {
    val panel = nativeNodes(response).firstNotNullOfOrNull { it.child("playlistPanelRenderer") }
    if (panel != null) return nativeHistoryEntries(panel).distinctBy(VideoItem::id)
    val container = nativeNodes(response).firstNotNullOfOrNull {
        (it["playlistVideoListRenderer"] ?: it["playlistVideoListContinuation"]) as? JsonObject
    }
    if (container != null) return nativeHistoryEntries(container).distinctBy(VideoItem::id)
    val entries = nativeNodes(response).filter { "playlistVideoRenderer" in it }.toList()
    if (entries.isNotEmpty()) return nativeHistoryEntries(JsonArray(entries)).distinctBy(VideoItem::id)
    val contents = (response as? JsonObject)?.get("contents") ?: (response as? JsonObject)?.get("continuationContents")
    if (contents != null) {
        val selected = nativeNodes(contents).mapNotNull { it.child("tabRenderer") }
            .firstOrNull { it["selected"] == JsonPrimitive(true) }?.get("content")
        return nativeHistoryEntries(selected ?: contents).distinctBy(VideoItem::id)
    }
    val append = nativeNodes(response).mapNotNull { it.child("appendContinuationItemsAction") }
        .firstOrNull { !nativeText(it["targetId"]).contains("related", ignoreCase = true) }
    return append?.get("continuationItems")?.let(::nativeHistoryEntries)?.distinctBy(VideoItem::id).orEmpty()
}

internal fun nativePlaylistContinuation(response: JsonElement): String? {
    val list = nativeNodes(response).firstNotNullOfOrNull {
        (it["playlistVideoListRenderer"] ?: it["playlistVideoListContinuation"] ?: it["playlistPanelRenderer"]) as? JsonObject
    }
    if (list != null) return nativeContinuation(list)
    val selected = nativeNodes(response).mapNotNull { it.child("tabRenderer") }
        .firstOrNull { it["selected"] == JsonPrimitive(true) }?.get("content")
    return nativeContinuation(selected ?: response)
}

internal fun nativeLikedPlaylistPanel(response: JsonElement): JsonObject? = nativeNodes(response).firstNotNullOfOrNull {
    val panel = it.child("playlistPanelRenderer") ?: return@firstNotNullOfOrNull null
    val id = nativeText(panel["playlistId"])
    if (!id.startsWith("LL") || !isAccountPlaylistId(id)) null else JsonObject(mapOf("contents" to panel))
}

internal fun nativePlaylistSetIds(response: JsonElement): Map<String, String> = buildMap {
    for (node in nativeNodes(response)) {
        val item = (node["playlistVideoRenderer"] ?: node["playlistPanelVideoRenderer"]) as? JsonObject ?: continue
        val id = nativeText(item["videoId"])
        val setId = nativeText(item["setVideoId"] ?: item["playlistSetVideoId"])
        if (nativeVideoId.matches(id) && setId.isNotBlank() && setId.length <= 512) put(id, setId)
    }
}

internal fun accountChannelId(value: String?): String? {
    if (value == null) return null
    if (nativeChannelId.matches(value)) return value
    val uri = runCatching { java.net.URI(value) }.getOrNull() ?: return null
    if (uri.scheme != "https" || uri.host !in setOf("www.youtube.com", "youtube.com", "m.youtube.com")) return null
    return uri.path?.removePrefix("/channel/")?.trimEnd('/')?.takeIf(nativeChannelId::matches)
}

private fun nativeImageUrl(value: JsonElement?): String? {
    if (value == null) return null
    val url = nativeNodes(value).filter { "url" in it }.maxByOrNull {
        (it["width"] as? JsonPrimitive)?.intOrNull ?: 0
    }?.get("url")?.let(::nativeText) ?: nativeText(value)
    return (if (url.startsWith("//")) "https:$url" else url).takeIf { it.startsWith("https://") }
}

private fun JsonObject.child(key: String) = this[key] as? JsonObject
private fun JsonObject.browseId(key: String) = nativeText(child(key)?.child("browseEndpoint")?.get("browseId"))

internal fun nativeAccountEntries(response: JsonElement, playlists: Boolean): Map<String, String> = buildMap {
    for (node in nativeNodes(response)) {
        val item = if (playlists) {
            node.child("playlistRenderer") ?: node.child("gridPlaylistRenderer") ?: node.child("compactPlaylistRenderer")
                ?: node.child("tileRenderer")?.takeIf { nativeText(it["contentType"]) == "TILE_CONTENT_TYPE_PLAYLIST" }
                ?: node.child("guideEntryRenderer")?.takeIf { it.browseId("navigationEndpoint").startsWith("VL") }
                ?: node.child("lockupViewModel")?.takeIf { nativeText(it["contentType"]) == "LOCKUP_CONTENT_TYPE_PLAYLIST" }
        } else {
            node.child("channelRenderer") ?: node.child("gridChannelRenderer")
                ?: node.child("channelListItemRenderer") ?: node.child("compactChannelRenderer")
                ?: node.child("tileRenderer")?.takeIf { nativeText(it["contentType"]) == "TILE_CONTENT_TYPE_CHANNEL" }
        } ?: continue
        val metadata = item.child("metadata")?.child("lockupMetadataViewModel")
            ?: item.child("metadata")?.child("tileMetadataRenderer") ?: item.child("tileMetadata")?.child("tileMetadataRenderer")
        val id = nativeText(item[if (playlists) "playlistId" else "channelId"] ?: item["contentId"])
            .ifBlank { item.browseId("navigationEndpoint").ifBlank { item.browseId("onSelectCommand") } }
            .ifBlank { if (playlists) nativeNodes(item).firstNotNullOfOrNull { child ->
                child.child("watchPlaylistEndpoint")?.get("playlistId")?.let(::nativeText)
                    ?: child.child("watchEndpoint")?.get("playlistId")?.let(::nativeText)
                    ?: child.child("browseEndpoint")?.get("browseId")?.let(::nativeText)?.takeIf { it.startsWith("VL") }
            }.orEmpty() else "" }
            .let { if (playlists) it.removePrefix("VL") else it }
        val title = nativeText(item["title"] ?: item["formattedTitle"] ?: metadata?.get("title"))
        val valid = if (playlists) nativePlaylistId.matches(id) else nativeChannelId.matches(id)
        if (valid && title.isNotBlank()) put(id, title)
    }
}

internal fun nativeLikedPlaylistId(response: JsonElement): String? = nativeNodes(response).firstNotNullOfOrNull { node ->
    val id = node.child("browseEndpoint")?.get("browseId")?.let(::nativeText)?.removePrefix("VL")
        ?: node.child("watchEndpoint")?.get("playlistId")?.let(::nativeText)
        ?: node.child("watchPlaylistEndpoint")?.get("playlistId")?.let(::nativeText)
    id?.takeIf { it.startsWith("LL") && isAccountPlaylistId(it) }
}

internal fun nativeGuideSubscriptions(response: JsonElement): Map<String, String>? {
    // Subscription sections can use the ordinary guide renderer; mixed library sections are not subscriptions.
    val sections = nativeNodes(response).mapNotNull { node ->
        node.child("guideSubscriptionsSectionRenderer") ?: node.child("guideSectionRenderer")?.takeIf { section ->
            val ids = nativeNodes(section).mapNotNull { it.child("guideEntryRenderer") }.map {
                it.browseId("navigationEndpoint").ifBlank { nativeText(it["entryId"]) }
            }.filter(String::isNotBlank).toList()
            ids.any(nativeChannelId::matches) && ids.all { nativeChannelId.matches(it) || it == "FEchannels" }
        }
    }
    return buildMap {
        for (section in sections) for (node in nativeNodes(section)) {
            val entry = node.child("guideEntryRenderer") ?: continue
            val id = entry.browseId("navigationEndpoint").ifBlank { nativeText(entry["entryId"]) }
            val title = nativeText(entry["formattedTitle"] ?: entry["title"])
            if (nativeChannelId.matches(id) && title.isNotBlank()) put(id, title)
        }
    }.takeIf { it.isNotEmpty() }
}

internal fun nativeHistoryEntries(response: JsonElement): List<VideoItem> = buildList {
    for (node in nativeNodes(response)) {
        val item = node.child("videoRenderer") ?: node.child("gridVideoRenderer")
            ?: node.child("compactVideoRenderer") ?: node.child("playlistVideoRenderer")
            ?: node.child("playlistPanelVideoRenderer")
            ?: node.child("reelItemRenderer") ?: node.child("shortsLockupViewModel")
            ?: node.child("tileRenderer")?.takeIf { nativeText(it["contentType"]) == "TILE_CONTENT_TYPE_VIDEO" }
            ?: node.child("lockupViewModel")?.takeIf { nativeText(it["contentType"]) in setOf("LOCKUP_CONTENT_TYPE_VIDEO", "LOCKUP_CONTENT_TYPE_SHORT") }
            ?: continue
        val metadata = item.child("metadata")?.child("tileMetadataRenderer") ?: item.child("tileMetadata")?.child("tileMetadataRenderer")
            ?: item.child("metadata")?.child("lockupMetadataViewModel")
        if (nativeText(item["style"]) == "PLAYLIST_VIDEO_RENDERER_STYLE_RECOMMENDED_VIDEO") continue
        val short = "reelItemRenderer" in node || "shortsLockupViewModel" in node || nativeText(item["contentType"]) == "LOCKUP_CONTENT_TYPE_SHORT"
        val id = nativeText(item["videoId"] ?: item["contentId"]).ifBlank {
            nativeNodes(item["onTap"] ?: JsonNull).firstNotNullOfOrNull {
                it.child("reelWatchEndpoint")?.get("videoId")?.let(::nativeText)
            }.orEmpty()
        }.ifBlank {
            nativeText(item.child("onSelectCommand")?.child("watchEndpoint")?.get("videoId"))
        }
        val title = nativeText(item["title"] ?: item["headline"] ?: item.child("overlayMetadata")?.get("primaryText") ?: metadata?.get("title"))
        if (!nativeVideoId.matches(id) || title.isBlank()) continue
        val firstRow = (metadata?.child("metadata")?.child("contentMetadataViewModel")?.get("metadataRows") as? JsonArray)?.firstOrNull() as? JsonObject
        val firstPart = (firstRow?.get("metadataParts") as? JsonArray)?.firstOrNull() as? JsonObject
        val owner = item["shortBylineText"] ?: item["longBylineText"] ?: item["ownerText"] ?: firstPart?.get("text")
        val avatar = metadata?.get("image") ?: metadata?.get("avatar") ?: item["avatar"] ?: item.child("channelThumbnailSupportedRenderers")
            ?.child("channelThumbnailWithLinkRenderer")?.get("thumbnail") ?: item["channelThumbnail"]
        val channelId = sequenceOf(owner, metadata?.get("image"), item.child("channelThumbnailSupportedRenderers"))
            .filterNotNull().flatMap(::nativeNodes).firstNotNullOfOrNull { node ->
                accountChannelId(nativeText(node.child("browseEndpoint")?.get("browseId")))
            }
        val byline = nativeText(owner)
        val musicType = nativeNodes(item).map { nativeText(it["musicVideoType"]) }
            .firstOrNull { it in setOf("MUSIC_VIDEO_TYPE_ATV", "MUSIC_VIDEO_TYPE_OMV", "MUSIC_VIDEO_TYPE_UGC") }
        val published = nativeText(item["publishedTimeText"] ?: item["dateText"]).takeIf(String::isNotBlank)
            ?: metadata?.let { data -> nativeNodes(data).map { nativeText(it["text"] ?: it["content"]) }
                .firstOrNull { it.length in 1..80 && Regex("(?i)(önce|ago)").containsMatchIn(it) } }
        add(VideoItem(id, title, byline, "https://www.youtube.com/watch?v=$id",
            durationSeconds = nativeVideoDuration(item),
            isShort = short, thumbnailUrl = nativeImageUrl(item["thumbnail"] ?: item["thumbnailViewModel"] ?: item["contentImage"]) ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg",
            channelUrl = channelId?.let { "https://www.youtube.com/channel/$it" },
            channelAvatarUrl = nativeImageUrl(avatar), publishedText = published,
            isMusic = musicType != null, isSong = musicType == "MUSIC_VIDEO_TYPE_ATV"))
    }
}

internal fun nativeVideoDuration(item: JsonElement): Long {
    val nodes = nativeNodes(item).toList()
    val seconds = (item as? JsonObject)?.get("lengthSeconds")?.let(::nativeText)?.toLongOrNull()
    if (seconds != null && seconds > 0) return seconds
    val labels = nodes.mapNotNull { node ->
        node["lengthText"]?.let(::nativeText)
            ?: node.child("thumbnailOverlayTimeStatusRenderer")?.get("text")?.let(::nativeText)
            ?: node.child("thumbnailBadgeViewModel")?.get("text")?.let(::nativeText)
    }
    for (label in labels) {
        val text = label.trim()
        if (!Regex("\\d{1,3}:\\d{2}(?::\\d{2})?").matches(text)) continue
        val parts = text.split(':').map { it.toLong() }
        if (parts.drop(1).any { it !in 0..59 }) continue
        return parts.fold(0L) { total, part -> total * 60 + part }
    }
    return 0
}

internal fun nativeContinuation(response: JsonElement): String? = nativeNodes(response).firstNotNullOfOrNull {
    val endpoint = (it["continuationItemRenderer"] ?: it["continuationItemViewModel"]) as? JsonObject ?: return@firstNotNullOfOrNull null
    nativeNodes(endpoint).firstNotNullOfOrNull { command ->
        ((command["continuationCommand"] as? JsonObject)?.get("token") as? JsonPrimitive)?.contentOrNull
    }
} ?: nativeNodes(response).firstNotNullOfOrNull {
    ((it["nextContinuationData"] as? JsonObject)?.get("continuation") as? JsonPrimitive)?.contentOrNull
}

internal fun nativeLikeStatus(response: JsonElement): Boolean? {
    for (node in nativeNodes(response)) {
        when (nativeText(node["likeStatus"])) {
            "LIKE" -> return true
            "DISLIKE", "INDIFFERENT" -> return false
        }
        val segmented = node["segmentedLikeDislikeButtonRenderer"] as? JsonObject ?: continue
        val like = segmented["likeButton"] as? JsonObject ?: continue
        val toggle = like["toggleButtonRenderer"] as? JsonObject ?: continue
        (toggle["isToggled"] as? JsonPrimitive)?.booleanOrNull?.let { return it }
    }
    return null
}

internal fun nativeCommentParams(videoId: String): String {
    require(videoId.matches(Regex("[A-Za-z0-9_-]{11}")))
    // CreateCommentParams: video_id=2, params=5 (index=0), number=10 (7).
    val bytes = byteArrayOf(0x12, 11) + videoId.encodeToByteArray() + byteArrayOf(0x2a, 0, 0x50, 7)
    return java.net.URLEncoder.encode(java.util.Base64.getEncoder().encodeToString(bytes), "UTF-8")
}

internal data class NativeHomePage(val videos: List<VideoItem>, val token: String?, val visitor: String?)
internal fun nativeHomePage(response: JsonElement): NativeHomePage {
    val contents = (response as? JsonObject)?.get("contents")
    val selected = contents?.let(::nativeNodes)?.mapNotNull { it.child("tabRenderer") }
        ?.firstOrNull { it["selected"] == JsonPrimitive(true) }?.get("content")
    val main = selected ?: contents ?: (response as? JsonObject)?.get("continuationContents") ?: nativeNodes(response).firstNotNullOfOrNull {
        val command = it.child("appendContinuationItemsAction") ?: it.child("reloadContinuationItemsCommand")
        command?.takeIf { action -> !nativeText(action["targetId"]).contains("related", true) }?.get("continuationItems")
    } ?: JsonNull
    val visitor = (response as? JsonObject)?.child("responseContext")?.get("visitorData")?.let(::nativeText)
        ?.takeIf { it.length in 1..4096 && it.all { char -> char.code in 33..126 } }
    val feed = nativeNodes(main).firstNotNullOfOrNull { node ->
        node.child("richGridRenderer") ?: node.child("richGridContinuation") ?: node.child("sectionListRenderer")
            ?: node.child("sectionListContinuation") ?: node.child("gridContinuation")
    } ?: main
    val directToken = (feed as? JsonObject)?.get("continuations")?.let(::nativeContinuation)
    return NativeHomePage(nativeHistoryEntries(feed).filterNot { it.isShort }.distinctBy(VideoItem::id), directToken ?: nativeContinuation(feed), visitor)
}
internal fun freshAccountHome(items: List<VideoItem>, recent: Set<String>): List<VideoItem> =
    items.distinctBy(VideoItem::id).filterNot { it.id in recent }

@kotlinx.serialization.Serializable
data class HomeCursor(val token: String, val client: String, val visitor: String?, val createdAt: Long)
internal fun usableHomeCursor(cursor: HomeCursor?, now: Long): HomeCursor? = cursor?.takeIf {
    now - it.createdAt in 0L until 15 * 60_000L && it.token.length in 1..16_384 &&
        it.client in setOf("WEB", "ANDROID", "TVHTML5") &&
        (it.visitor == null || (it.visitor.length <= 4096 && it.visitor.all { char -> char.code in 33..126 }))
}

internal fun nativeMusicHomePage(response: JsonElement): NativeHomePage {
    val root = response as? JsonObject ?: return NativeHomePage(emptyList(), null, null)
    val contents = root["contents"] ?: JsonNull
    val selected = nativeNodes(contents).mapNotNull { it.child("tabRenderer") }
        .firstOrNull { it["selected"] == JsonPrimitive(true) }?.get("content")
    val section = root.child("continuationContents")?.child("sectionListContinuation")
        ?: selected?.let { nativeNodes(it).firstNotNullOfOrNull { node -> node.child("sectionListRenderer") } }
        ?: return NativeHomePage(emptyList(), null, null)
    val tracks = buildList {
        for (node in nativeNodes(section["contents"] ?: JsonNull)) {
            val item = node.child("musicResponsiveListItemRenderer") ?: node.child("musicTwoRowItemRenderer")
                ?: node.child("musicCardShelfRenderer") ?: continue
            val columns = (item["flexColumns"] as? JsonArray).orEmpty().mapNotNull {
                (it as? JsonObject)?.child("musicResponsiveListItemFlexColumnRenderer")?.get("text")
            }
            val title = nativeText(item["title"] ?: columns.firstOrNull())
            val endpoint = item.child("navigationEndpoint")?.child("watchEndpoint")
                ?: columns.firstOrNull()?.let { text -> nativeNodes(text).firstNotNullOfOrNull { it.child("watchEndpoint") } }
                ?: nativeNodes(item["overlay"] ?: JsonNull).firstNotNullOfOrNull { it.child("watchEndpoint") }
                ?: item.child("onTap")?.child("watchEndpoint")
            val videoType = nativeText(endpoint?.child("watchEndpointMusicSupportedConfigs")?.child("watchEndpointMusicConfig")?.get("musicVideoType"))
            if (videoType.contains("PODCAST", true)) continue
            val id = nativeText(item.child("playlistItemData")?.get("videoId") ?: endpoint?.get("videoId"))
            if (!nativeVideoId.matches(id) || title.isBlank()) continue
            val subtitle = item["subtitle"] ?: columns.getOrNull(1)
            val artistRun = (subtitle as? JsonObject)?.get("runs") as? JsonArray
            val artist = artistRun?.mapNotNull { it as? JsonObject }?.firstOrNull {
                accountChannelId(it.browseId("navigationEndpoint")) != null
            }
            val channel = nativeText(artist?.get("text")).ifBlank { nativeText(subtitle).substringBefore(" • ").substringBefore(" · ") }
            val channelId = artist?.browseId("navigationEndpoint")?.let(::accountChannelId)
            add(VideoItem(id, title, channel, "https://www.youtube.com/watch?v=$id",
                thumbnailUrl = nativeImageUrl(item["thumbnail"] ?: item["thumbnailRenderer"]) ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg",
                channelUrl = channelId?.let { "https://www.youtube.com/channel/$it" }, isMusic = true))
        }
    }.distinctBy(VideoItem::id)
    val token = nativeContinuation(section["continuations"] ?: JsonNull)
    val visitor = root.child("responseContext")?.get("visitorData")?.let(::nativeText)
        ?.takeIf { it.length in 1..4096 && it.all { char -> char.code in 33..126 } }
    return NativeHomePage(tracks, token, visitor)
}

internal fun initialHomeToken(more: Boolean, refresh: Boolean, needsRefresh: Boolean,
    nextToken: String?, cursor: HomeCursor?): String? = when {
    more -> nextToken
    needsRefresh -> null
    refresh -> null
    else -> cursor?.token
}

internal fun homeResultItems(fresh: List<VideoItem>, fallback: List<VideoItem>, more: Boolean): List<VideoItem> =
    if (more) fresh else fresh.ifEmpty { fallback }

internal fun nativeChannelAvatars(response: JsonElement): Map<String, String> = buildMap {
    for (node in nativeNodes(response)) {
        val item = node.child("channelRenderer") ?: node.child("gridChannelRenderer")
            ?: node.child("channelListItemRenderer") ?: node.child("compactChannelRenderer")
            ?: node.child("guideEntryRenderer")
            ?: node.child("tileRenderer")?.takeIf { nativeText(it["contentType"]) == "TILE_CONTENT_TYPE_CHANNEL" }
            ?: continue
        val id = nativeText(item["channelId"] ?: item["contentId"]).ifBlank {
            item.browseId("navigationEndpoint").ifBlank { item.browseId("onSelectCommand").ifBlank { nativeText(item["entryId"]) } }
        }
        if (!nativeChannelId.matches(id)) continue
        val metadata = item.child("metadata")?.child("lockupMetadataViewModel") ?: item.child("metadata")?.child("tileMetadataRenderer")
        val image = nativeImageUrl(item["thumbnail"] ?: item["avatar"] ?: item["contentImage"] ?: metadata?.get("image")) ?: continue
        put(id, image)
    }
}
