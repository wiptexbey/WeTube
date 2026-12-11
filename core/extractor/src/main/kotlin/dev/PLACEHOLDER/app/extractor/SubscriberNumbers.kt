package dev.PLACEHOLDER.app.extractor

import java.math.BigDecimal
import kotlinx.serialization.json.*

internal fun localizedSubscriberNumber(text: String, allowBare: Boolean = false): Long? {
    val normalized = text.replace('\u00a0', ' ').replace('\u202f', ' ').replace(Regex("\\p{Cf}"), "")
        .substringBefore('·').substringBefore('•').trim()
    val match = Regex("^([0-9]+(?:[.,][0-9]+)?)\\s*(Mn|Mr|bin|milyon|milyar|Mio\\.?|Mrd\\.?|mil|K|M|B)\\s*(.*)$", RegexOption.IGNORE_CASE).matchEntire(normalized) ?: return null
    val label = match.groupValues[3].trim().lowercase(java.util.Locale.ROOT).removePrefix("de ")
    if (label !in setOf("abone", "aboneler", "subscriber", "subscribers", "abonnenten", "suscriptores") && !(allowBare && label.isEmpty())) return null
    val multiplier = when (match.groupValues[2].lowercase(java.util.Locale.ROOT)) {
        "k", "bin", "mil" -> 1_000L
        "b" -> if (label.startsWith("abone") || (label.isEmpty() && java.util.Locale.getDefault().language == "tr")) 1_000L else 1_000_000_000L
        "mn", "milyon", "m", "mio", "mio." -> 1_000_000L
        "mr", "milyar", "mrd", "mrd." -> 1_000_000_000L
        else -> return null
    }
    return runCatching { BigDecimal(match.groupValues[1].replace(',', '.')).multiply(BigDecimal.valueOf(multiplier)).longValueExact() }.getOrNull()
}

// Normalize only subscriber metadata before the upstream reader drops localized units.
internal fun normalizeSubscriberMetadata(content: String): String {
    if (!content.contains("subscriberCount") && !content.contains("contentMetadataViewModel") && !content.contains("HeaderRenderer")) return content
    val embeddedStart = if (content.trimStart().startsWith('{')) null else
        Regex("(?:var\\s+)?ytInitialData\\s*=\\s*(\\{)").find(content)?.groups?.get(1)?.range?.first ?: return content
    val embeddedEnd = embeddedStart?.let { start ->
        var depth = 0; var quoted = false; var escaped = false
        var end: Int? = null
        for (index in start until content.length) {
            val char = content[index]
            if (quoted) {
                if (escaped) escaped = false else if (char == '\\') escaped = true else if (char == '"') quoted = false
            } else when (char) {
                '"' -> quoted = true
                '{' -> depth++
                '}' -> { depth--; if (depth == 0) { end = index + 1; break } }
            }
        }
        end
    }
    val json = if (embeddedStart != null) content.substring(embeddedStart, embeddedEnd ?: return content) else content
    val root = runCatching { Json.parseToJsonElement(json) }.getOrNull() ?: return content
    fun label(value: JsonElement, bare: Boolean = false): JsonElement = when (value) {
        is JsonPrimitive -> localizedSubscriberNumber(value.contentOrNull.orEmpty(), bare)?.let { JsonPrimitive("$it subscribers") } ?: value
        is JsonObject -> {
            val runs = (value["runs"] as? JsonArray)?.joinToString("") { ((it as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull.orEmpty() }
            val whole = runs?.let { localizedSubscriberNumber(it, bare) }
            if (whole != null) JsonObject((value - "runs") + ("simpleText" to JsonPrimitive("$whole subscribers")))
            else JsonObject(value.mapValues { (key, item) -> if (key in setOf("simpleText", "content", "text", "runs")) label(item, bare) else item })
        }
        is JsonArray -> JsonArray(value.map { label(it, bare) })
        else -> value
    }
    fun visit(value: JsonElement, metadata: Boolean = false, channelHeader: Boolean = false): JsonElement = when (value) {
        is JsonObject -> JsonObject(value.mapValues { (key, item) ->
            when {
                key in setOf("subscriberCountText", "subscriberCountTextViewModel") -> label(item, true)
                key == "videoCountText" -> label(item)
                channelHeader && key == "subtitle" -> label(item)
                key.endsWith("HeaderRenderer") || key == "pageHeaderViewModel" -> visit(item, metadata, true)
                key == "contentMetadataViewModel" -> visit(item, true)
                metadata && key == "text" -> label(item)
                else -> visit(item, metadata, channelHeader)
            }
        })
        is JsonArray -> JsonArray(value.map { visit(it, metadata, channelHeader) })
        else -> value
    }
    val normalized = visit(root).toString()
    return if (embeddedStart != null) content.replaceRange(embeddedStart, embeddedEnd!!,
        normalized.replace("<", "\\u003c").replace(">", "\\u003e").replace("&", "\\u0026")) else normalized
}
