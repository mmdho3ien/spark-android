package com.spark.app.domain.engine

import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreakEngineTest {

    private val engine = StreakEngine()

    @Test
    fun `spark requires at least 1 task, 50 percent completion, and 30 study minutes`() {
        assertEquals(StreakState.NONE, engine.evaluateDailyState(tasksTotal = 0, tasksCompleted = 0, studyMinutesLogged = 60))
        assertEquals(StreakState.NONE, engine.evaluateDailyState(tasksTotal = 2, tasksCompleted = 1, studyMinutesLogged = 29))
        assertEquals(StreakState.NONE, engine.evaluateDailyState(tasksTotal = 3, tasksCompleted = 1, studyMinutesLogged = 45))
        assertEquals(StreakState.SPARK, engine.evaluateDailyState(tasksTotal = 2, tasksCompleted = 1, studyMinutesLogged = 30))
        assertEquals(StreakState.SPARK, engine.evaluateDailyState(tasksTotal = 1, tasksCompleted = 1, studyMinutesLogged = 30))
    }

    @Test
    fun `blaze enforces strict minimum floor of 3 tasks even at 100 percent completion`() {
        // 2/2 = 100% and 120 study minutes MUST remain SPARK, not BLAZE
        assertEquals(StreakState.SPARK, engine.evaluateDailyState(tasksTotal = 2, tasksCompleted = 2, studyMinutesLogged = 120))
        assertEquals(StreakState.SPARK, engine.evaluateDailyState(tasksTotal = 1, tasksCompleted = 1, studyMinutesLogged = 180))

        // 3 tasks with >= 80% and >= 90m triggers BLAZE
        assertEquals(StreakState.BLAZE, engine.evaluateDailyState(tasksTotal = 3, tasksCompleted = 3, studyMinutesLogged = 90))
        assertEquals(StreakState.BLAZE, engine.evaluateDailyState(tasksTotal = 5, tasksCompleted = 4, studyMinutesLogged = 90))
        // 3/4 = 75% < 80% stays SPARK
        assertEquals(StreakState.SPARK, engine.evaluateDailyState(tasksTotal = 4, tasksCompleted = 3, studyMinutesLogged = 120))
        // 89 minutes < 90m stays SPARK
        assertEquals(StreakState.SPARK, engine.evaluateDailyState(tasksTotal = 3, tasksCompleted = 3, studyMinutesLogged = 89))
    }

    @Test
    fun `7 consecutive spark days without freeze awards 1 main freeze capped at 3`() {
        var profile = UserProfile(uid = "u1", mainFreezes = 0, currentStreak = 0)
        repeat(6) {
            val result = engine.recordQualifiedDay(profile, StreakState.SPARK)
            assertEquals(0, result.freezesEarned)
            profile = result.updatedProfile
        }
        assertEquals(6, profile.consecutiveSparkDays)
        assertEquals(0, profile.mainFreezes)

        val day7 = engine.recordQualifiedDay(profile, StreakState.SPARK)
        assertEquals(1, day7.freezesEarned)
        assertEquals(1, day7.updatedProfile.mainFreezes)
        assertEquals(0, day7.updatedProfile.consecutiveSparkDays)
        assertEquals(7, day7.updatedProfile.currentStreak)
        assertEquals(7, day7.updatedProfile.longestStreak)

        // Cap at 3
        val capped = engine.recordQualifiedDay(
            profile = day7.updatedProfile.copy(mainFreezes = 3, consecutiveSparkDays = 6),
            qualifiedState = StreakState.SPARK,
        )
        assertEquals(0, capped.freezesEarned)
        assertEquals(3, capped.updatedProfile.mainFreezes)
    }

    @Test
    fun `7 consecutive blaze days without freeze awards 2 main freezes capped at 3`() {
        var profile = UserProfile(uid = "u1", mainFreezes = 0)
        repeat(6) {
            profile = engine.recordQualifiedDay(profile, StreakState.BLAZE).updatedProfile
        }
        assertEquals(6, profile.consecutiveBlazeDays)

        val day7 = engine.recordQualifiedDay(profile, StreakState.BLAZE)
        assertEquals(2, day7.freezesEarned)
        assertEquals(2, day7.updatedProfile.mainFreezes)
        assertEquals(0, day7.updatedProfile.consecutiveBlazeDays)
        assertEquals(0, day7.updatedProfile.consecutiveSparkDays)

        // Starting at 2 freezes + 2 earned caps at 3 (only +1 net added)
        val capped = engine.recordQualifiedDay(
            profile = day7.updatedProfile.copy(mainFreezes = 2, consecutiveBlazeDays = 6, consecutiveSparkDays = 6),
            qualifiedState = StreakState.BLAZE,
        )
        assertEquals(1, capped.freezesEarned)
        assertEquals(3, capped.updatedProfile.mainFreezes)
    }

    @Test
    fun `spark day resets consecutive blaze counter while advancing spark counter`() {
        val profile = UserProfile(uid = "u1", consecutiveSparkDays = 4, consecutiveBlazeDays = 4)
        val result = engine.recordQualifiedDay(profile, StreakState.SPARK)
        assertEquals(5, result.updatedProfile.consecutiveSparkDays)
        assertEquals(0, result.updatedProfile.consecutiveBlazeDays)
    }

    @Test
    fun `missed day consumes main freeze when available and preserves streak`() {
        val date = LocalDate.of(2026, 12, 18)
        val profile = UserProfile(
            uid = "u1",
            currentStreak = 12,
            longestStreak = 12,
            mainFreezes = 2,
            consecutiveSparkDays = 5,
            consecutiveBlazeDays = 3,
        )

        val result = engine.evaluateClosedDayRollover(profile, date, existingLog = null)
        assertTrue(result.freezeConsumed)
        assertFalse(result.streakReset)
        assertEquals(StreakState.FROZEN, result.updatedLog.streakState)
        assertEquals(12, result.updatedProfile.currentStreak)
        assertEquals(1, result.updatedProfile.mainFreezes)
        assertEquals(0, result.updatedProfile.consecutiveSparkDays)
        assertEquals(0, result.updatedProfile.consecutiveBlazeDays)
    }

    @Test
    fun `missed day without freeze resets current streak to 0`() {
        val date = LocalDate.of(2026, 12, 18)
        val profile = UserProfile(
            uid = "u1",
            currentStreak = 9,
            longestStreak = 15,
            mainFreezes = 0,
            consecutiveSparkDays = 4,
            consecutiveBlazeDays = 2,
        )

        val result = engine.evaluateClosedDayRollover(profile, date, existingLog = null)
        assertFalse(result.freezeConsumed)
        assertTrue(result.streakReset)
        assertEquals(StreakState.NONE, result.updatedLog.streakState)
        assertEquals(0, result.updatedProfile.currentStreak)
        assertEquals(15, result.updatedProfile.longestStreak)
        assertEquals(0, result.updatedProfile.consecutiveSparkDays)
        assertEquals(0, result.updatedProfile.consecutiveBlazeDays)
    }

    @Test
    fun `missed day with zero active streak does not waste a main freeze`() {
        val date = LocalDate.of(2026, 12, 18)
        val profile = UserProfile(uid = "u1", currentStreak = 0, mainFreezes = 2)

        val result = engine.evaluateClosedDayRollover(profile, date, existingLog = null)
        assertFalse(result.freezeConsumed)
        assertFalse(result.streakReset)
        assertEquals(2, result.updatedProfile.mainFreezes)
        assertEquals(StreakState.NONE, result.updatedLog.streakState)
    }

    @Test
    fun `already settled spark day is preserved idempotently during rollover`() {
        val date = LocalDate.of(2026, 12, 18)
        val profile = UserProfile(uid = "u1", currentStreak = 5, mainFreezes = 1)
        val log = DailyLog(
            date = date,
            studyMinutesLogged = 45,
            tasksTotal = 2,
            tasksCompleted = 2,
            streakState = StreakState.SPARK,
        )

        val result = engine.evaluateClosedDayRollover(profile, date, existingLog = log)
        assertFalse(result.freezeConsumed)
        assertFalse(result.streakReset)
        assertEquals(5, result.updatedProfile.currentStreak)
        assertEquals(1, result.updatedProfile.mainFreezes)
    }
}
