package dev.PLACEHOLDER.app.data.repository
import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test
class PersonalCategorySeedsTest {
 private fun song(id:String,artist:String)=VideoItem(id,"Track $id",artist,"https://example.test/$id",durationSeconds=100,isMusic=true,isSong=true)
 @Test fun completedRecentListeningOutranksAnOldSavedArtist() {
  val recent=song("recent","Recent Artist")
  val saved=song("saved","Old Artist")
  val profile=RecommendationProfile(history=listOf(recent),saved=listOf(saved),progress=mapOf("recent" to 100_000L))
  assertEquals("recent",personalCategorySeeds(profile,true).first().id)
 }
 @Test fun hiddenMusicIsNotUsedAsASeed() {
  val hidden=song("hidden","Hidden Artist")
  assertTrue(personalCategorySeeds(RecommendationProfile(liked=listOf(hidden),hidden=setOf("hidden")),true).isEmpty())
 }
 @Test fun gamePreferencesChangeTheActualSourceQuery() {
  val minecraft=VideoItem("m","Minecraft survival","Creator","https://example.test/m",contentCategoryId=20)
  val valorant=minecraft.copy(id="v",title="Valorant ranked")
  assertNotEquals(categorySource("Oyun",0,false,RecommendationProfile(liked=listOf(minecraft))).query,
      categorySource("Oyun",0,false,RecommendationProfile(liked=listOf(valorant))).query)
 }
 @Test fun gamingDoesNotFillThePageWithOneKnownGameWhenAlternativesRunOut() {
  val candidates=(0..19).map { VideoItem("m$it","Minecraft gameplay","Creator$it","https://example.test/$it",contentCategoryId=20,topicKey="minecraft") }
  assertEquals(4,selectCategoryItems(candidates,emptyList(),emptySet(),0,24,strictGameDiversity=true).size)
 }
}
