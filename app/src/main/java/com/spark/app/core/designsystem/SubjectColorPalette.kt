package com.spark.app.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Canonical Pastel-Vivid subject and project color palette from `docs/design-system.md`.
 * Keys match the Firestore `colorKey` values resolved across Today, Study, and Projects.
 */
@Immutable
data class SubjectColorOption(
    val key: String,
    val label: String,
)

object SubjectColorPalette {
    const val BLUE = "blue"
    const val PINK = "pink"
    const val MINT = "mint"
    const val YELLOW = "yellow"
    const val PURPLE = "purple"
    const val PEACH = "peach"

    val options: List<SubjectColorOption> = listOf(
        SubjectColorOption(key = BLUE, label = "Blue"),
        SubjectColorOption(key = PINK, label = "Pink"),
        SubjectColorOption(key = MINT, label = "Mint"),
        SubjectColorOption(key = YELLOW, label = "Yellow"),
        SubjectColorOption(key = PURPLE, label = "Purple"),
        SubjectColorOption(key = PEACH, label = "Peach"),
    )

    fun resolve(colorKey: String?, colors: SparkColors): Color = when (colorKey?.lowercase()) {
        BLUE -> colors.subjectBlue
        PINK -> colors.subjectPink
        MINT -> colors.subjectMint
        YELLOW -> colors.subjectYellow
        PURPLE -> colors.subjectPurple
        PEACH -> colors.subjectPeach
        else -> colors.subjectBlue
    }
}
