package dev.saged.barq.sms

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.saged.barq.util.CrashLog
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Every incoming SMS is written here first, before any check, and removed once it is stored.
 * Whatever is still here (an error, a full stop of the process) is processed again later, so a
 * message Android handed to Barq is never lost.
 */
@Singleton
class IncomingJournal(private val dir: File) {

    @Inject constructor(@ApplicationContext context: Context) : this(File(context.filesDir, "incoming"))

    @Serializable
    data class Entry(
        val id: String,
        val address: String,
        val body: String,
        val dateSent: Long,
        val subId: Int,
        val receivedAt: Long,
    )

    /** Entries being processed now, so the same one is never handled twice at once. */
    private val active = ConcurrentHashMap.newKeySet<String>()

    fun add(address: String, body: String, dateSent: Long, subId: Int, now: Long = System.currentTimeMillis()): Entry {
        val entry = Entry("$now-${UUID.randomUUID()}", address, body, dateSent, subId, now)
        active += entry.id
        // قرص ممتلئ مثلاً: تكمل الرسالة طريقها العادي بلا نسخة احتياطية
        runCatching {
            dir.mkdirs()
            val tmp = File(dir, entry.id + ".tmp")
            FileOutputStream(tmp).use { out ->
                out.write(Json.encodeToString(Entry.serializer(), entry).toByteArray())
                out.fd.sync()
            }
            check(tmp.renameTo(file(entry))) { "rename failed" }
        }.onFailure { CrashLog.warn("incoming-journal", it) }
        return entry
    }

    /** Claims what earlier attempts left behind, oldest first. */
    fun claimPending(): List<Entry> =
        dir.listFiles { f -> f.name.endsWith(EXT) }.orEmpty().sortedBy { it.name }.mapNotNull { f ->
            if (!active.add(f.name.removeSuffix(EXT))) return@mapNotNull null
            runCatching { Json.decodeFromString(Entry.serializer(), f.readText()) }
                .onFailure { CrashLog.warn("incoming-journal-read", it) }.getOrNull()
        }

    /** Runs [store]; the entry leaves the journal only when it finishes without an error. */
    suspend fun <T> settle(entry: Entry, store: suspend () -> T?): T? = try {
        val result = store()
        file(entry).delete()
        result
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        CrashLog.warn("incoming-store", t)
        null
    } finally {
        active -= entry.id
    }

    private fun file(entry: Entry) = File(dir, entry.id + EXT)

    private companion object {
        const val EXT = ".json"
    }
}
