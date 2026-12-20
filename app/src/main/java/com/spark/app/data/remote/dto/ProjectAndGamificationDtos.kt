package com.spark.app.data.remote.dto

import com.google.firebase.firestore.PropertyName

data class ProjectTaskDto(
    val id: String = "",
    val title: String = "",
    val size: String = "S",
    @get:PropertyName("isCompleted")
    @set:PropertyName("isCompleted")
    var isCompleted: Boolean = false,
    val linkedTodayTaskId: String? = null,
)

data class ProjectDto(
    val title: String = "",
    val colorKey: String = "",
    val deadline: String? = null,
    @get:PropertyName("isCleared")
    @set:PropertyName("isCleared")
    var isCleared: Boolean = false,
    val tasks: List<ProjectTaskDto> = emptyList(),
)

data class WeeklyQuestDto(
    val id: String = "",
    val weekStartDate: String = "",
    val tier: String = "BRONZE",
    val type: String = "",
    val target: Int = 1,
    val progress: Int = 0,
    @get:PropertyName("isCompleted")
    @set:PropertyName("isCompleted")
    var isCompleted: Boolean = false,
    @get:PropertyName("isRerolled")
    @set:PropertyName("isRerolled")
    var isRerolled: Boolean = false,
)

data class WeeklyQuestCycleDto(
    val weekStartDate: String = "",
    @get:PropertyName("isChestUnlocked")
    @set:PropertyName("isChestUnlocked")
    var isChestUnlocked: Boolean = false,
    @get:PropertyName("isChestClaimed")
    @set:PropertyName("isChestClaimed")
    var isChestClaimed: Boolean = false,
    val rerollUsed: Boolean = false,
    val quests: List<WeeklyQuestDto> = emptyList(),
)

data class AchievementDto(
    val category: String = "STUDY_HOURS",
    val currentLevel: Int = 0,
    val currentProgress: Long = 0L,
)
