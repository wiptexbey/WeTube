package dev.PLACEHOLDER.app.ui.component

import android.content.Context
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import dev.PLACEHOLDER.app.model.videoArtworkCandidates

internal object ArtworkSources {
    private val resolved = linkedMapOf<String, String>()
    @Synchronized fun candidates(original: String): List<String> =
        (listOfNotNull(resolved[original]) + videoArtworkCandidates(original)).distinct()
    @Synchronized fun success(original: String, source: String) {
        resolved.remove(original); resolved[original] = source
        while (resolved.size > 128) resolved.remove(resolved.keys.first())
    }
}

internal fun artworkCacheKey(original: String, source: String) = if (original == source) source else "$original|$source"
internal fun artworkRequest(context: Context, original: String, source: String, width: Int? = null): ImageRequest {
    val key = artworkCacheKey(original, source)
    return ImageRequest.Builder(context).data(source).memoryCacheKey(key).diskCacheKey(key)
        .apply { if (width != null) size(width, width * 9 / 16) }.build()
}
internal suspend fun prepareArtwork(context: Context, original: String, width: Int): Boolean {
    for (source in ArtworkSources.candidates(original)) {
        val result = context.imageLoader.execute(artworkRequest(context, original, source, width))
        if (result is SuccessResult && usableArtwork(source, result.image.width, result.isSampled)) { ArtworkSources.success(original, source); return true }
    }
    return false
}

internal fun usableArtwork(source: String, width: Int, sampled: Boolean): Boolean {
    val uri = runCatching { java.net.URI(source) }.getOrNull() ?: return true
    val isPreferredThumbnail = uri.host in setOf("i.ytimg.com", "i1.ytimg.com", "i2.ytimg.com", "i3.ytimg.com", "i4.ytimg.com", "img.youtube.com") &&
        uri.path.substringAfterLast('/').substringBefore('.') in setOf("maxresdefault", "hq720")
    return !isPreferredThumbnail || sampled || width >= 320
}
