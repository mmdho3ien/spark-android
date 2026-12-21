package com.spark.app.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spark spacing and tactile geometry tokens.
 */
@Immutable
data class SparkSpacing(
    val screenHorizontal: Dp = 20.dp,
    val sectionVertical: Dp = 24.dp,
    val cardStackStandard: Dp = 12.dp,
    val cardStackCompact: Dp = 8.dp,
    val tactileStandardVertical: Dp = 16.dp,
    val tactileStandardHorizontal: Dp = 18.dp,
    val tactileCompactVertical: Dp = 12.dp,
    val tactileCompactHorizontal: Dp = 14.dp,
    val tactileBorderWidth: Dp = 1.5.dp,
    val tactileLipHeight: Dp = 4.dp,
    val tactilePressDepth: Dp = 3.dp,
)

/**
 * Spark corner radius tokens.
 */
@Immutable
data class SparkRadii(
    val card: Dp = 22.dp,
    val compactCard: Dp = 18.dp,
    val pill: Dp = 999.dp,
    val badge: Dp = 12.dp,
    val sheetTop: Dp = 28.dp,
)
