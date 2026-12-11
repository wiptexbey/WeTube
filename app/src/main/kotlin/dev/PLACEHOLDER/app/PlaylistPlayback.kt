package dev.PLACEHOLDER.app

internal fun isCurrentPlaylist(ids: List<String>, queueIds: List<String>, currentId: String?, explicitPlaylist: Boolean): Boolean =
    explicitPlaylist && ids.isNotEmpty() && currentId in queueIds && ids.distinct().take(200) == queueIds
