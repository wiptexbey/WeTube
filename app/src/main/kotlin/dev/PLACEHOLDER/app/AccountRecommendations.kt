package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.data.repository.RecommendationProfile

internal fun LinkedAccountState.recommendationProfile(): RecommendationProfile =
    if (!canUseAccount || !nativeSession) RecommendationProfile()
    else RecommendationProfile(
        ownerId = libraryAccountId ?: handle ?: title,
        history = history.orEmpty().take(120),
        liked = collections["LL"]?.videos.orEmpty().take(120),
        saved = (collections["WL"]?.videos.orEmpty() + collections.filterKeys { it != "LL" && it != "WL" }.values.flatMap { it.videos }).distinctBy { it.id }.take(300),
        followed = subscriptions.keys.mapTo(hashSetOf()) { "https://www.youtube.com/channel/$it" },
        followedChannels = subscriptions.mapKeys { "https://www.youtube.com/channel/${it.key}" },
    )
