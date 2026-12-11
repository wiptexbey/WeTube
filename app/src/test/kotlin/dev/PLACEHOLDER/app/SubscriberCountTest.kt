package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.navigation.compactSubscriberCount
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class SubscriberCountTest {
    @Test fun countsUseCompactUnitsWithoutInflatingThem() {
        assertEquals("999", compactSubscriberCount(999, Locale.US))
        assertEquals("1K", compactSubscriberCount(1_000, Locale.US))
        assertEquals("999.9K", compactSubscriberCount(999_999, Locale.US))
        assertEquals("1M", compactSubscriberCount(1_000_000, Locale.US))
        assertEquals("1,2 Mn", compactSubscriberCount(1_299_999, Locale.forLanguageTag("tr-TR")))
        assertEquals("387 B", compactSubscriberCount(387_000, Locale.forLanguageTag("tr-TR")))
        assertEquals("123 B", compactSubscriberCount(123_000, Locale.forLanguageTag("tr-TR")))
        assertEquals("1 Mr", compactSubscriberCount(1_000_000_000, Locale.forLanguageTag("tr-TR")))
        assertEquals("", compactSubscriberCount(-1))
    }
}
