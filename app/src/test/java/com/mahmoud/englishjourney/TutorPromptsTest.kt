package com.mahmoud.englishjourney

import com.mahmoud.englishjourney.data.ErrorEntry
import com.mahmoud.englishjourney.tutor.TutorPrompts
import org.junit.Assert.assertTrue
import org.junit.Test

class TutorPromptsTest {

    @Test
    fun `system prompt carries the teaching rules`() {
        val p = TutorPrompts.systemInstruction("محمود", 3, 1)
        assertTrue(p.contains("محمود"))
        assertTrue(p.contains("سؤال واحد"))
        assertTrue(p.contains(TutorPrompts.CORRECTION_START))
        assertTrue(p.contains("ممنوع توبّخه"))
    }

    @Test
    fun `curriculum arabic is injected as the reference for explanations`() {
        val p = TutorPrompts.systemInstruction("م", 2, 1, "القاعدة: بنقول I am")
        assertTrue(p.contains("بنقول I am"))
    }

    @Test
    fun `learner context lists past errors`() {
        val errors = listOf(
            ErrorEntry(1, "tutor", "i liek food", "I like food.", "حرف كبير", 0L)
        )
        val ctx = TutorPrompts.learnerContext(errors, completedDays = 4, dueWords = 7)
        assertTrue(ctx.contains("i liek food"))
        assertTrue(ctx.contains("4"))
        assertTrue(ctx.contains("7"))
    }

    @Test
    fun `empty context stays empty so the prompt is not padded`() {
        assertTrue(TutorPrompts.learnerContext(emptyList(), 0, 0).isEmpty())
    }
}
