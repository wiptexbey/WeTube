package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.database.DownloadRecord
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.navigation.downloadFraction
import dev.PLACEHOLDER.app.navigation.descriptionLinks
import androidx.compose.ui.graphics.Color
import org.junit.Assert.*
import org.junit.Test

class DownloadUiTest {
    @Test fun downloadDefaultsToBestSupportedVideoAndLabelsAudioClearly() {
        assertEquals(1080, dev.PLACEHOLDER.app.navigation.recommendedDownloadQuality(listOf(-1, 360, 1080, 720)))
        assertEquals(720, dev.PLACEHOLDER.app.navigation.recommendedDownloadQuality(listOf(-1, 720, 480)))
        assertEquals(-1, dev.PLACEHOLDER.app.navigation.recommendedDownloadQuality(listOf(-1)))
        assertEquals(0, dev.PLACEHOLDER.app.navigation.recommendedDownloadQuality(emptyList()))
        assertEquals("Ses", dev.PLACEHOLDER.app.navigation.downloadLabel(-1))
    }
    @Test fun removingConfirmedPlaylistEntryKeepsOtherEntriesAndPagination() {
        val first = VideoItem("abcdefghijk", "First", "Channel", "https://example.org/1")
        val second = first.copy(id = "lmnopqrstuv")
        val collection = AccountCollection(videos = listOf(first, second), token = "next", loaded = true,
            setIds = mapOf(first.id to "one", second.id to "two"))
        val updated = collection.withoutVideo(first.id)
        assertEquals(listOf(second), updated.videos)
        assertEquals(mapOf(second.id to "two"), updated.setIds)
        assertEquals("next", updated.token)
        assertTrue(updated.loaded)
        assertEquals(collection, collection.withoutVideo("absent"))
    }

    @Test fun progressHandlesUnknownSizeAndClampsFinalBytes() {
        assertNull(downloadFraction(DownloadRecord("a")))
        assertEquals(0.5f, downloadFraction(DownloadRecord("a", downloadedBytes = 50, totalBytes = 100))!!, 0.001f)
        assertEquals(1f, downloadFraction(DownloadRecord("a", downloadedBytes = 150, totalBytes = 100))!!, 0.001f)
        assertEquals(1f, downloadFraction(DownloadRecord("a", state = "COMPLETE"))!!, 0.001f)
    }
    @Test fun addingWatchLaterDoesNotRequireDownloadingAnUnloadedLibrary() {
        val video = VideoItem("abcdefghijk", "Title", "Channel", "https://example.org")
        assertFalse(watchLaterNeedsEntryRead(null, video.id))
        assertFalse(watchLaterNeedsEntryRead(AccountCollection(token = "next"), video.id))
        assertTrue(watchLaterNeedsEntryRead(AccountCollection(videos = listOf(video)), video.id))
        assertFalse(watchLaterNeedsEntryRead(AccountCollection(videos = listOf(video), setIds = mapOf(video.id to "entry")), video.id))
    }
    @Test fun playlistEditsAcceptActionReceiptsButNeverExplicitRejections() {
        fun accepted(json: String) = playlistEditConfirmed(kotlinx.serialization.json.Json.parseToJsonElement(json))
        assertTrue(accepted("""{"status":"STATUS_SUCCEEDED"}"""))
        assertTrue(accepted("""{"actions":[{"playlistEditAction":{}}]}"""))
        assertTrue(accepted("""{"playlistEditResults":[{"playlistEditVideoAddedResultData":{"videoId":"abcdefghijk"}}]}"""))
        assertFalse(accepted("""{"status":"STATUS_FAILED","actions":[{}]}"""))
        assertFalse(accepted("""{"error":{},"actions":[{}]}"""))
        assertFalse(accepted("""{"responseContext":{}}"""))
    }

    @Test fun descriptionLinksKeepTextAndOnlyLinkWebAddresses() {
        val text = "Site https://example.org/test. Mail mailto:user@example.org"
        val result = descriptionLinks(text, Color.White) {}
        assertEquals(text, result.text)
        val links = result.getLinkAnnotations(0, result.length)
        assertEquals(1, links.size)
        assertEquals("https://example.org/test", result.text.substring(links.single().start, links.single().end))
    }
    @Test fun downloadControlsRemainAvailableThroughFinalizingAndResume() {
        for (state in listOf("QUEUED", "RUNNING", "FINALIZING"))
            assertEquals(dev.PLACEHOLDER.app.navigation.DownloadTransferAction.PAUSE, dev.PLACEHOLDER.app.navigation.downloadTransferAction(state))
        for (state in listOf("PAUSED", "FAILED"))
            assertEquals(dev.PLACEHOLDER.app.navigation.DownloadTransferAction.RESUME, dev.PLACEHOLDER.app.navigation.downloadTransferAction(state))
        assertNull(dev.PLACEHOLDER.app.navigation.downloadTransferAction("COMPLETE"))
    }
}
