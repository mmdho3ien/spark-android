package com.spark.app.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.InvertedToggleSwitch
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.domain.engine.RankInfo

/**
 * Clean temporary Profile & Settings bottom sheet accessible from the Today top bar (until T6.3).
 * Displays user info, Haptic feedback & Sound effects [InvertedToggleSwitch] controls, and Sign Out.
 */
@Composable
fun QuickSettingsSheet(
    displayName: String,
    email: String?,
    rankInfo: RankInfo?,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgCanvas.copy(alpha = 0.78f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(sheetShape)
                    .background(colors.surfaceTactile)
                    .border(width = 1.5.dp, color = colors.borderTactile, shape = sheetShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.screenHorizontal, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Sheet drag handle & header
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(radii.pill))
                        .background(colors.borderTactile),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = "PROFILE & SETTINGS",
                            style = typography.sectionOverline.copy(color = colors.accentPrimary),
                        )
                        BasicText(
                            text = "Settings",
                            style = typography.displayMedium.copy(color = colors.textPrimary),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseIcon(tint = colors.textSecondary, size = 16.dp)
                    }
                }

                // User profile card
                SoftElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceFeatured)
                                .border(1.5.dp, colors.accentPrimary, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = initial,
                                style = typography.displayMedium.copy(color = colors.accentPrimaryGlow),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            BasicText(
                                text = displayName,
                                style = typography.titleMedium.copy(color = colors.textPrimary),
                                maxLines = 1,
                            )
                            if (!email.isNullOrBlank()) {
                                BasicText(
                                    text = email,
                                    style = typography.bodySmall.copy(color = colors.textSecondary),
                                    maxLines = 1,
                                )
                            }
                            if (rankInfo != null) {
                                BasicText(
                                    text = "Rank ${rankInfo.rank} • ${rankInfo.title}",
                                    style = typography.bodySmall.copy(color = colors.semanticXp),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Feedback toggles
                BasicText(
                    text = "FEEDBACK",
                    style = typography.sectionOverline.copy(color = colors.textSecondary),
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TactileCard(
                        modifier = Modifier.fillMaxWidth(),
                        variant = TactileCardVariant.Compact,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                BasicText(
                                    text = "Haptic feedback",
                                    style = typography.titleMedium.copy(color = colors.textPrimary),
                                )
                                BasicText(
                                    text = "Tactile clicks and completion pulses",
                                    style = typography.bodySmall.copy(color = colors.textSecondary),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            InvertedToggleSwitch(
                                checked = hapticsEnabled,
                                onCheckedChange = onHapticsChange,
                            )
                        }
                    }

                    TactileCard(
                        modifier = Modifier.fillMaxWidth(),
                        variant = TactileCardVariant.Compact,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                BasicText(
                                    text = "Sound effects",
                                    style = typography.titleMedium.copy(color = colors.textPrimary),
                                )
                                BasicText(
                                    text = "Subtle chimes on completions and milestones",
                                    style = typography.bodySmall.copy(color = colors.textSecondary),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            InvertedToggleSwitch(
                                checked = soundEnabled,
                                onCheckedChange = onSoundChange,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Sign out tactile action
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = TactileCardVariant.Compact,
                    borderColor = colors.semanticDanger.copy(alpha = 0.55f),
                    lipColor = colors.semanticDanger.copy(alpha = 0.35f),
                    onClick = {
                        onDismiss()
                        onSignOut()
                    },
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "Sign Out",
                            style = typography.titleMedium.copy(color = colors.semanticDanger),
                        )
                    }
                }
            }
        }
    }
}
