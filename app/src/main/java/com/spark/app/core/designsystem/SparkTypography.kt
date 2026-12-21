package com.spark.app.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.spark.app.R

val FontDisplay: FontFamily = FontFamily(
    Font(resId = R.font.bricolage_grotesque_bold, weight = FontWeight.Bold),
    Font(resId = R.font.bricolage_grotesque_extrabold, weight = FontWeight.ExtraBold),
)

val FontUi: FontFamily = FontFamily(
    Font(resId = R.font.plus_jakarta_sans_medium, weight = FontWeight.Medium),
    Font(resId = R.font.plus_jakarta_sans_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.plus_jakarta_sans_bold, weight = FontWeight.Bold),
)

/**
 * Spark dual typography system pairing Bricolage Grotesque (display) with Plus Jakarta Sans (UI).
 */
@Immutable
data class SparkTypography(
    val timerHero: TextStyle = TextStyle(
        fontFamily = FontDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 64.sp,
        lineHeight = 68.sp,
        letterSpacing = (-0.02).em,
        fontFeatureSettings = "tnum",
    ),
    val displayLarge: TextStyle = TextStyle(
        fontFamily = FontDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.02).em,
    ),
    val displayMedium: TextStyle = TextStyle(
        fontFamily = FontDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.02).em,
    ),
    val ctaLabel: TextStyle = TextStyle(
        fontFamily = FontDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.02).em,
    ),
    val sectionTitle: TextStyle = TextStyle(
        fontFamily = FontDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.02).em,
    ),
    val compactCtaLabel: TextStyle = TextStyle(
        fontFamily = FontDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.01).em,
    ),
    val titleMedium: TextStyle = TextStyle(
        fontFamily = FontUi,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    ),
    val bodyMedium: TextStyle = TextStyle(
        fontFamily = FontUi,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    val bodySmall: TextStyle = TextStyle(
        fontFamily = FontUi,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    val sectionOverline: TextStyle = TextStyle(
        fontFamily = FontUi,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.08.em,
    ),
)

/**
 * Applies tabular numerals (`tnum`) to any Spark typography style for jitter-free timers,
 * XP counters, scores, and countdown badges.
 */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
