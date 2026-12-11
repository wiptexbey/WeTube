package dev.PLACEHOLDER.app.model

import java.net.URI

fun videoArtworkUrl(url: String?, targetWidth: Int = 1280): String? {
    if (url == null || targetWidth < 640) return url
    val host = runCatching { URI(url).host }.getOrNull()
    if (host !in setOf("yt3.googleusercontent.com", "lh3.googleusercontent.com", "yt3.ggpht.com")) return url
    return artworkSize.replace(url) { match ->
        val width = match.groupValues[1].toIntOrNull() ?: return@replace match.value
        val height = match.groupValues[2].toIntOrNull() ?: return@replace match.value
        if (width >= targetWidth && height >= targetWidth) match.value else "=w$targetWidth-h$targetWidth"
    }
}
private val artworkSize = Regex("=w([0-9]+)-h([0-9]+)(?=-|$)")

/** Public video thumbnail variants; keep the original URL as the final fallback. */
fun videoArtworkCandidates(url: String?): List<String> {
    if (url.isNullOrBlank()) return emptyList()
    val uri = runCatching { URI(url) }.getOrNull() ?: return listOf(url)
    val videoPath = Regex("^/(vi|vi_webp)/([A-Za-z0-9_-]{11})/(?:default|mqdefault|hqdefault|hq720|sddefault|maxresdefault|[0-3])\\.(jpg|webp)$").matchEntire(uri.path.orEmpty())
    if (uri.scheme != "https" || uri.host !in setOf("i.ytimg.com", "i1.ytimg.com", "i2.ytimg.com", "i3.ytimg.com", "i4.ytimg.com", "img.youtube.com") || videoPath == null)
        return listOfNotNull(videoArtworkUrl(url), url).distinct()
    val prefix = "https://${uri.host}/${videoPath.groupValues[1]}/${videoPath.groupValues[2]}/"
    val extension = videoPath.groupValues[3]
    val highResolutionSource = uri.path.substringAfterLast('/').startsWith("hq720.") || uri.path.substringAfterLast('/').startsWith("maxresdefault.")
    val variants = if (highResolutionSource) listOf(url, "${prefix}maxresdefault.$extension", "${prefix}hq720.$extension", "${prefix}hqdefault.$extension")
        else listOf("${prefix}maxresdefault.$extension", "${prefix}hq720.$extension", url)
    return variants.distinct()
}
