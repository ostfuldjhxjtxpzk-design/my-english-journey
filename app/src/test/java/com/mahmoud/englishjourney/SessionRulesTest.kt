package com.mahmoud.englishjourney

import com.mahmoud.englishjourney.data.BlockKind
import com.mahmoud.englishjourney.data.SessionComposer
import com.mahmoud.englishjourney.data.StreakRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SessionRulesTest {

    private val today = LocalDate.of(2026, 12, 10)

    @Test
    fun sessionNeverExceedsTheCap() {
        val plan = SessionComposer.compose(dueCount = 40, newWordAllowance = 8)
        assertTrue(SessionComposer.totalMinutes(plan) <= SessionComposer.CAP_MINUTES)
        assertEquals(BlockKind.REVIEW, plan.first().kind)
        assertEquals(BlockKind.REWARD, plan.last().kind)
    }

    @Test
    fun reviewQueueIsCappedAtTwenty() {
        val plan = SessionComposer.compose(dueCount = 90, newWordAllowance = 8)
        assertEquals(20, plan.first { it.kind == BlockKind.REVIEW }.items)
    }

    @Test
    fun newWordsAreCappedAtEight() {
        val plan = SessionComposer.compose(dueCount = 5, newWordAllowance = 30)
        assertEquals(8, plan.first { it.kind == BlockKind.NEW_WORDS }.items)
    }

    @Test
    fun productionIsInEveryFirstSession() {
        val plan = SessionComposer.compose(dueCount = 0, newWordAllowance = 0)
        assertTrue(plan.any { it.kind == BlockKind.PRODUCTION })
    }

    @Test
    fun secondSessionIsReviewOnlyAndShort() {
        val plan = SessionComposer.compose(dueCount = 12, newWordAllowance = 8, secondSessionToday = true)
        assertFalse(plan.any { it.kind == BlockKind.NEW_WORDS })
        assertFalse(plan.any { it.kind == BlockKind.PRODUCTION })
        assertTrue(SessionComposer.totalMinutes(plan) <= SessionComposer.TOPUP_MINUTES)
    }

    @Test
    fun streakCountsConsecutiveDays() {
        val days = setOf(today, today.minusDays(1), today.minusDays(2))
        val v = StreakRules.evaluate(days, today)
        assertEquals(3, v.streak)
        assertEquals(2, v.freezesLeft)
        assertFalse(v.atRisk)
    }

    @Test
    fun oneMissedDayIsFrozenNotLost() {
        val days = setOf(today, today.minusDays(2), today.minusDays(3))
        val v = StreakRules.evaluate(days, today)
        assertEquals(3, v.streak)
        assertEquals(1, v.freezesLeft)
    }

    @Test
    fun twoConsecutiveMissesResetTheStreak() {
        val days = setOf(today.minusDays(3), today.minusDays(4))
        val v = StreakRules.evaluate(days, today)
        assertEquals(0, v.streak)
    }

    @Test
    fun todayStillOpenIsAtRiskNotBroken() {
        val days = setOf(today.minusDays(1), today.minusDays(2))
        val v = StreakRules.evaluate(days, today)
        assertEquals(2, v.streak)
        assertTrue(v.atRisk)
    }
}
