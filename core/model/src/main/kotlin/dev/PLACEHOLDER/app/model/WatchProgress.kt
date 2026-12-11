package dev.PLACEHOLDER.app.model

fun videoWatchFraction(video: VideoItem, positionMs: Long?): Float {
    if (video.isLive || video.isShort || positionMs == null || positionMs <= 0 || video.durationSeconds <= 0) return 0f
    return (positionMs.toDouble() / (video.durationSeconds.toDouble() * 1000)).coerceIn(0.0, 1.0).toFloat()
}
