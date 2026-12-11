package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

internal data class CategorySource(val query: String, val kind: String, val exploration: Boolean, val token: String? = null)

/** One owner/category session advances each source independently and retains unused candidates. */
internal class CategoryFeedSession(
    val owner: String, val category: String,
    private val profile: suspend () -> RecommendationProfile,
    private val fetch: suspend (CategorySource) -> Page<VideoItem>,
    private val verify: suspend (List<VideoItem>) -> List<VideoItem>,
    private val rank: suspend (List<VideoItem>) -> List<VideoItem>,
    initialRotation: Int = 0,
) {
    val id = UUID.randomUUID().toString()
    private val lock = Mutex()
    private var rotation = initialRotation
    private var revision = 0
    private val sources = arrayOfNulls<CategorySource>(2)
    private val used = linkedSetOf<String>()
    private val parked = ArrayDeque<CategorySource>()
    private val sourcePages = hashMapOf<String, Int>()
    private val tokens = linkedMapOf<String, MutableSet<String>>()
    private val raw = ArrayDeque<VideoItem>()
    private val ready = linkedMapOf<String, VideoItem>()
    private val verificationRetries = hashMapOf<String, Int>()
    private val explorations = hashSetOf<String>()
    private val seen = linkedSetOf<String>()
    private val seenSongs = linkedSetOf<String>()
    private val tail = ArrayDeque<VideoItem>()
    private var emitted = 0
    private fun hasReadyChoices(): Boolean = when (category) {
        "Müzik" -> ready.values.map(::musicCreatorKey).distinct().size >= 2
        "Oyun" -> ready.values.any { candidate -> gameTopic(candidate)?.let { topic -> tail.count { gameTopic(it) == topic } < 4 } ?: true }
        else -> ready.isNotEmpty()
    }
    suspend fun recentIds(): Set<String> = lock.withLock { seen.toSet() }
    suspend fun next(excluded: Set<String> = emptySet()): Page<VideoItem> = withContext(Dispatchers.Default) { lock.withLock {
        var failed: Throwable? = null
        for (attempt in 0..2) {
            if (ready.isNotEmpty() && hasReadyChoices()) break
            if (raw.isEmpty() && ready.size < 24) {
                val interests = profile()
                for (slot in 0..1) if (sources[slot] == null) {
                    var source = categorySource(category, rotation++, slot == 1, interests)
                    repeat(12) { if (source.query in used) source = categorySource(category, rotation++, slot == 1, interests) }
                    if (source.query in used) {
                        val resume = parked.indexOfFirst { it.exploration == (slot == 1) }
                        if (resume >= 0) source = parked.removeAt(resume)
                    }
                    sources[slot] = source
                    used.add(source.query)
                    while (used.size > 128) used.remove(used.first())
                }
                val pages = collectCategoryPages(sources.mapIndexed { index, source -> index to source!! }, fetch)
                for ((index, response) in pages) {
                    val source = sources[index]!!
                    response.fold(onSuccess = { page ->
                        val sourceKey = "${source.kind}:${source.query}"
                        val visited = tokens.getOrPut(sourceKey) { hashSetOf() }
                        val next = page.nextPageToken?.takeIf { it != source.token && visited.size < 64 && visited.add(it) }
                        while (tokens.size > 128) tokens.remove(tokens.keys.first())
                        val count = (sourcePages[sourceKey] ?: 0) + 1
                        sourcePages[sourceKey] = count
                        val continued = next?.takeUnless { category == "Canlı" && page.items.none { it.isLive } }?.let { source.copy(token = it) }
                        if (continued != null && count >= 2) {
                            parked.addLast(continued)
                            while (parked.size > 32) parked.removeFirst()
                            sourcePages[sourceKey] = 0
                            sources[index] = null
                        } else sources[index] = continued
                        page.items.filter { category != "Canlı" || it.isLive }.filterNot { it.id in seen || it.id in excluded || it.id in ready || raw.any { old -> old.id == it.id } || (category == "Müzik" && (musicSongKey(it) in seenSongs || raw.any { old -> musicSongKey(old) == musicSongKey(it) } || ready.values.any { old -> musicSongKey(old) == musicSongKey(it) })) }.forEach { video ->
                            if (raw.size < 96 && (category != "Müzik" || raw.count { musicCreatorKey(it) == musicCreatorKey(video) } < 8) && (category != "Oyun" || gameTopic(video) == null || raw.count { gameTopic(it) == gameTopic(video) } < 8)) { raw.addLast(video); if (source.exploration) explorations.add(video.id) }
                        }
                    }, onFailure = { failed = it; if (it.requiresSearchRestart()) sources[index] = null })
                }
                if (pages.all { it.second.isFailure } && pages.none { it.second.exceptionOrNull()?.requiresSearchRestart() == true } && raw.isEmpty() && ready.isEmpty()) break
            }
            val personal = raw.filterNot { it.id in explorations }
            val discovery = raw.filter { it.id in explorations }
            val batch = when (category) {
                "Canlı" -> (personal.take(19) + discovery.take(5)).let { if (it.size < 24) (it + raw).distinctBy { video -> video.id }.take(24) else it }
                "Müzik" -> (personal.take(19) + discovery.take(5)).ifEmpty { raw.take(24) }
                else -> (personal.take(2) + discovery.take(2)).ifEmpty { raw.take(8) }
            }
            batch.forEach { raw.remove(it) }
            if (batch.isNotEmpty()) try {
                verify(batch).filterNot { it.id in seen || it.id in excluded }.forEach { video -> if ((category != "Oyun" || gameTopic(video) == null || ready.values.count { gameTopic(it) == gameTopic(video) } < 4) && (category != "Müzik" || (musicSongKey(video) !in seenSongs && ready.values.none { musicSongKey(it) == musicSongKey(video) } && ready.values.count { musicCreatorKey(it) == musicCreatorKey(video) } < 4))) ready[video.id] = video }
                batch.forEach { verificationRetries.remove(it.id) }
            } catch (cancelled: CancellationException) { batch.asReversed().forEach(raw::addFirst); throw cancelled }
            catch (error: Exception) {
                batch.asReversed().forEach { video ->
                    val attempts = (verificationRetries[video.id] ?: 0) + 1
                    if (attempts < 2) { verificationRetries[video.id] = attempts; raw.addFirst(video) }
                    else verificationRetries.remove(video.id)
                }
                failed = error
                break
            }
            if (ready.isNotEmpty() && hasReadyChoices()) break
        }
        val ranked = rank(ready.values.toList()).filterNot { it.id in excluded || it.id in seen }
        ready.keys.retainAll(ranked.mapTo(hashSetOf()) { it.id })
        val selected = selectCategoryItems(ranked, tail.toList(), explorations, emitted, 24, avoidAdjacentCreators = category == "Müzik", strictGameDiversity = category == "Oyun")
        selected.forEach { video ->
            ready.remove(video.id); explorations.remove(video.id); seen.add(video.id)
            if (category == "Müzik") seenSongs.add(musicSongKey(video))
            tail.addLast(video); while (tail.size > 11) tail.removeFirst()
        }
        emitted += selected.size
        while (seen.size > 4000) seen.remove(seen.first())
        while (seenSongs.size > 4000) seenSongs.remove(seenSongs.first())
        explorations.retainAll(raw.mapTo(hashSetOf()) { it.id } + ready.keys)
        if (selected.isEmpty() && failed != null) throw java.io.IOException("Category source unavailable", failed)
        Page(selected, "$id:${++revision}")
    } }
}

