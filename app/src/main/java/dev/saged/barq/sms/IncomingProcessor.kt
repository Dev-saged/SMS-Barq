package dev.saged.barq.sms

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.saged.barq.data.ConversationRepository
import dev.saged.barq.data.IncomingRepository
import dev.saged.barq.data.ReactionRepository
import dev.saged.barq.data.db.Attachment
import dev.saged.barq.data.db.Category
import dev.saged.barq.domain.AutoReplyEngine
import dev.saged.barq.notifications.ActiveThread
import dev.saged.barq.notifications.Notifier
import dev.saged.barq.util.CrashLog
import dev.saged.barq.widget.OtpWidget
import javax.inject.Inject
import javax.inject.Singleton

/** Everything that happens after a message arrives: store → notify → widget → auto-reply. */
@Singleton
class IncomingProcessor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val incoming: IncomingRepository,
    private val conversations: ConversationRepository,
    private val notifier: Notifier,
    private val autoReply: AutoReplyEngine,
    private val reactions: ReactionRepository,
    private val journal: IncomingJournal,
) {
    suspend fun onSms(address: String, body: String, dateSent: Long, subId: Int) =
        process(journal.add(address, body, dateSent, subId), retry = false)

    /** Messages a previous attempt could not store. */
    suspend fun retryPending() = journal.claimPending().forEach { process(it, retry = true) }

    private suspend fun process(e: IncomingJournal.Entry, retry: Boolean) {
        val stored = journal.settle(e) {
            incoming.onIncomingSms(e.address, e.body, e.dateSent, e.subId, e.receivedAt, retry)
        } ?: return
        // A reaction text ("❤️ on “…”") is shown on its message; it still notifies, but never
        // triggers an auto-reply.
        val reaction = runCatching { reactions.onIncoming(stored.message) }
            .onFailure { CrashLog.warn("reaction", it) }.getOrDefault(false)
        after(stored, autoReplyAllowed = !reaction)
    }

    suspend fun onMms(address: String, text: String, subject: String?, attachments: List<Attachment>, date: Long, subId: Int) {
        val stored = incoming.onIncomingMms(address, text, subject, attachments, date, subId) ?: return
        after(stored)
    }

    private suspend fun after(stored: IncomingRepository.Incoming, autoReplyAllowed: Boolean = true) {
        val (message, conversation) = stored
        when {
            // The conversation is open on screen: it is read already, no sound, no notification.
            ActiveThread.isOpen(conversation.threadId) -> conversations.markRead(listOf(conversation.threadId))
            // Spam is stored silently; muted conversations never ring.
            conversation.category != Category.SPAM && !conversation.muted ->
                notifier.notifyConversation(conversation.threadId)
        }
        if (message.otp != null) runCatching { OtpWidget.refresh(context) }
        if (conversation.category != Category.SPAM && autoReplyAllowed) {
            runCatching { autoReply.maybeReply(message) }.onFailure { CrashLog.warn("auto-reply", it) }
        }
    }
}
