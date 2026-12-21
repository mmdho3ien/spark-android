package com.spark.app.widget

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.local.WidgetSnapshot
import com.spark.app.data.local.WidgetSnapshotStore
import com.spark.app.domain.model.StreakState
import com.spark.app.feature.today.resolveFlameMood
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Pure JVM scheduling and offline mood transition logic for the Spark Living Home Screen Widget.
 *
 * Daily local-time anchors: `00:00`, `12:00`, `17:00`, and `21:00`.
 */
object WidgetMoodAnchorLogic {

    val ANCHOR_HOURS: List<Int> = listOf(0, 12, 17, 21)
    const val MIN_DELAY_MS: Long = 1_000L

    /**
     * Returns the next local-time anchor strictly after [now].
     * Uses [ZonedDateTime] so Daylight Saving Time transitions remain accurate.
     */
    fun nextAnchorTime(now: ZonedDateTime): ZonedDateTime {
        val zone = now.zone
        val today = now.toLocalDate()
        val candidates = listOf(
            today.atTime(12, 0).atZone(zone),
            today.atTime(17, 0).atZone(zone),
            today.atTime(21, 0).atZone(zone),
            today.plusDays(1).atTime(0, 0).atZone(zone),
        )
        return candidates.first { candidate -> candidate.isAfter(now) }
    }

    /**
     * Computes the exact delay in milliseconds from [now] until the next daily anchor.
     */
    fun delayUntilNextAnchorMs(now: ZonedDateTime): Long {
        val nextAnchor = nextAnchorTime(now)
        return Duration.between(now, nextAnchor).toMillis().coerceAtLeast(MIN_DELAY_MS)
    }

    /**
     * Computes the updated [WidgetSnapshot] offline at a scheduled anchor.
     *
     * Rules:
     * - Same day + already `SPARK` or `BLAZE`: preserve secured/blaze mood and subtitle intact.
     * - New day (e.g. `00:00` anchor or first wake after midnight): reset `streakState` to
     *   [StreakState.NONE] for [today], resolve mood for [localHour] (`MORNING_CALM` at `00:00`),
     *   and keep `currentStreak` until the app's `DayRolloverCoordinator` reconciles missed days.
     * - Same day + not yet secured (`NONE` / `FROZEN`): advance mood through Morning -> Midday ->
     *   Evening -> Night urgency states.
     */
    fun computeScheduledSnapshot(
        existing: WidgetSnapshot,
        today: LocalDate,
        localHour: Int,
        nowEpochMs: Long,
    ): WidgetSnapshot {
        val todayKey = today.toString()
        val isSameDay = existing.snapshotDate == todayKey
        val isSecuredToday = isSameDay &&
            (existing.streakState == StreakState.SPARK || existing.streakState == StreakState.BLAZE)

        if (isSecuredToday) {
            val securedMood = resolveFlameMood(
                streakState = existing.streakState,
                localHour = localHour,
            )
            val subtitle = existing.statusSubtitle
                .takeIf { it.isNotBlank() }
                ?: SparkWidgetAssets.defaultSubtitleForMood(
                    mood = securedMood,
                    currentStreak = existing.currentStreak,
                )
            return existing.copy(
                flameMood = securedMood,
                statusSubtitle = subtitle,
                snapshotDate = todayKey,
                updatedAtEpochMs = nowEpochMs,
            )
        }

        val effectiveStreakState = if (isSameDay) existing.streakState else StreakState.NONE
        val nextMood = resolveFlameMood(
            streakState = effectiveStreakState,
            localHour = localHour,
        )
        val nextSubtitle = SparkWidgetAssets.defaultSubtitleForMood(
            mood = nextMood,
            currentStreak = existing.currentStreak,
        )
        return existing.copy(
            flameMood = nextMood,
            streakState = effectiveStreakState,
            statusSubtitle = nextSubtitle,
            snapshotDate = todayKey,
            updatedAtEpochMs = nowEpochMs,
        )
    }
}

/**
 * Offline-safe WorkManager [CoroutineWorker] that transitions the Living Widget's mood at the
 * 4 daily local-time anchors (`12:00`, `17:00`, `21:00`, `00:00`) and chains the next anchor.
 */
@HiltWorker
class WidgetMoodSchedulerWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val widgetSnapshotStore: WidgetSnapshotStore,
    private val clockProvider: ClockProvider,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        try {
            val existing = widgetSnapshotStore.readWidgetSnapshot()
            val updated = WidgetMoodAnchorLogic.computeScheduledSnapshot(
                existing = existing,
                today = clockProvider.today(),
                localHour = clockProvider.currentHour(),
                nowEpochMs = clockProvider.nowEpochMs(),
            )
            widgetSnapshotStore.updateWidgetSnapshot(updated)
            refreshGlanceWidgetsSafely(applicationContext)
            return Result.success()
        } finally {
            runCatching {
                scheduleNextAnchor(applicationContext, clockProvider)
            }
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME: String = "spark_widget_mood_anchor"
        const val WORK_TAG: String = "spark_widget_mood_anchor"

        fun scheduleNextAnchor(
            context: Context,
            clockProvider: ClockProvider,
        ) {
            val now = Instant.ofEpochMilli(clockProvider.nowEpochMs())
                .atZone(clockProvider.currentZoneId())
            val delayMs = WidgetMoodAnchorLogic.delayUntilNextAnchorMs(now)
            val request = OneTimeWorkRequestBuilder<WidgetMoodSchedulerWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .addTag(WORK_TAG)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        fun cancelScheduledAnchors(context: Context) {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
