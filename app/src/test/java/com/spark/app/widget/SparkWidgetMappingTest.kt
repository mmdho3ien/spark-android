package com.spark.app.widget

import com.spark.app.R
import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.data.local.WidgetSnapshot
import com.spark.app.domain.model.StreakState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SparkWidgetMappingTest {

    @Test
    fun `all 6 FlameMood states map to distinct mascot drawables`() {
        val mapped = FlameMood.entries.map { mood -> SparkWidgetAssets.mascotDrawableRes(mood) }
        assertEquals(6, FlameMood.entries.size)
        assertEquals(6, mapped.toSet().size)
        assertEquals(R.drawable.ic_spark_mascot_morning_calm, SparkWidgetAssets.mascotDrawableRes(FlameMood.MORNING_CALM))
        assertEquals(R.drawable.ic_spark_mascot_midday_frown, SparkWidgetAssets.mascotDrawableRes(FlameMood.MIDDAY_FROWN))
        assertEquals(R.drawable.ic_spark_mascot_evening_annoyed, SparkWidgetAssets.mascotDrawableRes(FlameMood.EVENING_ANNOYED))
        assertEquals(R.drawable.ic_spark_mascot_night_critical, SparkWidgetAssets.mascotDrawableRes(FlameMood.NIGHT_CRITICAL))
        assertEquals(R.drawable.ic_spark_mascot_spark_secured, SparkWidgetAssets.mascotDrawableRes(FlameMood.SPARK_SECURED))
        assertEquals(R.drawable.ic_spark_mascot_blaze_active, SparkWidgetAssets.mascotDrawableRes(FlameMood.BLAZE_ACTIVE))
    }

    @Test
    fun `blaze active uses lavender accent border while other moods use midnight border`() {
        assertEquals(
            R.drawable.bg_widget_blaze_border,
            SparkWidgetAssets.containerDrawableRes(FlameMood.BLAZE_ACTIVE),
        )
        FlameMood.entries
            .filter { it != FlameMood.BLAZE_ACTIVE }
            .forEach { mood ->
                assertEquals(
                    R.drawable.bg_widget_midnight,
                    SparkWidgetAssets.containerDrawableRes(mood),
                )
            }
    }

    @Test
    fun `defensive enum parsing falls back safely for unknown or null values`() {
        assertEquals(FlameMood.MORNING_CALM, WidgetSnapshot.parseFlameMood(null))
        assertEquals(FlameMood.MORNING_CALM, WidgetSnapshot.parseFlameMood("UNKNOWN_MOOD"))
        assertEquals(FlameMood.BLAZE_ACTIVE, WidgetSnapshot.parseFlameMood("BLAZE_ACTIVE"))

        assertEquals(StreakState.NONE, WidgetSnapshot.parseStreakState(null))
        assertEquals(StreakState.NONE, WidgetSnapshot.parseStreakState("INVALID"))
        assertEquals(StreakState.SPARK, WidgetSnapshot.parseStreakState("SPARK"))
    }

    @Test
    fun `critical warning color applies strictly to NIGHT_CRITICAL with active streak`() {
        val dayOneNight = WidgetSnapshot(
            currentStreak = 0,
            flameMood = FlameMood.NIGHT_CRITICAL,
        )
        val activeStreakNight = WidgetSnapshot(
            currentStreak = 5,
            flameMood = FlameMood.NIGHT_CRITICAL,
        )

        assertNotEquals(SparkWidgetAssets.SemanticDanger, SparkWidgetAssets.eyebrowColor(dayOneNight))
        assertEquals(SparkWidgetAssets.TextSecondary, SparkWidgetAssets.subtitleColor(dayOneNight))

        assertEquals(SparkWidgetAssets.SemanticDanger, SparkWidgetAssets.eyebrowColor(activeStreakNight))
        assertEquals(SparkWidgetAssets.SemanticDanger, SparkWidgetAssets.subtitleColor(activeStreakNight))
    }

    @Test
    fun `streak labels and fallback subtitles format cleanly`() {
        val dayOne = WidgetSnapshot(currentStreak = 0, statusSubtitle = "")
        assertEquals("Day 1", SparkWidgetAssets.compactStreakLabel(dayOne))
        assertEquals("Start Day 1", SparkWidgetAssets.wideStreakLabel(dayOne))
        assertEquals(WidgetSnapshot.DEFAULT_STATUS_SUBTITLE, SparkWidgetAssets.resolvedSubtitle(dayOne))

        val oneDay = WidgetSnapshot(
            currentStreak = 1,
            flameMood = FlameMood.SPARK_SECURED,
            streakState = StreakState.SPARK,
            statusSubtitle = "Spark secured",
        )
        assertEquals("1d", SparkWidgetAssets.compactStreakLabel(oneDay))
        assertEquals("1 Day Streak", SparkWidgetAssets.wideStreakLabel(oneDay))
        assertEquals("Spark secured", SparkWidgetAssets.resolvedSubtitle(oneDay))

        val multiDayBlaze = WidgetSnapshot(
            currentStreak = 14,
            flameMood = FlameMood.BLAZE_ACTIVE,
            streakState = StreakState.BLAZE,
            statusSubtitle = "",
        )
        assertEquals("14d", SparkWidgetAssets.compactStreakLabel(multiDayBlaze))
        assertEquals("14 Day Streak", SparkWidgetAssets.wideStreakLabel(multiDayBlaze))
        assertEquals("+50% Bonus XP active", SparkWidgetAssets.resolvedSubtitle(multiDayBlaze))
    }
}
