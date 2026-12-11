package dev.PLACEHOLDER.app.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.R
import dev.PLACEHOLDER.app.LogoStyle

@Composable
internal fun BrandingSettings(appearance: Appearance, change: (Appearance) -> Unit) {
    var preview by remember { mutableStateOf(false) }
    Text(stringResource(R.string.branding_title), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleSmall)
    val symbol = remember { PathParser().parsePathString(LogoStyle.OPEN_SOURCE.path).toPath() }
    Surface(color = appearance.launchBackground ?: MaterialTheme.colorScheme.background,
        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
            if (preview) dev.PLACEHOLDER.app.LaunchReveal(true, appearance.logoColor,
                appearance.launchBackground, onFinished = { preview = false }) { Box(Modifier.fillMaxSize()) }
            else {
            Canvas(Modifier.size(120.dp, (120f * 265 / 382).dp)) {
                drawRoundRect(appearance.logoColor, cornerRadius = CornerRadius(size.width * 65 / 382))
                withTransform({ scale(size.width / 382, size.height / 265, Offset.Zero); translate(-65f, -123f) }) {
                    drawPath(symbol, Color.White)
                }
            }
            }
        }
    }
    TextButton({ preview = true }, enabled = !preview) { Text(stringResource(R.string.branding_preview)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.branding_theme_option), Modifier.weight(1f))
        Switch(appearance.launchUsesTheme, { change(appearance.copy(launchUsesTheme = it)) })
    }
}
