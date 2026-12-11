package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import android.content.ActivityNotFoundException
import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.LocalActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import coil3.compose.AsyncImage
import dev.PLACEHOLDER.app.AccountViewModel
import dev.PLACEHOLDER.app.LibraryViewModel
import dev.PLACEHOLDER.app.GMS_CORE_RELEASES

@Composable
internal fun AccountAvatar(name: String?, photo: String?, modifier: Modifier = Modifier) {
    Surface(modifier.clip(CircleShape), color = MaterialTheme.colorScheme.secondaryContainer) {
        Box(contentAlignment = Alignment.Center) {
            Text(name?.take(1)?.uppercase().orEmpty().ifBlank { "W" }, style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer)
            if (photo != null) AsyncImage(model = photo, contentDescription = tr("ui_aec14b6b4eb6"), modifier = Modifier.fillMaxSize(),
                imageLoader = LocalContext.current.avatarImageLoader(), contentScale = ContentScale.Crop)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountSheet(library: LibraryViewModel, account: AccountViewModel, dismiss: () -> Unit,
    settings: () -> Unit, browserError: () -> Unit, togglePrivate: () -> Unit, openLibrary: ((Int) -> Unit)? = null) {
    val privateMode by library.historyRecording.incognito.collectAsStateWithLifecycle()
    val session by account.state.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val context = LocalContext.current
    var microgSetup by rememberSaveable { mutableStateOf(false) }
    fun launchServiceSettings(intent: android.content.Intent) {
        try { context.startActivity(intent) }
        catch (_: ActivityNotFoundException) { account.cancelConsent(tr("ui_b593f9e62209")) }
        catch (_: SecurityException) { account.cancelConsent(tr("ui_ed52da8de655")) }
    }
    val open = accountBrowser { account.cancelConsent(); browserError() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { account.checkGmsCore(); account.refreshIfStale() }
    val localName = localProfileName()
    val localLists by library.playlists.collectAsStateWithLifecycle()
    val localFollows by library.follows.collectAsStateWithLifecycle()
    var confirmDisconnect by rememberSaveable { mutableStateOf(false) }
    val chooser = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && activity != null) account.connectGmsCore(result.data, activity)
    }
    var choosing by rememberSaveable { mutableStateOf(false) }
    val systemChoose = {
        try { chooser.launch(account.chooseGmsCoreAccount()) }
        catch (_: ActivityNotFoundException) { account.cancelConsent(tr("ui_bb5c0d0fadd9")) }
    }
    val choose = { choosing = true }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(library::export) }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(library::import) }
    val subscriptions = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(library::importSubscriptions) }
    val history = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(library::importWatchHistory) }
    AnimatedScreenDialog(dismiss) { close, closeAfter ->
        val dismiss = close
        Surface(Modifier.fillMaxWidth().fillMaxHeight(0.90f), color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                WiPressIcon(WiIcons.Close, tr("ui_9e6ecd59558f"), dismiss, Modifier.size(48.dp))
                Spacer(Modifier.weight(1f))
                WiPressIcon(WiIcons.Settings, tr("ui_e3258c515ad0"), { closeAfter(settings) }, Modifier.size(48.dp))
            }
        LazyColumn(Modifier.fillMaxWidth().weight(1f).imePadding(), contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                ProfileHero(session.title ?: localName.ifBlank { "WeTube" }, session.avatarUrl ?: localProfilePhoto(),
                    session.handle ?: if (session.title != null) tr("ui_00a35916b5b8") else tr("ui_c2de910e94da"),
                    if (session.title != null) {
                        if (session.subscriptionsReady && session.playlistsReady) tr("ui_787308d213a0", session.subscriptions.size, session.playlists.size) else tr("ui_47cf3dd429d1")
                    } else tr("ui_48a15ac16353", localFollows.size, localLists.count { it.id != "local-favorites" }))
            }
            item {
                ProfileShortcuts(
                    Triple(WiIcons.Accounts, if (session.title != null) tr("ui_e5ff514cffcf") else tr("ui_9e7dc70dd1bb"), {
                        when {
                            session.gmsAvailable && activity != null -> choose()
                            account.configured && session.title == null -> account.begin()?.let(open)
                            else -> { account.checkGmsCore(); microgSetup = true }
                        }; Unit
                    }),
                    Triple(WiIcons.Private, tr("ui_493c80d6aebc"), { closeAfter(togglePrivate) }),
                    if (session.title != null) Triple(WiIcons.Refresh, tr("ui_4c287b4cf04e"), account::sync)
                    else Triple(WiIcons.Export, tr("ui_a92c8ed978c6"), { export.launch("WeTube-yedek.json") }),
                    enabled = !session.busy && !session.restoring, selected = if (privateMode) 1 else -1)
            }
            item { HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)) }
            item {
                ProfileOptionRow(headlineContent = { Text(tr("ui_e3258c515ad0")) }, leadingContent = { Icon(WiIcons.Settings, null) },
                    modifier = Modifier.clickable { closeAfter(settings) })
                openLibrary?.let { libraryPage ->
                    listOf(0 to "ui_3542142f887c", 1 to "ui_f0946e47ce91", 2 to "ui_16cf970540a4", 3 to "ui_aedef1a1961a").forEach { (page, title) ->
                        ProfileOptionRow(headlineContent = { Text(tr(title)) },
                            leadingContent = { Icon(if (page == 3) WiIcons.Download else if (page == 0) Icons.Outlined.History else WiIcons.Bookmark, null) },
                            modifier = Modifier.clickable { closeAfter { libraryPage(page) } })
                    }
                }
            }
            item(key = "account-selector") {
                androidx.compose.animation.AnimatedVisibility(choosing,
                    enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)) + androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(220)),
                    exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)) + androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(180))) {
                    Column(Modifier.padding(top = 8.dp)) {
                        SectionTitle(tr("ui_22166bda1d43"))
                        session.gmsAccounts.forEach { name ->
                            ProfileOptionRow(headlineContent = { Text(name, maxLines = 2) },
                                supportingContent = { Text(tr("ui_00380227a9a5")) },
                                leadingContent = { AccountAvatar(name, null, Modifier.size(40.dp)) },
                                modifier = Modifier.clickable(enabled = !session.busy && activity != null) {
                                    activity?.let { account.connectKnownGmsCoreAccount(name, it) }; choosing = false
                                })
                        }
                        ProfileOptionRow(headlineContent = { Text(tr("ui_abc062c63ac1")) },
                            leadingContent = { Icon(WiIcons.Accounts, null) },
                            modifier = Modifier.clickable(enabled = !session.busy) { systemChoose(); choosing = false })
                        TextButton({ choosing = false }, Modifier.padding(horizontal = 16.dp)) { Text(tr("ui_14d2482077ea")) }
                    }
                }
            }
            if (!choosing && session.title != null) {
                item {
                    if (session.gmsConsentRequired) Button(choose, Modifier.fillMaxWidth().padding(16.dp), enabled = !session.busy && activity != null) {
                        Text(tr("ui_7868317dc39e"))
                    }
                    ProfileOptionRow(headlineContent = { Text(tr("ui_76d9a3941f53")) },
                        leadingContent = { Icon(WiIcons.Logout, null) },
                        modifier = Modifier.clickable(enabled = !session.busy) { confirmDisconnect = true })
                }
            } else if (!choosing && !session.restoring) {
                item {
                    Surface(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(tr("ui_98ed775bf982"), style = MaterialTheme.typography.titleMedium)
                            Text(tr("ui_89a1e104f764"), style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = {
                                when {
                                    session.gmsAvailable && activity != null -> choose()
                                    account.configured -> account.begin()?.let(open)
                                    else -> microgSetup = true
                                }
                            }, enabled = !session.busy, modifier = Modifier.fillMaxWidth()) {
                                Text(if (session.gmsAvailable) tr("ui_e24ef86ae314") else if (account.configured) tr("ui_9e7dc70dd1bb") else "GmsCore’u kur")
                            }
                        }
                    }
                }
                item { LocalProfileSection() }
                item {
                    ProfileOptionRow(headlineContent = { Text(tr("ui_d28001801251")) },
                        modifier = Modifier.clickable { subscriptions.launch(arrayOf("text/*", "application/zip", "application/octet-stream")) })
                    ProfileOptionRow(headlineContent = { Text(tr("ui_a8fe986d53b5")) },
                        modifier = Modifier.clickable { history.launch(arrayOf("application/json", "text/*")) })
                }
                if (localName.isNotBlank()) item {
                    ProfileOptionRow(headlineContent = { Text(tr("ui_1051addaca83")) }, leadingContent = { Icon(WiIcons.Import, null) },
                        modifier = Modifier.clickable { import.launch(arrayOf("application/json")) })
                }
            }
            if (session.restoring || session.connectingGmsCore || session.awaitingConsent) item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(tr("ui_0923b2ec2fcb"), style = MaterialTheme.typography.bodyMedium)
                    TextButton({ if (session.connectingGmsCore) account.cancelGmsCoreConnection() else account.cancelConsent() }) { Text(tr("ui_14d2482077ea")) }
                }
            }
            session.message?.let { message -> item {
                val help = accountRecoveryHelp(message, session.gmsInstalled)
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (help != null) Text(dev.PLACEHOLDER.app.common.UiText.source(help.title), style = MaterialTheme.typography.titleMedium)
                    Text(dev.PLACEHOLDER.app.common.UiText.source(message), style = MaterialTheme.typography.bodySmall)
                    help?.steps?.forEachIndexed { index, step -> Text("${index + 1}. ${dev.PLACEHOLDER.app.common.UiText.source(step)}", style = MaterialTheme.typography.bodyMedium) }
                    if (help != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton({ microgSetup = true }) { Text(tr("ui_99cece6c5748")) }
                        TextButton(account::checkGmsCore) { Text(tr("ui_ca2f77a3a651")) }
                    }
                }
            } }
            item { ProfileOptionRow(headlineContent = { Text(tr("ui_eac0383206c4")) },
                supportingContent = { Text(if (session.gmsAvailable) tr("ui_81c46fc1901f") else tr("ui_d765287345d5")) },
                leadingContent = { Icon(WiIcons.Accounts, null) },
                modifier = Modifier.clickable { account.checkGmsCore(); microgSetup = true }) }
        }
    }
    }
    }
    if (microgSetup) AlertDialog(onDismissRequest = { microgSetup = false },
        title = { Text(tr("ui_72761bf31070")) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr("ui_bb1644ab9067"))
                Text(if (session.gmsAvailable) tr("ui_ff0b311ffb0c", session.gmsAccounts.size) else session.gmsSetupIssue ?: tr("ui_1ffb5a30b0b2"))
                if (session.gmsInstalled) {
                    OutlinedButton({ launchServiceSettings(account.gmsSettings()) }, Modifier.fillMaxWidth()) { Text(tr("ui_3d720beb81b0")) }
                    OutlinedButton({ launchServiceSettings(account.gmsNotificationSettings()) }, Modifier.fillMaxWidth()) { Text(tr("ui_5066a2c99db9")) }
                    if (session.gmsNotificationsBlocked) Text(tr("ui_7005e3c32433"))
                    Button({ microgSetup = false; choose() }, Modifier.fillMaxWidth(), enabled = session.gmsAvailable && !session.busy && activity != null) { Text(tr("ui_e24ef86ae314")) }
                } else {
                    Button({ open(GMS_CORE_RELEASES) }, Modifier.fillMaxWidth()) { Text(tr("ui_946207e1b667")) }
                    TextButton(account::checkGmsCore) { Text(tr("ui_39827b8e4f46")) }
                }
            }
        },
        confirmButton = { TextButton({ microgSetup = false }) { Text(tr("ui_9e6ecd59558f")) } },
        dismissButton = { TextButton(account::checkGmsCore) { Text(tr("ui_ca2f77a3a651")) } })
    if (confirmDisconnect) ActionConfirmationSheet(tr("ui_71c9bd014aa2"),
        tr("ui_5698f0aa3d3b"),
        dismiss = { confirmDisconnect = false }, confirm = { confirmDisconnect = false; account.disconnect() },
        confirmLabel = tr("ui_76d9a3941f53"))

}

@Composable
internal fun accountBrowser(onError: () -> Unit): (String) -> Unit {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val toolbarColor = MaterialTheme.colorScheme.surface.toArgb()
    return { url ->
        val browserPackage = CustomTabsClient.getPackageName(context, null)
        val opened = if (browserPackage != null) {
            try {
                val tab = CustomTabsIntent.Builder()
                    .setDefaultColorSchemeParams(
                        CustomTabColorSchemeParams.Builder().setToolbarColor(toolbarColor).build(),
                    )
                    .setShowTitle(true)
                    .build()
                tab.intent.setPackage(browserPackage)
                tab.launchUrl(context, Uri.parse(url))
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        } else {
            false
        }
        if (!opened) {
            try {
                uriHandler.openUri(url)
            } catch (_: IllegalArgumentException) {
                onError()
            }
        }
    }
}


