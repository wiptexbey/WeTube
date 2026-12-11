package dev.PLACEHOLDER.app.extractor

import kotlinx.serialization.json.*

/** Accept album/audio tracks only; clips, user videos and podcast episodes are different types. */
internal fun audioTrackIds(response: String): Set<String> {
    val root = runCatching { Json.parseToJsonElement(response) }.getOrNull() ?: return emptySet()
    val tracks = linkedSetOf<String>()
    fun visit(node: JsonElement) {
        when (node) {
            is JsonObject -> {
                val watch = node["watchEndpoint"] as? JsonObject
                val supported = watch?.get("watchEndpointMusicSupportedConfigs") as? JsonObject
                val config = supported?.get("watchEndpointMusicConfig") as? JsonObject
                if ((config?.get("musicVideoType") as? JsonPrimitive)?.content == "MUSIC_VIDEO_TYPE_ATV") {
                    (watch?.get("videoId") as? JsonPrimitive)?.content?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) }?.let(tracks::add)
                }
                node.values.forEach(::visit)
            }
            is JsonArray -> node.forEach(::visit)
            else -> Unit
        }
    }
    visit(root)
    return tracks
}
