package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.text.Cue
import androidx.media3.ui.SubtitleView
import dev.PLACEHOLDER.app.R
import dev.PLACEHOLDER.app.media.CaptionStyle
import dev.PLACEHOLDER.app.media.captionFontFamilies

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun StyledCaption(text: String, style: CaptionStyle, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val view = remember(context) { SubtitleView(context).apply {
        setViewType(SubtitleView.VIEW_TYPE_CANVAS)
        setApplyEmbeddedStyles(false); setApplyEmbeddedFontSizes(false)
        setBottomPaddingFraction(0f)
        isClickable = false; isFocusable = false
    } }
    AndroidView(factory = { view }, modifier = modifier.fillMaxWidth().height(152.dp), update = {
        it.applyCaptionStyle(style)
        it.setCues(listOf(Cue.Builder().setText(text)
            .setLine(.5f, Cue.LINE_TYPE_FRACTION).setLineAnchor(Cue.ANCHOR_TYPE_MIDDLE)
            .setPosition(.5f).setPositionAnchor(Cue.ANCHOR_TYPE_MIDDLE).setSize(.9f).build()))
    })
}

@Composable
internal fun CaptionAppearance(style: CaptionStyle, onChange: (CaptionStyle) -> Unit) {
    var size by remember(style.size) { mutableFloatStateOf(style.size.toFloat()) }
    var opacity by remember(style.backgroundOpacity) { mutableFloatStateOf(style.backgroundOpacity) }
    var textOpacity by remember(style.textOpacity) { mutableFloatStateOf(style.textOpacity) }
    val preview = style.copy(size = size.toInt(), backgroundOpacity = opacity, textOpacity = textOpacity)
    Column(Modifier.padding(horizontal = 16.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                Text(stringResource(R.string.caption_live_preview), Modifier.padding(horizontal = 18.dp),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                StyledCaption(tr("ui_f75f72a6818c"), preview)
            }
        }
        CaptionGroup(tr("ui_47bc88d3ef6d")) {
            var fontsExpanded by remember { mutableStateOf(false) }
            val selectedFace = remember(style.font) { FontFamily(captionTypeface(CaptionStyle(font = style.font))) }
            Box(Modifier.fillMaxWidth()) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().clickable { fontsExpanded = true }) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(captionFontLabel(style.font), Modifier.weight(1f), fontFamily = selectedFace,
                            style = MaterialTheme.typography.bodyLarge)
                        Icon(WiIcons.Chevron, null, Modifier.size(20.dp).rotate(90f))
                    }
                }
                DropdownMenu(expanded = fontsExpanded, onDismissRequest = { fontsExpanded = false },
                    modifier = Modifier.heightIn(max = 280.dp).widthIn(min = 220.dp)) {
                    captionFontFamilies.keys.forEach { font ->
                        val face = remember(font) { FontFamily(captionTypeface(CaptionStyle(font = font))) }
                        DropdownMenuItem(
                            text = { Text(captionFontLabel(font), fontFamily = face, style = MaterialTheme.typography.bodyLarge) },
                            trailingIcon = { if (style.font == font) Text("✓") },
                            modifier = Modifier.semantics { selected = style.font == font },
                            onClick = { onChange(style.copy(font = font)); fontsExpanded = false },
                        )
                    }
                }
            }
        }
        CaptionGroup(stringResource(R.string.caption_text_style)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WiChoice(style.bold, { onChange(style.copy(bold = !style.bold)) }) {
                    Text(stringResource(R.string.caption_bold), fontWeight = FontWeight.Bold)
                }
                WiChoice(style.italic, { onChange(style.copy(italic = !style.italic)) }) {
                    Text(stringResource(R.string.caption_italic), fontStyle = FontStyle.Italic)
                }
            }
            CaptionSlider(tr("ui_344453ee9ad1", size.toInt()), size, 12f..32f, { size = it }, { onChange(style.copy(size = size.toInt())) })
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("none" to R.string.caption_edge_none, "outline" to R.string.caption_edge_outline, "shadow" to R.string.caption_edge_shadow).forEach { (id, label) ->
                    WiChoice(style.edge == id, { onChange(style.copy(edge = id)) }) { Text(stringResource(label)) }
                }
            }
            CaptionSlider(stringResource(R.string.caption_text_opacity, (textOpacity * 100).toInt()), textOpacity, .25f..1f,
                { textOpacity = it }, { onChange(style.copy(textOpacity = textOpacity)) })
        }
        CaptionGroup(stringResource(R.string.caption_colors)) {
            CaptionColors(tr("ui_1d089d0dd437"), style.textColor) { onChange(style.copy(textColor = it)) }
            CaptionColors(tr("ui_2bc792f288b7"), style.backgroundColor) { onChange(style.copy(backgroundColor = it)) }
            CaptionSlider(tr("ui_872568a2c611", (opacity * 100).toInt()), opacity, 0f..1f,
                { opacity = it }, { onChange(style.copy(backgroundOpacity = opacity)) })
        }
        Box(Modifier.align(Alignment.CenterHorizontally)) {
            WiChoice(false, { onChange(CaptionStyle()) }) { Text(tr("ui_e4f736ad32ce")) }
        }
    }
}

@Composable
private fun CaptionGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

@Composable
private fun CaptionSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, change: (Float) -> Unit, commit: () -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(value, change, valueRange = range, onValueChangeFinished = commit,
            modifier = Modifier.semantics { contentDescription = label },
            colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.onSurface, activeTrackColor = MaterialTheme.colorScheme.onSurface))
    }
}

@Composable
private fun captionFontLabel(font: String): String = stringResource(when (font) {
    "light" -> R.string.caption_font_light; "medium" -> R.string.caption_font_medium
    "condensed" -> R.string.caption_font_condensed; "thin" -> R.string.caption_font_thin
    "black" -> R.string.caption_font_black; "casual" -> R.string.caption_font_casual
    "serif" -> R.string.caption_font_serif; "mono" -> R.string.caption_font_mono
    "cursive" -> R.string.caption_font_cursive; else -> R.string.caption_font_sans
})

@Composable
private fun CaptionColors(label: String, current: Long, onChange: (Long) -> Unit) {
    Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        listOf(0xFFFFFFFFL to tr("ui_d0ea5dd4ad8a"), 0xFF000000L to tr("ui_b95ff2a195cb"), 0xFFFFFF00L to tr("ui_e436489db9f8"),
            0xFFFF6868L to tr("ui_b277684431e4"), 0xFF74DF96L to tr("ui_8b21daebf1ca"), 0xFF78BEFFL to tr("ui_646118440068"),
            0xFFCE9BFFL to tr("ui_d75314803fc0"), 0xFFFFAD67L to tr("ui_5153cf9136ca")).forEach { (color, name) ->
            Box(Modifier.size(48.dp).semantics { contentDescription = "$label: $name"; selected = current == color }
                .clickable { onChange(color) }.padding(6.dp)
                .border(if (current == color) 3.dp else 1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = if (current == color) 1f else .25f), CircleShape)
                .padding(4.dp).background(Color(color.toInt()), CircleShape))
        }
    }
}
