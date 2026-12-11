package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.*
import kotlin.math.ln

fun rouletteSubscriptionChannels(urls: List<String>, profile: RecommendationProfile, round: Int): List<String> {
    val clean = generalRecommendationProfile(profile)
    val excludedChannels = (profile.followedChannels.keys - clean.followedChannels.keys).mapTo(hashSetOf(), ::channelIdentity)
    val interest = (clean.history + clean.liked + clean.saved).groupingBy { it.channelUrl?.let(::channelIdentity) }.eachCount()
    val ordered = urls.distinct().filterNot { channelIdentity(it) in excludedChannels }.sortedWith(compareByDescending<String> { interest[channelIdentity(it)] ?: 0 }.thenBy { it })
    if (ordered.isEmpty()) return emptyList()
    val offset = Math.floorMod(round.toLong() * 6, ordered.size.toLong()).toInt()
    return (ordered.drop(offset) + ordered.take(offset)).take(6)
}

fun subscribedRouletteVideos(videos: List<VideoItem>, subscriptions: Set<String>, profile: RecommendationProfile,
    excluded: Set<String>, round: Int): List<VideoItem> {
    val channels = subscriptions.mapTo(hashSetOf(), ::channelIdentity)
    val candidates = videos.filter { it.channelUrl?.let(::channelIdentity) in channels && it.id !in excluded && !it.isLive && !it.isShort }
    val ranked = rankGeneralRecommendations(candidates, profile.copy(followed = profile.followed + subscriptions), rotation = round, separateCreators = false)
    val positions = ranked.withIndex().associate { it.value.id to it.index }
    val maxViews = ranked.maxOfOrNull { ln(1.0 + it.viewCount.coerceAtLeast(0)) }?.coerceAtLeast(1.0) ?: 1.0
    val sorted = ranked.sortedByDescending {
        val affinity = 1.0 - positions.getValue(it.id).toDouble() / ranked.size.coerceAtLeast(1)
        affinity * 0.7 + ln(1.0 + it.viewCount.coerceAtLeast(0)) / maxViews * 0.3
    }
    return (diverseVideoFeed(sorted, 60) + sorted).distinctBy { it.id }.take(60)
}
