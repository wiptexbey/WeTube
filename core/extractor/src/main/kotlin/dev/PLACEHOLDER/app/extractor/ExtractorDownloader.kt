package dev.PLACEHOLDER.app.extractor

import java.io.IOException
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException

@Singleton
class ExtractorDownloader @Inject constructor(
    @Named("extractor") private val client: OkHttpClient,
) : Downloader() {
    internal val activeJob = ThreadLocal<Job?>()
    internal val liveSearch = ThreadLocal<Boolean>()
    internal val songTrackIds = ThreadLocal<MutableSet<String>?>()
    internal val creatorCardResults = ThreadLocal<MutableMap<String, List<dev.PLACEHOLDER.app.model.CreatorVideoCard>>?>()
    internal val freshRequests = ThreadLocal<Boolean>()
    internal fun resetSourceMetadata() {
        org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper.resetClientVersion()
        client.cache?.evictAll()
    }

    // The upstream interface is synchronous. Cancel its active socket when the caller cancels.
    @OptIn(InternalCoroutinesApi::class)
    override fun execute(request: Request): Response {
        val job = activeJob.get()
        job?.ensureActive()
        val builder = okhttp3.Request.Builder().url(
            request.url(),
        ).header("User-Agent", "Mozilla/5.0")
        request.headers().forEach { (name, values) ->
            builder.removeHeader(name)
            values.forEach { builder.addHeader(name, it) }
        }
        builder.header("Accept-Language", deviceContentLocale().toLanguageTag())
        if (freshRequests.get() == true) builder.cacheControl(okhttp3.CacheControl.FORCE_NETWORK)
        val method = request.httpMethod()
        val body = localizedSourceBody(request.url(), liveSearchBody(request.url(), request.dataToSend(), liveSearch.get() == true), deviceContentLocale())?.toRequestBody(request.headers().entries.firstOrNull { it.key.equals("Content-Type", true) }?.value?.firstOrNull()?.toMediaTypeOrNull() ?: "application/json; charset=utf-8".toMediaTypeOrNull())
            ?: if (method in setOf("POST", "PUT", "PATCH")) ByteArray(0).toRequestBody() else null
        val call = client.newCall(builder.method(method, body).build())
        val cancellation = job?.invokeOnCompletion(
            onCancelling = true,
            invokeImmediately = true,
        ) { cause ->
            if (cause != null) call.cancel()
        }
        try {
            call.execute().use { response ->
                job?.ensureActive()
                if (response.code ==
                    429
                ) {
                    throw ReCaptchaException("Verification required", request.url())
                }
                val responseBody = response.body
                if (responseBody.source().request(16L * 1024 * 1024 + 1)) {
                    throw IOException("Response exceeds the supported size")
                }
                val content = normalizeSubscriberMetadata(responseBody.string())
                creatorCardResults.get()?.let { results ->
                    if (response.request.url.host in setOf("www.youtube.com", "youtubei.googleapis.com")) {
                        val root = if (response.request.url.encodedPath.endsWith("/player"))
                            runCatching { kotlinx.serialization.json.Json.parseToJsonElement(content).obj() }.getOrNull()
                        else if (response.request.url.encodedPath == "/watch") embeddedObject(content, "ytInitialPlayerResponse") else null
                        runCatching { root?.let(::creatorCards) }.getOrNull()?.let { (id, cards) ->
                            results[id] = (results[id].orEmpty() + cards).distinctBy { it.video.id to it.startMs }
                        }
                    }
                }
                if (response.request.url.host == "music.youtube.com" && response.request.url.encodedPath.endsWith("/search"))
                    songTrackIds.get()?.addAll(audioTrackIds(content))
                return Response(
                    response.code,
                    response.message,
                    response.headers.toMultimap(),
                    content,
                    response.request.url.toString(),
                )
            }
        } catch (error: IOException) {
            job?.ensureActive()
            throw error
        } finally {
            cancellation?.dispose()
        }
    }
}

// Live feature filter verified against the upstream search-filter fixtures and a desktop probe.
internal fun liveSearchBody(url: String, bytes: ByteArray?, enabled: Boolean): ByteArray? {
    if (!enabled || bytes == null) return bytes
    val uri = java.net.URI(url)
    if (uri.host != "www.youtube.com" || !uri.path.endsWith("/youtubei/v1/search")) return bytes
    val body = kotlinx.serialization.json.Json.parseToJsonElement(bytes.toString(Charsets.UTF_8)) as? kotlinx.serialization.json.JsonObject
        ?: throw IOException("Invalid search request")
    if (!body.containsKey("query")) return bytes
    return kotlinx.serialization.json.JsonObject(body + ("params" to kotlinx.serialization.json.JsonPrimitive("EgJAAQ%3D%3D"))).toString().toByteArray(Charsets.UTF_8)
}

internal fun localizedSourceBody(url: String, bytes: ByteArray?, locale: java.util.Locale): ByteArray? {
    if (bytes == null) return null
    val uri = java.net.URI(url)
    if (uri.host !in setOf("www.youtube.com", "music.youtube.com", "youtubei.googleapis.com") || !uri.path.startsWith("/youtubei/")) return bytes
    val json = kotlinx.serialization.json.Json
    val body = runCatching { json.parseToJsonElement(bytes.toString(Charsets.UTF_8)) as? kotlinx.serialization.json.JsonObject }.getOrNull() ?: return bytes
    val context = body["context"] as? kotlinx.serialization.json.JsonObject ?: return bytes
    val client = context["client"] as? kotlinx.serialization.json.JsonObject ?: return bytes
    val updated = kotlinx.serialization.json.JsonObject(client + mapOf("hl" to kotlinx.serialization.json.JsonPrimitive(locale.language), "gl" to kotlinx.serialization.json.JsonPrimitive(locale.country.ifBlank { "US" })))
    return kotlinx.serialization.json.JsonObject(body + ("context" to kotlinx.serialization.json.JsonObject(context + ("client" to updated)))).toString().toByteArray(Charsets.UTF_8)
}
