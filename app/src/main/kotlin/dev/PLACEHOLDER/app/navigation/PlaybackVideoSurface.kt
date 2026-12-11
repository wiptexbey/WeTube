package dev.PLACEHOLDER.app.navigation

import android.view.TextureView
import android.graphics.SurfaceTexture
import android.view.Surface
import androidx.media3.common.Player
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.PLACEHOLDER.app.media.PlaybackConnection

internal val LocalPlaybackVideoSurface = compositionLocalOf<@Composable (Modifier, Boolean) -> Unit> {
    { _, _ -> error("Playback surface is missing") }
}

@Composable
internal fun ProvidePlaybackVideoSurface(playback: PlaybackConnection, content: @Composable () -> Unit) {
    val surface = remember(playback) {
        movableContentOf<Modifier, Boolean> { modifier, keepOn ->
            val controller by playback.controller.collectAsStateWithLifecycle()
            controller?.let { player ->
                key(player) {
                    val output = remember(player) { RetainedVideoOutput(player) }
                    DisposableEffect(output) { onDispose { output.release() } }
                    AndroidView(
                        factory = { context -> TextureView(context).also { output.attach(it) } },
                        modifier = modifier,
                        update = { it.keepScreenOn = keepOn },
                        onRelease = {
                            it.keepScreenOn = false
                        },
                    )
                }
            }
        }
    }
    CompositionLocalProvider(LocalPlaybackVideoSurface provides surface, content = content)
}

private class RetainedVideoOutput(private val player: Player) {
    private var texture: SurfaceTexture? = null
    private var surface: Surface? = null
    private var attached = false
    private var released = false

    fun attach(view: TextureView) {
        view.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(next: SurfaceTexture, width: Int, height: Int) {
                check(!released)
                attached = true
                val retained = texture
                if (retained == null) {
                    texture = next
                    surface = Surface(next).also(player::setVideoSurface)
                } else if (next !== retained) {
                    view.setSurfaceTexture(retained)
                }
            }

            override fun onSurfaceTextureDestroyed(value: SurfaceTexture): Boolean {
                attached = false
                // Reparenting must keep the decoder's surface and its last frame alive.
                return released || value !== texture
            }

            override fun onSurfaceTextureSizeChanged(value: SurfaceTexture, width: Int, height: Int) = Unit
            override fun onSurfaceTextureUpdated(value: SurfaceTexture) = Unit
        }
    }

    fun release() {
        if (released) return
        released = true
        surface?.let {
            player.clearVideoSurface(it)
            it.release()
        }
        if (!attached) texture?.release()
        surface = null
        texture = null
    }
}
