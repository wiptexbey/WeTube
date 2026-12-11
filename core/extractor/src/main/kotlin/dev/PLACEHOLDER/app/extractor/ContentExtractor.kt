package dev.PLACEHOLDER.app.extractor

import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.SearchPage

interface ContentExtractor {
    suspend fun search(query: String, nextPageToken: String? = null): SearchPage
    suspend fun resolve(url: String): PlaybackPlan
    suspend fun resolveBackground(url: String): PlaybackPlan = resolve(url)
}

class ExtractionFailure(val reason: Reason, cause: Throwable? = null) :
    Exception(reason.name, cause) {
    enum class Reason { NETWORK, VERIFICATION, UNAVAILABLE, EXPIRED_PAGE, AGE_RESTRICTED, PRIVATE, REGION_RESTRICTED, PAID, UNSUPPORTED, SOURCE_CHANGED }
}
