package dev.PLACEHOLDER.app.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal fun cachedAvatarUrls(entries: Map<String, *>, now: Long): Map<String, String> = entries.mapNotNull { (url, value) ->
    val text = value as? String ?: return@mapNotNull null
    val time = text.substringBefore('\n').toLongOrNull() ?: return@mapNotNull null
    val avatar = text.substringAfter('\n', "")
    if (now - time !in 0..604_800_000L || !url.startsWith("https://") || !avatar.startsWith("https://")) null
    else Triple(url, avatar, time)
}.sortedByDescending { it.third }.take(512).associate { it.first to it.second }

@Singleton
class ChannelAvatarStore @Inject constructor(@ApplicationContext context: Context) {
    private val lock = Mutex()
    private val mutable = MutableStateFlow<Map<String, String>>(emptyMap())
    val state = mutable.asStateFlow()
    private val ready = CoroutineScope(SupervisorJob() + Dispatchers.IO).async {
        context.getSharedPreferences("channel-avatar-urls", Context.MODE_PRIVATE).also {
            mutable.value = cachedAvatarUrls(it.all, System.currentTimeMillis())
        }
    }
    suspend fun put(url: String, avatar: String) = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://") || !avatar.startsWith("https://")) return@withContext
        try { lock.withLock {
            val prefs = ready.await()
            val now = System.currentTimeMillis()
            val updated = prefs.all + (url to "$now\n$avatar")
            val retained = cachedAvatarUrls(updated, now)
            val edit = prefs.edit().putString(url, "$now\n$avatar")
            updated.keys.filterNot(retained::containsKey).forEach { edit.remove(it) }
            edit.apply()
            mutable.value = retained
        } } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { /* Optional address caching must not stop playback or channel loading. */ }
    }
}
