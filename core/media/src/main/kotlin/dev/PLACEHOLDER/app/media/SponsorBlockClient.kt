package dev.PLACEHOLDER.app.media

import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray

/** Read-only SponsorBlock lookup: only a four-character hash prefix leaves the device. */
@Singleton
class SponsorBlockClient internal constructor(private val client: OkHttpClient) {
    @Inject constructor() : this(OkHttpClient.Builder().callTimeout(1_500, TimeUnit.MILLISECONDS).build())
    private data class Cached(val timestamp: Long, val segments: List<SponsorSegment>)
    private val cache = object : LinkedHashMap<String, Cached>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Cached>): Boolean =
            size > 128
    }

    suspend fun segments(videoId: String, skipIntroOutro: Boolean): List<SponsorSegment> = withContext(Dispatchers.IO) {
        val key = "$videoId:$skipIntroOutro"
        val categories = if (skipIntroOutro) setOf("sponsor", "intro", "outro") else setOf("sponsor")
        val query = categories.joinToString("&") { "category=$it" }
        val now = System.currentTimeMillis()
        synchronized(cache) {
            cache[key]
        }?.takeIf {
            now - it.timestamp in 0 until 86_400_000L
        }?.let { return@withContext it.segments }
        val result = runCatching {
            val request = Request.Builder().url(
                "https://sponsor.ajay.app/api/skipSegments/${sponsorHashPrefix(
                    videoId,
                )}?$query&actionType=skip",
            ).get().build()
            client.newCall(request).execute().use { response ->
                if (response.code == 404) return@use emptyList()
                if (!response.isSuccessful) return@use null
                val source = response.body?.source() ?: return@use null
                source.request(1_048_577)
                require(source.buffer.size <= 1_048_576)
                parseSponsorSegments(source.readUtf8(), videoId, categories)
            }
        }.getOrNull() ?: return@withContext emptyList()
        synchronized(cache) { cache[key] = Cached(now, result) }
        result
    }
}

internal fun parseSponsorSegments(json: String, videoId: String, categories: Set<String>): List<SponsorSegment> = buildList {
    val videos = JSONArray(json)
    for (index in 0 until videos.length()) {
        val video = videos.optJSONObject(index) ?: continue
        if (video.optString("videoID") != videoId) continue
        val segments = video.optJSONArray("segments") ?: continue
        for (segmentIndex in 0 until segments.length()) {
            val segment = segments.optJSONObject(segmentIndex) ?: continue
            if (segment.optString("category") !in categories ||
                segment.optString("actionType", "skip") != "skip"
            ) {
                continue
            }
            val range = segment.optJSONArray("segment") ?: continue
            val start = range.optDouble(0, Double.NaN)
            val end = range.optDouble(1, Double.NaN)
            if (start.isFinite() && end.isFinite() && start >= 0 &&
                end > start
            ) {
                add(SponsorSegment((start * 1_000).toLong(), (end * 1_000).toLong()))
            }
        }
    }
}
