package com.mahmoud.englishjourney.data

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Spaced repetition for vocabulary. Deliberately simple and predictable:
 * a wrong answer brings the card back tomorrow, a right answer stretches the interval.
 */
object Srs {
    const val DAY_MS = 24L * 60L * 60L * 1000L

    data class State(
        val ease: Double = 2.5,
        val intervalDays: Int = 0,
        val reps: Int = 0,
        val lapses: Int = 0
    )

    fun review(state: State, correct: Boolean, now: Long): Pair<State, Long> {
        val next = if (correct) {
            val reps = state.reps + 1
            val interval = when (reps) {
                1 -> 1
                2 -> 3
                else -> max(1, (state.intervalDays * state.ease).roundToInt())
            }
            State(
                ease = min(2.8, state.ease + 0.05),
                intervalDays = interval,
                reps = reps,
                lapses = state.lapses
            )
        } else {
            State(
                ease = max(1.3, state.ease - 0.2),
                intervalDays = 1,
                reps = 0,
                lapses = state.lapses + 1
            )
        }
        return next to (now + next.intervalDays * DAY_MS)
    }
}
