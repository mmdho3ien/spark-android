package com.spark.app.widget

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.spark.app.R
import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.data.local.WidgetSnapshot

/**
 * Pure visual mappings for the Spark Living Home Screen Widget.
 * Strictly adheres to the Midnight Ink dark-only palette and Zero Orange policy.
 */
object SparkWidgetAssets {

    val AccentPrimary: Color = Color(0xFF9C7CFF)
    val AccentPrimaryGlow: Color = Color(0xFFC4B0FF)
    val TextPrimary: Color = Color(0xFFF5F6FA)
    val TextSecondary: Color = Color(0xFF9B9EB5)
    val SemanticDanger: Color = Color(0xFFFF5C7A)

    /**
     * Maps each of the 6 [FlameMood] states to its matching Glance vector drawable.
     */
    @DrawableRes
    fun mascotDrawableRes(mood: FlameMood): Int = when (mood) {
        FlameMood.MORNING_CALM -> R.drawable.ic_spark_mascot_morning_calm
        FlameMood.MIDDAY_FROWN -> R.drawable.ic_spark_mascot_midday_frown
        FlameMood.EVENING_ANNOYED -> R.drawable.ic_spark_mascot_evening_annoyed
        FlameMood.NIGHT_CRITICAL -> R.drawable.ic_spark_mascot_night_critical
        FlameMood.SPARK_SECURED -> R.drawable.ic_spark_mascot_spark_secured
        FlameMood.BLAZE_ACTIVE -> R.drawable.ic_spark_mascot_blaze_active
    }

    /**
     * Container drawable matching Midnight Ink (#0B0B14) with a lavender accent border when Blaze is active.
     */
    @DrawableRes
    fun containerDrawableRes(mood: FlameMood): Int = when (mood) {
        FlameMood.BLAZE_ACTIVE -> R.drawable.bg_widget_blaze_border
        else -> R.drawable.bg_widget_midnight
    }

    /**
     * Short uppercase status eyebrow displayed in the wide widget layout.
     */
    fun moodEyebrow(snapshot: WidgetSnapshot): String = when {
        snapshot.flameMood == FlameMood.BLAZE_ACTIVE -> "BLAZE ACTIVE"
        snapshot.flameMood == FlameMood.SPARK_SECURED -> "SPARK SECURED"
        snapshot.currentStreak == 0 -> "IGNITE DAY 1"
        snapshot.flameMood == FlameMood.NIGHT_CRITICAL -> "STREAK AT RISK"
        snapshot.flameMood == FlameMood.EVENING_ANNOYED -> "EVENING PUSH"
        snapshot.flameMood == FlameMood.MIDDAY_FROWN -> "KEEP MOVING"
        else -> "MORNING SPARK"
    }

    /**
     * Accent color for the mood eyebrow / critical warning text.
     * Uses SemanticDanger (#FF5C7A) strictly for NIGHT_CRITICAL when an active streak is at risk.
     */
    fun eyebrowColor(snapshot: WidgetSnapshot): Color = when {
        snapshot.flameMood == FlameMood.BLAZE_ACTIVE -> AccentPrimaryGlow
        snapshot.flameMood == FlameMood.SPARK_SECURED -> AccentPrimary
        snapshot.flameMood == FlameMood.NIGHT_CRITICAL && snapshot.currentStreak > 0 -> SemanticDanger
        else -> AccentPrimary
    }

    /**
     * Subtitle text color; shifts to critical alert text only when an active streak is in night danger.
     */
    fun subtitleColor(snapshot: WidgetSnapshot): Color =
        if (snapshot.flameMood == FlameMood.NIGHT_CRITICAL && snapshot.currentStreak > 0) {
            SemanticDanger
        } else {
            TextSecondary
        }

    /**
     * Compact streak label for 2x2 square layout (e.g., "12d" or "Day 1").
     */
    fun compactStreakLabel(snapshot: WidgetSnapshot): String =
        if (snapshot.currentStreak > 0) {
            "${snapshot.currentStreak}d"
        } else {
            "Day 1"
        }

    /**
     * Wide streak headline for 3x2 / 4x2 horizontal layout.
     */
    fun wideStreakLabel(snapshot: WidgetSnapshot): String = when {
        snapshot.currentStreak == 1 -> "1 Day Streak"
        snapshot.currentStreak > 1 -> "${snapshot.currentStreak} Day Streak"
        else -> "Start Day 1"
    }

    /**
     * Resolved subtitle text, falling back to a mood-appropriate nudge if blank.
     */
    fun resolvedSubtitle(snapshot: WidgetSnapshot): String =
        snapshot.statusSubtitle.takeIf { it.isNotBlank() } ?: defaultSubtitleForMood(
            mood = snapshot.flameMood,
            currentStreak = snapshot.currentStreak,
        )

    fun defaultSubtitleForMood(
        mood: FlameMood,
        currentStreak: Int,
    ): String = when {
        mood == FlameMood.BLAZE_ACTIVE -> "+50% Bonus XP active"
        mood == FlameMood.SPARK_SECURED -> "Spark secured today"
        currentStreak == 0 -> WidgetSnapshot.DEFAULT_STATUS_SUBTITLE
        mood == FlameMood.NIGHT_CRITICAL -> "Save your streak tonight"
        mood == FlameMood.EVENING_ANNOYED -> "Lock in your Spark soon"
        mood == FlameMood.MIDDAY_FROWN -> "Build today's momentum"
        else -> WidgetSnapshot.DEFAULT_STATUS_SUBTITLE
    }
}
