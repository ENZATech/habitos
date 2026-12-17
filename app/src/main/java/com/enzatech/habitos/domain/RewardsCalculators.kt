package com.enzatech.habitos.domain

import java.time.LocalDate

data class StreakState(val streak: Int = 0, val freezeTokens: Int = 0, val lastSuccessEpochDay: Long? = null)
data class StreakUpdate(val state: StreakState, val freshStart: Boolean)

object StreakCalculator {
    fun recordSuccess(state: StreakState, day: LocalDate): StreakUpdate {
        val epoch = day.toEpochDay()
        val last = state.lastSuccessEpochDay
        if (last == epoch) return StreakUpdate(state, false)
        if (last == null || epoch < last) return StreakUpdate(StreakState(1, state.freezeTokens.coerceIn(0, 3), epoch), false)
        val missed = (epoch - last - 1).toInt().coerceAtLeast(0)
        val tokensUsed = minOf(missed, state.freezeTokens)
        val reset = missed > tokensUsed
        val streak = if (reset) 1 else state.streak + 1
        val earned = if (streak > 0 && streak % 7 == 0) 1 else 0
        val tokens = (state.freezeTokens - tokensUsed + earned).coerceIn(0, 3)
        return StreakUpdate(StreakState(streak, tokens, epoch), reset)
    }
}

object XpCalculator {
    fun taskDone(isBig3: Boolean) = 10 + if (isBig3) 10 else 0
    fun focusFinished() = 15
    fun routineFinished() = 25
    fun level(xp: Int) = 1 + xp.coerceAtLeast(0) / 200
}
