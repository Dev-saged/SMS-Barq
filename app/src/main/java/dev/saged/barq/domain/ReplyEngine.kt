package dev.saged.barq.domain

import kotlinx.coroutines.async
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.ExperimentalCoroutinesApi
import dev.saged.barq.data.db.LearnedReply
import androidx.room.withTransaction
import dev.saged.barq.data.db.BarqDatabase
import dev.saged.barq.data.db.Box
import dev.saged.barq.data.db.Category
import dev.saged.barq.data.db.ConversationDao
import dev.saged.barq.data.db.MessageDao
import dev.saged.barq.data.db.ReplyBlockEntity
import dev.saged.barq.data.db.ReplyDao
import dev.saged.barq.data.db.ReplyMemoryEntity
import dev.saged.barq.data.settings.SettingsRepository
import dev.saged.barq.di.AppScope
import dev.saged.barq.util.CrashLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The local reply engine: learns from the replies the user writes and suggests them again.
 * Everything stays in the phone's database; there is no model and no network.
 *  - learning: each reply the user sends is paired with the text it answered (one conversation
 *    with one person, personal senders only), and the whole history can be re-read on demand;
 *  - suggesting: [suggest] feeds the chips above the composer, [best] feeds the auto-reply.
 */
@Singleton
class ReplyEngine @Inject constructor(
    private val db: BarqDatabase,
    private val replies: ReplyDao,
    private val messages: MessageDao,
    private val conversations: ConversationDao,
    private val settings: SettingsRepository,
    @AppScope private val scope: CoroutineScope,
) {
    val count: Flow<Int> = replies.observeCount()
    val busy = MutableStateFlow(false)

    /** The most used learned replies, for the user to look through. */
    val learned: Flow<List<LearnedReply>> = replies.observeLearned(LEARNED_SHOWN)

    /** How many of the user's own messages the suggestions are built on. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val analysed: Flow<Int> = settings.settings.map { it.replyClearedAt }.distinctUntilChanged()
        .flatMapLatest { messages.observeWrittenByMe(it) }

    @Volatile private var cached: ReplyIndex? = null
    private var phrases: Deferred<PhraseModel>? = null
    private val phraseGate = Any()
    /** The memory is replaced or cleared by one at a time, so a running rebuild never undoes a clear. */
    private val memoryLock = Mutex()
    private val lock = Mutex()

    private suspend fun index(): ReplyIndex = cached ?: lock.withLock {
        cached ?: withContext(Dispatchers.Default) {
            val blocked = replies.blocked().map { it.incoming to it.reply }
            ReplyIndex(
                replies.all().map { Memory(it.incoming, it.reply, it.uses, it.lastUsed, it.threadId) },
                ReplyBlocklist(blocked),
            )
        }.also { cached = it }
    }

    /** Chips for [incoming] said in [threadId]; empty when learning is switched off. */
    suspend fun suggest(incoming: String, limit: Int = 3, threadId: Long = 0): List<Suggestion> {
        val s = settings.current()
        if (!s.learnReplies) return emptyList()
        val index = index()
        val now = System.currentTimeMillis()
        val burst = burst(threadId, incoming)
        val own = if (burst == incoming) index.suggest(incoming, limit, now, threadId = threadId)
        else (index.suggest(burst, limit, now, threadId = threadId) + index.suggest(incoming, limit, now, threadId = threadId))
            .sortedByDescending { it.score }.distinctBy { ReplyText.replyKey(it.reply) }.take(limit)
        val composed = ReplyIntents.reply(burst, index.addressTerm(threadId), withBusy = false, tone = s.replyTone, seed = seed())
            ?.takeUnless { index.isBlocked(incoming, it) }
            ?.let { Suggestion(it, 0.0, builtin = true) } ?: return own
        // كلام المستخدم نفسه أولاً متى ناسب، والرد المصوغ بعده
        val fits = own.any { it.score >= OWN_FIRST }
        val merged = if (fits) own + composed else listOf(composed) + own
        return merged.distinctBy { ReplyText.replyKey(it.reply) }.take(limit)
    }

    /** [last] together with what the same person wrote just before it, as one text. */
    suspend fun burst(threadId: Long, last: String): String {
        if (threadId <= 0L) return last
        val rows = messages.recentInThread(threadId, CONTEXT_DEPTH)
        if (rows.firstOrNull()?.let { it.box == Box.INBOX && it.body == last } != true) return last
        var text = last
        for (i in 1 until rows.size) {
            val older = rows[i]
            if (older.box != Box.INBOX || !ReplyPairing.continues(older.date, rows[i - 1].date, older.body, text)) break
            text = older.body + "\n" + text
        }
        return text
    }

    /** Ways to go on with [draft] in the user's own wording; empty when learning is switched off. */
    suspend fun complete(draft: String, threadId: Long = 0, limit: Int = 3): List<Completion> {
        if (!settings.current().learnReplies) return emptyList()
        val model = phraseModel().await()
        return withContext(Dispatchers.Default) { model.complete(draft, limit, threadId) }
    }

    /** Reads the user's wording ahead of the first word typed. */
    fun warmPhrases() {
        scope.launch { if (settings.current().learnReplies) phraseModel() }
    }

    /** Built once outside any screen, so typing on never cancels it. */
    private fun phraseModel(): Deferred<PhraseModel> = synchronized(phraseGate) {
        phrases?.takeUnless { it.isCancelled } ?: scope.async(Dispatchers.Default) {
            PhraseModel().also { m ->
                val broadcast = messages.broadcastBodies().toHashSet()
                messages.writtenByMe(settings.current().replyClearedAt, PHRASE_ROWS).asReversed()
                    .forEach { if (it.body !in broadcast) m.learn(it.body, it.threadId) }
            }
        }.also { phrases = it }
    }

    private fun dropPhrases() = synchronized(phraseGate) { phrases = null }

    /** The reply sent automatically, only when confident enough. */
    suspend fun best(incoming: String, threadId: Long = 0): String? {
        if (!settings.current().learnReplies) return null
        return index().best(incoming, System.currentTimeMillis(), threadId)?.reply
    }

    /** What the auto-reply does with an incoming text. */
    sealed interface Answer {
        data class Send(val text: String) : Answer
        /** Nothing should be sent at all (an "ok", an answer to the user's own question, a second greeting). */
        data object Silent : Answer
        /** The engine has nothing to say: the fixed text applies. */
        data object Unknown : Answer
    }

    /**
     * Decides the automatic answer to [incoming] in [threadId]: the user's habitual reply when one
     * surely fits, otherwise a reply written for what the text says, in the chosen tone.
     */
    suspend fun answer(incoming: String, threadId: Long): Answer {
        if (ReplyIntents.needsNoReply(incoming)) return Answer.Silent
        val s = settings.current()
        val now = System.currentTimeMillis()
        // Newest first; the first row is the incoming text itself.
        val before = messages.recentInThread(threadId, CONTEXT_DEPTH).dropWhile { it.box == Box.INBOX }
        val previous = before.firstOrNull()
        val answersMe = previous != null && !previous.autoReply && now - previous.date < CONTEXT_MS &&
            (previous.body.contains('?') || previous.body.contains('؟') || ReplyIntents.asks(previous.body))
        val said = ReplyIntents.all(incoming)
        if (answersMe && said.isEmpty()) return Answer.Silent
        val greeted = before.any { it.box != Box.INBOX && now - it.date < GREETED_MS && ReplyIntents.greets(it.body) }
        if (greeted && ReplyIntents.onlyGreets(incoming)) return Answer.Silent
        if (!ReplyIntents.isGrave(incoming)) best(incoming, threadId)?.let { return Answer.Send(it) }
        val address = if (s.learnReplies) index().addressTerm(threadId) else null
        val composed = ReplyIntents.reply(
            incoming, address, tone = s.replyTone, greeted = greeted,
            hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY), seed = seed(),
        )
        return if (composed != null) Answer.Send(composed) else Answer.Unknown
    }

    private fun seed(): Int = (System.currentTimeMillis() / 3_600_000L).toInt()

    /**
     * For the "try it" dialog, learning switch aside: the user's own replies first; when none is
     * confident enough, the reply written for the text (marked [Suggestion.builtin]).
     */
    suspend fun preview(incoming: String): List<Suggestion> {
        val index = index()
        val own = index.suggest(incoming, 3, System.currentTimeMillis(), withPopular = false)
        if (own.any { it.score >= ReplyIndex.AUTO_MIN } && !ReplyIntents.isGrave(incoming)) return own
        val builtin = ReplyIntents.reply(incoming, null, tone = settings.current().replyTone, seed = seed())
            ?.let { Suggestion(it, 0.0, builtin = true) }
        return if (builtin == null) own else listOf(builtin) + own
    }

    /** Called after the user sent [body] in [threadId]: learns it when it answers an incoming text. */
    suspend fun onUserSent(threadId: Long, body: String) {
        if (!settings.current().learnReplies) return
        synchronized(phraseGate) { phrases }?.takeIf { it.isCompleted && !it.isCancelled }?.await()?.learn(body, threadId)
        val conversation = conversations.get(threadId) ?: return
        if (PhoneUtils.splitAddresses(conversation.addresses).size != 1) return
        val rows = messages.recentInThread(threadId, CONTEXT_DEPTH).filterNot { it.box == Box.QUEUED && it.scheduledAt > 0 }
        val mine = rows.firstOrNull() ?: return
        if (mine.box == Box.INBOX || mine.batchId > 0 || mine.body.trim() != body.trim()) return
        val said = rows.drop(1).takeWhile { it.box == Box.INBOX }.asReversed()
        val walker = ReplyPairing.Walker(ReplyText.nameWords(conversation.displayName))
        said.forEach {
            walker.feed(
                Turn(
                    incoming = true, body = it.body, date = it.date,
                    eligible = it.category == Category.PERSONAL && PhoneUtils.isReplyable(it.address),
                ),
            )
        }
        val pair = walker.feed(Turn(incoming = false, body = mine.body, date = mine.date)) ?: return
        val key = ReplyText.key(pair.incoming)
        if (replies.bump(key, pair.reply, threadId, pair.at) == 0) {
            replies.insert(ReplyMemoryEntity(incoming = key, reply = pair.reply, uses = 1, lastUsed = pair.at, threadId = threadId))
            val over = replies.count() - MAX_ROWS
            if (over > 0) replies.prune(over)
        }
        cached = null
    }

    /**
     * The user took the chip [suggested] but sent [sent] instead: the chip loses a use (and goes away
     * when spent) and the corrected text gains one, so the next suggestion is closer. [incoming]: the
     * texts the chip answered (the last message, and it joined with the ones just before it).
     */
    suspend fun onSuggestionEdited(incoming: List<String>, suggested: String, sent: String, threadId: Long = 0) {
        if (!settings.current().learnReplies) return
        if (ReplyText.replyKey(suggested) == ReplyText.replyKey(sent)) return
        val keys = keysOf(incoming)
        val key = keys.lastOrNull() ?: return
        db.withTransaction {
            keys.forEach { replies.demote(it, suggested) }
            replies.deleteSpent()
            val at = System.currentTimeMillis()
            if (ReplyText.isSafeReply(sent) && replies.bump(key, sent.trim(), threadId, at) == 0) {
                replies.insert(ReplyMemoryEntity(incoming = key, reply = sent.trim(), uses = 1, lastUsed = at, threadId = threadId))
            }
        }
        cached = null
    }

    /** "Don't suggest this again": [reply] is forgotten for texts like [incoming] and never learned back. */
    suspend fun block(incoming: List<String>, reply: String) = blockKeys(keysOf(incoming), reply)

    /** The same for a reply picked from the list of learned ones, by the key it is stored under. */
    suspend fun forget(learned: LearnedReply) = blockKeys(listOf(learned.incoming), learned.reply)

    private fun keysOf(texts: List<String>) = texts.map(ReplyText::key).filter { it.isNotBlank() }.distinct()

    private suspend fun blockKeys(keys: List<String>, reply: String) {
        if (keys.isEmpty()) return
        db.withTransaction {
            keys.forEach { key ->
                replies.block(ReplyBlockEntity(incoming = key, reply = reply, blockedAt = System.currentTimeMillis()))
                replies.forget(key, reply)
            }
        }
        cached = null
    }

    /** Re-reads the whole history in the background (the memory is rebuilt from scratch). */
    fun rebuild() {
        scope.launch {
            settings.setReplyClearedAt(0)
            dropPhrases()
            runCatching { rebuildNow() }.onFailure { CrashLog.warn("reply-learn", it) }
        }
    }

    /** Messages were brought in from a backup: adds what they teach, keeps corrections and an earlier "clear". */
    fun learnImported() {
        scope.launch {
            dropPhrases()
            if (settings.current().learnReplies) runCatching { rebuildNow(since = 0) }.onFailure { CrashLog.warn("reply-learn", it) }
        }
    }

    /** The history was never read, or was read by older rules: read it all. Otherwise add what is new, once a day. */
    fun catchUp() {
        scope.launch {
            val s = settings.current()
            if (!s.learnReplies) return@launch
            val stale = s.replyLearnVersion < LEARN_VERSION || replies.countLegacy() > 0
            if (!stale && System.currentTimeMillis() - s.replyLearnedAt < DAY_MS) return@launch
            runCatching { rebuildNow(since = if (stale) null else s.replyLearnedAt) }.onFailure { CrashLog.warn("reply-learn", it) }
        }
    }

    /** The daily pass: adds what the user wrote since the last one, keeping every correction made meanwhile. */
    suspend fun refresh() {
        if (!settings.current().learnReplies) return
        val s = settings.current()
        rebuildNow(since = if (s.replyLearnVersion < LEARN_VERSION) null else s.replyLearnedAt)
    }

    suspend fun clear() = memoryLock.withLock {
        replies.clear()
        replies.clearBlocked()
        val now = System.currentTimeMillis()
        settings.setReplyClearedAt(now)
        settings.setReplyLearnedAt(now)
        settings.setReplyLearnVersion(LEARN_VERSION)
        lock.withLock { cached = null }
        dropPhrases()
    }

    private suspend fun rebuildNow(since: Long? = null) {
        if (!busy.compareAndSet(false, true)) return
        try {
            val solo = conversations.names()
                .filter { PhoneUtils.splitAddresses(it.addresses).size == 1 }
                .associate { it.threadId to ReplyText.nameWords(it.displayName) }
            val blocked = ReplyBlocklist(replies.blocked().map { it.incoming to it.reply })
            val broadcast = messages.broadcastBodies().toHashSet()
            val from = maxOf(since ?: 0L, settings.current().replyClearedAt)
            val started = System.currentTimeMillis()
            var read = 0
            val found = HashMap<Triple<String, String, Long>, Memory>()
            var thread = -1L
            var walker: ReplyPairing.Walker? = null
            var t = Long.MIN_VALUE
            var d = Long.MIN_VALUE
            var i = Long.MIN_VALUE
            while (true) {
                val page = messages.learnRows(t, d, i, (from - ReplyPairing.WINDOW_MS).coerceAtLeast(0), PAGE)
                if (page.isEmpty()) break
                read += page.size
                for (row in page) {
                    if (row.threadId != thread) {
                        thread = row.threadId
                        walker = solo[thread]?.let { ReplyPairing.Walker(it) }
                    }
                    val w = walker ?: continue
                    val incoming = row.box == Box.INBOX
                    val pair = w.feed(
                        Turn(
                            incoming = incoming, body = row.body, date = row.date,
                            auto = row.autoReply || row.bulk || (!incoming && row.body in broadcast),
                            eligible = row.category == Category.PERSONAL && PhoneUtils.isReplyable(row.address),
                        ),
                    ) ?: continue
                    if (pair.at <= from) continue
                    val key = ReplyText.key(pair.incoming)
                    if (blocked.blocks(key, pair.reply)) continue
                    val k = Triple(key, pair.reply, thread)
                    val old = found[k]
                    found[k] = Memory(key, pair.reply, (old?.uses ?: 0) + 1, maxOf(old?.lastUsed ?: 0L, pair.at), thread)
                }
                val last = page.last()
                t = last.threadId; d = last.date; i = last.id
            }
            val kept = found.values
                .sortedWith(compareByDescending<Memory> { it.uses }.thenByDescending { it.lastUsed })
                .take(MAX_ROWS)
                .map { ReplyMemoryEntity(incoming = it.incoming, reply = it.reply, uses = it.uses, lastUsed = it.lastUsed, threadId = it.threadId) }
            memoryLock.withLock {
            // مُسحت الذاكرة أثناء القراءة: ما قُرئ قديم كله
            if (settings.current().replyClearedAt > from) return
            db.withTransaction {
                if (since == null) {
                    replies.clear()
                    replies.insertAll(kept)
                } else {
                    // Pairs already known (learned live) stay as they are, so uses are never counted twice.
                    kept.forEach { replies.insert(it) }
                    val over = replies.count() - MAX_ROWS
                    if (over > 0) replies.prune(over)
                }
            }
            // قاعدة فارغة (قبل أول استيراد): ليست قراءة، تُعاد بعد وصول الرسائل
            if (read > 0) {
                settings.setReplyLearnedAt(started)
                settings.setReplyLearnVersion(LEARN_VERSION)
            }
            cached = null
            }
        } finally {
            busy.value = false
        }
    }

    private companion object {
        const val MAX_ROWS = 20_000
        const val PAGE = 2000
        const val CONTEXT_DEPTH = 8
        const val CONTEXT_MS = 12 * 60 * 60_000L
        const val GREETED_MS = 6 * 60 * 60_000L
        const val DAY_MS = 24 * 60 * 60_000L
        /** The user's own reply goes before the ready-made one at or above this score. */
        const val OWN_FIRST = 0.40
        const val PHRASE_ROWS = 10_000
        const val LEARNED_SHOWN = 300
        /** Bump when pairing changes, so the history is read again once. 2: bursts joined, bulk sends skipped. */
        const val LEARN_VERSION = 2
    }
}
