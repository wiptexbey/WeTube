package dev.PLACEHOLDER.app.media

import dev.PLACEHOLDER.app.model.PlaybackPlan

internal data class VideoQualitySize(val maxWidth: Int, val maxHeight: Int, val minWidth: Int, val minHeight: Int)

internal fun PlaybackPlan.sizeForQuality(quality: Int, portrait: Boolean): VideoQualitySize {
    val eligible = videoTracks.filter { it.width > 0 && it.height > 0 && it.qualityHeight <= quality }
    val exact = eligible.filter { it.qualityHeight == quality }
    return VideoQualitySize(
        eligible.maxOfOrNull { it.width } ?: if (portrait) quality else Int.MAX_VALUE,
        eligible.maxOfOrNull { it.height } ?: if (portrait) Int.MAX_VALUE else quality,
        exact.minOfOrNull { it.width } ?: if (portrait) quality else 0,
        exact.minOfOrNull { it.height } ?: if (portrait) 0 else quality,
    )
}

internal fun PlaybackPlan?.qualityForDimensions(width: Int, height: Int): Int {
    if (width <= 0 || height <= 0) return 0
    return this?.videoTracks?.firstOrNull {
        (it.width == width && it.height == height) || (it.width == height && it.height == width)
    }?.qualityHeight ?: minOf(width, height)
}
