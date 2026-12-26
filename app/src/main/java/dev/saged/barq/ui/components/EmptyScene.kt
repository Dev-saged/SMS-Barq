package dev.saged.barq.ui.components

import dev.saged.barq.ui.theme.BarqShape
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.saged.barq.ui.motion.MotionSpecs
import dev.saged.barq.ui.motion.rememberMotionEnabled

/**
 * A screen with nothing to show: a small conversation (one bubble from each side) that opens
 * behind the screen's own icon, then what the emptiness means.
 */
@Composable
fun EmptyScene(icon: ImageVector, title: String, text: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val motion = rememberMotionEnabled()
    val open = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { open.animateTo(1f, MotionSpecs.soft()) }
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(width = 176.dp, height = 124.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .graphicsLayer {
                        alpha = open.value
                        translationY = (1f - open.value) * 28.dp.toPx()
                    }
                    .size(width = 104.dp, height = 46.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 5.dp))
                    .background(scheme.surfaceContainerHighest),
            )
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .graphicsLayer {
                        alpha = open.value
                        translationY = (open.value - 1f) * 28.dp.toPx()
                    }
                    .size(width = 104.dp, height = 46.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 5.dp, bottomStart = 18.dp))
                    .background(scheme.secondaryContainer),
            )
            Box(
                Modifier
                    .graphicsLayer {
                        val s = 0.8f + 0.2f * open.value
                        scaleX = s
                        scaleY = s
                    }
                    .size(76.dp)
                    .clip(RoundedCornerShape(BarqShape.XL))
                    .background(scheme.background)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(BarqShape.L))
                    .background(scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