internal fun selectCategoryItems(candidates: List<VideoItem>, previous: List<VideoItem>, exploration: Set<String>, emitted: Int, count: Int, avoidAdjacentCreators: Boolean = false, strictGameDiversity: Boolean = false): List<VideoItem> {
    val remaining = candidates.toMutableList()
    val output = mutableListOf<VideoItem>()
    fun creator(video: VideoItem) = if (avoidAdjacentCreators) musicCreatorKey(video) else video.channel.trim().lowercase().ifBlank { video.channelUrl ?: video.id }
    while (remaining.isNotEmpty() && output.size < count) {
        val window = (previous + output).takeLast(11)
        val eligible = remaining.filter { candidate ->
            (!avoidAdjacentCreators || creator(candidate) != window.lastOrNull()?.let(::creator)) &&
                (!strictGameDiversity || gameTopic(candidate)?.let { topic -> window.count { gameTopic(it) == topic } < 4 } ?: true)
        }
        if (eligible.isEmpty()) break
        val alternatives = eligible.filter { candidate ->
            window.count { creator(it) == creator(candidate) } < 3 &&
                (gameTopic(candidate) == null || window.count { gameTopic(it) == gameTopic(candidate) } < 4)
        }.ifEmpty { eligible }
        val wantExploration = (emitted + output.size) % 5 == 4
        val chosen = alternatives.firstOrNull { (it.id in exploration) == wantExploration } ?: alternatives.first()
        output.add(chosen); remaining.remove(chosen)
    }
    return output
}

