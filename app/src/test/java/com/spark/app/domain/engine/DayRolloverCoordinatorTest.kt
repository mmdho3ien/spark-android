package com.spark.app.domain.engine

import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.ExamStatus
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DayRolloverCoordinatorTest {

    private val streakEngine = StreakEngine()
    private val routineEngine = RoutineEngine()
    private val weeklyQuestEngine = WeeklyQuestEngine()
    private val coordinator = DayRolloverCoordinator(
        streakEngine = streakEngine,
        routineEngine = routineEngine,
        weeklyQuestEngine = weeklyQuestEngine,
    )

    @Test
    fun `strictly idempotent when lastRolloverDate is today or in the future`() {
        val today = LocalDate.of(2026, 12, 20)
        val profile = UserProfile(uid = "u1", currentStreak = 5, mainFreezes = 2, lastRolloverDate = today)

        val sameDayPlan = coordinator.planRollover(
            DayRolloverInput(today = today, profile = profile),
        )
        assertFalse(sameDayPlan.didRollover)
        assertEquals(0, sameDayPlan.daysProcessed)
        assertEquals(profile, sameDayPlan.updatedProfile)

        val futurePlan = coordinator.planRollover(
            DayRolloverInput(today = today, profile = profile.copy(lastRolloverDate = today.plusDays(1))),
        )
        assertFalse(futurePlan.didRollover)
        assertEquals(0, futurePlan.daysProcessed)
    }

    @Test
    fun `multi-day gap processes missed days, consumes freezes then resets streak and routines`() {
        // User last opened app on Monday Dec 14 (missed Mon, Tue, Wed) and returns on Thu Dec 17
        val monday = LocalDate.of(2026, 12, 14)
        val thursday = LocalDate.of(2026, 12, 17)

        val profile = UserProfile(
            uid = "u1",
            currentStreak = 10,
            longestStreak = 10,
            mainFreezes = 2,
            routineFreezes = 1,
            consecutiveSparkDays = 4,
            consecutiveBlazeDays = 2,
            consecutiveRoutineDays = 5,
            lastRolloverDate = monday,
        )

        val routine = Routine(
            id = "r1",
            title = "Hydrate",
            isCompletedToday = false,
            currentCount = 0,
            miniStreak = 12,
            lastCompletedDate = monday.minusDays(1),
        )

        val plan = coordinator.planRollover(
            DayRolloverInput(
                today = thursday,
                profile = profile,
                dailyLogsByDate = emptyMap(),
                routines = listOf(routine),
                currentWeekCycle = weeklyQuestEngine.drawWeeklyCycle(monday),
            ),
        )

        assertTrue(plan.didRollover)
        assertEquals(3, plan.daysProcessed)
        assertEquals(thursday, plan.updatedProfile.lastRolloverDate)

        // Main streak: Mon -> FROZEN (1 left), Tue -> FROZEN (0 left), Wed -> NONE (streak reset to 0)
        assertEquals(2, plan.mainFreezesConsumed)
        assertEquals(0, plan.updatedProfile.mainFreezes)
        assertEquals(0, plan.updatedProfile.currentStreak)
        assertEquals(10, plan.updatedProfile.longestStreak)
        assertEquals(
            listOf(StreakState.FROZEN, StreakState.FROZEN, StreakState.NONE),
            plan.updatedDailyLogs.map { it.streakState },
        )

        // Routine: Mon -> protected by 1 Routine Freeze (miniStreak 12 preserved), Tue -> reset to 0, Wed -> stays 0
        assertEquals(1, plan.routineFreezesConsumed)
        assertEquals(0, plan.updatedProfile.routineFreezes)
        assertEquals(0, plan.updatedRoutines.first().miniStreak)
        assertFalse(plan.updatedRoutines.first().isCompletedToday)
        assertEquals(0, plan.updatedRoutines.first().currentCount)

        // Same week -> no new WeeklyQuestCycle needed
        assertNull(plan.newWeeklyQuestCycle)

        // Double-rollover with updated profile is strictly a no-op
        val secondRun = coordinator.planRollover(
            DayRolloverInput(
                today = thursday,
                profile = plan.updatedProfile,
                dailyLogsByDate = plan.updatedDailyLogs.associateBy { it.date },
                routines = plan.updatedRoutines,
                currentWeekCycle = weeklyQuestEngine.drawWeeklyCycle(monday),
            ),
        )
        assertFalse(secondRun.didRollover)
    }

    @Test
    fun `transitions past upcoming exams to AWAITING_SCORE and rotates Monday weekly quest cycle`() {
        val sunday = LocalDate.of(2026, 12, 20)
        val nextMonday = LocalDate.of(2026, 12, 21)
        val previousWeekMonday = LocalDate.of(2026, 12, 14)

        val profile = UserProfile(
            uid = "u1",
            currentStreak = 3,
            mainFreezes = 1,
            lastRolloverDate = sunday,
        )
        val sundayLog = DailyLog(
            date = sunday,
            tasksTotal = 2,
            tasksCompleted = 2,
            studyMinutesLogged = 40,
            streakState = StreakState.SPARK,
        )

        val exams = listOf(
            Exam(id = "e1", bookId = "b1", title = "Past Math", examDate = sunday, status = ExamStatus.UPCOMING),
            Exam(id = "e2", bookId = "b1", title = "Today Physics", examDate = nextMonday, status = ExamStatus.UPCOMING),
            Exam(id = "e3", bookId = "b1", title = "Future Bio", examDate = nextMonday.plusDays(3), status = ExamStatus.UPCOMING),
            Exam(id = "e4", bookId = "b1", title = "Archived", examDate = sunday.minusDays(5), status = ExamStatus.ARCHIVED),
        )

        val plan = coordinator.planRollover(
            DayRolloverInput(
                today = nextMonday,
                profile = profile,
                dailyLogsByDate = mapOf(sunday to sundayLog),
                exams = exams,
                currentWeekCycle = weeklyQuestEngine.drawWeeklyCycle(previousWeekMonday),
            ),
        )

        assertTrue(plan.didRollover)
        assertEquals(1, plan.daysProcessed)
        assertEquals(3, plan.updatedProfile.currentStreak)
        assertEquals(1, plan.updatedProfile.mainFreezes)

        // Only e1 (examDate < today) transitions to AWAITING_SCORE
        assertEquals(1, plan.updatedExams.size)
        assertEquals("e1", plan.updatedExams.first().id)
        assertEquals(ExamStatus.AWAITING_SCORE, plan.updatedExams.first().status)

        // New Monday cycle is generated
        assertNotNull(plan.newWeeklyQuestCycle)
        assertEquals(nextMonday, plan.newWeeklyQuestCycle?.weekStartDate)
        assertEquals(3, plan.newWeeklyQuestCycle?.quests?.size)
    }

    @Test
    fun `first launch with null lastRolloverDate initializes date and weekly quests without penalizing streak`() {
        val today = LocalDate.of(2026, 12, 20)
        val profile = UserProfile(uid = "u1", currentStreak = 0, mainFreezes = 1, lastRolloverDate = null)

        val plan = coordinator.planRollover(
            DayRolloverInput(
                today = today,
                profile = profile,
                currentWeekCycle = null,
            ),
        )

        assertTrue(plan.didRollover)
        assertEquals(0, plan.daysProcessed)
        assertEquals(today, plan.updatedProfile.lastRolloverDate)
        assertEquals(1, plan.updatedProfile.mainFreezes)
        assertNotNull(plan.newWeeklyQuestCycle)
        assertEquals(LocalDate.of(2026, 12, 14), plan.newWeeklyQuestCycle?.weekStartDate)
    }
}
