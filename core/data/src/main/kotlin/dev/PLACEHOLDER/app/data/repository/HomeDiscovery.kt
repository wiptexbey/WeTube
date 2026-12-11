package dev.PLACEHOLDER.app.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.PLACEHOLDER.app.model.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.serialization.json.Json

@Singleton
class HomeDiscovery @Inject constructor(@ApplicationContext private val context: Context,
    private val browse: BrowseRepository, private val recommendations: RecommendationEngine) {
    private val verifier = CategoryVerifier(context, browse) { recommendations.incognito }
    private val categorySessions = linkedMapOf<String, CategoryFeedSession>()
    private val categoryRotations = mutableMapOf<String, Int>()
    private val musicDiscoveryQueries = PageCache<String, String>(capacity = 64, ttlMillis = 1_800_000)
    fun clearCategorySessions() {
        synchronized(categorySessions) { categorySessions.clear() }
        synchronized(categoryRotations) { categoryRotations.clear() }
    }
    private fun owner() = recommendations.feedIdentity() + ":" + java.util.Locale.getDefault().toLanguageTag()
    private suspend fun startCategory(category: String, excluded: Set<String>): Pair<String, Page<VideoItem>> {
        val owner = owner()
        val key = "$owner:$category"
        val rotation = withContext(Dispatchers.IO) {
            val prefs = if (recommendations.incognito) null else context.getSharedPreferences("category-source-rotation", Context.MODE_PRIVATE)
            val storedKey = java.security.MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
            synchronized(categoryRotations) {
                val current = categoryRotations[key] ?: prefs?.getInt(storedKey, 0) ?: 0
                val next = (current + 2) % 10_000
                categoryRotations[key] = next
                while (categoryRotations.size > 32) categoryRotations.remove(categoryRotations.keys.first())
                prefs?.edit()?.putInt(storedKey, next)?.apply()
                current
            }
        }
        val session = CategoryFeedSession(owner, category, recommendations::awaitProfile,
            fetch = { source -> fetchCategorySource(source, category) },
            verify = { verifier.verify(it, category) }, rank = { recommendations.rank(it) }, initialRotation = rotation)
        synchronized(categorySessions) {
            categorySessions[session.id] = session
            while (categorySessions.size > 12) categorySessions.remove(categorySessions.keys.first())
        }
        return "category:session" to session.next(excluded)
    }
    private suspend fun fetchCategorySource(source: CategorySource, category: String): Page<VideoItem> {
        if (source.kind == "empty") return Page(emptyList())
        if (category == "Müzik") {
            val profile = recommendations.awaitProfile()
            val query = when (source.kind) {
                "related-artist" -> musicDiscoveryQueries.get(owner() + source.query) {
                    val url = source.query.substringBefore("#artist=")
                    val index = source.query.substringAfter("#artist=", "0").toIntOrNull() ?: 0
                    val seed = personalMusicVideos(profile).firstOrNull { it.url == url }
                    val related = try { browse.relatedVideos(url) }
                        catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) { emptyList() }
                    val artists = related.filterNot { it.isLive || it.isShort || it.id in profile.hidden || seed?.let { old -> sameMusicArtist(it, old) } == true }
                        .filter { it.isMusic || it.contentCategoryId == 10 || it.channel.endsWith(" - Topic", true) || it.channel.endsWith("VEVO", true) || it.title.contains(" - ") }
                        .map(::musicArtistQuery).filter(String::isNotBlank).distinct()
                    artists.getOrNull(if (artists.isEmpty()) 0 else Math.floorMod(index, artists.size))
                        ?: seed?.let { musicArtistQuery(it) + " " + it.title } ?: recommendationQueries(category, index, profile).first()
                }
                "related" -> (profile.history + profile.liked + profile.saved).firstOrNull { it.url == source.query }?.let { it.title + " " + it.channel }
                    ?: recommendationQueries(category, 0, profile).first()
                "library" -> recommendationQueries(category, 0, profile).first()
                else -> source.query
            }
            val page = browse.musicSearch(query, source.token)
            return Page(page.items.filterIsInstance<SearchResult.Video>().map { it.video }
                .filter { it.isSong && it.isMusic && !it.isLive && !it.isShort }, page.nextPageToken)
        }

        if (source.kind == "discovery-related") {
            val items = if (source.token != null) emptyList() else try { browse.relatedVideos(source.query) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { emptyList() }
            return Page(items)
        }
        if (source.kind == "library") {
            val profile = recommendations.awaitProfile()
            return Page((profile.liked + profile.saved).distinctBy { it.id }.filter { musicSeed(it) && it.id !in profile.hidden }.take(48))
        }
        if (source.kind == "related") {
            val items = if (source.token != null) emptyList() else try { browse.relatedVideos(source.query) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { emptyList() }
            if (items.isNotEmpty()) return Page(items)
            val artist = recommendations.awaitProfile().let { it.liked + it.history + it.saved }.firstOrNull { it.url == source.query }?.channel ?: "music"
            val fallback = browse.musicSearch(artist, source.token)
            return Page(fallback.items.filterIsInstance<SearchResult.Video>().map { it.video }, fallback.nextPageToken)
        }
        if (source.kind == "channel") {
            return browse.channelTab(source.query.removePrefix("channel:"), if (category == "Canlı") "livestreams" else "videos", source.token)
        }
        val page = when (source.kind) {
            "songs" -> browse.musicSearch(source.query, source.token)
            "live" -> browse.liveSearch(source.query, source.token)
            else -> browse.search(source.query, SearchFilter.VIDEOS, source.token)
        }
        return Page(page.items.filterIsInstance<SearchResult.Video>().map { it.video }, page.nextPageToken)
    }
    private fun previewKey(category: String) = if (category == "Müzik") "preview:music-v6" else if (category == "Canlı") "preview:category-v5:$category" else "preview:source-v4:$category"
    private val privateCursors = mutableMapOf<String, Int>()
    private val candidateCursors = linkedMapOf<String, String>()
    private fun cursorKey(category: String, query: String) = "${recommendations.incognito}:$category:$query"
    private fun rememberCursor(category: String, query: String, token: String?) = synchronized(candidateCursors) {
        val key = cursorKey(category, query)
        if (token == null) candidateCursors.remove(key) else candidateCursors[key] = token
        while (candidateCursors.size > 64) candidateCursors.remove(candidateCursors.keys.first())
    }

    suspend fun refresh(force: Boolean = false, category: String = "Tümü", excluded: Set<String> = emptySet()): Pair<String?, Page<VideoItem>> = coroutineScope {
        if (category != "Tümü") return@coroutineScope startCategory(category, excluded)
        val prefs = withContext(Dispatchers.IO) { context.getSharedPreferences("home-discovery", Context.MODE_PRIVATE) }
        val cursor = withContext(Dispatchers.IO) {
            if (recommendations.incognito) synchronized(privateCursors) {
                (privateCursors[category] ?: 0).also { privateCursors[category] = (it + 1) % 10000 }
            } else synchronized(this@HomeDiscovery) {
                prefs.getInt("cursor:$category", 0).coerceIn(0, 9999).also {
                    prefs.edit().putInt("cursor:$category", (it + 1) % 10000).apply()
                }
            }
        }
        val previous = if (force && !recommendations.incognito) withContext(Dispatchers.IO) {
            prefs.getString(previewKey(category), null)?.let { runCatching { Json.decodeFromString<List<VideoItem>>(it) }.getOrNull() }.orEmpty()
        } else emptyList()
        val avoided = excluded + previous.map { it.id }
        val profile = generalRecommendationProfile(recommendations.awaitProfile())
        val queries = withContext(Dispatchers.Default) { recommendationQueries(category, cursor, profile) }
        val winner = firstAvailableHomePage(queries[0], queries[1]) { query ->
            var page = searchOrEmpty(query, force, category)
            var attempts = 0
            val visited = hashSetOf<String>()
            while (page.items.none { it.id !in avoided && matchesRecommendationCategory(it, category) } && page.nextPageToken != null && attempts++ < 2) {
                val token = page.nextPageToken ?: break
                if (!visited.add(token)) break
                val next = categorySearch(category, query, token, refresh = true)
                page = Page(next.items.filterIsInstance<SearchResult.Video>().map { it.video }, next.nextPageToken)
                rememberCursor(category, query, page.nextPageToken)
            }
            page.copy(items = recommendations.generalFeed(page.items.filter { it.id !in avoided && matchesRecommendationCategory(it, category) }, rotation = cursor))
        }
        val ranked = recommendations.generalFeed(winner.second.items, rotation = cursor)
        if (ranked.isNotEmpty()) {
            if (!recommendations.incognito) withContext(Dispatchers.IO) {
                prefs.edit().putString(previewKey(category), Json.encodeToString(ranked.take(24))).apply()
            }
            return@coroutineScope winner.first to winner.second.copy(items = ranked)
        }
        // A temporarily empty personal source must not disable the public fallback.
        // Its candidates still pass the same language, music, Shorts and personal ranking filters.
        val fallback = try { withTimeoutOrNull(5_000) { browse.feed() } }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { null }
        val candidates = fallback?.items.orEmpty().ifEmpty {
            if (recommendations.incognito) emptyList() else withContext(Dispatchers.IO) {
                prefs.getString(previewKey(category), null)?.let {
                    runCatching { Json.decodeFromString<List<VideoItem>>(it) }.getOrNull()
                }.orEmpty()
            }
        }
        val restored = recommendations.generalFeed(candidates.filter { it.id !in avoided && matchesRecommendationCategory(it, category) }, rotation = cursor)
        // A valid empty/filtered page is not a network failure. The caller rotates sources with a retry budget.
        if (restored.isEmpty()) return@coroutineScope winner.first to winner.second.copy(items = emptyList())
        null to Page(restored, fallback?.nextPageToken)
    }

    suspend fun next(query: String, token: String, category: String = "Tümü", excluded: Set<String> = emptySet()): Page<VideoItem> {
        if (category != "Tümü") {
            val session = synchronized(categorySessions) { categorySessions[token.substringBefore(':')] }
            if (session == null || session.owner != owner() || session.category != category) return startCategory(category, excluded).second
            return session.next(excluded)
        }
        val visited = hashSetOf(token)
        var cursor = token
        repeat(2) {
            val result = categorySearch(category, query, cursor)
            val candidates = result.items.filterIsInstance<SearchResult.Video>().map { it.video }
                .filter { matchesRecommendationCategory(it, category) }
            val ranked = recommendations.generalFeed(candidates, excluded = excluded)
            val next = result.nextPageToken?.takeIf { visited.add(it) }
            rememberCursor(category, query, next)
            if (ranked.isNotEmpty()) return Page(ranked, next)
            cursor = next ?: return Page(emptyList())
        }
        return Page(emptyList(), cursor)
    }

    private suspend fun categorySearch(category: String, query: String, token: String? = null, refresh: Boolean = false): Page<SearchResult> {
        if (query.startsWith("channel:")) {
            val page = browse.channelTab(query.removePrefix("channel:"), if (category == "Canlı") "livestreams" else "videos", token, refresh)
            return Page(page.items.map(SearchResult::Video), page.nextPageToken)
        }
        return if (category == "Canlı") browse.liveSearch(query, token, refresh)
        else browse.search(query, SearchFilter.VIDEOS, token, refresh)
    }

    private suspend fun searchOrEmpty(query: String, force: Boolean, category: String): Page<VideoItem> = try {
        val token = synchronized(candidateCursors) { candidateCursors[cursorKey(category, query)] }
        val result = withTimeoutOrNull(8_000) {
            try { categorySearch(category, query, token, force) }
            catch (failure: Exception) {
                if (failure is CancellationException || token == null || !failure.requiresSearchRestart()) throw failure
                categorySearch(category, query, refresh = true)
            }
        }
        if (result == null) Page(emptyList()) else {
            rememberCursor(category, query, result.nextPageToken)
            Page(result.items.filterIsInstance<SearchResult.Video>().map { it.video }, result.nextPageToken)
        }
    } catch (cancelled: CancellationException) { throw cancelled }
    catch (_: Exception) { Page(emptyList()) }
}

internal suspend fun firstAvailableHomePage(firstQuery: String, secondQuery: String,
    fetch: suspend (String) -> Page<VideoItem>): Pair<String, Page<VideoItem>> = coroutineScope {
    val first = async { firstQuery to fetch(firstQuery) }
    val second = async { secondQuery to fetch(secondQuery) }
    val result = kotlinx.coroutines.selects.select<Pair<String, Page<VideoItem>>> {
        first.onAwait { it }
        second.onAwait { it }
    }
    val other = if (result.first == firstQuery) second else first
    val selected = if (result.second.items.isEmpty()) other.await() else result
    val extra = if (selected === result && result.second.items.isNotEmpty() && other.isCompleted)
        other.await() else null
    first.cancel(); second.cancel()
    selected.first to selected.second.copy(items = (selected.second.items + extra?.second?.items.orEmpty()).distinctBy { it.id })
}



internal fun personalMusicVideos(profile: RecommendationProfile): List<VideoItem> = personalCategorySeeds(profile, music = true)

internal fun sameMusicArtist(candidate: VideoItem, seed: VideoItem): Boolean {
    fun normalized(value: String) = java.text.Normalizer.normalize(value.lowercase(java.util.Locale.ROOT).replace('ı', 'i'), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace(Regex("(?i)\\s*-\\s*Topic$|VEVO$"), "").filter(Char::isLetterOrDigit)
    val artist = normalized(musicArtistQuery(seed))
    return artist.isNotBlank() && normalized(candidate.channel) == artist
}
