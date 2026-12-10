package com.mahmoud.englishjourney.data

import java.time.LocalDate

data class StreakView(
    val streak: Int = 0,
    val freezesLeft: Int = StreakRules.FREEZES_PER_WEEK,
    val atRisk: Boolean = false,
    val best: Int = 0,
    val totalSessions: Int = 0
)

/**
 * The streak as the spec allows it: two free freeze days a week, applied automatically, never
 * purchasable, reset only after two consecutive missed days, and it unlocks nothing.
 */
object StreakRules {

    const val FREEZES_PER_WEEK = 2

    fun evaluate(
        days: Set<LocalDate>,
        today: LocalDate,
        best: Int = 0,
        totalSessions: Int = 0
    ): StreakView {
        var streak = 0
        var misses = 0
        var freezesUsed = 0
        var cursor = today
        var stop = false
        while (!stop) {
            when {
                days.contains(cursor) -> {
                    streak++
                    misses = 0
                }
                cursor == today -> Unit // today is still open: it neither extends nor breaks anything
                else -> {
                    // A missed day only costs a freeze if the streak actually resumes after it.
                    val resumes = days.any { it < cursor }
                    if (!resumes) {
                        stop = true
                    } else {
                        misses++
                        if (misses >= 2 || freezesUsed >= FREEZES_PER_WEEK) {
                            stop = true
                        } else {
                            freezesUsed++
                        }
                    }
                }
            }
            cursor = cursor.minusDays(1)
            if (cursor < today.minusDays(400)) stop = true
            if (streak == 0 && cursor < today.minusDays(1)) stop = true
        }
        return StreakView(
            streak = streak,
            freezesLeft = (FREEZES_PER_WEEK - freezesUsed).coerceAtLeast(0),
            atRisk = streak > 0 && !days.contains(today),
            best = maxOf(best, streak),
            totalSessions = totalSessions
        )
    }
}
