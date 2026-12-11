package dev.PLACEHOLDER.app.media

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*

enum class PlaybackTransport { WIFI, MOBILE, OTHER }
data class PlaybackNetwork(val online: Boolean = false, val transport: PlaybackTransport? = null,
    val metered: Boolean = true, val downstreamKbps: Int = 0) {
    val limitedData: Boolean get() = metered || transport == PlaybackTransport.MOBILE
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<PlaybackNetwork>.settledNetwork(resample: () -> PlaybackNetwork): Flow<PlaybackNetwork> = mapLatest {
    if (it.online) it else { delay(3_000); resample() }
}

@Singleton
class PlaybackNetworkMonitor @Inject constructor(@ApplicationContext context: Context) {
    private val manager = context.getSystemService(ConnectivityManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private fun snapshot() = capabilities(manager?.getNetworkCapabilities(manager.activeNetwork))
    fun hasInternetNow(): Boolean = snapshot().online
    val state = callbackFlow {
        var current: Network? = null
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { current = network; trySend(PlaybackNetwork()) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                if (network == current) trySend(capabilities(caps))
            }
            override fun onLost(network: Network) {
                if (network == current) { current = null; trySend(PlaybackNetwork()) }
            }
        }
        manager?.registerDefaultNetworkCallback(callback)
        awaitClose { manager?.unregisterNetworkCallback(callback) }
    }.settledNetwork(::snapshot).distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, snapshot())
}

private fun capabilities(caps: NetworkCapabilities?): PlaybackNetwork {
    if (caps == null) return PlaybackNetwork()
    return PlaybackNetwork(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED), when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> PlaybackTransport.WIFI
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> PlaybackTransport.MOBILE
        else -> PlaybackTransport.OTHER
    }, !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED), caps.linkDownstreamBandwidthKbps)
}

internal fun dataSaverQuality(device: dev.PLACEHOLDER.app.model.VideoQuality, enabled: Boolean, metered: Boolean, maxHeight: Int): dev.PLACEHOLDER.app.model.VideoQuality {
    if (!enabled || !metered) return device
    return dev.PLACEHOLDER.app.model.VideoQuality.entries.filter { it != dev.PLACEHOLDER.app.model.VideoQuality.AUTO && it.maxHeight <= minOf(device.maxHeight, maxHeight) }
        .maxByOrNull { it.maxHeight } ?: dev.PLACEHOLDER.app.model.VideoQuality.P144
}
