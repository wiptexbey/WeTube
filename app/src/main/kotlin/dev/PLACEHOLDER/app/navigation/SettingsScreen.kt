package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.PLACEHOLDER.app.LibraryViewModel
import dev.PLACEHOLDER.app.R
import dev.PLACEHOLDER.app.data.repository.HistoryKind
import dev.PLACEHOLDER.app.media.PlaybackConnection

@Composable
internal fun SettingsScreen(
    playback: PlaybackConnection,
    library: LibraryViewModel,
    appearance: Appearance,
    onAppearanceChange: (Appearance) -> Unit,
    hiddenRecommendationCount: Int,
    onClearRecommendationFeedback: () -> Unit,
    onClearRecentSearches: () -> Unit,
    onAccount: () -> Unit,
) {
    val options by playback.options.collectAsStateWithLifecycle()
    val previewPrefs = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("previews", 0)
    var previewSound by androidx.compose.runtime.remember { mutableStateOf(previewPrefs.getBoolean("sound", true)) }
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    var expanded by androidx.compose.runtime.remember { mutableStateOf(listOf<String>()) }
    var confirmClearFeedback by rememberSaveable { mutableStateOf(false) }
    val wifiOnly by library.downloadManager.wifiOnly.collectAsStateWithLifecycle()
    var confirmClearSearches by rememberSaveable { mutableStateOf(false) }
    val pausedHistory by library.historyRecording.paused.collectAsStateWithLifecycle()
    val export =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            uri?.let(library::export)
        }
    val import =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let(library::import)
        }
    val scheduling by library.followRefresh.scheduling.collectAsStateWithLifecycle(false)
    fun toggle(section: String) { expanded = if (section in expanded) expanded - section else expanded + section }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
        item { WiSettingRow(headlineContent = { Text(tr("ui_43a3d4f5150f"), style = MaterialTheme.typography.titleSmall) },
            supportingContent = { Text(tr("ui_5223c8b39270")) },
            leadingContent = { Icon(Icons.Outlined.AccountCircle, null) }, modifier = Modifier.clickable(onClick = onAccount)) }
        item(key = "language") {
            SettingsSection(dev.PLACEHOLDER.app.common.UiText.source(tr("ui_78c134bfa427")), dev.PLACEHOLDER.app.common.UiText.source(tr("ui_c4f6c94c1264")), "language" in expanded, { toggle("language") }) {
                LanguageSettings()
            }
        }
        item(key = "appearance") {
            SettingsSection(tr("ui_d8d79d95d2cb"), tr("ui_167b44773418"), "appearance" in expanded, { toggle("appearance") }) {
                AppearanceSettings(appearance, onAppearanceChange)
            }
        }
        item(key = "captions") {
            SettingsSection(stringResource(R.string.caption_settings_title), stringResource(R.string.caption_settings_summary),
                "captions" in expanded, { toggle("captions") }) {
                ToggleSetting(stringResource(R.string.caption_enabled), stringResource(R.string.caption_language), options.captionLanguage != null) { enabled ->
                    playback.setCaption(if (enabled) options.preferredCaptionLanguage ?: "auto" else null)
                }
                androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 16.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                    listOf("auto" to tr("captions_auto"), "tr" to "Türkçe", "en" to "English", "de" to "Deutsch", "es" to "Español").forEach { (id, label) ->
                        WiChoice(options.preferredCaptionLanguage == id || id == "auto" && options.preferredCaptionLanguage == null,
                            { playback.setCaption(id) }) { Text(label) }
                    }
                }
                CaptionAppearance(options.captionStyle, playback::setCaptionStyle)
            }
        }
        item(key = "performance") {
            SettingsSection(stringResource(R.string.performance_title), stringResource(R.string.potato_summary),
                "performance" in expanded, { toggle("performance") }) {
                PerformanceSettings()
            }
        }
        item(key = "history") {
            SettingsSection(tr("ui_aa1bf6cb5976"), tr("ui_0323a9e8302f"), "history" in expanded, { toggle("history") }) {
                ToggleSetting(tr("ui_36c377c75e4f"), tr("ui_641025d87062"), HistoryKind.WATCH in pausedHistory) {
                    library.action { library.historyRecording.setPaused(HistoryKind.WATCH, it) }
                }
                ToggleSetting(tr("ui_4a1aab5a7338"), "Yeni sorgular son aramalara eklenmez.", HistoryKind.SEARCH in pausedHistory) {
                    library.action { library.historyRecording.setPaused(HistoryKind.SEARCH, it) }
                }
                WiSettingRow(headlineContent = { Text(tr("ui_c2864eadbfed")) }, modifier = Modifier.clickable { confirmClearSearches = true })
                if (hiddenRecommendationCount > 0) WiSettingRow(headlineContent = { Text(tr("ui_6a412a12a51d")) },
                    supportingContent = { Text(tr("ui_581c316eb126")) }, modifier = Modifier.clickable { confirmClearFeedback = true })
            }
        }
        item(key = "link-opening") {
            SettingsSection(stringResource(R.string.link_opening_title), stringResource(R.string.link_opening_summary),
                "link-opening" in expanded, { toggle("link-opening") }) { LinkOpeningSettings() }
        }
        item(key = "data-saver") {
            SettingsSection(stringResource(R.string.data_saver_title), stringResource(R.string.data_saver_summary),
                "data-saver" in expanded, { toggle("data-saver") }) {
                ToggleSetting(stringResource(R.string.data_saver_title), stringResource(R.string.data_saver_scope), options.dataSaver, playback::setDataSaver)
                if (options.dataSaver) {
                    Text(stringResource(R.string.mobile_quality_limit), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.labelLarge)
                    androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 16.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                        listOf(360, 480, 720).forEach { height ->
                            WiChoice(options.mobileQualityHeight == height, { playback.setMobileQualityHeight(height) }) { Text("${height}p") }
                        }
                    }
                    ToggleSetting(stringResource(R.string.mobile_prefetch), stringResource(R.string.mobile_prefetch_summary), options.prefetchOnMobile, playback::setPrefetchOnMobile)
                }
                ToggleSetting(tr("ui_3b07684a9c63"), tr("ui_ba2c2eaaf36b"), wifiOnly) { library.action { library.downloadManager.setWifiOnly(it) } }
            }
        }
        item(key = "storage") {
            SettingsSection(tr("ui_00a505a3968f"), tr("ui_872202f0a19a"), "storage" in expanded, { toggle("storage") }) {
                ToggleSetting(tr("ui_3b07684a9c63"), tr("ui_ba2c2eaaf36b"), wifiOnly) {
                    library.action { library.downloadManager.setWifiOnly(it) }
                }
                StoragePanel()
            }
        }
        item(key = "playback") {
            SettingsSection("Oynatma", tr("ui_897ab280be1b"), "playback" in expanded, { toggle("playback") }) {
                ToggleSetting(stringResource(R.string.preview_sound), stringResource(R.string.preview_sound_summary), previewSound) {
                    previewSound = it
                    previewPrefs.edit().putBoolean("sound", it).apply()
                }
                ToggleSetting(tr("ui_187c7c0b5176"), tr("ui_5897dcd04998"), options.background, playback::setBackgroundEnabled)
                ToggleSetting(tr("ui_8f62f543ca54"), tr("ui_cfeba36f9a30"), options.autoplay, playback::setAutoplay)
                ToggleSetting(tr("ui_79546ae30738"), tr("ui_04f5ebfd8105"), options.nextVideoCountdown, playback::setNextVideoCountdown)
                ToggleSetting(tr("ui_c92cc824ee72"), tr("ui_149f860ecd34"), options.sponsorBlock, playback::setSponsorBlockEnabled)
                if (options.sponsorBlock) ToggleSetting(tr("ui_d06716df913e"), tr("ui_43ae0014eb2b"), options.skipIntroOutro, playback::setSkipIntroOutro)
                Text(tr("ui_8d939634449b"),
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item(key = "channels") {
            SettingsSection(tr("ui_df72945452a4"), tr("ui_fb60947a0870"), "channels" in expanded, { toggle("channels") }) {
                WiSettingRow(headlineContent = { Text(tr("ui_462db94dd2b6")) }, modifier = Modifier.clickable { library.followRefresh.refreshNow() })
                ToggleSetting(tr("ui_c3c2962dcdff"), tr("ui_262597e915b3"), scheduling) {
                    library.action { library.followRefresh.enableScheduling(it) }
                }
            }
        }
        item(key = "backup") {
            SettingsSection(tr("ui_0cdfd7112d9f"), tr("ui_b67215286211"), "backup" in expanded, { toggle("backup") }) {
                WiSettingRow(headlineContent = { Text(tr("ui_33b86cb079b1")) }, supportingContent = { Text(tr("ui_ce55a8772e87")) },
                    modifier = Modifier.clickable { export.launch("WeTube-yedek.json") })
                WiSettingRow(headlineContent = { Text(tr("ui_e726272e3580")) }, supportingContent = { Text(tr("ui_54e97aa63599")) },
                    modifier = Modifier.clickable { import.launch(arrayOf("application/json", "text/plain")) })
            }
        }
        item(key = "about") {
            SettingsSection(stringResource(R.string.app_name), tr("ui_eaba0850c049"), "about" in expanded, { toggle("about") }) {
                Text(tr("ui_350b4bab1e83"),
                    Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (confirmClearFeedback && hiddenRecommendationCount > 0) {
        AlertDialog(
            onDismissRequest = { confirmClearFeedback = false },
            title = { Text(tr("ui_ce40287d572a")) },
            text = { Text(tr("ui_7c95c1306012")) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearFeedback = false
                    onClearRecommendationFeedback()
                }) { Text(tr("ui_8fb7f0b25ed6")) }
            },
            dismissButton = { TextButton(onClick = { confirmClearFeedback = false }) { Text(tr("ui_14d2482077ea")) } },
        )
    }
    if (confirmClearSearches) ActionConfirmationSheet(tr("ui_9fcbc83cb85e"), "Bu cihazdaki son aramalar silinir.",
        dismiss = { confirmClearSearches = false },
        confirm = { onClearRecentSearches(); confirmClearSearches = false }, confirmLabel = tr("ui_021e6221a5d4"))

}

@Composable
private fun ToggleSetting(
    title: String,
    description: String,
    checked: Boolean,
    change: (Boolean) -> Unit,
) {
    WiSettingRow(headlineContent = {
        Text(title, style = MaterialTheme.typography.bodyMedium)
    }, supportingContent = {
        Text(description, style = MaterialTheme.typography.bodySmall)
    }, trailingContent = {
        Switch(checked, onCheckedChange = null)
    }, modifier = Modifier.toggleable(checked, role = Role.Switch, onValueChange = change))
}

@Composable
private fun SettingsSection(title: String, description: String, expanded: Boolean, toggle: () -> Unit, content: @Composable () -> Unit) {
    val rotation by androidx.compose.animation.core.animateFloatAsState(if (expanded) 90f else -90f,
        androidx.compose.animation.core.tween(180), label = "settings arrow")
    androidx.compose.foundation.layout.Column {
        WiSettingRow(headlineContent = { Text(title, style = MaterialTheme.typography.titleSmall) },
            supportingContent = { Text(description, style = MaterialTheme.typography.bodySmall) },
            trailingContent = { Icon(WiIcons.Back, if (expanded) tr("ui_805efe394709") else tr("ui_13aabc6bb7d7"), Modifier.graphicsLayer { rotationZ = rotation }) },
            modifier = Modifier.clickable(onClick = toggle))
        androidx.compose.animation.AnimatedVisibility(expanded,
            enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(220), expandFrom = androidx.compose.ui.Alignment.Top) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(140)),
            exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(180), shrinkTowards = androidx.compose.ui.Alignment.Top) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))) {
            androidx.compose.foundation.layout.Column(Modifier.padding(vertical = 8.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) { content() }
        }
    }
}
