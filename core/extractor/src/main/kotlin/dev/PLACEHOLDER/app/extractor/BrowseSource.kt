package dev.PLACEHOLDER.app.extractor

import dev.PLACEHOLDER.app.model.ChannelDetails
import dev.PLACEHOLDER.app.model.ChannelTab
import dev.PLACEHOLDER.app.model.CommentItem
import dev.PLACEHOLDER.app.model.Page
import dev.PLACEHOLDER.app.model.PlaylistDetails
import dev.PLACEHOLDER.app.model.SearchFilter
import dev.PLACEHOLDER.app.model.SearchResult
import dev.PLACEHOLDER.app.model.VideoItem
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.Page as SourcePage
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.comments.CommentsInfo
import org.schabi.newpipe.extractor.comments.CommentsInfoItem
import org.schabi.newpipe.extractor.kiosk.KioskInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

/** Source continuation objects never cross the app boundary or enter logs. */
internal class BrowseSource(private val owner: LocalContentExtractor) {
    private val service get() = ServiceList.YouTube
    private data class Continuation(val key: String, val page: SourcePage, val created: Long)
    private val pages = LinkedHashMap<String, Continuation>(32, .75f, true)
    private val shortsTopics = listOf(
        "bilim deneyleri", "doğa ve hayvanlar", "oyun ipuçları", "yemek tarifleri",
        "futbol", "tasarım ve çizim", "teknoloji", "komedi", "gezi", "müzik",
        "science experiments", "wildlife", "football skills", "street food", "visual art",
    ).shuffled()
    private val shortsRefresh = AtomicInteger()
    private fun token(key: String, page: SourcePage?): String? =
        page?.takeIf(SourcePage::isValid)?.let {
            synchronized(pages) {
                val token = UUID.randomUUID().toString()
                pages[token] = Continuation(key, it, System.nanoTime())
                while (pages.size > 256) pages.remove(pages.keys.first())
                token
            }
        }
    private fun page(key: String, token: String): SourcePage = synchronized(pages) {
        pages[token]?.takeIf {
            it.key == key && System.nanoTime() - it.created < 1_800_000_000_000L
        }?.page
            ?: throw ExtractionFailure(ExtractionFailure.Reason.EXPIRED_PAGE)
    }
    private fun video(item: StreamInfoItem) = owner.videoItem(item)
    private fun result(item: InfoItem): SearchResult? = when (item) {
        is StreamInfoItem -> video(item)?.let(SearchResult::Video)

        is ChannelInfoItem -> SearchResult.Channel(
            item.url,
            item.name,
            owner.thumbnail(item.thumbnails),
            item.subscriberCount,
        )

        is PlaylistInfoItem -> SearchResult.Playlist(
            item.url,
            item.name,
            item.uploaderName.orEmpty(),
            owner.thumbnail(item.thumbnails),
            item.streamCount,
        )

        else -> null
    }
    fun search(query: String, filter: SearchFilter, continuation: String?, source: String = filter.source): Page<SearchResult> {
        val normalized = query.trim().take(200)
        require(normalized.isNotBlank())
        val key = "search:$normalized:$source"
        val handler = service.searchQHFactory.fromQuery(normalized, listOf(if (source == "live") "videos" else source), "")
        val extractor = service.getSearchExtractor(handler).inDeviceLanguage()
        return if (continuation == null) {
            extractor.fetchPage()
            val info = SearchInfo.getInfo(extractor)
            Page(info.relatedItems.mapNotNull(::result), token(key, info.nextPage))
        } else {
            val info = extractor.getPage(page(key, continuation))
            Page(info.items.mapNotNull(::result), token(key, info.nextPage))
        }
    }
    fun suggestions(query: String) =
        service.suggestionExtractor.suggestionList(query.trim().take(200)).distinct().take(12)
    fun channel(url: String): ChannelDetails {
        val info = ChannelInfo.getInfo(service, url)
        val tabs = info.tabs.flatMap { it.contentFilters }
            .filter { it in channelTabs }
        return ChannelDetails(
            info.url,
            info.name,
            info.description.orEmpty(),
            owner.thumbnail(info.avatars, 256),
            info.subscriberCount,
            (listOf("videos") + tabs).distinct().map { ChannelTab(it, it) } + ChannelTab("posts", "Topluluk"),
            info.id.takeIf(channelId::matches),
        )
    }
    fun channelTab(url: String, tab: String, continuation: String?): Page<VideoItem> {
        require(tab in channelTabs)
        val channel = ChannelInfo.getInfo(service, url)
        val avatar = owner.thumbnail(channel.avatars, 256)
        fun decorate(page: Page<VideoItem>) = page.copy(items = page.items.map {
            withChannelIdentity(it, url, channel.name, avatar)
        })
        val uploads = channel.id.takeIf(channelId::matches)?.let {
            "https://www.youtube.com/playlist?list=UU${it.substring(2)}"
        }
        if (tab == "videos" && continuation != null && uploads != null &&
            synchronized(pages) { pages[continuation]?.key == "playlist:$uploads" }
        ) {
            return decorate(playlist(uploads, continuation).page)
        }
        val handler =
            channel.tabs.firstOrNull { tab in it.contentFilters }
                ?: service.channelTabLHFactory.fromQuery(channel.id, listOf(tab), "")
        val key = "channel:$url:$tab"
        return decorate(if (continuation == null) {
            val info = ChannelTabInfo.getInfo(service, handler)
            val videos = channelVideos(info.relatedItems, tab)
            if (tab == "videos" && videos.isEmpty() && uploads != null) {
                try {
                    return decorate(playlist(uploads, null).page)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Some channels do not expose a public uploads list.
                }
            }
            Page(videos, token(key, info.nextPage))
        } else {
            val info = ChannelTabInfo.getMoreItems(service, handler, page(key, continuation))
            Page(
                channelVideos(info.items, tab),
                token(key, info.nextPage),
            )
        })
    }

