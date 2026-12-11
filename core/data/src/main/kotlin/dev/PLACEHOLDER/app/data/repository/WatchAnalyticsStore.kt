package dev.PLACEHOLDER.app.data.repository

import androidx.room.withTransaction
import dev.PLACEHOLDER.app.database.LibraryDatabase
import dev.PLACEHOLDER.app.database.LibrarySetting
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.videoCreatorKey
import dev.PLACEHOLDER.app.model.isMusicRecommendation
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class WatchChannelStats(val key: String, val name: String, val avatar: String? = null, val millis: Long = 0, val url: String? = null)
@Serializable
data class WatchAnalytics(val channels: List<WatchChannelStats> = emptyList(), val categories: Map<Int, Long> = emptyMap(),
    val sampledVideos: List<String> = emptyList(),
    val recordedVideoCount: Long = sampledVideos.size.toLong(),
    val earlierChannels: List<WatchChannelStats> = emptyList(),
    val earlierCategories: Map<Int, Long> = emptyMap(),
    val installedAtMs: Long = 0,
)

fun addWatchSample(previous: WatchAnalytics, video: VideoItem, millis: Long, firstVisit: Boolean = video.id !in previous.sampledVideos): WatchAnalytics {
    if (millis <= 0) return previous
    val key = videoCreatorKey(video)
    val old = previous.channels.firstOrNull { it.key == key }
    val channel = WatchChannelStats(key, video.channel, video.channelAvatarUrl ?: old?.avatar, (old?.millis ?: 0) + millis, video.channelUrl ?: old?.url)
    val category = video.contentCategoryId ?: if (video.isMusicRecommendation()) 10 else 0
    return previous.copy(channels = (previous.channels.filterNot { it.key == key } + channel).sortedByDescending { it.millis },
        categories = previous.categories + (category to ((previous.categories[category] ?: 0) + millis)),
        sampledVideos = (listOf(video.id) + previous.sampledVideos).distinct().take(1000),
        recordedVideoCount = previous.recordedVideoCount + if (firstVisit) 1 else 0)
}

internal fun earlierWatchSamples(history: List<VideoItem>, progress: Map<String, Long>, measuredIds: Set<String>): List<Pair<VideoItem, Long>> =
    history.distinctBy { it.id }.filterNot { it.id in measuredIds }.mapNotNull { video ->
        val millis = minOf(progress[video.id] ?: 0, if (video.durationSeconds > 0) video.durationSeconds * 1000 else Long.MAX_VALUE)
        if (millis > 0) video to millis else null
    }

fun lifetimeWatchAnalytics(measured: WatchAnalytics): WatchAnalytics {
    val channels = (measured.channels + measured.earlierChannels).groupBy { it.key }.values.map { entries ->
        entries.first().copy(millis = entries.sumOf { it.millis }, avatar = entries.firstNotNullOfOrNull { it.avatar }, url = entries.firstNotNullOfOrNull { it.url })
    }.sortedByDescending { it.millis }
    val categories = (measured.categories.keys + measured.earlierCategories.keys).associateWith {
        (measured.categories[it] ?: 0) + (measured.earlierCategories[it] ?: 0)
    }
    return measured.copy(channels = channels, categories = categories)
}

@Singleton
class WatchAnalyticsStore @Inject constructor(@ApplicationContext context: Context, private val database: LibraryDatabase) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val mutable = MutableStateFlow(WatchAnalytics())
    val state = mutable.asStateFlow()
    private val json = Json { ignoreUnknownKeys = true }
    private val summaryKey = "watch_analytics:summary"
    private val ready = scope.async {
        val dao = database.library()
        val restored = database.withTransaction {
            val stored = dao.setting(summaryKey)
            if (stored != null) return@withTransaction json.decodeFromString<WatchAnalytics>(stored)
            val legacy = runCatching {
                json.decodeFromString<WatchAnalytics>(context.getSharedPreferences("watch-analytics", Context.MODE_PRIVATE).getString("summary", "{}") ?: "{}")
            }.getOrDefault(WatchAnalytics())
            val installed = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime }.getOrDefault(0L)
            val history = dao.allVideos().filter { it.watchedAt >= installed && it.watchedAt > 0 }.map { it.video() }
            val samples = earlierWatchSamples(history, dao.allProgress().associate { it.videoId to it.positionMs }, legacy.sampledVideos.toSet())
            val earlier = samples.fold(WatchAnalytics()) { result, (video, millis) -> addWatchSample(result, video, millis) }
            val seen = (legacy.sampledVideos + samples.map { it.first.id }).distinct()
            // Persist identities outside the bounded RAM window, so old replays never count as new videos.
            seen.forEach { dao.putSetting(LibrarySetting("watch_analytics:seen:$it", "1")) }
            legacy.copy(recordedVideoCount = maxOf(legacy.recordedVideoCount, seen.size.toLong()), earlierChannels = earlier.channels,
                earlierCategories = earlier.categories, installedAtMs = installed).also {
                dao.putSetting(LibrarySetting(summaryKey, json.encodeToString(it)))
            }
        }
        mutable.value = restored
    }
    fun record(video: VideoItem, millis: Long) {
        if (millis <= 0) return
        scope.launch {
            ready.await()
            lock.withLock {
                val updated = database.withTransaction {
                    val dao = database.library()
                    val key = "watch_analytics:seen:${video.id}"
                    val firstVisit = dao.setting(key) == null
                    val result = addWatchSample(mutable.value, video, millis, firstVisit)
                    if (firstVisit) dao.putSetting(LibrarySetting(key, "1"))
                    dao.putSetting(LibrarySetting(summaryKey, json.encodeToString(result)))
                    result
                }
                mutable.value = updated
            }
        }
    }
}
