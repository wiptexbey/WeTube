package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class CategoryFeedSessionTest {
    @Test fun rouletteSkipsDiscoveryCardsOnInitialAndFollowingPages() = runTest {
        val profile = RecommendationProfile(followedChannels = mapOf("https://www.youtube.com/channel/UCone" to "One"))
        val session = CategoryFeedSession("owner", "Rulet", { profile },
            fetch = { source -> if (source.token == null) Page(listOf(video("on-home"), video("fresh-first")), "next")
                else Page(listOf(video("on-home"), video("fresh-next"))) }, verify = { it }, rank = { it })
        val first = session.next(setOf("on-home"))
        val second = session.next(setOf("on-home"))
        assertTrue(first.items.any { it.id == "fresh-first" })
        assertTrue(second.items.any { it.id == "fresh-next" })
        assertFalse((first.items + second.items).any { it.id == "on-home" })
    }

    private fun video(id: String, creator: String = id, game: String? = null) = VideoItem(id, "Track $id", creator, "https://example.test/$id", contentCategoryId = 20, topicKey = game)
    private fun session(fetch: suspend (CategorySource) -> Page<VideoItem>) = CategoryFeedSession("owner", "Oyun", { RecommendationProfile() }, fetch,
        verify = { it }, rank = { it })
    @Test fun twentyPagesContinueAfterFiniteSourcesAndNeverRepeatDeliveredIds() = runTest {
        var requests = 0
        val feed = session { source ->
            val request = requests++
            Page((0..11).map { video("$request:$it") }, if (source.token == null) "last" else null)
        }
        val seen = hashSetOf<String>()
        repeat(20) {
            val page = feed.next()
            assertTrue("page $it", page.items.isNotEmpty())
            assertNotNull(page.nextPageToken)
            assertTrue(page.items.all { seen.add(it.id) })
        }
        assertTrue(requests > 4)
    }
    @Test fun duplicateAndEmptyPagesDoNotPermanentlyExhaustTheSession() = runTest {
        var requests = 0
        val feed = session {
            requests++
            when { requests <= 2 -> Page(listOf(video("old")), "next")
                requests <= 4 -> Page(emptyList())
                else -> Page(listOf(video("new:$requests"))) }
        }
        val first = feed.next()
        val later = (0..4).flatMap { feed.next().items }
        assertTrue(first.items.isNotEmpty())
        assertTrue(later.any { it.id.startsWith("new:") })
        assertFalse(later.any { it.id == "old" })
    }
    @Test fun networkFailurePreservesCursorAndRecoversWithoutRefresh() = runTest {
        var online = true
        var requests = 0
        val tokens = mutableListOf<String?>()
        val feed = session { source ->
            tokens.add(source.token)
            if (!online) throw java.io.IOException("offline")
            val request = requests++
            Page(listOf(video("$request")), "cursor:$request")
        }
        feed.next(); online = false
        runCatching { feed.next() }
        online = true
        assertTrue(feed.next().items.isNotEmpty())
        assertTrue(tokens.any { it != null })
    }
    @Test fun brokenContinuationIsReplacedByAnotherSource() = runTest {
        var requests = 0
        val feed = session { source ->
            if (source.token != null) throw dev.PLACEHOLDER.app.extractor.ExtractionFailure(dev.PLACEHOLDER.app.extractor.ExtractionFailure.Reason.EXPIRED_PAGE)
            Page(listOf(video("${requests++}")), "broken")
        }
        feed.next()
        assertTrue((0..4).any { feed.next().items.isNotEmpty() })
    }
    @Test fun channelAndGameDiversityApplyAcrossPageBoundaries() {
        val minecraft = (0..29).map { video("m$it", "MC${it % 2}", "minecraft") }
        val others = (0..29).map { video("o$it", "Creator$it", "game$it") }
        val selected = selectCategoryItems(minecraft + others, emptyList(), others.mapTo(hashSetOf()) { it.id }, 0, 24)
        selected.windowed(12).forEach { window ->
            assertTrue(window.count { it.topicKey == "minecraft" } <= 4)
            assertTrue(window.groupingBy { it.channel }.eachCount().values.all { it <= 3 })
        }
    }
    @Test fun explorationTargetsOneInFiveWhenBothPoolsAreAvailable() {
        val personal = (0..29).map { video("p$it") }
        val explore = (0..29).map { video("e$it") }
        val output = selectCategoryItems(personal + explore, emptyList(), explore.mapTo(hashSetOf()) { it.id }, 0, 20)
        assertEquals(4, output.count { it.id.startsWith("e") })
    }
    @Test fun differentPreferencesProduceDifferentSourcesAndPersonalGameTopicsRotate() {
        val a = RecommendationProfile(liked = listOf(video("a").copy(title = "Minecraft survival", isMusic = false)))
        val b = RecommendationProfile(liked = listOf(video("b").copy(title = "Valorant ranked", isMusic = false)))
        assertNotEquals(categorySource("Oyun", 0, false, a).query, categorySource("Oyun", 0, false, b).query)
        val mixed = a.copy(liked = a.liked + b.liked)
        val queries = (0..3).map { categorySource("Oyun", it, false, mixed).query }
        assertTrue(queries.any { it.contains("minecraft") })
        assertTrue(queries.any { it.contains("valorant") })
    }
    @Test fun accountPreferencesDoNotLearnFromAnotherOwnersLocalFavorites() {
        val local = RecommendationProfile(liked = listOf(video("old-account-favorite")))
        val account = RecommendationProfile(ownerId = "new-owner", liked = listOf(video("new-account-favorite")))
        val merged = mergeRecommendationProfiles(local, account)
        assertEquals(listOf("new-account-favorite"), merged.liked.map { it.id })
        assertEquals("new-owner", merged.ownerId)
    }

    @Test fun aSlowSecondarySourceDoesNotHoldTheFirstValidPage() = runTest {
        val sources = listOf(0 to CategorySource("fast", "videos", false), 1 to CategorySource("slow", "videos", true))
        val pages = collectCategoryPages(sources) { source ->
            if (source.query == "slow") kotlinx.coroutines.delay(5_000)
            Page(listOf(video(source.query)))
        }
        assertEquals(listOf(0), pages.map { it.first })
    }

    @Test fun followedLiveChannelsUseTheirLiveTabInsteadOfSearchingForAUrl() {
        val profile = RecommendationProfile(followedChannels = mapOf("https://www.youtube.com/channel/UCtest" to "Creator"))
        assertEquals("channel", categorySource("Canlı", 0, false, profile).kind)
    }

    @Test fun fastExplorationDoesNotReplaceSlowerPersonalRecommendations() = runTest {
        val sources = listOf(0 to CategorySource("personal", "songs", false), 1 to CategorySource("general", "songs", true))
        val pages = collectCategoryPages(sources) { source ->
            if (!source.exploration) kotlinx.coroutines.delay(1_000)
            Page(listOf(video(source.query)))
        }
        assertEquals(setOf(0, 1), pages.map { it.first }.toSet())
    }
    @Test fun personalSlotsVisitEveryMusicInterestRatherThanOnlyEvenOnes() {
        val profile = RecommendationProfile(liked = listOf(
            video("one").copy(title = "Song one", channel = "Daft Punk", isMusic = true, isSong = true),
            video("two").copy(title = "Song two", channel = "Justice", isMusic = true, isSong = true)))
        val queries = listOf(0, 2).map { categorySource("Müzik", it, false, profile).query }
        assertNotEquals(queries[0], queries[1])
    }

    @Test fun permanentlyFailingMetadataDoesNotTrapTheSessionOnTheSameVideos() = runTest {
        var request = 0
        val bad = mutableSetOf<String>()
        val feed = CategoryFeedSession("owner", "Oyun", { RecommendationProfile() },
            fetch = { Page(listOf(video("item:${request++}"))) },
            verify = { batch ->
                if (bad.isEmpty()) bad.addAll(batch.map { it.id })
                if (batch.any { it.id in bad }) throw java.io.IOException("Unavailable metadata")
                batch
            }, rank = { it })
        runCatching { feed.next() }
        runCatching { feed.next() }
        assertTrue(feed.next().items.isNotEmpty())
    }

    @Test fun rouletteUsesPersonalInterestsWithoutLiveSearch() {
        val profile = RecommendationProfile(liked = listOf(video("tech").copy(title = "Kotlin coroutines programming")))
        val source = categorySource("Rulet", 0, false, profile)
        assertEquals("videos", source.kind)
        assertTrue(source.query.contains("kotlin", true))
    }

    @Test fun roulettePrefersSubscribedChannels() {
        val profile = RecommendationProfile(followedChannels = mapOf("https://www.youtube.com/channel/UCone" to "One", "https://www.youtube.com/channel/UCtwo" to "Two"))
        val first = categorySource("Rulet", 0, false, profile)
        val second = categorySource("Rulet", 1, true, profile)
        assertEquals("channel", first.kind)
        assertEquals("videos", second.kind)
        assertNotEquals(first.query, second.query)
    }
    @Test fun musicStartsWithLikedAndSavedSongs() {
        val profile = RecommendationProfile(liked = listOf(video("liked-song").copy(isMusic = true, isSong = true)))
        assertEquals("songs", categorySource("Müzik", 0, false, profile).kind)
    }

    @Test fun rouletteCanDiscoverWithoutAnySubscriptions() {
        val first = categorySource("Rulet", 0, false, RecommendationProfile())
        val second = categorySource("Rulet", 1, true, RecommendationProfile())
        assertEquals("videos", first.kind)
        assertEquals("videos", second.kind)
        assertTrue(first.query.isNotBlank() && second.query.isNotBlank())
        assertNotEquals(first.query, second.query)
    }

    @Test fun differentInterestsProduceDifferentRouletteSources() {
        val tech = RecommendationProfile(liked = listOf(video("tech").copy(title = "Kotlin coroutines programming")))
        val cooking = RecommendationProfile(liked = listOf(video("cook").copy(title = "Sourdough bread baking recipe")))
        assertNotEquals(categorySource("Rulet", 0, false, tech).query, categorySource("Rulet", 0, false, cooking).query)
    }

    @Test fun musicContinuesForTwentyPagesWithoutRepeatingSongs() = runTest {
        var request = 0
        val feed = CategoryFeedSession("music-owner", "Müzik", { RecommendationProfile() },
            fetch = { source ->
                val batch=request++
                Page((0..19).map { index -> video("song:$batch:$index", "Artist${index % 7}").copy(isMusic=true,isSong=true,contentCategoryId=10) }, if (source.token == null) "more:$batch" else null)
            }, verify = { it.filter { song -> song.isSong } }, rank = { it })
        val seen=hashSetOf<String>()
        repeat(20) {
            val page=feed.next(seen)
            assertTrue("Music page $it must contain songs",page.items.isNotEmpty())
            assertNotNull(page.nextPageToken)
            assertTrue(page.items.all { song -> song.isSong && seen.add(song.id) })
        }
    }

}
