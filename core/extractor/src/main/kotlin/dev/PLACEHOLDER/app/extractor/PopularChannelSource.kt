package dev.PLACEHOLDER.app.extractor

import dev.PLACEHOLDER.app.model.*
import kotlinx.serialization.json.*
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper
import com.grack.nanojson.JsonWriter
import java.io.IOException
import java.net.URI

internal data class PopularSort(val selected: Boolean, val continuation: String?, val browseId: String?, val params: String?)
internal fun popularChannelSort(root: JsonElement): PopularSort? {
    val chip = (root.objects("chipCloudChipRenderer") + root.objects("chipViewModel")).firstOrNull {
        it["text"].str().ifBlank { it["text"].label() }.lowercase(java.util.Locale.ROOT) in setOf("popular", "popüler")
    } ?: return null
    val browse = chip.objects("browseEndpoint").firstOrNull()
    return PopularSort((chip["isSelected"] ?: chip["selected"]).str() == "true",
        chip.objects("continuationCommand").firstOrNull()?.get("token").str().ifBlank { null },
        browse?.get("browseId").str().ifBlank { null }, browse?.get("params").str().ifBlank { null })
}

internal fun channelVideoViewCount(input: String): Long {
    val text = input.replace('\u00a0', ' ')
    val compact = Regex("^\\s*([0-9]+(?:[.,][0-9]+)?)\\s*(Mn|Mr|bin|milyon|milyar|K|M|B)(?:\\s|$)", RegexOption.IGNORE_CASE).find(text)
    if (compact != null) {
        val unit = compact.groupValues[2].lowercase(java.util.Locale.ROOT)
        val multiplier = when (unit) { "k", "bin" -> 1000L; "m", "mn", "milyon" -> 1000000L
            "b" -> if (text.contains("görüntüleme", true)) 1000L else 1000000000L; else -> 1000000000L }
        return runCatching { java.math.BigDecimal(compact.groupValues[1].replace(',', '.')).multiply(java.math.BigDecimal.valueOf(multiplier)).toLong() }.getOrDefault(-1)
    }
    return text.trimStart().takeWhile { it.isDigit() || it in "., \u00a0" }.filter(Char::isDigit).toLongOrNull() ?: -1
}

internal fun popularChannelVideos(root: JsonElement, url: String, name: String, avatar: String?): Page<VideoItem> {
    val main = root.objects("tabRenderer").firstOrNull { it["selected"].str() == "true" }?.get("content") ?: root
    val videos = (main.objects("videoRenderer") + main.objects("gridVideoRenderer") + main.objects("lockupViewModel")).mapNotNull { node ->
        if (node["contentType"] != null && node["contentType"].str() != "LOCKUP_CONTENT_TYPE_VIDEO") return@mapNotNull null
        val id = (node["videoId"] ?: node["contentId"]).str().takeIf { Regex("[A-Za-z0-9_-]{11}").matches(it) } ?: return@mapNotNull null
        val badges = node.objects("thumbnailBadgeViewModel")
        if (node["upcomingEventData"] != null || node.objects("thumbnailOverlayTimeStatusRenderer").any { it["style"].str() == "LIVE" } ||
            badges.any { it["badgeStyle"].str().contains("LIVE") || it["text"].str() in setOf("LIVE", "CANLI") }) return@mapNotNull null
        val metadata = node["metadata"].obj()?.get("lockupMetadataViewModel").obj()
        val title = node["title"].label().ifBlank { metadata?.get("title").obj()?.get("content").str() }.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val parts = (metadata?.get("metadata").obj()?.get("contentMetadataViewModel").obj()?.get("metadataRows") as? JsonArray)
            .orEmpty().flatMap { (it.obj()?.get("metadataParts") as? JsonArray).orEmpty() }.mapNotNull { it.obj() }
        val count = node["viewCountText"].label().ifBlank {
            parts.firstOrNull()?.get("accessibilityLabel").str().ifBlank { parts.firstOrNull()?.get("text").obj()?.get("content").str() }
        }
        val time = node["lengthText"].label().ifBlank { badges.firstNotNullOfOrNull {
            it["text"].str().takeIf { value -> Regex("[0-9]+(?::[0-9]{2}){1,2}").matches(value) }
        }.orEmpty() }
        val duration = time.split(':').takeIf { it.size in 2..3 && it.all { value -> value.toIntOrNull() in 0..9999 } }
            ?.fold(0L) { sum, value -> sum * 60 + value.toLong() } ?: 0
        val image = node["thumbnail"].image() ?: (node.objects("thumbnailViewModel").firstOrNull()?.get("image").obj()?.get("sources") as? JsonArray)
            .orEmpty().mapNotNull { it.obj() }.filter { it["url"].str().startsWith("https://") }
            .maxByOrNull { it["width"].str().toIntOrNull() ?: 0 }?.get("url").str().ifBlank { null }
        VideoItem(id, title, name, "https://www.youtube.com/watch?v=$id", image ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg", duration,
            channelVideoViewCount(count), channelUrl = url, channelAvatarUrl = avatar,
            publishedText = node["publishedTimeText"].label().ifBlank { parts.lastOrNull()?.get("text").obj()?.get("content").str() }.ifBlank { null })
    }.distinctBy { it.id }
    val token = main.objects("continuationItemRenderer").lastOrNull()?.objects("continuationCommand")?.firstOrNull()?.get("token").str().ifBlank { null }
    return Page(videos, token)
}

