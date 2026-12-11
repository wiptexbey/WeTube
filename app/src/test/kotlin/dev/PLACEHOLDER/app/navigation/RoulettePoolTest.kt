package dev.PLACEHOLDER.app.navigation
import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test
class RoulettePoolTest {
 @Test fun songFlagAloneIsEnoughToExcludeAnAudioTrack() {
  assertTrue(roulettePool(listOf(video("song","Artist").copy(isSong=true)), emptySet(), emptyList()).isEmpty())
 }

 private fun video(id: String, channel: String) = VideoItem(id,id,channel,"https://example.test/$id")
 @Test fun eachChannelAppearsOnceAndRecentChannelsAreAvoided() {
  val pool=roulettePool(listOf(video("a","One"),video("b","One"),video("c","Two"),video("d","Three")), emptySet(), listOf("two"))
  assertEquals(listOf("One","Three","One"),pool.map { it.channel })
 }
 @Test fun onlyOneAvailableChannelStillWorks() {
  assertTrue(roulettePool(listOf(video("a","One")),setOf("a"),listOf("one")).isEmpty())
 }
 @Test fun songsAndDuplicateIdsAreNeverCandidates() {
  val plain=video("a","One")
  assertEquals(listOf("a"),roulettePool(listOf(plain,plain,video("song","Artist").copy(isMusic=true)),emptySet(),emptyList()).map { it.id })
 }

 @Test fun tenVideosRepeatInTheSameOrderForFortyCards() {
  val videos=(0..9).map { video("$it","Creator$it") }
  val reel=rouletteLaps(videos)
  assertEquals(40,reel.size)
  reel.chunked(10).forEach { assertEquals(videos,it) }
 }
 @Test fun fewerVideosStillCompleteFourLaps() {
  assertEquals(8,rouletteLaps(listOf(video("a","One"),video("b","Two"))).size)
  assertTrue(rouletteLaps(emptyList()).isEmpty())
 }

 @Test fun lastPossibleWinnerHasFollowingCards() {
  val sequence=(0..9).map { video("$it","Creator$it") }
  val reel=rouletteLaps(sequence)
  val displayed=rouletteDisplayCards(reel)
  assertEquals(reel,displayed.take(40))
  assertEquals(sequence.take(2),displayed.drop(40))
  assertTrue(rouletteDisplayCards(emptyList()).isEmpty())
 }

 @Test fun watchedVideosAreNotShownEvenWhenOtherVideosShareTheirChannel() {
  val pool=roulettePool(listOf(video("watched","One"),video("new","One")),setOf("watched"),emptyList())
  assertEquals(listOf("new"),pool.map { it.id })
 }

 @Test fun onlyTheSettledWinnerCanBeReopened() {
  assertTrue(rouletteWinnerClickable(31,31,"winner","winner",false))
  assertFalse(rouletteWinnerClickable(30,31,"winner","winner",false))
  assertFalse(rouletteWinnerClickable(32,31,"winner","other",false))
  assertFalse(rouletteWinnerClickable(31,31,"winner","winner",true))
  assertFalse(rouletteWinnerClickable(31,31,null,"winner",false))
 }

 @Test fun eachSpinConsumesAllTenParticipantsAndTheNextBatchIsDifferent() {
  val videos=(0..24).map { video("$it","Creator$it") }
  val used=linkedSetOf<String>()
  val first=roulettePool(videos,used,emptyList()).take(10)
  consumeRouletteRound(used,first)
  val second=roulettePool(videos,used,emptyList()).take(10)
  assertEquals(10,second.size)
  assertTrue(first.none { one -> second.any { it.id == one.id } })
  repeat(200) { consumeRouletteRound(used,listOf(video("bounded$it","Other"))) }
  assertTrue(used.size<=1000)
 }
 @Test fun onlyFullyPreparedCoversEnterTheReelAndSlowCoversDoNotBlockItForever() = kotlinx.coroutines.test.runTest {
  val videos=(0..9).map { video("$it","Creator$it") }
  var active=0
  var maximum=0
  val prepared=prepareRouletteVideos(videos) {
   active++; maximum=maxOf(maximum,active)
   try {
    when(it.id) {
     "1" -> null
     "2" -> { kotlinx.coroutines.awaitCancellation() }
     else -> { kotlinx.coroutines.delay(5); "https://example.test/${it.id}.jpg" }
    }
   } finally { active-- }
  }
  assertEquals(8,prepared.size)
  assertTrue(prepared.all { it.thumbnailUrl?.endsWith(".jpg")==true })
  assertTrue(maximum<=3)
  assertEquals(0,active)
 }
}
