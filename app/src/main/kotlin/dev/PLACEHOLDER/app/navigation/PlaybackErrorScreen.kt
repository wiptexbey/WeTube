package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import dev.PLACEHOLDER.app.data.repository.ContentIssue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal data class PlaybackErrorCopy(val title: String, val description: String, val network: Boolean)
internal fun playbackErrorCopy(message: String, unavailable: Boolean, issue: ContentIssue? = null): PlaybackErrorCopy {
    val network = !unavailable && listOf("ağ", "bağlantı", "network", "timeout", "zaman aşımı").any { message.contains(it, ignoreCase = true) }
    return when {
        issue == ContentIssue.AGE_RESTRICTED -> PlaybackErrorCopy(tr("ui_a3dea6d6fdb2"), tr("ui_ab58ab9de5d2"), false)
        issue == ContentIssue.PRIVATE -> PlaybackErrorCopy(tr("ui_14c133acde16"), tr("ui_e62b497696ce"), false)
        issue == ContentIssue.REGION_RESTRICTED -> PlaybackErrorCopy(tr("ui_ea3bb1cfa7fb"), tr("ui_acf7674359bc"), false)
        issue == ContentIssue.PAID -> PlaybackErrorCopy(tr("ui_7ad6df38b8f1"), tr("ui_e96838433ba1"), false)
        issue == ContentIssue.VERIFICATION -> PlaybackErrorCopy(tr("ui_58cfcb5a4c2c"), tr("ui_a0029f302f48"), false)
        issue == ContentIssue.SOURCE_CHANGED -> PlaybackErrorCopy(tr("ui_a8ed70833bc4"), tr("ui_68a807e881c0"), false)
        issue == ContentIssue.LOCAL_FILE -> PlaybackErrorCopy(tr("ui_bef4e5dee9c5"), tr("ui_f85c47f0e5b3"), false)
        issue == ContentIssue.UNSUPPORTED -> PlaybackErrorCopy(tr("ui_1acb1a2db939"), tr("ui_73a19a5a7302"), false)
        issue == ContentIssue.NETWORK || network -> PlaybackErrorCopy(tr("ui_d94756cd53de"), tr("ui_b61592269be7"), true)
        unavailable -> PlaybackErrorCopy(tr("ui_3469552cbb4b"), tr("ui_305ebd3e6392"), false)
        else -> PlaybackErrorCopy(tr("ui_609c4f5916f2"), tr("ui_454afdaf61ec"), false)
    }
}

@Composable
internal fun PlaybackErrorScreen(message: String, unavailable: Boolean, retry: () -> Unit, back: () -> Unit,
    issue: ContentIssue? = null, official: (() -> Unit)? = null, networkSettings: (() -> Unit)? = null,
    lowerQuality: (() -> Unit)? = null) {
    val copy = playbackErrorCopy(message, unavailable, issue)
    var details by remember(message, issue) { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val compact = maxHeight < 190.dp
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(if (copy.network) Icons.Outlined.WifiOff else Icons.Outlined.ErrorOutline,
                    null, Modifier.size(if (compact) 24.dp else 30.dp), tint = Color.White.copy(alpha = 0.7f))
                Text(copy.title, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleSmall,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (!compact) Text(tr("ui_d96318a53b01"), Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(retry, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) { Text(tr("ui_7ba41f54b2fe")) }
                    TextButton({ details = true }, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) { Text(tr("ui_dcecde777809")) }
                    TextButton(back, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) { Text(tr("ui_4928cfc92f64")) }
                }
            }
        }
    }
    if (details) ContentPanel({ details = false }) {
        Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
            PanelHeading(copy.title, { details = false })
            Surface(Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f)) {
                Text(copy.description, Modifier.padding(18.dp), style = MaterialTheme.typography.bodyMedium)
            }
            if (copy.network && networkSettings != null) TextButton({ details = false; networkSettings() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(tr("ui_3b73f1327b60")) }
            if (lowerQuality != null && issue == null) TextButton({ details = false; lowerQuality() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(tr("ui_24249eef42fa")) }
            if (official != null) TextButton({ details = false; official() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(tr("ui_78408d175dbb")) }
            Spacer(Modifier.height(16.dp))
        }
    }
}
