package dev.PLACEHOLDER.app.data.repository

internal fun rouletteDiscoveryProfile(profile: RecommendationProfile): RecommendationProfile {
    fun eligible(video: dev.PLACEHOLDER.app.model.VideoItem) =
        !video.isSong && !video.isLive && !video.isShort && !musicSeed(video)
    return profile.copy(history = profile.history.filter(::eligible), liked = profile.liked.filter(::eligible), saved = emptyList())
}
