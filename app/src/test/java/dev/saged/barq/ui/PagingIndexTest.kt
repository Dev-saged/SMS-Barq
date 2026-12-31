package dev.saged.barq.ui

import androidx.paging.ItemSnapshotList
import dev.saged.barq.ui.components.valueAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Guards the index read behind the conversation lists. Paging's own get() throws one past the end
 * ("Illegal attempt to access index 46 in ItemSnapshotList of size 46"), which is the crash the
 * inbox, the archive and the conversation screen must never see again.
 */
class PagingIndexTest {

    private val snapshot = ItemSnapshotList(0, 0, listOf("a", "b"))

    @Test
    fun anIndexInsideTheListReadsTheItem() {
        assertEquals("a", snapshot.valueAt(0))
        assertEquals("b", snapshot.valueAt(1))
    }

    @Test
    fun anIndexPastTheEndReadsNullInsteadOfThrowing() {
        assertNull(snapshot.valueAt(2))
        assertNull(snapshot.valueAt(3))
        assertNull(snapshot.valueAt(-1))
    }

    @Test
    fun theRawReadStillThrows() {
        assertThrows(IndexOutOfBoundsException::class.java) { snapshot[2] }
    }
}
