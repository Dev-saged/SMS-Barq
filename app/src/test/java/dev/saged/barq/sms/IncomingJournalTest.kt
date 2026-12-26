package dev.saged.barq.sms

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class IncomingJournalTest {
    @get:Rule val tmp = TemporaryFolder()
    private val dir by lazy { File(tmp.root, "incoming") }
    private fun files() = dir.listFiles().orEmpty().toList()

    @Test fun storedMessageLeavesNothingBehind() = runBlocking {
        val j = IncomingJournal(dir)
        val e = j.add("0599", "مرحبا\n\"نص\"", 5, 1)
        assertEquals(1, files().size)
        assertEquals("ok", j.settle(e) { "ok" })
        assertTrue(files().isEmpty())
    }

    @Test fun failedMessageComesBackWhole() = runBlocking {
        val j = IncomingJournal(dir)
        val e = j.add("بنك", "تم إيداع 450", 7, 2, now = 1000)
        assertNull(j.settle<String>(e) { error("db") })
        assertEquals(listOf(e), j.claimPending())
        assertEquals("ok", j.settle(e) { "ok" })
        assertTrue(j.claimPending().isEmpty())
    }

    @Test fun messageInProgressIsNotTakenTwice() = runBlocking {
        val j = IncomingJournal(dir)
        val e = j.add("0599", "أ", 1, 0)
        assertTrue(j.claimPending().isEmpty())
        j.settle<String>(e) { error("x") }
        assertEquals(1, j.claimPending().size)
        assertTrue(j.claimPending().isEmpty())
    }

    @Test fun aStoppedProcessLeavesItForTheNextOne() {
        val old = IncomingJournal(dir)
        old.add("0599", "الثانية", 2, 0, now = 2000)
        old.add("0598", "الأولى", 1, 0, now = 1000)
        assertEquals(listOf("الأولى", "الثانية"), IncomingJournal(dir).claimPending().map { it.body })
    }
}
