package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal val LocalButtonAppearance = compositionLocalOf { Appearance() }

@Composable
internal fun ButtonLayoutEditor(
    appearance: Appearance,
    dismiss: () -> Unit,
    save: (Appearance) -> Unit,
    embedded: Boolean = false,
) {
    var draft by remember { mutableStateOf(appearance) }
    androidx.compose.runtime.LaunchedEffect(appearance.buttonOrders, appearance.tabOrder) {
        draft = draft.copy(buttonOrders = appearance.buttonOrders, tabOrder = appearance.tabOrder)
    }
    var group by remember { mutableStateOf(ButtonGroup.TOOLBAR) }
    val order = draft.buttons(group)
    val vertical = group == ButtonGroup.SHORTS
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val direction = if (!vertical && rtl) -1 else 1
    val cellSize = 44.dp
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun move(from: Int, to: Int) {
        val current = draft.buttons(group)
        draft = draft.withButtons(group, swapButtonSlots(current, from, to))
    }
    val editor: @Composable () -> Unit = {
        Surface(if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize()) {
            Column((if (embedded) Modifier else Modifier.safeDrawingPadding()).padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("ui_69da33de898a"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    if (!embedded) TextButton(dismiss) { Text(tr("ui_14d2482077ea")) }
                    TextButton({ save(appearance.copy(buttonOrders = draft.buttonOrders, tabOrder = draft.tabOrder)) }) { Text(tr("ui_b809440772a6")) }
                }
                Column(if (embedded) Modifier else Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Text(tr("ui_50e1ec7ea16c"))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ButtonGroup.entries.filter { it != ButtonGroup.PLAYER_TOP && it != ButtonGroup.SHORTS }.forEach { section ->
                            WiChoice(section == group, { group = section }, { Text(dev.PLACEHOLDER.app.common.UiText.source(section.label)) })
                        }
                    }
                    Surface(
                        Modifier.fillMaxWidth().padding(top = 12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Box(Modifier.fillMaxWidth().height(if (vertical) 254.dp else 190.dp).padding(8.dp)) {
                            Box(
                                Modifier.fillMaxSize().padding(
                                    top = if (group == ButtonGroup.TOOLBAR || group == ButtonGroup.SEARCH ||
                                        group == ButtonGroup.PLAYER_TOP) 52.dp else 12.dp,
                                    bottom = if (vertical) 8.dp else 52.dp,
                                    end = if (vertical) 56.dp else 12.dp,
                                    start = 12.dp,
                                ).background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium),
                            )
                            val controls: @Composable () -> Unit = {
                                Box(if (vertical) Modifier.width(cellSize).height(cellSize * order.size)
                                    else Modifier.width(cellSize * order.size).height(cellSize)) {
                                    order.forEachIndexed { index, id -> key(group, id) {
                                        val (icon, label) = previewButton(id)
                                        val position = remember { androidx.compose.animation.core.Animatable(index.toFloat()) }
                                        var dragging by remember { mutableStateOf(false) }
                                        var dragPosition by remember { mutableFloatStateOf(index.toFloat()) }
                                        androidx.compose.runtime.LaunchedEffect(index, dragging) {
                                            if (!dragging) position.animateTo(index.toFloat(), androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 450f))
                                        }
                                        fun settle() { scope.launch { position.snapTo(dragPosition); dragging = false } }
                                        Box(Modifier.size(cellSize).zIndex(if (dragging) 1f else 0f)
                                            .offset {
                                                val logical = if (dragging) dragPosition else position.value
                                                val pixels = logical * cellSize.toPx()
                                                androidx.compose.ui.unit.IntOffset(if (vertical) 0 else pixels.roundToInt(), if (vertical) pixels.roundToInt() else 0)
                                            }
                                            .semantics {
                                                contentDescription = label
                                                customActions = buildList {
                                                    if (index > 0) add(CustomAccessibilityAction(tr("ui_226acb583ad6")) { move(index, index - 1); true })
                                                    if (index < order.lastIndex) add(CustomAccessibilityAction(tr("ui_27134157917b")) { move(index, index + 1); true })
                                                }
                                            }.pointerInput(group, id, direction) {
                                                detectDragGestures(
                                                    onDragStart = { dragPosition = position.value; dragging = true },
                                                    onDragCancel = { settle() }, onDragEnd = { settle() }) { change, delta ->
                                                    change.consume()
                                                    val liveOrder = draft.buttons(group)
                                                    dragPosition = (dragPosition + (if (vertical) delta.y else delta.x * direction) / cellSize.toPx()).coerceIn(0f, liveOrder.lastIndex.toFloat())
                                                    val from = liveOrder.indexOf(id)
                                                    val target = dragPosition.roundToInt().coerceIn(liveOrder.indices)
                                                    if (from >= 0 && target != from) move(from, target)
                                                }
                                            }, contentAlignment = Alignment.Center) {
                                            Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.surface, CircleShape), contentAlignment = Alignment.Center) {
                                                Icon(icon, null, tint = if (dragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    } }
                                }
                            }
                            if (vertical) {
                                Column(Modifier.align(Alignment.CenterEnd)) { controls() }
                            } else {
                                val alignment = when (group) {
                                    ButtonGroup.TOOLBAR, ButtonGroup.SEARCH, ButtonGroup.PLAYER_TOP -> Alignment.TopEnd
                                    ButtonGroup.PLAYBACK -> Alignment.Center
                                    else -> Alignment.BottomCenter
                                }
                                Row(Modifier.align(alignment)) { controls() }
                            }
                        }
                    }
                    TextButton({ draft = draft.withButtons(group, group.buttons.asList()) }) {
                        Text(tr("ui_a967ef425266"))
                    }
                }
            }
        }
    }
    if (embedded) editor() else Dialog(dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) { editor() }
}

private fun previewButton(id: String) = when (id) {
    "home" -> WiIcons.Home to tr("ui_6f98bb3c701e")
    "subscriptions" -> WiIcons.Subscriptions to tr("ui_504b5f17ba68")
    "you" -> WiIcons.Menu to tr("ui_f422ba85db54")
    "account" -> WiIcons.Profile to tr("ui_43a3d4f5150f")
    "notifications" -> WiIcons.Bell to tr("ui_ef68bc829cbc")
    "search" -> WiIcons.Search to tr("ui_b07bcee1b971")
    "voice" -> Icons.Default.Mic to tr("ui_eb5c10edf622")
    "like" -> WiIcons.Like to tr("ui_bb82d181902e")
    "share" -> WiIcons.Share to tr("ui_474eee76d12b")
    "download" -> WiIcons.Download to tr("ui_70c79ed9e48f")
    "save" -> WiIcons.Bookmark to tr("ui_b809440772a6")
    "comments" -> WiIcons.Comment to tr("ui_d4c0de2d9200")
    "previous" -> WiIcons.Previous to tr("ui_cbdd13a92f3a")
    "next" -> WiIcons.Next to tr("ui_7de1741be993")
    "play" -> WiIcons.Play to tr("ui_6025c18889fc")
    "close" -> WiIcons.Close to tr("ui_9e6ecd59558f")
    "back" -> WiIcons.Back to tr("ui_4928cfc92f64")
    "undo" -> WiIcons.Undo to tr("ui_78f0bc80e2b8")
    else -> WiIcons.More to tr("ui_d1fe6a4ef0ad")
}

internal fun swapButtonSlots(order: List<String>, from: Int, to: Int): List<String> {
    if (from !in order.indices || to !in order.indices || from == to) return order
    return order.toMutableList().apply { this[from] = order[to]; this[to] = order[from] }
}
