package dev.PLACEHOLDER.app.media

import androidx.media3.common.PlaybackException
import dev.PLACEHOLDER.app.model.VideoQuality

internal fun releasedPlaybackQuality(value: VideoQuality): VideoQuality =
    if (value.maxHeight > 1080) VideoQuality.P1080 else value

internal fun startupPlaybackQuality(device: VideoQuality): VideoQuality =
    if (device == VideoQuality.AUTO) VideoQuality.P720 else releasedPlaybackQuality(device)

internal fun directAutomaticQuality(plan: dev.PLACEHOLDER.app.model.PlaybackPlan, ceiling: VideoQuality, bandwidth: Long?): VideoQuality {
    val budget = (bandwidth?.takeIf { it > 0 } ?: 2_000_000L) * 0.65
    val height = plan.videoTracks.filter { it.qualityHeight <= minOf(ceiling.maxHeight, 1080) &&
        (if (it.bitrate > 0) it.bitrate <= budget else it.qualityHeight <= 720) }
        .maxOfOrNull { it.qualityHeight } ?: 144
    return VideoQuality.entries.filter { it != VideoQuality.AUTO && it.maxHeight <= height }
        .maxByOrNull { it.maxHeight } ?: VideoQuality.P144
}

internal fun playbackRetryDelay(code: Int, http: Int?, attempts: Int, handover: Boolean = false): Long? {
    val transient = code == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
        code == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT || http == 408 || http == 429 || (http != null && http in 500..599)
    if (!transient || attempts !in 0..1) return null
    val switching = code == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED || code == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
    return if (switching && handover) if (attempts == 0) 3_000L else 1_500L else 800L shl attempts
}

internal fun playbackFailureMessage(error: PlaybackException): String = when (error.errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Ağ bağlantısı kesildi. Bağlantını kontrol edip yeniden dene."
    PlaybackException.ERROR_CODE_DECODING_FAILED, PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> "Bu kalite cihazda oynatılamadı. Yeniden deneyebilir veya farklı bir video açabilirsin."
    else -> "Video bağlantısı tamamlanamadı. Yeniden deneyebilirsin."
}
