package dev.saged.barq.ui.components

import androidx.paging.compose.LazyPagingItems

/**
 * Reading a paging list by index when the list may have changed under the lazy list.
 *
 * The list is measured with one snapshot of the data, then composes the items and asks for their
 * keys with a newer one. When a conversation arrives or is deleted in between, the index can be one
 * past the end, and paging's own get()/peek() throw there:
 * "Illegal attempt to access index 46 in ItemSnapshotList of size 46".
 * These check the index against the same snapshot they read from and give back null instead, so a
 * stale index draws nothing until the list settles.
 */
internal fun <T> List<T>.valueAt(index: Int): T? = if (index in 0 until size) get(index) else null

/** The item at [index]; read with get() so paging keeps prefetching the next page. */
internal fun <T : Any> LazyPagingItems<T>.itemAt(index: Int): T? =
    if (index in 0 until itemSnapshotList.size) get(index) else null

/** The key of the item at [index], with a stand-in key when that index has no item yet. */
internal fun <T : Any> LazyPagingItems<T>.keyAt(index: Int, key: (T) -> Any): Any =
    itemSnapshotList.valueAt(index)?.let(key) ?: "paging-index-$index"