internal fun categorySource(category: String, rotation: Int, exploration: Boolean, profile: RecommendationProfile): CategorySource {
    if (category == "Rulet") {
        val personal = rouletteDiscoveryProfile(profile)
        val channels = (personal.followedChannels.keys + personal.followed).distinct()
        if (channels.isNotEmpty() && !exploration && rotation % 4 == 0)
            return CategorySource("channel:" + channels[Math.floorMod(rotation / 4, channels.size)], "channel", false)
        val seeds = (personal.history + personal.liked).distinctBy { it.id }
            .filter { dev.PLACEHOLDER.app.innertube.VideoAddress.id(it.url) != null }
        if (!exploration && rotation % 4 == 2 && seeds.isNotEmpty())
            return CategorySource(seeds[Math.floorMod(rotation / 4, seeds.size)].url, "discovery-related", false)
        val interests = if (exploration) personal.copy(followed = emptySet(), followedChannels = emptyMap()) else personal
        val queries = recommendationQueries("Tümü", rotation / 2 + 3, interests)
        val query = queries[if (exploration) 1 else 0]
        return CategorySource(query, if (query.startsWith("channel:")) "channel" else "videos", exploration)
    }
    if (category == "Müzik") {
        val seeds = personalMusicVideos(profile)
        val index = Math.floorMod(rotation / 2, maxOf(1, seeds.size))
        val seed = seeds.getOrNull(index)
        if (seed == null) {
            val queries = listOf("Türkiye popüler şarkılar " + java.time.Year.now().value, "Türkçe pop şarkılar", "Türkçe alternatif şarkılar", "Türkçe rock şarkılar")
            return CategorySource(queries[Math.floorMod(rotation / 2, queries.size)], "songs", exploration)
        }
        if (exploration && dev.PLACEHOLDER.app.innertube.VideoAddress.id(seed.url) != null)
            return CategorySource(seed.url + "#artist=" + rotation / 2, "related-artist", true)
        val query = if (rotation / 2 % 2 == 0) musicArtistQuery(seed) else musicArtistQuery(seed) + " " + seed.title
        return CategorySource(query, "songs", exploration)
    }
    if (category == "Oyun") {
        val seeds = personalCategorySeeds(profile, music = false)
        val seed = seeds.getOrNull(Math.floorMod(rotation / 2, maxOf(1,seeds.size)))
        val turkish = java.util.Locale.getDefault().language == "tr"
        if (!exploration && seed != null) {
            val topic = gameTopic(seed) ?: recommendationWords(seed.title).take(5).joinToString(" ")
            return CategorySource(topic + if (turkish) " oynanış" else " gameplay", "videos", false)
        }
        val games = seeds.mapNotNull(::gameTopic).toSet()
        val genres = when {
            games.any { it in setOf("minecraft","terraria","factorio","sims") } -> listOf("survival sandbox games gameplay", "automation strategy games gameplay", "simulation games gameplay", "co-op adventure games gameplay")
            games.any { it in setOf("valorant","cs2","pubg","fortnite") } -> listOf("tactical shooter games gameplay", "co-op shooter games gameplay", "new fps games gameplay", "action games gameplay")
            else -> listOf("indie games gameplay", "racing games gameplay", "role playing games gameplay", "strategy games gameplay", "new adventure games gameplay")
        }
        return CategorySource(genres[Math.floorMod(rotation / 2, genres.size)], "videos", exploration)
    }
    val personal = recommendationQueries(if (category == "Rulet") "Tümü" else category, rotation / 2, profile)
    val turkish = java.util.Locale.getDefault().language == "tr"
    val queries = when (category) {
        "Müzik" -> listOf(if (turkish) "Türkçe pop" else "pop songs", "alternative rock", "hip hop", "electronic music", "acoustic songs", "jazz music", "indie music", "R&B")
        "Oyun" -> if (turkish) listOf("yeni oyun inceleme", "bağımsız oyun oynanış", "strateji oyunları", "yarış oyunları", "rol yapma oyunları", "simülasyon oyunları", "birlikte oynanan oyunlar", "spor oyunları") else listOf("new game reviews", "indie games gameplay", "strategy games gameplay", "racing games gameplay", "role playing games", "simulation games gameplay", "co-op games gameplay", "sports games gameplay")
        "Rulet" -> recommendationQueries("Tümü", rotation / 2 + 1, profile)
        else -> liveFallbackQueries(profile)
    }
    val hasMusicInterests = (profile.liked + profile.history + profile.saved).any(::musicSeed)
    val query = if (!exploration) personal.first()
        else if (category == "Müzik" && hasMusicInterests) personal[1]
        else if (category == "Oyun" && rotation % 5 != 4 && personal[1] != personal[0]) personal[1]
        else queries[Math.floorMod(rotation / 2, queries.size)]
    val songs = (profile.history + profile.liked + profile.saved).distinctBy { it.id }.filter { it.id !in profile.hidden && musicSeed(it) && dev.PLACEHOLDER.app.innertube.VideoAddress.id(it.url) != null }
    if (category == "Müzik" && songs.isNotEmpty() && ((exploration && rotation % 4 == 1) || (!exploration && rotation % 4 == 2))) {
        val seed = songs[Math.floorMod(rotation / 2, songs.size)]
        return CategorySource(seed.url, "related", exploration)
    }
    return CategorySource(query, if (category == "Müzik") "songs" else if (query.startsWith("channel:")) "channel" else if (category == "Canlı") "live" else "videos", exploration)
}

internal suspend fun collectCategoryPages(sources: List<Pair<Int, CategorySource>>, fetch: suspend (CategorySource) -> Page<VideoItem>): List<Pair<Int, Result<Page<VideoItem>>>> = coroutineScope {
    val jobs = sources.map { (index, source) -> async {
        index to runCatching { withTimeout(10_000) { fetch(source) } }.onFailure { if (it is CancellationException && it !is TimeoutCancellationException) throw it }
    } }
    val received = linkedMapOf<Int, Result<Page<VideoItem>>>()
    val first = kotlinx.coroutines.selects.select<Pair<Int, Result<Page<VideoItem>>>> { jobs.forEach { job -> job.onAwait { it } } }
    received[first.first] = first.second
    withTimeoutOrNull(if (first.first == 1 || first.second.getOrNull()?.items.isNullOrEmpty()) 8_000 else 600) {
        jobs.forEach { val (index, page) = it.await(); received[index] = page }
    }
    jobs.forEach { if (!it.isCompleted) it.cancel() }
    received.entries.map { it.key to it.value }
}
