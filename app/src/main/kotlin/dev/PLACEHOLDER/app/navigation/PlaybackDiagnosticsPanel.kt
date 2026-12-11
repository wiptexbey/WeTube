package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.PLACEHOLDER.app.media.PlaybackConnection
import dev.PLACEHOLDER.app.media.PlaybackDiagnostics
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
internal fun PlaybackDiagnosticsPanel(playback: PlaybackConnection) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var snapshot by remember { mutableStateOf<PlaybackDiagnostics?>(null) }
    LaunchedEffect(playback, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                snapshot = playback.diagnostics()
                delay(1_000)
            }
        }
    }
    val current = snapshot
    if (current == null) {
        Text(tr("ui_8fc7c197ec70"), Modifier.padding(16.dp))
    } else {
        diagnosticRows(current).forEach { (label, value) ->
            ListItem(headlineContent = { Text(dev.PLACEHOLDER.app.common.UiText.source(label)) }, supportingContent = { Text(value) })
        }
    }
}

internal fun diagnosticRows(snapshot: PlaybackDiagnostics): List<Pair<String, String>> = buildList {
    if (snapshot.width > 0 && snapshot.height > 0) {
        val rate = snapshot.frameRate?.let { " · ${decimal(it.toDouble())} fps" }.orEmpty()
        add("Görüntü" to "${snapshot.width} × ${snapshot.height}$rate")
    }
    snapshot.videoCodec?.let { add("Video kodeği" to it) }
    snapshot.audioCodec?.let { add("Ses kodeği" to it) }
    snapshot.renderedFrames?.let { add("Gösterilen kareler" to it.toString()) }
    snapshot.droppedFrames?.let { add("Atlanan kareler" to it.toString()) }
    snapshot.bandwidthBps?.let { add("Tahmini bant genişliği" to "${decimal(it / 1_000_000.0)} Mb/s") }
    add("Tampon" to "${decimal(snapshot.bufferedMs / 1_000.0)} sn")
    snapshot.firstFrameMs?.let { add("İlk kareye kadar" to "$it ms") }
}

private fun decimal(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)
