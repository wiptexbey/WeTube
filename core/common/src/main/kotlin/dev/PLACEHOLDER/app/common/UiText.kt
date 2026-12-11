package dev.PLACEHOLDER.app.common

import java.util.Locale

object UiText {
    @Volatile var resolver: ((String, Array<out Any?>) -> String)? = null
    @Volatile var preferredLanguage: String? = null
    fun text(key: String, vararg args: Any?): String {
        val translated = try { resolver?.invoke(key, args) } catch (_: Exception) { null }
        if (!translated.isNullOrBlank() && translated != key) return translated
        val value = UiTextSources.values[key] ?: key
        return if (args.isEmpty()) value else runCatching { String.format(Locale.getDefault(), value, *args) }.getOrDefault(value)
    }
    private val reverse by lazy { UiTextSources.values.entries.associate { it.value to it.key } }
    private val placeholder = Regex("%[0-9]+" + Regex.escape("$" + "s"))
    private class Template(val id: String, val value: String) {
        val prefix = value.substringBefore('%')
        val pattern by lazy {
            Regex(buildString {
                append('^'); var offset = 0
                for (part in placeholder.findAll(value)) {
                    append(Regex.escape(value.substring(offset, part.range.first)))
                    append("(.*?)"); offset = part.range.last + 1
                }
                append(Regex.escape(value.substring(offset))); append('$')
            })
        }
    }
    private val patterns by lazy { UiTextSources.values.filterValues { placeholder.containsMatchIn(it) && placeholder.replace(it, "").length >= 8 }.map { Template(it.key, it.value) } }
    fun source(value: String): String {
        reverse[value]?.let { return text(it) }
        for (template in patterns) {
            if (!value.startsWith(template.prefix)) continue
            val match = template.pattern.matchEntire(value) ?: continue
            return text(template.id, *match.groupValues.drop(1).toTypedArray())
        }
        return value
    }
}
