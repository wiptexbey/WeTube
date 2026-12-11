package dev.PLACEHOLDER.app.extractor

import dev.PLACEHOLDER.app.model.SearchFilter
import dev.PLACEHOLDER.app.model.SearchResult
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assume.assumeTrue
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveCategoryProbeTest {
    @Test fun musicAndLiveSources(): Unit = runBlocking {
        assumeTrue(java.lang.Boolean.getBoolean("video.liveProbe"))
        val client = OkHttpClient.Builder().callTimeout(25, java.util.concurrent.TimeUnit.SECONDS).build()
        val extractor = LocalContentExtractor(ExtractorDownloader(client))
        for ((label, page) in listOf("music" to extractor.musicSearch("Daft Punk", null), "live" to extractor.liveSearch("live news", null))) {
            val videos = page.items.filterIsInstance<SearchResult.Video>().map { it.video }
            println("PROBE $label count=${videos.size} live=${videos.count { it.isLive }} short=${videos.count { it.isShort }}")
            videos.take(3).forEach { println("PROBE ITEM ${it.title} | ${it.thumbnailUrl}") }
            assertTrue("$label returned no videos", videos.isNotEmpty())
            if (label == "music") {
                assertTrue(videos.all { it.isMusic })
                assertTrue(videos.none { it.thumbnailUrl?.contains("=w120-h120") == true })
                val cover = videos.first().thumbnailUrl!!
                client.newCall(okhttp3.Request.Builder().url(cover).build()).execute().use { response ->
                    assertTrue(response.isSuccessful)
                    val image = javax.imageio.ImageIO.read(java.io.ByteArrayInputStream(response.body.bytes()))
                    assertTrue("Artwork is still small", image.width >= 640 && image.height >= 640)
                    println("PROBE artwork pixels=${image.width}x${image.height}")
                }
            } else assertTrue(videos.all { it.isLive })
        }
    }
}
