package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.isMusicRecommendation
import dev.PLACEHOLDER.app.model.isShortRecommendation
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.withPermit

private val categoryTopics = mapOf(
    "Tümü" to listOf("bilim teknoloji keşif", "sinema kısa belgesel", "gezi kültür", "yemek tarifleri"),
    "Müzik" to listOf("müzik klip", "yeni şarkılar akustik", "music official audio", "konser kaydı"),
    "Oyun" to listOf("oyun inceleme", "yeni oyun oynanış", "gaming gameplay", "oyun rehberi"),
    "Canlı" to listOf("canlı yayın", "live stream", "canlı konser", "canlı bilim doğa"),

)

private val englishCategoryTopics = mapOf(
    "Tümü" to listOf("science technology discoveries", "cinema short documentary", "travel culture", "cooking recipes"),
    "Müzik" to listOf("music official audio", "new songs acoustic", "music releases", "live concert recording"),
    "Oyun" to listOf("gaming review", "new game gameplay", "gaming gameplay", "gaming guide"),
    "Canlı" to listOf("live stream", "live broadcast", "live concert", "live science nature"),
)

internal fun recommendationQueries(category: String, rotation: Int, profile: RecommendationProfile): List<String> {
    val turkish = java.util.Locale.getDefault().language == "tr"
    val topics = (if (turkish) categoryTopics else englishCategoryTopics)[category] ?: listOf(category)
    val queryCategory = if (turkish) category else when (category) { "Müzik" -> "music"; "Oyun" -> "gaming"; "Canlı" -> "live"; else -> category }
    val index = Math.floorMod(rotation, topics.size)
    fun relevant(video: dev.PLACEHOLDER.app.model.VideoItem) = when (category) {
        "Müzik" -> musicSeed(video)
        "Oyun" -> !video.isLive && (video.contentCategoryId == 20 || gamingContext(video))
        "Canlı" -> true // A preferred topic/creator can also have a live broadcast.
        else -> !video.isMusicRecommendation()
    }
    val musicChannels = (profile.history + profile.liked + profile.saved).filter { it.isMusicRecommendation() }
        .mapTo(hashSetOf()) { it.channel.trim().lowercase(java.util.Locale.ROOT) }
    val weighted = buildList {
        profile.liked.take(80).forEachIndexed { i, video -> add(video to (3.0 / (1 + i / 40.0))) }
        profile.saved.take(80).forEachIndexed { i, video -> add(video to (1.5 / (1 + i / 40.0))) }
        profile.history.take(80).forEachIndexed { i, video -> add(video to (historyInterest(video, i, profile) * if (category == "Müzik") 2.5 else 1.0)) }
    }.filter { it.first.id !in profile.hidden && relevant(it.first) && (it.second >= 0.3 || followsVideo(it.first, profile)) }
        .sortedByDescending { it.second }.distinctBy { it.first.id }
    val creatorGroups = weighted.groupBy { if (category == "Oyun") gameTopic(it.first) ?: it.first.channel.trim().lowercase(java.util.Locale.ROOT) else it.first.channel.trim().lowercase(java.util.Locale.ROOT) }.values.toList()
    val varied = (0 until (creatorGroups.maxOfOrNull { it.size } ?: 0)).flatMap { index -> creatorGroups.mapNotNull { it.getOrNull(index) } }
    val interestSeeds = varied.map { (video, _) ->
        recommendationWords(if (category == "Müzik") musicArtistQuery(video) else if (category == "Oyun") gameTopic(video)?.let { "$it gameplay" } ?: video.title else video.title).take(if (category == "Canlı") 2 else 6).joinToString(" ") to video.channel
    }.filter { it.first.isNotBlank() }.distinctBy { it.first }.take(24)
    val interests = interestSeeds.map { it.first }
    val engagement = weighted.groupBy { it.first.channel.trim().lowercase(java.util.Locale.ROOT) }
        .mapValues { (_, videos) -> videos.sumOf { it.second } }
    val engagedNames = engagement.keys
    val channels = profile.followedChannels.entries.filter { (_, name) ->
        name.isNotBlank() && (category != "Tümü" || (name.trim().lowercase(java.util.Locale.ROOT) !in musicChannels &&
            !dev.PLACEHOLDER.app.model.VideoItem("", "", name, "").isMusicRecommendation())) && (category == "Tümü" || name.trim().lowercase(java.util.Locale.ROOT) in engagedNames ||
            when (category) {
                "Oyun" -> gamingContext(dev.PLACEHOLDER.app.model.VideoItem("", name, name, ""))
                "Müzik" -> musicSeed(dev.PLACEHOLDER.app.model.VideoItem("", name, name, ""))
                "Canlı" -> true
                else -> false
            })
    }.sortedByDescending { (_, name) -> engagement[name.trim().lowercase(java.util.Locale.ROOT)] ?: 0.0 }
    val personal = interests.getOrNull(if (interests.isEmpty()) 0 else Math.floorMod(rotation, interests.size))
    val channel = channels.getOrNull(if (channels.isEmpty()) 0 else Math.floorMod(rotation, channels.size))
    val channelQuery = channel?.let {
        if (category == "Müzik") it.value else "channel:${it.key}"
    }
    fun topicQuery(topic: String) = if (category == "Tümü" || category == "Müzik") topic else "$queryCategory $topic"
    if (personal != null) {
        val first = if (category == "Tümü" && Math.floorMod(rotation, 5) == 4) topics[index] else topicQuery(personal)
        val focusedCategory = category == "Müzik" || category == "Oyun" || category == "Canlı"
        val primaryCreator = interestSeeds.getOrNull(Math.floorMod(rotation, interestSeeds.size))?.second
        val differentCreator = varied.firstOrNull { !it.first.channel.equals(primaryCreator, true) }?.first
        val second = if (focusedCategory) differentCreator?.let { topicQuery(recommendationWords(if (category == "Müzik") musicArtistQuery(it) else it.title).take(if (category == "Canlı") 2 else 6).joinToString(" ")) }
            ?: if (category == "Müzik") first else topics[index]
        else channelQuery ?: interests.getOrNull(Math.floorMod(rotation + 1, interests.size))?.takeUnless { it == personal }?.let(::topicQuery) ?: topics[index]
        val broader = topicQuery(personal.split(' ').take(2).joinToString(" "))
        val alternative = if (category == "Müzik") first else broader.takeUnless { it == first } ?: topicQuery(weighted.first().first.channel)
        return listOf(first, second?.takeUnless { it == first } ?: alternative)
    }
    if (channelQuery != null) {
        val nextChannel = channels.getOrNull(Math.floorMod(rotation + 1, channels.size))
        val second = nextChannel?.takeUnless { it.key == channel?.key }?.let {
            if (category == "Müzik") it.value else "channel:${it.key}"
        } ?: if (category == "Canlı") topics[index] else topicQuery(channel!!.value)
        return listOf(channelQuery, second.takeUnless { it == channelQuery } ?: topics[index])
    }
    return listOf(topics[index], topics[(index + 1) % topics.size])

}

