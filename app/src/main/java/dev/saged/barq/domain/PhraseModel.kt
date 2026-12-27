package dev.saged.barq.domain

/** [text]: the whole message box after taking it; [label]: only what it adds or finishes. */
data class Completion(val text: String, val label: String)

/**
 * How the user goes on after a word, counted from the messages they wrote. While they type it
 * offers the rest of the sentence in their own wording. In memory only, never leaves the phone.
 * What was written to one person only is offered in that conversation only.
 * Words with digits, links and addresses are never learned (codes, amounts, phone numbers).
 */
class PhraseModel {
    /** [thread]: the only conversation it was written in, or [SHARED] once a second one has it. */
    private class Next(var shown: String, var count: Int, var thread: Long) {
        fun allowed(current: Long) = thread == SHARED || thread == current
    }

    private val after = HashMap<String, HashMap<String, Next>>()

    @Synchronized
    fun learn(text: String, thread: Long = 0) {
        var before = ""
        var last = ""
        for (raw in text.split(spaces)) {
            val shown = raw.trim(*edges)
            val word = norm(shown)
            if (word.isEmpty() || word.any { it.isDigit() } || shown.any { it in "@/_" } || shown.length > MAX_WORD) {
                before = ""; last = ""
                continue
            }
            count("", word, shown, thread)
            if (last.isNotEmpty()) count(last, word, shown, thread)
            if (before.isNotEmpty()) count("$before $last", word, shown, thread)
            // الجملة تنتهي عند النقطة وعلامة السؤال: ما بعدها ليس تكملة لها
            val ends = raw.last() in ".؟?!"
            before = if (ends) "" else last
            last = if (ends) "" else word
        }
    }

    private fun count(context: String, word: String, shown: String, thread: Long) {
        val next = after[context] ?: if (after.size >= MAX_CONTEXTS) return else HashMap<String, Next>(2).also { after[context] = it }
        next[word]?.let {
            it.count++
            it.shown = shown
            if (it.thread != thread) it.thread = SHARED
        } ?: next.put(word, Next(shown, 1, thread))
    }

    /** Up to [limit] ways to finish the word being typed and to go on after it. */
    @Synchronized
    fun complete(draft: String, limit: Int, thread: Long = 0): List<Completion> {
        if (draft.isBlank() || limit <= 0) return emptyList()
        val typed = draft.split(spaces).filter { it.isNotEmpty() }
        val words = typed.map(::norm)
        val open = !draft.last().isWhitespace()
        val found = LinkedHashMap<String, Pair<Completion, Double>>()

        fun offer(base: String, context: List<String>, prefix: String) {
            candidates(context, prefix, thread).forEach { (next, score) ->
                val label = (listOf(next.shown) + goOn(context + norm(next.shown), thread)).joinToString(" ")
                val c = Completion(base + label, label)
                if ((found[c.text]?.second ?: -1.0) < score) found[c.text] = c to score
            }
        }
        if (open) {
            val prefix = words.last()
            if (prefix.length >= MIN_PREFIX) offer(draft.dropLast(typed.last().length), words.dropLast(1), prefix)
        }
        if (!open || typed.last().last() !in ".؟?!") offer(if (open) "$draft " else draft, words, "")
        return found.values.sortedByDescending { it.second }.map { it.first }.distinctBy { it.label }.take(limit)
    }

    private fun candidates(context: List<String>, prefix: String, thread: Long): List<Pair<Next, Double>> {
        val best = HashMap<String, Pair<Next, Double>>()
        fun from(key: String, weight: Double, least: Int) {
            after[key]?.forEach { (word, next) ->
                if (next.count < least || !next.allowed(thread) || !word.startsWith(prefix) || word == prefix) return@forEach
                val score = next.count * weight
                if ((best[word]?.second ?: 0.0) < score) best[word] = next to score
            }
        }
        val last = context.lastOrNull().orEmpty()
        if (context.size >= 2 && last.isNotEmpty()) from(context[context.size - 2] + " " + last, 4.0, 2)
        if (last.isNotEmpty()) from(last, 1.0, 2)
        // بلا سياق: إكمال الكلمة فقط، من كلمات يكررها المستخدم
        if (prefix.isNotEmpty()) from("", 0.1, 3)
        return best.values.sortedByDescending { it.second }.take(MAX_CANDIDATES)
    }

    /** The words that nearly always follow, so a chip holds a phrase and not a single word. */
    private fun goOn(context: List<String>, thread: Long): List<String> {
        val out = ArrayList<String>()
        val path = context.toMutableList()
        while (out.size < MAX_MORE) {
            val pair = if (path.size >= 2) after[path[path.size - 2] + " " + path.last()] else null
            val next = pair ?: after[path.last()] ?: break
            val top = next.maxByOrNull { it.value.count } ?: break
            if (top.value.count < 2 || !top.value.allowed(thread) || top.value.count * 2 < next.values.sumOf { it.count }) break
            if (top.key == path.last()) break
            out += top.value.shown
            path += top.key
        }
        return out
    }

    private fun norm(word: String): String = TextNorm.forIndex(word).filter { it.isLetterOrDigit() }

    private companion object {
        const val SHARED = -1L
        val spaces = Regex("""\s+""")
        val edges = charArrayOf('،', ',', '.', '؟', '?', '!', '؛', ';', ':', '"', '«', '»', '(', ')', '…')
        const val MAX_WORD = 24
        const val MAX_CONTEXTS = 60_000
        const val MIN_PREFIX = 2
        const val MAX_CANDIDATES = 6
        const val MAX_MORE = 3
    }
}
