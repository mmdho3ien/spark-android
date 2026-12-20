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
import com.spark.app.domain.model.TaskSize
import com.spark.app.domain.model.TodayTask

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
    val headline: String = "Ignite Today's Spark",
    val subtitle: String = "Complete 50% of tasks & 30m study",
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
 * State for the Quick-Add Today Task sheet.
 */
@Immutable
data class QuickAddTaskState(
    val title: String = "",
    val size: TaskSize = TaskSize.S,
) {
    val canAdd: Boolean get() = title.trim().isNotEmpty()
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
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val showSettingsSheet: Boolean = false,
    val showRoutineManagerSheet: Boolean = false,
    val routineEditor: RoutineEditorState? = null,
    val showQuickAddTaskSheet: Boolean = false,
    val quickAddTask: QuickAddTaskState = QuickAddTaskState(),
    val bannerMessage: TodayBannerMessage? = null,
) {
    val tasksCompletedCount: Int get() = todayTasks.count { it.isCompleted }
    val tasksTotalCount: Int get() = todayTasks.size
}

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
 * Builds the [HeroFlameUiState] from a [StreakProgressSnapshot], settled [StreakState], and local hour.
 */
fun buildHeroFlameUiState(
    snapshot: StreakProgressSnapshot,
    effectiveStreakState: StreakState,
    tasksCompleted: Int,
    tasksTotal: Int,
    studyMinutesLogged: Int,
    localHour: Int,
): HeroFlameUiState {
    val mood = resolveFlameMood(effectiveStreakState, localHour)
    val headline = when (mood) {
        FlameMood.BLAZE_ACTIVE -> "Blaze Active"
        FlameMood.SPARK_SECURED -> "Spark Secured"
        FlameMood.NIGHT_CRITICAL -> "Streak in Danger"
        FlameMood.EVENING_ANNOYED -> "Evening Push"
        FlameMood.MIDDAY_FROWN -> "Keep Moving"
        FlameMood.MORNING_CALM -> "Ignite Today's Spark"
    }
    val subtitle = when (mood) {
        FlameMood.BLAZE_ACTIVE -> "+50% Bonus Daily XP active on all rewards"
        FlameMood.SPARK_SECURED -> if (snapshot.meetsBlazeTaskFloor) {
            "Push to 80% tasks & 90m study for Blaze"
        } else {
            "Add ${StreakEngine.BLAZE_MIN_TASKS - tasksTotal} more task(s) to unlock Blaze"
        }
        FlameMood.NIGHT_CRITICAL -> "Finish 50% tasks & 30m study before midnight"
        FlameMood.EVENING_ANNOYED -> "Lock in your Spark before night falls"
        FlameMood.MIDDAY_FROWN -> "Halfway through the day — build momentum"
        FlameMood.MORNING_CALM -> "Hit 50% tasks & 30m study to ignite Spark"
    }
    val isBlazeTargetMode = effectiveStreakState == StreakState.SPARK || effectiveStreakState == StreakState.BLAZE

    return HeroFlameUiState(
        flameMood = mood,
        streakState = effectiveStreakState,
        headline = headline,
        subtitle = subtitle,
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
