package dev.PLACEHOLDER.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.ui.component.SkeletonLine
import dev.PLACEHOLDER.app.ui.component.rememberSkeletonPulse

@Composable
internal fun ChannelHeaderSkeleton() {
    val pulse = rememberSkeletonPulse()
    val placeholder = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.065f)
    Column(Modifier.fillMaxWidth().padding(16.dp).graphicsLayer { alpha = pulse.value }) {
        Row {
            Box(Modifier.size(76.dp).background(placeholder, CircleShape))
            Column(Modifier.weight(1f).padding(start = 16.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SkeletonLine(pulse, Modifier.fillMaxWidth(0.7f).height(20.dp))
                SkeletonLine(pulse, Modifier.width(96.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        SkeletonLine(pulse, Modifier.fillMaxWidth(0.94f))
        Spacer(Modifier.height(8.dp))
        SkeletonLine(pulse, Modifier.fillMaxWidth(0.62f))
        Spacer(Modifier.height(16.dp))
        Box(Modifier.width(120.dp).height(40.dp).background(placeholder, MaterialTheme.shapes.large))
        Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) { Box(Modifier.width(72.dp).height(32.dp).background(placeholder, MaterialTheme.shapes.small)) }
        }
    }
}
