package com.spark.app.widget

import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.data.local.WidgetSnapshot
import com.spark.app.domain.model.StreakState
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class WidgetMoodSchedulerTest {

    private val utcZone: ZoneId = ZoneId.of("UTC")
    private val today: LocalDate = LocalDate.of(2026, 12, 20)
    private val tomorrow: LocalDate = today.plusDays(1)

    // region Anchor Scheduling Calculations

    @Test
    fun `nextAnchorTime resolves exact next local anchor across all day boundaries`() {
        val cases = listOf(
            // At 00:00:00 -> next is 12:00 same day
            ZonedDateTime.of(2026, 12, 20, 0, 0, 0, 0, utcZone) to
                ZonedDateTime.of(2026, 12, 20, 12, 0, 0, 0, utcZone),
            // Morning 08:30 -> 12:00 same day
            ZonedDateTime.of(2026, 12, 20, 8, 30, 0, 0, utcZone) to
                ZonedDateTime.of(2026, 12, 20, 12, 0, 0, 0, utcZone),
            // 11:59 -> 12:00 same day (1 minute away)
            ZonedDateTime.of(2026, 12, 20, 11, 59, 0, 0, utcZone) to
                ZonedDateTime.of(2026, 12, 20, 12, 0, 0, 0, utcZone),
            // Exactly 12:00:00 -> strictly after -> 17:00 same day
            ZonedDateTime.of(2026, 12, 20, 12, 0, 0, 0, utcZone) to
                ZonedDateTime.of(2026, 12, 20, 17, 0, 0, 0, utcZone),
            // 16:59 -> 17:00 same day
            ZonedDateTime.of(2026, 12, 20, 16, 59, 0, 0, utcZone) to
                ZonedDateTime.of(2026, 12, 20, 17, 0, 0, 0, utcZone),
            // Exactly 17:00:00 -> 21:00 same day
            ZonedDateTime.of(2026, 12, 20, 17, 0, 0, 0, utcZone) to
                ZonedDateTime.of(2026, 12, 20, 21, 0, 0, 0, utcZone),
            // Exactly 21:00:00 -> 00:00 next day
            ZonedDateTime.of(2026, 12, 20, 21, 0, 0, 0, utcZone) to
                ZonedDateTime.of(2026, 12, 21, 0, 0, 0, 0, utcZone),
            // 21:05 -> 00:00 next day
            ZonedDateTime.of(2026, 12, 20, 21, 5, 0, 0, utcZone) to
                ZonedDateTime.of(2026, 12, 21, 0, 0, 0, 0, utcZone),
            // 23:59 -> 00:00 next day
            ZonedDateTime.of(2026, 12, 20, 23, 59, 0, 0, utcZone) to
                ZonedDateTime.of(2026, 12, 21, 0, 0, 0, 0, utcZone),
        )

        cases.forEach { (now, expectedNext) ->
            assertEquals("Failed for now=$now", expectedNext, WidgetMoodAnchorLogic.nextAnchorTime(now))
        }
    }

    @Test
    fun `delayUntilNextAnchorMs computes exact millisecond durations including minute boundaries`() {
        val at1159 = ZonedDateTime.of(2026, 12, 20, 11, 59, 0, 0, utcZone)
        assertEquals(60_000L, WidgetMoodAnchorLogic.delayUntilNextAnchorMs(at1159))

        val at1200 = ZonedDateTime.of(2026, 12, 20, 12, 0, 0, 0, utcZone)
        assertEquals(Duration.ofHours(5).toMillis(), WidgetMoodAnchorLogic.delayUntilNextAnchorMs(at1200))

        val at2105 = ZonedDateTime.of(2026, 12, 20, 21, 5, 0, 0, utcZone)
        assertEquals(
            Duration.ofHours(2).plusMinutes(55).toMillis(),
            WidgetMoodAnchorLogic.delayUntilNextAnchorMs(at2105),
        )

        val at2359 = ZonedDateTime.of(2026, 12, 20, 23, 59, 0, 0, utcZone)
        assertEquals(60_000L, WidgetMoodAnchorLogic.delayUntilNextAnchorMs(at2359))
    }

    @Test
    fun `delayUntilNextAnchorMs handles DST spring-forward cleanly`() {
        // 2026-03-08 is US DST spring-forward (02:00 jumps to 03:00 -> 00:00 to 12:00 is 11 real hours)
        val nyZone = ZoneId.of("America/New_York")
        val midnightDst = ZonedDateTime.of(2026, 3, 8, 0, 0, 0, 0, nyZone)

        val nextAnchor = WidgetMoodAnchorLogic.nextAnchorTime(midnightDst)
        assertEquals(12, nextAnchor.hour)
        assertEquals(Duration.ofHours(11).toMillis(), WidgetMoodAnchorLogic.delayUntilNextAnchorMs(midnightDst))
    }

    // endregion

    // region Offline Mood Transition Rules

    @Test
    fun `unsecured active streak progresses cleanly across morning midday evening and night anchors`() {
        val initial = WidgetSnapshot(
            currentStreak = 6,
            flameMood = FlameMood.MORNING_CALM,
            streakState = StreakState.NONE,
            statusSubtitle = WidgetSnapshot.DEFAULT_STATUS_SUBTITLE,
            snapshotDate = today.toString(),
            updatedAtEpochMs = 1_000L,
        )

        val atMidday = WidgetMoodAnchorLogic.computeScheduledSnapshot(
            existing = initial,
            today = today,
            localHour = 12,
            nowEpochMs = 2_000L,
        )
        assertEquals(FlameMood.MIDDAY_FROWN, atMidday.flameMood)
        assertEquals(StreakState.NONE, atMidday.streakState)
        assertEquals("Build today's momentum", atMidday.statusSubtitle)

        val atEvening = WidgetMoodAnchorLogic.computeScheduledSnapshot(
            existing = atMidday,
            today = today,
            localHour = 17,
            nowEpochMs = 3_000L,
        )
        assertEquals(FlameMood.EVENING_ANNOYED, atEvening.flameMood)
        assertEquals("Lock in your Spark soon", atEvening.statusSubtitle)

        val atNight = WidgetMoodAnchorLogic.computeScheduledSnapshot(
            existing = atEvening,
            today = today,
            localHour = 21,
            nowEpochMs = 4_000L,
        )
        assertEquals(FlameMood.NIGHT_CRITICAL, atNight.flameMood)
        assertEquals("Save your streak tonight", atNight.statusSubtitle)
        assertEquals(6, atNight.currentStreak)
        assertEquals(today.toString(), atNight.snapshotDate)
    }

    @Test
    fun `secured SPARK and BLAZE moods are preserved across midday evening and night anchors on same day`() {
        val sparkSnapshot = WidgetSnapshot(
            currentStreak = 8,
            flameMood = FlameMood.SPARK_SECURED,
            streakState = StreakState.SPARK,
            statusSubtitle = "Spark secured today",
            snapshotDate = today.toString(),
            updatedAtEpochMs = 10_000L,
        )

        listOf(12, 17, 21).forEach { anchorHour ->
            val updated = WidgetMoodAnchorLogic.computeScheduledSnapshot(
                existing = sparkSnapshot,
                today = today,
                localHour = anchorHour,
                nowEpochMs = 20_000L,
            )
            assertEquals(FlameMood.SPARK_SECURED, updated.flameMood)
            assertEquals(StreakState.SPARK, updated.streakState)
            assertEquals("Spark secured today", updated.statusSubtitle)
            assertEquals(8, updated.currentStreak)
        }

        val blazeSnapshot = WidgetSnapshot(
            currentStreak = 12,
            flameMood = FlameMood.BLAZE_ACTIVE,
            streakState = StreakState.BLAZE,
            statusSubtitle = "+50% Bonus XP active",
            snapshotDate = today.toString(),
            updatedAtEpochMs = 10_000L,
        )

        listOf(12, 17, 21).forEach { anchorHour ->
            val updated = WidgetMoodAnchorLogic.computeScheduledSnapshot(
                existing = blazeSnapshot,
                today = today,
                localHour = anchorHour,
                nowEpochMs = 30_000L,
            )
            assertEquals(FlameMood.BLAZE_ACTIVE, updated.flameMood)
            assertEquals(StreakState.BLAZE, updated.streakState)
            assertEquals("+50% Bonus XP active", updated.statusSubtitle)
            assertEquals(12, updated.currentStreak)
        }
    }

    @Test
    fun `midnight anchor resets secured yesterday snapshot to MORNING_CALM and StreakState NONE for new day`() {
        val yesterdayBlaze = WidgetSnapshot(
            currentStreak = 15,
            flameMood = FlameMood.BLAZE_ACTIVE,
            streakState = StreakState.BLAZE,
            statusSubtitle = "+50% Bonus XP active",
            snapshotDate = today.toString(),
            updatedAtEpochMs = 50_000L,
        )

        val atMidnight = WidgetMoodAnchorLogic.computeScheduledSnapshot(
            existing = yesterdayBlaze,
            today = tomorrow,
            localHour = 0,
            nowEpochMs = 60_000L,
        )

        assertEquals(FlameMood.MORNING_CALM, atMidnight.flameMood)
        assertEquals(StreakState.NONE, atMidnight.streakState)
        assertEquals(15, atMidnight.currentStreak)
        assertEquals(tomorrow.toString(), atMidnight.snapshotDate)
        assertEquals(WidgetSnapshot.DEFAULT_STATUS_SUBTITLE, atMidnight.statusSubtitle)
    }

    @Test
    fun `first wake on new day at midday resets yesterday secured state to MIDDAY_FROWN`() {
        val yesterdaySpark = WidgetSnapshot(
            currentStreak = 4,
            flameMood = FlameMood.SPARK_SECURED,
            streakState = StreakState.SPARK,
            statusSubtitle = "Spark secured today",
            snapshotDate = today.toString(),
            updatedAtEpochMs = 50_000L,
        )

        val nextDayMidday = WidgetMoodAnchorLogic.computeScheduledSnapshot(
            existing = yesterdaySpark,
            today = tomorrow,
            localHour = 13,
            nowEpochMs = 90_000L,
        )

        assertEquals(FlameMood.MIDDAY_FROWN, nextDayMidday.flameMood)
        assertEquals(StreakState.NONE, nextDayMidday.streakState)
        assertEquals(4, nextDayMidday.currentStreak)
        assertEquals(tomorrow.toString(), nextDayMidday.snapshotDate)
    }

    // endregion
}
