package dev.PLACEHOLDER.app.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.PLACEHOLDER.app.model.VideoItem
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class ShortFeedMemory @Inject constructor(@ApplicationContext private val context: Context) {
    private val lock = Mutex()
    suspend fun snapshot(): Triple<Set<String>, Set<String>, List<String>> = withContext(Dispatchers.IO) {
        lock.withLock {
            val prefs = context.getSharedPreferences("short-feed", 0)
            val now = System.currentTimeMillis()
            val failed = prefs.getString("failed", "").orEmpty().split(',').mapNotNull {
                val id = it.substringBefore(':'); val time = it.substringAfter(':', "").toLongOrNull()
                id.takeIf { time != null && now - time in 0..21_600_000 }
            }.toSet()
            Triple(prefs.getString("seen", "").orEmpty().split(',').filter(String::isNotBlank).toSet(),
                failed, prefs.getString("creators", "").orEmpty().split('|').filter(String::isNotBlank))
        }
    }
    suspend fun record(video: VideoItem, failed: Boolean = false) = withContext(Dispatchers.IO) {
        lock.withLock {
            val prefs = context.getSharedPreferences("short-feed", 0)
            if (failed) {
                val rows = prefs.getString("failed", "").orEmpty().split(',').filter { it.isNotBlank() && it.substringBefore(':') != video.id }
                prefs.edit().putString("failed", (listOf("${video.id}:${System.currentTimeMillis()}") + rows).take(64).joinToString(",")).apply()
            } else {
                val seen = prefs.getString("seen", "").orEmpty().split(',').filter(String::isNotBlank)
                val creators = prefs.getString("creators", "").orEmpty().split('|').filter(String::isNotBlank)
                prefs.edit().putString("seen", (listOf(video.id) + seen).distinct().take(400).joinToString(","))
                    .putString("creators", (listOf(video.channel.trim().lowercase().replace('|', ' ').take(160)) + creators).take(40).joinToString("|")).apply()
            }
        }
    }
}

private val shortInterestWords = Regex("""\p{L}{4,}""")

fun rankShortFeed(candidates: List<VideoItem>, history: List<VideoItem>, seen: Set<String>, failed: Set<String>,
    creators: List<String>, existing: List<VideoItem>): List<VideoItem> {
    val excluded = seen + failed + history.map { it.id } + existing.map { it.id }
    val counts = (creators.take(20) + existing.takeLast(12).map { it.channel.trim().lowercase() }).groupingBy { it }.eachCount()
    val words = history.take(30).flatMap { shortInterestWords.findAll(it.title.lowercase()).map { match -> match.value }.toList() }.toSet()
    val groups = candidates.distinctBy { it.id }.filter { it.isShort && !it.isLive && it.id !in excluded }
        .groupBy { it.channel.trim().lowercase() }.entries.sortedBy { counts[it.key] ?: 0 }
    val remaining = groups.associate { it.key to it.value.sortedByDescending { video ->
        words.count { it in video.title.lowercase() }.coerceAtMost(4)
    }.take(2).toMutableList() }.toMutableMap()
    val result = mutableListOf<VideoItem>()
    var last = existing.lastOrNull()?.channel?.trim()?.lowercase() ?: creators.firstOrNull()
    while (remaining.isNotEmpty()) {
        val choices = remaining.keys.filter { it != last }.ifEmpty { remaining.keys.toList() }
        val creator = if (result.isEmpty()) choices.minBy { counts[it] ?: 0 }
        else choices.maxWith(compareBy<String> { remaining.getValue(it).size }.thenByDescending { counts[it] ?: 0 })
        val items = remaining.getValue(creator)
        result += items.removeAt(0)
        if (items.isEmpty()) remaining.remove(creator)
        last = creator
    }
    return result
}
