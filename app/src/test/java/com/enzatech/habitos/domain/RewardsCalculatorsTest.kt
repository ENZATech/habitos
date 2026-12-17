package com.enzatech.habitos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RewardsCalculatorsTest {
    @Test fun consecutiveSuccessfulDaysIncreaseStreak() {
        val result = StreakCalculator.recordSuccess(StreakState(3, 0, LocalDate.of(2026, 3, 10).toEpochDay()), LocalDate.of(2026, 3, 11))
        assertEquals(4, result.state.streak)
        assertFalse(result.freshStart)
    }
    @Test fun freezeTokenCoversMissedDay() {
        val result = StreakCalculator.recordSuccess(StreakState(5, 1, LocalDate.of(2026, 3, 10).toEpochDay()), LocalDate.of(2026, 3, 12))
        assertEquals(6, result.state.streak)
        assertEquals(0, result.state.freezeTokens)
    }
    @Test fun uncoveredMissStartsFreshStreak() {
        val result = StreakCalculator.recordSuccess(StreakState(5, 0, LocalDate.of(2026, 3, 10).toEpochDay()), LocalDate.of(2026, 3, 12))
        assertEquals(1, result.state.streak)
        assertTrue(result.freshStart)
    }
    @Test fun tokensEarnOnSevenDayMilestoneAndCapAtThree() {
        val result = StreakCalculator.recordSuccess(StreakState(6, 3, LocalDate.of(2026, 3, 10).toEpochDay()), LocalDate.of(2026, 3, 11))
        assertEquals(7, result.state.streak)
        assertEquals(3, result.state.freezeTokens)
    }
    @Test fun xpAndLevelsUsePlanValues() {
        assertEquals(10, XpCalculator.taskDone(false))
        assertEquals(20, XpCalculator.taskDone(true))
        assertEquals(15, XpCalculator.focusFinished())
        assertEquals(25, XpCalculator.routineFinished())
        assertEquals(2, XpCalculator.level(200))
    }
}
