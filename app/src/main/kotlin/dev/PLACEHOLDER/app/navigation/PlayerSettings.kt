package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.PLACEHOLDER.app.media.PlaybackConnection
import dev.PLACEHOLDER.app.media.PlaybackRepeat
import dev.PLACEHOLDER.app.media.PlaybackStatus
import dev.PLACEHOLDER.app.model.VideoQuality

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerSettings(
    playback: PlaybackConnection,
    initialSection: String,
    onQuality: (VideoQuality) -> Unit,
    fullscreen: Boolean = false,
    onDismiss: () -> Unit,
) {
    var section by remember { mutableStateOf(initialSection) }
    val status by playback.status.collectAsStateWithLifecycle()
    val options by playback.options.collectAsStateWithLifecycle()
    val queue by playback.queue.collectAsStateWithLifecycle()
    val plan = playback.currentPlan
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState,
        sheetGesturesEnabled = false, dragHandle = null) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * if (fullscreen) 0.88f else 0.65f).dp).padding(bottom = 16.dp),
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (section !=
                    "main"
                ) {
                    IconButton(onClick = {
                        section = "main"
                    }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, tr("ui_ef1a8331f8f8")) }
                }
                Text(
                    when (section) {
                        "quality" -> tr("ui_f11a64653f2c")
                        "speed" -> tr("ui_167b5efe07b2")
                        "seek" -> tr("ui_06c59df07e09")
                        "captions" -> tr("ui_bda3a2ed1457")
                        "captionStyle" -> tr("ui_272f420f0862")
                        "audio" -> tr("ui_4c67e22f8466")
                        "sleep" -> tr("ui_7dd1783b2e50")
                        "shortcuts" -> tr("ui_1f47bd2dad2f")
                        "advanced" -> tr("ui_50b9af1d11d3")
                        "queue" -> tr("ui_4f1a207de0e6")
                        "diagnostics" -> tr("ui_ca961d39e1fc")
                        else -> tr("ui_b3a17664aab9")
                    },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).padding(8.dp),
                    maxLines = 2,
                )
                IconButton(onDismiss) { Icon(Icons.Default.Close, tr("ui_6249d908a81b")) }
            }
            key(section) {
            val scroll = rememberScrollState()
            Column(Modifier.fillMaxWidth().weight(1f, fill = false)
                .then(if (section == "queue") Modifier else Modifier.verticalScroll(scroll))) {
                    when (section) {
                        "main" -> {
                            SettingLink(tr("ui_f11a64653f2c"), playbackQualitySummary(status), !status.offline) { section = "quality" }
                            SettingLink(tr("ui_167b5efe07b2"), "${status.speed}×") { section = "speed" }
                            if (plan?.audioTracks?.any { it.language != null } == true && !status.offline) SettingLink(tr("ui_32042e79ba4b"), options.audioLanguage ?: tr("ui_d6c79520c9fa")) { section = "audio" }
                            SettingLink(tr("ui_bda3a2ed1457"), options.captionLanguage ?: tr("ui_67866966974e")) { section = "captions" }
                            SettingLink(tr("ui_7dd1783b2e50"), if (options.sleepAtEnd) tr("ui_3a76af38fa4e") else if (options.sleepDeadlineMs != null) tr("ui_9d07dd0f991e") else tr("ui_67866966974e")) { section = "sleep" }
                            SettingLink(tr("ui_4f1a207de0e6"), tr("ui_376d655e6714", queue.videos.size)) { section = "queue" }
                            HorizontalDivider()
                            SettingLink(tr("ui_ff6cc9577155"), tr("ui_38770a5287ed")) { section = "shortcuts" }
                            SettingLink(tr("ui_50b9af1d11d3"), tr("ui_892ab04add64")) { section = "advanced" }
                        }
                        "shortcuts" -> {
                            Text(tr("ui_716b4ccd7570"),
                                Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.bodyMedium)
                            listOf("captions" to tr("ui_bda3a2ed1457"), "sleep" to tr("ui_7dd1783b2e50"), "quality" to tr("ui_f11a64653f2c"),
                                "speed" to tr("ui_167b5efe07b2"), "queue" to tr("ui_4f1a207de0e6")).forEach { (id, label) ->
                                SettingToggle(label, id in options.playerShortcuts, { enabled ->
                                    playback.setPlayerShortcuts(if (enabled) options.playerShortcuts + id else options.playerShortcuts - id)
                                })
                            }
                        }
                        "advanced" -> {
                            SettingLink(tr("ui_4c67e22f8466"), options.audioLanguage ?: tr("ui_d6c79520c9fa"), plan?.audioTracks?.any { it.language != null } == true && !status.offline) { section = "audio" }
                            SettingLink(tr("ui_06c59df07e09"), tr("ui_335841045456", options.seekSeconds)) { section = "seek" }
                            SettingLink(tr("ui_3a3b14f75d7b"), if (status.zoomToFill) tr("ui_69f5483821f4") else tr("ui_8d502ed72e38")) { playback.setZoomToFill(!status.zoomToFill) }
                            SettingLink(tr("ui_78aae24cf2c6"), when (options.repeat) {
                                PlaybackRepeat.OFF -> tr("ui_67866966974e")
                                PlaybackRepeat.ONE -> tr("ui_3b3188cff009")
                                PlaybackRepeat.ALL -> tr("ui_7e07d1c309d0")
                            }) { playback.setRepeat(PlaybackRepeat.entries[(options.repeat.ordinal + 1) % PlaybackRepeat.entries.size]) }
                            SettingToggle(tr("ui_f6578f1a4097"), options.shuffle, playback::setShuffle)
                            SettingToggle(tr("ui_8829919ba2e9"), options.autoplay, playback::setAutoplay)
                            SettingToggle(tr("ui_e11d9b3d772f"), options.nextVideoCountdown, playback::setNextVideoCountdown)
                            SettingToggle(tr("ui_187c7c0b5176"), options.background, playback::setBackgroundEnabled)
                            SettingToggle(tr("ui_c92cc824ee72"), options.sponsorBlock, playback::setSponsorBlockEnabled)
                            SettingLink(tr("ui_ca961d39e1fc"), tr("ui_eb6d2276b64e")) { section = "diagnostics" }
                        }
        
                        "quality" -> {
                            Text(
                                playbackQualitySummary(status),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            val offered = status.availableVideoHeights + plan?.availableHeights.orEmpty()
                            VideoQuality.entries.filter { it == VideoQuality.AUTO || (it.maxHeight <= 1080 && it.maxHeight in offered) }
                                .sortedBy { if (it == VideoQuality.AUTO) Int.MIN_VALUE else -it.maxHeight }.forEach { quality ->
                                val available =
                                    quality == VideoQuality.AUTO || (!status.offline &&
                                        quality.maxHeight in offered)
                                SettingChoice(
                                    qualityLabel(quality),
                                    quality == status.quality,
                                    available,
                                ) {
                                    onQuality(quality)
                                    onDismiss()
                                }
                            }
                            if (legacyQualityWarning(android.os.Build.VERSION.SDK_INT)) Text(
                                androidx.compose.ui.res.stringResource(dev.PLACEHOLDER.app.R.string.legacy_quality_warning),
                                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
        
                        "seek" -> listOf(5, 10, 15, 30).forEach { seconds ->
                            SettingChoice(tr("ui_335841045456", seconds), seconds == options.seekSeconds) {
                                playback.setSeekSeconds(seconds)
                                onDismiss()
                            }
                        }
        
                        "diagnostics" -> PlaybackDiagnosticsPanel(playback)
        
                        "speed" -> listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 2.5f, 3f).forEach { speed ->
                            SettingChoice(
                                if (speed ==
                                    1f
                                ) {
                                    tr("ui_45e118d0563e")
                                } else {
                                    "$speed×"
                                },
                                speed == status.speed,
                            ) {
                                playback.setSpeed(speed)
                                onDismiss()
                            }
                        }
        
                        "captionStyle" -> CaptionAppearance(options.captionStyle, playback::setCaptionStyle)
        
                        "captions" -> {
                            SettingChoice(tr("captions_auto"), options.captionLanguage == "auto") {
                                playback.setCaption("auto")
                                onDismiss()
                            }
                            SettingLink(tr("ui_272f420f0862"), tr("ui_c2f83e1693a1")) { section = "captionStyle" }
                            SettingChoice(tr("ui_67866966974e"), options.captionLanguage == null) {
                                playback.setCaption(null)
                                onDismiss()
                            }
                            plan?.subtitles?.distinctBy { it.language }?.forEach { subtitle ->
                                SettingChoice(
                                    subtitle.label + if (subtitle.autoGenerated) " · otomatik" else "",
                                    options.captionLanguage == subtitle.language,
                                ) {
                                    playback.setCaption(subtitle.language)
                                    onDismiss()
                                }
                            }
                        }
        
                        "audio" -> {
                            SettingChoice(tr("ui_d6c79520c9fa"), options.audioLanguage == null) {
                                playback.setAudioLanguage(null)
                                onDismiss()
                            }
                            plan?.audioTracks?.filter {
                                it.language != null
                            }?.distinctBy { it.language }?.forEach { audio ->
                                SettingChoice(
                                    audio.label ?: audio.language.orEmpty(),
                                    options.audioLanguage == audio.language,
                                ) {
                                    playback.setAudioLanguage(audio.language)
                                    onDismiss()
                                }
                            }
                        }
        
                        "sleep" -> {
                            SettingChoice(tr("ui_67866966974e"), options.sleepDeadlineMs == null && !options.sleepAtEnd) {
                                playback.setSleepTimer(null)
                                onDismiss()
                            }
                            SettingChoice(tr("ui_e1daaa89bdeb"), options.sleepAtEnd, enabled = plan?.isLive != true) { playback.setSleepAtEnd(); onDismiss() }
                            listOf(15, 30, 45, 60, 90).forEach { minutes ->
                                SettingChoice("$minutes dakika", false) {
                                    playback.setSleepTimer(minutes)
                                    onDismiss()
                                }
                            }
                        }
        
                        "queue" -> {
                            val queueScroll = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = queue.currentIndex.coerceAtLeast(0))
                            androidx.compose.runtime.LaunchedEffect(queue.currentIndex) {
                                if (queue.currentIndex >= 0) queueScroll.animateScrollToItem(queue.currentIndex)
                            }
                            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false), state = queueScroll) {
                                itemsIndexed(queue.videos, key = { _, video -> video.id }) { index, video ->
                                    val selected = index == queue.currentIndex
                                    Column(Modifier.animateItem().fillMaxWidth()
                                        .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)) {
                                        ListItem(
                                            leadingContent = { Text("${index + 1}", style = MaterialTheme.typography.labelMedium) },
                                            headlineContent = { Text(video.title, maxLines = 3,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodyMedium) },
                                            supportingContent = { Text(if (selected) tr("ui_a53468ed64a8", video.channel) else video.channel,
                                                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                                            trailingContent = { IconButton(onClick = { playback.removeQueue(index) }) {
                                                Icon(Icons.Default.Close, tr("ui_727667589e76"), Modifier.size(20.dp))
                                            } },
                                            colors = androidx.compose.material3.ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                                            modifier = Modifier.clickable { playback.selectQueue(index); onDismiss() },
                                        )
                                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) {
                                            IconButton(onClick = { playback.moveQueue(index, index - 1) }, enabled = index > 0) {
                                                Icon(Icons.Default.ArrowUpward, tr("ui_e64a76928040"), Modifier.size(20.dp))
                                            }
                                            IconButton(onClick = { playback.moveQueue(index, index + 1) }, enabled = index < queue.videos.lastIndex) {
                                                Icon(Icons.Default.ArrowDownward, tr("ui_bc5a0322436b"), Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
            }
            }
            }
        }
    }
}

internal fun playbackQualitySummary(status: PlaybackStatus): String = when {
    status.offline -> tr("ui_1168a74b78b2")
    !status.hasVideoFrame || status.height <= 0 -> qualityLabel(status.quality)
    status.quality == VideoQuality.AUTO -> "Otomatik · ${status.height}p"
    status.quality.maxHeight == status.height -> "${status.height}p"
    else -> tr("ui_c6343398a1dd", status.quality.maxHeight, status.height)
}

@Composable
private fun SettingLink(
    title: String,
    value: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    ListItem(headlineContent = {
        Text(
            title,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }, supportingContent = {
        Text(value)
    }, modifier = Modifier.clickable(enabled = enabled, onClick = onClick))
}

@Composable
internal fun SettingToggle(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    detail: String? = null,
    enabled: Boolean = true,
) {
    ListItem(
        headlineContent = {
            Text(title)
        },
        supportingContent = detail?.let {
            { Text(it) }
        },
        trailingContent = { Switch(checked, onChange, enabled = enabled) },
    )
}

@Composable
private fun SettingChoice(
    title: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    ListItem(headlineContent = {
        Text(title)
    }, trailingContent = {
        RadioButton(selected, onClick = null, enabled = enabled)
    }, modifier = Modifier.clickable(enabled = enabled, onClick = onClick))
}

private fun qualityLabel(quality: VideoQuality): String = when (quality) {
    VideoQuality.AUTO -> tr("ui_73bf96ece092")
    VideoQuality.P1440 -> "1440p · 2K"
    VideoQuality.P2160 -> "2160p · 4K"
    VideoQuality.P4320 -> "4320p · 8K"
    else -> "${quality.maxHeight}p"
}

internal fun legacyQualityWarning(sdk: Int): Boolean = sdk <= 27
