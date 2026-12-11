package dev.PLACEHOLDER.app.extractor

import java.util.Locale
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList

class ContentLanguageTest {
    @Test fun musicUsesTheSongSourceRatherThanGenericVideoSearch() {
        val service = ServiceList.YouTube
        val handler = service.searchQHFactory.fromQuery("test", listOf(org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory.MUSIC_SONGS), "")
        assertEquals("YoutubeMusicSearchExtractor", service.getSearchExtractor(handler).javaClass.simpleName)
    }
    @Test fun explicitAppLanguageOverridesDeviceLanguage() {
        val previous = dev.PLACEHOLDER.app.common.UiText.preferredLanguage
        try {
            dev.PLACEHOLDER.app.common.UiText.preferredLanguage = "en"
            assertEquals("en", deviceContentLocale().language)
        } finally { dev.PLACEHOLDER.app.common.UiText.preferredLanguage = previous }
    }
    @Test fun everyExtractorReadsCurrentDeviceLanguage() {
        val previous = Locale.getDefault()
        try {
            NewPipe.init(ExtractorDownloader(OkHttpClient()))
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            val turkish = ServiceList.YouTube.getStreamExtractor("https://www.youtube.com/watch?v=aqz-KE-bpKQ")
                .inDeviceLanguage()
            assertEquals("tr", turkish.extractorLocalization.languageCode)
            Locale.setDefault(Locale.forLanguageTag("de-DE"))
            val german = ServiceList.YouTube.getSearchExtractor("test").inDeviceLanguage()
            assertEquals("de", german.extractorLocalization.languageCode)
        } finally {
            Locale.setDefault(previous)
        }
    }
}
