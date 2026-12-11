package dev.PLACEHOLDER.app.extractor
import org.junit.Assert.*
import org.junit.Test
class AudioTrackEvidenceTest {
 private fun endpoint(id: String,type: String) = """{"watchEndpoint":{"videoId":"$id","watchEndpointMusicSupportedConfigs":{"watchEndpointMusicConfig":{"musicVideoType":"$type"}}}}"""
 @Test fun ordinaryVideosClipsAndPodcastsCannotBecomeSongs() {
  val response="["+listOf(endpoint("song1234567","MUSIC_VIDEO_TYPE_ATV"),endpoint("movie123456","MUSIC_VIDEO_TYPE_UGC"),endpoint("clip1234567","MUSIC_VIDEO_TYPE_OMV"),endpoint("podc1234567","MUSIC_VIDEO_TYPE_PODCAST_EPISODE")).joinToString(",")+"]"
  assertEquals(setOf("song1234567"),audioTrackIds(response))
 }
 @Test fun missingProofIsNotAccepted() {
  assertTrue(audioTrackIds("""{"watchEndpoint":{"videoId":"movie123456"}}""").isEmpty())
  assertTrue(audioTrackIds("not json").isEmpty())
 }
}
