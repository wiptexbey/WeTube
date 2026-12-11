package dev.PLACEHOLDER.app.data.library

import dev.PLACEHOLDER.app.data.download.ResumeMetadata
import dev.PLACEHOLDER.app.data.download.downloadableHeights
import dev.PLACEHOLDER.app.data.download.selectDownload
import dev.PLACEHOLDER.app.model.AudioTrack
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.VideoTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class DownloadSelectionTest {
    @Test fun appLanguageWinsOverBitrateAndOriginalMuxedAudio() {
        val english = AudioTrack("https://media.test/en", "audio/mp4", 256000, language = "en", original = true)
        val turkish = AudioTrack("https://media.test/tr", "audio/mp4", 96000, language = "tr")
        val muxed = track(720, videoOnly = false)
        val plan = PlaybackPlan(video, listOf(track(720), muxed), listOf(english, turkish))
        assertEquals(turkish, selectDownload(plan, 720, language = "tr-TR").audio)
        assertEquals(turkish, dev.PLACEHOLDER.app.data.download.audioDownloadSource(plan, "tr-TR"))
        assertEquals(english, dev.PLACEHOLDER.app.data.download.audioDownloadSource(plan, "de-DE"))
        assertEquals(turkish, selectDownload(plan.copy(videoTracks = listOf(muxed)), 720, language = "tr").audio)
        assertEquals(null, selectDownload(plan, 720, language = "en").audio)
    }

    @Test fun silentDownloadDoesNotRequireAudioAndPrefersVideoOnly() {
        val silent = track(720)
        val combined = track(720, videoOnly = false)
        val plan = PlaybackPlan(video, listOf(combined, silent), emptyList())
        assertEquals(silent, selectDownload(plan, 720, includeAudio = false).video)
        assertEquals(null, selectDownload(plan, 720, includeAudio = false).audio)
        assertEquals(combined, selectDownload(plan.copy(videoTracks = listOf(combined)), 720, includeAudio = false).video)
        assertThrows(IllegalArgumentException::class.java) { selectDownload(plan, 1080, includeAudio = false) }
    }

    private val video = VideoItem("id", "Title", "Channel", "https://www.youtube.com/watch?v=id")
    private fun track(height: Int, codec: String = "avc1.640028", videoOnly: Boolean = true) =
        VideoTrack(
            "https://media.test/$height?signature=secret",
            "video/mp4",
            height,
            videoOnly,
            codec,
        )

    @Test fun splitDownloadChoosesAvcAtMost1080AndMp4Audio() {
        val chosen =
            selectDownload(
                PlaybackPlan(
                    video,
                    listOf(track(2160), track(1080, "vp09"), track(720)),
                    listOf(AudioTrack("https://media.test/audio", "audio/mp4", 128000)),
                ),
            )
        assertEquals(720, chosen.video.height)
        assertEquals("audio/mp4", chosen.audio?.mimeType)
        assertFalse(chosen.key.contains("secret"))
    }

    @Test fun muxedMp4IsPreferredAndUnsupportedSplitAudioIsExplicit() {
        val muxed = track(360, videoOnly = false)
        assertEquals(
            muxed,
            selectDownload(PlaybackPlan(video, listOf(track(1080), muxed), emptyList())).video,
        )
        assertThrows(IllegalArgumentException::class.java) {
            selectDownload(
                PlaybackPlan(
                    video,
                    listOf(track(720)),
                    listOf(AudioTrack("https://media.test/a", "audio/webm", 128000)),
                ),
            )
        }
    }

    @Test fun explicitQualityUsesMatchingStreamWithoutSilentDowngrade() {
        val plan = PlaybackPlan(
            video,
            listOf(track(1080), track(720, videoOnly = false), track(480, "vp09")),
            listOf(AudioTrack("https://media.test/a", "audio/mp4", 128000)),
        )
        assertEquals(listOf(1080, 720), downloadableHeights(plan))
        assertEquals(1080, selectDownload(plan, 1080).video.height)
        assertEquals(null, selectDownload(plan, 720).audio)
        assertThrows(IllegalArgumentException::class.java) { selectDownload(plan, 480) }
    }

    @Test fun resumeMetadataRoundTripsWithoutMediaUrlsAndRejectsChangedSelection() {
        val key = "a".repeat(64)
        val source = ResumeMetadata(key, "\"entity\"", 200, 100)
        val encoded = source.encode()
        assertFalse(encoded.contains("https://"))
        assertEquals(source, ResumeMetadata.decode(encoded, key))
        assertThrows(IllegalArgumentException::class.java) {
            ResumeMetadata.decode(encoded, "b".repeat(64))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ResumeMetadata.decode(encoded.replace("100", "201"), key)
        }
    }
}
