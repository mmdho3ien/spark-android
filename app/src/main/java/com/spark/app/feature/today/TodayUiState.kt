package com.spark.app.feature.today

import androidx.compose.runtime.Immutable
import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.domain.engine.RankInfo
import com.spark.app.domain.engine.StreakEngine
import com.spark.app.domain.engine.StreakProgressSnapshot
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.RoutineMode
import com.spark.app.domain.model.RoutineSlot
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.TaskPriority
import com.spark.app.domain.model.TodayTask

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Grouped routines for a single time-of-day bucket (`Morning`, `Day`, `Night`).
 */
@Immutable
data class RoutineSlotGroup(
    val slot: RoutineSlot,
    val label: String,
    val routines: List<Routine>,
)

/**
 * Hero card display model combining live `FlameMood` with Spark & Blaze dual-threshold progress.
 */
@Immutable
data class HeroFlameUiState(
    val flameMood: FlameMood = FlameMood.MORNING_CALM,
    val streakState: StreakState = StreakState.NONE,
    val headline: String = "Ignite Day 1",
    val subtitle: String = "50% tasks & 30m study to spark",
    val isStreakAtRisk: Boolean = false,
    val isDayOnePrompt: Boolean = true,
    val tasksCompleted: Int = 0,
    val tasksTotal: Int = 0,
    val studyMinutesLogged: Int = 0,
    val sparkTaskProgress: Float = 0f,
    val sparkStudyProgress: Float = 0f,
    val blazeTaskProgress: Float = 0f,
    val blazeStudyProgress: Float = 0f,
    val meetsBlazeTaskFloor: Boolean = false,
    val isBlazeTargetMode: Boolean = false,
) {
    val sparkTargetMinutes: Int get() = StreakEngine.SPARK_MIN_STUDY_MINUTES
    val blazeTargetMinutes: Int get() = StreakEngine.BLAZE_MIN_STUDY_MINUTES
    val blazeMinTasks: Int get() = StreakEngine.BLAZE_MIN_TASKS
}

/**
 * State for the Routine Create/Edit form inside [RoutineManagerSheet].
 */
@Immutable
data class RoutineEditorState(
    val editingRoutineId: String? = null,
    val title: String = "",
    val slot: RoutineSlot = RoutineSlot.MORNING,
    val mode: RoutineMode = RoutineMode.CHECK,
    val targetCount: Int = 2,
    val existingRoutine: Routine? = null,
) {
    val isEditing: Boolean get() = editingRoutineId != null
    val canSave: Boolean get() = title.trim().isNotEmpty()
}

/**
 * Day options for scheduling a task from [QuickAddTaskSheet].
 */
enum class TaskScheduleDay(
    val offsetDays: Long,
    val label: String,
) {
    TODAY(0L, "Today"),
    TOMORROW(1L, "Tomorrow"),
    DAY_AFTER(2L, "Day After"),
}

/**
 * State for the Quick-Add Task sheet (Signal/Noise priority, date, optional time).
 */
@Immutable
data class QuickAddTaskState(
    val title: String = "",
    val priority: TaskPriority = TaskPriority.SIGNAL,
    val scheduleDay: TaskScheduleDay = TaskScheduleDay.TODAY,
    val hasScheduledTime: Boolean = false,
    val scheduledHour: Int = 9,
    val scheduledMinute: Int = 0,
) {
    val canAdd: Boolean get() = title.trim().isNotEmpty()

    val formattedScheduledTime: String?
        get() = if (hasScheduledTime) {
            String.format(
                Locale.US,
                "%02d:%02d",
                scheduledHour.coerceIn(0, 23),
                scheduledMinute.coerceIn(0, 59),
            )
        } else {
            null
        }
}

/**
 * Transient feedback banner shown when hitting a routine milestone, rank-up, or Blaze upgrade.
 */
@Immutable
data class TodayBannerMessage(
    val id: Long,
    val title: String,
    val subtitle: String,
    val isXpAccent: Boolean = true,
)

/**
 * Unidirectional UI state for the Today Command Center screen.
 */
@Immutable
data class TodayUiState(
    val isLoading: Boolean = true,
    val todayDateLabel: String = "",
    val displayName: String = "Spark User",
    val email: String? = null,
    val totalXp: Long = 0L,
    val currentStreak: Int = 0,
    val mainFreezes: Int = 0,
    val routineFreezes: Int = 0,
    val isXpBoosterActive: Boolean = false,
    val rankInfo: RankInfo? = null,
    val hero: HeroFlameUiState = HeroFlameUiState(),
    val routineGroups: List<RoutineSlotGroup> = emptyList(),
    val allRoutines: List<Routine> = emptyList(),
    val todayTasks: List<TodayTask> = emptyList(),
    val showRoutineManagerSheet: Boolean = false,
    val routineEditor: RoutineEditorState? = null,
    val showQuickAddTaskSheet: Boolean = false,
    val quickAddTask: QuickAddTaskState = QuickAddTaskState(),
    val bannerMessage: TodayBannerMessage? = null,
) {
    val tasksCompletedCount: Int get() = todayTasks.count { it.isCompleted }
    val tasksTotalCount: Int get() = todayTasks.size
    val signalTasks: List<TodayTask> get() = todayTasks.filter { it.priority == TaskPriority.SIGNAL }
    val noiseTasks: List<TodayTask> get() = todayTasks.filter { it.priority == TaskPriority.NOISE }
}

