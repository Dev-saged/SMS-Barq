package dev.saged.barq.ui.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/** When a skeleton may show: local data is usually faster than the eye, and a flash is worse than nothing. */
object SkeletonTiming {
    const val SHOW_AFTER_MS = 150L
    const val MIN_VISIBLE_MS = 300L

    /** How long a skeleton shown [visibleFor] ms ago must still stay once the data is there. */
    fun holdFor(visibleFor: Long): Long = (MIN_VISIBLE_MS - visibleFor).coerceIn(0L, MIN_VISIBLE_MS)
}

/** True while a skeleton should be on screen for [loading]. */
@Composable
fun rememberSkeletonVisible(loading: Boolean): Boolean {
    var visible by remember { mutableStateOf(false) }
    var shownAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(loading) {
        if (loading) {
            delay(SkeletonTiming.SHOW_AFTER_MS)
            shownAt = System.nanoTime() / 1_000_000
            visible = true
        } else if (visible) {
            delay(SkeletonTiming.holdFor(System.nanoTime() / 1_000_000 - shownAt))
            visible = false
        }
    }
    return visible
}
