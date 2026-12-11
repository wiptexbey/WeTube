package dev.PLACEHOLDER.app.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.PLACEHOLDER.app.data.repository.BrowseRepository
import dev.PLACEHOLDER.app.data.repository.VideoRepository
import dev.PLACEHOLDER.app.data.repository.requiresSearchRestart
import dev.PLACEHOLDER.app.data.repository.userMessage
import dev.PLACEHOLDER.app.model.SearchFilter
import dev.PLACEHOLDER.app.model.SearchPage
import dev.PLACEHOLDER.app.model.SearchResult
import dev.PLACEHOLDER.app.model.VideoItem
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import dev.PLACEHOLDER.app.data.repository.HistoryRecording
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull

data class SearchState(
    val query: String = "",
    val items: List<VideoItem> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val nextPageToken: String? = null,
    val error: String? = null,
    val results: List<SearchResult> = emptyList(),
    val filter: SearchFilter = SearchFilter.ALL,
    val suggestions: List<String> = emptyList(),
    val recentQueries: List<String> = emptyList(),
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: VideoRepository,
    private val browse: BrowseRepository? = null,
    private val recentStore: RecentSearchStore? = null,
    private val recording: HistoryRecording? = null,
) : ViewModel() {
    private val mutableState = MutableStateFlow(SearchState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var generation = 0
    private var suggestionRequest: Job? = null
    private var draft = ""
    private var failedPage = false
    private val loadedPageTokens = hashSetOf<String>()

    init {
        viewModelScope.launch { recording?.incognito?.drop(1)?.collect { clearSession() } }
        viewModelScope.launch {
            recentStore?.queries?.collect { saved ->
                mutableState.value = mutableState.value.copy(recentQueries = if (recording?.incognito?.value == true) emptyList() else saved)
            }
        }
    }

    fun search(value: String) {
        val query = value.trim().take(200)
        if (query.isEmpty()) return
        if (query == mutableState.value.query &&
            (mutableState.value.loading || mutableState.value.error == null)
        ) {
            return
        }
        request?.cancel()
        val current = ++generation
        failedPage = false
        loadedPageTokens.clear()
        suggestionRequest?.cancel()
        val previous = mutableState.value
        mutableState.value =
            SearchState(
                query = query,
                loading = true,
                filter = previous.filter,
                recentQueries = if (recentStore != null) previous.recentQueries
                else (listOf(query) + previous.recentQueries).distinct().take(20),
            )
        if (recording?.incognito?.value != true) viewModelScope.launch { recentStore?.record(query) }
        fetch(current, query, null)
    }

    fun beginSearch() {
        request?.cancel(); suggestionRequest?.cancel(); generation++
        loadedPageTokens.clear(); draft = ""; failedPage = false
        mutableState.value = SearchState(recentQueries = mutableState.value.recentQueries)
    }

    fun clearSession() {
        request?.cancel(); suggestionRequest?.cancel(); generation++
        loadedPageTokens.clear(); draft = ""
        mutableState.value = SearchState(recentQueries = if (recording?.incognito?.value == true) emptyList() else recentStore?.queries?.value.orEmpty())
    }

    fun removeRecentSearch(query: String) {
        mutableState.value = mutableState.value.copy(recentQueries = mutableState.value.recentQueries.filterNot { it == query })
        viewModelScope.launch { recentStore?.remove(query) }
    }

    fun clearRecentSearches() {
        if (recentStore == null) mutableState.value = mutableState.value.copy(recentQueries = emptyList())
        else viewModelScope.launch { recentStore.clear() }
    }

    fun setFilter(filter: SearchFilter) {
        if (filter == mutableState.value.filter) return
        val query = mutableState.value.query
        mutableState.value =
            mutableState.value.copy(
                filter = filter,
                error = "",
                loading = false,
                loadingMore = false,
            )
        if (query.isNotBlank()) search(query)
    }

    fun updateQuery(value: String) {
        draft = value.trim().take(200)
        suggestionRequest?.cancel()
        mutableState.value = mutableState.value.copy(suggestions = emptyList())
        if (draft.isBlank()) return
        val current = draft
        suggestionRequest = viewModelScope.launch {
            kotlinx.coroutines.delay(250)
            try {
                val suggestions = browse?.suggestions(current).orEmpty()
                if (draft ==
                    current
                ) {
                    mutableState.value = mutableState.value.copy(suggestions = suggestions)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) { }
        }
    }

    fun loadMore() {
        val state = mutableState.value
        if (state.loading || state.loadingMore || state.results.size >= 200) return
        val token = state.nextPageToken ?: return
        mutableState.value = state.copy(loadingMore = true, error = null)
        fetch(generation, state.query, token)
    }

    fun retry() {
        if (failedPage) {
            loadMore()
        } else {
            mutableState.value = mutableState.value.copy(error = "")
            search(mutableState.value.query)
        }
    }

    private fun fetch(current: Int, query: String, token: String?) {
        request = viewModelScope.launch {
            try {
                val filter = mutableState.value.filter
                val channelLookup = if (token == null && filter == SearchFilter.ALL && browse != null) async {
                    try { withTimeoutOrNull(4_000) { browse.search(query, SearchFilter.CHANNELS).items.filterIsInstance<SearchResult.Channel>() }.orEmpty() }
                    catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: Exception) { emptyList<SearchResult.Channel>() }
                } else null
                val typed = browse?.search(query, filter, token)
                val page =
                    typed?.let {
                        SearchPage(
                            it.items.filterIsInstance<SearchResult.Video>().map { item ->
                                item.video
                            },
                            it.nextPageToken,
                        )
                    }
                        ?: repository.search(query, token)
                val results = (
                    (if (token == null) emptyList() else mutableState.value.results) +
                        (
                            typed?.items
                                ?: page.videos.map {
                                    SearchResult.Video(it)
                                }
                            )
                    ).distinctBy { item ->
                    when (item) {
                        is SearchResult.Video -> "video:" + item.video.id
                        is SearchResult.Channel -> "channel:" + item.url
                        is SearchResult.Playlist -> "playlist:" + item.url
                    }
                }.take(200)
                if (current != generation) return@launch
                if (token != null) loadedPageTokens += token
                val items = (
                    (if (token == null) emptyList() else mutableState.value.items) +
                        page.videos
                    ).distinctBy { it.id }.take(200)
                mutableState.value =
                    SearchState(
                        query,
                        items,
                        results = results,
                        filter = filter,
                        recentQueries = mutableState.value.recentQueries,
                        nextPageToken = page.nextPageToken?.takeIf { results.size < 200 && it !in loadedPageTokens },
                    )
                failedPage = false
                val matching = matchingSearchChannel(query, channelLookup?.await().orEmpty())
                if (matching != null && current == generation && mutableState.value.filter == SearchFilter.ALL) {
                    val latest = mutableState.value
                    mutableState.value = latest.copy(results = listOf(matching) + latest.results.filterNot { it is SearchResult.Channel && it.url == matching.url })
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (current == generation) {
                    val expired = error.requiresSearchRestart()
                    failedPage = token != null && !expired
                    mutableState.value =
                        mutableState.value.copy(
                            loading = false,
                            loadingMore = false,
                            error = error.userMessage(),
                            nextPageToken = mutableState.value.nextPageToken.takeUnless { expired },
                        )
                }
            }
        }
    }
}