fun matchesRecommendationCategory(video: dev.PLACEHOLDER.app.model.VideoItem, category: String): Boolean = when (category) {
    "Tümü" -> !video.isMusicRecommendation() && !isGeneralFeedShort(video)
    "Canlı" -> video.isLive
    "Müzik" -> !video.isLive && !video.isShortRecommendation() && video.isMusic && video.isSong
    "Oyun" -> !video.isLive && !video.isShortRecommendation() && video.contentCategoryId == 20
    else -> !video.isLive
}

private val musicWords = setOf("muzik", "music", "sarki", "sarkilar", "akustik", "konser", "lyrics", "lyric", "remix", "vevo", "klip", "album", "audio", "singer", "song", "cover", "mars", "piyano", "piano")
private val nonMusicWords = setOf("futbol", "football", "haber", "siyaset", "secim", "yemek", "tarif", "tarifleri", "oynanis", "gameplay", "inceleme", "duruşma", "durusma", "deprem", "podcast")
private fun musicContext(video: dev.PLACEHOLDER.app.model.VideoItem): Boolean {
    val words = recommendationWords(video.title + " " + video.channel)
    return words.any(musicWords::contains) || words.none(nonMusicWords::contains)
}
internal fun musicArtistQuery(video: dev.PLACEHOLDER.app.model.VideoItem): String {
    if (!video.isSong && video.title.contains(" - "))
        return video.title.substringBefore(" - ").trim()
    val artist = video.channel.replace(Regex("(?i)\\s*-\\s*Topic$|VEVO$"), "").trim()
    return artist.takeUnless { it.isBlank() || it.equals("Various Artists", true) } ?: video.title
}
internal fun musicSeed(video: dev.PLACEHOLDER.app.model.VideoItem): Boolean = !video.isLive && (video.isMusic || video.contentCategoryId == 10 || video.channel.trim().endsWith(" - Topic", true) || video.channel.trim().endsWith("VEVO", true) || musicContext(video) &&
    (recommendationWords(video.title + " " + video.channel).any(musicWords::contains) || video.title.contains(" - ")))

