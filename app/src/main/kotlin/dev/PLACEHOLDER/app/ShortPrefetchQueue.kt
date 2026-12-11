package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

internal fun shortPrefetchWindow(videos: List<VideoItem>, position: Int): List<VideoItem> =
    if (position !in videos.indices) emptyList() else videos.asSequence().drop(position).distinctBy { it.id }.take(4).toList()

internal class ShortPrefetchQueue(
    private val scope: CoroutineScope,
    private val now: () -> Long,
    private val resolve: suspend (VideoItem) -> PlaybackPlan,
    private val prepare: suspend (PlaybackPlan, Boolean) -> Unit,
    private val awaitReady: suspend () -> Unit,
    private val retain: (Set<String>) -> Unit,
) {
    private class Entry(val started: Long, val plan: Deferred<PlaybackPlan?>, var bytes: Job? = null)
    private val entries = linkedMapOf<String, Entry>()
    private val plans = RecentShortPlans(now)
    private val transfers = Semaphore(1)
    private var lastWindow = emptyList<VideoItem>()
    private var lastCurrent: String? = null
    private var lastFull = true
    private var playbackReady = true
    fun setPlaybackReady(ready: Boolean) {
        if (playbackReady == ready) return
        playbackReady = ready
        if (!ready) entries.values.forEach { it.bytes?.cancel() }
        else if (lastWindow.isNotEmpty()) update(lastWindow, lastCurrent, lastFull)
    }

    fun update(window: List<VideoItem>, currentId: String?, full: Boolean = true) {
        val items = window.distinctBy { it.id }.take(4)
        lastWindow = items
        lastCurrent = currentId
        lastFull = full
        val ids = items.mapTo(linkedSetOf()) { it.id }
        entries.keys.filter { it !in ids }.forEach(::invalidate)
        plans.retain(ids)
        retain(ids)
        currentId?.let { entries[it]?.bytes?.cancel() }
        for (video in items) {
            if (video.id == currentId) continue
            var entry = entries[video.id]
            if (entry == null || !isShortPlanFresh(entry.started, now()) || entry.plan.isCancelled) {
                invalidate(video.id)
                // Playback can start this lazy task directly, without waiting for the old video.
                val plan = scope.async(start = CoroutineStart.LAZY) {
                    try { plans[video.id] ?: resolve(video).also { plans.put(video.id, it) } }
                    catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: Exception) { null }
                }
                entry = Entry(now(), plan)
                entries[video.id] = entry
            }
            val pending = entry
            if (playbackReady && (pending.bytes == null || pending.bytes?.isCancelled == true)) pending.bytes = scope.launch {
                try {
                    awaitReady()
                    pending.plan.start()
                    transfers.withPermit {
                        val plan = pending.plan.await() ?: return@withPermit
                        awaitReady()
                        prepare(plan, full)
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { /* Playback still falls back to the network. */ }
            }
        }
    }
    fun forPlayback(id: String): Deferred<PlaybackPlan?>? {
        val entry = entries.remove(id) ?: return null
        entry.bytes?.cancel()
        if (!isShortPlanFresh(entry.started, now())) { entry.plan.cancel(); plans.remove(id); return null }
        return entry.plan
    }
    fun cached(id: String) = plans[id]
    fun remember(plan: PlaybackPlan) = plans.put(plan.video.id, plan)
    fun invalidate(id: String) {
        entries.remove(id)?.let { it.bytes?.cancel(); it.plan.cancel() }
        plans.remove(id)
    }
    fun cancel() {
        lastWindow = emptyList()
        entries.values.forEach { it.bytes?.cancel(); it.plan.cancel() }
        entries.clear()
    }
}
