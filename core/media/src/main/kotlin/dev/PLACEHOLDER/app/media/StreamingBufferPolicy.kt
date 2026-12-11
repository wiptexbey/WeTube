package dev.PLACEHOLDER.app.media

internal data class StreamingBufferPolicy(val minMs: Int, val maxMs: Int, val bytes: Int,
    val startMs: Int = 750, val rebufferMs: Int = 3_000)

// Byte limits prevent high bitrate streams from growing RAM usage without a bound.
internal fun streamingBufferPolicy(lowRam: Boolean, memoryClassMb: Int = 384): StreamingBufferPolicy =
    if (lowRam) StreamingBufferPolicy(15_000, 30_000, 24 * 1024 * 1024)
    else StreamingBufferPolicy(30_000, 60_000, (memoryClassMb / 4).coerceIn(24, 96) * 1024 * 1024)

internal fun visiblePlaybackFailure(resolving: Boolean, recovering: Boolean, terminal: String?): String? =
    terminal.takeUnless { resolving || recovering }
