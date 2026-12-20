package com.refind.app

import com.refind.app.data.Category
import com.refind.app.data.ItemColour
import com.refind.app.data.ItemReport
import com.refind.app.data.ItemStatus
import com.refind.app.data.LText
import com.refind.app.match.VerificationQuestions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The verification questions must come from the owner's private note via
 * keyword rules, never quote the note, and fall back when nothing matches.
 */
class VerificationQuestionsTest {

    private fun lost(privateDetails: String?) = ItemReport(
        id = 1,
        title = LText("Blue water bottle"),
        category = Category.BOTTLE,
        location = LText("Main Library, 2F"),
        timeAgo = LText("2h ago"),
        status = ItemStatus.LOST,
        colour = ItemColour.BLUE,
        reporter = "Peter",
        privateDetails = privateDetails,
    )

    @Test
    fun `sticker note generates the sticker question plus a follow-up`() {
        val questions = VerificationQuestions.generate(
            lost("A white Miffy sticker right under the cap"),
        )
        assertEquals(2, questions.size)
        assertTrue(questions[0].en.contains("sticker", ignoreCase = true))
        // The note itself must never be quoted back.
        assertFalse(questions[0].en.contains("Miffy"))
        assertFalse(questions[1].en.contains("Miffy"))
    }

    @Test
    fun `chinese keywords hit the same rules`() {
        val questions = VerificationQuestions.generate(lost("杯盖下面有一张白色米菲兔贴纸"))
        assertEquals(2, questions.size)
        assertTrue(questions[0].zh.contains("贴纸"))
    }

    @Test
    fun `each keyword family maps to its own question`() {
        val cases = mapOf(
            "A small cat charm hanging on the handle" to "charm",
            "A charger and a mouse are inside the front pocket" to "inside",
            "Deep scratch on the side" to "scratch",
            "It has a clear protective case" to "case",
        )
        cases.forEach { note, keyword ->
            val q = VerificationQuestions.generate(lost(note)).first()
            assertTrue("note '$note' should ask about '$keyword'", q.en.contains(keyword, ignoreCase = true))
        }
    }

    @Test
    fun `empty note falls back to a single generic question`() {
        val empty = VerificationQuestions.generate(lost(null))
        val blank = VerificationQuestions.generate(lost("   "))
        assertEquals(1, empty.size)
        assertEquals(1, blank.size)
        assertEquals(empty[0], blank[0])
    }

    @Test
    fun `unrecognised note falls back instead of guessing`() {
        val questions = VerificationQuestions.generate(lost("Bought it last spring"))
        assertEquals(1, questions.size)
        assertTrue(questions[0].en.contains("private detail", ignoreCase = true))
    }
}
