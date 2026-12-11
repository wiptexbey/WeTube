package dev.PLACEHOLDER.app.media.cache

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.PLACEHOLDER.app.model.PlaybackPlan
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

@Singleton
@UnstableApi
class ShortPlaybackCache @Inject constructor(@ApplicationContext context: Context) {
    private val settings = context.getSharedPreferences("short-cache", 0)
    private val windowLock = Any()
    private var keptVideos: Set<String>? = null
    private val videoKeys = linkedMapOf<String, Set<String>>()
    fun setWindow(ids: Set<String>) = synchronized(windowLock) {
        keptVideos = ids.toSet()
        videoKeys.keys.retainAll(ids)
    }
    internal fun pruneWindow() {
        val current = cache ?: return
        for (key in current.keys) {
            val keep = synchronized(windowLock) {
                shortCacheKeyRetained(key, keptVideos, videoKeys)
            }
            if (!keep) current.removeResource(key)
        }
    }
    val limitMb: Int get() = settings.getInt("limitMb", 64).takeIf { it in listOf(2, 4, 8, 16, 32, 64, 128) } ?: 64
    fun bytesUsed(): Long = cache?.cacheSpace ?: 0
    fun setLimitMb(value: Int) { require(value in listOf(2, 4, 8, 16, 32, 64, 128)); check(settings.edit().putInt("limitMb", value).commit()); pruneExpired() }
    fun clear() { cache?.let { current -> current.keys.toList().forEach(current::removeResource) } }

    private val upstream = OkHttpDataSource.Factory(
        OkHttpClient.Builder().connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS).build(),
    ).setUserAgent("Mozilla/5.0")

    private val cache by lazy {
        runCatching {
            SimpleCache(
                context.cacheDir.resolve("short-starts"),
                LeastRecentlyUsedCacheEvictor(128L * 1024 * 1024),
                StandaloneDatabaseProvider(context),
            )
        }.getOrNull()
    }

    internal fun playback(upstream: DataSource.Factory): DataSource.Factory = DataSource.Factory {
        cacheFactory(upstream)?.setCacheWriteDataSinkFactory(null)?.createDataSource()
            ?: upstream.createDataSource()
    }

    @OptIn(InternalCoroutinesApi::class)
    internal suspend fun prepare(plan: PlaybackPlan, language: String?, full: Boolean = false) = withContext(Dispatchers.IO) {
        val count = synchronized(windowLock) { keptVideos?.size?.coerceAtLeast(1) ?: 1 }
        val ranges = shortStartupRanges(plan, language, full, limitMb * 1024L * 1024 / count)
        val allowed = synchronized(windowLock) {
            if (keptVideos?.contains(plan.video.id) == false) false
            else { videoKeys[plan.video.id] = ranges.mapTo(linkedSetOf()) { it.first }; true }
        }
        if (!allowed) return@withContext
        pruneExpired()
        val factory = cacheFactory(upstream) ?: return@withContext
        try { coroutineScope {
            for ((url, bytes) in ranges) {
                launch {
                    currentCoroutineContext().ensureActive()
                    val spec = DataSpec.Builder().setUri(url).setLength(bytes).build()
                    val writer = CacheWriter(factory.createDataSource(), spec, null, null)
                    val cancellation = currentCoroutineContext().job
                        .invokeOnCompletion(onCancelling = true) { writer.cancel() }
                    try {
                        writer.cache()
                    } catch (_: IOException) {
                        currentCoroutineContext().ensureActive()
                    } finally {
                        cancellation.dispose()
                    }
                }
            }
        } } finally {
            pruneWindow()
            pruneExpired()
        }
    }

    internal fun pruneExpired() {
        val startupCache = cache ?: return
        val cutoff = System.currentTimeMillis() - TimeUnit.MINUTES.toMillis(30)
        synchronized(startupCache) {
            for (key in startupCache.keys) {
                for (span in startupCache.getCachedSpans(key)) {
                    if (span.lastTouchTimestamp < cutoff) startupCache.removeSpan(span)
                }
            }
            val maximum = limitMb * 1024L * 1024
            val oldest = startupCache.keys.flatMap { startupCache.getCachedSpans(it).toList() }.sortedBy { it.lastTouchTimestamp }
            for (span in oldest) {
                if (startupCache.cacheSpace <= maximum) break
                startupCache.removeSpan(span)
            }
        }
    }

    private fun cacheFactory(upstream: DataSource.Factory) = cache?.let {
        CacheDataSource.Factory().setCache(it).setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }
}

internal fun shortStartupRanges(plan: PlaybackPlan, language: String? = null, full: Boolean = false, budgetBytes: Long = 14L * 1024 * 1024): List<Pair<String, Long>> {
    if (plan.isLive) return emptyList()
    val stream = plan.selectShort(language)
    if (stream.height <= 0) return emptyList()
    return buildList {
        // shortcut: clips larger than their cache share retain a prefix; remaining bytes stream normally.
        val audioBytes = if (stream.audioUrl == null) 0L else minOf(if (full) 2L * 1024 * 1024 else 128L * 1024, budgetBytes / 7)
        val videoBytes = if (full) budgetBytes - audioBytes else minOf(768L * 1024, budgetBytes - audioBytes)
        if (videoBytes > 0) add(stream.url to videoBytes)
        stream.audioUrl?.let { if (audioBytes > 0) add(it to audioBytes) }
    }
}

internal fun shortCacheKeyRetained(key: String, kept: Set<String>?, owners: Map<String, Set<String>>): Boolean =
    kept == null || owners.any { (id, keys) -> id in kept && key in keys }
