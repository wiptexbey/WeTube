package dev.PLACEHOLDER.app.feature.search

import dev.PLACEHOLDER.app.model.SearchResult
import java.util.Locale

internal fun matchingSearchChannel(query: String, channels: List<SearchResult.Channel>): SearchResult.Channel? {
    fun normalize(value: String) = value.lowercase(Locale.ROOT).filter(Char::isLetterOrDigit)
    val key = normalize(query)
    if (key.isEmpty()) return null
    return channels.firstOrNull { normalize(it.name) == key ||
        normalize(it.url.trimEnd('/').substringAfterLast('/')) == key }
}
