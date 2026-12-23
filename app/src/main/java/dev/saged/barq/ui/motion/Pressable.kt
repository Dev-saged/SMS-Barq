package dev.saged.barq.ui.motion

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role

/** A tappable surface that gives a little under the finger: scale, clip to [shape], ripple. */
@Composable
fun Modifier.pressable(shape: Shape, role: Role? = null, onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    return pressScale(interaction)
        .clip(shape)
        .clickable(interaction, LocalIndication.current, role = role, onClick = onClick)
}

/** For Material buttons: `Button(interactionSource = press, modifier = Modifier.pressScale(press))`. */
@Composable
fun rememberPress(): MutableInteractionSource = remember { MutableInteractionSource() }
