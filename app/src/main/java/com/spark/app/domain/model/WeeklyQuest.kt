package com.spark.app.domain.model

import java.time.LocalDate

enum class QuestTier {
    BRONZE,
    SILVER,
    GOLD,
}

data class WeeklyQuest(
    val id: String,
    val weekStartDate: LocalDate,
    val tier: QuestTier,
    val type: String,
    val target: Int,
    val progress: Int = 0,
    val isCompleted: Boolean = false,
    val isRerolled: Boolean = false,
)

data class WeeklyChestState(
    val weekStartDate: LocalDate,
    val isUnlocked: Boolean = false,
    val isClaimed: Boolean = false,
    val rerollUsed: Boolean = false,
)

data class WeeklyQuestCycle(
    val weekStartDate: LocalDate,
    val quests: List<WeeklyQuest> = emptyList(),
    val chestState: WeeklyChestState = WeeklyChestState(weekStartDate = weekStartDate),
)
