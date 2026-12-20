package com.spark.app.feature.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.SoftElevatedCard

@Composable
fun ProjectsPlaceholderScreen(
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas)
            .statusBarsPadding()
            .padding(horizontal = spacing.screenHorizontal, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText(
                text = "WORK HUB",
                style = typography.sectionOverline.copy(color = colors.accentPrimary),
            )
            BasicText(
                text = "Projects",
                style = typography.displayLarge.copy(color = colors.textPrimary),
            )
        }

        SoftElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText(
                    text = "Projects & S / M / L Tasks",
                    style = typography.titleMedium.copy(color = colors.textPrimary),
                )
                BasicText(
                    text = "Work & Projects Hub arrives in Phase 5.",
                    style = typography.bodySmall.copy(color = colors.textSecondary),
                )
            }
        }
    }
}
