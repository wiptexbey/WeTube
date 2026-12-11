package dev.PLACEHOLDER.app.extractor

import dev.PLACEHOLDER.app.model.withWordTiming
import dev.PLACEHOLDER.app.innertube.VideoAddress
import dev.PLACEHOLDER.app.model.AudioTrack
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.SearchPage
import dev.PLACEHOLDER.app.model.SeekStoryboard
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.VideoTrack
import java.io.IOException
import java.util.Locale
import android.content.res.Resources
import org.schabi.newpipe.extractor.Extractor
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asContextElement
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

@Singleton
class LocalContentExtractor @Inject constructor(private val downloader: ExtractorDownloader) :
    ContentExtractor {
    private val dispatcher = Dispatchers.IO.limitedParallelism(2)
    private val interactiveDispatcher = Dispatchers.IO.limitedParallelism(2)
    // Playback must not queue behind channel and recommendation requests.
    private val playbackDispatcher = Dispatchers.IO.limitedParallelism(2)
    private val prefetchDispatcher = Dispatchers.IO.limitedParallelism(2)
    private val initialized by lazy {
        val locale = deviceContentLocale()
        val country = locale.country.takeIf(String::isNotBlank)?.let(::ContentCountry) ?: ContentCountry.DEFAULT
        NewPipe.init(downloader, Localization.fromLocale(locale), country)
    }
    private val browse by lazy { BrowseSource(this) }
    private val popularChannels by lazy { PopularChannelSource(downloader) }

    override suspend fun search(query: String, nextPageToken: String?): SearchPage {
        val page = browseSearch(query, dev.PLACEHOLDER.app.model.SearchFilter.VIDEOS, nextPageToken)
        return SearchPage(
            page.items.filterIsInstance<dev.PLACEHOLDER.app.model.SearchResult.Video>().map {
                it.video
            },
            page.nextPageToken,
        )
    }
    override suspend fun resolve(url: String): PlaybackPlan = try {
        resolveSource(url, background = false)
    } catch (failure: ExtractionFailure) {
        if (failure.reason != ExtractionFailure.Reason.UNAVAILABLE) throw failure
        withContext(Dispatchers.IO) { downloader.resetSourceMetadata() }
        withContext(downloader.freshRequests.asContextElement(true)) { resolveSource(url, background = false) }
    }
    override suspend fun resolveBackground(url: String): PlaybackPlan = resolveSource(url, background = true)
    private suspend fun resolveSource(url: String, background: Boolean): PlaybackPlan = withContext(
        downloader.creatorCardResults.asContextElement(mutableMapOf())
    ) { extract(playback = !background, prefetch = background) {
        val canonical =
            VideoAddress.normalize(url)
                ?: throw ExtractionFailure(ExtractionFailure.Reason.UNAVAILABLE)
        val source = ServiceList.YouTube.getStreamExtractor(canonical).inDeviceLanguage()
        val info = StreamInfo.getInfo(source)
        val video =
            VideoItem(
                info.id,
                info.name,
                info.uploaderName.orEmpty(),
                canonical,
                thumbnail(info.thumbnails),
                info.duration,
                info.viewCount,
                channelUrl = info.uploaderUrl,
                channelAvatarUrl = thumbnail(info.uploaderAvatars.orEmpty(), 192),
                isMusic = info.category?.lowercase(java.util.Locale.ROOT) in setOf("music", "müzik", "musik"),
                contentCategoryId = sourceCategoryId(info.category),
            )
        val tracks = (info.videoStreams + info.videoOnlyStreams).filter { it.isUrl }.map { stream ->
            VideoTrack(
                stream.content,
                stream.format?.mimeType ?: "video/mp4",
                stream.height.takeIf { it > 0 }
                    ?: stream.resolution.takeWhile(Char::isDigit).toIntOrNull() ?: 0,
                stream.isVideoOnly,
                stream.codec,
                stream.bitrate,
                stream.width,
                stream.fps,
                dev.PLACEHOLDER.app.model.Mp4Ranges(
                    stream.initStart, stream.initEnd, stream.indexStart, stream.indexEnd,
                ),
                sourceQualityHeight = stream.resolution.takeWhile(Char::isDigit).toIntOrNull() ?: 0,
            )
        }
        val audio = info.audioStreams.filter { it.isUrl }.map { stream ->
            AudioTrack(
                stream.content,
                stream.format?.mimeType ?: "audio/mp4",
                stream.averageBitrate,
                stream.audioLocale?.toLanguageTag(),
                stream.audioTrackName,
                stream.audioTrackId,
                stream.codec,
                dev.PLACEHOLDER.app.model.Mp4Ranges(
                    stream.initStart, stream.initEnd, stream.indexStart, stream.indexEnd,
                ),
                original = stream.audioTrackType == AudioTrackType.ORIGINAL,
            )
        }
        PlaybackPlan(
            video.copy(
                channelUrl = info.uploaderUrl,
                isShort = info.isShortFormContent,
                isLive =
                    info.streamType.name in setOf("LIVE_STREAM", "AUDIO_LIVE_STREAM"),
                publishedText = info.textualUploadDate,
                publishedAtMs = info.uploadDate?.instant?.toEpochMilli(),
                publishedTimeKnown = info.textualUploadDate?.let { Regex("[T ]\\d{2}:\\d{2}").containsMatchIn(it) } == true,
            ),
            tracks, audio, info.hlsUrl.takeIf(String::isNotBlank),
            description = info.description?.content.orEmpty(),
            relatedVideos = info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull(
                ::videoItem,
            ),
            subtitles = info.subtitles.filter { it.isUrl }.map {
                dev.PLACEHOLDER.app.model.SubtitleTrack(
                    it.content,
                    it.format?.mimeType ?: "text/vtt",
                    it.languageTag,
                    it.displayLanguageName,
                    it.isAutoGenerated,
                ).withWordTiming()
            },
            chapters = info.streamSegments.map {
                dev.PLACEHOLDER.app.model.Chapter(it.title, it.startTimeSeconds.toLong())
            },
            channelUrl = info.uploaderUrl,
            creatorCards = downloader.creatorCardResults.get()?.get(info.id).orEmpty(),
            dashUrl = info.dashMpdUrl.takeIf(String::isNotBlank),
            seekStoryboard = info.previewFrames.orEmpty().asSequence().map {
                SeekStoryboard(it.urls, it.frameWidth, it.frameHeight, it.framesPerPageX,
                    it.framesPerPageY, it.totalCount, it.durationPerFrame)
            }.filter { it.isUsable }.minWithOrNull(
                compareBy<SeekStoryboard> { it.frameWidth < 96 }.thenBy { it.intervalMs },
            ),
            isLive =
                info.streamType.name in setOf("LIVE_STREAM", "AUDIO_LIVE_STREAM"),
        )
    } }

    internal fun videoItem(item: StreamInfoItem): VideoItem? {
        val id = VideoAddress.id(item.url) ?: return null
        return VideoItem(
            id, item.name, item.uploaderName.orEmpty(),
            VideoAddress.canonical(
                id,
            ),
            thumbnail(
                item.thumbnails,
            ),
            item.duration, item.viewCount, item.uploaderUrl, item.isShortFormContent,
            item.streamType.name in setOf(
                "LIVE_STREAM",
                "AUDIO_LIVE_STREAM",
            ),
            item.textualUploadDate,
            channelAvatarUrl = item.uploaderAvatars.orEmpty()
                .filter { it.url.startsWith("https://") }
                .minByOrNull { kotlin.math.abs(it.width - 96) }?.url,
            publishedAtMs = item.uploadDate?.instant?.toEpochMilli(),
        )
    }
    suspend fun browseSearch(
        query: String,
        filter: dev.PLACEHOLDER.app.model.SearchFilter,
        token: String?,
    ) = extract(interactive = true) { browse.search(query, filter, token) }
    suspend fun musicSearch(query: String, token: String?) = withContext(downloader.songTrackIds.asContextElement(linkedSetOf())) {
        extract(interactive = true) {
            val page = browse.search(query, dev.PLACEHOLDER.app.model.SearchFilter.VIDEOS, token,
                org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory.MUSIC_SONGS)
            val proven = downloader.songTrackIds.get().orEmpty()
            page.copy(items = page.items.filterIsInstance<dev.PLACEHOLDER.app.model.SearchResult.Video>()
                .filter { it.video.id in proven }
                .map { dev.PLACEHOLDER.app.model.SearchResult.Video(it.video.copy(isMusic = true, isSong = true, contentCategoryId = 10)) })
        }
    }
    suspend fun liveSearch(query: String, token: String?) = withContext(downloader.liveSearch.asContextElement(true)) {
        extract(interactive = true) { browse.search(query, dev.PLACEHOLDER.app.model.SearchFilter.VIDEOS, token, "live") }
    }
    suspend fun contentCategory(url: String): Int = extract(prefetch = true) {
        val source = ServiceList.YouTube.getStreamExtractor(VideoAddress.normalize(url) ?: throw IOException("Invalid video address")).inDeviceLanguage()
        source.fetchPage()
        val category = source.category.orEmpty().lowercase(java.util.Locale.ROOT)
        if (category.isBlank()) throw IOException("Video category unavailable")
        when (category) { "music", "müzik", "musik" -> 10; "gaming", "oyun", "oyunlar", "videospiele" -> 20; else -> 0 }
    }
    suspend fun relatedVideos(url: String): List<VideoItem> = extract(prefetch = true) {
        val source = ServiceList.YouTube.getStreamExtractor(VideoAddress.normalize(url) ?: throw IOException("Invalid video address")).inDeviceLanguage()
        source.fetchPage()
        source.relatedItems?.items.orEmpty().filterIsInstance<StreamInfoItem>().mapNotNull(::videoItem)
    }
    suspend fun suggestions(query: String) = extract(interactive = true) { browse.suggestions(query) }
    suspend fun feed(shortsOnly: Boolean, token: String?) =
        if (shortsOnly) browse.shortsFeed(token) else extract(interactive = true) { browse.feed(token) }
    suspend fun popularChannel(url: String, token: String?) = extract { popularChannels.page(url, token) }
    suspend fun channel(url: String) = extract { browse.channel(url) }
    suspend fun community(url: String, token: String?) = extract { CommunitySource(downloader).page(url, token) }
    suspend fun communityComments(postId: String, token: String?) = extract { CommunitySource(downloader).discussion(postId, token) }
    fun parseCommunity(response: String) = communityPage(kotlinx.serialization.json.Json.parseToJsonElement(response))
    fun parseCommunityDiscussion(response: String) = communityDiscussion(kotlinx.serialization.json.Json.parseToJsonElement(response), null)
    suspend fun channelTab(url: String, tab: String, token: String?) =
        extract { browse.channelTab(url, tab, token) }
    suspend fun playlist(url: String, token: String?) = extract { browse.playlist(url, token) }
    suspend fun comments(url: String, token: String?) = extract { browse.comments(url, token) }
    internal suspend fun <T> extract(playback: Boolean = false, interactive: Boolean = false, prefetch: Boolean = false, block: () -> T): T {
        val job = currentCoroutineContext().job
        return withContext((if (playback) playbackDispatcher else if (prefetch) prefetchDispatcher else if (interactive) interactiveDispatcher else dispatcher) + downloader.activeJob.asContextElement(job)) {
            try {
                initialized
                block().also { currentCoroutineContext().ensureActive() }
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                throw if (error is ExtractionFailure) error else ExtractionFailure(extractionReason(error), error)
            }
        }
    }

    internal fun thumbnail(images: List<Image>, targetWidth: Int = 1280): String? =
        selectThumbnail(images, targetWidth)
}

