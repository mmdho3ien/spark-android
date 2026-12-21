package com.spark.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.local.WidgetSnapshot
import com.spark.app.data.local.WidgetSnapshotStore
import com.spark.app.domain.model.StreakState
import com.spark.app.feature.today.resolveFlameMood
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single entry point for pushing live streak and mood changes to the Spark Living Home Screen Widget.
 *
 * Persists a fresh [WidgetSnapshot] to [WidgetSnapshotStore] and triggers an immediate Glance refresh.
 */
interface WidgetStateUpdater {
    suspend fun updateLiveState(
        currentStreak: Int,
        streakState: StreakState,
    )

    suspend fun resetToDefault()
}

/**
 * Lightweight no-op implementation for pure JVM tests that do not assert on widget pushes.
 */
object NoOpWidgetStateUpdater : WidgetStateUpdater {
    override suspend fun updateLiveState(
        currentStreak: Int,
        streakState: StreakState,
    ) = Unit

    override suspend fun resetToDefault() = Unit
}

@Singleton
class AndroidWidgetStateUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val widgetSnapshotStore: WidgetSnapshotStore,
    private val clockProvider: ClockProvider,
) : WidgetStateUpdater {

    override suspend fun updateLiveState(
        currentStreak: Int,
        streakState: StreakState,
    ) {
        val normalizedStreak = currentStreak.coerceAtLeast(0)
        val flameMood = resolveFlameMood(
            streakState = streakState,
            localHour = clockProvider.currentHour(),
        )
        val subtitle = SparkWidgetAssets.defaultSubtitleForMood(
            mood = flameMood,
            currentStreak = normalizedStreak,
        )
        val snapshot = WidgetSnapshot(
            currentStreak = normalizedStreak,
            flameMood = flameMood,
            streakState = streakState,
            statusSubtitle = subtitle,
            snapshotDate = clockProvider.today().toString(),
            updatedAtEpochMs = clockProvider.nowEpochMs(),
        )
        widgetSnapshotStore.updateWidgetSnapshot(snapshot)
        refreshGlanceWidgetsSafely(context)
    }

    override suspend fun resetToDefault() {
        widgetSnapshotStore.updateWidgetSnapshot(WidgetSnapshot.Default)
        refreshGlanceWidgetsSafely(context)
    }
}

internal suspend fun refreshGlanceWidgetsSafely(context: Context) {
    runCatching {
        SparkGlanceWidget().updateAll(context.applicationContext)
    }.onFailure { throwable ->
        if (throwable is CancellationException) throw throwable
    }
}