private val TODAY_HEADER_DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE · MMM d", Locale.US)

/**
 * Formats a local date as a crisp Title Case subtitle, e.g. `Sun · Dec 20`.
 */
fun formatTodayDateLabel(date: LocalDate): String =
    date.format(TODAY_HEADER_DATE_FORMATTER)

/**
 * Pure helper resolving [FlameMood] from today's settled/live [StreakState] and local hour (`0..23`).
 */
fun resolveFlameMood(
    streakState: StreakState,
    localHour: Int,
): FlameMood = when (streakState) {
    StreakState.BLAZE -> FlameMood.BLAZE_ACTIVE
    StreakState.SPARK -> FlameMood.SPARK_SECURED
    StreakState.NONE,
    StreakState.FROZEN,
    -> when (localHour) {
        in 12..16 -> FlameMood.MIDDAY_FROWN
        in 17..20 -> FlameMood.EVENING_ANNOYED
        in 21..23 -> FlameMood.NIGHT_CRITICAL
        else -> FlameMood.MORNING_CALM
    }
}

/**
 * Builds the [HeroFlameUiState] from a [StreakProgressSnapshot], settled [StreakState],
 * current streak count, and local hour.
 *
 * When `currentStreak == 0` and Spark is not yet met, always displays an inviting `"Ignite Day 1"`
 * state instead of alarming `"Streak in Danger"` warning text.
 */
fun buildHeroFlameUiState(
    snapshot: StreakProgressSnapshot,
    effectiveStreakState: StreakState,
    tasksCompleted: Int,
    tasksTotal: Int,
    studyMinutesLogged: Int,
    localHour: Int,
    currentStreak: Int = 0,
): HeroFlameUiState {
    val rawMood = resolveFlameMood(effectiveStreakState, localHour)
    val isQualified = effectiveStreakState == StreakState.SPARK || effectiveStreakState == StreakState.BLAZE
    val isDayOne = currentStreak == 0 && !isQualified

    val displayMood = if (isDayOne) FlameMood.MORNING_CALM else rawMood
    val isStreakAtRisk = !isQualified && currentStreak > 0 && rawMood == FlameMood.NIGHT_CRITICAL

    val headline = when {
        effectiveStreakState == StreakState.BLAZE -> "Blaze Active"
        effectiveStreakState == StreakState.SPARK -> "Spark Secured"
        isDayOne -> "Ignite Day 1"
        isStreakAtRisk -> "Streak in Danger"
        rawMood == FlameMood.EVENING_ANNOYED -> "Evening Push"
        rawMood == FlameMood.MIDDAY_FROWN -> "Keep Moving"
        else -> "Ignite Today's Spark"
    }
    val subtitle = when {
        effectiveStreakState == StreakState.BLAZE -> "+50% Bonus Daily XP active"
        effectiveStreakState == StreakState.SPARK -> if (snapshot.meetsBlazeTaskFloor) {
            "Push to 80% tasks & 90m for Blaze"
        } else {
            "Add ${StreakEngine.BLAZE_MIN_TASKS - tasksTotal} more task(s) for Blaze"
        }
        isDayOne -> "Hit 50% tasks & 30m study to start"
        isStreakAtRisk -> "Finish 50% tasks & 30m before midnight"
        rawMood == FlameMood.EVENING_ANNOYED -> "Lock in your Spark before night"
        rawMood == FlameMood.MIDDAY_FROWN -> "Build momentum toward today's Spark"
        else -> "Hit 50% tasks & 30m study to spark"
    }
    val isBlazeTargetMode = isQualified

    return HeroFlameUiState(
        flameMood = displayMood,
        streakState = effectiveStreakState,
        headline = headline,
        subtitle = subtitle,
        isStreakAtRisk = isStreakAtRisk,
        isDayOnePrompt = isDayOne,
        tasksCompleted = tasksCompleted,
        tasksTotal = tasksTotal,
        studyMinutesLogged = studyMinutesLogged,
        sparkTaskProgress = snapshot.sparkTaskProgress,
        sparkStudyProgress = snapshot.sparkStudyProgress,
        blazeTaskProgress = snapshot.blazeTaskProgress,
        blazeStudyProgress = snapshot.blazeStudyProgress,
        meetsBlazeTaskFloor = snapshot.meetsBlazeTaskFloor,
        isBlazeTargetMode = isBlazeTargetMode,
    )
}
