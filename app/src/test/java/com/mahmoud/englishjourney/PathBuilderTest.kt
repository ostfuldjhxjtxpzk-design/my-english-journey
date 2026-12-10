package com.mahmoud.englishjourney

import com.mahmoud.englishjourney.data.CurriculumParser
import com.mahmoud.englishjourney.data.DayLesson
import com.mahmoud.englishjourney.data.NodeState
import com.mahmoud.englishjourney.data.PathBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PathBuilderTest {

    private fun lesson(day: Int): DayLesson = DayLesson(
        day = day, stage = PathBuilder.stageForDay(day).index, titleAr = "درس $day",
        goalsAr = emptyList(), vocab = emptyList(), grammar = null, dialogue = emptyList(),
        tasksAr = emptyList(), quiz = emptyList()
    )

    @Test
    fun stagesMatchHisWrittenCourse() {
        assertEquals("أساسيات اللغة", PathBuilder.stageForDay(1).titleAr)
        assertEquals(1, PathBuilder.stageForDay(7).index)
        assertEquals(2, PathBuilder.stageForDay(8).index)
        assertEquals(3, PathBuilder.stageForDay(15).index)
        assertEquals(4, PathBuilder.stageForDay(22).index)
        assertEquals(5, PathBuilder.stageForDay(29).index)
        assertEquals(6, PathBuilder.stageForDay(36).index)
        assertEquals(6, PathBuilder.stageForDay(45).index)
        // The path does not end at 45.
        assertEquals(7, PathBuilder.stageForDay(46).index)
        assertEquals(7, PathBuilder.stageForDay(52).index)
        assertEquals(8, PathBuilder.stageForDay(61).index)
    }

    @Test
    fun onlyTheNextNodeIsOpenAndDoneStaysOpen() {
        val lessons = (1..10).map { lesson(it) }
        val stages = PathBuilder.build(lessons, setOf(1, 2, 3))
        val nodes = stages.flatMap { it.nodes }

        assertEquals(3, nodes.count { it.state == NodeState.DONE })
        assertEquals(1, nodes.count { it.state == NodeState.OPEN })
        assertEquals(4, PathBuilder.nextNode(stages)!!.day)
        assertTrue("a finished lesson must stay open for review", nodes.first { it.day == 2 }.unlocked)
        assertFalse("day 5 must stay locked", nodes.first { it.day == 5 }.unlocked)
    }

    @Test
    fun aNewStageWaitsForThePreviousOne() {
        val lessons = (1..10).map { lesson(it) }
        // Days 1-6 done: stage 1 needs 7, so stage 2 must not open.
        val stages = PathBuilder.build(lessons, (1..6).toSet())
        val stage2 = stages.first { it.info.index == 2 }
        assertFalse("stage 2 opened too early", stage2.nodes.any { it.unlocked })

        val afterStageOne = PathBuilder.build(lessons, (1..7).toSet())
        val stage2Now = afterStageOne.first { it.info.index == 2 }
        assertTrue("stage 2 should open once stage 1 is finished", stage2Now.nodes.any { it.unlocked })
    }

    @Test
    fun nothingCapsThePathAtFortyFive() {
        val lessons = (1..60).map { lesson(it) }
        val stages = PathBuilder.build(lessons, (1..45).toSet())
        assertEquals(60, PathBuilder.totalNodes(stages))
        assertEquals(45, PathBuilder.totalDone(stages))
        assertEquals(46, PathBuilder.nextNode(stages)!!.day)
        assertFalse(PathBuilder.allBundledDone(stages))

        val all = PathBuilder.build(lessons, (1..60).toSet())
        assertTrue(PathBuilder.allBundledDone(all))
        assertNull("no next node once everything is done", PathBuilder.nextNode(all))
    }

    @Test
    fun realPacksBuildAUsablePath() {
        val all = mutableListOf<DayLesson>()
        var day = 1
        while (true) {
            val stream = javaClass.getResourceAsStream("/curriculum/day%02d.json".format(day)) ?: break
            all += CurriculumParser.parse(stream.bufferedReader().use { it.readText() }, day)!!
            day++
        }
        val stages = PathBuilder.build(all, emptySet())
        assertTrue("expected 6 stages from the bundled packs", stages.size >= 6)
        assertEquals(all.size, PathBuilder.totalNodes(stages))
        assertEquals(1, PathBuilder.nextNode(stages)!!.day)
        assertTrue("units should exist", stages.all { it.units.isNotEmpty() })
    }
}
