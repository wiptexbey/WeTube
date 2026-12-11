package dev.PLACEHOLDER.app.extractor

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class CommunityProbeTest {
    @Test fun playbackStillResolvesWithOptionalCreatorMetadata(): Unit = runBlocking {
        assumeTrue(java.lang.Boolean.getBoolean("video.liveProbe"))
        val source = LocalContentExtractor(ExtractorDownloader(OkHttpClient.Builder().callTimeout(40, TimeUnit.SECONDS).build()))
        val plan = source.resolve("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        println("playback tracks=${plan.videoTracks.size} creatorCards=${plan.creatorCards.size}")
        assertTrue(plan.videoTracks.isNotEmpty() || plan.hlsUrl != null)
    }
    @Test fun publicPostsAndContinuation(): Unit = runBlocking {
        assumeTrue(java.lang.Boolean.getBoolean("video.liveProbe"))
        val source = LocalContentExtractor(ExtractorDownloader(OkHttpClient.Builder().callTimeout(30, TimeUnit.SECONDS).build()))
        val page = source.community("https://www.youtube.com/@YouTube", null)
        println("community posts=${page.items.size} polls=${page.items.count { it.poll.isNotEmpty() }} next=${page.nextPageToken != null}")
        assertTrue("Public source must return actual posts", page.items.isNotEmpty())
        assertTrue("Post avatars must be secure URLs", page.items.any { it.avatarUrl?.startsWith("https://") == true })
        assertNotNull("Channel identity is required for authenticated post actions", page.items.first().channelId)
        assertNotNull("Use the source posts tab rather than a guessed endpoint", page.items.first().channelPostsParams)
        val comments = source.communityComments(page.items.first().id, null)
        println("community comments=${comments.page.items.size} continuation=${comments.page.nextPageToken != null}")
        assertTrue("Public post comments must load", comments.page.items.isNotEmpty())
        page.nextPageToken?.let { token ->
            val next = source.community("https://www.youtube.com/@YouTube", token)
            println("community continuation posts=${next.items.size}")
            assertTrue(next.items.isNotEmpty())
        }
    }
}
