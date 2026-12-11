package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr

internal fun channelTabTitle(id: String): String = tr(when (id.lowercase(java.util.Locale.ROOT)) {
    "videos" -> "channel_tab_videos"
    "shorts" -> "channel_tab_shorts"
    "livestreams", "live" -> "channel_tab_live"
    "posts", "community" -> "community_tab"
    else -> "channel_tab_videos"
})
