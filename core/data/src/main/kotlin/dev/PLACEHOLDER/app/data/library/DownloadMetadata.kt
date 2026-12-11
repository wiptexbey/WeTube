package dev.PLACEHOLDER.app.data.library

import dev.PLACEHOLDER.app.model.VideoItem

internal fun mergeDownloadMetadata(previous: VideoItem?, incoming: VideoItem): VideoItem = incoming.copy(
    channelUrl = incoming.channelUrl ?: previous?.channelUrl,
    channelAvatarUrl = incoming.channelAvatarUrl ?: previous?.channelAvatarUrl,
    thumbnailUrl = incoming.thumbnailUrl ?: previous?.thumbnailUrl,
)
