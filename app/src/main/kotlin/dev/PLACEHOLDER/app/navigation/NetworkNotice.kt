package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay

@Composable
internal fun NetworkNotice(snackbar: SnackbarHostState, playback: dev.PLACEHOLDER.app.media.PlaybackConnection, showNotice: Boolean = true, onConnectionChanged: (Boolean) -> Unit = {}): Boolean {
    val context = LocalContext.current
    val connection by playback.network.collectAsStateWithLifecycle()
    val online = connection.online
    val weak = weakLink(connection.downstreamKbps)
    val transport = connection.transport
    var previousTransport by remember { mutableStateOf(transport.takeIf { online }) }
    var wasOffline by remember { mutableStateOf(!online) }
    var lastWeakNotice by remember { mutableLongStateOf(0L) }
    LaunchedEffect(online) { onConnectionChanged(online) }
    LaunchedEffect(online, transport, showNotice) {
        if (snackbar.currentSnackbarData?.visuals is NetworkSnackbar) snackbar.currentSnackbarData?.dismiss()
        if (online) {
            val message = transportChange(previousTransport, transport) ?: if (wasOffline) when (transport) {
                NetworkTransport.WIFI -> "wifi"; NetworkTransport.MOBILE -> "mobile"; else -> null
            } else null
            wasOffline = false
            previousTransport = transport
            if (message != null) snackbar.showSnackbar(NetworkSnackbar(context.getString(if (message == "mobile")
                dev.PLACEHOLDER.app.R.string.network_switched_mobile else dev.PLACEHOLDER.app.R.string.network_switched_wifi)))
        } else {
            wasOffline = true
            if (showNotice) snackbar.showSnackbar(NetworkSnackbar(tr("ui_931f4d6f1ca5"), SnackbarDuration.Long))
        }
    }
    LaunchedEffect(online, weak) {
        if (online && weak) {
            delay(3_000)
            val now = android.os.SystemClock.elapsedRealtime()
            if (lastWeakNotice == 0L || now - lastWeakNotice >= 60_000) {
                lastWeakNotice = now
                snackbar.showSnackbar(NetworkSnackbar(context.getString(dev.PLACEHOLDER.app.R.string.weak_connection)))
            }
        }
    }
    return online
}

internal fun weakLink(downstreamKbps: Int): Boolean = downstreamKbps in 1 until 1_500

internal typealias NetworkTransport = dev.PLACEHOLDER.app.media.PlaybackTransport
internal fun transportChange(previous: NetworkTransport?, current: NetworkTransport?): String? = when {
    previous == NetworkTransport.WIFI && current == NetworkTransport.MOBILE -> "mobile"
    previous == NetworkTransport.MOBILE && current == NetworkTransport.WIFI -> "wifi"
    else -> null
}
internal class NetworkSnackbar(override val message: String, override val duration: SnackbarDuration = SnackbarDuration.Short) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction = true
}
