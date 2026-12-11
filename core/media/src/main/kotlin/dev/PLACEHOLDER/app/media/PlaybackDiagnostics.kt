package dev.PLACEHOLDER.app.media

data class PlaybackDiagnostics(
    val width: Int,
    val height: Int,
    val frameRate: Float?,
    val videoCodec: String?,
    val audioCodec: String?,
    val renderedFrames: Int?,
    val droppedFrames: Int?,
    val bandwidthBps: Long?,
    val bufferedMs: Long,
    val firstFrameMs: Long?,
)