    private fun channelVideos(items: List<InfoItem>, tab: String): List<VideoItem> =
        items.filterIsInstance<StreamInfoItem>().mapNotNull(::video).map { item ->
            if (tab == "shorts") item.copy(isShort = true) else item
        }
    fun playlist(url: String, continuation: String?): PlaylistDetails {
        val key = "playlist:$url"
        val info = PlaylistInfo.getInfo(service, url)
        val content = if (continuation ==
            null
        ) {
            Page(info.relatedItems.mapNotNull(::video), token(key, info.nextPage))
        } else {
            val more = PlaylistInfo.getMoreItems(service, url, page(key, continuation))
            Page(more.items.mapNotNull(::video), token(key, more.nextPage))
        }
        return PlaylistDetails(
            info.url,
            info.name,
            info.uploaderName.orEmpty(),
            info.description?.content.orEmpty(),
            content,
        )
    }
    private fun comment(url: String, item: CommentsInfoItem) = CommentItem(
        item.commentId,
        item.uploaderName.orEmpty(),
        item.commentText?.content.orEmpty(),
        item.uploaderUrl,
        owner.thumbnail(
            item.uploaderAvatars,
        ),
        item.textualUploadDate, item.likeCount, item.replyCount,
        token(
            "comments:$url",
            item.replies,
        ),
        isPinned = item.isPinned,
        isChannelOwner = item.isChannelOwner,
    )
    fun comments(url: String, continuation: String?): Page<CommentItem> {
        val key = "comments:$url"
        return if (continuation == null) {
            val info = CommentsInfo.getInfo(service, url)
            Page(info.relatedItems.map { comment(url, it) }, token(key, info.nextPage))
        } else {
            val info = CommentsInfo.getMoreItems(service, url, page(key, continuation))
            Page(info.items.map { comment(url, it) }, token(key, info.nextPage))
        }
    }
    fun feed(continuation: String?): Page<VideoItem> {
        val fallbackQuery = "popüler videolar"
        val fallbackKey = "search:$fallbackQuery:${SearchFilter.VIDEOS.source}"
        if (continuation != null &&
            synchronized(pages) { pages[continuation]?.key == fallbackKey }
        ) {
            return feedSearch(fallbackQuery, continuation)
        }
        val key = "feed:false"
        val (items, next) = try {
            val kiosk = service.kioskList.defaultKioskExtractor
            if (continuation == null) {
                val info = KioskInfo.getInfo(kiosk)
                info.relatedItems to info.nextPage
            } else {
                val info = KioskInfo.getMoreItems(service, kiosk.url, page(key, continuation))
                info.items to info.nextPage
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            if (continuation != null) throw failure
            return feedSearch(fallbackQuery, null)
        }
        val videos = items.mapNotNull(::video)
        if (continuation == null && videos.isEmpty()) {
            return feedSearch(fallbackQuery, null)
        }
        return Page(videos, token(key, next))
    }

    private fun feedSearch(query: String, continuation: String?): Page<VideoItem> {
        val results = search(query, SearchFilter.VIDEOS, continuation)
        val videos = results.items.filterIsInstance<SearchResult.Video>().map { it.video }
        return Page(videos, results.nextPageToken)
    }

    suspend fun shortsFeed(continuation: String?): Page<VideoItem> = coroutineScope {
        val cursor = continuation?.removePrefix("short-topic:")?.split(':', limit = 2)
        var nextTopic = cursor?.firstOrNull()?.toIntOrNull()
            ?.takeIf { it in shortsTopics.indices }
            ?: Math.floorMod(shortsRefresh.getAndAdd(2), shortsTopics.size)
        var remaining = cursor?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, shortsTopics.size)
            ?: shortsTopics.size
        val selectedTopics = List(minOf(2, remaining)) {
            val topic = shortsTopics[nextTopic]
            nextTopic = (nextTopic + 1) % shortsTopics.size
            remaining--
            topic
        }
        val pages = selectedTopics.map { topic ->
            async {
                try {
                    Result.success(owner.extract {
                        search("$topic #shorts", SearchFilter.ALL, null).items
                            .filterIsInstance<SearchResult.Video>().map { it.video }
                    })
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Result.failure(error)
                }
            }
        }.awaitAll()
        val groups = pages.mapNotNull { it.getOrNull() }
        if (groups.isEmpty()) {
            throw requireNotNull(pages.first().exceptionOrNull())
        }
        val videos = (0 until groups.maxOf { it.size }).flatMap { index ->
            groups.mapNotNull { it.getOrNull(index) }
        }
        val direct = videos.filter { it.isShort }
        val candidates = if (direct.isNotEmpty()) direct else owner.extract { shortsFromChannels(videos) }
        val next = if (remaining > 0) "short-topic:$nextTopic:$remaining" else null
        Page(mixShorts(candidates), next)
    }

