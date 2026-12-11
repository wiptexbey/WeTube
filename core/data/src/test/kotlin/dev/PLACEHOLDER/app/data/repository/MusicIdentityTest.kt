package dev.PLACEHOLDER.app.data.repository
import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test
class MusicIdentityTest {
 private fun song(id:String,title:String,artist:String="Limp Bizkit")=VideoItem(id,title,artist,"https://example.test/$id",isMusic=true,isSong=true)
 @Test fun remastersAndDifferentIdsUseOneSongIdentity() {
  val original=song("a","Nookie")
  assertEquals(musicSongKey(original),musicSongKey(song("b","Nookie - 2011 Remaster","Limp Bizkit - Topic")))
  assertEquals(musicSongKey(original),musicSongKey(song("c","Nookie (Official Audio)")))
  assertNotEquals(musicSongKey(original),musicSongKey(song("d","Break Stuff")))
 }
 @Test fun musicAlternatesArtistsAndStopsWhenOnlyTheSameArtistIsLeft() {
  val songs=listOf(song("a","One"),song("b","Two"),song("c","Three","Other"),song("d","Four","Other"))
  val selected=selectCategoryItems(songs,emptyList(),emptySet(),0,24,avoidAdjacentCreators=true)
  assertEquals(4,selected.size)
  assertTrue(selected.zipWithNext().all { (a,b) -> musicCreatorKey(a) != musicCreatorKey(b) })
  assertTrue(selectCategoryItems(listOf(songs[0]),listOf(songs[1]),emptySet(),0,24,avoidAdjacentCreators=true).isEmpty())
 }
}
