package dev.PLACEHOLDER.app.model

import java.net.URI

val VideoItem.recommendationVideoKey: String get() = "video:$id"

val VideoItem.recommendationChannelKey: String?
    get() {
        val address = channelUrl?.let { runCatching { URI(it) }.getOrNull() } ?: return null
        if (address.host?.lowercase() !in setOf("www.youtube.com", "m.youtube.com", "youtube.com")) return null
        val parts = address.path.orEmpty().trim('/').split('/')
        val prefix = parts.first()
        val path = when {
            prefix.startsWith('@') && prefix.length > 1 -> prefix.lowercase()
            prefix in setOf("channel", "user", "c") && !parts.getOrNull(1).isNullOrBlank() ->
                "$prefix/${parts[1]}"
            else -> return null
        }
        return "channel:$path"
    }

fun List<VideoItem>.visibleRecommendations(hidden: Set<String>): List<VideoItem> =
    if (hidden.isEmpty()) this else {
        val hasHiddenChannels = hidden.any { it.startsWith("channel:") }
        filterNot { video ->
            video.recommendationVideoKey in hidden ||
                (hasHiddenChannels && video.recommendationChannelKey?.let(hidden::contains) == true)
        }
    }
