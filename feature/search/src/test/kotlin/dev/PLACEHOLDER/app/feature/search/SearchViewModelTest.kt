package dev.PLACEHOLDER.app.feature.search

import dev.PLACEHOLDER.app.data.repository.VideoRepository
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.SearchPage
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @Test fun aSingleRecentQueryCanBeRemovedAndSessionClearingDropsResults() = runTest {
        val model = SearchViewModel(object : FakeRepository() {
            override suspend fun search(query: String, nextPageToken: String?) = SearchPage(listOf(video(query)))
        })
        model.search("first"); model.search("second"); runCurrent()
        model.removeRecentSearch("first")
        assertEquals(listOf("second"), model.state.value.recentQueries)
        model.clearSession()
        assertEquals("", model.state.value.query)
        assertEquals(emptyList<VideoItem>(), model.state.value.items)
    }

    @Test fun identicalInFlightSearchDoesNotRestartRequest() = runTest {
        var calls = 0
        val page = CompletableDeferred<SearchPage>()
        val model = SearchViewModel(object : FakeRepository() {
            override suspend fun search(query: String, nextPageToken: String?): SearchPage {
                calls++
                return page.await()
            }
        })
        model.search(" query ")
        model.search("query")
        assertEquals(1, calls)
        page.complete(SearchPage(listOf(video("a"))))
        runCurrent()
        assertEquals("a", model.state.value.items.single().id)
    }

    @Test fun beginningANewSearchClearsTheDraftResultsAndFilterButKeepsRecentQueries() = runTest {
        val model = SearchViewModel(object : FakeRepository() {
            override suspend fun search(query: String, nextPageToken: String?) = SearchPage(listOf(video(query)))
        })
        model.search("channel"); runCurrent()
        model.setFilter(dev.PLACEHOLDER.app.model.SearchFilter.PLAYLISTS); runCurrent()
        model.beginSearch()
        assertEquals("", model.state.value.query)
        assertEquals(dev.PLACEHOLDER.app.model.SearchFilter.ALL, model.state.value.filter)
        assertEquals(emptyList<VideoItem>(), model.state.value.items)
        assertEquals(listOf("channel"), model.state.value.recentQueries)
    }

    @Test fun aCancelledOldRequestCannotRepopulateANewSearchScreen() = runTest {
        val page = CompletableDeferred<SearchPage>()
        val model = SearchViewModel(object : FakeRepository() {
            override suspend fun search(query: String, nextPageToken: String?) = withContext(NonCancellable) { page.await() }
        })
        model.search("old")
        model.beginSearch()
        page.complete(SearchPage(listOf(video("old"))))
        runCurrent()
        assertEquals("", model.state.value.query)
        assertEquals(emptyList<VideoItem>(), model.state.value.items)
        assertFalse(model.state.value.loading)
    }

    @Before fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After fun cleanup() {
        Dispatchers.resetMain()
    }

    @Test fun lateCancelledSearchCannotReplaceNewResults() = runTest {
        val requests = mutableMapOf<String, CompletableDeferred<SearchPage>>()
        val repository = object : FakeRepository() {
            override suspend fun search(query: String, nextPageToken: String?): SearchPage =
                withContext(NonCancellable) {
                    requests.getOrPut(query) { CompletableDeferred() }.await()
                }
        }
        val model = SearchViewModel(repository)
        model.search("old")
        model.search("new")
        requests.getValue("new").complete(SearchPage(listOf(video("new"))))
        runCurrent()
        requests.getValue("old").complete(SearchPage(listOf(video("old"))))
        runCurrent()
        assertEquals("new", model.state.value.items.single().id)
        assertFalse(model.state.value.loading)
    }

    @Test fun paginationDeduplicatesVideos() = runTest {
        val model = SearchViewModel(object : FakeRepository() {
            override suspend fun search(query: String, nextPageToken: String?) =
                if (nextPageToken ==
                    null
                ) {
                    SearchPage(listOf(video("a")), "page2")
                } else {
                    SearchPage(listOf(video("a"), video("b")))
                }
        })
        model.search("query")
        runCurrent()
        model.loadMore()
        runCurrent()
        assertEquals(listOf("a", "b"), model.state.value.items.map { it.id })
    }

    @Test fun paginationStopsWhenTheSourceRepeatsItsCursor() = runTest {
        var calls = 0
        val model = SearchViewModel(object : FakeRepository() {
            override suspend fun search(query: String, nextPageToken: String?): SearchPage {
                calls++
                return SearchPage(listOf(video("a")), "same-token")
            }
        })

        model.search("query")
        runCurrent()
        model.loadMore()
        runCurrent()
        model.loadMore()
        assertNull(model.state.value.nextPageToken)
        assertEquals(2, calls)
    }

    private fun video(id: String) = VideoItem(id, id, "channel", "https://example.test/$id")
    private abstract class FakeRepository : VideoRepository {
        override val saved = flowOf(emptyList<VideoItem>())
        override val history = flowOf(emptyList<VideoItem>())
        override suspend fun resolve(url: String): PlaybackPlan = error("unused")
        override suspend fun markWatched(video: VideoItem) = Unit
        override suspend fun toggleSaved(video: VideoItem) = Unit
        override suspend fun clearHistory() = Unit
    }
}
