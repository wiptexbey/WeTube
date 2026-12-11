package dev.PLACEHOLDER.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import dev.PLACEHOLDER.app.data.library.LocalLibrary
import dev.PLACEHOLDER.app.database.FollowRecord
import dev.PLACEHOLDER.app.database.VideoRecord
import dev.PLACEHOLDER.app.extractor.ExtractorDownloader
import dev.PLACEHOLDER.app.extractor.LocalContentExtractor
import dev.PLACEHOLDER.app.model.*
import io.mockk.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class CategoryPipelineTest {
    private val favorites = listOf(
        VideoItem("a", "Instant Crush", "Daft Punk", "https://example.test/a", isMusic = true, isSong = true),
        VideoItem("b", "DANCE", "Justice", "https://example.test/b", isMusic = true, isSong = true))
    private fun discovery(browse: BrowseRepository): HomeDiscovery {
        val context = mockk<Context>()
        val prefs = mockk<SharedPreferences>(relaxed = true)
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { context.getSharedPreferences(any(), any()) } returns prefs
        every { prefs.getString(any(), any()) } answers { secondArg() }
        every { prefs.getInt(any(), any()) } answers { secondArg() }
        every { prefs.edit() } returns editor
        every { editor.putInt(any(), any()) } returns editor
        every { editor.putString(any(), any()) } returns editor
        val videos = mockk<VideoRepository>()
        every { videos.history } returns flowOf(favorites)
        every { videos.saved } returns flowOf(emptyList())
        val library = mockk<LocalLibrary>()
        every { library.playlists } returns flowOf(emptyList())
        every { library.likedVideos } returns flowOf(favorites.map(VideoRecord::from))
        every { library.follows } returns flowOf(emptyList<FollowRecord>())
        every { library.watchProgress } returns flowOf(emptyList())
        val feedback = mockk<RecommendationFeedbackStore>()
        every { feedback.hidden } returns MutableStateFlow(emptySet())
        val recording = mockk<HistoryRecording>()
        every { recording.incognito } returns MutableStateFlow(false)
        return HomeDiscovery(context, browse, RecommendationEngine(context, videos, library, feedback, recording, browse))
    }
    @Test fun musicTravelsFromPersonalProfileThroughBothSourcesToTheCategoryPage(): Unit = runBlocking {
        val browse = mockk<BrowseRepository>()
        coEvery { browse.musicSearch(any(), any(), any()) } answers {
            val query = firstArg<String>()
            Page((0..9).map { SearchResult.Video(VideoItem("$query:$it", "Song $it", if (query.contains("Daft Punk", true)) "Daft Punk" else "Justice", "https://example.test/$it", isMusic = true, isSong = true)) })
        }
        val (query, page) = discovery(browse).refresh(category = "Müzik")
        assertEquals("category:session", query)
        assertTrue(page.items.isNotEmpty())
        assertTrue(page.items.all { matchesRecommendationCategory(it, "Müzik") })
        assertTrue(page.items.any { it.channel.contains("Daft Punk") || it.channel.contains("Justice") })
        coVerify(exactly = 0) { browse.search(any(), SearchFilter.VIDEOS, any(), any()) }
        coVerify(atLeast = 1) { browse.musicSearch(any(), any(), any()) }
    }
    @Test fun realPersonalizedMusicPipelineAndContinuation(): Unit = runBlocking {
        assumeTrue(java.lang.Boolean.getBoolean("video.liveProbe"))
        val client = OkHttpClient.Builder().callTimeout(25, java.util.concurrent.TimeUnit.SECONDS).build()
        val discovery = discovery(BrowseRepository(LocalContentExtractor(ExtractorDownloader(client))))
        val (query, page) = discovery.refresh(category = "Müzik")
        println("PERSONAL MUSIC first=${page.items.size} artists=${page.items.map { it.channel }.distinct()}")
        assertTrue(page.items.isNotEmpty())
        assertTrue(page.items.all { it.isMusic && !it.isLive })
        assertFalse(page.items.any { Regex("(?i)(gameplay|gaming|nintend)").containsMatchIn(it.channel) })
        assertTrue("Preferred artists should lead the recommendations", page.items.first().channel.contains("Daft Punk", true) || page.items.first().channel.contains("Justice", true))
        assertNotNull("Music must keep a continuation", page.nextPageToken)
        page.nextPageToken?.let { token ->
            val next = discovery.next(query!!, token, "Müzik", page.items.mapTo(hashSetOf()) { it.id })
            println("PERSONAL MUSIC next=${next.items.size}")
            assertTrue(next.items.isNotEmpty())
            assertTrue(next.items.all { it.isMusic && it.id !in page.items.map { old -> old.id } })
        }
    }
    @Test fun realLiveCategoryUsesTheSharedDiscoveryPipeline(): Unit = runBlocking {
        assumeTrue(java.lang.Boolean.getBoolean("video.liveProbe"))
        val client = OkHttpClient.Builder().callTimeout(25, java.util.concurrent.TimeUnit.SECONDS).build()
        val discovery = discovery(BrowseRepository(LocalContentExtractor(ExtractorDownloader(client))))
        val (_, page) = discovery.refresh(category = "Canlı")
        println("SHARED LIVE first=${page.items.size}")
        assertTrue(page.items.isNotEmpty())
        assertTrue(page.items.all { it.isLive })
    }

    @Test fun realGamingUsesVerifiedCategoriesRatherThanGameNameKeywords(): Unit = runBlocking {
        assumeTrue(java.lang.Boolean.getBoolean("video.liveProbe"))
        val client = OkHttpClient.Builder().callTimeout(25, java.util.concurrent.TimeUnit.SECONDS).build()
        val discovery = discovery(BrowseRepository(LocalContentExtractor(ExtractorDownloader(client))))
        val (_, page) = discovery.refresh(category = "Oyun")
        println("VERIFIED GAMING count=${page.items.size} titles=${page.items.map { it.title }}")
        assertTrue(page.items.isNotEmpty())
        assertTrue(page.items.all { it.contentCategoryId == 20 })
    }

}
