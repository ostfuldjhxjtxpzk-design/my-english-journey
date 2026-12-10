package com.mahmoud.englishjourney

import com.mahmoud.englishjourney.data.Srs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SrsTest {

    private val now = 1_000_000_000_000L

    @Test
    fun `first correct answer comes back tomorrow`() {
        val (state, due) = Srs.review(Srs.State(), true, now)
        assertEquals(1, state.intervalDays)
        assertEquals(1, state.reps)
        assertEquals(now + Srs.DAY_MS, due)
    }

    @Test
    fun `second correct answer stretches to three days`() {
        val (state, _) = Srs.review(Srs.State(reps = 1, intervalDays = 1), true, now)
        assertEquals(3, state.intervalDays)
        assertEquals(2, state.reps)
    }

    @Test
    fun `later answers multiply by ease`() {
        val (state, _) = Srs.review(Srs.State(ease = 2.5, reps = 2, intervalDays = 3), true, now)
        assertEquals(8, state.intervalDays) // 3 * 2.5 rounded
        assertTrue(state.ease > 2.5)
    }

    @Test
    fun `wrong answer returns tomorrow and lowers ease`() {
        val (state, due) = Srs.review(Srs.State(ease = 2.5, reps = 4, intervalDays = 20), false, now)
        assertEquals(1, state.intervalDays)
        assertEquals(0, state.reps)
        assertEquals(1, state.lapses)
        assertTrue(state.ease < 2.5)
        assertEquals(now + Srs.DAY_MS, due)
    }

    @Test
    fun `ease never drops below the floor`() {
        var s = Srs.State(ease = 1.3)
        repeat(10) { s = Srs.review(s, false, now).first }
        assertEquals(1.3, s.ease, 0.0001)
    }

    @Test
    fun `ease never climbs above the ceiling`() {
        var s = Srs.State(ease = 2.79)
        repeat(10) { s = Srs.review(s, true, now).first }
        assertEquals(2.8, s.ease, 0.0001)
    }
}
