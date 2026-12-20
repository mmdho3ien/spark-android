package com.spark.app.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.core.designsystem.FontDisplay
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.InvertedToggleSwitch
import com.spark.app.core.designsystem.components.SparkBottomSheet
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.domain.engine.RankInfo

/**
 * Clean center-aligned Profile & Settings bottom sheet accessible from the Today top bar.
 * Displays centered identity header (avatar, name, email, rank badge), airy feedback toggles
 * with [InvertedToggleSwitch], and a centered Sign Out action.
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
    val radii = SparkTheme.radii

    SparkBottomSheet(
        title = "Settings",
        onDismiss = onDismiss,
        bodySpacing = 22.dp,
        horizontalAlignment = Alignment.CenterHorizontally,
        footer = {
            TactileCard(
                modifier = Modifier.fillMaxWidth(0.74f),
                variant = TactileCardVariant.Compact,
                containerColor = colors.surfaceTactile,
                borderColor = colors.semanticDanger.copy(alpha = 0.50f),
                lipColor = colors.semanticDanger.copy(alpha = 0.30f),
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
                        style = typography.titleMedium.copy(
                            color = colors.semanticDanger,
                            textAlign = TextAlign.Center,
                        ),
                    )
                }
            }
        },
    ) {
        // Centered identity stack: 64dp avatar -> bold name -> muted email -> compact Rank badge
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceFeatured)
                    .border(2.dp, colors.accentPrimary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = initial,
                    style = typography.displayLarge.copy(
                        fontFamily = FontDisplay,
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                        color = colors.accentPrimaryGlow,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            BasicText(
                text = displayName,
                style = typography.ctaLabel.copy(
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!email.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                BasicText(
                    text = email,
                    style = typography.bodySmall.copy(
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (rankInfo != null) {
                Spacer(modifier = Modifier.height(10.dp))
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
                        .padding(horizontal = 12.dp, vertical = 5.dp),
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
        }

        // Clean, airy preferences block (zero filler subtitles, 16.dp rhythm)
        val blockShape = RoundedCornerShape(radii.compactCard)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(blockShape)
                .background(colors.surfaceElevated)
                .border(width = 1.dp, color = colors.borderSubtle, shape = blockShape)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsToggleRow(
                label = "Haptic feedback",
                checked = hapticsEnabled,
                onCheckedChange = onHapticsChange,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.borderSubtle),
            )
            SettingsToggleRow(
                label = "Sound effects",
                checked = soundEnabled,
                onCheckedChange = onSoundChange,
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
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
