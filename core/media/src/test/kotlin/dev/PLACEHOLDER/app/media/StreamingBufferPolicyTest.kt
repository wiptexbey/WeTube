package dev.PLACEHOLDER.app.media

import org.junit.Assert.*
import org.junit.Test

class StreamingBufferPolicyTest {
    @Test fun highBitrateBufferHasHeadroomWithoutUnboundedMemory() {
        val normal = streamingBufferPolicy(false)
        val small = streamingBufferPolicy(true)
        // At 25 Mbps the regular buffer can hold at least 30 seconds of 4K content.
        assertTrue(normal.bytes.toLong() * 8 / 25_000_000 >= 30)
        assertTrue(normal.bytes <= 96 * 1024 * 1024)
        assertTrue(small.bytes <= 24 * 1024 * 1024)
        assertTrue(small.maxMs < normal.maxMs)
    }

    @Test fun bufferBytesFollowTheAppMemoryClass() {
        assertEquals(32 * 1024 * 1024, streamingBufferPolicy(false, 128).bytes)
        assertEquals(64 * 1024 * 1024, streamingBufferPolicy(false, 256).bytes)
        assertEquals(96 * 1024 * 1024, streamingBufferPolicy(false, 1024).bytes)
        assertEquals(24 * 1024 * 1024, streamingBufferPolicy(true, 512).bytes)
    }
    @Test fun fasterStartupPreservesTheRecoveryBufferAndMemoryBounds() {
        for (policy in listOf(streamingBufferPolicy(true), streamingBufferPolicy(false))) {
            assertEquals(750, policy.startMs)
            assertEquals(3_000, policy.rebufferMs)
            assertTrue(policy.startMs < policy.rebufferMs && policy.rebufferMs <= policy.minMs)
        }
    }

    @Test fun oldAndRecoverableFailuresNeverCoverANewQueueEntry() {
        val failure = "Connection failed"
        assertNull(visiblePlaybackFailure(true, false, failure))
        assertNull(visiblePlaybackFailure(false, true, failure))
        assertNull(visiblePlaybackFailure(false, false, null))
        assertEquals(failure, visiblePlaybackFailure(false, false, failure))
    }
    @org.junit.Test fun nextSourcePreparationDoesNotCompeteWithOfflineLiveOrShorts() {
        org.junit.Assert.assertTrue(shouldWarmNextMedia(false, false, true, false, false, false, false))
        org.junit.Assert.assertTrue(shouldWarmNextMedia(false, true, false, false, false, false, false))
        org.junit.Assert.assertFalse(shouldWarmNextMedia(false, false, false, false, false, false, false))
        org.junit.Assert.assertFalse(shouldWarmNextMedia(true, true, true, false, true, false, false))
        org.junit.Assert.assertFalse(shouldWarmNextMedia(true, true, true, false, false, true, false))
        org.junit.Assert.assertFalse(shouldWarmNextMedia(true, true, true, false, false, false, true))
        org.junit.Assert.assertFalse(shouldWarmNextMedia(true, true, true, true, false, false, false))
    }
}
