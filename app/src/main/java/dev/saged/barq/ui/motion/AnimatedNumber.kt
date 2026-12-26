package dev.saged.barq.ui.motion

import dev.saged.barq.ui.components.localDigits
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight

/** A counter that rolls up when it grows and down when it shrinks; [text] is what is shown for it. */
@Composable
fun AnimatedNumber(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    text: (Int) -> String = ::localDigits,
) {
    val tnum = style.copy(fontFeatureSettings = "tnum")
    if (!rememberMotionEnabled()) {
        Text(text(value), modifier, style = tnum, color = color, fontWeight = fontWeight, maxLines = 1)
        return
    }
    AnimatedContent(
        targetState = value,
        modifier = modifier,
        transitionSpec = {
            val dir = if (targetState > initialState) 1 else -1
            (slideInVertically(MotionSpecs.enter()) { dir * it / 2 } + fadeIn(MotionSpecs.press())) togetherWith
                (slideOutVertically(MotionSpecs.enter()) { -dir * it / 2 } + fadeOut(MotionSpecs.press())) using
                SizeTransform(clip = false)
        },
        label = "number",
    ) { n -> Text(text(n), style = tnum, color = color, fontWeight = fontWeight, maxLines = 1) }
}

/** Counts from 0 to [value] once, the first time a figure is shown. */
@Composable
fun rememberCountUp(value: Int): Int {
    var target by rememberSaveable { mutableIntStateOf(if (value == 0) 0 else -1) }
    LaunchedEffect(value) { target = value }
    val shown by animateIntAsState(target.coerceAtLeast(0), MotionSpecs.soft(), label = "countUp")
    return if (rememberMotionEnabled()) shown else value
}
