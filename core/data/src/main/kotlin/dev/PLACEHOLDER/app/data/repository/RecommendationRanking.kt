package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.visibleRecommendations
import java.text.Normalizer
import java.util.Locale
import kotlin.math.*

data class RecommendationProfile(
    val history: List<VideoItem> = emptyList(), val liked: List<VideoItem> = emptyList(),
    val saved: List<VideoItem> = emptyList(), val followed: Set<String> = emptySet(),
    val hidden: Set<String> = emptySet(), val progress: Map<String, Long> = emptyMap(),
    val followedChannels: Map<String, String> = emptyMap(),
    val ownerId: String? = null,
) {
    internal val followedIds by lazy { (followed + followedChannels.keys).mapTo(hashSetOf(), ::channelIdentity) }
    internal val followedNames by lazy { followedChannels.values.mapTo(hashSetOf()) { it.trim().lowercase(Locale.ROOT) } }
}

internal fun recommendationWords(text: String): Set<String> = wordPattern.findAll(
    Normalizer.normalize(text.lowercase(Locale.ROOT).replace('ı', 'i'), Normalizer.Form.NFD).replace(marks, ""))
    .map { it.value }.filter { it.length >= 3 && it !in stopWords }.take(32).toSet()
private val alternateMusicVersions = setOf("karaoke", "instrumental", "nightcore", "sped", "slowed", "speedup", "cover")
private val marks = Regex("\\p{M}+")
private val wordPattern = Regex("[\\p{L}\\p{N}]+")
private val stopWords = setOf("video", "videos", "official", "resmi", "yeni", "nasıl", "nasil", "neden", "icin", "with", "this", "that", "youtube", "the", "and", "bir", "ile", "full", "izle", "bolum")

internal fun channelIdentity(url: String): String = url.substringBefore('?').trimEnd('/').substringAfterLast('/').lowercase(Locale.ROOT)
internal fun followsVideo(video: VideoItem, profile: RecommendationProfile): Boolean =
    video.channelUrl?.let { channelIdentity(it) in profile.followedIds } == true ||
        video.channel.trim().lowercase(Locale.ROOT) in profile.followedNames

internal fun historyInterest(video: VideoItem, index: Int, profile: RecommendationProfile): Double {
    val position = profile.progress[video.id]
    val completion = if (position == null) 0.4 else if (video.durationSeconds > 0)
        (position.toDouble() / (video.durationSeconds * 1000.0)).coerceIn(0.0, 1.0) else 0.4
    return exp(-index / 30.0) * (0.05 + 1.95 * sqrt(completion))
}

internal fun mergeRecommendationProfiles(local: RecommendationProfile, account: RecommendationProfile) = if (account.ownerId != null) account.copy(
    history = (local.history.filter { recent -> account.history.any { it.id == recent.id } } + account.history).distinctBy { it.id }.take(120),
    progress = local.progress,
    hidden = local.hidden + account.hidden,
) else local.copy(
    history = (local.history + account.history).distinctBy { it.id }.take(120),
    liked = (account.liked + local.liked).distinctBy { it.id }.take(120),
    saved = (account.saved + local.saved).distinctBy { it.id }.take(120),
    followed = local.followed + account.followed,
    followedChannels = local.followedChannels + account.followedChannels,
    hidden = local.hidden + account.hidden,
    ownerId = account.ownerId,
)

