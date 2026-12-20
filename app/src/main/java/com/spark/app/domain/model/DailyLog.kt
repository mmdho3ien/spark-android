package com.spark.app.domain.model

import java.time.LocalDate

enum class StreakState {
    NONE,
    SPARK,
    BLAZE,
    FROZEN,
}

data class DailyLog(
    val date: LocalDate,
    val studyMinutesLogged: Int = 0,
    val tasksTotal: Int = 0,
    val tasksCompleted: Int = 0,
    val streakState: StreakState = StreakState.NONE,
    val blazeBonusAwarded: Boolean = false,
)
