package dev.PLACEHOLDER.app.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

internal fun isPortraitVideo(aspectRatio: Float) = aspectRatio.isFinite() && aspectRatio > 0f && aspectRatio < 1f

@Composable
internal fun FullscreenMode(enabled: Boolean, portraitVideo: Boolean = false) {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity, enabled, portraitVideo) {
        val window = activity?.window
        val insets = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val previousOrientation = activity?.requestedOrientation
        val previousBehavior = insets?.systemBarsBehavior
        if (enabled) {
            activity?.requestedOrientation = if (portraitVideo) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            insets?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insets?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (enabled) {
                insets?.show(WindowInsetsCompat.Type.systemBars())
                previousBehavior?.let { insets?.systemBarsBehavior = it }
                previousOrientation?.let { activity?.requestedOrientation = it }
            }
        }
    }
}

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.takeUnless { it === this }?.findActivity()
    else -> null
}
