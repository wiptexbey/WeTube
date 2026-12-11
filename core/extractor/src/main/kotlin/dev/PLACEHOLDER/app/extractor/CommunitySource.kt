package dev.PLACEHOLDER.app.extractor

import java.io.IOException
import java.net.URI
import com.grack.nanojson.JsonWriter
import kotlinx.serialization.json.Json
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper

internal class CommunitySource(private val downloader: ExtractorDownloader) {
    fun discussion(postId: String, token: String?): dev.PLACEHOLDER.app.model.CommunityDiscussion {
        require(postId.matches(Regex("[A-Za-z0-9_-]{10,200}")))
        val locale = deviceContentLocale()
        val localization = Localization.fromLocale(locale)
        val initial = token ?: run {
            val response = downloader.get("https://www.youtube.com/post/$postId?hl=${locale.language}", localization)
            val root = embeddedObject(response.responseBody(), "ytInitialData") ?: throw IOException("Community data unavailable")
            root.objects("continuationItemRenderer").firstOrNull()?.get("continuationEndpoint").obj()
                ?.get("continuationCommand").obj()?.get("token").str().ifBlank { null }
                ?: return dev.PLACEHOLDER.app.model.CommunityDiscussion(dev.PLACEHOLDER.app.model.Page(emptyList()), null)
        }
        require(initial.length in 1..32_768)
        val body = YoutubeParsingHelper.prepareDesktopJsonBuilder(localization, ContentCountry(locale.country)).value("continuation", initial).done()
        val response = YoutubeParsingHelper.getJsonPostResponse("browse", JsonWriter.string(body).toByteArray(Charsets.UTF_8), localization)
        return communityDiscussion(Json.parseToJsonElement(JsonWriter.string(response)), initial)
    }
    fun page(url: String, token: String?): dev.PLACEHOLDER.app.model.Page<dev.PLACEHOLDER.app.model.CommunityPost> {
        val uri = URI(url)
        require(uri.scheme == "https" && uri.host in setOf("www.youtube.com", "youtube.com"))
        val path = uri.path.trimEnd('/').removeSuffix("/videos").removeSuffix("/posts").removeSuffix("/community")
        require(Regex("/(?:channel/[A-Za-z0-9_-]+|@[^/]+|c/[^/]+|user/[^/]+)").matches(path))
        val locale = deviceContentLocale()
        val localization = Localization.fromLocale(locale)
        val root = if (token == null) {
            val response = downloader.get("https://www.youtube.com$path/posts?hl=${locale.language}&gl=${locale.country}", localization)
            if (response.responseCode() !in 200..299) throw IOException("Community request failed")
            embeddedObject(response.responseBody(), "ytInitialData") ?: throw IOException("Community data unavailable")
        } else {
            require(token.length in 1..32_768)
            val body = YoutubeParsingHelper.prepareDesktopJsonBuilder(localization, ContentCountry(locale.country))
                .value("continuation", token).done()
            val response = YoutubeParsingHelper.getJsonPostResponse("browse", JsonWriter.string(body).toByteArray(Charsets.UTF_8), localization)
            Json.parseToJsonElement(JsonWriter.string(response))
        }
        return communityPage(root)
    }
}
