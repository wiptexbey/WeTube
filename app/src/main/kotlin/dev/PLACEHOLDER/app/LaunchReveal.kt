package dev.PLACEHOLDER.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

@Composable
internal fun LaunchReveal(enabled: Boolean, logoColor: Color, backdrop: Color? = null, style: LogoStyle = LogoStyle.OPEN_SOURCE, onFinished: () -> Unit = {}, content: @Composable () -> Unit) {
    val clock = remember { Animatable(0f) }
    var finished by remember { mutableStateOf(!enabled) }
    val symbol = remember(style) {
        PathParser().parsePathString(style.path).toPath()
    }
    val revealMask = remember { Path() }
    val background = backdrop ?: MaterialTheme.colorScheme.background
    val finishedCallback by rememberUpdatedState(onFinished)
    LaunchedEffect(enabled) {
        if (enabled) {
            kotlinx.coroutines.withContext(object : androidx.compose.ui.MotionDurationScale { override val scaleFactor = 1f }) {
                clock.animateTo(1850f, tween(1850, easing = LinearEasing))
            }
            finished = true
            finishedCallback()
        }
    }
    Box(Modifier.fillMaxSize()) {
        content()
        if (!finished) Canvas(Modifier.fillMaxSize()) {
            val ms = clock.value
            val exit = FastOutSlowInEasing.transform(launchPhase(ms, 1450f, 1850f))
            val opacity = 1f - exit
            drawRect(background, alpha = opacity)
            val expand = FastOutSlowInEasing.transform(launchPhase(ms, 100f, 500f))
            val width = 8.dp.toPx() + (160.dp.toPx() - 8.dp.toPx()) * expand
            val height = 8.dp.toPx() + (160.dp.toPx() * 265f / 382f - 8.dp.toPx()) * expand
            val origin = Offset((size.width - width) / 2f, (size.height - height) / 2f)
            withTransform({ scale(1f + 7f * exit, 1f + 7f * exit, center) }) {
                drawRoundRect(logoColor, origin, Size(width, height),
                    CornerRadius(4.dp.toPx() + (160.dp.toPx() * 65f / 382f - 4.dp.toPx()) * expand),
                    alpha = opacity)
                val reveal = launchPhase(ms, 500f, 1400f)
                if (reveal > 0f) withTransform({
                    translate(origin.x, origin.y)
                    scale(width / 382f, height / 265f, Offset.Zero)
                    translate(-65f, -123f)
                }) {
                    if (reveal >= 1f) drawPath(symbol, Color.White, alpha = opacity)
                    else {
                        revealMask.reset()
                        revealMask.moveTo(256f, 255f)
                        revealMask.arcTo(Rect(156f, 155f, 356f, 355f), 70f, -320f * reveal, false)
                        revealMask.close()
                        clipPath(revealMask) { drawPath(symbol, Color.White, alpha = opacity) }
                    }
                }
            }
        }
    }
}

internal fun launchPhase(ms: Float, start: Float, end: Float): Float =
    ((ms - start) / (end - start)).coerceIn(0f, 1f)
