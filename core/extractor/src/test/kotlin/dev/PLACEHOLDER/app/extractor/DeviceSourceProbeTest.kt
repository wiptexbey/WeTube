package dev.PLACEHOLDER.app.extractor

import dev.PLACEHOLDER.app.model.VideoQuality
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class DeviceSourceProbeTest {
    @Test fun publicSearchAndVideoHaveReachableMedia() = runBlocking {
        assumeTrue(
            "Explicit opt-in required for network test",
            java.lang.Boolean.getBoolean("video.liveProbe"),
        )
        val client = OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build()
        val extractor = LocalContentExtractor(ExtractorDownloader(client))
        val page = extractor.search("Blender Big Buck Bunny", null)
        assertTrue("Search should contain videos", page.videos.isNotEmpty())
        val plan = extractor.resolve("https://www.youtube.com/watch?v=GO9S5peyaf4")
        val muxedCount = plan.videoTracks.count { !it.videoOnly }
        val muxedMp4Count = plan.videoTracks.count { !it.videoOnly && it.mimeType == "video/mp4" }
        val videoOnlyCount = plan.videoTracks.count { it.videoOnly }
        println(
            "resolved tracks muxed=$muxedCount muxedMp4=$muxedMp4Count videoOnly=$videoOnlyCount",
        )
        println(
            "resolved metadata audio=${plan.audioTracks.size} captions=${plan.subtitles.size} " +
                "related=${plan.relatedVideos.size} chapters=${plan.chapters.size}",
        )
        val selected = plan.select(VideoQuality.P360)
        listOfNotNull(selected.url, selected.audioUrl).forEach { url ->
            client.newCall(
                Request.Builder().url(
                    url,
                ).header("Range", "bytes=0-1023").header("User-Agent", "Mozilla/5.0").build(),
            ).execute().use {
                assertTrue("Media HTTP status: ${it.code}", it.isSuccessful)
                assertTrue(
                    "Media response should contain bytes",
                    it.body?.source()?.request(1) == true,
                )
            }
        }
    }
}
