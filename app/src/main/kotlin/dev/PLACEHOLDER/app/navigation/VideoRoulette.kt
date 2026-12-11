package dev.PLACEHOLDER.app.navigation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.isMusicRecommendation
import dev.PLACEHOLDER.app.model.isShortRecommendation
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withPermit
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path

@Composable
internal fun VideoRoulette(videos: List<VideoItem>, loading: Boolean, more: () -> Unit, open: (VideoItem) -> Unit, watchedIds: Set<String> = emptySet(), active: Boolean = true, nextRound: () -> Unit = more) {
    var chosen by remember { mutableStateOf<VideoItem?>(null) }
    var spinning by remember { mutableStateOf(false) }
    var reel by remember { mutableStateOf(emptyList<VideoItem>()) }
    var target by remember { mutableIntStateOf(0) }
    var requestedReel by remember { mutableStateOf(emptyList<VideoItem>()) }
    var requestedTarget by remember { mutableIntStateOf(0) }
    var roundRevision by remember { mutableIntStateOf(0) }
    val laneAlpha = remember { androidx.compose.animation.core.Animatable(1f) }
    val laneOffset = remember { androidx.compose.animation.core.Animatable(0f) }
    val entranceDistance = with(LocalDensity.current) { 40.dp.toPx() }
    val shown = remember { mutableSetOf<String>() }
    val launchOpen by rememberUpdatedState(open)
    val recentChannels = remember { mutableListOf<String>() }
    val context = LocalContext.current
    val coverWidth = with(LocalDensity.current) { (LocalConfiguration.current.screenWidthDp.coerceAtMost(720).dp * 0.64f).roundToPx() }.coerceAtLeast(240)
    var prepared by remember { mutableStateOf(emptyList<VideoItem>()) }
    var preparing by remember { mutableStateOf(false) }
    val pool = remember(videos, watchedIds, roundRevision, chosen?.id) { roulettePool(videos, shown + watchedIds, recentChannels) }
    val batch = remember(pool.map { it.id }) { pool.shuffled().take(10) }
    var completedBatch by remember { mutableStateOf<List<VideoItem>?>(null) }
    // A new batch reaches composition before its preparation effect starts.
    val preparationPending = preparing || completedBatch != batch

    val scroll = rememberLazyListState(initialFirstVisibleItemIndex = 1)
    var previewReel by remember { mutableStateOf(emptyList<VideoItem>()) }
    LaunchedEffect(batch, active, spinning, coverWidth) {
        if (!active || spinning) return@LaunchedEffect
        preparing = true
        prepared = emptyList()
        try {
            prepared = prepareRouletteVideos(batch) { video ->
                var loaded: String? = null
                for (url in dev.PLACEHOLDER.app.model.videoArtworkCandidates(video.thumbnailUrl)) {
                    val result = context.imageLoader.execute(ImageRequest.Builder(context).data(url)
                        .size(coverWidth, coverWidth * 9 / 16).memoryCacheKey(rouletteCoverKey(url, coverWidth)).build())
                    if (result is coil3.request.SuccessResult) { loaded = url; break }
                }
                loaded
            }
            if (prepared.isNotEmpty()) {
                laneAlpha.animateTo(0f, tween(100))
                reel = emptyList(); chosen = null
                previewReel = rouletteLaps(prepared)
                scroll.scrollToItem(1)
                withFrameNanos { }
                laneOffset.snapTo(entranceDistance)
                kotlinx.coroutines.coroutineScope {
                    launch { laneAlpha.animateTo(1f, tween(260)) }
                    launch { laneOffset.animateTo(0f, tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
                }
            }
            completedBatch = batch
        } finally {
            preparing = false
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { laneAlpha.snapTo(1f); laneOffset.snapTo(0f) }
        }
    }
    val english = (dev.PLACEHOLDER.app.common.UiText.preferredLanguage ?: java.util.Locale.getDefault().language) == "en"
    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = maxWidth * 0.64f
            val edge = (maxWidth - width) / 2
            val pointerOffset = 0.dp
            
            val step = with(LocalDensity.current) { (width.roundToPx() + 12.dp.roundToPx()).toFloat() }
            LaunchedEffect(spinning, active) {
                if (!spinning || !active) return@LaunchedEffect
                try {
                    reel = requestedReel
                    target = requestedTarget
                    chosen = null
                    withFrameNanos { }
                    val distance = rouletteSpinDistance(step, target, scroll.firstVisibleItemIndex, scroll.firstVisibleItemScrollOffset)
                    scroll.animateScrollBy(distance, tween(6200, easing = CubicBezierEasing(0.12f, 0.05f, 0.15f, 1f)))
                    chosen = reel.getOrNull(target)
                    chosen?.let { recentChannels.add(it.channel.lowercase().trim()) }
                    while (recentChannels.size > 3) recentChannels.removeAt(0)
                    kotlinx.coroutines.delay(450)
                    chosen?.let(launchOpen)
                } finally {
                    spinning = false
                    kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { laneAlpha.snapTo(1f); laneOffset.snapTo(0f) }
                }
            }
            val visible = remember(reel, previewReel) { rouletteDisplayCards(reel.ifEmpty { previewReel }) }
            val ambientCovers = remember(visible) { visible.mapNotNull { it.thumbnailUrl }.distinct().take(10) }
            val centerIndex by remember(scroll) { derivedStateOf {
                val layout = scroll.layoutInfo
                val middle = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
                layout.visibleItemsInfo.minByOrNull { kotlin.math.abs(it.offset + it.size / 2 - middle) }?.index ?: 1
            } }
            Box(Modifier.fillMaxWidth()) {
                RouletteAmbientLight(chosen?.thumbnailUrl ?: visible.getOrNull(centerIndex)?.thumbnailUrl,
                    ambientCovers, Modifier.matchParentSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.6f })
                if (visible.isEmpty() && (loading || preparationPending)) RouletteSkeletonLane()
                else if (visible.isEmpty()) EmptyPanel(dev.PLACEHOLDER.app.common.UiText.text("roulette_empty_title"),
                    dev.PLACEHOLDER.app.common.UiText.text("roulette_empty_body")) else LazyRow(modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = laneAlpha.value; translationY = laneOffset.value }, state = scroll, userScrollEnabled = false, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = edge, vertical = 16.dp)) {
                    items(visible.size, key = { "$it:${visible[it].id}" }, contentType = { "roulette-video" }) { index ->
                        val video = visible[index]
                        Column(Modifier.width(width).clip(RoundedCornerShape(16.dp))
                            .then(if (active && rouletteWinnerClickable(index, if (chosen == null) centerIndex else target,
                                chosen?.id ?: visible.getOrNull(centerIndex)?.id, video.id, spinning)) Modifier.clickable(role = Role.Button) { launchOpen(video) } else Modifier)
                            .background(MaterialTheme.colorScheme.surfaceVariant)) {
                            AsyncImage(remember(video.thumbnailUrl, coverWidth) {
                                ImageRequest.Builder(context).data(video.thumbnailUrl).size(coverWidth, coverWidth * 9 / 16)
                                    .memoryCacheKey(rouletteCoverKey(video.thumbnailUrl.orEmpty(), coverWidth)).build()
                            }, video.title, Modifier.fillMaxWidth().aspectRatio(16f / 9f), contentScale = ContentScale.Crop)
                            Row(Modifier.fillMaxWidth().height(88.dp).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                AccountAvatar(video.channel, video.channelAvatarUrl, Modifier.size(32.dp))
                                Text(video.title, Modifier.weight(1f), maxLines = 3,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium)

                            }
                        }
                    }
                }
                Text("▼", Modifier.align(Alignment.TopCenter).offset(x = pointerOffset, y = (-12).dp), color = MaterialTheme.colorScheme.primary)
            }
        }
        RouletteSpinButton(onClick = {
            if (prepared.size >= 2) {
                val sequence = prepared
                consumeRouletteRound(shown, sequence)
                val ordered = sequence
                requestedReel = rouletteLaps(ordered)
                requestedTarget = ordered.size * 3 + ordered.indices.random()
                roundRevision++
                spinning = true
                nextRound()
            } else if (!loading) more()
        }, enabled = active && !spinning && !preparationPending && (prepared.size >= 2 || !loading), modifier = Modifier.align(Alignment.CenterHorizontally), rotating = spinning || preparationPending || (loading && prepared.size < 2), label = if (english) "Spin" else "Çevir")

    }
}

