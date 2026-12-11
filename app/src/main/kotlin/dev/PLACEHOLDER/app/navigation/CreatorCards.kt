package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.model.CreatorVideoCard
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.ui.component.VideoArtwork
import kotlinx.coroutines.delay

@Composable
internal fun CreatorCards(cards: List<CreatorVideoCard>, position: () -> Long, open: (VideoItem) -> Unit) {
    if (cards.isEmpty()) return
    var active by remember(cards) { mutableStateOf<List<CreatorVideoCard>>(emptyList()) }
    var dismissed by remember(cards) { mutableStateOf(setOf<String>()) }
    LaunchedEffect(cards) {
        while (true) {
            val time = position()
            active = cards.filter { time >= it.startMs && time < it.endMs }
            delay(500)
        }
    }
    Box(Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 48.dp, bottom = 12.dp), contentAlignment = Alignment.TopEnd) {
        active.firstOrNull { it.video.id !in dismissed }?.let { card ->
            Surface(color = Color.Black.copy(alpha = 0.85f), shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.widthIn(max = 260.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clickable { open(card.video) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        VideoArtwork(card.video.thumbnailUrl, Modifier.width(80.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(6.dp)))
                        Text(card.video.title, Modifier.padding(start = 8.dp), color = Color.White,
                            maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton({ dismissed = dismissed + card.video.id }, Modifier.size(40.dp)) {
                        Icon(WiIcons.Close, tr("ui_9e6ecd59558f"), tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
