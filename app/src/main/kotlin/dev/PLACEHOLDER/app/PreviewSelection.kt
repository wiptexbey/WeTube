package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.*

internal fun previewSelection(plan: PlaybackPlan): SelectedStream {
    val combined = plan.videoTracks.filter { !it.videoOnly && it.url.startsWith("https://") && it.qualityHeight in 1..480 }
    val fast = combined.filter { it.qualityHeight <= 360 }.maxByOrNull { it.qualityHeight }
        ?: combined.minByOrNull { it.qualityHeight }
    return fast?.let { SelectedStream(it.url, it.mimeType, height = it.qualityHeight) }
        ?: plan.select(VideoQuality.P360, preferCombined = true)
}
