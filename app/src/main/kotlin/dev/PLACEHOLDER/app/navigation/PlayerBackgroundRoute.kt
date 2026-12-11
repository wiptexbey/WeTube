package dev.PLACEHOLDER.app.navigation

internal fun playerBackgroundRoute(screen: String, detail: String, stack: List<String>): Pair<String, String> {
    if (screen != "player") return screen to detail
    val route = stack.chunked(2).lastOrNull { it.firstOrNull() !in listOf("player", "shorts") }
    return (route?.firstOrNull() ?: "home") to route?.getOrNull(1).orEmpty()
}

internal fun discardUnstartedVideo(loading: Boolean, failed: Boolean, buffering: Boolean, hasFrame: Boolean): Boolean =
    loading || failed || (buffering && !hasFrame)
