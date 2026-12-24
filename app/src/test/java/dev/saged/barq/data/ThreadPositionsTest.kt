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

    @Test fun neverGrowsWithoutLimit() {
        repeat(450) { positions.put(it.toLong(), SavedPosition(it.toLong(), 0, 1)) }
        val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("thread_positions", 0)
        assert(prefs.all.size <= 400) { "kept ${prefs.all.size}" }
    }
}
