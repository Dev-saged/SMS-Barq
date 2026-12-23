package dev.saged.barq.ui.motion

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier

/**
 * The staggered entrance of one screen: only the first [MAX_ITEMS] items, only once. Each item asks
 * for its turn when it first appears, so nothing here depends on list indexes or item counts, and an
 * item that comes back by scrolling (or after returning from another screen) never moves again.
 */
class Entrance(private var played: Boolean = false, private val now: () -> Long = SystemClock::uptimeMillis) {
    private var startedAt = -1L
    private var next = 0

    /** The turn of the calling item, or [NONE] when it should simply be there. */
    fun claim(): Int {
        if (played && startedAt < 0) return NONE
        val t = now()
        if (startedAt < 0) {
            startedAt = t
            played = true
        }
        return if (next < MAX_ITEMS && t - startedAt <= WINDOW_MS) next++ else NONE
    }

    companion object {
        const val NONE = -1
        const val MAX_ITEMS = 8
        const val WINDOW_MS = 400L
        val Saver = Saver<Entrance, Boolean>(save = { it.played }, restore = { Entrance(it) })
    }
}

val LocalEntrance = compositionLocalOf<Entrance?> { null }

@Composable
fun rememberEntrance(): Entrance = rememberSaveable(saver = Entrance.Saver) { Entrance() }

/** Takes part in the entrance of the screen around it; a no-op outside one. */
@Composable
fun Modifier.entrance(): Modifier {
    val entrance = LocalEntrance.current ?: return this
    val turn = remember { entrance.claim() }
    return if (turn == Entrance.NONE) this else staggeredEntrance(turn)
}
