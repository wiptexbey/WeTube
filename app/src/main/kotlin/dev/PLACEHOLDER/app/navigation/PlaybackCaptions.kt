package dev.PLACEHOLDER.app.navigation

import android.graphics.Typeface
import android.util.TypedValue
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import dev.PLACEHOLDER.app.media.CaptionStyle
import dev.PLACEHOLDER.app.media.PlaybackConnection

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun PlaybackCaptions(playback: PlaybackConnection, style: CaptionStyle, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val controller by playback.captionPlayer.collectAsStateWithLifecycle()
    val view = remember(context) { SubtitleView(context).apply {
        setViewType(SubtitleView.VIEW_TYPE_CANVAS)
        setApplyEmbeddedStyles(false)
        setApplyEmbeddedFontSizes(false)
        setBottomPaddingFraction(.04f)
        isClickable = false; isFocusable = false
    } }
    DisposableEffect(controller, view) {
        val player = controller
        fun clear() { view.setCues(null) }
        val listener = object : Player.Listener {
            override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) { clear() }
            override fun onCues(cueGroup: CueGroup) { view.setCues(cueGroup.cues) }
            override fun onMediaItemTransition(item: androidx.media3.common.MediaItem?, reason: Int) { clear() }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_IDLE || state == Player.STATE_ENDED) clear()
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) { clear() }
        }
        player?.currentCues?.let(listener::onCues)
        player?.addListener(listener)
        onDispose { player?.removeListener(listener); view.setCues(null) }
    }
    key(view) { AndroidView(factory = { view }, modifier = modifier, update = {
        it.applyCaptionStyle(style)
    }) }
}

internal fun captionTypeface(style: CaptionStyle): Typeface = Typeface.create(
    dev.PLACEHOLDER.app.media.captionFontFamilies[style.font] ?: "sans-serif",
    when { style.bold && style.italic -> Typeface.BOLD_ITALIC; style.bold -> Typeface.BOLD; style.italic -> Typeface.ITALIC; else -> Typeface.NORMAL },
)

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun SubtitleView.applyCaptionStyle(style: CaptionStyle) {
    val validated = style.validated()
    val background = (validated.backgroundColor.toInt() and 0x00FFFFFF) or ((validated.backgroundOpacity * 255).toInt() shl 24)
    val foreground = (validated.textColor.toInt() and 0x00FFFFFF) or ((validated.textOpacity * 255).toInt() shl 24)
    val edge = when (validated.edge) {
        "none" -> CaptionStyleCompat.EDGE_TYPE_NONE
        "shadow" -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        else -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
    }
    setStyle(CaptionStyleCompat(foreground, background, android.graphics.Color.TRANSPARENT,
        edge, android.graphics.Color.BLACK, captionTypeface(validated)))
    setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, validated.size.toFloat())
}
