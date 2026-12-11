package dev.PLACEHOLDER.app.media

import kotlinx.serialization.json.*

internal data class TimedCaption(val startMs: Long, val endMs: Long, val text: String)

/** Keep source word times; replace the previous phrase instead of replaying roll-up context. */
internal fun json3Captions(source: String, wordUpdates: Boolean = true): List<TimedCaption> {
    require(source.length <= 2 * 1024 * 1024) { "Subtitle too large" }
    val events = Json.parseToJsonElement(source).jsonObject["events"]?.jsonArray.orEmpty()
    require(events.size <= 50_000)
    fun JsonObject.number(key: String) = (this[key] as? JsonPrimitive)?.longOrNull
    val phrases = events.mapNotNull { element ->
        val event = element as? JsonObject ?: return@mapNotNull null
        val start = event.number("tStartMs") ?: return@mapNotNull null
        val duration = event.number("dDurationMs") ?: return@mapNotNull null
        val segments = event["segs"] as? JsonArray ?: return@mapNotNull null
        if (start !in 0..604_800_000L || duration !in 1..604_800_000L || segments.size > 10_000) return@mapNotNull null
        val words = segments.mapNotNull { segment ->
            val word = segment as? JsonObject ?: return@mapNotNull null
            val text = (word["utf8"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
            val offset = word.number("tOffsetMs") ?: 0L
            if (offset !in 0 until duration) null else offset to text
        }.sortedBy { it.first }
        if (words.none { it.second.isNotBlank() }) null else Triple(start, start + duration, words)
    }.sortedBy { it.first }
    return buildList {
        for ((index, phrase) in phrases.withIndex()) {
            val (start, declaredEnd, words) = phrase
            val end = minOf(declaredEnd, phrases.getOrNull(index + 1)?.first ?: declaredEnd)
            if (!wordUpdates) {
                val text = words.joinToString("") { it.second }.trim()
                val at = start + words.first().first
                if (end > at) add(TimedCaption(at, end, text))
                continue
            }
            val text = StringBuilder()
            val groups = words.groupBy { it.first }.entries.toList()
            for ((wordIndex, group) in groups.withIndex()) {
                val at = start + group.key
                val until = minOf(end, start + (groups.getOrNull(wordIndex + 1)?.key ?: (end - start)))
                // Bound each on-screen phrase without guessing new timestamps.
                if (text.length >= 100) text.clear()
                group.value.forEach { text.append(it.second) }
                val visible = text.toString().trim()
                if (until > at && visible.isNotBlank()) add(TimedCaption(at, until, visible))
            }
        }
    }
}
