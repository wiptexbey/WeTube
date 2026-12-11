package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.PlaybackPlan

internal class RecentPlaybackPlans(private val now: () -> Long = { System.nanoTime() / 1_000_000 }) {
    private val pending = mutableMapOf<String, kotlinx.coroutines.CompletableDeferred<PlaybackPlan>>()
    suspend fun getOrResolve(url: String, fetch: suspend () -> PlaybackPlan): PlaybackPlan {
        get(url)?.let { return it }
        var owner = false
        val request = synchronized(this) {
            get(url)?.let { return it }
            pending[url] ?: kotlinx.coroutines.CompletableDeferred<PlaybackPlan>().also { pending[url] = it; owner = true }
        }
        if (!owner) return request.await()
        try {
            val result = fetch()
            put(url, result)
            request.complete(result)
            return result
        } catch (error: Throwable) {
            request.completeExceptionally(error)
            throw error
        } finally { synchronized(this) { pending.remove(url) } }
    }
    private val entries = LinkedHashMap<String, Pair<Long, PlaybackPlan>>(8, 0.75f, true)
    @Synchronized fun get(url: String): PlaybackPlan? {
        val entry = entries[url] ?: return null
        if (now() - entry.first >= 60_000) { entries.remove(url); return null }
        return entry.second
    }
    @Synchronized fun put(url: String, plan: PlaybackPlan) {
        if (plan.isLive) return
        entries[url] = now() to plan
        while (entries.size > 8) entries.remove(entries.keys.first())
    }
}
