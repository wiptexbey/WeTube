package dev.PLACEHOLDER.app.navigation

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.R

@Composable
internal fun LinkOpeningSettings() {
    val context = LocalContext.current
    Column {
        Text(stringResource(R.string.link_opening_help), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        WiSettingRow(headlineContent = { Text(stringResource(R.string.link_opening_button)) },
            modifier = Modifier.clickable {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                val target = if (Build.VERSION.SDK_INT >= 31) Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, fallback.data) else fallback
                val supported = if (target.resolveActivity(context.packageManager) != null) target else fallback
                context.openExternalSafely(supported)
            })
    }
}
