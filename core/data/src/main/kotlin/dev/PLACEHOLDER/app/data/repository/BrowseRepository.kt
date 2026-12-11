package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.extractor.LocalContentExtractor
import dev.PLACEHOLDER.app.model.Page
import dev.PLACEHOLDER.app.model.SearchFilter
import dev.PLACEHOLDER.app.model.SearchResult
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BrowseRepository @Inject constructor(private val extractor: LocalContentExtractor) {
    private val categoryGate = kotlinx.coroutines.sync.Semaphore(2)
    private val categories = PageCache<String, Int>(capacity = 256, ttlMillis = 86_400_000)
    private val related = PageCache<String, List<dev.PLACEHOLDER.app.model.VideoItem>>(capacity = 32, ttlMillis = 300_000)
    private val livePages = PageCache<Triple<String, SearchFilter, String?>, Page<SearchResult>>(ttlMillis = 30_000)
    suspend fun contentCategory(url: String): Int = categories.get(url) {
        categoryGate.acquire()
        try { kotlinx.coroutines.withTimeoutOrNull(6_000) { extractor.contentCategory(url) }
            ?: throw java.io.IOException("Category lookup timed out") }
        finally { categoryGate.release() }
    }
    suspend fun relatedVideos(url: String) = related.get(url) { kotlinx.coroutines.withTimeout(8_000) { extractor.relatedVideos(url) } }
    private val channelPages = PageCache<Triple<String, String, String?>, Page<dev.PLACEHOLDER.app.model.VideoItem>>(capacity = 128, ttlMillis = 300_000)
    private val channels = PageCache<String, dev.PLACEHOLDER.app.model.ChannelDetails>(capacity = 128, ttlMillis = 3_600_000)
    private val posts = PageCache<Pair<String, String?>, Page<dev.PLACEHOLDER.app.model.CommunityPost>>(capacity = 16, ttlMillis = 120_000)
    suspend fun community(url: String, token: String? = null) = posts.get(url to token) {
        kotlinx.coroutines.withTimeout(15_000) { extractor.community(url, token) }
    }
    suspend fun communityComments(postId: String, token: String? = null) = extractor.communityComments(postId, token)
    fun parseCommunity(response: String) = extractor.parseCommunity(response)
    fun parseCommunityDiscussion(response: String) = extractor.parseCommunityDiscussion(response)
    private val searches = PageCache<Triple<String, SearchFilter, String?>, Page<SearchResult>>()
    fun searchMeasurements(): Map<String, Long> = searches.measurements().let {
        mapOf(
            "hits" to it.hits,
            "coldLoads" to it.coldLoads,
            "sharedWaits" to it.sharedWaits,
            "coldNanos" to it.coldNanos,
            "hitNanos" to it.hitNanos,
        )
    }
    suspend fun search(
        query: String,
        filter: SearchFilter = SearchFilter.ALL,
        token: String? = null,
        refresh: Boolean = false,
    ): Page<SearchResult> = searches.get(Triple("${java.util.Locale.getDefault().toLanguageTag()}:${query.trim().take(200)}", filter, token), refresh) {
        kotlinx.coroutines.withTimeoutOrNull(10_000) { extractor.browseSearch(query, filter, token) }
            ?: throw java.io.IOException("Search request timed out")
    }
    suspend fun musicSearch(query: String, token: String? = null, refresh: Boolean = false): Page<SearchResult> =
        searches.get(Triple("music-atv-v2:${java.util.Locale.getDefault().toLanguageTag()}:${query.trim().take(200)}", SearchFilter.VIDEOS, token), refresh) {
            kotlinx.coroutines.withTimeoutOrNull(10_000) { extractor.musicSearch(query, token) }
                ?: throw java.io.IOException("Music search timed out")
        }
    suspend fun liveSearch(query: String, token: String? = null, refresh: Boolean = false): Page<SearchResult> =
        livePages.get(Triple("live:${java.util.Locale.getDefault().toLanguageTag()}:${query.trim().take(200)}", SearchFilter.VIDEOS, token), refresh) {
            kotlinx.coroutines.withTimeoutOrNull(10_000) { extractor.liveSearch(query, token) }
                ?: throw java.io.IOException("Live search timed out")
        }
    suspend fun suggestions(query: String): List<String> =
        if (query.isBlank()) emptyList() else extractor.suggestions(query)
    suspend fun feed(shortsOnly: Boolean = false, token: String? = null) =
        extractor.feed(shortsOnly, token)
    private val popularPages = PageCache<Pair<String, String?>, Page<dev.PLACEHOLDER.app.model.VideoItem>>(capacity = 48, ttlMillis = 300_000)
    suspend fun popularChannel(url: String, token: String? = null): Page<dev.PLACEHOLDER.app.model.VideoItem> = popularPages.get(url to token) {
        if (token?.startsWith("uploads:") == true) {
            val page = channelTab(url, "videos", token.removePrefix("uploads:"))
            page.copy(nextPageToken = page.nextPageToken?.let { "uploads:$it" })
        } else try {
            val page = kotlinx.coroutines.withTimeoutOrNull(8_000) { extractor.popularChannel(url, token?.removePrefix("popular:")) }
                ?: throw java.io.IOException("Popular channel request timed out")
            if (page.items.isEmpty()) throw java.io.IOException("Popular channel videos unavailable")
            page.copy(nextPageToken = page.nextPageToken?.let { "popular:$it" })
        } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (_: Exception) {
            val page = channelTab(url, "videos")
            page.copy(items = page.items.sortedByDescending { it.viewCount }, nextPageToken = page.nextPageToken?.let { "uploads:$it" })
        }
    }
    suspend fun channel(url: String, refresh: Boolean = false) = channels.get(url, refresh) { kotlinx.coroutines.withTimeout(8_000) { extractor.channel(url) } }
    suspend fun channelTab(url: String, tab: String, token: String? = null, refresh: Boolean = false): Page<dev.PLACEHOLDER.app.model.VideoItem> =
        channelPages.get(Triple(url, tab, token), refresh) {
            kotlinx.coroutines.withTimeout(20_000) { extractor.channelTab(url, tab, token) }
        }
    suspend fun playlist(url: String, token: String? = null) = extractor.playlist(url, token)
    suspend fun comments(videoUrl: String, token: String? = null) =
        extractor.comments(videoUrl, token)
    suspend fun replies(videoUrl: String, token: String) = extractor.comments(videoUrl, token)
}
