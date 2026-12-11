package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.designsystem.theme.AppTheme
import dev.PLACEHOLDER.app.designsystem.theme.ThemeMode
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun AppearanceSettings(appearance: Appearance, change: (Appearance) -> Unit) {
    var previewTab by remember { mutableStateOf("home") }
    var editPalette by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        AppearancePreview(appearance, previewTab) { previewTab = it }
        Text(tr("ui_6986069e946a"), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ThemeMode.entries.forEach { mode ->
                WiChoice(appearance.theme == mode, { change(appearance.copy(theme = mode)) },
                    label = { Text(dev.PLACEHOLDER.app.common.UiText.source(mode.label)) })
            }
        }
        Text(tr("ui_22ee62964c14"), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            themePalettes.forEach { (name, palette) ->
                PaletteChip(name, palette, appearance.palette == palette) { change(appearance.withPalette(palette)) }
            }
            appearance.customPalette?.let { palette ->
                if (themePalettes.none { it.second == palette }) {
                    PaletteChip(tr("ui_4aaa9f3d328d"), palette, appearance.palette == palette) { change(appearance.withPalette(palette)) }
                }
            }
            IconButton({ editPalette = true }) { Icon(Icons.Outlined.Add, tr("ui_af3acc8066b3")) }
        }
        HighlightSettings(appearance, change)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("AMOLED", Modifier.weight(1f))
            Switch(appearance.amoled, { change(appearance.copy(amoled = it)) })
        }
        BrandingSettings(appearance, change)
        HorizontalDivider()
        ButtonLayoutEditor(appearance, {}, change, embedded = true)
        TextButton({ change(Appearance()) }) { Text(tr("ui_03e3511cf822")) }
    }
    if (editPalette) {
        ColorEditor(appearance, { editPalette = false }, {
            change(it)
            editPalette = false
        })
    }

}

@Composable
private fun PaletteChip(name: String, palette: ThemePalette, selected: Boolean, apply: () -> Unit) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(if (pressed) .85f else 1f, label = "palette press")
    val outline = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant
    IconButton(apply, Modifier.graphicsLayer { scaleX = scale; scaleY = scale }.semantics {
        contentDescription = dev.PLACEHOLDER.app.common.UiText.source(name)
        this.selected = selected
    }, interactionSource = interaction) {
        Box(Modifier.size(34.dp).border(if (selected) 2.dp else 1.dp, outline, CircleShape)
            .padding(4.dp).background(Color(palette.accent), CircleShape))
    }
}

@Composable
private fun AppearancePreview(appearance: Appearance, selected: String, select: (String) -> Unit) {
    AppTheme(appearance.theme, appearance.accentColor, appearance.backgroundTint, appearance.amoled) {
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
            Column {
                var selectedAction by remember { mutableStateOf(false) }
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    WiPressIcon(Icons.Outlined.FavoriteBorder, dev.PLACEHOLDER.app.common.UiText.source("Beğen"), { selectedAction = !selectedAction }, Modifier.size(44.dp), isSelected = selectedAction)
                    WiPressIcon(Icons.Outlined.Share, dev.PLACEHOLDER.app.common.UiText.source("Paylaş"), {}, Modifier.size(44.dp))
                    WiPressIcon(Icons.Outlined.Search, dev.PLACEHOLDER.app.common.UiText.source("Ara"), {}, Modifier.size(44.dp))
                }
                BottomTabs("home", selected, appearance, select, preview = true)
            }
        }
    }
}

@Composable
private fun ColorEditor(
    appearance: Appearance,
    dismiss: () -> Unit,
    save: (Appearance) -> Unit,
) {
    var accent by remember { mutableStateOf(true) }
    var palette by remember { mutableStateOf(appearance.customPalette ?: appearance.palette) }
    val preview = appearance.withCustomPalette(palette)
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(tr("ui_7f900525af36")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                AppearancePreview(preview, "home") {}
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WiChoice(accent, { accent = true }, { Text(tr("ui_167ea57f8619")) })
                    WiChoice(!accent, { accent = false }, { Text(tr("ui_353e8f4b07e7")) })
                }
                val initial = if (accent) palette.accent else palette.surfaceTint ?: palette.accent
                val (hue, saturation, brightness) = remember(initial) {
                    FloatArray(3).also { android.graphics.Color.colorToHSV(initial, it) }
                }
                fun applyColor(h: Float, s: Float, v: Float) {
                    val argb = Color.hsv(h, s, v).toArgb()
                    palette = if (accent) palette.copy(accent = argb) else palette.copy(surfaceTint = argb)
                }
                ColorWheel(hue, saturation, Modifier.align(Alignment.CenterHorizontally)) { h, s ->
                    applyColor(h, s, brightness)
                }
                Text(tr("ui_28e4aa701d69"), style = MaterialTheme.typography.labelMedium)
                Slider(brightness.coerceAtLeast(0.05f), { applyColor(hue, saturation, it) },
                    colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = Color(initial), activeTrackColor = Color(initial)),
                    valueRange = 0.05f..1f,
                    modifier = Modifier.semantics { contentDescription = tr("ui_28e4aa701d69") })
            }
        },
        confirmButton = { TextButton({ save(preview) }) { Text(tr("ui_3dcd206b1876")) } },
        dismissButton = { TextButton(dismiss) { Text(tr("ui_14d2482077ea")) } },
    )
}

@Composable
internal fun ColorWheel(hue: Float, saturation: Float, modifier: Modifier, select: (Float, Float) -> Unit) {
    val onSelect by rememberUpdatedState(select)
    val hues = remember { (0..6).map { Color.hsv(it * 60f, 1f, 1f) } }
    Canvas(modifier.size(176.dp).semantics {
        contentDescription = tr("ui_b36ac55de374")
        progressBarRangeInfo = ProgressBarRangeInfo(hue, 0f..360f)
        setProgress {
            select(it.coerceIn(0f, 360f) % 360f, saturation.takeIf { it > 0f } ?: 1f)
            true
        }
    }.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val center = Offset(size.width / 2f, size.height / 2f)
            fun update(position: Offset) {
                val delta = position - center
                val angle = Math.toDegrees(atan2(delta.y, delta.x).toDouble()).toFloat()
                onSelect((angle + 360f) % 360f, (delta.getDistance() / center.x).coerceAtMost(1f))
            }
            update(down.position)
            down.consume()
            do {
                val pointer = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (!pointer.pressed) break
                update(pointer.position)
                pointer.consume()
            } while (true)
        }
    }) {
        val radius = size.minDimension / 2f
        drawCircle(Brush.sweepGradient(hues, center))
        drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), center, radius))
        val angle = Math.toRadians(hue.toDouble())
        val handle = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (radius * saturation)
        drawCircle(Color.Black, 8.dp.toPx(), handle, style = Stroke(3.dp.toPx()))
        drawCircle(Color.White, 8.dp.toPx(), handle, style = Stroke(1.5.dp.toPx()))
    }
}
