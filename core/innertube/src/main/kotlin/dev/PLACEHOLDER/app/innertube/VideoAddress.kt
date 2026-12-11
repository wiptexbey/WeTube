package dev.PLACEHOLDER.app.innertube

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object VideoAddress {
    private val videoId = Regex("[A-Za-z0-9_-]{11}")
    private val timeParts = Regex("(?:(\\d{1,9})h)?(?:(\\d{1,9})m)?(?:(\\d{1,9})s)?")
    private val hosts =
        setOf("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com")

    fun canonical(id: String): String {
        require(videoId.matches(id))
        return "https://www.youtube.com/watch?v=$id"
    }

    fun normalize(input: String): String? = id(input)?.let(::canonical)

    fun atTime(id: String, seconds: Long): String = "${canonical(id)}&t=${seconds.coerceAtLeast(0)}"

    fun playbackLink(input: String): String? {
        val id = id(input) ?: return null
        return startMillis(input)?.let { atTime(id, it / 1_000) } ?: canonical(id)
    }

    fun startMillis(input: String): Long? = runCatching {
        if (id(input) == null) return null
        val uri = addressUri(input.trim())
        val time = sequenceOf(uri.rawQuery, uri.rawFragment).filterNotNull()
            .flatMap { it.split('&').asSequence() }.map { it.split('=', limit = 2) }
            .filter { it.size == 2 && decode(it[0]) in setOf("t", "start") }
            .map { decode(it[1]) }.toList().singleOrNull() ?: return null
        val seconds = if (time.all(Char::isDigit)) time.toLongOrNull() else {
            val match = timeParts.matchEntire(time) ?: return null
            val (hours, minutes, remainder) = match.destructured
            (hours.toLongOrNull() ?: 0) * 3_600 + (minutes.toLongOrNull() ?: 0) * 60 +
                (remainder.toLongOrNull() ?: 0)
        }
        seconds?.takeIf { it in 0..Long.MAX_VALUE / 1_000 }?.times(1_000)
    }.getOrNull()

    fun id(input: String): String? = runCatching {
        val value = input.trim()
        if (videoId.matches(value)) return value
        val uri = addressUri(value)
        if (uri.scheme !in setOf("https", "http") || uri.userInfo != null ||
            uri.port !in setOf(-1, 443, 80)
        ) {
            return null
        }
        val host = uri.host?.lowercase() ?: return null
        val parts = uri.path.orEmpty().split('/').filter(String::isNotEmpty)
        val candidate = when {
            host == "youtu.be" && parts.size == 1 -> parts[0]

            host !in hosts -> return null

            parts.size == 2 && parts[0] in setOf("shorts", "live", "embed") -> parts[1]

            uri.path == "/watch" -> {
                val ids = uri.rawQuery.orEmpty().split('&').map { it.split('=', limit = 2) }
                    .filter { it.size == 2 && decode(it[0]) == "v" }.map { decode(it[1]) }
                ids.singleOrNull()
            }

            else -> null
        }
        candidate?.takeIf(videoId::matches)
    }.getOrNull()

    fun looksLikeLink(input: String): Boolean =
        input.contains("://") || input.startsWith("www.") || input.startsWith("youtu.be/")

    private fun decode(value: String) = URLDecoder.decode(value, StandardCharsets.UTF_8.name())

    private fun addressUri(value: String) = URI(
        if (value.startsWith("www.") || value.startsWith("youtu.be/")) "https://$value" else value,
    )
}
