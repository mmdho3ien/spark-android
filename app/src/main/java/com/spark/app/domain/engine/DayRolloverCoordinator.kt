package com.spark.app.domain.engine

import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.ExamStatus
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.model.WeeklyQuestCycle
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure snapshot of all domain state required to plan an idempotent day rollover.
 */
data class DayRolloverInput(
    val today: LocalDate,
    val profile: UserProfile,
    val dailyLogsByDate: Map<LocalDate, DailyLog> = emptyMap(),
    val routines: List<Routine> = emptyList(),
    val exams: List<Exam> = emptyList(),
    val currentWeekCycle: WeeklyQuestCycle? = null,
    val questSeedSalt: Long = 0L,
)

/**
 * Pure, atomic mutation plan produced by [DayRolloverCoordinator].
 * Committed as a single Firestore `WriteBatch` by the data layer.
 */
data class DayRolloverPlan(
    val didRollover: Boolean,
    val daysProcessed: Int,
    val updatedProfile: UserProfile,
    val updatedDailyLogs: List<DailyLog> = emptyList(),
    val updatedRoutines: List<Routine> = emptyList(),
    val updatedExams: List<Exam> = emptyList(),
    val newWeeklyQuestCycle: WeeklyQuestCycle? = null,
    val mainFreezesConsumed: Int = 0,
    val routineFreezesConsumed: Int = 0,
) {
    companion object {
        fun noOp(profile: UserProfile): DayRolloverPlan = DayRolloverPlan(
            didRollover = false,
            daysProcessed = 0,
            updatedProfile = profile,
        )
    }
}

/**
 * Pure, strictly idempotent Day Rollover planner (zero Android or Firebase dependencies).
 *
 * Handles:
 * - Idempotency guard (`lastRolloverDate >= today` -> no-op).
 * - Multi-day gaps (iterates each closed calendar day chronologically from `lastRolloverDate`
 *   through `today.minusDays(1)`).
 * - Daily streak rollover & Main Freeze consumption via [StreakEngine].
 * - Daily routine reset, mini-streak preservation via Shared Routine Freeze Wallet,
 *   and 7-day Routine Freeze rewards via [RoutineEngine].
 * - Transitioning past `UPCOMING` exams (`today > examDate`) to `AWAITING_SCORE`.
 * - Rotating the Monday [WeeklyQuestCycle] via [WeeklyQuestEngine].
 * - Updating `profile.lastRolloverDate = today` in the same atomic plan.
 */
@Singleton
class DayRolloverCoordinator @Inject constructor(
    private val streakEngine: StreakEngine,
    private val routineEngine: RoutineEngine,
    private val weeklyQuestEngine: WeeklyQuestEngine,
) {

    fun planRollover(input: DayRolloverInput): DayRolloverPlan {
        val today = input.today
        val lastRollover = input.profile.lastRolloverDate

        // Strict idempotency guard: if already rolled over for today (or a future date), do nothing.
        if (lastRollover != null && !lastRollover.isBefore(today)) {
            return DayRolloverPlan.noOp(input.profile)
        }

        var workingProfile = input.profile
        var workingRoutines = input.routines
        val updatedLogs = mutableListOf<DailyLog>()
        var daysProcessed = 0
        var mainFreezesConsumed = 0
        var routineFreezesConsumed = 0

        if (lastRollover != null) {
            var cursorDate: LocalDate = lastRollover
            while (cursorDate.isBefore(today)) {
                val streakResult = streakEngine.evaluateClosedDayRollover(
                    profile = workingProfile,
                    closedDate = cursorDate,
                    existingLog = input.dailyLogsByDate[cursorDate],
                )
                workingProfile = streakResult.updatedProfile
                updatedLogs.add(streakResult.updatedLog)
                if (streakResult.freezeConsumed) {
                    mainFreezesConsumed += 1
                }

                val routineResult = routineEngine.rolloverDay(
                    routines = workingRoutines,
                    profile = workingProfile,
                    closedDate = cursorDate,
                )
                workingRoutines = routineResult.updatedRoutines
                workingProfile = routineResult.updatedProfile
                routineFreezesConsumed += routineResult.frozenRoutineIds.size

                daysProcessed += 1
                cursorDate = cursorDate.plusDays(1)
            }
        }

        // Transition past UPCOMING exams (today > examDate) to AWAITING_SCORE.
        val transitionedExams = input.exams
            .filter { exam -> exam.status == ExamStatus.UPCOMING && today.isAfter(exam.examDate) }
            .map { exam -> exam.copy(status = ExamStatus.AWAITING_SCORE) }

        // Ensure a WeeklyQuestCycle exists for the current Monday week.
        val currentWeekMonday = weeklyQuestEngine.weekStartFor(today)
        val newCycle = if (
            input.currentWeekCycle == null ||
            input.currentWeekCycle.weekStartDate != currentWeekMonday
        ) {
            weeklyQuestEngine.drawWeeklyCycle(
                weekStartDate = currentWeekMonday,
                seedSalt = input.questSeedSalt,
            )
        } else {
            null
        }

        val routinesToPersist = if (daysProcessed > 0) workingRoutines else emptyList()

        return DayRolloverPlan(
            didRollover = true,
            daysProcessed = daysProcessed,
            updatedProfile = workingProfile.copy(lastRolloverDate = today),
            updatedDailyLogs = updatedLogs,
            updatedRoutines = routinesToPersist,
            updatedExams = transitionedExams,
            newWeeklyQuestCycle = newCycle,
            mainFreezesConsumed = mainFreezesConsumed,
            routineFreezesConsumed = routineFreezesConsumed,
        )
    }
}
