package dev.PLACEHOLDER.app.data.repository

import kotlinx.coroutines.ensureActive

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.PLACEHOLDER.app.database.VideoDao
import dev.PLACEHOLDER.app.extractor.ContentExtractor
import dev.PLACEHOLDER.app.extractor.ExtractionFailure
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.VideoItem
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.map

@Singleton
class LocalVideoRepository @Inject constructor(
    private val extractor: ContentExtractor,
    private val dao: VideoDao,
    private val recording: HistoryRecording? = null,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context? = null,
) : VideoRepository {
    private val searchCache =
        PageCache<Pair<String, String?>, dev.PLACEHOLDER.app.model.SearchPage>()
    override val saved = dao.saved().map { records -> records.map { it.video() } }
    override val history = dao.history().map { records -> records.map { it.video() } }
    override suspend fun search(query: String, nextPageToken: String?) =
        searchCache.get(query.trim().take(200) to nextPageToken) {
            extractor.search(query.trim().take(200), nextPageToken)
        }
    private val recentPlans = RecentPlaybackPlans()
    override suspend fun resolve(url: String): PlaybackPlan {
        val plan = retryPlaybackSource { extractor.resolve(url) }
        recentPlans.put(url, plan)
        return plan
    }
    override suspend fun resolveForPlayback(url: String): PlaybackPlan {
        recentPlans.get(url)?.let { return it }
        var startedRequest = false
        return try {
            recentPlans.getOrResolve(url) { startedRequest = true; resolve(url) }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            resolve(url)
        } catch (error: Exception) {
            // A failed speculative request must not prevent a full foreground recovery.
            if (startedRequest) throw error else resolve(url)
        }
    }
    override suspend fun resolveBackground(url: String, refresh: Boolean): PlaybackPlan =
        if (refresh) extractor.resolveBackground(url).also { recentPlans.put(url, it) }
        else recentPlans.getOrResolve(url) { extractor.resolveBackground(url) }
    override suspend fun markWatched(video: VideoItem) {
        val record: suspend () -> Unit = {
            dao.markWatched(video, System.currentTimeMillis())
            val category = video.contentCategoryId
            if (context != null && category != null) storeCategoryMetadata(context, video.id, category)
        }
        if (recording != null) recording.record(HistoryKind.WATCH, record) else record()
    }
    override suspend fun toggleSaved(video: VideoItem) = dao.toggleSaved(video)
    override suspend fun clearHistory() = dao.clearHistory()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class VideoRepositoryModule {
    @Binds abstract fun repository(implementation: LocalVideoRepository): VideoRepository
}

fun Throwable.userMessage(): String = when (this) {
    is IOException -> "Bağlantı kurulamadı. İnternetini kontrol edip yeniden dene."

    is ExtractionFailure -> when (reason) {
        ExtractionFailure.Reason.NETWORK ->
            "Bağlantı kurulamadı. İnternetini kontrol edip yeniden dene."

        ExtractionFailure.Reason.VERIFICATION ->
            "Servis doğrulama istedi. Bir süre sonra yeniden dene."

        ExtractionFailure.Reason.EXPIRED_PAGE -> "Arama süresi doldu. Aramayı yeniden başlat."

        ExtractionFailure.Reason.UNAVAILABLE -> "İçerik kullanılamıyor veya kaldırılmış."
        ExtractionFailure.Reason.AGE_RESTRICTED -> "Bu video yaş kısıtlamalı (18+); kaynak yaş doğrulaması istiyor."
        ExtractionFailure.Reason.PRIVATE -> "Bu video özel. Erişim izni olan bir hesap gerekiyor."
        ExtractionFailure.Reason.REGION_RESTRICTED -> "Bu video bulunduğun bölgede kullanılamıyor."
        ExtractionFailure.Reason.PAID -> "Bu video için üyelik veya satın alma gerekiyor."
        ExtractionFailure.Reason.UNSUPPORTED -> "Bu içeriğin oynatma biçimi desteklenmiyor."
        ExtractionFailure.Reason.SOURCE_CHANGED -> "Video bilgileri okunamadı. Kaynak biçimi değişmiş olabilir; uygulama güncellemesi gerekebilir."
    }

    else -> "Bu içerik şu anda açılamıyor. Başka bir video deneyebilirsin."
}

fun Throwable.requiresSearchRestart(): Boolean =
    this is ExtractionFailure && reason == ExtractionFailure.Reason.EXPIRED_PAGE

fun Throwable.isUnavailableContent(): Boolean = this is ExtractionFailure && reason == ExtractionFailure.Reason.UNAVAILABLE

enum class ContentIssue { NETWORK, VERIFICATION, AGE_RESTRICTED, PRIVATE, REGION_RESTRICTED, PAID, UNSUPPORTED, SOURCE_CHANGED, UNAVAILABLE, UNKNOWN, LOCAL_FILE }
fun Throwable.contentIssue(): ContentIssue = when (this) {
    is ExtractionFailure -> when (reason) {
        ExtractionFailure.Reason.NETWORK -> ContentIssue.NETWORK
        ExtractionFailure.Reason.VERIFICATION -> ContentIssue.VERIFICATION
        ExtractionFailure.Reason.AGE_RESTRICTED -> ContentIssue.AGE_RESTRICTED
        ExtractionFailure.Reason.PRIVATE -> ContentIssue.PRIVATE
        ExtractionFailure.Reason.REGION_RESTRICTED -> ContentIssue.REGION_RESTRICTED
        ExtractionFailure.Reason.PAID -> ContentIssue.PAID
        ExtractionFailure.Reason.UNSUPPORTED -> ContentIssue.UNSUPPORTED
        ExtractionFailure.Reason.SOURCE_CHANGED -> ContentIssue.SOURCE_CHANGED
        ExtractionFailure.Reason.UNAVAILABLE -> ContentIssue.UNAVAILABLE
        ExtractionFailure.Reason.EXPIRED_PAGE -> ContentIssue.NETWORK
    }
    is IOException -> ContentIssue.NETWORK
    else -> ContentIssue.UNKNOWN
}

internal suspend fun <T : Any> retryPlaybackSource(fetch: suspend () -> T): T {
    repeat(2) { attempt ->
        try {
            return kotlinx.coroutines.withTimeoutOrNull(20_000) { fetch() }
                ?: throw IOException("Playback source timed out")
        } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (error: Exception) {
            val transient = error is IOException || error is ExtractionFailure && error.reason == ExtractionFailure.Reason.NETWORK
            if (!transient || attempt == 1) throw error
            kotlinx.coroutines.delay(250)
        }
    }
    error("Unreachable playback retry")
}
