package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max
import kotlin.math.min
import androidx.compose.ui.unit.dp

internal fun highlightForeground(color: Color): Color = if (color.luminance() > 0.179f) Color.Black else Color.White

internal fun readableHighlightIcon(accent: Color, surface: Color, fallback: Color): Color {
    val contrast = (max(accent.luminance(), surface.luminance()) + 0.05f) / (min(accent.luminance(), surface.luminance()) + 0.05f)
    return if (contrast >= 3f) accent else fallback
}

@Composable
internal fun highlightColors(): Pair<Color, Color> {
    val background = LocalButtonAppearance.current.buttonHighlight?.let(::Color) ?: MaterialTheme.colorScheme.onSurface
    return background to highlightForeground(background)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HighlightSettings(appearance: Appearance, change: (Appearance) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(tr("ui_71959a403083"), style = MaterialTheme.typography.titleSmall)
            Text(tr("ui_577056f2d9d8"), style = MaterialTheme.typography.bodySmall)
        }
        WiActionIcon(WiIcons.Palette, tr("ui_47b547af5a37"), { editing = true }, selected = true)
    }
    if (editing) {
        var color by remember { mutableStateOf(Color(appearance.buttonHighlight ?: 0xFFFFFFFF.toInt())) }
        val hsv = remember(color) { FloatArray(3).also { android.graphics.Color.colorToHSV(color.toArgb(), it) } }
        ModalBottomSheet(onDismissRequest = { editing = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(tr("ui_622306c85958"), style = MaterialTheme.typography.titleLarge)
                Surface(color = color, contentColor = highlightForeground(color), shape = MaterialTheme.shapes.medium) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
                        Icon(WiIcons.Bookmark, null); Spacer(Modifier.width(8.dp)); Text(tr("ui_d528ff133ae4"))
                    }
                }
                ColorWheel(hsv[0], hsv[1], Modifier.align(Alignment.CenterHorizontally)) { hue, saturation ->
                    color = Color.hsv(hue, saturation, hsv[2])
                }
                Slider(hsv[2], { color = Color.hsv(hsv[0], hsv[1], it) }, valueRange = 0.1f..1f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton({ change(appearance.copy(buttonHighlight = null)); editing = false }) { Text(tr("ui_d6c79520c9fa")) }
                    Button({ change(appearance.copy(buttonHighlight = color.toArgb())); editing = false }) { Text(tr("ui_3dcd206b1876")) }
                }
            }
        }
    }
}
