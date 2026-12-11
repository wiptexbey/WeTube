package dev.PLACEHOLDER.app.media.player

import android.content.Context
import androidx.media3.exoplayer.ExoPlayer

interface ExoPlayerFactory {
    fun create(context: Context): ExoPlayer
}
