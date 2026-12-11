package dev.PLACEHOLDER.app.navigation

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.*
import kotlin.math.abs

internal data class PlaylistDragSlot(val key: String, val offset: Int, val size: Int)

internal fun playlistDragTarget(slots: List<PlaylistDragSlot>, center: Float): String? =
    slots.minByOrNull { abs(it.offset + it.size / 2f - center) }?.key

internal fun playlistEdgeSpeed(center: Float, start: Int, end: Int, edge: Float, maximum: Float): Float = when {
    edge <= 0 || end <= start -> 0f
    center < start + edge -> -maximum * ((start + edge - center) / edge).coerceIn(0f, 1f)
    center > end - edge -> maximum * ((center - end + edge) / edge).coerceIn(0f, 1f)
    else -> 0f
}

@Stable
internal class PlaylistDragState(private val list: LazyListState,
    private val ids: (String) -> List<String>, private val change: (String, List<String>) -> Unit,
    private val save: (String, List<String>) -> Unit) {
    var key by mutableStateOf<String?>(null)
        private set
    private var scope: String? = null
    private var prefix = ""
    private var initialOffset = 0f
    private var height = 0
    private var distance by mutableFloatStateOf(0f)
    private var previousTarget: String? = null

    val translation: Float get() = initialOffset + distance -
        (list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }?.offset ?: initialOffset.toInt())

    fun start(itemKey: String, owner: String) {
        val item = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey } ?: return
        scope = owner
        prefix = itemKey.substringBefore(':') + ":"
        initialOffset = item.offset.toFloat(); height = item.size; distance = 0f; previousTarget = null
        key = itemKey
    }
    fun drag(amount: Float) { if (key != null) { distance += amount; reorder() } }
    private fun reorder() {
        val active = key ?: return
        val owner = scope ?: return
        val target = playlistDragTarget(list.layoutInfo.visibleItemsInfo.filter { it.key.toString().startsWith(prefix) }
            .map { PlaylistDragSlot(it.key.toString(), it.offset, it.size) }, initialOffset + distance + height / 2f) ?: return
        if (target == active) { previousTarget = null; return }
        if (target == previousTarget) return
        val current = ids(owner)
        val from = current.indexOf(active.removePrefix(prefix))
        val to = current.indexOf(target.removePrefix(prefix))
        if (from < 0 || to < 0 || from == to) return
        val moved = current.toMutableList().apply { add(to, removeAt(from)) }
        previousTarget = target
        // Keep the viewport fixed when the first visible key changes during a reorder.
        list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        change(owner, moved)
    }
    fun finish() {
        if (key != null) scope?.let { save(it, ids(it)) }
        key = null; scope = null; distance = 0f; previousTarget = null
    }
    suspend fun autoScroll(edge: Float, maximumSpeed: Float) {
        var previous = withFrameNanos { it }
        while (key != null) {
            val now = withFrameNanos { it }
            val seconds = ((now - previous) / 1_000_000_000f).coerceIn(0f, 0.05f)
            previous = now
            val layout = list.layoutInfo
            val speed = playlistEdgeSpeed(initialOffset + distance + height / 2f,
                layout.viewportStartOffset, layout.viewportEndOffset, edge, maximumSpeed)
            if (speed != 0f) { list.scrollBy(speed * seconds); reorder() }
        }
    }
}
