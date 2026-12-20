package com.spark.app.domain.engine

import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.UserProfile
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Snapshot of today's live progress toward Spark and Blaze streak thresholds.
 */
data class StreakProgressSnapshot(
    val state: StreakState,
    val taskCompletionRatio: Float,
    val sparkTaskProgress: Float,
    val sparkStudyProgress: Float,
    val blazeTaskProgress: Float,
    val blazeStudyProgress: Float,
    val meetsBlazeTaskFloor: Boolean,
)

/**
 * Result of crediting a qualified Spark or Blaze day to [UserProfile].
 */
data class QualifiedDayStreakResult(
    val updatedProfile: UserProfile,
    val freezesEarned: Int,
)

/**
 * Result of evaluating a closed calendar day during midnight rollover.
 */
data class ClosedDayStreakRolloverResult(
    val updatedProfile: UserProfile,
    val updatedLog: DailyLog,
    val freezeConsumed: Boolean,
    val streakReset: Boolean,
    val freezesEarned: Int,
)

/**
 * Pure domain engine governing Spark's dual-tier streak system (`Spark` vs `Blaze`),
 * 7-day no-freeze Main Freeze rewards (cap 3), and missed-day freeze consumption.
 */
@Singleton
class StreakEngine @Inject constructor() {

    /**
     * Evaluates whether the given day's task and study metrics qualify for
     * [StreakState.BLAZE], [StreakState.SPARK], or [StreakState.NONE].
     */
    fun evaluateDailyState(
        tasksTotal: Int,
        tasksCompleted: Int,
        studyMinutesLogged: Int,
    ): StreakState {
        if (tasksTotal <= 0 || studyMinutesLogged < SPARK_MIN_STUDY_MINUTES) {
            return StreakState.NONE
        }
        val safeCompleted = tasksCompleted.coerceIn(0, tasksTotal)
        val completionRatio = safeCompleted.toDouble() / tasksTotal.toDouble()

        val qualifiesBlaze = tasksTotal >= BLAZE_MIN_TASKS &&
            completionRatio >= BLAZE_TASK_RATIO &&
            studyMinutesLogged >= BLAZE_MIN_STUDY_MINUTES
        if (qualifiesBlaze) {
            return StreakState.BLAZE
        }

        val qualifiesSpark = tasksTotal >= SPARK_MIN_TASKS &&
            completionRatio >= SPARK_TASK_RATIO &&
            studyMinutesLogged >= SPARK_MIN_STUDY_MINUTES
        return if (qualifiesSpark) StreakState.SPARK else StreakState.NONE
    }

    fun evaluateDailyState(log: DailyLog): StreakState =
        evaluateDailyState(
            tasksTotal = log.tasksTotal,
            tasksCompleted = log.tasksCompleted,
            studyMinutesLogged = log.studyMinutesLogged,
        )

