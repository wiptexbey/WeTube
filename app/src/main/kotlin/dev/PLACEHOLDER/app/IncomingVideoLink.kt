package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.innertube.VideoAddress

internal fun incomingVideoLink(viewUrl: String?, text: String?): String? {
    // A VIEW intent must be the link itself, not text containing an unrelated URL.
    if (viewUrl != null) return viewUrl.takeIf { it.length <= 10_000 }?.let(VideoAddress::playbackLink)
    val input = text?.take(10_000) ?: return null
    return VideoAddress.playbackLink(input) ?: Regex("https?://[^\\s<>]+")
        .findAll(input).mapNotNull { VideoAddress.playbackLink(it.value.trimEnd('.', ',', ')', ']')) }.firstOrNull()
}
