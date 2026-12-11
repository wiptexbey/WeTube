package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.PLACEHOLDER.app.MusicRecommendationsViewModel
import dev.PLACEHOLDER.app.feature.search.SearchViewModel
import dev.PLACEHOLDER.app.model.SearchFilter
import dev.PLACEHOLDER.app.ui.component.rememberSkeletonPulse
import dev.PLACEHOLDER.app.ui.component.SkeletonLine
import dev.PLACEHOLDER.app.model.VideoItem
import java.util.Locale

@Composable
internal fun MusicScreen(open: (List<VideoItem>, Int) -> Unit, lists: () -> Unit,
    shortcuts: @Composable () -> Unit) {
    val search: SearchViewModel = hiltViewModel(key = "music")
    val state by search.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val recommendations: MusicRecommendationsViewModel = hiltViewModel()
    val recommended by recommendations.state.collectAsStateWithLifecycle()
    var searching by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val submit = {
        focus.clearFocus()
        searching = query.isNotBlank()
        if (searching) search.search(musicSearchQuery(query, Locale.getDefault().language))
        else recommendations.refresh(true)
    }
    LaunchedEffect(search) { search.setFilter(SearchFilter.VIDEOS) }
    LaunchedEffect(recommendations) { recommendations.refresh() }
    val source = if (searching) state.items else recommended.songs
    val tracks = remember(source, searching) { source.filterNot { it.isShort || it.isLive }.take(if (searching) 200 else 5) }
    val error = (if (searching) state.error else recommended.error)?.takeIf(String::isNotBlank)
    val busy = if (searching) state.loading else recommended.loading
    val ready = if (searching) state.query.isNotBlank() else recommended.loaded
    val loading = showMusicSkeleton(busy, ready, tracks.size, error)
    val pulse = if (loading) rememberSkeletonPulse() else null
    val retry = { if (searching) search.retry() else recommendations.refresh(true) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 20.dp)) {
        item {
            OutlinedTextField(query, { query = it.take(180) }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(tr("ui_d969496955e4")) }, singleLine = true, shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
                trailingIcon = { IconButton(submit) { Icon(WiIcons.Search, tr("ui_73187581c335")) } })
        }
        item {
            ListItem(headlineContent = { Text(tr("ui_8d5c8b91fad1")) }, supportingContent = { Text(tr("ui_2d883be0c661")) },
                leadingContent = { Icon(WiIcons.Music, null) }, trailingContent = { Icon(WiIcons.Next, null) },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = lists))
        }
        item(key = "music-shortcuts") { shortcuts() }
        item {
            SectionTitle(if (searching) tr("ui_dc8e5d8dd06a") else tr("ui_8bcaf6b297ca"))
            if (!searching) Text(tr("ui_028b14119ff6"), Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (loading && pulse != null) items(5, key = { "music-loading:$it" }) { MusicTrackSkeleton(pulse) }
        items(tracks, key = VideoItem::id) { video ->
            ListItem(headlineContent = { Text(video.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                supportingContent = { Text(video.channel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingContent = { MusicArtwork(video, Modifier.size(60.dp).clip(RoundedCornerShape(12.dp))) },
                trailingContent = { Icon(WiIcons.Play, null, Modifier.size(22.dp)) },
                modifier = Modifier.clickable { open(tracks, tracks.indexOfFirst { it.id == video.id }.coerceAtLeast(0)) })
        }
        error?.let { message -> item { ErrorPanel(message, retry) } }
        if (!loading && !busy && error == null && tracks.isEmpty()) item {
            EmptyPanel(if (searching) tr("ui_b557fd1b5229") else tr("ui_17a92e342c15"),
                if (searching) tr("ui_92178968bc4e") else tr("ui_5ad0439dcb55"))
        }
        item { TextButton(retry, enabled = !busy, modifier = Modifier.padding(horizontal = 12.dp)) { Text(tr("ui_255b90eda4ce")) } }
    }
}

internal fun musicSearchQuery(input: String, language: String): String =
    input.trim().take(180).ifBlank { if (language == "tr") tr("ui_ad97ef4b1143") else "music songs" } + " official audio"

internal fun showMusicSkeleton(loading: Boolean, queryReady: Boolean, count: Int, error: String?): Boolean =
    count == 0 && error == null && (loading || !queryReady)

@Composable
private fun MusicTrackSkeleton(pulse: State<Float>) {
    ListItem(
        headlineContent = { SkeletonLine(pulse, Modifier.fillMaxWidth(0.82f).height(18.dp)) },
        supportingContent = { SkeletonLine(pulse, Modifier.fillMaxWidth(0.46f).height(14.dp)) },
        leadingContent = { SkeletonTile(pulse, Modifier.size(60.dp)) },
        trailingContent = { SkeletonTile(pulse, Modifier.size(22.dp)) },
    )
}

