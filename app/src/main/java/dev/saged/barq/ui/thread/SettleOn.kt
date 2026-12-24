package dev.saged.barq.ui.thread

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

/**
 * Brings the item at [index] to the middle of the list and keeps it there while the pages around
 * it load (their real heights replace the placeholders and would otherwise push it away).
 * Waits until the list really holds [index]; returns false when it never got there.
 */
suspend fun LazyListState.settleOn(index: Int, waitMs: Long = WAIT_MS, loaded: (Int) -> Boolean): Boolean {
    if (index < 0) return false
    withTimeoutOrNull(waitMs) { snapshotFlow { layoutInfo.totalItemsCount }.first { it > index } } ?: return false
    scrollToItem(index)
    repeat(PASSES) {
        withTimeoutOrNull(waitMs) { snapshotFlow { loaded(index) }.first { it } }
        withFrameNanos { } // ui-audit-ok: ينتظر إطار القياس، لا حركة فيه
        val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
        if (item == null) {
            scrollToItem(index)
            return@repeat
        }
        val viewport = layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset
        val target = ((viewport - item.size) / 2).coerceAtLeast(0)
        val delta = item.offset - target
        if (abs(delta) <= CLOSE_PX && loaded(index)) return true
        scrollBy(delta.toFloat())
    }
    return layoutInfo.visibleItemsInfo.any { it.index == index }
}

/** Puts the list back exactly where it was: [index] at the bottom edge, [offset] pixels in, once its page has loaded. */
suspend fun LazyListState.restoreTo(index: Int, offset: Int, loaded: (Int) -> Boolean, waitMs: Long = WAIT_MS) {
    withTimeoutOrNull(waitMs) { snapshotFlow { layoutInfo.totalItemsCount }.first { it > index } } ?: return
    scrollToItem(index, offset)
    withTimeoutOrNull(waitMs) { snapshotFlow { loaded(index) }.first { it } }
    withFrameNanos { } // ui-audit-ok: ينتظر إطار القياس، لا حركة فيه
    scrollToItem(index, offset)
}

private const val PASSES = 6
private const val WAIT_MS = 2_000L
private const val CLOSE_PX = 12
