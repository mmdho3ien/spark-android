package com.spark.app.data.local

import androidx.compose.runtime.Immutable
import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.domain.model.StreakState
import kotlinx.coroutines.flow.Flow

/**
 * Persisted local snapshot rendered by the Spark Living Home Screen Widget.
 *
 * Stored in `SparkPreferencesDataStore` so Jetpack Glance can render immediately without
 * network/Firestore latency, and so T7.2 (`WidgetStateUpdater` & `WidgetMoodSchedulerWorker`)
 * can update streak/mood state deterministically.
 */
@Immutable
data class WidgetSnapshot(
    val currentStreak: Int = 0,
    val flameMood: FlameMood = FlameMood.MORNING_CALM,
    val streakState: StreakState = StreakState.NONE,
    val statusSubtitle: String = DEFAULT_STATUS_SUBTITLE,
    val snapshotDate: String = "",
    val updatedAtEpochMs: Long = 0L,
) {
    companion object {
        const val DEFAULT_STATUS_SUBTITLE: String = "Tap to ignite today's Spark"

        val Default: WidgetSnapshot = WidgetSnapshot()

        fun parseFlameMood(raw: String?): FlameMood =
            FlameMood.entries.firstOrNull { it.name == raw } ?: FlameMood.MORNING_CALM

        fun parseStreakState(raw: String?): StreakState =
            StreakState.entries.firstOrNull { it.name == raw } ?: StreakState.NONE
    }
}

/**
 * Focused abstraction for reading and writing the Living Widget snapshot cache.
 * Kept separate from [SparkPreferences] so ViewModels and widget updaters stay decoupled.
 */
interface WidgetSnapshotStore {
    val widgetSnapshot: Flow<WidgetSnapshot>
    suspend fun readWidgetSnapshot(): WidgetSnapshot
    suspend fun updateWidgetSnapshot(snapshot: WidgetSnapshot)
}
