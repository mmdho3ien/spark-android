package com.spark.app.domain.model

import java.time.LocalDate

data class UserProfile(
    val uid: String = "",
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
    val lastRolloverDate: LocalDate? = null,
)
