package com.spark.app.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.spark.app.core.feedback.FeedbackController
import com.spark.app.core.feedback.NoOpFeedbackController

val LocalSparkColors = staticCompositionLocalOf { SparkColors() }
val LocalSparkTypography = staticCompositionLocalOf { SparkTypography() }
val LocalSparkSpacing = staticCompositionLocalOf { SparkSpacing() }
val LocalSparkRadii = staticCompositionLocalOf { SparkRadii() }
val LocalFeedbackController = staticCompositionLocalOf<FeedbackController> { NoOpFeedbackController }

/**
 * Spark custom Compose Foundation theme wrapper.
 * Strictly Midnight Ink dark-only; zero Material 3 theme delegation.
 */
@Composable
fun SparkTheme(
    colors: SparkColors = SparkColors(),
    typography: SparkTypography = SparkTypography(),
    spacing: SparkSpacing = SparkSpacing(),
    radii: SparkRadii = SparkRadii(),
    feedbackController: FeedbackController = NoOpFeedbackController,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalSparkColors provides colors,
        LocalSparkTypography provides typography,
        LocalSparkSpacing provides spacing,
        LocalSparkRadii provides radii,
        LocalFeedbackController provides feedbackController,
        content = content,
    )
}

object SparkTheme {
    val colors: SparkColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSparkColors.current

    val typography: SparkTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalSparkTypography.current

    val spacing: SparkSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalSparkSpacing.current

    val radii: SparkRadii
        @Composable
        @ReadOnlyComposable
        get() = LocalSparkRadii.current

    val feedback: FeedbackController
        @Composable
        @ReadOnlyComposable
        get() = LocalFeedbackController.current
}