internal fun selectThumbnail(images: List<Image>, targetWidth: Int = 1280): String? {
    val secure = images.filter { it.url.startsWith("https://") }
    val url = (secure.filter { it.width >= targetWidth }.minByOrNull { it.width }
        ?: secure.filter { it.width > 0 }.maxByOrNull { it.width }
        ?: secure.maxByOrNull { it.estimatedResolutionLevel == Image.ResolutionLevel.HIGH })?.url
    return dev.PLACEHOLDER.app.model.videoArtworkUrl(url, targetWidth)
}

internal fun deviceContentLocale(): Locale {
    val device = runCatching { Resources.getSystem().configuration.locales[0] }.getOrNull() ?: Locale.getDefault()
    val selected = dev.PLACEHOLDER.app.common.UiText.preferredLanguage?.let(Locale::forLanguageTag) ?: device
    return contentLocale(selected, device)
}

internal fun contentLocale(selected: Locale, device: Locale): Locale = Locale.Builder()
    .setLocale(selected).setRegion(selected.country.ifBlank { device.country.ifBlank { "US" } }).build()

internal fun <T : Extractor> T.inDeviceLanguage(): T = apply {
    forceLocalization(Localization.fromLocale(deviceContentLocale()))
}

internal fun extractionReason(error: Throwable): ExtractionFailure.Reason {
    val causes = generateSequence(error) { it.cause }.take(8).toList()
    return when {
        causes.any { it is org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException } -> ExtractionFailure.Reason.AGE_RESTRICTED
        causes.any { it is org.schabi.newpipe.extractor.exceptions.PrivateContentException } -> ExtractionFailure.Reason.PRIVATE
        causes.any { it is org.schabi.newpipe.extractor.exceptions.GeographicRestrictionException } -> ExtractionFailure.Reason.REGION_RESTRICTED
        causes.any { it is org.schabi.newpipe.extractor.exceptions.PaidContentException } -> ExtractionFailure.Reason.PAID
        causes.any { it is ReCaptchaException } -> ExtractionFailure.Reason.VERIFICATION
        causes.any { it is IOException } -> ExtractionFailure.Reason.NETWORK
        causes.any { it is org.schabi.newpipe.extractor.exceptions.ContentNotSupportedException } -> ExtractionFailure.Reason.UNSUPPORTED
        causes.any { it is ContentNotAvailableException } -> ExtractionFailure.Reason.UNAVAILABLE
        else -> ExtractionFailure.Reason.SOURCE_CHANGED
    }
}
