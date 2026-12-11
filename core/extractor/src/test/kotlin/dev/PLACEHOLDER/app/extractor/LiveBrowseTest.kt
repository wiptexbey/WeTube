package dev.PLACEHOLDER.app.extractor

import dev.PLACEHOLDER.app.model.SearchFilter
import dev.PLACEHOLDER.app.model.SearchResult
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class LiveBrowseTest {
    @Test fun turkishSearchReturnsVideos(): Unit = runBlocking {
        val extractor = extractor()
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr-TR"))
            val page = extractor.browseSearch("bilim", SearchFilter.VIDEOS, null)
            assertTrue(page.items.isNotEmpty())
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }
    private fun extractor(): LocalContentExtractor {
        assumeTrue("Explicit opt-in required", java.lang.Boolean.getBoolean("video.liveProbe"))
        return LocalContentExtractor(
            ExtractorDownloader(OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build()),
        )
    }
    private suspend fun <T> measured(label: String, block: suspend () -> T): T {
        val started = System.nanoTime()
        return block().also {
            println("$label elapsedMs=${(System.nanoTime() - started) / 1_000_000}")
        }
    }

    @Test fun typedSearchAndSuggestions(): Unit = runBlocking<Unit> {
        val extractor = extractor()
        val suggestions = measured("suggestions") { extractor.suggestions("Blender") }
        assertTrue(suggestions.isNotEmpty())
        for (filter in SearchFilter.entries) {
            val results =
                measured("search ${filter.name}") {
                    extractor.browseSearch("Blender tutorials", filter, null)
                }
            println("search ${filter.name} count=${results.items.size}")
            assertTrue(results.items.isNotEmpty())
            when (filter) {
                SearchFilter.VIDEOS -> assertTrue(results.items.all { it is SearchResult.Video })

                SearchFilter.CHANNELS -> assertTrue(
                    results.items.all {
                        it is SearchResult.Channel
                    },
                )

                SearchFilter.PLAYLISTS -> assertTrue(
                    results.items.all {
                        it is SearchResult.Playlist
                    },
                )

                SearchFilter.ALL -> Unit
            }
        }
    }

    @Test fun publicBlenderChannel(): Unit = runBlocking<Unit> {
        val extractor = extractor()
        val details = measured("channel") {
            extractor.channel("https://www.youtube.com/@BlenderOfficial")
        }
        assertTrue(details.name.isNotBlank())
        assertTrue(details.tabs.any { it.id == "videos" })
        for (tab in details.tabs) {
            val items =
                measured("channel tab ${tab.id}") {
                    extractor.channelTab(details.url, tab.id, null)
                }
            println("channel tab ${tab.id} count=${items.items.size}")
            if (tab.id == "videos") assertTrue(items.items.isNotEmpty())
        }
    }

    @Test fun publicPlaylist(): Unit = runBlocking<Unit> {
        val extractor = extractor()
        val candidate = extractor.browseSearch("Blender tutorials", SearchFilter.PLAYLISTS, null)
            .items.filterIsInstance<SearchResult.Playlist>().first { it.videoCount > 0 }
        val playlist =
            measured("playlist") {
                extractor.playlist(candidate.url, null)
            }
        println("playlist count=${playlist.page.items.size}")
        assertTrue(playlist.page.items.isNotEmpty())
    }

    @Test fun publicCommentsAndReplies(): Unit = runBlocking<Unit> {
        val extractor = extractor()
        val url = "https://www.youtube.com/watch?v=aqz-KE-bpKQ"
        val comments = measured("comments") { extractor.comments(url, null) }
        println("comments count=${comments.items.size}")
        assertTrue(comments.items.isNotEmpty())
        comments.items.firstOrNull { it.repliesToken != null }?.let { comment ->
            val replies = measured("replies") { extractor.comments(url, comment.repliesToken) }
            println("replies count=${replies.items.size}")
            assertTrue(replies.items.isNotEmpty())
        }
    }

    @Test fun publicFeed(): Unit = runBlocking<Unit> {
        val page = measured("feed") { extractor().feed(false, null) }
        println("feed count=${page.items.size}")
        assertTrue(page.items.isNotEmpty())
    }

    @Test fun publicShortsContainOnlySourceFlaggedShorts(): Unit = runBlocking<Unit> {
        val extractor = extractor()
        val page = measured("shorts") { extractor.feed(true, null) }
        println("shorts count=${page.items.size}")
        assertTrue(page.items.all { it.isShort })
        if (page.items.isEmpty()) {
            println(
                "shorts source returned no flagged content; graceful empty result",
            )
        }
        page.nextPageToken?.let { token ->
            val next = measured("shorts next page") { extractor.feed(true, token) }
            println("shorts next count=${next.items.size}")
            assertTrue(next.items.all { it.isShort })
        }
    }
}
