package dev.PLACEHOLDER.app.data.repository
import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test
class PersonalMusicTest {
 @Test fun onlyWatchedAndLikedSongsAreIncluded() {
  val song = VideoItem("song", "Hello", "Adele", "https://example.test/song", isMusic=true,isSong=true)
  val saved = song.copy(id="saved")
  val news = song.copy(id="news", title="World news", channel="News", isMusic=false)
  val profile=RecommendationProfile(history=listOf(song,news), liked=listOf(song), saved=listOf(saved))
  assertEquals(listOf("song", "saved"), personalMusicVideos(profile).map { it.id })
 }
 @Test fun noListeningHistoryUsesTurkishMusicFallback() {
  assertTrue(categorySource("Müzik",0,false,RecommendationProfile()).query.startsWith("Türkiye popüler şarkılar"))
 }
 @Test fun aLegacyMusicFlagDoesNotTurnCommentaryIntoAMusicPreference() {
  val commentary=VideoItem("film","Christopher Nolan film discussion","Cinema channel","https://example.test/film",isMusic=true)
  assertTrue(personalMusicVideos(RecommendationProfile(history=listOf(commentary))).isEmpty())
 }
 @Test fun importedArtistTopicsCanSeedPersonalSongs() {
  val track=VideoItem("track","Hello","Adele - Topic","https://example.test/track")
  assertEquals(listOf(track),personalMusicVideos(RecommendationProfile(history=listOf(track))))
 }

 @Test fun untypedLikedRecordDoesNotHideTheSameVerifiedSongInHistory() {
  val verified=VideoItem("song","Hello","Adele","https://example.test/song",isMusic=true,isSong=true)
  val profile=RecommendationProfile(liked=listOf(verified.copy(isSong=false)),history=listOf(verified))
  assertEquals(listOf(verified),personalMusicVideos(profile))
 }

 @Test fun personalSongsDoNotTurnIntoUnrelatedCoverArtists() {
  val seed=VideoItem("seed","Instant Crush","Daft Punk - Topic","https://example.test/seed")
  assertTrue(sameMusicArtist(seed.copy(channel="Daft Punk"),seed))
  assertFalse(sameMusicArtist(seed.copy(channel="Unrelated cover band"),seed))
 }

 @Test fun remasterSuffixDoesNotReplaceARealSongArtist() {
  val song=VideoItem("track","Money - 2011 Remaster","Pink Floyd","https://example.test/track",isMusic=true,isSong=true)
  assertEquals("Pink Floyd",musicArtistQuery(song))
 }

 @Test fun prolificArtistDoesNotHideOtherListenedArtists() {
  val many=(0..20).map { VideoItem("a$it","Song $it","One","https://example.test/a$it",isMusic=true,isSong=true) }
  val other=VideoItem("b","Track","Two","https://example.test/b",isMusic=true,isSong=true)
  val output=personalMusicVideos(RecommendationProfile(liked=many+other))
  assertEquals(listOf("One","Two"),output.take(2).map { it.channel })
 }

}