private val gamingWords = setOf("oyun", "oyunlar", "oynanis", "gaming", "gameplay", "game", "games", "minecraft", "roblox", "valorant", "fortnite", "pubg", "gta", "fifa", "fc26", "cs2", "lol", "dota", "brawl", "clash", "elden", "nintendo", "playstation", "xbox", "sims", "warcraft", "overwatch", "zelda", "pokemon")
private fun gamingContext(video: dev.PLACEHOLDER.app.model.VideoItem): Boolean {
    val words = recommendationWords(video.title + " " + video.channel)
    val gameSpecific = words.any { it in gamingWords && it != "game" && it != "games" }
    return words.any(gamingWords::contains) && (gameSpecific || !musicSeed(video))
}

internal fun liveFallbackQueries(profile: RecommendationProfile): List<String> {
    val interests = (profile.liked + profile.history + profile.saved).distinctBy { it.id }.take(80)
    val music = interests.count(::musicSeed)
    val games = interests.count(::gamingContext)
    return when {
        music > 0 && music >= games -> listOf("live music radio", "canlı müzik")
        games > 0 -> listOf("gaming live", "canlı oyun")
        else -> listOf("canlı yayın", "live stream")
    }
}

private val generalArtistSuffix = Regex("(?i)\\s*-\\s*topic$|vevo$")
private val foreignGeneralScripts = setOf(Character.UnicodeScript.HANGUL, Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA,
    Character.UnicodeScript.KATAKANA, Character.UnicodeScript.CYRILLIC, Character.UnicodeScript.ARABIC)
private val generalMusicWords = musicWords + setOf("slavic", "phonk", "funk", "slowed", "sped", "playlist", "mix", "hardstyle", "techno", "eurobeat", "dnb", "trap", "rave", "bass", "instrumental", "soundtrack")
private fun generalArtistKey(name: String): String = name.trim().lowercase(java.util.Locale.ROOT)
    .replace(generalArtistSuffix, "").trim()

fun generalFeedVideos(videos: List<dev.PLACEHOLDER.app.model.VideoItem>, profile: RecommendationProfile = RecommendationProfile()): List<dev.PLACEHOLDER.app.model.VideoItem> {
    val songs = (profile.history + profile.liked + profile.saved).filter { it.isMusicRecommendation() }
    val known = songs.mapTo(hashSetOf()) { it.id }
    val artists = songs.map { generalArtistKey(it.channel) }.filterTo(hashSetOf()) { it.isNotBlank() }
    val channels = songs.mapNotNull { it.channelUrl?.let(::channelIdentity) }.toSet()
    return videos.filterNot { isGeneralFeedShort(it) || it.isMusicRecommendation() || it.id in known || generalArtistKey(it.channel) in artists ||
        it.channelUrl?.let(::channelIdentity) in channels }
}

fun generalRecommendationProfile(profile: RecommendationProfile): RecommendationProfile {
    val songs = (profile.history + profile.liked + profile.saved).filter { it.isMusicRecommendation() }
    val artists = songs.mapTo(hashSetOf()) { generalArtistKey(it.channel) }
    val channelIds = songs.mapNotNull { it.channelUrl?.let(::channelIdentity) }.toSet()
    val follows = profile.followedChannels.filter { (url, name) ->
        channelIdentity(url) !in channelIds && generalArtistKey(name) !in artists &&
            !dev.PLACEHOLDER.app.model.VideoItem("", "", name, "").isMusicRecommendation()
    }
    return profile.copy(history = generalDiscoveryCandidates(generalFeedVideos(profile.history, profile), profile),
        liked = generalDiscoveryCandidates(generalFeedVideos(profile.liked, profile), profile),
        saved = generalDiscoveryCandidates(generalFeedVideos(profile.saved, profile), profile), followedChannels = follows,
        followed = profile.followed.filterTo(hashSetOf()) { channelIdentity(it) !in channelIds })
}

