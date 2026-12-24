package dev.saged.barq.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneSpansTest {
    private fun numbers(t: String) = PhoneSpans.find(t).map { it.number }

    @Test fun localAndInternationalForms() {
        assertEquals(listOf("0597857250"), numbers("كلمني على 0597857250 بعد العصر"))
        assertEquals(listOf("+972597857250"), numbers("رقمي +972597857250."))
        assertEquals(listOf("00970597857250"), numbers("اتصل 00970597857250"))
        assertEquals(listOf("0597857250"), numbers("059-785-7250"))
    }

    @Test fun arabicDigitsKeepTheirPlace() {
        val t = "رقمه ٠٥٩٧٨٥٧٢٥٠ تمام"
        val s = PhoneSpans.find(t).single()
        assertEquals("0597857250", s.number)
        assertEquals("٠٥٩٧٨٥٧٢٥٠", t.substring(s.range.first, s.range.last + 1))
    }

    @Test fun notPhones() {
        assertTrue(numbers("رمز التحقق 482913").isEmpty())
        assertTrue(numbers("المبلغ 150000000 شيكل").isEmpty())
        assertTrue(numbers("2026-12-24").isEmpty())
        assertTrue(numbers("طلب رقم AB0597857250").isEmpty())
        assertTrue(numbers("0599").isEmpty())
    }

    @Test fun twoNumbersInOneMessage() =
        assertEquals(listOf("0597857250", "0567123456"), numbers("0597857250 أو 0567123456"))
}
