package dev.PLACEHOLDER.app.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.PLACEHOLDER.app.R
import dev.PLACEHOLDER.app.data.repository.WatchAnalytics
import dev.PLACEHOLDER.app.data.repository.WatchChannelStats

internal fun androidx.compose.foundation.lazy.LazyListScope.watchAnalysisItems(
    measured: WatchAnalytics, historical: WatchAnalytics, loadAvatar: (WatchChannelStats) -> Unit,
) {
    val total = measured.channels.sumOf { it.millis }
    val estimated = historical.channels.sumOf { it.millis }
    val categories = measured.categories.filter { it.key > 0 && it.value > 0 }.entries.sortedByDescending { it.value }
    item(key = "analysis:time", contentType = "analysis:hero") {
        Surface(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.analysis_measured), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text((if (estimated > 0) "~" else "") + analysisTime(total), style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    AnalysisNumber(measured.channels.size.toString(), stringResource(R.string.analysis_channel_count), Modifier.weight(1f))
                    AnalysisNumber(measured.recordedVideoCount.toString(), stringResource(R.string.analysis_video_count), Modifier.weight(1f))
                }
            }
        }
    }
    if (measured.channels.isNotEmpty()) {
        item(key = "analysis:channel-heading") { AnalysisHeading(stringResource(R.string.analysis_channels)) }
        items(measured.channels.size.coerceAtMost(20), key = { "analysis:channel:" + measured.channels[it].key }, contentType = { "analysis:channel" }) { index ->
            AnalysisChannelRow(measured.channels[index], index, total, loadAvatar, estimated = historical.channels.any { it.key == measured.channels[index].key })
        }
    } else item(key = "analysis:empty") { Text(stringResource(R.string.analysis_empty), Modifier.padding(horizontal = 20.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyMedium) }
    if (categories.isNotEmpty()) {
        item(key = "analysis:genre-heading") { AnalysisHeading(stringResource(R.string.analysis_categories)) }
        items(categories.size, key = { "analysis:category:" + categories[it].key }, contentType = { "analysis:category" }) { index ->
            val (id, millis) = categories[index]
            val title = categoryResource(id)
            if (title != null) Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Text(analysisTime(millis), style = MaterialTheme.typography.labelMedium)
                    }
                    AnalysisBar(millis.toFloat() / total.coerceAtLeast(1))
                    Text("${(millis * 100 / total.coerceAtLeast(1)).coerceIn(0, 100)}%", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    item(key = "analysis:method") {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.analysis_method), style = MaterialTheme.typography.titleSmall)
            if (measured.installedAtMs > 0) Text(stringResource(R.string.analysis_since,
                java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(measured.installedAtMs))),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.analysis_method_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val unknown = measured.categories[0] ?: 0
            if (unknown > 0) Text(stringResource(R.string.analysis_unclassified, analysisTime(unknown)),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AnalysisNumber(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AnalysisHeading(text: String) {
    Text(text, Modifier.padding(horizontal = 20.dp, vertical = 14.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun AnalysisChannelRow(channel: WatchChannelStats, rank: Int, total: Long, loadAvatar: (WatchChannelStats) -> Unit, estimated: Boolean) {
    LaunchedEffect(channel.key, channel.avatar, channel.url) { if (channel.avatar.isNullOrBlank()) loadAvatar(channel) }
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp), shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${rank + 1}", Modifier.width(22.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AccountAvatar(channel.name, channel.avatar, Modifier.size(if (rank == 0 && !estimated) 56.dp else 44.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(channel.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                AnalysisBar(channel.millis.toFloat() / total.coerceAtLeast(1))
            }
            Column(Modifier.width(82.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text((if (estimated) "~" else "") + analysisTime(channel.millis), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                Text("${(channel.millis * 100 / total.coerceAtLeast(1)).coerceIn(0, 100)}%", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun analysisTime(millis: Long): String {
    val seconds = millis.coerceAtLeast(0) / 1000
    return when {
        seconds >= 3600 -> "${seconds / 3600} " + stringResource(R.string.analysis_hours) + " ${seconds / 60 % 60} " + stringResource(R.string.analysis_minutes)
        seconds >= 60 -> "${seconds / 60} " + stringResource(R.string.analysis_minutes)
        else -> "$seconds " + stringResource(R.string.analysis_seconds)
    }
}

private fun categoryResource(id: Int): Int? = when (id) {
    1 -> R.string.analysis_film; 2 -> R.string.analysis_vehicles; 10 -> R.string.analysis_music
    15 -> R.string.analysis_animals; 17 -> R.string.analysis_sports; 19 -> R.string.analysis_travel
    20 -> R.string.analysis_gaming; 22 -> R.string.analysis_blogs; 23 -> R.string.analysis_comedy
    24 -> R.string.analysis_entertainment; 25 -> R.string.analysis_news; 26 -> R.string.analysis_howto
    27 -> R.string.analysis_education; 28 -> R.string.analysis_science; 29 -> R.string.analysis_nonprofits
    else -> null
}

@Composable
private fun AnalysisBar(fraction: Float) {
    val color = MaterialTheme.colorScheme.onSurface
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(4.dp)) {
        val radius = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
        drawRoundRect(color.copy(alpha = .1f), cornerRadius = radius)
        drawRoundRect(color.copy(alpha = .8f), size = androidx.compose.ui.geometry.Size(size.width * fraction.coerceIn(0f, 1f), size.height), cornerRadius = radius)
    }
}
