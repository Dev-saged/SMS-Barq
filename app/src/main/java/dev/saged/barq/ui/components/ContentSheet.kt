package dev.saged.barq.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import dev.saged.barq.ui.theme.BarqShape

/**
 * The screen's content on its own rounded sheet between the bars: the phone's status and
 * navigation bars and Barq's own bars share one tone ([dev.saged.barq.ui.theme.barColor]), the
 * content never runs into them. [padding] is what the Scaffold gives.
 */
@Composable
fun Modifier.contentSheet(padding: PaddingValues): Modifier = this
    .fillMaxSize()
    .padding(padding)
    .padding(bottom = LocalBottomBarInset.current)
    .clip(RoundedCornerShape(BarqShape.Island))
    .background(MaterialTheme.colorScheme.background)
