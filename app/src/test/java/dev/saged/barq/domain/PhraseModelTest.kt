package dev.saged.barq.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhraseModelTest {
    private fun model(vararg texts: String) = PhraseModel().apply { texts.forEach(::learn) }

    @Test fun goesOnTheWayTheUserUsuallyDoes() {
        val m = model("إن شاء الله بكرة بكون عندك", "إن شاء الله بكرة بكون عندك", "إن شاء الله خير")
        assertEquals("إن شاء الله بكرة بكون عندك", m.complete("إن شاء الله ", 3).first().text)
    }

    @Test fun finishesTheWordBeingTyped() {
        val m = model("مشغول شوي", "مشغول شوي", "مشغول هلق")
        assertEquals("أنا مشغول شوي", m.complete("أنا مشغ", 3).first().text)
        assertEquals("مشغول شوي", m.complete("أنا مشغ", 3).first().label)
    }

    @Test fun spellingOfAlefDoesNotMatter() =
        assertEquals("اهلين فيك", model("أهلين فيك", "أهلين فيك").complete("اهلين", 1).first().text)

    @Test fun oneMentionIsNotAHabit() = assertTrue(model("وصلت البيت").complete("وصلت ", 3).isEmpty())

    @Test fun codesAmountsAndLinksAreNeverOffered() {
        val m = model("الرمز 4829 سري", "الرمز 4829 سري", "شوف https://a.ps/x هون", "شوف https://a.ps/x هون")
        assertTrue(m.complete("الرمز ", 3).isEmpty())
        assertTrue(m.complete("شوف ", 3).isEmpty())
    }

    @Test fun whatWasWrittenToOnePersonStaysInTheirConversation() {
        val m = PhraseModel()
        repeat(3) { m.learn("سلم على خالتي هدى", thread = 1) }
        assertTrue(m.complete("سلم على ", 3, thread = 2).isEmpty())
        assertEquals("سلم على خالتي هدى", m.complete("سلم على ", 3, thread = 1).first().text)
        m.learn("سلم على خالتي هدى", thread = 2)
        assertEquals("سلم على خالتي هدى", m.complete("سلم على ", 3, thread = 3).first().text)
    }

    @Test fun aNewLineIsKept() =
        assertEquals("أهلا\nمشغول شوي", model("مشغول شوي", "مشغول شوي").complete("أهلا\nمشغول", 3).first().text)

    @Test fun aNewSentenceIsNotAContinuation() =
        assertTrue(model("تمام. وينك هلق", "تمام. وينك هلق").complete("تمام ", 3).isEmpty())

    @Test fun emptyDraftOffersNothing() = assertTrue(model("مرحبا كيفك", "مرحبا كيفك").complete("  ", 3).isEmpty())

    @Test fun repeatedWordsEnd() =
        assertTrue(model("هه هه هه هه هه", "هه هه هه هه").complete("هه ", 3).all { it.text.length < 40 })

    @Test fun tenThousandMessagesStayFast() {
        val words = listOf("تمام", "بكرة", "وينك", "إن", "شاء", "الله", "جاي", "البيت", "شوي", "خلص", "يلا", "حبيبي")
        val m = PhraseModel()
        repeat(10_000) { i -> m.learn((0..7).joinToString(" ") { words[(i * 7 + it * it) % words.size] + (if (i % 3 == 0) "" else "ي".repeat(i % 4)) }) }
        val start = System.nanoTime()
        repeat(200) { m.complete("إن شاء ا", 3) }
        assertTrue((System.nanoTime() - start) / 200 < 50_000_000)
    }
}
