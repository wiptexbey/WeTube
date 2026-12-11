package dev.PLACEHOLDER.app.media

import android.app.ActivityManager
import android.content.Context
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import dev.PLACEHOLDER.app.model.VideoQuality
import dev.PLACEHOLDER.app.model.VideoTrack

internal class DevicePlaybackProfile(val automaticQuality: VideoQuality,
    private val hardware: Map<String, List<MediaCodecInfo.VideoCapabilities>>) {
    fun supports(track: VideoTrack): Boolean {
        if (track.qualityHeight <= 720) return true
        val mime = sampleMime(track.codecs) ?: return false
        val width = track.width.takeIf { it > 0 } ?: track.height * 16 / 9
        return hardware[mime].orEmpty().any { capability -> runCatching {
            val fps = track.frameRate.takeIf { it > 0 }?.toDouble() ?: 30.0
            capability.areSizeAndRateSupported(width, track.height, fps) || capability.areSizeAndRateSupported(track.height, width, fps)
        }.getOrDefault(false) }
    }
}

internal fun automaticDeviceQuality(lowRam: Boolean, shortEdge: Int, supportedHeights: Set<Int>): VideoQuality {
    if (lowRam || shortEdge < 720) return VideoQuality.P480
    return VideoQuality.entries.filter { it != VideoQuality.AUTO && it.maxHeight <= minOf(shortEdge, 1080) && it.maxHeight in supportedHeights }
        .maxByOrNull { it.maxHeight } ?: VideoQuality.P720
}

internal fun readDevicePlaybackProfile(context: Context): DevicePlaybackProfile {
    val hardware = linkedMapOf<String, MutableList<MediaCodecInfo.VideoCapabilities>>()
    runCatching {
        MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter { !it.isEncoder }.forEach { decoder ->
            val accelerated = if (Build.VERSION.SDK_INT >= 29) decoder.isHardwareAccelerated else {
                val name = decoder.name.lowercase()
                !name.startsWith("omx.google.") && !name.startsWith("c2.android.") && !name.contains(".sw")
            }
            if (accelerated) decoder.supportedTypes.filter { it in setOf("video/avc", "video/hevc", "video/av01", "video/x-vnd.on2.vp9") }.forEach { mime ->
                runCatching { decoder.getCapabilitiesForType(mime).videoCapabilities }.getOrNull()?.let {
                    hardware.getOrPut(mime) { mutableListOf() }.add(it)
                }
            }
        }
    }
    val heights = VideoQuality.entries.filter { it != VideoQuality.AUTO && it.maxHeight <= 1080 }.filter { quality ->
        hardware.values.flatten().any { capability -> runCatching {
            capability.areSizeAndRateSupported(quality.maxHeight * 16 / 9, quality.maxHeight, 30.0)
        }.getOrDefault(false) }
    }.map { it.maxHeight }.toSet()
    val display = context.resources.displayMetrics
    val lowRam = context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true
    return DevicePlaybackProfile(automaticDeviceQuality(lowRam, minOf(display.widthPixels, display.heightPixels), heights), hardware)
}

private fun sampleMime(codec: String?): String? = when {
    codec?.startsWith("avc", true) == true -> "video/avc"
    codec?.startsWith("av01", true) == true -> "video/av01"
    codec?.startsWith("vp9", true) == true || codec?.startsWith("vp09", true) == true -> "video/x-vnd.on2.vp9"
    codec?.startsWith("hvc1", true) == true || codec?.startsWith("hev1", true) == true -> "video/hevc"
    else -> null
}
