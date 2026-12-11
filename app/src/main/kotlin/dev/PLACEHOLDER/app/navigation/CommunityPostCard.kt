package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.PLACEHOLDER.app.model.CommunityPost
import dev.PLACEHOLDER.app.ui.component.SkeletonLine
import dev.PLACEHOLDER.app.ui.component.rememberSkeletonPulse

@Composable
internal fun CommunityPostCard(post: CommunityPost, comments: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AccountAvatar(post.author, post.avatarUrl, Modifier.size(36.dp))
            Column {
                Text(post.author, style = MaterialTheme.typography.labelLarge)
                Text(post.publishedText, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }
        Text(remember(post.text, colors.primary) { descriptionLinks(post.text, colors.primary) { context.openWebLink(it) } },
            style = MaterialTheme.typography.bodyMedium)
        post.images.forEach { url ->
            AsyncImage(url, null, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Fit)
        }
        post.choices.forEachIndexed { index, choice ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .border(if (choice.selected) 2.dp else 1.dp, if (choice.selected) colors.primary else colors.outlineVariant, RoundedCornerShape(12.dp))
                .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                choice.imageUrl?.let { AsyncImage(it, null, Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop) }
                Text(choice.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                choice.percentage?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
            }
        }
        post.voteCount?.let {
            Text(it,
                style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
        Surface(onClick = comments, shape = RoundedCornerShape(14.dp), color = colors.onSurface.copy(alpha = 0.055f), contentColor = colors.onSurface) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(WiIcons.Comment, null, Modifier.size(18.dp))
                Text(tr("community_comments") + post.commentCount.takeIf(String::isNotBlank)?.let { " · $it" }.orEmpty(), style = MaterialTheme.typography.labelMedium)
            }
        }
        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
    }
}

@Composable
internal fun CommunityPostSkeleton() {
    val pulse = rememberSkeletonPulse()
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SkeletonLine(pulse, Modifier.fillMaxWidth(0.35f))
        SkeletonLine(pulse, Modifier.fillMaxWidth(0.85f))
        SkeletonLine(pulse, Modifier.fillMaxWidth(0.65f))
        repeat(3) { SkeletonLine(pulse, Modifier.fillMaxWidth().height(36.dp)) }
    }
}
