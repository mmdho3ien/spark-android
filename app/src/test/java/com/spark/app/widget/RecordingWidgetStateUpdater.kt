package com.spark.app.widget

import com.spark.app.domain.model.StreakState

internal data class RecordedWidgetPush(
    val currentStreak: Int,
    val streakState: StreakState,
)

internal class RecordingWidgetStateUpdater : WidgetStateUpdater {
    val pushes = mutableListOf<RecordedWidgetPush>()
    var resetCount: Int = 0
        private set

    override suspend fun updateLiveState(
        currentStreak: Int,
        streakState: StreakState,
    ) {
        pushes += RecordedWidgetPush(
            currentStreak = currentStreak,
            streakState = streakState,
        )
    }

    override suspend fun resetToDefault() {
        resetCount++
    }
}
