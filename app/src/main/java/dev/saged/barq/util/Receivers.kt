package dev.saged.barq.util

import android.content.BroadcastReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/**
 * Runs suspending work from a BroadcastReceiver while keeping the process alive until it ends.
 * Android allows ~10 s: after 9 s the receiver is released, but the work itself is never cut.
 */
fun BroadcastReceiver.goAsync(block: suspend CoroutineScope.() -> Unit) {
    val pending = goAsync()
    val work = receiverScope.launch {
        try {
            block()
        } catch (t: Throwable) {
            CrashLog.warn("receiver", t) // never crash the receiver
        }
    }
    receiverScope.launch {
        withTimeoutOrNull(9_000) { work.join() }
        runCatching { pending.finish() }
    }
}
