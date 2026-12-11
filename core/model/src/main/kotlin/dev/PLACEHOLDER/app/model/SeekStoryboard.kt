package dev.PLACEHOLDER.app.model

import java.net.URI

data class SeekStoryboard(
    val pages: List<String>,
    val frameWidth: Int,
    val frameHeight: Int,
    val columns: Int,
    val rows: Int,
    val frameCount: Int,
    val intervalMs: Int,
) {
    val isUsable: Boolean get() = pages.size in 1..1_024 && frameCount > 0 && intervalMs > 0 &&
        frameWidth in 1..320 && frameHeight in 1..320 && columns in 1..20 && rows in 1..20 &&
        frameWidth * columns <= 1_600 && frameHeight * rows <= 1_600

    fun frameAt(positionMs: Long): SeekFrame? {
        if (!isUsable) return null
        val framesPerPage = columns * rows
        val index = (positionMs.coerceAtLeast(0) / intervalMs).coerceAtMost(frameCount.toLong() - 1).toInt()
        val url = pages.getOrNull(index / framesPerPage)?.takeIf(::isStoryboardImageUrl) ?: return null
        val tile = index % framesPerPage
        return SeekFrame(url, tile % columns * frameWidth, tile / columns * frameHeight)
    }

    fun frameCountWithin(durationMs: Long): Int {
        if (!isUsable || durationMs <= 0) return 0
        return minOf(frameCount.toLong(), pages.size.toLong() * columns * rows,
            (durationMs - 1) / intervalMs + 1).toInt()
    }
}

data class SeekFrame(val url: String, val left: Int, val top: Int)

private fun isStoryboardImageUrl(url: String): Boolean = runCatching {
    val uri = URI(url)
    uri.scheme == "https" && uri.userInfo == null && uri.port in setOf(-1, 443) &&
        uri.host?.lowercase()?.endsWith(".ytimg.com") == true
}.getOrDefault(false)
