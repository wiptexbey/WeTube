package dev.PLACEHOLDER.app.extractor
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
class ContentRegionTest {
 @Test fun languageOnlyPreferenceKeepsDeviceRegion() { assertEquals("en-TR", contentLocale(Locale.ENGLISH, Locale.forLanguageTag("tr-TR")).toLanguageTag()) }
 @Test fun missingRegionHasValidFallback() { assertEquals("en-US", contentLocale(Locale.ENGLISH, Locale.ENGLISH).toLanguageTag()) }
 @Test fun explicitRegionIsPreserved() { assertEquals("en-GB", contentLocale(Locale.UK, Locale.US).toLanguageTag()) }
}
