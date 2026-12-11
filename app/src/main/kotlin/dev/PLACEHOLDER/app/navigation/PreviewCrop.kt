package dev.PLACEHOLDER.app.navigation

internal fun previewCropScale(videoRatio: Float, containerRatio: Float): Pair<Float, Float> {
    if (!videoRatio.isFinite() || videoRatio <= 0 || !containerRatio.isFinite() || containerRatio <= 0) return 1f to 1f
    return maxOf(1f, videoRatio / containerRatio) to maxOf(1f, containerRatio / videoRatio)
}
