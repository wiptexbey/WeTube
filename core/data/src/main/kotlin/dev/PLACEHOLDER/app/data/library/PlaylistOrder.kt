package dev.PLACEHOLDER.app.data.library

fun orderedPlaylistIds(available: List<String>, saved: List<String>): List<String> {
    val existing = available.toHashSet()
    return (saved.filter { it in existing } + available).distinct()
}

fun movePlaylistId(available: List<String>, saved: List<String>, id: String, direction: Int): List<String> {
    val ordered = orderedPlaylistIds(available, saved).toMutableList()
    val from = ordered.indexOf(id)
    val to = from + direction
    if (from < 0 || to !in ordered.indices || direction == 0) return ordered
    ordered.add(to, ordered.removeAt(from))
    return ordered
}

internal fun promotedPlaylistIds(available: List<String>, saved: List<String>, id: String): List<String> =
    listOf(id) + orderedPlaylistIds(available, saved).filterNot { it == id }
