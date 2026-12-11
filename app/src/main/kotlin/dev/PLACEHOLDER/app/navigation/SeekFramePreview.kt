package dev.PLACEHOLDER.app.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.BitmapImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Precision
import dev.PLACEHOLDER.app.model.SeekFrame
import dev.PLACEHOLDER.app.model.SeekStoryboard
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
internal fun SeekFramePreview(storyboard: SeekStoryboard, frame: SeekFrame, modifier: Modifier) {
    val bitmap = storyboardPage(storyboard, frame.url)
    if (bitmap != null) StoryboardTile(bitmap, storyboard, frame, modifier.width(112.dp))
}

@Composable
internal fun storyboardPage(storyboard: SeekStoryboard, url: String): ImageBitmap? {
    val context = LocalContext.current
    return key(url) {
        val page by produceState<ImageBitmap?>(null, storyboard) {
            delay(120)
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(storyboard.frameWidth * storyboard.columns, storyboard.frameHeight * storyboard.rows)
                .precision(Precision.INEXACT)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .diskCachePolicy(CachePolicy.DISABLED)
                .build()
            value = (context.imageLoader.execute(request).image as? BitmapImage)?.bitmap?.asImageBitmap()
        }
        page
    }
}

@Composable
internal fun StoryboardTile(bitmap: ImageBitmap, storyboard: SeekStoryboard, frame: SeekFrame, modifier: Modifier) {
    // Some sheets end a few pixels before the expected edge of the last tile.
    val cropWidth = minOf(storyboard.frameWidth, bitmap.width - frame.left)
    val cropHeight = minOf(storyboard.frameHeight, bitmap.height - frame.top)
    if (cropWidth <= 0 || cropHeight <= 0) return
    Canvas(modifier.aspectRatio(storyboard.frameWidth.toFloat() / storyboard.frameHeight)
        .clip(MaterialTheme.shapes.small)) {
        drawImage(
            bitmap,
            srcOffset = IntOffset(frame.left, frame.top),
            srcSize = IntSize(cropWidth, cropHeight),
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        )
    }
}