internal fun roulettePool(videos: List<VideoItem>, shown: Set<String>, recentChannels: List<String>): List<VideoItem> {
    val fresh = videos.distinctBy { it.id }.filterNot { it.id in shown || it.isMusicRecommendation() || it.isLive || it.isShortRecommendation() }
    val varied = fresh.filterNot { it.channel.lowercase().trim() in recentChannels }.ifEmpty { fresh }
    val groups = varied.groupBy { it.channelUrl ?: it.channel.lowercase().trim() }.values.toList()
    return (0 until (groups.maxOfOrNull { it.size } ?: 0))
        .flatMap { index -> groups.mapNotNull { it.getOrNull(index) } }.take(96)
}

@Composable
private fun RouletteSkeletonLane() {
    val amoled = MaterialTheme.colorScheme.background.luminance() < 0.005f
    val fade = rememberInfiniteTransition(label = "roulette placeholder").animateFloat(
        if (amoled) 0.11f else 0.045f, if (amoled) 0.15f else 0.075f,
        infiniteRepeatable(tween(1500), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse), label = "roulette fade").value
    BoxWithConstraints(Modifier.fillMaxWidth().clip(androidx.compose.ui.graphics.RectangleShape)) {
        val width = maxWidth * 0.64f
        Box(Modifier.fillMaxWidth().height(width * 9 / 16 + 104.dp)) {
            for (position in -1..1) {
                Column(Modifier.align(Alignment.Center).offset(x = (width + 12.dp) * position)
                    .width(width).clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = fade))) {
                    Spacer(Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                    Column(Modifier.fillMaxWidth().height(72.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Box(Modifier.fillMaxWidth(0.75f).height(10.dp).clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (amoled) 0.12f else 0.06f)))
                        Box(Modifier.fillMaxWidth(0.45f).height(10.dp).clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (amoled) 0.09f else 0.045f)))
                    }
                }
            }
        }
    }
}

