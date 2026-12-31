package dev.saged.barq.util

import kotlinx.coroutines.CancellationException

/**
 * runCatching for background work, with one difference: a cancellation is not a failure.
 *
 * Catching it turned an ordinary stop (the worker was cancelled, the app went away) into a warning
 * in the crash log, and let the cancelled work run on to the end. It is rethrown here so the work
 * really stops; only a real error comes back as a failed result.
 */
internal inline fun <T> catching(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (c: CancellationException) {
    throw c
} catch (t: Throwable) {
    Result.failure(t)
}
