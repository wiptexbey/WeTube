package dev.PLACEHOLDER.app.data.repository

import android.content.Context
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class CategoryVerifier(private val context: Context, private val browse: BrowseRepository, private val privateMode: () -> Boolean) {
    suspend fun verify(videos: List<VideoItem>, category: String): List<VideoItem> = coroutineScope {
        if (category == "Müzik") return@coroutineScope videos.filter { it.isSong && it.isMusic && !it.isLive && !it.isShort }
        if (category == "Rulet") return@coroutineScope videos.filterNot { video ->
            video.isLive || video.isShort || video.isSong || video.isMusic || video.contentCategoryId == 10 ||
                cachedCategoryMetadata(context, video.id) == 10 || video.channel.endsWith(" - Topic", true) || video.channel.endsWith("VEVO", true)
        }
        var failures = 0
        val result = videos.map { video -> async {
            if (category == "Canlı") return@async video.takeIf { it.isLive }
            if (category == "Rulet" && (video.isLive || video.isShort || musicSeed(video))) return@async null
            try {
                val id = video.contentCategoryId ?: if (video.isMusic) 10 else metadata(video)
                if (category == "Rulet") video.copy(contentCategoryId = id).takeIf { id != 10 }
                else if (id != if (category == "Müzik") 10 else 20) null
                else video.copy(contentCategoryId = id, isMusic = id == 10, topicKey = if (id == 20) gameTopic(video) else video.channel.trim().lowercase())
            } catch (_: TimeoutCancellationException) { synchronized(this@CategoryVerifier) { failures++ }; null }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) {
                val reason = (error as? dev.PLACEHOLDER.app.extractor.ExtractionFailure)?.reason
                val restricted = reason in setOf(dev.PLACEHOLDER.app.extractor.ExtractionFailure.Reason.AGE_RESTRICTED,
                    dev.PLACEHOLDER.app.extractor.ExtractionFailure.Reason.PRIVATE, dev.PLACEHOLDER.app.extractor.ExtractionFailure.Reason.REGION_RESTRICTED,
                    dev.PLACEHOLDER.app.extractor.ExtractionFailure.Reason.PAID, dev.PLACEHOLDER.app.extractor.ExtractionFailure.Reason.UNAVAILABLE,
                    dev.PLACEHOLDER.app.extractor.ExtractionFailure.Reason.UNSUPPORTED)
                if (!restricted) synchronized(this@CategoryVerifier) { failures++ }
                null
            }
        } }.awaitAll().filterNotNull()
        if (videos.isNotEmpty() && failures == videos.size) throw java.io.IOException("Category information unavailable")
        result
    }
    private suspend fun metadata(video: VideoItem): Int = withContext(Dispatchers.IO) {
        cachedCategoryMetadata(context, video.id)?.let { return@withContext it }
        val category = browse.contentCategory(video.url)
        if (!privateMode()) storeCategoryMetadata(context, video.id, category)
        category
    }
}

internal fun gameTopic(video: VideoItem): String? {
    if (video.isMusic) return null
    video.topicKey?.let { return it }
    val words = recommendationWords(video.title)
    return listOf("minecraft", "factorio", "silksong", "civilization", "cyberpunk", "valorant", "fortnite", "roblox", "pubg", "gta", "fifa", "cs2", "dota", "zelda", "pokemon", "terraria", "forza", "warcraft", "overwatch", "elden", "sims").firstOrNull { it in words }
}
