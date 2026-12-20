package com.spark.app.domain.engine

import com.spark.app.domain.model.Achievement
import com.spark.app.domain.model.AchievementCategory
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Static definition of an 8-tier visible achievement category.
 * [levelThresholds] and [levelXpRewards] each contain exactly 8 entries corresponding to Levels 1..8.
 */
data class AchievementDefinition(
    val category: AchievementCategory,
    val title: String,
    val description: String,
    val levelThresholds: List<Long>,
    val levelXpRewards: List<Int>,
) {
    init {
        require(levelThresholds.size == Achievement.MAX_LEVEL) {
            "Expected ${Achievement.MAX_LEVEL} thresholds for $category"
        }
        require(levelXpRewards.size == Achievement.MAX_LEVEL) {
            "Expected ${Achievement.MAX_LEVEL} XP rewards for $category"
        }
    }

    fun thresholdForLevel(level: Int): Long = levelThresholds[level - 1]
    fun xpRewardForLevel(level: Int): Int = levelXpRewards[level - 1]
}

/**
 * Emitted whenever an achievement advances one or more levels (Levels 1..8).
 */
data class AchievementLevelUpEvent(
    val achievementId: String,
    val category: AchievementCategory,
    val title: String,
    val previousLevel: Int,
    val newLevel: Int,
    val levelsGained: Int,
    val totalXpAwarded: Int,
)

/**
 * Result of evaluating updated progress against an [Achievement].
 */
data class AchievementEvaluationResult(
    val updatedAchievement: Achievement,
    val xpAwarded: Int,
    val levelUpEvent: AchievementLevelUpEvent?,
)

/**
 * Pure domain engine evaluating all 8 PRD achievement categories across Levels 1 to 8
 * with escalating thresholds, escalating XP payouts, and multi-level jump support.
 */
@Singleton
class AchievementEngine @Inject constructor() {

    /**
     * Returns the full list of all 8 visible Day-1 achievements initialized at Level 0.
     */
    fun initialAchievements(): List<Achievement> =
        AchievementCategory.entries.map { category ->
            Achievement(
                id = category.name.lowercase(),
                category = category,
                currentLevel = 0,
                currentProgress = 0L,
            )
        }

    fun definitionFor(category: AchievementCategory): AchievementDefinition =
        DEFINITIONS.getValue(category)

    fun allDefinitions(): List<AchievementDefinition> =
        AchievementCategory.entries.map { DEFINITIONS.getValue(it) }

    /**
     * Evaluates [newProgress] for [achievement], advancing through all newly crossed levels
     * up to [Achievement.MAX_LEVEL] (8), summing escalating XP payouts, and emitting a
     * [AchievementLevelUpEvent] when at least one level is gained.
     *
     * Never downgrades [Achievement.currentLevel] if [newProgress] is lower than previous peaks.
     */
    fun evaluateProgress(
        achievement: Achievement,
        newProgress: Long,
    ): AchievementEvaluationResult {
        val definition = definitionFor(achievement.category)
        val safeProgress = newProgress.coerceAtLeast(0L)
        val effectiveProgress = maxOf(achievement.currentProgress, safeProgress)

        val reachedLevel = definition.levelThresholds.count { threshold ->
            effectiveProgress >= threshold
        }.coerceIn(0, Achievement.MAX_LEVEL)

        val previousLevel = achievement.currentLevel.coerceIn(0, Achievement.MAX_LEVEL)
        val finalLevel = maxOf(previousLevel, reachedLevel)

        val xpAwarded = if (finalLevel > previousLevel) {
            ((previousLevel + 1)..finalLevel).sumOf { level ->
                definition.xpRewardForLevel(level)
            }
        } else {
            0
        }

        val levelUpEvent = if (finalLevel > previousLevel) {
            AchievementLevelUpEvent(
                achievementId = achievement.id,
                category = achievement.category,
                title = definition.title,
                previousLevel = previousLevel,
                newLevel = finalLevel,
                levelsGained = finalLevel - previousLevel,
                totalXpAwarded = xpAwarded,
            )
        } else {
            null
        }

        return AchievementEvaluationResult(
            updatedAchievement = achievement.copy(
                currentLevel = finalLevel,
                currentProgress = effectiveProgress,
            ),
            xpAwarded = xpAwarded,
            levelUpEvent = levelUpEvent,
        )
    }

