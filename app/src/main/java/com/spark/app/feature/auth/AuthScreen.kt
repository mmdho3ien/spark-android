package com.spark.app.feature.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SparkMascot

@Composable
fun AuthScreen(
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activityContext = LocalContext.current

    AuthScreenContent(
        uiState = uiState,
        onContinueWithGoogle = { viewModel.signInWithGoogle(activityContext) },
        onDismissError = viewModel::dismissError,
        modifier = modifier,
    )
}

@Composable
internal fun AuthScreenContent(
    uiState: AuthUiState,
    onContinueWithGoogle: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas)
            .systemBarsPadding()
            .padding(horizontal = spacing.screenHorizontal, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Brand hero
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SparkMascot(
                mood = if (uiState.isLoading) FlameMood.BLAZE_ACTIVE else FlameMood.SPARK_SECURED,
                size = 128.dp,
            )

            Spacer(modifier = Modifier.height(24.dp))

            BasicText(
                text = "Spark",
                style = typography.displayLarge.copy(
                    color = colors.textPrimary,
                ),
            )

            Spacer(modifier = Modifier.height(10.dp))

            BasicText(
                text = "Ignite daily discipline across study,\nprojects, and routines.",
                style = typography.bodyMedium.copy(
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                ),
            )
        }

        // Bottom CTA + error feedback
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                visible = uiState.errorMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                val message = uiState.errorMessage.orEmpty()
                val bannerShape = RoundedCornerShape(radii.compactCard)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .clip(bannerShape)
                        .background(colors.surfaceElevated)
                        .border(
                            width = 1.5.dp,
                            color = colors.semanticDanger.copy(alpha = 0.55f),
                            shape = bannerShape,
                        )
                        .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = message,
                        style = typography.bodySmall.copy(color = colors.semanticDanger),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) {
                                feedback.performLightClick(view)
                                onDismissError()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        AuthDismissIcon(tint = colors.semanticDanger)
                    }
                }
            }

            PrimaryPillButton(
                text = if (uiState.isLoading) "Signing in..." else "Continue with Google",
                onClick = onContinueWithGoogle,
                isLoading = uiState.isLoading,
                leadingIcon = {
                    MonochromeGoogleMark(color = colors.ctaPrimaryText)
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(14.dp))

            BasicText(
                text = "Syncs your streaks and progress securely with Google.",
                style = typography.bodySmall.copy(
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                ),
            )
        }
    }
}

@Composable
private fun MonochromeGoogleMark(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val strokeWidth = 2.4.dp.toPx()
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        drawArc(
            color = color,
            startAngle = -35f,
            sweepAngle = 315f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width - inset, size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun AuthDismissIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(14.dp)) {
        val stroke = 2.dp.toPx()
        val inset = size.width * 0.2f
        drawLine(
            color = tint,
            start = Offset(inset, inset),
            end = Offset(size.width - inset, size.height - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(size.width - inset, inset),
            end = Offset(inset, size.height - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}
