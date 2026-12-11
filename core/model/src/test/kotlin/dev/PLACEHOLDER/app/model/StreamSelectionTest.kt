package dev.PLACEHOLDER.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class StreamSelectionTest {
    @Test fun highAndLowSourceResolutionsCanBeSelectedWithoutTheOld1080Ceiling() {
        val item = VideoItem("x", "Title", "Channel", "https://example.test/watch")
        val plan = PlaybackPlan(item, listOf(144, 240, 720, 1440, 2160, 4320).map {
            VideoTrack("https://example.test/$it", "video/webm", it, true, "vp09.00.51.08")
        }, listOf(AudioTrack("https://example.test/audio", "audio/mp4", 128)))
        assertEquals(144, plan.select(VideoQuality.P144).height)
        assertEquals(1440, plan.select(VideoQuality.P1440).height)
        assertEquals(2160, plan.select(VideoQuality.P2160).height)
        assertEquals(4320, plan.select(VideoQuality.P4320).height)
    }

    private val video = VideoItem("abcdefghijk", "Title", "Channel", "https://example.test/watch")
    private val audio = AudioTrack("https://media.test/audio", "audio/mp4", 128)

    @Test fun deviceAudioUsesMatchingLanguageWithOriginalAsFallback() {
        val original = audio.copy(language = "tr", original = true)
        val dub = audio.copy(url = "https://media.test/dub", language = "en-US", bitrate = 192)
        val plan = PlaybackPlan(video, emptyList(), listOf(dub, original))
        assertEquals("tr", plan.deviceAudioLanguage("tr-TR"))
        assertEquals("en-US", plan.deviceAudioLanguage("en-GB"))
        assertEquals("tr", plan.deviceAudioLanguage("de-DE"))
        assertNull(plan.copy(audioTracks = listOf(original)).deviceAudioLanguage("tr-TR"))
    }

    @Test fun `manual quality retains the live manifest when direct tracks are also advertised`() {
        val hls = "https://media.test/live.m3u8"
        val plan = PlaybackPlan(video, listOf(track(1080, true)), listOf(audio), hlsUrl = hls, isLive = true)

        assertEquals(SelectedStream(hls, "application/x-mpegURL"), plan.select(VideoQuality.P1080))
        assertEquals(1080, plan.copy(isLive = false).select(VideoQuality.P1080).height)
    }

    @Test
    fun `default selection caps resolution and pairs separate audio`() {
        val plan =
            PlaybackPlan(
                video,
                listOf(track(360), track(720, true), track(1080, true)),
                listOf(audio),
            )
        val selected = plan.select(VideoQuality.AUTO)
        assertEquals(720, selected.height)
        assertEquals(audio.url, selected.audioUrl)
    }

    @Test
    fun `video only streams cannot silently play when no audio exists`() {
        val plan = PlaybackPlan(video, listOf(track(360), track(720, true)), emptyList())
        val selected = plan.select(VideoQuality.P720)
        assertEquals(360, selected.height)
        assertNull(selected.audioUrl)
    }

    @Test
    fun `missing playable streams produces explicit failure`() {
        assertThrows(NoPlayableStreamException::class.java) {
            PlaybackPlan(video, listOf(track(720, true)), emptyList()).select(VideoQuality.AUTO)
        }
    }

    @Test
    fun `lowest available resolution is used when all tracks exceed requested cap`() {
        val selected = PlaybackPlan(
            video,
            listOf(track(720), track(1080)),
            emptyList(),
        ).select(VideoQuality.P360)
        assertEquals(720, selected.height)
    }

    @Test
    fun `non https sources are rejected and live manifests remain playable`() {
        assertThrows(NoPlayableStreamException::class.java) {
            PlaybackPlan(
                video,
                listOf(track(360).copy(url = "file:///private/video")),
                emptyList(),
            ).select(VideoQuality.AUTO)
        }
        val selected = PlaybackPlan(
            video,
            emptyList(),
            emptyList(),
            "https://media.test/live.m3u8",
        ).select(VideoQuality.AUTO)
        assertEquals("application/x-mpegURL", selected.mimeType)
    }

    private fun track(height: Int, videoOnly: Boolean = false) =
        VideoTrack("https://media.test/$height", "video/mp4", height, videoOnly)

    @Test fun `portrait sources use their shorter edge for manual quality`() {
        val plan = PlaybackPlan(video, listOf(track(1920).copy(width = 1080), track(720)), emptyList())
        assertEquals(listOf(720, 1080), plan.availableHeights)
        assertEquals(1080, plan.select(VideoQuality.P1080).height)
    }

    @Test fun `source quality label stays independent of portrait geometry`() {
        val portrait720 = track(1280).copy(width = 720, sourceQualityHeight = 720)
        val cropped1080 = track(1080).copy(width = 608, sourceQualityHeight = 1080)
        val plan = PlaybackPlan(video, listOf(portrait720, cropped1080), emptyList())
        assertEquals(listOf(720, 1080), plan.availableHeights)
        assertEquals(cropped1080.url, plan.select(VideoQuality.P1080).url)
        assertEquals(portrait720.url, plan.select(VideoQuality.P720).url)
    }

    @Test
    fun `adaptive source skips insecure manifests and falls back to DASH`() {
        val plan = PlaybackPlan(
            video,
            listOf(track(720)),
            emptyList(),
            hlsUrl = "http://media.test/video.m3u8",
            dashUrl = "https://media.test/video.mpd",
        )
        assertEquals("application/dash+xml", plan.adaptiveStream()?.mimeType)
        assertEquals(720, plan.select(VideoQuality.P720).height)
        assertNull(plan.copy(dashUrl = "file:///private/video.mpd").adaptiveStream())
    }

    @Test
    fun `1080p uses a full hd stream with companion audio`() {
        val plan = PlaybackPlan(video, listOf(track(720), track(1080, true)), listOf(audio))
        val selected = plan.select(VideoQuality.P1080)
        assertEquals(1080, selected.height)
        assertEquals(audio.url, selected.audioUrl)
    }

    @Test
    fun `480p caps bandwidth below hd`() {
        val plan = PlaybackPlan(video, listOf(track(360), track(480), track(720)), emptyList())
        assertEquals(480, plan.select(VideoQuality.P480).height)
    }

    @Test
    fun `avc is preferred over av1 at equal resolution for older phones`() {
        val av1 = track(1080, true).copy(url = "https://media.test/av1", codecs = "av01.0.08M.08")
        val avc = track(1080, true).copy(url = "https://media.test/avc", codecs = "avc1.640028")
        val selected = PlaybackPlan(
            video,
            listOf(av1, avc),
            listOf(audio),
        ).select(VideoQuality.P1080)
        assertEquals(avc.url, selected.url)
    }
}