internal fun rouletteLaps(videos: List<VideoItem>): List<VideoItem> {
    val sequence = videos.distinctBy { it.id }.take(10)
    return List(4) { sequence }.flatten()
}

@Composable
private fun RouletteAmbientLight(url: String?, urls: List<String>, modifier: Modifier) {
    val context = LocalContext.current
    val palette = remember { mutableStateMapOf<String, Color>() }
    val gate = remember { kotlinx.coroutines.sync.Semaphore(2) }
    LaunchedEffect(urls) {
        palette.keys.retainAll(urls.toSet())
        urls.filterNot { it in palette }.forEach { cover -> launch {
            gate.withPermit {
                try {
                    val request = ImageRequest.Builder(context).data(cover).size(24).allowHardware(false).build()
                    val image = context.imageLoader.execute(request).image as? coil3.BitmapImage
                    if (image != null) palette[cover] = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    val bitmap = image.bitmap
                    var red = 0L; var green = 0L; var blue = 0L; var samples = 0
                    for (y in 0 until bitmap.height step maxOf(1, bitmap.height / 24)) for (x in 0 until bitmap.width step maxOf(1, bitmap.width / 24)) {
                        val pixel = bitmap.getPixel(x, y)
                        red += android.graphics.Color.red(pixel)
                        green += android.graphics.Color.green(pixel)
                        blue += android.graphics.Color.blue(pixel)
                        samples++
                    }
                    if (samples == 0) Color.Transparent else {
                        val hsv = FloatArray(3)
                        android.graphics.Color.RGBToHSV((red / samples).toInt(), (green / samples).toInt(), (blue / samples).toInt(), hsv)
                        hsv[1] = hsv[1] * 0.65f
                        hsv[2] = hsv[2].coerceAtLeast(0.45f)
                        Color(android.graphics.Color.HSVToColor(hsv))
                    }
                    }
                } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                catch (_: Exception) { }
            }
        } }
    }
    var color by remember { mutableStateOf(Color.Transparent) }
    LaunchedEffect(url, palette[url]) { palette[url]?.let { color = it } }
    val light by androidx.compose.animation.animateColorAsState(color, tween(850), label = "cover glow")
    Canvas(modifier) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension * 0.5f
        drawCircle(Brush.radialGradient(listOf(light.copy(alpha = light.alpha * 0.24f), light.copy(alpha = light.alpha * 0.08f), Color.Transparent),
            center = center, radius = radius), radius = radius, center = center)
    }
}

