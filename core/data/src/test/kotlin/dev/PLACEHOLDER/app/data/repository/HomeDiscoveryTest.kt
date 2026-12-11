package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test

class HomeDiscoveryTest {
    private fun video(id: String, title: String, channel: String = id) = VideoItem(id, title, channel, "https://example.test/$id", durationSeconds = 100)
    @Test fun likedTopicsOutrankUnrelatedPopularCandidates() {
        val liked = video("like", "Kotlin programlama coroutines")
        val candidates = listOf(video("football", "Futbol maç sonuçları"), video("kotlin", "Kotlin coroutines programlama eğitimi"))
        assertEquals("kotlin", rankRecommendations(candidates, RecommendationProfile(liked = listOf(liked))).first().id)
    }
    @Test fun sustainedViewingMattersMoreThanAnAccidentalOpen() {
        val history = listOf(video("click", "Futbol taktik"), video("watch", "Kotlin programlama"))
        val profile = RecommendationProfile(history = history, progress = mapOf("click" to 0, "watch" to 95_000))
        val ranked = rankRecommendations(listOf(video("a", "Futbol taktik"), video("b", "Kotlin programlama")), profile)
        assertEquals("b", ranked.first().id)
    }
    @Test fun seenCandidatesMoveDownAndCreatorsAreVaried() {
        val candidates = listOf(video("a", "Bilim uzay", "Same"), video("b", "Bilim keşif", "Same"), video("c", "Bilim doğa", "Other"))
        val ranked = rankRecommendations(candidates, RecommendationProfile(), recent = listOf("a"))
        assertNotEquals("a", ranked.first().id)
        assertNotEquals(ranked[0].channel, ranked[1].channel)
        assertEquals(candidates.map { it.id }.toSet(), ranked.map { it.id }.toSet())
    }
    @Test fun hiddenWatchedAndDuplicateVideosNeverLeakBackIntoRecommendations() {
        val watched = video("watched", "Watched")
        val hidden = video("hidden", "Hidden")
        val short = video("short", "Short").copy(isShort = true)
        val keep = video("keep", "Keep")
        val profile = RecommendationProfile(history = listOf(watched), hidden = setOf("video:hidden"))
        assertEquals(listOf(keep), rankRecommendations(listOf(watched, hidden, short, keep, keep), profile))
    }
    @Test fun everyCategoryRotatesItsCandidateQueries() {
        val categories = listOf("Tümü", "Müzik", "Oyun", "Canlı")
        categories.forEach { category ->
            val queries = (0..3).map { recommendationQueries(category, it, RecommendationProfile()) }
            assertTrue(category, queries.toSet().size >= 3)
            assertTrue(queries.all { it.size == 2 && it.distinct().size == 2 })
        }
    }
    @Test fun unrelatedHistoryDoesNotTurnMusicIntoTechnologySearch() {
        val profile = RecommendationProfile(history = listOf(video("x", "Kotlin yazılım programlama")))
        assertFalse(recommendationQueries("Müzik", 0, profile).any { it.contains("kotlin") })
        val interests = recommendationQueries("Tümü", 0, profile)
        assertTrue(interests.first().contains("kotlin"))
    }
    @Test fun gamingLearnsOnlyFromGamingInterests() {
        val profile = RecommendationProfile(history = listOf(video("code", "Kotlin programlama"), video("game", "Minecraft survival build")))
        val queries = recommendationQueries("Oyun", 0, profile)
        assertTrue(queries.first().contains("minecraft"))
        assertFalse(queries.any { it.contains("kotlin") })
    }
    @Test fun defaultCandidateQueriesFollowTheSelectedLocale() {
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.ENGLISH)
            assertEquals("gaming review", recommendationQueries("Oyun", 0, RecommendationProfile()).first())
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr"))
            assertEquals("oyun inceleme", recommendationQueries("Oyun", 0, RecommendationProfile()).first())
        } finally { java.util.Locale.setDefault(previous) }
    }
    @Test fun scoringIsBoundedAndDeterministicForTheSameInputs() {
        val candidates = (0..999).map { video("$it", "Bilim teknoloji $it", "Creator${it % 20}") }
        val first = rankRecommendations(candidates, RecommendationProfile(), rotation = 7)
        assertEquals(400, first.size)
        assertEquals(first, rankRecommendations(candidates, RecommendationProfile(), rotation = 7))
    }
    @Test fun categoriesKeepSearchResultsWithoutOverFilteringTitles() {
        val liveMusic = video("live", "Müzik konser").copy(isLive = true)
        assertFalse(matchesRecommendationCategory(liveMusic, "Müzik"))
        assertTrue(matchesRecommendationCategory(liveMusic, "Canlı"))
        assertFalse(matchesRecommendationCategory(video("match", "Futbol maç analizi"), "Oyun"))
        assertTrue(matchesRecommendationCategory(video("game", "Minecraft gameplay").copy(contentCategoryId = 20), "Oyun"))
        assertFalse(matchesRecommendationCategory(video("rapper", "The Game - Track"), "Oyun"))
        assertTrue(matchesRecommendationCategory(video("song", "Sanatçı - Yeni şarkı remix").copy(isMusic = true, isSong = true), "Müzik"))
        assertTrue(matchesRecommendationCategory(video("food", "Pratik yemek tarifleri"), "Teknoloji"))
        assertTrue(matchesRecommendationCategory(video("music", "Artist - Track").copy(isMusic = true, isSong = true), "Müzik"))
        assertTrue(matchesRecommendationCategory(video("artist", "Mac Miller - Circles").copy(isMusic = true, isSong = true), "Müzik"))
        assertTrue(matchesRecommendationCategory(video("artist2", "The Game - Track").copy(isMusic = true, isSong = true), "Müzik"))
        assertFalse(matchesRecommendationCategory(video("recording", "Konser kaydı"), "Canlı"))
    }
    @Test fun musicDoesNotLearnFromUnrelatedRecordingTitles() {
        val profile = RecommendationProfile(history = listOf(video("news", "Yeni duruşma kaydı haber"), video("artist", "Mac Miller - Circles")))
        val queries = recommendationQueries("Müzik", 0, profile)
        assertTrue(queries.first().contains("miller"))
        assertFalse(queries.any { it.contains("durusma") })
        assertFalse(recommendationQueries("Oyun", 0, profile).any { it.contains("miller") })
        assertTrue(matchesRecommendationCategory(video("unknown", "Artist - Track").copy(isMusic = true, isSong = true), "Müzik"))
    }
    @Test fun personalTopicsDoNotFallBackToUnrelatedDefaultQueries() {
        val profile = RecommendationProfile(liked = listOf(video("like", "Minecraft survival building", "Builder")))
        for (rotation in 0..8) {
            val queries = recommendationQueries("Oyun", rotation, profile)
            assertTrue(queries.first().contains("minecraft"))
            assertTrue(queries[1].contains("gaming") || queries[1].contains("oyun"))
        }
    }
    @Test fun subscriptionsProvideCandidatesEvenWithoutWatchHistory() {
        val profile = RecommendationProfile(followedChannels = mapOf("https://www.youtube.com/channel/UCtest" to "My Creator"))
        assertTrue(recommendationQueries("Tümü", 0, profile).first().startsWith("channel:"))
        assertFalse(recommendationQueries("Müzik", 0, profile).any { it.contains("My Creator") })
    }
    @Test fun liveQueriesUsePreferredTopicsWithoutRequiringPastLiveViewing() {
        val profile = RecommendationProfile(liked = listOf(video("like", "Minecraft survival building")))
        assertTrue(recommendationQueries("Canlı", 0, profile).first().contains("minecraft"))
    }
    @Test fun followedCreatorsOutrankOtherwiseUnrelatedCandidatesAndSurviveMissingUrls() {
        val profile = RecommendationProfile(followedChannels = mapOf("https://www.youtube.com/channel/UCtest" to "Preferred"))
        val candidates = listOf(video("other", "Daily news", "Other"), video("followed", "New release", "Preferred"))
        assertEquals("followed", rankRecommendations(candidates, profile).first().id)
    }
    @Test fun importedHistoryStillContributesWithoutLocalProgress() {
        val watched = video("old", "Kotlin coroutines programlama")
        val candidates = listOf(video("other", "Futbol maç analizi"), video("personal", "Kotlin coroutines rehberi"))
        assertEquals("personal", rankRecommendations(candidates, RecommendationProfile(history = listOf(watched))).first().id)
    }
    @Test fun profileMergeKeepsRecentLocalWatchingAndOnlinePreferences() {
        val local = RecommendationProfile(history = listOf(video("new", "Recent viewing")), hidden = setOf("video:hidden"))
        val online = RecommendationProfile(history = listOf(video("old", "Imported watching")), liked = listOf(video("like", "Favorite")),
            followedChannels = mapOf("UCtest" to "Preferred"))
        val merged = mergeRecommendationProfiles(local, online)
        assertEquals(listOf("new", "old"), merged.history.map { it.id })
        assertEquals("like", merged.liked.single().id)
        assertTrue(merged.hidden.contains("video:hidden"))
        assertEquals("Preferred", merged.followedChannels["UCtest"])
    }

    @Test fun aPreferredCreatorCannotFillTheEntireCategoryPage() {
        val preferred = (0..29).map { video("preferred$it", "Minecraft gameplay", "Preferred") }
        val others = (0..11).map { video("other$it", "Minecraft gameplay", "Other$it") }
        val profile = RecommendationProfile(liked = listOf(video("like", "Minecraft gameplay", "Preferred")))
        val result = rankRecommendations(preferred + others, profile, maxPerCreator = 3)
        assertEquals(3, result.count { it.channel == "Preferred" })
        assertEquals(15, result.size)
        assertTrue(result.take(6).zipWithNext().all { (a, b) -> a.channel != b.channel })
    }
    @Test fun categoryQueriesChooseDifferentCreatorsBeforeRepeatingOne() {
        val profile = RecommendationProfile(liked = (0..12).map { video("a$it", "Daft Punk - Track $it", "Daft Punk") } +
            video("b", "Justice - New track", "Justice"))
        val queries = recommendationQueries("Müzik", 0, profile)
        assertTrue(queries[0].contains("daft punk"))
        assertNotEquals(queries[0], queries[1])
        assertEquals("justice", queries[1])
    }

    @Test fun musicRequiresSourceClassificationOrAMusicContext() {
        assertFalse(matchesRecommendationCategory(video("news", "Günün haberleri", "Haber"), "Müzik"))
        assertFalse(matchesRecommendationCategory(video("fake", "Haber - Özel yayın", "Music news"), "Müzik"))
        assertTrue(matchesRecommendationCategory(video("song", "Hello", "Artist").copy(isMusic = true, isSong = true), "Müzik"))
        val profile = RecommendationProfile(history = listOf(video("song", "Hello", "Adele").copy(isMusic = true, isSong = true)))
        assertTrue(recommendationQueries("Müzik", 0, profile).first().contains("adele"))
    }

    @Test fun ongoingBroadcastsAndSongsCanBeRecommendedAfterPriorViewing() {
        val live = video("live", "Ongoing broadcast").copy(isLive = true)
        val song = video("song", "A favorite song").copy(isMusic = true, isSong = true)
        val watched = video("watched", "Finished regular video")
        val profile = RecommendationProfile(history = listOf(live, song, watched))
        assertEquals(setOf("live", "song"), rankRecommendations(listOf(live, song, watched), profile).map { it.id }.toSet())
    }

    @Test fun originalPreferredArtistBeatsAnUnwantedExactTitleKaraokeCopy() {
        val liked = video("liked", "Instant Crush", "Daft Punk").copy(isMusic = true, isSong = true)
        val cover = video("cover", "Instant Crush", "Karaoke Planet").copy(isMusic = true, isSong = true)
        val original = video("original", "Instant Crush feat Julian Casablancas official audio", "Daft Punk").copy(isMusic = true, isSong = true)
        assertEquals("original", rankRecommendations(listOf(cover, original), RecommendationProfile(liked = listOf(liked))).first().id)
    }

    @Test fun importedArtistTopicHistoryCanSeedMusicWithoutFetchingEveryOldVideo() {
        val profile = RecommendationProfile(history = listOf(video("old", "Hello", "Adele - Topic")))
        assertTrue(recommendationQueries("Müzik", 0, profile).first().contains("adele"))
    }

    @Test fun liveFallbackStillUsesTheUsersCategoryInterests() {
        val music = RecommendationProfile(liked = listOf(video("song", "Track", "Artist").copy(isMusic = true, isSong = true)))
        assertTrue(liveFallbackQueries(music).first().contains("music"))
        val gaming = RecommendationProfile(liked = listOf(video("game", "Minecraft gameplay")))
        assertTrue(liveFallbackQueries(gaming).first().contains("gaming"))
    }

    @Test fun recentlyCompletedMusicOutranksAnOldLikedArtist() {
        val recent = video("recent-song", "Hello", "Adele").copy(isMusic = true, isSong = true)
        val old = video("old-song", "Instant Crush", "Daft Punk").copy(isMusic = true, isSong = true)
        val profile = RecommendationProfile(history = listOf(recent), liked = listOf(old), progress = mapOf(recent.id to 100_000L))
        assertTrue(recommendationQueries("Müzik", 0, profile).first().contains("adele"))
    }
    @Test fun musicLabelDoesNotReplaceTheActualArtist() {
        val track = video("label-song", "Adele - Hello", "Music distribution label").copy(isMusic = true)
        assertEquals("adele", recommendationQueries("Müzik", 0, RecommendationProfile(liked = listOf(track))).first())
    }

}