fun generalDiscoveryCandidates(videos: List<dev.PLACEHOLDER.app.model.VideoItem>, profile: RecommendationProfile,
    language: String = java.util.Locale.getDefault().language): List<dev.PLACEHOLDER.app.model.VideoItem> {
    fun scripts(text: String) = buildSet<Character.UnicodeScript> {
        text.codePoints().forEach { point -> Character.UnicodeScript.of(point).takeIf { it in foreignGeneralScripts }?.let(::add) }
    }
    val allowed = when (language.substringBefore('-')) {
        "ko" -> setOf(Character.UnicodeScript.HANGUL, Character.UnicodeScript.HAN)
        "ja" -> setOf(Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA)
        "zh" -> setOf(Character.UnicodeScript.HAN)
        "ru", "uk", "bg", "sr", "mk", "be" -> setOf(Character.UnicodeScript.CYRILLIC)
        "ar", "fa", "ur" -> setOf(Character.UnicodeScript.ARABIC)
        else -> emptySet()
    }
    // An accidental watch must not enable recommendations for an entire writing system.
    val deliberate = profile.liked + profile.saved
    val channelIds = deliberate.mapNotNull { it.channelUrl?.let(::channelIdentity) }.toSet()
    val channelNames = deliberate.map { it.channel.trim().lowercase(java.util.Locale.ROOT) }.filter(String::isNotBlank).toSet()
    return videos.filter { video ->
        !isGeneralFeedShort(video) && (followsVideo(video, profile) ||
            video.channelUrl?.let(::channelIdentity) in channelIds ||
            video.channel.trim().lowercase(java.util.Locale.ROOT) in channelNames ||
            scripts(video.title + " " + video.channel).all { it in allowed })
    }
}

internal fun rankGeneralRecommendations(videos: List<dev.PLACEHOLDER.app.model.VideoItem>, profile: RecommendationProfile,
    recent: List<String> = emptyList(), rotation: Int = 0, separateCreators: Boolean = true): List<dev.PLACEHOLDER.app.model.VideoItem> {
    val clean = generalRecommendationProfile(profile)
    val ranked = rankRecommendations(generalDiscoveryCandidates(generalFeedVideos(videos, profile), clean), clean,
        recent = recent, rotation = rotation, maxPerCreator = if (separateCreators) 3 else 10)
    return if (separateCreators) dev.PLACEHOLDER.app.model.diverseVideoFeed(diverseGeneralTopics(ranked)) else ranked
}

internal fun needsGeneralMusicCheck(video: dev.PLACEHOLDER.app.model.VideoItem): Boolean = video.contentCategoryId == null &&
    (video.title.contains(" - ") || recommendationWords(video.title + " " + video.channel).any { it in generalMusicWords })

internal suspend fun verifyGeneralMusic(videos: List<dev.PLACEHOLDER.app.model.VideoItem>,
    category: suspend (dev.PLACEHOLDER.app.model.VideoItem) -> Int): List<dev.PLACEHOLDER.app.model.VideoItem> = kotlinx.coroutines.coroutineScope {
    val checked = java.util.concurrent.ConcurrentHashMap<String, Int>()
    val gate = kotlinx.coroutines.sync.Semaphore(2)
    kotlinx.coroutines.withTimeoutOrNull(2500) {
        videos.filter(::needsGeneralMusicCheck).take(8).map { video -> async {
            gate.withPermit {
                try { checked[video.id] = category(video) }
                catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                catch (_: Exception) { }
            }
        } }.awaitAll()
    }
    videos.mapNotNull { video ->
        if (!needsGeneralMusicCheck(video)) video else checked[video.id]?.takeIf { it != 10 }?.let { video.copy(contentCategoryId = it) }
    }
}

/** Limit near-identical subjects within the visible neighbourhood, including page boundaries. */
fun diverseGeneralTopics(videos: List<dev.PLACEHOLDER.app.model.VideoItem>, previous: List<dev.PLACEHOLDER.app.model.VideoItem> = emptyList()): List<dev.PLACEHOLDER.app.model.VideoItem> {
    fun words(video: dev.PLACEHOLDER.app.model.VideoItem) = recommendationWords(video.title).filterTo(hashSetOf()) { !it.all(Char::isDigit) }
    val recent = ArrayDeque(previous.takeLast(12).map(::words))
    return videos.filter { video ->
        val topic = words(video)
        val repeats = recent.count { old ->
            val overlap = topic.count { it in old }
            overlap >= 2 && overlap.toDouble() / minOf(topic.size, old.size).coerceAtLeast(1) >= 0.6
        }
        if (repeats >= 2) false else {
            recent.addLast(topic)
            if (recent.size > 12) recent.removeFirst()
            true
        }
    }
}

private fun isGeneralFeedShort(video: dev.PLACEHOLDER.app.model.VideoItem): Boolean =
    video.isShortRecommendation() || (!video.isLive && video.durationSeconds in 1..180)
