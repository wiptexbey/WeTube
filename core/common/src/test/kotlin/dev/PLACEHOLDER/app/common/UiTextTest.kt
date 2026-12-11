package dev.PLACEHOLDER.app.common

import org.junit.Assert.*
import org.junit.After
import org.junit.Test

class UiTextTest {
    @Test fun missingOrBrokenPlatformResourcesUseReadableCatalogText() {
        UiText.resolver = { key, _ -> key }
        assertEquals("Kısa videolar", UiText.text("channel_tab_shorts"))
        assertEquals("123 abone", UiText.text("subscriber_count", "123"))
        UiText.resolver = { _, _ -> throw IllegalArgumentException("Missing resource") }
        assertEquals("Videolar", UiText.text("channel_tab_videos"))
    }

    @After fun reset() { UiText.resolver = null }
    @Test fun unknownContentRemainsUntouched() { assertEquals("A personal video title", UiText.source("A personal video title")) }
    @Test fun exactAndParameterizedMessagesShareTheSameCatalog() {
        val entry = UiTextSources.values.entries.first { it.value == "%1\$s yeni mesaj ↓" }
        assertEquals("3 yeni mesaj ↓", UiText.text(entry.key, 3))
        UiText.resolver = { key, args -> if (key == entry.key) "${args.single()} new messages ↓" else "translated" }
        assertEquals("3 new messages ↓", UiText.source("3 yeni mesaj ↓"))
        assertEquals("translated", UiText.source("Kaydet"))
    }
    @Test fun changingResolverDoesNotRetainThePreviousLanguage() {
        UiText.resolver = { _, _ -> "Save" }; assertEquals("Save", UiText.source("Kaydet"))
        UiText.resolver = null; assertEquals("Kaydet", UiText.source("Kaydet"))
    }
}
