package dev.PLACEHOLDER.app.data.repository
import dev.PLACEHOLDER.app.model.VideoItem

internal fun personalCategorySeeds(profile: RecommendationProfile, music: Boolean): List<VideoItem> {
    val videos=linkedMapOf<String,VideoItem>()
    val scores=hashMapOf<String,Double>()
    fun add(video:VideoItem, weight:Double) {
        val relevant=if (music) video.isSong && video.isMusic || video.contentCategoryId == 10 || video.channel.endsWith(" - Topic",true) || video.channel.endsWith("VEVO",true)
            else !video.isMusic && !video.isLive && (video.contentCategoryId == 20 || gameTopic(video) != null)
        if (!relevant || video.id in profile.hidden) return
        videos.putIfAbsent(video.id,video)
        scores[video.id]=(scores[video.id] ?: 0.0) + weight * if (followsVideo(video,profile)) 1.25 else 1.0
    }
    profile.history.forEachIndexed { index,video -> add(video,historyInterest(video,index,profile)*3) }
    profile.liked.forEachIndexed { index,video -> add(video,4.0/(1+index/40.0)) }
    profile.saved.forEachIndexed { index,video -> add(video,1.5/(1+index/40.0)) }
    val ranked=videos.values.sortedByDescending { scores[it.id] ?: 0.0 }
    val groups=ranked.groupBy { if (music) musicArtistQuery(it).trim().lowercase() else gameTopic(it) ?: it.channel.trim().lowercase() }.values.toList()
    return (0 until (groups.maxOfOrNull { it.size } ?: 0)).flatMap { index -> groups.mapNotNull { it.getOrNull(index) } }
}
