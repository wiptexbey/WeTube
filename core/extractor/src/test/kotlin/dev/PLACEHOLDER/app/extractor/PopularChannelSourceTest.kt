package dev.PLACEHOLDER.app.extractor

import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class PopularChannelSourceTest {
    @Test fun actualPopularChipProvidesItsOwnContinuationInsteadOfGuessedParameters() {
        val root = Json.parseToJsonElement("""{"chips":[{"chipCloudChipRenderer":{"text":{"simpleText":"Latest"}}},
            {"chipCloudChipRenderer":{"text":{"simpleText":"Popüler"},"navigationEndpoint":{"continuationCommand":{"token":"server-cursor"}}}}]}""")
        val sort = popularChannelSort(root)!!
        assertFalse(sort.selected)
        assertEquals("server-cursor", sort.continuation)
    }
    @Test fun videosKeepChannelIdentityPopularityAndContinuation() {
        val root = Json.parseToJsonElement("""{"items":[{"videoRenderer":{"videoId":"abcdefghijk","title":{"simpleText":"Video"},
          "lengthText":{"simpleText":"12:34"},"viewCountText":{"simpleText":"1.234.567 görüntüleme"}}},
          {"videoRenderer":{"videoId":"lmnopqrstuv","title":{"simpleText":"Live"},"thumbnailOverlays":[{"thumbnailOverlayTimeStatusRenderer":{"style":"LIVE"}}]}},
          {"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"more"}}}}]}""")
        val page = popularChannelVideos(root, "https://www.youtube.com/channel/one", "Creator", "https://example.test/avatar")
        assertEquals(1, page.items.size)
        assertEquals(1234567L, page.items.single().viewCount)
        assertEquals(754L, page.items.single().durationSeconds)
        assertEquals("Creator", page.items.single().channel)
        assertEquals("more", page.nextPageToken)
        assertEquals(1200000L, channelVideoViewCount("1.2M views"))
        assertEquals(3500L, channelVideoViewCount("3,5 B görüntüleme"))
    }
    @Test fun realPopularChannelSource(): Unit = kotlinx.coroutines.runBlocking {
        org.junit.Assume.assumeTrue(java.lang.Boolean.getBoolean("video.liveProbe"))
        val client = okhttp3.OkHttpClient.Builder().callTimeout(20, java.util.concurrent.TimeUnit.SECONDS).build()
        val extractor = LocalContentExtractor(ExtractorDownloader(client))
        val page = kotlinx.coroutines.withTimeout(30_000) { extractor.popularChannel("https://www.youtube.com/@veritasium", null) }
        println("POPULAR CHANNEL source items=${page.items.size}, counts=${page.items.take(4).map { it.viewCount }}")
        assertTrue(page.items.isNotEmpty())
        assertTrue(page.items.all { it.channelUrl == "https://www.youtube.com/@veritasium" })
        assertTrue(page.items.any { it.viewCount > 0 })
    }
    @Test fun modernChipsAndLockupCardsPreserveActualPopularityAndArtwork() {
        val root = Json.parseToJsonElement("""{"chipBarViewModel":{"chips":[{"chipViewModel":{"text":"Popüler","selected":false,
          "tapCommand":{"innertubeCommand":{"continuationCommand":{"token":"modern-token"}}}}}]},
          "contents":[{"lockupViewModel":{"contentId":"abcdefghijk","contentType":"LOCKUP_CONTENT_TYPE_VIDEO",
            "contentImage":{"thumbnailViewModel":{"image":{"sources":[{"url":"https://example.test/large","width":720}]}},
              "overlays":[{"thumbnailBadgeViewModel":{"text":"28:04"}}]},
            "metadata":{"lockupMetadataViewModel":{"title":{"content":"Science"},"metadata":{"contentMetadataViewModel":{"metadataRows":[
              {"metadataParts":[{"text":{"content":"12 Mn"},"accessibilityLabel":"12 milyon görüntüleme"},{"text":{"content":"9 gün önce"}}]}]}}}}}}]}""")
        assertEquals("modern-token", popularChannelSort(root)!!.continuation)
        val video = popularChannelVideos(root, "https://www.youtube.com/@science", "Science", null).items.single()
        assertEquals("Science", video.title)
        assertEquals(12000000L, video.viewCount)
        assertEquals(1684L, video.durationSeconds)
        assertEquals("https://example.test/large", video.thumbnailUrl)
        assertEquals(12000000L, channelVideoViewCount("12 Mn"))
    }
}
