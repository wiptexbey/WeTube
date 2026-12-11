package dev.PLACEHOLDER.app.model

import java.net.URI

fun originalThumbnailUrl(url: String?): String? {
    if (url == null) return null
    val uri = runCatching { URI(url) }.getOrNull() ?: return url
    if (uri.scheme != "https" || uri.host !in setOf("i.ytimg.com", "i1.ytimg.com", "i2.ytimg.com", "i3.ytimg.com", "i4.ytimg.com")) return url
    val path = uri.path ?: return url
    val parts = path.split('/')
    if (parts.size != 4 || parts[1] !in setOf("vi", "vi_webp") ||
        !parts[2].matches(Regex("[A-Za-z0-9_-]{11}")) ||
        parts[3] !in setOf("default.jpg", "mqdefault.jpg", "hqdefault.jpg", "sddefault.jpg", "hq720.jpg", "maxresdefault.jpg",
            "default.webp", "mqdefault.webp", "hqdefault.webp", "sddefault.webp", "hq720.webp", "maxresdefault.webp")) return url
    val extension = if (parts[1] == "vi_webp") "webp" else "jpg"
    return "https://${uri.host}/${parts[1]}/${parts[2]}/maxresdefault.$extension"
}
