package dev.saged.barq.data

import org.robolectric.RuntimeEnvironment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ThreadPositionsTest {
    private val positions = ThreadPositions(RuntimeEnvironment.getApplication())

    @Test fun keepsAndForgetsAPlace() {
        positions.put(7, SavedPosition(1234, 56, 9999))
        assertEquals(SavedPosition(1234, 56, 9999), positions.get(7))
        positions.put(7, null)
        assertNull(positions.get(7))
        assertNull(positions.get(8))
    }

    @Test fun theOldestPlaceLeavesFirst() {
        repeat(400) { positions.put(it.toLong(), SavedPosition(1, 0, 1), now = 1_000L + it) }
        positions.put(0, SavedPosition(1, 0, 1), now = 9_000)
        positions.put(900, SavedPosition(1, 0, 1), now = 9_001)
        assertNull(positions.get(1))
        assertEquals(SavedPosition(1, 0, 1), positions.get(0))
        assertEquals(SavedPosition(1, 0, 1), positions.get(900))
    }

    @Test fun neverGrowsWithoutLimit() {
        repeat(450) { positions.put(it.toLong(), SavedPosition(it.toLong(), 0, 1)) }
        val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("thread_positions", 0)
        assert(prefs.all.size <= 400) { "kept ${prefs.all.size}" }
    }
}
