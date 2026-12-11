package dev.PLACEHOLDER.app.navigation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import dev.PLACEHOLDER.app.innertube.VideoAddress
import java.net.URI

internal fun descriptionTarget(url: String): String? = runCatching {
    if (url.isBlank()) return null
    var resolved = URI("https://www.youtube.com/").resolve(url.trim().replace("&amp;", "&"))
    repeat(3) {
        if (resolved.scheme?.lowercase() !in setOf("https", "http") || resolved.host.isNullOrBlank() || resolved.userInfo != null) return null
        if (resolved.host.lowercase() !in setOf("youtube.com", "www.youtube.com", "m.youtube.com") || resolved.path != "/redirect") return resolved.toString()
        val targets = resolved.rawQuery.orEmpty().split('&').map { it.split('=', limit = 2) }
            .filter { it.size == 2 && it[0] in setOf("q", "url") }.map { java.net.URLDecoder.decode(it[1], "UTF-8") }
        resolved = URI(targets.singleOrNull() ?: return null)
    }
    null
}.getOrNull()

internal fun descriptionTimestamp(text: String): Long? {
    val parts = text.split(':').map { it.toLongOrNull() ?: return null }
    if (parts.size !in 2..3 || parts.drop(1).any { it !in 0..59 } || parts.first() !in 0..999) return null
    return parts.fold(0L) { total, value -> total * 60 + value }
}

internal fun descriptionLinks(text: String, color: Color, videoId: String? = null, open: (String) -> Unit): AnnotatedString {
    val styles = TextLinkStyles(style = SpanStyle(color = color, textDecoration = TextDecoration.None),
        pressedStyle = SpanStyle(color = color.copy(alpha = 0.65f), textDecoration = TextDecoration.None))
    val html = text.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
    val formatted = if (Regex("<\\s*/?(?:a|br|p|b|strong|i|em|u|s|strike|ul|li|div|span|font)\\b[^>]*>", RegexOption.IGNORE_CASE).containsMatchIn(html)) {
        AnnotatedString.fromHtml(html, linkStyles = styles, linkInteractionListener = { link ->
            (link as? LinkAnnotation.Url)?.url?.let(::descriptionTarget)?.let(open)
        })
    } else AnnotatedString(text)
    return buildAnnotatedString {
        append(formatted)
        val linkedRanges = formatted.getLinkAnnotations(0, formatted.length).map { it.start until it.end }.toMutableList()
        fun link(start: Int, end: Int, url: String) {
            if (linkedRanges.none { start <= it.last && end > it.first }) {
                addLink(LinkAnnotation.Url(url, styles, linkInteractionListener = { open(url) }), start, end)
                linkedRanges += start until end
            }
        }
        Regex("https?://[^\\s<>]+").findAll(formatted.text).forEach { match ->
            val url = match.value.trimEnd('.', ',', ')', ']', ';', '!')
            link(match.range.first, match.range.first + url.length, url)
        }
        if (videoId != null) Regex("\\b(?:[0-9]{1,2}:)?[0-9]{1,3}:[0-9]{2}\\b").findAll(formatted.text).forEach { match ->
            descriptionTimestamp(match.value)?.let { seconds ->
                link(match.range.first, match.range.last + 1, VideoAddress.atTime(videoId, seconds))
            }
        }
    }
}

internal fun commentSeekPosition(url: String, videoId: String?): Long? {
    if (videoId == null) return null
    val target = descriptionTarget(url) ?: return null
    if (VideoAddress.id(target) != videoId) return null
    return VideoAddress.startMillis(target)
}
