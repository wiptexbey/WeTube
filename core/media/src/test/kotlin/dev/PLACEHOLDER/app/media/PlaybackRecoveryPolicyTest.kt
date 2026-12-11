package dev.PLACEHOLDER.app.media

import androidx.media3.common.PlaybackException
import dev.PLACEHOLDER.app.model.VideoQuality
import org.junit.Assert.*
import org.junit.Test

class PlaybackRecoveryPolicyTest {
    @Test fun fullHdStartsAtTheDeviceCapabilityWithoutRaisingWeakDevices() {
        assertEquals(VideoQuality.P1080, startupPlaybackQuality(VideoQuality.P1080))
        assertEquals(VideoQuality.P720, startupPlaybackQuality(VideoQuality.P720))
        assertEquals(VideoQuality.P480, startupPlaybackQuality(VideoQuality.P480))
    }
    @Test fun transientRetriesAreBoundedAndNeverRetryPermanentResponses() {
        val network = PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
        assertEquals(800L, playbackRetryDelay(network, null, 0))
        assertEquals(3000L, playbackRetryDelay(network, null, 0, handover = true))
        assertEquals(1600L, playbackRetryDelay(network, null, 1))
        assertNull(playbackRetryDelay(network, null, 2))
        assertNotNull(playbackRetryDelay(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 503, 0))
        assertNull(playbackRetryDelay(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 404, 0))
        assertNull(playbackRetryDelay(PlaybackException.ERROR_CODE_DECODING_FAILED, null, 0))
    }
}
