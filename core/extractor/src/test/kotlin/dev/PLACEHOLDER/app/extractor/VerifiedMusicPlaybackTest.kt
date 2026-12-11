package dev.PLACEHOLDER.app.extractor
import dev.PLACEHOLDER.app.model.SearchResult
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.util.concurrent.TimeUnit
class VerifiedMusicPlaybackTest {
 @Test fun albumSongHasIndependentMusicMetadataAndReachableAudio(): Unit = runBlocking {
  assumeTrue(java.lang.Boolean.getBoolean("video.liveProbe"))
  val client=OkHttpClient.Builder().callTimeout(40,TimeUnit.SECONDS).build()
  val extractor=LocalContentExtractor(ExtractorDownloader(client))
  val songs=extractor.musicSearch("Daft Punk Instant Crush",null).items.filterIsInstance<SearchResult.Video>().map { it.video }
  assertTrue("No proven album tracks returned",songs.isNotEmpty())
  assertTrue(songs.all { it.isSong && it.isMusic })
  val plan=extractor.resolve(songs.first().url)
  assertEquals(10,plan.video.contentCategoryId)
  assertTrue(plan.audioTracks.isNotEmpty())
  val audio=plan.audioTracks.first()
  client.newCall(Request.Builder().url(audio.url).header("Range","bytes=0-1023").header("User-Agent","Mozilla/5.0").build()).execute().use {
   assertTrue("Audio HTTP status: ${it.code}",it.isSuccessful)
   assertTrue(it.body?.source()?.request(1) == true)
  }
 }
}
