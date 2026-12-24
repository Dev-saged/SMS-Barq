package dev.saged.barq.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Where the reader stopped in each conversation: the message at the bottom edge, its offset, and the newest message then. */
data class SavedPosition(val messageId: Long, val offset: Int, val newestId: Long)

@Singleton
class ThreadPositions @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("thread_positions", Context.MODE_PRIVATE)

    fun get(threadId: Long): SavedPosition? {
        val parts = prefs.getString(threadId.toString(), null)?.split(':') ?: return null
        if (parts.size != 3) return null
        val id = parts[0].toLongOrNull() ?: return null
        val offset = parts[1].toIntOrNull() ?: return null
        val newest = parts[2].toLongOrNull() ?: return null
        return SavedPosition(id, offset.coerceAtLeast(0), newest)
    }

    fun put(threadId: Long, position: SavedPosition?) {
        val key = threadId.toString()
        val editor = prefs.edit()
        if (position == null) editor.remove(key)
        else {
            if (!prefs.contains(key) && prefs.all.size >= MAX) prefs.all.keys.firstOrNull()?.let(editor::remove)
            editor.putString(key, "${position.messageId}:${position.offset}:${position.newestId}")
        }
        editor.apply()
    }

    private companion object {
        const val MAX = 400
    }
}
