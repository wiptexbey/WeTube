package dev.PLACEHOLDER.app.navigation

import java.text.DecimalFormatSymbols
import java.util.Locale

internal fun compactSubscriberCount(count: Long, locale: Locale = dev.PLACEHOLDER.app.common.UiText.preferredLanguage?.let(Locale::forLanguageTag) ?: Locale.getDefault()): String {
    if (count < 0) return ""
    val turkish = locale.language == "tr"
    val (divisor, suffix) = when {
        count >= 1_000_000_000 -> 1_000_000_000L to if (turkish) "Mr" else "B"
        count >= 1_000_000 -> 1_000_000L to if (turkish) "Mn" else "M"
        count >= 1_000 -> 1_000L to if (turkish) "B" else "K"
        else -> return count.toString()
    }
    val tenths = count / (divisor / 10)
    val decimal = if (tenths % 10 == 0L) "" else "${DecimalFormatSymbols.getInstance(locale).decimalSeparator}${tenths % 10}"
    return "${tenths / 10}$decimal${if (turkish) " " else ""}$suffix"
}
