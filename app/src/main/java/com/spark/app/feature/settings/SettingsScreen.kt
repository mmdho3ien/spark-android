package com.spark.app.feature.settings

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.FontDisplay
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.InvertedToggleSwitch
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.SparkConfirmSheet
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant

/**
 * Full-screen center-aligned Settings screen (T6.3).
 *
 * Layout:
 * - Clean top bar with circular back button and centered `Settings` title (no uppercase eyebrow)
 * - Centered avatar initial & profile block (name, email, Rank badge)
 * - Feedback toggles (`InvertedToggleSwitch`) inside `SoftElevatedCard`
 * - Full-width Sign Out action guarded by `SparkConfirmSheet`
 * - Concise app version footer
 */
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreenContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onHapticsChange = viewModel::setHapticsEnabled,
        onSoundChange = viewModel::setSoundEnabled,
        onSignOut = onSignOut,
        modifier = modifier,
    )
}

@Composable
private fun SettingsScreenContent(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    var showSignOutConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = spacing.screenHorizontal),
        ) {
            // Top bar: Back button left + centered Settings title (no decorative eyebrow)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(1.5.dp, colors.borderTactile, CircleShape)
                        .clickable(role = Role.Button) {
                            feedback.performLightClick(view)
                            onNavigateBack()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    SettingsBackArrowIcon(tint = colors.textPrimary, size = 18.dp)
                }

                BasicText(
                    text = "Settings",
                    style = typography.displayMedium.copy(
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    ),
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                // Centered profile identity block
                val initial = uiState.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceFeatured)
                        .border(1.5.dp, colors.accentPrimary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = initial,
                        style = typography.displayLarge.copy(
                            fontFamily = FontDisplay,
                            color = colors.accentPrimaryGlow,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                BasicText(
                    text = uiState.displayName,
                    style = typography.displayMedium.copy(
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (!uiState.email.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(5.dp))
                    BasicText(
                        text = uiState.email,
                        style = typography.bodySmall.copy(
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val rankInfo = uiState.rankInfo
                if (rankInfo != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val badgeShape = RoundedCornerShape(radii.pill)
                    Box(
                        modifier = Modifier
                            .clip(badgeShape)
                            .background(colors.semanticXp.copy(alpha = 0.14f))
                            .border(
                                width = 1.dp,
                                color = colors.semanticXp.copy(alpha = 0.35f),
                                shape = badgeShape,
                            )
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "Rank ${rankInfo.rank} · ${rankInfo.title}",
                            style = typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.semanticXp,
                            ),
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Preferences card reusing SoftElevatedCard
                SoftElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        SettingsPreferenceRow(
                            label = "Haptic feedback",
                            checked = uiState.hapticsEnabled,
                            onCheckedChange = onHapticsChange,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.borderSubtle),
                        )
                        SettingsPreferenceRow(
                            label = "Sound effects",
                            checked = uiState.soundEnabled,
                            onCheckedChange = onSoundChange,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Sign Out action aligned to card width
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = TactileCardVariant.Compact,
                    containerColor = colors.surfaceTactile,
                    borderColor = colors.semanticDanger.copy(alpha = 0.50f),
                    lipColor = colors.semanticDangerLip.copy(alpha = 0.45f),
                    onClick = { showSignOutConfirm = true },
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "Sign Out",
                            style = typography.titleMedium.copy(
                                color = colors.semanticDanger,
                                textAlign = TextAlign.Center,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Concise centered app version footer
            BasicText(
                text = uiState.appVersionLabel,
                style = typography.bodySmall.copy(
                    fontSize = 12.sp,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
            )
        }

        if (showSignOutConfirm) {
            SparkConfirmSheet(
                title = "Sign Out?",
                message = "Your streaks and progress stay safely synced to your Google account.",
                confirmLabel = "Sign Out",
                onConfirm = {
                    showSignOutConfirm = false
                    onSignOut()
                },
                onDismiss = { showSignOutConfirm = false },
            )
        }
    }
}

@Composable
private fun SettingsPreferenceRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label,
            style = typography.bodyMedium.copy(
                fontSize = 16.sp,
                lineHeight = 20.sp,
                color = colors.textPrimary,
            ),
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        InvertedToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun SettingsBackArrowIcon(
    tint: Color,
    size: Dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()
        val path = Path().apply {
            moveTo(w * 0.62f, h * 0.22f)
            lineTo(w * 0.32f, h * 0.50f)
            lineTo(w * 0.62f, h * 0.78f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
