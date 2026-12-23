package dev.saged.barq.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.saged.barq.R
import dev.saged.barq.ui.motion.shimmer
import dev.saged.barq.ui.theme.islandColor
import dev.saged.barq.ui.theme.islandShape

@Composable
private fun Modifier.bone(): Modifier =
    shimmer(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.surfaceContainerLow)

@Composable
private fun Line(fraction: Float, height: Dp) {
    Box(Modifier.fillMaxWidth(fraction).height(height).clip(CircleShape).bone())
}

/** Conversation (or failed message) rows before the first page is read: same avatar, name and snippet places. */
@Composable
fun ListSkeleton(rows: Int, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.loading_messages)
    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label }) {
        repeat(rows) { i ->
            Row(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .clip(islandShape(i, rows))
                    .background(islandColor())
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(52.dp).clip(CircleShape).bone())
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Line(NAME[i % NAME.size], 14.dp)
                    Line(SNIPPET[i % SNIPPET.size], 11.dp)
                }
            }
        }
    }
}

/** A conversation before its messages are read: bubbles from both sides. */
@Composable
fun ThreadSkeleton(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.loading_messages)
    Column(
        modifier.fillMaxWidth().padding(12.dp).clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BUBBLES.forEach { (mine, width, height) ->
            Box(
                Modifier
                    .align(if (mine) Alignment.End else Alignment.Start)
                    .size(width.dp, height.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .bone(),
            )
        }
    }
}

private val NAME = listOf(0.42f, 0.3f, 0.5f, 0.36f)
private val SNIPPET = listOf(0.86f, 0.7f, 0.78f, 0.62f)
private val BUBBLES = listOf(
    Triple(false, 210, 48), Triple(true, 160, 48), Triple(false, 240, 74), Triple(false, 130, 48), Triple(true, 220, 74),
)