// Content affinity plus greedy diversity; candidate limits keep ranking inexpensive on phones.
fun rankRecommendations(candidates: List<VideoItem>, profile: RecommendationProfile,
    recent: List<String> = emptyList(), anchor: VideoItem? = null, rotation: Int = 0,
    now: Long = System.currentTimeMillis(), maxPerCreator: Int = Int.MAX_VALUE): List<VideoItem> {
    val watched = profile.history.mapTo(hashSetOf()) { it.id }
    val pool = candidates.visibleRecommendations(profile.hidden).distinctBy { it.id }
        .filterNot { it.isShort || it.id == anchor?.id || (it.id in watched && !it.isLive && !it.isMusic) }.take(400)
    if (pool.isEmpty()) return emptyList()
    fun creator(video: VideoItem) = video.channel.trim().lowercase(Locale.ROOT).ifBlank { video.channelUrl?.let(::channelIdentity) ?: video.id }
    val interests = linkedMapOf<String, Double>()
    val creatorInterest = hashMapOf<String, Double>()
    fun learn(video: VideoItem, weight: Double) {
        val words = recommendationWords(video.title)
        val scale = weight / sqrt(words.size.coerceAtLeast(1).toDouble())
        words.forEach { interests[it] = (interests[it] ?: 0.0) + scale }
        creatorInterest[creator(video)] = (creatorInterest[creator(video)] ?: 0.0) + weight
    }
    profile.history.take(80).forEachIndexed { index, video ->
        learn(video, historyInterest(video, index, profile))
    }
    profile.liked.take(80).forEach { learn(it, 3.0) }
    profile.saved.take(80).forEach { learn(it, 1.5) }
    anchor?.let { learn(it, 4.0) }
    val tokens = pool.associate { it.id to recommendationWords(it.title) }
    val frequencies = hashMapOf<String, Int>()
    tokens.values.forEach { words -> words.forEach { frequencies[it] = (frequencies[it] ?: 0) + 1 } }
    fun idf(word: String) = ln(1.0 + pool.size.toDouble() / (1 + (frequencies[word] ?: 0)))
    val vector = interests.mapValues { (word, weight) -> weight * idf(word) }
    val norm = sqrt(vector.values.sumOf { it * it }).coerceAtLeast(0.001)
    val seen = recent.withIndex().associate { it.value to it.index }
    val scores = pool.mapIndexed { index, video ->
        val words = tokens.getValue(video.id)
        val wordNorm = sqrt(words.sumOf { idf(it).pow(2) }).coerceAtLeast(0.001)
        val affinity = words.sumOf { idf(it) * (vector[it] ?: 0.0) } / (norm * wordNorm)
        val channel = ((creatorInterest[creator(video)] ?: 0.0) / 6).coerceAtMost(1.0)
        val musicArtist = if (video.isMusic) ((creatorInterest[creator(video)] ?: 0.0) / 3).coerceAtMost(1.5) else 0.0
        val alternateVersion = if (video.isMusic) recommendationWords(video.title + " " + video.channel).any {
            it in alternateMusicVersions && (interests[it] ?: 0.0) == 0.0
        } else false
        val fresh = video.publishedAtMs?.takeIf { it <= now }?.let { exp(-(now - it) / (14.0 * 86400000)) } ?: 0.0
        val repetition = seen[video.id]?.let { 1.2 * exp(-it / 100.0) } ?: 0.0
        val novelty = ((video.id.hashCode().toLong() xor (rotation.toLong() * 0x9e3779b9L)) and 0xffff) / 65535.0
        video.id to (affinity * 3.0 + channel * 0.8 + musicArtist * 2.5 - (if (alternateVersion) 0.8 else 0.0) + (if (followsVideo(video, profile)) 1.0 else 0.0) +
            0.3 / (1 + index / 12.0) + fresh * 0.12 + novelty * 0.04 - repetition)
    }.toMap()
    val remaining = pool.sortedByDescending { scores.getValue(it.id) }.toMutableList()
    val result = ArrayList<VideoItem>(pool.size)
    val creatorCounts = hashMapOf<String, Int>()
    while (remaining.isNotEmpty() && result.size < 80) {
        var eligible = remaining.indices.filter { (creatorCounts[creator(remaining[it])] ?: 0) < maxPerCreator }
        if (maxPerCreator != Int.MAX_VALUE && result.isNotEmpty()) {
            val otherCreators = eligible.filter { creator(remaining[it]) != creator(result.last()) }
            if (otherCreators.isNotEmpty()) eligible = otherCreators
        }
        if (eligible.isEmpty()) break
        val last = result.takeLast(5)
        val recentCreators = result.takeLast(2).map(::creator).toSet()
        val next = eligible.maxByOrNull { index ->
            val candidate = remaining[index]
            val words = tokens.getValue(candidate.id)
            val overlap = last.maxOfOrNull { previous ->
                val other = tokens.getValue(previous.id)
                val common = words.count(other::contains)
                common.toDouble() / (words.size + other.size - common).coerceAtLeast(1)
            } ?: 0.0
            val sameCreator = creator(candidate) in recentCreators
            val explore = result.size % 5 == 4 && candidate.id !in seen && creator(candidate) !in creatorInterest
            scores.getValue(candidate.id) - overlap * 0.45 - (if (sameCreator) 0.65 else 0.0) + (if (explore) 0.18 else 0.0)
        } ?: 0
        val chosen = remaining.removeAt(next)
        result += chosen
        creatorCounts[creator(chosen)] = (creatorCounts[creator(chosen)] ?: 0) + 1
    }
    return if (maxPerCreator == Int.MAX_VALUE) result + remaining else result
}
