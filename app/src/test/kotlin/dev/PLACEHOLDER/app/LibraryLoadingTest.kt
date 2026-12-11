package dev.PLACEHOLDER.app

import org.junit.Assert.*
import org.junit.Test

class LibraryLoadingTest {
    @org.junit.Test fun partialCollectionsCannotClaimThatAnUnloadedVideoIsAbsent() {
        val video = dev.PLACEHOLDER.app.model.VideoItem("abcdefghijk", "Video", "Channel", "https://www.youtube.com/watch?v=abcdefghijk")
        org.junit.Assert.assertFalse(canToggleFromCollection(AccountCollection(), video.id))
        org.junit.Assert.assertFalse(canToggleFromCollection(AccountCollection(loaded = true, token = "next"), video.id))
        org.junit.Assert.assertFalse(canToggleFromCollection(AccountCollection(loaded = true, videos = listOf(video)), video.id))
        org.junit.Assert.assertTrue(canToggleFromCollection(AccountCollection(loaded = true), video.id))
        org.junit.Assert.assertTrue(canToggleFromCollection(AccountCollection(loaded = true, token = "next", videos = listOf(video), setIds = mapOf(video.id to "entry")), video.id))
    }

    @Test fun showsSkeletonOnlyForAnActualRequestWithNoExistingVideos() {
        assertTrue(showLibrarySkeleton(true, 0, 0))
        assertFalse(showLibrarySkeleton(false, 0, 0))
        assertFalse(showLibrarySkeleton(true, 10, 0))
        assertFalse(showLibrarySkeleton(true, 0, 10))
        assertFalse(showLibrarySkeleton(false, 10, 10))
    }
}
