package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.PLACEHOLDER.app.AccountViewModel
import dev.PLACEHOLDER.app.LibraryViewModel
import dev.PLACEHOLDER.app.accountChannelId
import dev.PLACEHOLDER.app.database.FollowRecord
import dev.PLACEHOLDER.app.data.library.followSoundKey
import dev.PLACEHOLDER.app.data.library.normalizedFollowSound
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.NotificationsOff

@Composable
internal fun SubscriptionChannelsScreen(channels: List<FollowRecord>, avatars: Map<String?, String?>,
    loadAvatar: (String) -> Unit, dismiss: () -> Unit, openChannel: (String) -> Unit) {
    val library: LibraryViewModel = hiltViewModel()
    val account: AccountViewModel = hiltViewModel()
    val session by account.state.collectAsStateWithLifecycle()
    val local by library.follows.collectAsStateWithLifecycle()
    val sounds by library.followSounds.collectAsStateWithLifecycle()
    val preferences = remember(local) { local.associateBy { it.channelUrl } }
    val context = LocalContext.current
    val reminderPrefs = remember { context.getSharedPreferences("subscription-reminders", 0) }
    var reminderUntil by remember { mutableLongStateOf(reminderPrefs.getLong("until", 0)) }
    var query by remember { mutableStateOf("") }
    val filtered = remember(channels, query) { filterSubscriptionChannels(channels, query) }
    var notificationsAllowed by remember { mutableStateOf(androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        notificationsAllowed = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    var previousMessage by remember { mutableStateOf(session.message) }
    var feedback by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(session.message) {
        if (session.message != previousMessage) { previousMessage = session.message; feedback = session.message }
    }
    var pendingPermission by remember { mutableStateOf<Pair<FollowRecord, String>?>(null) }
    var soundChannel by remember { mutableStateOf<FollowRecord?>(null) }
    var remove by remember { mutableStateOf<FollowRecord?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingPermission?.let { (channel, sound) -> library.configureFollowNotifications(channel.channelUrl, channel.name, true, sound) }
        pendingPermission = null
    }
    fun setNotifications(channel: FollowRecord, enabled: Boolean, sound: String = "default") {
        if (enabled && Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            pendingPermission = channel to sound
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else library.configureFollowNotifications(channel.channelUrl, channel.name, enabled, sound)
    }
    Dialog(dismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    WiPressIcon(WiIcons.Back, tr("ui_4928cfc92f64"), dismiss, Modifier.size(48.dp))
                    Text(tr("ui_439f1e672573"), Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.titleLarge)
                }
                Text(tr("ui_6e18fe5260c0", channels.size), Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(WiIcons.Search, null, Modifier.size(22.dp))
                        androidx.compose.foundation.text.BasicTextField(query, { query = it }, singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f).padding(14.dp), decorationBox = { field ->
                                Box { if (query.isEmpty()) Text(androidx.compose.ui.res.stringResource(dev.PLACEHOLDER.app.R.string.subscription_search), color = MaterialTheme.colorScheme.onSurfaceVariant); field() }
                            })
                        if (query.isNotEmpty()) WiPressIcon(WiIcons.Close, tr("ui_4928cfc92f64"), { query = "" }, Modifier.size(40.dp))
                    }
                }
                if (!notificationsAllowed && System.currentTimeMillis() >= reminderUntil) {
                    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(WiIcons.Bell, null, Modifier.size(24.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(tr("ui_66f6ad41ffb2"), style = MaterialTheme.typography.titleSmall)
                                Text(tr("ui_ea62ecf072a8"), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            var reminderMenu by remember { mutableStateOf(false) }
                            Box {
                                WiActionIcon(WiIcons.More, tr("ui_35fd9dc7cafe"), { reminderMenu = true })
                                DropdownMenu(reminderMenu, { reminderMenu = false }) {
                                    DropdownMenuItem({ Text(tr("ui_bb0ef1c9a958")) }, {
                                        reminderMenu = false
                                        context.openExternalSafely(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                                    })
                                    DropdownMenuItem({ Text(androidx.compose.ui.res.stringResource(dev.PLACEHOLDER.app.R.string.remind_later)) }, {
                                        reminderMenu = false; reminderUntil = System.currentTimeMillis() + 86_400_000
                                        reminderPrefs.edit().putLong("until", reminderUntil).apply()
                                    })
                                    DropdownMenuItem({ Text(androidx.compose.ui.res.stringResource(dev.PLACEHOLDER.app.R.string.remind_never)) }, {
                                        reminderMenu = false; reminderUntil = Long.MAX_VALUE
                                        reminderPrefs.edit().putLong("until", reminderUntil).apply()
                                    })
                                }
                            }
                        }
                    }
                }
                feedback?.let { message ->
                    Text(dev.PLACEHOLDER.app.common.UiText.source(message), Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(filtered, key = { it.channelUrl }) { channel ->
                        LaunchedEffect(channel.channelUrl, avatars[channel.channelUrl]) {
                            if (avatars[channel.channelUrl].isNullOrBlank()) loadAvatar(channel.channelUrl)
                        }
                        val enabled = preferences[channel.channelUrl]?.notificationsEnabled == true
                        val sound = normalizedFollowSound(sounds[followSoundKey(channel.channelUrl)])
                        var menu by remember(channel.channelUrl) { mutableStateOf(false) }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f).clickable { openChannel(channel.channelUrl) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                AccountAvatar(channel.name, avatars[channel.channelUrl], Modifier.size(48.dp))
                                Column(Modifier.padding(start = 16.dp)) {
                                    Text(channel.name, style = MaterialTheme.typography.titleSmall)
                                    Text(if (!enabled) tr("ui_b6f7b8ae3ea8") else if (sound == "silent") tr("ui_60dc9cf63ed6") else tr("ui_8e6f59514b39"),
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Box {
                                IconButton({ menu = true }) { Icon(when { !enabled -> Icons.Outlined.NotificationsOff
                                    sound == "silent" -> Icons.Outlined.NotificationsNone
                                    else -> Icons.Outlined.NotificationsActive }, tr("ui_3ebdee914742")) }
                                DropdownMenu(menu, { menu = false }) {
                                    DropdownMenuItem(text = { Text(tr("ui_8daf748e7123")) }, leadingIcon = { Icon(Icons.Outlined.NotificationsActive, null) },
                                        onClick = { menu = false; setNotifications(channel, true, if (sound == "silent") "default" else sound) })
                                    DropdownMenuItem(text = { Text(tr("ui_60dc9cf63ed6")) }, leadingIcon = { Icon(Icons.Outlined.NotificationsNone, null) },
                                        onClick = { menu = false; setNotifications(channel, true, "silent") })
                                    DropdownMenuItem(text = { Text(tr("ui_67866966974e")) }, leadingIcon = { Icon(Icons.Outlined.NotificationsOff, null) },
                                        onClick = { menu = false; setNotifications(channel, false, sound) })
                                    DropdownMenuItem(text = { Text(tr("ui_96ce43c32e21")) }, onClick = { menu = false; soundChannel = channel })
                                    DropdownMenuItem(text = { Text(tr("ui_3a4340b0ef25")) }, onClick = { menu = false; remove = channel })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    soundChannel?.let { channel ->
        NotificationToneSheet(channel.name, normalizedFollowSound(sounds[followSoundKey(channel.channelUrl)]),
            { soundChannel = null }, { sound -> soundChannel = null; setNotifications(channel, true, sound) })
    }
    remove?.let { channel ->
        AlertDialog(onDismissRequest = { remove = null }, title = { Text(tr("ui_bb2b90c93fea")) },
            text = { Text(channel.name) }, confirmButton = {
                TextButton({
                    val id = accountChannelId(channel.channelUrl)
                    if (session.canUseAccount && id != null) {
                        account.setSubscribed(id, channel.name, false)
                        library.unfollow(channel.channelUrl)
                    } else if (session.title == null) library.unfollow(channel.channelUrl)
                    remove = null
                }, enabled = session.title == null || session.canUseAccount) { Text(tr("ui_3a4340b0ef25")) }
            }, dismissButton = { TextButton({ remove = null }) { Text(tr("ui_14d2482077ea")) } })
    }
}

internal fun filterSubscriptionChannels(channels: List<FollowRecord>, query: String): List<FollowRecord> {
    val words = query.trim().split(Regex("\\s+")).filter(String::isNotBlank)
    return if (words.isEmpty()) channels else channels.filter { channel -> words.all { channel.name.filter(Char::isLetterOrDigit).contains(it.filter(Char::isLetterOrDigit), ignoreCase = true) } }
}
