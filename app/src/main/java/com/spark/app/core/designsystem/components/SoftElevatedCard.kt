package com.spark.app.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.spark.app.core.designsystem.SparkTheme

/**
 * Borderless elevated container on SurfaceElevated (#1B1C2B) with 22dp radius.
 * Used for character speech bubbles, routine groups, and setup checklists.
 */
@Composable
fun SoftElevatedCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SparkTheme.colors.surfaceElevated,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = SparkTheme.spacing.tactileStandardHorizontal,
        vertical = SparkTheme.spacing.tactileStandardVertical,
    ),
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(SparkTheme.radii.card)

    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .padding(contentPadding),
        content = content,
    )
}