internal class PopularChannelSource(private val downloader: ExtractorDownloader) {
    private val owners = LinkedHashMap<String, Pair<String, String?>>(32, 0.75f, true)
    fun page(url: String, token: String?): Page<VideoItem> {
        val uri = URI(url)
        require(uri.scheme == "https" && uri.host in setOf("www.youtube.com", "youtube.com"))
        val path = uri.path.trimEnd('/').removeSuffix("/videos")
        require(Regex("/(?:channel/[A-Za-z0-9_-]+|@[^/]+|c/[^/]+|user/[^/]+)").matches(path))
        val locale = deviceContentLocale()
        val localization = Localization.fromLocale(locale)
        fun browse(continuation: String?, id: String? = null, params: String? = null): JsonElement {
            require(continuation == null || continuation.length in 1..32768)
            val body = YoutubeParsingHelper.prepareDesktopJsonBuilder(localization, ContentCountry(locale.country))
            if (continuation != null) body.value("continuation", continuation) else {
                require(id != null && id.matches(Regex("UC[A-Za-z0-9_-]{22}")))
                require(params != null && params.length in 1..32768)
                body.value("browseId", id).value("params", params)
            }
            val response = YoutubeParsingHelper.getJsonPostResponse("browse", JsonWriter.string(body.done()).toByteArray(Charsets.UTF_8), localization)
            return Json.parseToJsonElement(JsonWriter.string(response))
        }
        val root = if (token != null) browse(token) else {
            fun readChannel(): JsonObject? {
                val response = downloader.get("https://www.youtube.com$path/videos?hl=${locale.language}&gl=${locale.country}", localization)
                if (response.responseCode() !in 200..299) throw IOException("Channel request failed")
                return embeddedObject(response.responseBody(), "ytInitialData")
            }
            val initial = readChannel() ?: readChannel() ?: throw IOException("Channel data unavailable")
            val metadata = initial.objects("channelMetadataRenderer").firstOrNull()
            val owner = metadata?.get("title").str().ifBlank { path.substringAfterLast('/') }
            synchronized(owners) {
                owners[url] = owner to metadata?.get("avatar").image()
                while (owners.size > 256) owners.remove(owners.keys.first())
            }
            val sort = popularChannelSort(initial) ?: throw IOException("Channel popular sorting unavailable")
            if (sort.selected) initial else browse(sort.continuation, sort.browseId, sort.params)
        }
        val owner = synchronized(owners) { owners[url] } ?: (path.substringAfterLast('/') to null)
        return popularChannelVideos(root, url, owner.first, owner.second)
    }
}
