package com.spark.app.domain.model

import java.time.LocalDate

enum class RoutineSlot {
    MORNING,
    DAY,
    NIGHT,
}

enum class RoutineMode {
    CHECK,
    COUNTER,
}

data class Routine(
    val id: String,
    val title: String,
    val slot: RoutineSlot = RoutineSlot.MORNING,
    val mode: RoutineMode = RoutineMode.CHECK,
    val targetCount: Int = 1,
    val currentCount: Int = 0,
    val isCompletedToday: Boolean = false,
    val miniStreak: Int = 0,
    val lastCompletedDate: LocalDate? = null,
    val highestMilestoneAwarded: Int = 0,
)
