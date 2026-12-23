package dev.saged.barq.ui

import dev.saged.barq.ui.motion.Entrance
import dev.saged.barq.ui.motion.SkeletonTiming
import org.junit.Assert.assertEquals
import org.junit.Test

class MotionLogicTest {
    @Test fun onlyTheFirstItemsTakeATurn() {
        val e = Entrance(now = { 0L })
        assertEquals((0 until Entrance.MAX_ITEMS).toList(), List(Entrance.MAX_ITEMS) { e.claim() })
        assertEquals(Entrance.NONE, e.claim())
    }

    @Test fun itemsThatComeLaterDoNotMove() {
        var t = 0L
        val e = Entrance(now = { t })
        assertEquals(0, e.claim())
        t = Entrance.WINDOW_MS + 1
        assertEquals(Entrance.NONE, e.claim())
    }

    @Test fun aScreenThatPlayedOnceStaysStill() =
        assertEquals(Entrance.NONE, Entrance(played = true, now = { 0L }).claim())

    @Test fun aSkeletonIsNeverAFlash() {
        assertEquals(SkeletonTiming.MIN_VISIBLE_MS, SkeletonTiming.holdFor(0))
        assertEquals(100L, SkeletonTiming.holdFor(SkeletonTiming.MIN_VISIBLE_MS - 100))
        assertEquals(0L, SkeletonTiming.holdFor(5_000))
    }
}
