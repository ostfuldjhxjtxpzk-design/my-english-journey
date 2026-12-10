package com.mahmoud.englishjourney

import com.mahmoud.englishjourney.data.CurriculumParser
import com.mahmoud.englishjourney.data.LessonPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The curriculum is open ended. These tests pin that: no fixed lesson count, finishing the
 * bundled packs is not the end, and the next lesson is decided by what was finished, never by a date.
 */
class LessonPlanTest {

    private val bundled = (1..45).toList()

    @Test
    fun nextLessonIsTheFirstUnfinishedOne() {
        assertEquals(3, LessonPlan.nextLesson(bundled, setOf(1, 2)))
        assertEquals(1, LessonPlan.nextLesson(bundled, emptySet()))
        assertEquals(45, LessonPlan.nextLesson(bundled, (1..44).toSet()))
    }

    @Test
    fun finishingEverythingPointsPastTheEndRatherThanStopping() {
        assertEquals(46, LessonPlan.nextLesson(bundled, bundled.toSet()))
        assertTrue(LessonPlan.isBeyondBundled(bundled, 46))
        assertFalse(LessonPlan.isBeyondBundled(bundled, 45))
    }

    @Test
    fun allBundledDoneOnlyWhenEveryLessonIsFinished() {
        assertTrue(LessonPlan.allBundledDone(bundled, bundled.toSet()))
        assertFalse(LessonPlan.allBundledDone(bundled, (1..44).toSet()))
        assertFalse(LessonPlan.allBundledDone(emptyList(), emptySet()))
    }

    @Test
    fun anEmptyBuildStillPointsAtLessonOne() {
        assertEquals(1, LessonPlan.nextLesson(emptyList(), emptySet()))
    }

    @Test
    fun stagesKeepAdvancingPastTheFirstPacksInsteadOfCapping() {
        assertEquals(6, CurriculumParser.stageForDay(45))
        assertEquals(7, CurriculumParser.stageForDay(46))
        assertEquals(7, CurriculumParser.stageForDay(60))
        assertEquals(8, CurriculumParser.stageForDay(61))
        assertTrue(CurriculumParser.stageForDay(400) > 6)
    }

    @Test
    fun gapsInTheBundledNumbersDoNotBreakPlanning() {
        val sparse = listOf(1, 2, 5, 9)
        assertEquals(5, LessonPlan.nextLesson(sparse, setOf(1, 2)))
        assertEquals(10, LessonPlan.nextLesson(sparse, setOf(1, 2, 5, 9)))
    }
}
