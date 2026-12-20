package com.spark.app.domain.engine

import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.RoutineMode
import com.spark.app.domain.model.UserProfile
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Emitted when a routine crosses a consistency milestone (14, 30, or 60 consecutive days).
 */
data class RoutineMilestoneEvent(
    val routineId: String,
    val routineTitle: String,
    val milestoneDays: Int,
    val xpAwarded: Int,
)

/**
 * Result of recording a check-off or counter increment on a daily routine.
 * [directXpAwarded] is strictly `0` per Spark's anti-XP-farming rule.
 */
data class RoutineCompletionResult(
    val updatedRoutine: Routine,
    val newlyCompletedToday: Boolean,
    val directXpAwarded: Int = 0,
    val milestoneXpAwarded: Int = 0,
    val milestoneEvent: RoutineMilestoneEvent? = null,
)

/**
 * Result of rolling over all daily routines for a closed calendar day.
 */
data class RoutineDayRolloverResult(
    val updatedRoutines: List<Routine>,
    val updatedProfile: UserProfile,
    val frozenRoutineIds: List<String>,
    val resetRoutineIds: List<String>,
    val routineFreezesEarned: Int,
)

/**
 * Pure domain engine for Everyday Routines:
 * - Awards **0 direct XP** for daily check-offs.
 * - Awards milestone XP and emits [RoutineMilestoneEvent] at 14, 30, and 60 consecutive days.
 * - Manages the Shared Routine Freeze Wallet (cap 3, earns +1 per 7 consistent days)
 *   and protects missed routines on day rollover.
 */
@Singleton
class RoutineEngine @Inject constructor() {

    /**
     * Records a completion step for a `CHECK` or `COUNTER` routine on [today].
     * Idempotent if the routine is already completed today.
     */
    fun recordCompletion(
        routine: Routine,
        today: LocalDate,
    ): RoutineCompletionResult {
        if (routine.isCompletedToday) {
            return RoutineCompletionResult(
                updatedRoutine = routine,
                newlyCompletedToday = false,
                directXpAwarded = DAILY_COMPLETION_XP,
                milestoneXpAwarded = 0,
                milestoneEvent = null,
            )
        }

        val target = routine.targetCount.coerceAtLeast(1)
        val nextCount = when (routine.mode) {
            RoutineMode.CHECK -> target
            RoutineMode.COUNTER -> (routine.currentCount + 1).coerceAtMost(target)
        }
        val completedNow = nextCount >= target

        if (!completedNow) {
            return RoutineCompletionResult(
                updatedRoutine = routine.copy(
                    currentCount = nextCount,
                    isCompletedToday = false,
                ),
                newlyCompletedToday = false,
                directXpAwarded = DAILY_COMPLETION_XP,
                milestoneXpAwarded = 0,
                milestoneEvent = null,
            )
        }

        val newMiniStreak = routine.miniStreak + 1
        val crossedMilestone = MILESTONE_THRESHOLDS
            .filter { milestone -> newMiniStreak >= milestone && milestone > routine.highestMilestoneAwarded }
            .maxOrNull()

        val milestoneXp = crossedMilestone?.let { MILESTONE_XP_REWARDS[it] } ?: 0
        val newHighestMilestone = crossedMilestone ?: routine.highestMilestoneAwarded
        val milestoneEvent = crossedMilestone?.let { days ->
            RoutineMilestoneEvent(
                routineId = routine.id,
                routineTitle = routine.title,
                milestoneDays = days,
                xpAwarded = milestoneXp,
            )
        }

        return RoutineCompletionResult(
            updatedRoutine = routine.copy(
                currentCount = nextCount,
                isCompletedToday = true,
                miniStreak = newMiniStreak,
                lastCompletedDate = today,
                highestMilestoneAwarded = newHighestMilestone,
            ),
            newlyCompletedToday = true,
            directXpAwarded = DAILY_COMPLETION_XP,
            milestoneXpAwarded = milestoneXp,
            milestoneEvent = milestoneEvent,
        )
    }

    /**
     * Evaluates a single closed calendar day for all routines:
     * - Completed routines retain their `miniStreak`.
     * - Missed routines with `miniStreak > 0` consume `1` Shared Routine Freeze when available
     *   to preserve `miniStreak`; otherwise `miniStreak` resets to `0`.
     * - All routines reset `currentCount = 0` and `isCompletedToday = false` for the new day.
     * - Full consistency across all routines without freeze earns `+1` Routine Freeze every 7 days (cap 3).
     */
    fun rolloverDay(
        routines: List<Routine>,
        profile: UserProfile,
        closedDate: LocalDate,
    ): RoutineDayRolloverResult {
        if (routines.isEmpty()) {
            return RoutineDayRolloverResult(
                updatedRoutines = emptyList(),
                updatedProfile = profile,
                frozenRoutineIds = emptyList(),
                resetRoutineIds = emptyList(),
                routineFreezesEarned = 0,
            )
        }

        var availableFreezes = profile.routineFreezes.coerceIn(0, MAX_ROUTINE_FREEZES)
        var allCompletedWithoutFreeze = true
        val frozenIds = mutableListOf<String>()
        val resetIds = mutableListOf<String>()

        val rolledRoutines = routines.map { routine ->
            val wasCompleted = routine.isCompletedToday || routine.lastCompletedDate == closedDate
            if (wasCompleted) {
                routine.copy(
                    currentCount = 0,
                    isCompletedToday = false,
                )
            } else {
                allCompletedWithoutFreeze = false
                if (routine.miniStreak > 0 && availableFreezes > 0) {
                    availableFreezes -= 1
                    frozenIds.add(routine.id)
                    routine.copy(
                        currentCount = 0,
                        isCompletedToday = false,
                    )
                } else {
                    if (routine.miniStreak > 0) {
                        resetIds.add(routine.id)
                    }
                    routine.copy(
                        currentCount = 0,
                        isCompletedToday = false,
                        miniStreak = 0,
                    )
                }
            }
        }

        var nextConsecutiveDays = if (allCompletedWithoutFreeze) {
            profile.consecutiveRoutineDays + 1
        } else {
            0
        }

        var freezesEarned = 0
        if (nextConsecutiveDays >= ROUTINE_FREEZE_INTERVAL_DAYS) {
            val beforeCap = availableFreezes
            availableFreezes = (availableFreezes + 1).coerceAtMost(MAX_ROUTINE_FREEZES)
            freezesEarned = (availableFreezes - beforeCap).coerceAtLeast(0)
            nextConsecutiveDays = 0
        }

        return RoutineDayRolloverResult(
            updatedRoutines = rolledRoutines,
            updatedProfile = profile.copy(
                routineFreezes = availableFreezes,
                consecutiveRoutineDays = nextConsecutiveDays,
            ),
            frozenRoutineIds = frozenIds,
            resetRoutineIds = resetIds,
            routineFreezesEarned = freezesEarned,
        )
    }

    companion object {
        const val DAILY_COMPLETION_XP = 0
        const val MAX_ROUTINE_FREEZES = 3
        const val ROUTINE_FREEZE_INTERVAL_DAYS = 7

        val MILESTONE_THRESHOLDS: List<Int> = listOf(14, 30, 60)
        val MILESTONE_XP_REWARDS: Map<Int, Int> = mapOf(
            14 to 100,
            30 to 250,
            60 to 600,
        )
    }
}
