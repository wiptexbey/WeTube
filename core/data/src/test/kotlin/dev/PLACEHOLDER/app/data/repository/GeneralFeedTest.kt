package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.*
import org.junit.Assert.*
import org.junit.Test

class GeneralFeedTest {
    @Test fun unmarkedGenreTracksAreCheckedButActualDocumentariesRemainEligible() = kotlinx.coroutines.test.runTest {
        val track = video("slavic", "Slavic warrior", "Unmarked artist")
        val phonk = video("phonk", "Midnight Phonk", "Unknown creator")
        val channelHint = video("song", "New release", "Slavic Music")
        val documentary = video("history", "Slavic history documentary", "History")
        val checked = mutableListOf<String>()
        val result = verifyGeneralMusic(listOf(track, phonk, channelHint, documentary)) {
            checked.add(it.id)
            if (it.id == "history") 27 else 10
        }
        assertEquals(setOf("slavic", "phonk", "song", "history"), checked.toSet())
        assertEquals(listOf("history"), result.map { it.id })
    }

    @Test fun accidentalForeignWatchDoesNotUnlockOtherCreators() {
        val old = video("old", "한국 일상", "Old creator")
        val other = video("other", "한국 과학", "Another creator")
        val latin = video("normal", "Uzay bilimi", "Bilim")
        assertEquals(listOf(latin), generalDiscoveryCandidates(listOf(other, latin), RecommendationProfile(history = listOf(old)), "tr"))
        val originalLocale = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr"))
            assertTrue(generalRecommendationProfile(RecommendationProfile(history = listOf(old))).history.isEmpty())
        } finally { java.util.Locale.setDefault(originalLocale) }
        assertEquals(listOf(old), generalDiscoveryCandidates(listOf(old, other), RecommendationProfile(liked = listOf(old)), "tr"))
        assertEquals(listOf(other), generalDiscoveryCandidates(listOf(other), RecommendationProfile(), "ko"))
    }

    @Test fun shortsNeverEnterGeneralRecommendationsEvenWithIncompleteFlags() {
        val short = video("flag").copy(isShort = true)
        val link = video("link").copy(url = "https://www.youtube.com/shorts/12345678901")
        val tag = video("tag", "Komik anlar #shorts")
        val normal = video("normal").copy(durationSeconds = 420)
        val items = listOf(short, link, tag, normal)
        assertEquals(listOf(normal), generalFeedVideos(items))
        assertEquals(listOf(normal), generalDiscoveryCandidates(items, RecommendationProfile(), "tr"))
        assertFalse(matchesRecommendationCategory(short, "Tümü"))
        assertFalse(matchesRecommendationCategory(tag, "Oyun"))
    }

    @Test fun narrowSubjectCannotFillAPageOrRepeatAcrossPageBoundaries() {
        val fps = (0..9).map { video("fps$it", "${60 + it} FPS farkı", "Creator$it") }
        val unrelated = video("travel", "Kapadokya balon gezisi", "Traveller")
        val first = diverseGeneralTopics(fps + unrelated)
        assertEquals(listOf("fps0", "fps1", "travel"), first.map { it.id })
        val next = diverseGeneralTopics(fps.drop(2) + unrelated, first.take(2))
        assertEquals(listOf("travel"), next.map { it.id })
        assertEquals(1, diverseGeneralTopics(listOf(video("space", "Uzay teleskobu", "Astronomy")), first).size)
    }

    @Test fun oneInterestStillGetsADifferentDiscoverySource() {
        val profile = RecommendationProfile(liked = listOf(video("fps", "FPS farkı", "Tech")))
        val queries = recommendationQueries("Tümü", 0, profile)
        assertEquals(2, queries.distinct().size)
        assertTrue(queries.first().contains("fps", true))
        assertFalse(queries.last().contains("fps", true))
        assertFalse(recommendationQueries("Tümü", 4, profile).first().contains("fps", true))
    }

    private fun video(id: String, title: String = "Science documentary", channel: String = "Science") =
        VideoItem(id, title, channel, "https://example.test/$id")
    @Test fun songsAreExcludedFromGeneralFeedButNotFromMusic() {
        val song = video("song").copy(isMusic = true, isSong = true)
        val videos = listOf(video("normal"), song, video("topic", channel = "Artist - Topic"),
            video("audio", title = "Artist - Song (Official Audio)"), video("category").copy(contentCategoryId = 10))
        assertEquals(listOf("normal"), generalFeedVideos(videos).map { it.id })
        assertFalse(matchesRecommendationCategory(song, "Tümü"))
        assertTrue(matchesRecommendationCategory(song, "Müzik"))
        assertTrue(matchesRecommendationCategory(video("discussion", "Why music makes us happy"), "Tümü"))
    }
    @Test fun knownSongsAreRemovedEvenIfNewCardsLackMusicMetadata() {
        val song = video("known", channel = "Artist").copy(isMusic = true)
        val profile = RecommendationProfile(liked = listOf(song))
        assertEquals(listOf("normal"), generalFeedVideos(listOf(video("known"), video("normal")), profile).map { it.id })
        val queries = recommendationQueries("Tümü", 0, profile)
        assertFalse(queries.any { it.contains("Science documentary", true) })
    }
    @Test fun musicLikesDoNotPromoteNewUnmarkedTracksOrForeignUnrelatedVideos() {
        val song = video("old-song", "Artist - Song", "Artist - Topic").copy(isMusic = true)
        val science = video("science", "Space telescope discoveries", "Research")
        val profile = RecommendationProfile(liked = List(20) { song.copy(id = "song$it") }, history = listOf(science))
        val result = rankGeneralRecommendations(listOf(video("new-song", "A new track", "Artist"),
            video("korean", "한국 일상 브이로그", "일상"), video("related", "Space telescope science", "Research"),
            video("other", "Cooking potatoes", "Kitchen")), profile)
        assertEquals("related", result.first().id)
        assertFalse(result.any { it.id in setOf("new-song", "korean") })
        assertTrue(generalRecommendationProfile(profile).liked.isEmpty())
    }
    @Test fun foreignCreatorsRemainEligibleWhenTheUserAlreadyFollowsThem() {
        val candidate = video("korean", "한국 과학", "과학").copy(channelUrl = "https://example.test/channel/science")
        assertEquals(listOf(candidate), generalDiscoveryCandidates(listOf(candidate),
            RecommendationProfile(followed = setOf(candidate.channelUrl!!))))
    }
    @Test fun suspiciousTracksUseActualCategoryAndFailedChecksNeverLeakMusic() = kotlinx.coroutines.test.runTest {
        val result = verifyGeneralMusic(listOf(video("song", "Artist - Track"), video("documentary", "Space - A documentary"),
            video("failed", "Artist - Unknown"), video("normal"))) {
            when (it.id) { "song" -> 10; "documentary" -> 28; else -> error("network") }
        }
        assertEquals(listOf("documentary", "normal"), result.map { it.id })
        assertEquals(28, result.first().contentCategoryId)
    }
}
