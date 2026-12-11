package dev.PLACEHOLDER.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.PLACEHOLDER.app.data.repository.MusicListeningStore
import dev.PLACEHOLDER.app.data.repository.VideoRepository
import dev.PLACEHOLDER.app.model.VideoItem
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class MusicRecommendations(val songs: List<VideoItem> = emptyList(), val loading: Boolean = true,
    val loaded: Boolean = false, val error: String? = null)

@HiltViewModel
class MusicRecommendationsViewModel @Inject constructor(private val listening: MusicListeningStore,
    private val repository: VideoRepository) : ViewModel() {
    internal val mutable = MutableStateFlow(MusicRecommendations())
    internal val state = mutable.asStateFlow()
    private var running = false
    fun refresh(force: Boolean = false) {
        if (running || (!force && mutable.value.loaded)) return
        running = true
        mutable.value = mutable.value.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                val recent = listening.recent()
                val related = recent.firstOrNull()?.let { seed ->
                    try { repository.resolveBackground(seed.url).relatedVideos }
                    catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: Exception) { emptyList() }
                }.orEmpty()
                mutable.value = MusicRecommendations(selectMusicRecommendations(recent, related), loaded = true, loading = false)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { mutable.value = mutable.value.copy(loading = false, loaded = true, error = "Öneriler yenilenemedi.") }
            finally { running = false }
        }
    }
}
internal fun selectMusicRecommendations(recent: List<VideoItem>, related: List<VideoItem>): List<VideoItem> {
    if (recent.isEmpty()) return emptyList()
    return (recent.take(2) + related + recent.drop(2)).filterNot { it.isShort || it.isLive }.distinctBy { it.id }.take(5)
}
