package com.spark.app.data.remote.dto

import com.google.firebase.firestore.PropertyName

data class UserProfileDto(
    val displayName: String = "",
    val photoUrl: String? = null,
    val xp: Long = 0L,
    val rank: Int = 1,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val mainFreezes: Int = 0,
    val routineFreezes: Int = 0,
    val consecutiveSparkDays: Int = 0,
    val consecutiveBlazeDays: Int = 0,
    val consecutiveRoutineDays: Int = 0,
    val xpBoosterExpiresAtEpochMs: Long? = null,
    val lastRolloverDate: String? = null,
)

data class DailyLogDto(
    val date: String = "",
    val studyMinutesLogged: Int = 0,
    val tasksTotal: Int = 0,
    val tasksCompleted: Int = 0,
    val streakState: String = "NONE",
    val blazeBonusAwarded: Boolean = false,
)

data class TodayTaskDto(
    val title: String = "",
    val size: String = "S",
    @get:PropertyName("isCompleted")
    @set:PropertyName("isCompleted")
    var isCompleted: Boolean = false,
    val sourceType: String = "MANUAL",
    val sourceId: String? = null,
    val examStage: String? = null,
    val colorKey: String? = null,
    val createdDate: String = "",
    val scheduledTime: String? = null,
)

data class RoutineDto(
    val title: String = "",
    val slot: String = "MORNING",
    val mode: String = "CHECK",
    val targetCount: Int = 1,
    val currentCount: Int = 0,
    @get:PropertyName("isCompletedToday")
    @set:PropertyName("isCompletedToday")
    var isCompletedToday: Boolean = false,
    val miniStreak: Int = 0,
    val lastCompletedDate: String? = null,
    val highestMilestoneAwarded: Int = 0,
)
