package com.spark.app.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.InvertedToggleSwitch
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.SparkBottomSheet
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

    SparkBottomSheet(
        title = "Settings",
        onDismiss = onDismiss,
        footer = {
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
        },
    ) {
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
                            text = "Rank ${rankInfo.rank} · ${rankInfo.title}",
                            style = typography.bodySmall.copy(color = colors.semanticXp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Feedback toggles (zero filler subtitles)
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
                    BasicText(
                        text = "Haptic feedback",
                        style = typography.titleMedium.copy(color = colors.textPrimary),
                        modifier = Modifier.weight(1f),
                    )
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
                    BasicText(
                        text = "Sound effects",
                        style = typography.titleMedium.copy(color = colors.textPrimary),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    InvertedToggleSwitch(
                        checked = soundEnabled,
                        onCheckedChange = onSoundChange,
                    )
                }
            }
        }
    }
}