    /**
     * Computes normalized progress metrics (`0f..1f`) toward Spark and Blaze thresholds.
     */
    fun evaluateProgress(
        tasksTotal: Int,
        tasksCompleted: Int,
        studyMinutesLogged: Int,
    ): StreakProgressSnapshot {
        val safeTotal = tasksTotal.coerceAtLeast(0)
        val safeCompleted = tasksCompleted.coerceIn(0, safeTotal)
        val safeMinutes = studyMinutesLogged.coerceAtLeast(0)
        val ratio = if (safeTotal > 0) safeCompleted.toFloat() / safeTotal.toFloat() else 0f

        val state = evaluateDailyState(
            tasksTotal = safeTotal,
            tasksCompleted = safeCompleted,
            studyMinutesLogged = safeMinutes,
        )
        return StreakProgressSnapshot(
            state = state,
            taskCompletionRatio = ratio,
            sparkTaskProgress = (ratio / SPARK_TASK_RATIO.toFloat()).coerceIn(0f, 1f),
            sparkStudyProgress = (safeMinutes.toFloat() / SPARK_MIN_STUDY_MINUTES.toFloat()).coerceIn(0f, 1f),
            blazeTaskProgress = if (safeTotal >= BLAZE_MIN_TASKS) {
                (ratio / BLAZE_TASK_RATIO.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            },
            blazeStudyProgress = (safeMinutes.toFloat() / BLAZE_MIN_STUDY_MINUTES.toFloat()).coerceIn(0f, 1f),
            meetsBlazeTaskFloor = safeTotal >= BLAZE_MIN_TASKS,
        )
    }

    /**
     * Credits a newly qualified [StreakState.SPARK] or [StreakState.BLAZE] day to [profile],
     * advancing `currentStreak`, `longestStreak`, and consecutive no-freeze counters.
     *
     * - 7 consecutive Spark+ days without freeze -> `+1` Main Freeze (cap [MAX_MAIN_FREEZES]).
     * - 7 consecutive Blaze days without freeze -> `+2` Main Freezes (cap [MAX_MAIN_FREEZES]).
     */
    fun recordQualifiedDay(
        profile: UserProfile,
        qualifiedState: StreakState,
    ): QualifiedDayStreakResult {
        if (qualifiedState != StreakState.SPARK && qualifiedState != StreakState.BLAZE) {
            return QualifiedDayStreakResult(updatedProfile = profile, freezesEarned = 0)
        }

        val newStreak = profile.currentStreak + 1
        val newLongest = maxOf(profile.longestStreak, newStreak)

        var nextSparkDays = profile.consecutiveSparkDays + 1
        var nextBlazeDays = if (qualifiedState == StreakState.BLAZE) {
            profile.consecutiveBlazeDays + 1
        } else {
            0
        }

        val rawFreezesEarned = when {
            nextBlazeDays >= FREEZE_REWARD_INTERVAL_DAYS -> {
                nextBlazeDays = 0
                nextSparkDays = 0
                BLAZE_7_DAY_FREEZE_REWARD
            }
            nextSparkDays >= FREEZE_REWARD_INTERVAL_DAYS -> {
                nextSparkDays = 0
                SPARK_7_DAY_FREEZE_REWARD
            }
            else -> 0
        }

        val newMainFreezes = (profile.mainFreezes + rawFreezesEarned).coerceAtMost(MAX_MAIN_FREEZES)
        val actualFreezesAdded = (newMainFreezes - profile.mainFreezes).coerceAtLeast(0)

        return QualifiedDayStreakResult(
            updatedProfile = profile.copy(
                currentStreak = newStreak,
                longestStreak = newLongest,
                mainFreezes = newMainFreezes,
                consecutiveSparkDays = nextSparkDays,
                consecutiveBlazeDays = nextBlazeDays,
            ),
            freezesEarned = actualFreezesAdded,
        )
    }

    /**
     * Evaluates a single closed calendar day during day rollover.
     *
     * - If the day is already settled as `SPARK`, `BLAZE`, or `FROZEN`, preserves state idempotently.
     * - If metrics qualify (`SPARK`/`BLAZE`) but were not yet settled, settles the day.
     * - Otherwise treats the day as missed: consumes `1` Main Freeze if `currentStreak > 0`
     *   and `mainFreezes > 0` (marking the day `FROZEN` and resetting consecutive no-freeze counters),
     *   or resets `currentStreak = 0` and both consecutive counters.
     */
    fun evaluateClosedDayRollover(
        profile: UserProfile,
        closedDate: LocalDate,
        existingLog: DailyLog?,
    ): ClosedDayStreakRolloverResult {
        val baseLog = existingLog ?: DailyLog(date = closedDate)

        if (baseLog.streakState == StreakState.SPARK ||
            baseLog.streakState == StreakState.BLAZE ||
            baseLog.streakState == StreakState.FROZEN
        ) {
            return ClosedDayStreakRolloverResult(
                updatedProfile = profile,
                updatedLog = baseLog,
                freezeConsumed = false,
                streakReset = false,
                freezesEarned = 0,
            )
        }

        val evaluatedState = evaluateDailyState(baseLog)
        if (evaluatedState == StreakState.SPARK || evaluatedState == StreakState.BLAZE) {
            val qualifiedResult = recordQualifiedDay(profile, evaluatedState)
            return ClosedDayStreakRolloverResult(
                updatedProfile = qualifiedResult.updatedProfile,
                updatedLog = baseLog.copy(streakState = evaluatedState),
                freezeConsumed = false,
                streakReset = false,
                freezesEarned = qualifiedResult.freezesEarned,
            )
        }

        // Missed day
        return if (profile.currentStreak > 0 && profile.mainFreezes > 0) {
            ClosedDayStreakRolloverResult(
                updatedProfile = profile.copy(
                    mainFreezes = profile.mainFreezes - 1,
                    consecutiveSparkDays = 0,
                    consecutiveBlazeDays = 0,
                ),
                updatedLog = baseLog.copy(streakState = StreakState.FROZEN),
                freezeConsumed = true,
                streakReset = false,
                freezesEarned = 0,
            )
        } else {
            ClosedDayStreakRolloverResult(
                updatedProfile = profile.copy(
                    currentStreak = 0,
                    consecutiveSparkDays = 0,
                    consecutiveBlazeDays = 0,
                ),
                updatedLog = baseLog.copy(streakState = StreakState.NONE),
                freezeConsumed = false,
                streakReset = profile.currentStreak > 0,
                freezesEarned = 0,
            )
        }
    }

    companion object {
        const val SPARK_MIN_TASKS = 1
        const val SPARK_TASK_RATIO = 0.50
        const val SPARK_MIN_STUDY_MINUTES = 30

        const val BLAZE_MIN_TASKS = 3
        const val BLAZE_TASK_RATIO = 0.80
        const val BLAZE_MIN_STUDY_MINUTES = 90

        const val MAX_MAIN_FREEZES = 3
        const val FREEZE_REWARD_INTERVAL_DAYS = 7
        const val SPARK_7_DAY_FREEZE_REWARD = 1
        const val BLAZE_7_DAY_FREEZE_REWARD = 2
    }
}
