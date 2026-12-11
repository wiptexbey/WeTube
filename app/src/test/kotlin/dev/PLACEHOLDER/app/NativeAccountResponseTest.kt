package dev.PLACEHOLDER.app

import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class NativeAccountResponseTest {
    @org.junit.Test fun cardDurationReadsLabelsAndThumbnailBadgesWithoutReadingTitles() {
        assertEquals(754L, nativeVideoDuration(Json.parseToJsonElement("""{"lengthText":{"simpleText":"12:34"}}""")))
        assertEquals(3723L, nativeVideoDuration(Json.parseToJsonElement("""{"thumbnailOverlays":[{"thumbnailOverlayTimeStatusRenderer":{"text":{"simpleText":"1:02:03"}}}]}""")))
        assertEquals(59L, nativeVideoDuration(Json.parseToJsonElement("""{"thumbnailBadgeViewModel":{"text":"0:59"}}""")))
        assertEquals(0L, nativeVideoDuration(Json.parseToJsonElement("""{"title":{"simpleText":"12:34"}}""")))
        assertEquals(0L, nativeVideoDuration(Json.parseToJsonElement("""{"lengthText":{"simpleText":"1:99"}}""")))
    }
    @Test fun subscriptionAvatarsAreReadDirectlyFromChannelAndGuidePages() {
        val channel = "UC" + "a".repeat(22)
        val page = Json.parseToJsonElement("""{"channelRenderer":{"channelId":"$channel","title":{"simpleText":"A"},"thumbnail":{"thumbnails":[{"url":"https://example.test/small","width":32},{"url":"https://example.test/avatar","width":160}]}}}""")
        assertEquals(mapOf(channel to "https://example.test/avatar"), nativeChannelAvatars(page))
        val guide = Json.parseToJsonElement("""{"guideEntryRenderer":{"entryId":"$channel","thumbnail":{"thumbnails":[{"url":"https://example.test/guide"}]}}}""")
        assertEquals(mapOf(channel to "https://example.test/guide"), nativeChannelAvatars(guide))
        assertTrue(nativeChannelAvatars(Json.parseToJsonElement("""{"guideEntryRenderer":{"entryId":"WL","thumbnail":{"url":"file:///private"}}}""")).isEmpty())
    }

    @Test fun refreshKeepsReturnedVideosEvenIfAlreadySeenButPaginationDoesNotDuplicateThem() {
        val video = dev.PLACEHOLDER.app.model.VideoItem("id", "Title", "Channel", "https://example.test/video")
        assertEquals(listOf(video), homeResultItems(emptyList(), listOf(video), false))
        assertTrue(homeResultItems(emptyList(), listOf(video), true).isEmpty())
        assertEquals(listOf(video), homeResultItems(listOf(video), emptyList(), true))
    }

    @Test fun refreshAdvancesPastThePreviousPageUnlessInterestsChanged() {
        val cursor = HomeCursor("cached", "WEB", null, 1)
        assertNull(initialHomeToken(false, true, false, "next", cursor))
        assertNull(initialHomeToken(false, false, true, "next", cursor))
        assertNull(initialHomeToken(false, true, true, "next", cursor))
        assertNull(initialHomeToken(false, true, false, "next", null))
        assertEquals("next", initialHomeToken(true, false, false, "next", cursor))
        assertEquals("cached", initialHomeToken(false, false, false, "next", cursor))
    }

    @Test fun musicHomeParsesSongsAndUsesOnlyTheOuterContinuation() {
        val response = Json.parseToJsonElement("""{"responseContext":{"visitorData":"music-visitor"},"contents":{"singleColumnBrowseResultsRenderer":{"tabs":[{"tabRenderer":{"selected":true,"content":{"sectionListRenderer":{
          "contents":[{"musicCarouselShelfRenderer":{"continuations":[{"nextContinuationData":{"continuation":"wrong-carousel"}}],"contents":[
            {"musicTwoRowItemRenderer":{"title":{"runs":[{"text":"Song A"}]},"subtitle":{"runs":[{"text":"Song"},{"text":" • "},{"text":"Artist A","navigationEndpoint":{"browseEndpoint":{"browseId":"UCaaaaaaaaaaaaaaaaaaaaaa"}}}]},"navigationEndpoint":{"watchEndpoint":{"videoId":"abcdefghijk"}},"thumbnailRenderer":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"https://example.test/cover","width":120}]}}}}},
            {"musicTwoRowItemRenderer":{"title":{"runs":[{"text":"A playlist"}]},"navigationEndpoint":{"browseEndpoint":{"browseId":"PLtest"}}}},
            {"musicResponsiveListItemRenderer":{"playlistItemData":{"videoId":"lmnopqrstuv"},"flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Song B"}]}}},{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Artist B"}]}}}]}}
          ]}}],"continuations":[{"nextContinuationData":{"continuation":"music-next"}}]
        }}}}]}}}""")
        val page = nativeMusicHomePage(response)
        assertTrue(page.videos.all { it.isMusic })
        assertEquals(listOf("abcdefghijk", "lmnopqrstuv"), page.videos.map { it.id })
        assertEquals("Artist A", page.videos.first().channel)
        assertEquals("https://example.test/cover", page.videos.first().thumbnailUrl)
        assertEquals("music-next", page.token)
        assertEquals("music-visitor", page.visitor)
    }
    @Test fun musicContinuationRejectsInvalidIdsAndUnplayableAlbums() {
        val response = Json.parseToJsonElement("""{"continuationContents":{"sectionListContinuation":{"contents":[
          {"musicTwoRowItemRenderer":{"title":"Invalid","navigationEndpoint":{"watchEndpoint":{"videoId":"not-an-id"}}}},
          {"musicTwoRowItemRenderer":{"title":"Album","navigationEndpoint":{"browseEndpoint":{"browseId":"MPRE123"}}}},
          {"musicTwoRowItemRenderer":{"title":"Next song","navigationEndpoint":{"watchEndpoint":{"videoId":"abcdefghijk"}}}}
        ]}}}""")
        assertEquals(listOf("abcdefghijk"), nativeMusicHomePage(response).videos.map { it.id })
        assertNull(nativeMusicHomePage(response).token)
    }
    @Test fun homeRetainsPublicationAndPrefersTheFeedContinuationOverNestedShelves() {
        val response = Json.parseToJsonElement("""{"contents":{"sectionListRenderer":{
            "contents":[{"videoRenderer":{"videoId":"abcdefghijk","title":"Video","publishedTimeText":{"simpleText":"2 gün önce"}}},
            {"shelfRenderer":{"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"shelf-only"}}}}}],
            "continuations":[{"nextContinuationData":{"continuation":"feed-page"}}]
        }}}""")
        val page = nativeHomePage(response)
        assertEquals("feed-page", page.token)
        assertEquals("2 gün önce", page.videos.single().publishedText)
    }
    @Test fun homeReadsTheContinuationContentsEnvelope() {
        val response = Json.parseToJsonElement("""{"continuationContents":{"richGridContinuation":{"contents":[
            {"videoRenderer":{"videoId":"abcdefghijk","title":"Next page"}},
            {"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"next-batch"}}}}
        ]}}}""")
        val page = nativeHomePage(response)
        assertEquals(listOf("abcdefghijk"), page.videos.map { it.id })
        assertEquals("next-batch", page.token)
    }
    @Test fun homeUsesTheSelectedFeedAndItsContinuationInsteadOfSidebarContent() {
        val response = Json.parseToJsonElement("""{"responseContext":{"visitorData":"visitor-context"},
            "sidebar":{"videoRenderer":{"videoId":"xxxxxxxxxxx","title":"Sidebar"},"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"wrong"}}}},
            "contents":{"twoColumnBrowseResultsRenderer":{"tabs":[{"tabRenderer":{"selected":true,"content":{"richGridRenderer":{"contents":[
                {"videoRenderer":{"videoId":"abcdefghijk","title":"Personalized"}},
                {"continuationItemViewModel":{"continuationCommand":{"continuationCommand":{"token":"next-personalized"}}}}
            ]}}}}]}}}""")
        val page = nativeHomePage(response)
        assertEquals(listOf("abcdefghijk"), page.videos.map { it.id })
        assertEquals("next-personalized", page.token)
        assertEquals("visitor-context", page.visitor)
        assertTrue(freshAccountHome(page.videos, setOf("abcdefghijk")).isEmpty())
    }

    @Test fun homeReadsReloadCommandsAndRejectsExpiredOrUnsafeCursors() {
        val response = Json.parseToJsonElement("""{"onResponseReceivedActions":[{"reloadContinuationItemsCommand":{"targetId":"browse-feed","continuationItems":[
            {"videoRenderer":{"videoId":"abcdefghijk","title":"New batch"}}
        ]}}]}""")
        assertEquals(listOf("abcdefghijk"), nativeHomePage(response).videos.map { it.id })
        val cursor = HomeCursor("next", "WEB", "visitor", 1000)
        assertEquals(cursor, usableHomeCursor(cursor, 1001))
        assertNull(usableHomeCursor(cursor, 1000 + 15 * 60_000))
        assertNull(usableHomeCursor(cursor.copy(client = "OTHER"), 1001))
        assertNull(usableHomeCursor(cursor.copy(visitor = "bad\nheader"), 1001))
    }

    @Test fun playlistPagingDoesNotFollowASidebarRecommendationToken() {
        val data = Json.parseToJsonElement("""{"sidebar":{"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"recommendations"}}}},
            "contents":{"playlistVideoListRenderer":{"contents":[{"continuationItemViewModel":{"continuationCommand":{"continuationCommand":{"token":"older-likes"}}}}]}}}""")
        assertEquals("older-likes", nativePlaylistContinuation(data))
    }

    @Test fun likedPanelKeepsShortsAndModernContinuationWithoutRecommendations() {
        val data = Json.parseToJsonElement("""{"contents":{"playlistPanelRenderer":{"playlistId":"LL","contents":[
            {"playlistPanelVideoRenderer":{"videoId":"abcdefghijk","title":{"simpleText":"Old like"}}},
            {"shortsLockupViewModel":{"onTap":{"innertubeCommand":{"reelWatchEndpoint":{"videoId":"lmnopqrstuv"}}},"overlayMetadata":{"primaryText":{"content":"Liked Short"}}}},
            {"reelItemRenderer":{"videoId":"01234567890","headline":{"simpleText":"Another Short"}}},
            {"continuationItemViewModel":{"continuationCommand":{"continuationCommand":{"token":"older-likes"}}}}
        ]}},"sidebar":{"videoRenderer":{"videoId":"xxxxxxxxxxx","title":"Unrelated"}}}""")
        assertEquals(listOf("abcdefghijk", "lmnopqrstuv", "01234567890"), nativePlaylistVideos(data).map { it.id })
        val panel = requireNotNull(nativeLikedPlaylistPanel(data))
        val videos = nativePlaylistVideos(panel)
        assertEquals(listOf("abcdefghijk", "lmnopqrstuv", "01234567890"), videos.map { it.id })
        assertTrue(videos[1].isShort)
        assertTrue(videos[2].isShort)
        assertEquals("older-likes", nativeContinuation(panel))
        assertNull(nativeLikedPlaylistPanel(Json.parseToJsonElement("""{"playlistPanelRenderer":{"playlistId":"RDmix","contents":[]}}""")))
    }

    @Test fun profileUsesOnlyTheSelectedAccountAndItsPhoto() {
        val data = Json.parseToJsonElement("""{"items":[
            {"accountName":{"simpleText":"Other"},"accountPhoto":{"thumbnails":[{"url":"https://example.com/other.jpg"}]}},
            {"accountName":{"simpleText":"Mine"},"isSelected":true,"channelHandle":{"simpleText":"@mine"},"accountPhoto":{"thumbnails":[{"url":"https://example.com/small.jpg","width":32},{"url":"https://example.com/profile.jpg","width":96}]}}
        ]}""")
        assertEquals(NativeAccountProfile("Mine", "https://example.com/profile.jpg", "@mine"), nativeAccountProfile(data))
    }

    @Test fun profileRejectsAmbiguousAccountsAndUnsafePhotoUrls() {
        assertNull(nativeAccountProfile(Json.parseToJsonElement("""{"items":[{"accountName":"A"},{"accountName":"B"}]}""")))
        val profile = nativeAccountProfile(Json.parseToJsonElement("""{"accountName":"A","accountPhoto":{"thumbnails":[{"url":"file:///private.jpg"}]}}"""))
        assertNull(profile?.photo)
    }

    @Test fun readsPlaylistLinksCarriedByAWatchEndpoint() {
        val data = Json.parseToJsonElement("""{"lockupViewModel":{"contentType":"LOCKUP_CONTENT_TYPE_PLAYLIST",
            "metadata":{"lockupMetadataViewModel":{"title":{"content":"Playlist"}}},
            "rendererContext":{"commandContext":{"onTap":{"innertubeCommand":{"watchEndpoint":{"videoId":"abcdefghijk","playlistId":"PLwatch"}}}}}}}""")
        assertEquals(mapOf("PLwatch" to "Playlist"), nativeAccountEntries(data, true))
    }

    @Test fun readsLibraryPlaylistTilesAndGuideLinksWithoutChannelEntries() {
        val data = Json.parseToJsonElement("""{"items":[
            {"tileRenderer":{"contentType":"TILE_CONTENT_TYPE_PLAYLIST","onSelectCommand":{"browseEndpoint":{"browseId":"VLPLabc"}},"metadata":{"tileMetadataRenderer":{"title":{"simpleText":"List"}}}}},
            {"guideEntryRenderer":{"formattedTitle":{"simpleText":"Liked"},"navigationEndpoint":{"browseEndpoint":{"browseId":"VLLLactual"}}}},
            {"guideEntryRenderer":{"title":"Home","navigationEndpoint":{"browseEndpoint":{"browseId":"FEwhat_to_watch"}}}}
        ]}""")
        assertEquals(mapOf("PLabc" to "List", "LLactual" to "Liked"), nativeAccountEntries(data, true))
        assertEquals("LLactual", nativeLikedPlaylistId(data))
    }

    @Test fun neverConstructsALikedPlaylistFromAChannelOrAcceptsAnInvalidLink() {
        val data = Json.parseToJsonElement("""{"items":[{"browseEndpoint":{"browseId":"UCabcdefghijklmnopqrstuv"}},
            {"browseEndpoint":{"browseId":"VLLL/invalid"}}]}""")
        assertNull(nativeLikedPlaylistId(data))
    }

    @Test fun modernPlaylistContentsDoNotDisappearOrIncludeTheSidebar() {
        val data = Json.parseToJsonElement("""{"contents":{"twoColumnBrowseResultsRenderer":{
            "tabs":[{"tabRenderer":{"selected":true,"content":{"richGridRenderer":{"contents":[
                {"richItemRenderer":{"content":{"lockupViewModel":{"contentId":"abcdefghijk","contentType":"LOCKUP_CONTENT_TYPE_VIDEO","metadata":{"lockupMetadataViewModel":{"title":{"content":"Liked"}}}}}}}
            ]}}}}],
            "secondaryContents":{"compactVideoRenderer":{"videoId":"lmnopqrstuv","title":"Recommendation"}}
        }}}""")
        assertEquals(listOf("abcdefghijk"), nativePlaylistVideos(data).map { it.id })
    }

    @Test fun readsPlaylistNavigationWithoutRequiringAContentIdOrDoublingTheVlPrefix() {
        val data = Json.parseToJsonElement("""{"items":[
            {"lockupViewModel":{"contentType":"LOCKUP_CONTENT_TYPE_PLAYLIST","metadata":{"lockupMetadataViewModel":{"title":{"content":"My list"}}},"rendererContext":{"commandContext":{"onTap":{"innertubeCommand":{"watchPlaylistEndpoint":{"playlistId":"PLexample"}}}}}}},
            {"compactPlaylistRenderer":{"title":{"simpleText":"Other"},"navigationEndpoint":{"browseEndpoint":{"browseId":"VLPLother"}}}}
        ]}""")
        assertEquals(mapOf("PLexample" to "My list", "PLother" to "Other"), nativeAccountEntries(data, true))
    }
    @Test fun privatePlaylistParsingKeepsMembershipIdsAndExcludesRecommendations() {
        val response = Json.parseToJsonElement("""{"contents":[
            {"playlistVideoRenderer":{"videoId":"abcdefghijk","setVideoId":"membership-token","title":{"simpleText":"Saved"}}},
            {"compactVideoRenderer":{"videoId":"lmnopqrstuv","title":{"simpleText":"Recommended"}}}
        ]}""")
        assertEquals(listOf("abcdefghijk"), nativePlaylistVideos(response).map { it.id })
        assertEquals(mapOf("abcdefghijk" to "membership-token"), nativePlaylistSetIds(response))
        assertTrue(isAccountPlaylistId("LL"))
        assertTrue(isAccountPlaylistId("WL"))
        assertTrue(isAccountPlaylistId("PLabcdefghijk"))
        assertFalse(isAccountPlaylistId("../../accounts"))
        assertFalse(isAccountPlaylistId("https://example.test/playlist"))
    }
    @Test fun keepsChannelIdentityAndAvatarSeparateFromTheVideoThumbnail() {
        val channel = "UC" + "a".repeat(22)
        val data = Json.parseToJsonElement("""{"lockupViewModel":{
            "contentId":"abcdefghijk","contentType":"LOCKUP_CONTENT_TYPE_VIDEO",
            "contentImage":{"thumbnailViewModel":{"image":{"sources":[{"url":"https://i.ytimg.com/cover.jpg","width":640}]}}},
            "metadata":{"lockupMetadataViewModel":{"title":{"content":"Video"},
                "image":{"decoratedAvatarViewModel":{"avatar":{"avatarViewModel":{"image":{"sources":[{"url":"https://yt3.ggpht.com/avatar.jpg","width":88}]}}}}},
                "metadata":{"contentMetadataViewModel":{"metadataRows":[{"metadataParts":[{"text":{"content":"Author","commandRuns":[{"onTap":{"innertubeCommand":{"browseEndpoint":{"browseId":"$channel"}}}}]}}]}]}}
            }}
        }}""")
        val video = nativeHistoryEntries(data).single()
        assertEquals("Author", video.channel)
        assertEquals("https://www.youtube.com/channel/$channel", video.channelUrl)
        assertEquals("https://yt3.ggpht.com/avatar.jpg", video.channelAvatarUrl)
        assertEquals("https://i.ytimg.com/cover.jpg", video.thumbnailUrl)
        assertEquals(channel, accountChannelId(video.channelUrl))
        assertNull(accountChannelId("https://youtube.com.evil.test/channel/$channel"))
    }
    @Test fun followsOnlyBrowseRedirectsAndKeepsTheirRequiredParameters() {
        val data = Json.parseToJsonElement("""{"onResponseReceivedActions":[{"navigateAction":{"endpoint":{"browseEndpoint":{"browseId":"FEchannels","params":"server-required","extra":"drop"}}}}]}""")
        assertEquals(Json.parseToJsonElement("""{"browseId":"FEchannels","params":"server-required"}"""), nativeBrowseRedirect(data))
        assertNull(nativeBrowseRedirect(Json.parseToJsonElement("""{"navigateAction":{"endpoint":{"urlEndpoint":{"url":"https://evil.test"}}}}""")))
    }
    @Test fun clientFallbackIsLimitedToBadRequestsAndNeverRepeatsAuthorizationFailures() {
        assertTrue(retryNativeAccountRead(400, true))
        assertFalse(retryNativeAccountRead(400, false))
        assertFalse(retryNativeAccountRead(401, true))
        assertFalse(retryNativeAccountRead(403, true))
        assertFalse(retryNativeAccountRead(null, true))
    }
    @Test fun acceptsOnlyAnUnambiguousActiveAccount() {
        val valid = Json.parseToJsonElement("""{"contents":[{"accountItem":{"accountName":{"runs":[{"text":"Kanal"}]},"isSelected":true}}]}""")
        assertEquals("Kanal", nativeAccountTitle(valid))
        assertNull(nativeAccountTitle(Json.parseToJsonElement("""{"loggedOut":true,"accountName":{"simpleText":"Anonim"}}""")))
        assertNull(nativeAccountTitle(Json.parseToJsonElement("""{"items":[{"accountName":"A"},{"accountName":"B"}]}""")))
        assertNull(nativeAccountTitle(Json.parseToJsonElement("""{"error":{"message":"Forbidden"}}""")))
    }

    @Test fun extractsSubscriptionsWithoutTreatingVideoOwnersAsSubscriptions() {
        val id = "UC" + "a".repeat(22)
        val response = Json.parseToJsonElement("""{"contents":[{"channelRenderer":{"channelId":"$id","title":{"simpleText":"Takip"}}},{"videoRenderer":{"channelId":"UCbbbbbbbbbbbbbbbbbbbbbb","title":"Video"}},{"channelRenderer":{"channelId":"invalid","title":"X"}}],"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"next-page"}}}}""")
        assertEquals(mapOf(id to "Takip"), nativeAccountEntries(response, playlists = false))
        assertEquals("next-page", nativeContinuation(response))
        assertTrue(nativeAccountEntries(response, playlists = true).isEmpty())
    }

    @Test fun readsHistoryFromVideoAndTvTileRenderers() {
        val response = Json.parseToJsonElement("""
            {"contents":[
              {"videoRenderer":{"videoId":"abcdefghijk","title":{"runs":[{"text":"First"}]},"ownerText":{"simpleText":"Channel"}}},
              {"tileRenderer":{"contentType":"TILE_CONTENT_TYPE_VIDEO","onSelectCommand":{"watchEndpoint":{"videoId":"lmnopqrstuv"}},"metadata":{"tileMetadataRenderer":{"title":{"simpleText":"Second"}}}}},
              {"tileRenderer":{"contentType":"TILE_CONTENT_TYPE_CHANNEL","contentId":"01234567890","title":"Not a video"}}
            ]}
        """.trimIndent())
        val videos = nativeHistoryEntries(response)
        assertEquals(listOf("abcdefghijk", "lmnopqrstuv"), videos.map { it.id })
        assertEquals(listOf("First", "Second"), videos.map { it.title })
        assertEquals("Channel", videos.first().channel)
    }

    @Test fun guideReadsBothSubscriptionAndOrdinaryChannelSections() {
        val id = "UC" + "a".repeat(22)
        val other = "UC" + "b".repeat(22)
        val response = Json.parseToJsonElement("""
            {"items":[
              {"guideSubscriptionsSectionRenderer":{"items":[{"guideEntryRenderer":{"entryId":"$id","formattedTitle":{"simpleText":"Following"}}}]}},
              {"guideSectionRenderer":{"items":[{"guideEntryRenderer":{"entryId":"$other","formattedTitle":{"simpleText":"Other"}}}]}},
              {"guideSectionRenderer":{"items":[{"guideEntryRenderer":{"entryId":"FEhistory"}},{"guideEntryRenderer":{"entryId":"UCcccccccccccccccccccccc","formattedTitle":{"simpleText":"Own channel"}}}]}},
              {"guideEntryRenderer":{"entryId":"FEhistory","formattedTitle":{"simpleText":"History"}}}
            ]}
        """.trimIndent())
        assertEquals(mapOf(id to "Following", other to "Other"), nativeGuideSubscriptions(response))
        assertNull(nativeGuideSubscriptions(Json.parseToJsonElement("""{"items":[]}""")))
    }

    @Test fun unknownRatingIsNotAssumedToBeAnUnlikedVideo() {
        assertNull(nativeLikeStatus(Json.parseToJsonElement("{}")))
        assertEquals(true, nativeLikeStatus(Json.parseToJsonElement("""{"button":{"likeStatus":"LIKE"}}""")))
        assertEquals(false, nativeLikeStatus(Json.parseToJsonElement("""{"likeStatus":"INDIFFERENT"}""")))
    }

    @Test fun commentParamsMatchTheVerifiedProtobufWireFormat() {
        val encoded = nativeCommentParams("abcdefghijk")
        val decoded = java.util.Base64.getDecoder().decode(java.net.URLDecoder.decode(encoded, "UTF-8"))
        assertArrayEquals(byteArrayOf(0x12, 11) + "abcdefghijk".toByteArray() + byteArrayOf(0x2a, 0, 0x50, 7), decoded)
        assertThrows(IllegalArgumentException::class.java) { nativeCommentParams("invalid") }
    }
    @Test fun musicPlayOverlaysAreSongsButPodcastEpisodesAreExcluded() {
        val response = Json.parseToJsonElement("""{"continuationContents":{"sectionListContinuation":{"contents":[
          {"musicTwoRowItemRenderer":{"title":"Song with play overlay","overlay":{"musicItemThumbnailOverlayRenderer":{"content":{"musicPlayButtonRenderer":{"playNavigationEndpoint":{"watchEndpoint":{"videoId":"abcdefghijk","watchEndpointMusicSupportedConfigs":{"watchEndpointMusicConfig":{"musicVideoType":"MUSIC_VIDEO_TYPE_ATV"}}}}}}}}}},
          {"musicTwoRowItemRenderer":{"title":"Podcast","navigationEndpoint":{"watchEndpoint":{"videoId":"lmnopqrstuv","watchEndpointMusicSupportedConfigs":{"watchEndpointMusicConfig":{"musicVideoType":"MUSIC_VIDEO_TYPE_PODCAST_EPISODE"}}}}}}
        ]}}}""")
        val songs = nativeMusicHomePage(response).videos
        assertEquals(listOf("abcdefghijk"), songs.map { it.id })
        assertTrue(songs.single().isMusic)
    }

    @Test fun explicitMusicTypeIsPreservedWithoutTreatingPodcastsAsSongs() {
        val items = nativeHistoryEntries(Json.parseToJsonElement("""{"contents":[
          {"videoRenderer":{"videoId":"abcdefghijk","title":{"simpleText":"Song"},"navigationEndpoint":{"watchEndpoint":{"musicVideoType":"MUSIC_VIDEO_TYPE_ATV"}}}},
          {"videoRenderer":{"videoId":"lmnopqrstuv","title":{"simpleText":"Conversation"},"navigationEndpoint":{"watchEndpoint":{"musicVideoType":"MUSIC_VIDEO_TYPE_PODCAST_EPISODE"}}}}
        ]}"""))
        assertTrue(items[0].isMusic)
        assertTrue(items[0].isSong)
        assertFalse(items[1].isMusic)
        assertEquals(listOf("lmnopqrstuv"), dev.PLACEHOLDER.app.data.repository.generalFeedVideos(items).map { it.id })
    }
}
