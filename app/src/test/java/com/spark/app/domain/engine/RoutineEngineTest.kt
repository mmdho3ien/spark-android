package com.spark.app.domain.engine

import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.RoutineMode
import com.spark.app.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RoutineEngineTest {

    private val engine = RoutineEngine()
    private val today = LocalDate.of(2026, 12, 20)

    @Test
    fun `daily check and counter completions strictly award 0 direct XP`() {
        val checkRoutine = Routine(id = "r1", title = "Make bed", mode = RoutineMode.CHECK, targetCount = 1)
        val checkResult = engine.recordCompletion(checkRoutine, today)
        assertTrue(checkResult.newlyCompletedToday)
        assertEquals(0, checkResult.directXpAwarded)
        assertEquals(0, checkResult.milestoneXpAwarded)
        assertNull(checkResult.milestoneEvent)
        assertEquals(1, checkResult.updatedRoutine.miniStreak)

        // Counter routine: 2 steps needed
        val counterRoutine = Routine(id = "r2", title = "Brush teeth", mode = RoutineMode.COUNTER, targetCount = 2)
        val step1 = engine.recordCompletion(counterRoutine, today)
        assertFalse(step1.newlyCompletedToday)
        assertEquals(1, step1.updatedRoutine.currentCount)
        assertEquals(0, step1.directXpAwarded)

        val step2 = engine.recordCompletion(step1.updatedRoutine, today)
        assertTrue(step2.newlyCompletedToday)
        assertEquals(2, step2.updatedRoutine.currentCount)
        assertEquals(0, step2.directXpAwarded)
        assertEquals(1, step2.updatedRoutine.miniStreak)

        // Idempotent when already completed today
        val repeat = engine.recordCompletion(step2.updatedRoutine, today)
        assertFalse(repeat.newlyCompletedToday)
        assertEquals(1, repeat.updatedRoutine.miniStreak)
    }

    @Test
    fun `awards milestone XP and emits events at 14, 30, and 60 consecutive days without duplicates`() {
        val routine13 = Routine(id = "r1", title = "Read", miniStreak = 13, highestMilestoneAwarded = 0)
        val day14 = engine.recordCompletion(routine13, today)
        assertEquals(0, day14.directXpAwarded)
        assertEquals(RoutineEngine.MILESTONE_XP_REWARDS[14], day14.milestoneXpAwarded)
        assertNotNull(day14.milestoneEvent)
        assertEquals(14, day14.milestoneEvent?.milestoneDays)
        assertEquals(14, day14.updatedRoutine.highestMilestoneAwarded)

        val routine29 = day14.updatedRoutine.copy(isCompletedToday = false, currentCount = 0, miniStreak = 29)
        val day30 = engine.recordCompletion(routine29, today.plusDays(16))
        assertEquals(RoutineEngine.MILESTONE_XP_REWARDS[30], day30.milestoneXpAwarded)
        assertEquals(30, day30.milestoneEvent?.milestoneDays)
        assertEquals(30, day30.updatedRoutine.highestMilestoneAwarded)

        val routine59 = day30.updatedRoutine.copy(isCompletedToday = false, currentCount = 0, miniStreak = 59)
        val day60 = engine.recordCompletion(routine59, today.plusDays(46))
        assertEquals(RoutineEngine.MILESTONE_XP_REWARDS[60], day60.milestoneXpAwarded)
        assertEquals(60, day60.milestoneEvent?.milestoneDays)
        assertEquals(60, day60.updatedRoutine.highestMilestoneAwarded)

        // Re-reaching 14 after a reset does NOT re-award already claimed 14d milestone
        val resetRoutine = Routine(id = "r1", title = "Read", miniStreak = 13, highestMilestoneAwarded = 14)
        val reHit14 = engine.recordCompletion(resetRoutine, today)
        assertEquals(0, reHit14.milestoneXpAwarded)
        assertNull(reHit14.milestoneEvent)
    }

    @Test
    fun `7 full consistency days earns 1 routine freeze capped at 3`() {
        val completedRoutine = Routine(
            id = "r1",
            title = "Water",
            isCompletedToday = true,
            currentCount = 1,
            miniStreak = 6,
            lastCompletedDate = today,
        )
        val profile = UserProfile(uid = "u1", routineFreezes = 2, consecutiveRoutineDays = 6)

        val result = engine.rolloverDay(listOf(completedRoutine), profile, closedDate = today)
        assertEquals(1, result.routineFreezesEarned)
        assertEquals(3, result.updatedProfile.routineFreezes)
        assertEquals(0, result.updatedProfile.consecutiveRoutineDays)
        assertFalse(result.updatedRoutines.first().isCompletedToday)
        assertEquals(0, result.updatedRoutines.first().currentCount)
        assertEquals(6, result.updatedRoutines.first().miniStreak)

        // Cap at 3
        val capped = engine.rolloverDay(
            listOf(completedRoutine),
            profile.copy(routineFreezes = 3, consecutiveRoutineDays = 6),
            closedDate = today,
        )
        assertEquals(0, capped.routineFreezesEarned)
        assertEquals(3, capped.updatedProfile.routineFreezes)
    }

    @Test
    fun `rollover protects missed routine using shared freeze wallet and resets when empty`() {
        val r1 = Routine(id = "r1", title = "Morning Stretch", isCompletedToday = false, miniStreak = 10)
        val r2 = Routine(id = "r2", title = "Night Journal", isCompletedToday = false, miniStreak = 5)
        val profile = UserProfile(uid = "u1", routineFreezes = 1, consecutiveRoutineDays = 4)

        val result = engine.rolloverDay(listOf(r1, r2), profile, closedDate = today)

        // r1 is protected by the single available freeze; r2 resets to 0
        assertEquals(listOf("r1"), result.frozenRoutineIds)
        assertEquals(listOf("r2"), result.resetRoutineIds)
        assertEquals(10, result.updatedRoutines[0].miniStreak)
        assertEquals(0, result.updatedRoutines[1].miniStreak)
        assertEquals(0, result.updatedProfile.routineFreezes)
        assertEquals(0, result.updatedProfile.consecutiveRoutineDays)
    }
}
