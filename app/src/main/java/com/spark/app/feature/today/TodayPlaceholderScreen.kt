package com.spark.app.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.SparkMascot
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.data.auth.AuthUser
import com.spark.app.domain.model.UserProfile

/**
 * Phase 2 verification placeholder for the Today tab.
 * Displays the signed-in Google account, synced Firestore profile state, and a temporary Sign Out button.
 */
@Composable
fun TodayPlaceholderScreen(
    user: AuthUser,
    profile: UserProfile?,
    isInitializing: Boolean,
    initError: String?,
    onSignOut: () -> Unit,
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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.screenHorizontal, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BasicText(
                    text = "TODAY",
                    style = typography.sectionOverline.copy(color = colors.accentPrimary),
                )
                BasicText(
                    text = "Today",
                    style = typography.displayLarge.copy(color = colors.textPrimary),
                )
            }
            SparkMascot(
                mood = FlameMood.MORNING_CALM,
                size = 56.dp,
            )
        }

        TactileCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText(
                    text = "SIGNED-IN ACCOUNT",
                    style = typography.sectionOverline.copy(color = colors.textSecondary),
                )
                BasicText(
                    text = profile?.displayName?.ifBlank { null }
                        ?: user.displayName.ifBlank { "Spark User" },
                    style = typography.titleMedium.copy(color = colors.textPrimary),
                )
                if (!user.email.isNullOrBlank()) {
                    BasicText(
                        text = user.email,
                        style = typography.bodySmall.copy(color = colors.textSecondary),
                    )
                }
                BasicText(
                    text = "UID: ${user.uid.take(12)}...",
                    style = typography.bodySmall.copy(color = colors.textMuted),
                )
            }
        }

        SoftElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicText(
                    text = "FIRESTORE PROFILE & ROLLOVER",
                    style = typography.sectionOverline.copy(color = colors.textSecondary),
                )
                when {
                    isInitializing -> {
                        BasicText(
                            text = "Syncing profile and checking daily rollover...",
                            style = typography.bodyMedium.copy(color = colors.accentPrimaryGlow),
                        )
                    }
                    profile != null -> {
                        BasicText(
                            text = "Rank ${profile.rank}  •  ${profile.xp} XP  •  ${profile.currentStreak}d Streak",
                            style = typography.bodyMedium.copy(color = colors.semanticXp),
                        )
                        BasicText(
                            text = "Main Freezes: ${profile.mainFreezes}/3  •  Routine Freezes: ${profile.routineFreezes}/3",
                            style = typography.bodySmall.copy(color = colors.textSecondary),
                        )
                        BasicText(
                            text = "Last Rollover: ${profile.lastRolloverDate ?: "Pending"}",
                            style = typography.bodySmall.copy(color = colors.semanticMastery),
                        )
                    }
                    else -> {
                        BasicText(
                            text = "Waiting for Firestore profile document...",
                            style = typography.bodySmall.copy(color = colors.textSecondary),
                        )
                    }
                }
                if (!initError.isNullOrBlank()) {
                    BasicText(
                        text = initError,
                        style = typography.bodySmall.copy(color = colors.semanticDanger),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        PrimaryPillButton(
            text = "Sign Out",
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
