package dev.saged.barq.util

import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** A cancelled job is not a failure: it stops the work instead of filling the crash log. */
class CatchingTest {

    @Test
    fun aCancellationIsRethrown() {
        var thrown: Throwable? = null
        try {
            catching<Unit> { throw CancellationException("Job was cancelled") }
        } catch (t: Throwable) {
            thrown = t
        }
        assertTrue(thrown is CancellationException)
    }

    @Test
    fun aRealErrorComesBackAsAFailedResult() {
        val result = catching<Unit> { throw IOException("no space") }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test
    fun aFinishedBlockKeepsItsValue() {
        assertEquals(7, catching { 7 }.getOrNull())
    }
}
