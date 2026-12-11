package dev.PLACEHOLDER.app.model

import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val relativePublication = Regex("""(?i)\b(ago|önce)\b""")
private val publicationClock = Regex("""[T ]\d{2}:\d{2}""")
private val publicationDay = Regex("""\d{4}-\d{2}-\d{2}""")

fun publicationLabel(video: VideoItem, detailed: Boolean = false, locale: Locale = Locale.getDefault(),
    zone: ZoneId = ZoneId.systemDefault()): String? {
    val raw = video.publishedText?.lineSequence()?.firstOrNull()?.trim().orEmpty()
    if (relativePublication.containsMatchIn(raw)) return raw.takeIf { it.length <= 35 }
    val rawHasTime = publicationDay.containsMatchIn(raw) && publicationClock.containsMatchIn(raw)
    val parsed = if (video.publishedAtMs == null && rawHasTime) {
        runCatching { ZonedDateTime.parse(raw).toInstant() }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(raw).toInstant() }.getOrNull()
            ?: runCatching { LocalDateTime.parse(raw.replaceFirst(' ', 'T')).atZone(zone).toInstant() }.getOrNull()
    } else null
    val instant = video.publishedAtMs?.let(Instant::ofEpochMilli) ?: parsed
    val timeKnown = video.publishedTimeKnown || (instant != null && rawHasTime)
    if (instant != null) {
        val format = if (detailed && timeKnown) DateTimeFormatter.ofPattern("d MMMM yyyy · HH:mm", locale)
            else DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        return format.format(instant.atZone(zone))
    }
    val day = publicationDay.find(raw)?.value
    if (day != null) return runCatching { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(LocalDate.parse(day)) }.getOrNull()
    return raw.takeIf { it.length in 1..35 }
}
