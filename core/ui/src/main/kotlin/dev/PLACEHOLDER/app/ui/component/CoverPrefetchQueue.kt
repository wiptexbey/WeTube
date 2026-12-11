package dev.PLACEHOLDER.app.ui.component

import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.nextVideoCoverWindow
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

/** Keep overlapping requests alive as the three-card window advances. */
internal suspend fun prefetchCoverWindows(
    windows: Flow<Pair<List<VideoItem>, List<String>>>,
    load: suspend (VideoItem) -> Unit,
) = supervisorScope {
    val pending = mutableMapOf<String, Job>()
    windows.collect { (items, keys) ->
        val visible = keys.map { it.substringAfterLast(':') }.toSet()
        val firstPair = if (visible.none { key -> items.any { it.id == key } }) items.take(2) else emptyList()
        val next = (firstPair + nextVideoCoverWindow(items, keys)).distinctBy { it.id }
        val keep = keys.toSet() + keys.map { it.substringAfterLast(':') } + next.map { it.id }
        pending.keys.filterNot { it in keep }.forEach { pending.remove(it)?.cancel() }
        next.forEach { video ->
            if (video.id !in pending) pending[video.id] = launch { load(video) }
        }
    }
}
