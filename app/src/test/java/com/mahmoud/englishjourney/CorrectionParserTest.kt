package com.mahmoud.englishjourney

import com.mahmoud.englishjourney.tutor.CorrectionParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CorrectionParserTest {

    @Test
    fun `parses the agreed correction block`() {
        val reply = """
            تمام، خد بالك:
            [[CORRECTION]]
            wrong: i liek food
            right: I like food.
            why_ar: كلمة I لازم بحرف كبير، وكتابة like مش liek.
            [[/CORRECTION]]
            جرّب تقول: I like music.
        """.trimIndent()
        val c = CorrectionParser.parse(reply)!!
        assertEquals("i liek food", c.wrong)
        assertEquals("I like food.", c.right)
        assertTrue(c.whyAr.contains("liek"))
    }

    @Test
    fun `no block means no correction`() {
        assertNull(CorrectionParser.parse("برافو عليك! الجملة صح. اسألك سؤال تاني؟"))
    }

    @Test
    fun `block without a right line is ignored`() {
        val reply = "[[CORRECTION]]\nwrong: she are happy\n[[/CORRECTION]]"
        assertNull(CorrectionParser.parse(reply))
    }

    @Test
    fun `stripping removes the raw markers from the bubble text`() {
        val reply = "تمام.\n[[CORRECTION]]\nwrong: a\nright: b\nwhy_ar: c\n[[/CORRECTION]]\nكمّل."
        val stripped = CorrectionParser.stripBlock(reply)
        assertTrue(!stripped.contains("[[CORRECTION]]"))
        assertTrue(stripped.contains("تمام"))
        assertTrue(stripped.contains("كمّل"))
    }
}
