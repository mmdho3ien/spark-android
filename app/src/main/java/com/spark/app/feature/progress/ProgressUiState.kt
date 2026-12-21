package com.spark.app.feature.progress

import androidx.compose.runtime.Immutable
import com.spark.app.domain.engine.RankInfo
import com.spark.app.domain.model.Achievement
import com.spark.app.domain.model.AchievementCategory
import com.spark.app.domain.model.QuestTier
import com.spark.app.domain.model.StreakState
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Single calendar cell in the Progress Hub monthly Streak Calendar (T6.2).
 */
@Immutable
data class StreakCalendarCell(
    val date: LocalDate?,
    val dayOfMonth: Int? = null,
    val streakState: StreakState = StreakState.NONE,
    val isToday: Boolean = false,
    val isFuture: Boolean = false,
)

/**
 * UI representation of a single Weekly Quest card (`Bronze`, `Silver`, `Gold`).
 */
@Immutable
data class WeeklyQuestItemUiState(
    val id: String,
    val tier: QuestTier,
    val tierLabel: String,
    val title: String,
    val progress: Int,
    val target: Int,
    val progressFraction: Float,
    val rewardXp: Int,
    val isCompleted: Boolean,
    val isRerolled: Boolean,
    val canReroll: Boolean,
)

/**
 * UI representation of a single visible 8-tier Achievement card (Level 1..8, 0 when not yet Level 1).
 */
@Immutable
data class AchievementCardUiState(
    val id: String,
    val category: AchievementCategory,
    val title: String,
    val description: String,
    val currentLevel: Int,
    val maxLevel: Int = Achievement.MAX_LEVEL,
    val currentProgress: Long,
    val nextThreshold: Long?,
    val progressFraction: Float,
    val progressLabel: String,
    val nextLevelXpReward: Int?,
    val isMaxed: Boolean,
)

/**
 * Immutable MVI UI state for the Progress Gamification Hub (T6.1 + T6.2).
 */
@Immutable
data class ProgressUiState(
    val isLoading: Boolean = true,
    val displayName: String = "Spark User",
    val rankInfo: RankInfo = RankInfo(
        rank = 1,
        title = "Novice",
        totalXp = 0L,
        currentRankFloorXp = 0L,
        nextRankThresholdXp = 500L,
        progressFraction = 0f,
        xpToNextRank = 500L,
    ),
    val totalXp: Long = 0L,
    val isXpBoosterActive: Boolean = false,
    val boosterExpiresAtEpochMs: Long? = null,
    val boosterRemainingLabel: String? = null,
    // Streak Calendar & Freeze Wallets
    val displayedMonth: YearMonth = YearMonth.now(),
    val displayedMonthLabel: String = "",
    val canNavigateNextMonth: Boolean = false,
    val calendarCells: List<StreakCalendarCell> = emptyList(),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val monthSparkDays: Int = 0,
    val monthBlazeDays: Int = 0,
    val monthFrozenDays: Int = 0,
    val mainFreezes: Int = 0,
    val maxMainFreezes: Int = 3,
    val routineFreezes: Int = 0,
    val maxRoutineFreezes: Int = 3,
    val consecutiveSparkDays: Int = 0,
    val consecutiveRoutineDays: Int = 0,
    // Weekly Quests & Reward Chest
    val quests: List<WeeklyQuestItemUiState> = emptyList(),
    val completedQuestsCount: Int = 0,
    val totalQuestsCount: Int = 3,
    val rerollUsed: Boolean = false,
    val isChestUnlocked: Boolean = false,
    val isChestClaimed: Boolean = false,
    val willFreezeOverflowToBooster: Boolean = false,
    // 8-Tier Achievements
    val achievements: List<AchievementCardUiState> = emptyList(),
    val unlockedAchievementLevels: Int = 0,
    val maxAchievementLevels: Int = AchievementCategory.entries.size * Achievement.MAX_LEVEL,
)

internal fun formatYearMonthLabel(month: YearMonth): String =
    month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))

internal fun formatBoosterRemaining(remainingMs: Long): String {
    if (remainingMs <= 0L) return "0m left"
    val totalSeconds = remainingMs / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours >= 1L -> "${hours}h ${minutes}m left"
        minutes >= 1L -> "${minutes}m ${seconds}s left"
        else -> "${seconds.coerceAtLeast(1L)}s left"
    }
}

internal fun unitSuffixForAchievement(category: AchievementCategory): String = when (category) {
    AchievementCategory.STUDY_HOURS -> "h"
    AchievementCategory.EXAM_MASTERY -> " stages"
    AchievementCategory.HIGH_GRADES -> " grades"
    AchievementCategory.TASKS_COMPLETED -> " tasks"
    AchievementCategory.PROJECTS_CLEARED -> " cleared"
    AchievementCategory.BLAZE_DAYS -> " days"
    AchievementCategory.STREAK_LENGTH -> "d"
    AchievementCategory.ROUTINE_CONSISTENCY -> " days"
}