    /**
     * Computes progress (`0f..1f`) toward the next unlockable level, or `1f` when maxed at Level 8.
     */
    fun progressFractionToNextLevel(achievement: Achievement): Float {
        val currentLevel = achievement.currentLevel.coerceIn(0, Achievement.MAX_LEVEL)
        if (currentLevel >= Achievement.MAX_LEVEL) return 1f

        val definition = definitionFor(achievement.category)
        val floor = if (currentLevel == 0) 0L else definition.thresholdForLevel(currentLevel)
        val target = definition.thresholdForLevel(currentLevel + 1)
        val span = (target - floor).coerceAtLeast(1L)
        return ((achievement.currentProgress - floor).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    companion object {
        val DEFAULT_LEVEL_XP_REWARDS: List<Int> = listOf(
            50,
            100,
            175,
            275,
            400,
            550,
            750,
            1_000,
        )

        private val DEFINITIONS: Map<AchievementCategory, AchievementDefinition> = mapOf(
            AchievementCategory.STUDY_HOURS to AchievementDefinition(
                category = AchievementCategory.STUDY_HOURS,
                title = "Deep Scholar",
                description = "Accumulate focused study hours using the Study Focus Timer.",
                levelThresholds = listOf(2L, 10L, 25L, 50L, 100L, 200L, 350L, 500L),
                levelXpRewards = DEFAULT_LEVEL_XP_REWARDS,
            ),
            AchievementCategory.EXAM_MASTERY to AchievementDefinition(
                category = AchievementCategory.EXAM_MASTERY,
                title = "Exam Tactician",
                description = "Complete 3-stage chapter mastery steps across your exams.",
                levelThresholds = listOf(3L, 10L, 25L, 50L, 100L, 175L, 275L, 400L),
                levelXpRewards = DEFAULT_LEVEL_XP_REWARDS,
            ),
            AchievementCategory.HIGH_GRADES to AchievementDefinition(
                category = AchievementCategory.HIGH_GRADES,
                title = "Honor Roll",
                description = "Log exam scores of 18/20 or higher.",
                levelThresholds = listOf(1L, 3L, 6L, 10L, 15L, 25L, 40L, 60L),
                levelXpRewards = DEFAULT_LEVEL_XP_REWARDS,
            ),
            AchievementCategory.TASKS_COMPLETED to AchievementDefinition(
                category = AchievementCategory.TASKS_COMPLETED,
                title = "Momentum Builder",
                description = "Complete tasks across Today and Projects.",
                levelThresholds = listOf(5L, 20L, 50L, 100L, 200L, 400L, 700L, 1_000L),
                levelXpRewards = DEFAULT_LEVEL_XP_REWARDS,
            ),
            AchievementCategory.PROJECTS_CLEARED to AchievementDefinition(
                category = AchievementCategory.PROJECTS_CLEARED,
                title = "Finisher",
                description = "Clear every task in a project to completion.",
                levelThresholds = listOf(1L, 2L, 4L, 7L, 12L, 20L, 30L, 50L),
                levelXpRewards = DEFAULT_LEVEL_XP_REWARDS,
            ),
            AchievementCategory.BLAZE_DAYS to AchievementDefinition(
                category = AchievementCategory.BLAZE_DAYS,
                title = "Blaze Bearer",
                description = "Reach high-tier Blaze streak days.",
                levelThresholds = listOf(1L, 5L, 12L, 25L, 50L, 90L, 150L, 250L),
                levelXpRewards = DEFAULT_LEVEL_XP_REWARDS,
            ),
            AchievementCategory.STREAK_LENGTH to AchievementDefinition(
                category = AchievementCategory.STREAK_LENGTH,
                title = "Unbroken Flame",
                description = "Reach your longest consecutive daily streak.",
                levelThresholds = listOf(3L, 7L, 14L, 30L, 60L, 100L, 180L, 365L),
                levelXpRewards = DEFAULT_LEVEL_XP_REWARDS,
            ),
            AchievementCategory.ROUTINE_CONSISTENCY to AchievementDefinition(
                category = AchievementCategory.ROUTINE_CONSISTENCY,
                title = "Habit Architect",
                description = "Accumulate full-consistency routine days.",
                levelThresholds = listOf(3L, 7L, 14L, 30L, 60L, 100L, 180L, 300L),
                levelXpRewards = DEFAULT_LEVEL_XP_REWARDS,
            ),
        )
    }
}