internal fun rouletteDisplayCards(reel: List<VideoItem>): List<VideoItem> = reel + reel.take(2)

@Composable
private fun RouletteSpinButton(onClick: () -> Unit, enabled: Boolean, rotating: Boolean, label: String, modifier: Modifier = Modifier) {
    val wheel = if (rotating) rememberInfiniteTransition(label = "wheel").animateFloat(0f, 360f,
        infiniteRepeatable(tween(900, easing = LinearEasing)), label = "wheel angle") else null
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, tween(140), label = "roulette press")
    val colors = MaterialTheme.colorScheme
    val shape = androidx.compose.foundation.shape.CircleShape
    Box(modifier.semantics { contentDescription = label }.size(64.dp).graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled || rotating) 1f else 0.4f }
        .clip(shape).background(colors.onSurface)
        .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(34.dp).graphicsLayer { rotationZ = wheel?.value ?: 0f }) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = size.minDimension * 0.39f
            val stroke = 2.3.dp.toPx()
            drawArc(colors.surface, -70f, 280f, false,
                center - Offset(radius, radius), androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            val angle = Math.toRadians(210.0)
            val tip = center + Offset(kotlin.math.cos(angle).toFloat() * radius, kotlin.math.sin(angle).toFloat() * radius)
            val tangent = Offset(-kotlin.math.sin(angle).toFloat(), kotlin.math.cos(angle).toFloat())
            val normal = Offset(-tangent.y, tangent.x)
            drawPath(Path().apply {
                moveTo(tip.x, tip.y)
                val a = tip - tangent * (stroke * 3.2f) + normal * (stroke * 1.8f)
                val b = tip - tangent * (stroke * 3.2f) - normal * (stroke * 1.8f)
                lineTo(a.x,a.y); lineTo(b.x,b.y); close()
            }, colors.surface)
        }
    }
}

internal fun rouletteWinnerClickable(index: Int, target: Int, selectedId: String?, videoId: String, spinning: Boolean): Boolean =
    !spinning && selectedId != null && index == target && selectedId == videoId

private fun rouletteCoverKey(url: String, width: Int) = "roulette:$width:$url"

internal fun consumeRouletteRound(shown: MutableSet<String>, videos: List<VideoItem>) {
    shown.addAll(videos.map { it.id })
    while (shown.size > 1000) shown.remove(shown.first())
}

internal suspend fun prepareRouletteVideos(videos: List<VideoItem>, load: suspend (VideoItem) -> String?): List<VideoItem> =
    kotlinx.coroutines.coroutineScope {
        val batch = videos.distinctBy { it.id }.take(10)
        val ready = java.util.concurrent.ConcurrentHashMap<String, VideoItem>()
        val gate = kotlinx.coroutines.sync.Semaphore(3)
        kotlinx.coroutines.withTimeoutOrNull(8_000) {
            batch.map { video -> async {
                gate.withPermit {
                    try { load(video)?.let { ready[video.id] = video.copy(thumbnailUrl = it) } }
                    catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                    catch (_: Exception) { }
                }
            } }.awaitAll()
        }
        batch.mapNotNull { ready[it.id] }
    }

internal fun rouletteSpinDistance(step: Float, target: Int, first: Int, offset: Int): Float =
    (step * (target - first) - offset).coerceAtLeast(0f)
