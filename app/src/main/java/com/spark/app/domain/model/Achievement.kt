package com.spark.app.domain.model

enum class AchievementCategory {
    STUDY_HOURS,
    EXAM_MASTERY,
    HIGH_GRADES,
    TASKS_COMPLETED,
    PROJECTS_CLEARED,
    BLAZE_DAYS,
    STREAK_LENGTH,
    ROUTINE_CONSISTENCY,
}

/**
 * Represents one of Spark's visible achievements scaling across 8 unlockable levels (1..8).
 * A [currentLevel] of 0 indicates the achievement has not yet reached Level 1.
 */
data class Achievement(
    val id: String,
    val category: AchievementCategory,
    val currentLevel: Int = 0,
    val currentProgress: Long = 0L,
) {
    companion object {
        const val MIN_UNLOCKED_LEVEL = 1
        const val MAX_LEVEL = 8
    }
}
