package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.ui.component.VideoArtwork

@Composable
internal fun NextVideoOverlay(video: VideoItem?, seconds: Int, cancel: () -> Unit, play: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        val compact = maxHeight < 240.dp
        video?.let { VideoArtwork(it.thumbnailUrl, Modifier.fillMaxSize()) }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.95f)))))
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().align(Alignment.BottomCenter)
            .padding(horizontal = 16.dp, vertical = if (compact) 6.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 8.dp)) {
            Text(tr("ui_1e13055a8cb7", seconds), color = Color.White, style = MaterialTheme.typography.labelMedium)
            video?.let { next ->
                Text(next.title, Modifier.clickable(onClick = play), color = Color.White, maxLines = 2,
                    overflow = TextOverflow.Ellipsis, style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleLarge)
                if (!compact) Text(next.channel, color = Color.White.copy(alpha = 0.8f), maxLines = 1,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(cancel) { Text(tr("ui_85e2d0874200"), color = Color.White) }
                Spacer(Modifier.width(8.dp))
                Button(play, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                    Icon(WiIcons.Play, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("ui_23da1ad49b1a"), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
