package com.spark.app.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.SparkTheme

/**
 * 12dp-tall pill progress bar with spring-animated fill in AccentPrimary (#9C7CFF)
 * or SemanticMastery (#2CE59B).
 */
@Composable
fun ThickProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    isMastery: Boolean = false,
    fillColor: Color = if (isMastery) SparkTheme.colors.semanticMastery else SparkTheme.colors.accentPrimary,
    trackColor: Color = SparkTheme.colors.trackBg,
    height: Dp = 12.dp,
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "thickProgressBarFill",
    )
    val animatedFillColor by animateColorAsState(
        targetValue = fillColor,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
        label = "thickProgressBarColor",
    )

    val pillShape = RoundedCornerShape(SparkTheme.radii.pill)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(pillShape)
            .background(trackColor),
    ) {
        if (animatedProgress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = animatedProgress)
                    .clip(pillShape)
                    .background(animatedFillColor),
            )
        }
    }
}