    private fun shortsFromChannels(videos: List<VideoItem>): List<VideoItem> {
        val shorts = mutableListOf<VideoItem>()
        val channels = videos.mapNotNull { it.channelUrl }.distinct().take(2)
        for (url in channels) {
            try {
                shorts += channelTab(url, "shorts", null).items.take(2)
                if (shortsPageReady(shorts)) break
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // A public channel may hide its Shorts tab.
            }
        }
        return shorts
    }

    private companion object {
        val channelTabs = setOf("videos", "shorts", "livestreams")
        val channelId = Regex("UC[A-Za-z0-9_-]{22}")
    }
}

private fun VideoItem.shortChannelKey(): String =
    channelUrl?.takeIf(String::isNotBlank) ?: channel.trim().lowercase()

internal fun shortsPageReady(videos: List<VideoItem>): Boolean {
    val mixed = mixShorts(videos)
    return mixed.size >= 3 && mixed.map(VideoItem::shortChannelKey).distinct().size >= 2
}

internal fun mixShorts(videos: List<VideoItem>): List<VideoItem> {
    val channels = videos.distinctBy { it.id }.groupBy(VideoItem::shortChannelKey).values
    return (0 until 2).flatMap { index -> channels.mapNotNull { it.getOrNull(index) } }
}

internal fun withChannelIdentity(video: VideoItem, url: String, name: String, avatar: String?): VideoItem =
    video.copy(channelUrl = url,
        channel = video.channel.ifBlank { name },
        channelAvatarUrl = video.channelAvatarUrl?.takeIf { it.isNotBlank() } ?: avatar)
