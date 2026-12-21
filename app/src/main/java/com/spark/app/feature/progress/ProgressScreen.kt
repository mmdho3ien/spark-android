package com.spark.app.feature.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.FontDisplay
import com.spark.app.core.designsystem.SparkColors
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.core.designsystem.components.ThickProgressBar
import com.spark.app.core.designsystem.tabular
import com.spark.app.domain.model.QuestTier
import com.spark.app.domain.model.StreakState
import kotlinx.coroutines.delay

/**
 * Phase 6 (T6.1 + T6.2) — Progress Gamification Hub screen:
 * 1. Clean editorial header (`Progress` + quick Settings button, zero decorative eyebrows)
 * 2. Rank & XP Hero Card (Hexagonal badge, Rank title, XP bar, live `2x XP Booster` chip)
 * 3. Weekly Quests (`Bronze`, `Silver`, `Gold`), `1x` weekly reroll, & Weekly Reward Chest
 * 4. Monthly Streak Calendar (`Spark`, `Blaze`, `Frozen`, missed) + Main & Routine Freeze Wallets
 * 5. Visible Day-1 8-Tier Achievements Grid (`Level 1..8`)
 */
@Composable
fun ProgressScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProgressViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Lightweight UI-scoped countdown tick ONLY while a 2x XP Booster is active
    LaunchedEffect(uiState.boosterExpiresAtEpochMs) {
        val expiresAt = uiState.boosterExpiresAtEpochMs ?: return@LaunchedEffect
        while (true) {
            delay(1_000L)
            viewModel.refreshBoosterClock()
            if (System.currentTimeMillis() >= expiresAt) {
                break
            }
        }
    }

    ProgressScreenContent(
        uiState = uiState,
        onOpenSettings = onOpenSettings,
        onPreviousMonth = viewModel::showPreviousMonth,
        onNextMonth = viewModel::showNextMonth,
        onRerollQuest = viewModel::rerollQuest,
        onClaimRewardChest = { viewModel.claimRewardChest() },
        modifier = modifier,
    )
}

@Composable
private fun ProgressScreenContent(
    uiState: ProgressUiState,
    onOpenSettings: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onRerollQuest: (String) -> Unit,
    onClaimRewardChest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // 1. Clean Editorial Header (no decorative uppercase eyebrow)
            item(key = "progress_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "Progress",
                        style = typography.displayLarge.copy(color = colors.textPrimary),
                    )

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .border(1.5.dp, colors.borderTactile, CircleShape)
                            .clickable(role = Role.Button) {
                                feedback.performLightClick(view)
                                onOpenSettings()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        ProgressSettingsIcon(tint = colors.textPrimary, size = 20.dp)
                    }
                }
            }

            // 2. Rank & XP Hero Card + Active 2x XP Booster Chip
            item(key = "rank_xp_card") {
                RankAndXpHeroCard(
                    uiState = uiState,
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                )
            }

            // 3. Weekly Quests (Bronze, Silver, Gold) + 1x Reroll + Weekly Reward Chest
            item(key = "weekly_quests_section") {
                WeeklyQuestsSection(
                    uiState = uiState,
                    onRerollQuest = onRerollQuest,
                    onClaimRewardChest = onClaimRewardChest,
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                )
            }

            // 4. Streak Calendar & Freeze Wallets
            item(key = "streak_calendar_and_wallets") {
                StreakAndFreezesSection(
                    uiState = uiState,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                )
            }

            // 5. 8-Tier Achievements Grid (All 8 visible Day 1)
            item(key = "achievements_section") {
                AchievementsGridSection(
                    uiState = uiState,
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                )
            }
        }
    }
}

@Composable
private fun RankAndXpHeroCard(
    uiState: ProgressUiState,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val rankInfo = uiState.rankInfo

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        selected = uiState.isXpBoosterActive,
        borderColor = if (uiState.isXpBoosterActive) colors.accentPrimary else colors.borderSubtle,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HexagonalRankBadge(
                    rank = rankInfo.rank,
                    size = 76.dp,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    BasicText(
                        text = "Rank ${rankInfo.rank}",
                        style = typography.sectionOverline.tabular().copy(color = colors.semanticXp),
                    )
                    BasicText(
                        text = rankInfo.title,
                        style = typography.displayMedium.copy(color = colors.textPrimary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ProgressBoltIcon(tint = colors.semanticXp, size = 14.dp)
                        BasicText(
                            text = "${uiState.totalXp} XP",
                            style = typography.titleMedium.tabular().copy(color = colors.semanticXp),
                        )
                    }
                }
            }

            // Active 2x XP Booster chip with live remaining countdown
            if (uiState.isXpBoosterActive && uiState.boosterRemainingLabel != null) {
                val boosterShape = RoundedCornerShape(radii.pill)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(boosterShape)
                        .background(colors.surfaceFeatured)
                        .border(1.5.dp, colors.accentPrimaryGlow.copy(alpha = 0.65f), boosterShape)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProgressBoltIcon(tint = colors.accentPrimaryGlow, size = 15.dp)
                        BasicText(
                            text = "2x XP Booster Active",
                            style = typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentPrimaryGlow,
                            ),
                        )
                    }
                    BasicText(
                        text = uiState.boosterRemainingLabel,
                        style = typography.bodySmall.tabular().copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        ),
                    )
                }
            }

            // XP progress toward next rank
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ThickProgressBar(
                    progress = rankInfo.progressFraction,
                    fillColor = colors.semanticXp,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val xpIntoRank = (rankInfo.totalXp - rankInfo.currentRankFloorXp).coerceAtLeast(0L)
                    val rankSpan = (rankInfo.nextRankThresholdXp - rankInfo.currentRankFloorXp).coerceAtLeast(1L)
                    BasicText(
                        text = "$xpIntoRank / $rankSpan XP",
                        style = typography.bodySmall.tabular().copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                        ),
                    )
                    BasicText(
                        text = "${rankInfo.xpToNextRank} XP to Rank ${rankInfo.rank + 1}",
                        style = typography.bodySmall.tabular().copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyQuestsSection(
    uiState: ProgressUiState,
    onRerollQuest: (String) -> Unit,
    onClaimRewardChest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val spacing = SparkTheme.spacing

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.cardStackStandard),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "Weekly Quests",
                style = typography.sectionTitle.copy(color = colors.textPrimary),
            )
            val chipShape = RoundedCornerShape(radii.pill)
            val chipTint = if (uiState.rerollUsed) colors.textMuted else colors.accentPrimaryGlow
            Row(
                modifier = Modifier
                    .clip(chipShape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.borderSubtle, chipShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                ProgressRerollIcon(tint = chipTint, size = 12.dp)
                BasicText(
                    text = if (uiState.rerollUsed) "Reroll used" else "1 reroll left",
                    style = typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = chipTint,
                    ),
                )
            }
        }

        uiState.quests.forEach { quest ->
            WeeklyQuestCard(
                quest = quest,
                onReroll = { onRerollQuest(quest.id) },
            )
        }

        WeeklyRewardChestCard(
            completedCount = uiState.completedQuestsCount,
            totalCount = uiState.totalQuestsCount,
            isUnlocked = uiState.isChestUnlocked,
            isClaimed = uiState.isChestClaimed,
            willFreezeOverflowToBooster = uiState.willFreezeOverflowToBooster,
            onClaim = onClaimRewardChest,
        )
    }
}

@Composable
private fun WeeklyQuestCard(
    quest: WeeklyQuestItemUiState,
    onReroll: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    // Strictly zero-orange Midnight Ink tier accents:
    // Bronze -> colors.textSecondary, Silver -> colors.rankSilver, Gold -> colors.subjectYellow
    val tierAccent = questTierAccentColor(quest.tier, colors)
    val fillTint = if (quest.isCompleted) colors.semanticMastery else tierAccent
    val borderTint = if (quest.isCompleted) colors.semanticMastery.copy(alpha = 0.55f) else colors.borderSubtle

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        variant = TactileCardVariant.Standard,
        borderColor = borderTint,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val tierShape = RoundedCornerShape(radii.pill)
                    Box(
                        modifier = Modifier
                            .clip(tierShape)
                            .background(tierAccent.copy(alpha = 0.16f))
                            .border(1.dp, tierAccent.copy(alpha = 0.42f), tierShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        BasicText(
                            text = quest.tierLabel.uppercase(),
                            style = typography.sectionOverline.copy(
                                fontSize = 11.sp,
                                color = tierAccent,
                            ),
                        )
                    }

                    BasicText(
                        text = "+${quest.rewardXp} XP",
                        style = typography.bodySmall.tabular().copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.semanticXp,
                        ),
                    )
                }

                if (quest.isCompleted) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ProgressCheckIcon(tint = colors.semanticMastery, size = 14.dp)
                        BasicText(
                            text = "Done",
                            style = typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.semanticMastery,
                            ),
                        )
                    }
                } else {
                    val rerollShape = RoundedCornerShape(radii.pill)
                    Row(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .alpha(if (quest.canReroll) 1f else 0.42f)
                            .clip(rerollShape)
                            .clickable(
                                enabled = quest.canReroll,
                                role = Role.Button,
                            ) {
                                feedback.performLightClick(view)
                                onReroll()
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(rerollShape)
                                .background(colors.surfaceElevated)
                                .border(
                                    width = 1.dp,
                                    color = if (quest.canReroll) colors.borderTactile else colors.borderSubtle,
                                    shape = rerollShape,
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            ProgressRerollIcon(
                                tint = if (quest.canReroll) colors.accentPrimaryGlow else colors.textMuted,
                                size = 12.dp,
                            )
                            BasicText(
                                text = "Reroll",
                                style = typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (quest.canReroll) colors.textPrimary else colors.textMuted,
                                ),
                            )
                        }
                    }
                }
            }

            BasicText(
                text = quest.title,
                style = typography.titleMedium.copy(
                    fontSize = 16.sp,
                    color = colors.textPrimary,
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ThickProgressBar(
                    progress = quest.progressFraction,
                    fillColor = fillTint,
                    height = 10.dp,
                    modifier = Modifier.weight(1f),
                )
                BasicText(
                    text = "${quest.progress}/${quest.target}",
                    style = typography.bodySmall.tabular().copy(
                        fontWeight = FontWeight.Bold,
                        color = if (quest.isCompleted) colors.semanticMastery else colors.textSecondary,
                    ),
                )
            }
        }
    }
}

@Composable
private fun WeeklyRewardChestCard(
    completedCount: Int,
    totalCount: Int,
    isUnlocked: Boolean,
    isClaimed: Boolean,
    willFreezeOverflowToBooster: Boolean,
    onClaim: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    val isReadyToOpen = isUnlocked && !isClaimed
    val containerColor = when {
        isReadyToOpen -> colors.surfaceFeatured
        isClaimed -> colors.surfaceElevated
        else -> colors.surfaceTactile
    }
    val borderColor = when {
        isReadyToOpen -> colors.accentPrimary
        isClaimed -> colors.semanticMastery.copy(alpha = 0.45f)
        else -> colors.borderTactile
    }
    val lipColor = when {
        isReadyToOpen -> colors.accentPrimaryDark
        isClaimed -> colors.semanticMastery.copy(alpha = 0.20f)
        else -> colors.borderTactile
    }
    val iconAccent = when {
        isReadyToOpen -> colors.accentPrimaryGlow
        isClaimed -> colors.semanticMastery
        else -> colors.textSecondary
    }

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = containerColor,
        borderColor = borderColor,
        lipColor = lipColor,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ProgressChestIcon(
                    accent = iconAccent,
                    isUnlocked = isUnlocked,
                    isClaimed = isClaimed,
                    size = 42.dp,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    BasicText(
                        text = when {
                            isClaimed -> "Weekly Chest Claimed"
                            isReadyToOpen -> "Weekly Reward Chest Ready!"
                            else -> "Weekly Reward Chest"
                        },
                        style = typography.titleMedium.copy(
                            color = if (isClaimed) colors.semanticMastery else colors.textPrimary,
                        ),
                    )
                    BasicText(
                        text = when {
                            isClaimed -> "New quests arrive Monday at 00:00"
                            isReadyToOpen && willFreezeOverflowToBooster ->
                                "Grants XP or 24h 2x XP Booster (3/3 freezes full)"
                            isReadyToOpen -> "Grants bonus XP or +1 Main Freeze"
                            else -> "Complete $completedCount/$totalCount quests to unlock XP or +1 Freeze"
                        },
                        style = typography.bodySmall.copy(color = colors.textSecondary),
                    )
                }
            }

            if (isReadyToOpen) {
                PrimaryPillButton(
                    text = "Open Chest",
                    onClick = onClaim,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun StreakAndFreezesSection(
    uiState: ProgressUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.cardStackStandard),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "Streak & Freezes",
                style = typography.sectionTitle.copy(color = colors.textPrimary),
            )
            BasicText(
                text = "${uiState.currentStreak}d streak · Best ${uiState.longestStreak}d",
                style = typography.bodySmall.tabular().copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.accentPrimaryGlow,
                ),
            )
        }

        // Monthly Streak Calendar Card (flat/static)
        StreakCalendarCard(
            monthLabel = uiState.displayedMonthLabel,
            canNavigateNext = uiState.canNavigateNextMonth,
            cells = uiState.calendarCells,
            monthSparkDays = uiState.monthSparkDays,
            monthBlazeDays = uiState.monthBlazeDays,
            monthFrozenDays = uiState.monthFrozenDays,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
        )

        // Side-by-side Main Freeze Wallet & Routine Freeze Wallet (flat SoftElevatedCard)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FreezeWalletCard(
                title = "Main Freezes",
                count = uiState.mainFreezes,
                maxCount = uiState.maxMainFreezes,
                caption = if (uiState.mainFreezes >= uiState.maxMainFreezes) {
                    "Full · 2x XP overflow"
                } else {
                    "${uiState.consecutiveSparkDays}/7d to +1"
                },
                accentColor = colors.accentPrimary,
                modifier = Modifier.weight(1f),
            )
            FreezeWalletCard(
                title = "Routine Freezes",
                count = uiState.routineFreezes,
                maxCount = uiState.maxRoutineFreezes,
                caption = if (uiState.routineFreezes >= uiState.maxRoutineFreezes) {
                    "Wallet full"
                } else {
                    "${uiState.consecutiveRoutineDays}/7d to +1"
                },
                accentColor = colors.semanticXp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreakCalendarCard(
    monthLabel: String,
    canNavigateNext: Boolean,
    cells: List<StreakCalendarCell>,
    monthSparkDays: Int,
    monthBlazeDays: Int,
    monthFrozenDays: Int,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    SoftElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Month switcher row with >= 44dp touch targets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.trackBg)
                        .clickable(role = Role.Button) {
                            feedback.performLightClick(view)
                            onPreviousMonth()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    ProgressChevronIcon(pointingRight = false, tint = colors.textPrimary, size = 15.dp)
                }

                BasicText(
                    text = monthLabel,
                    style = typography.titleMedium.tabular().copy(color = colors.textPrimary),
                )

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .alpha(if (canNavigateNext) 1f else 0.35f)
                        .clip(CircleShape)
                        .background(colors.trackBg)
                        .clickable(
                            enabled = canNavigateNext,
                            role = Role.Button,
                        ) {
                            feedback.performLightClick(view)
                            onNextMonth()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    ProgressChevronIcon(
                        pointingRight = true,
                        tint = if (canNavigateNext) colors.textPrimary else colors.textMuted,
                        size = 15.dp,
                    )
                }
            }

            // Weekday labels (Mon..Sun)
            val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                weekdays.forEach { day ->
                    BasicText(
                        text = day,
                        style = typography.sectionOverline.copy(
                            fontSize = 11.sp,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Calendar rows (7 columns per row)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        week.forEach { cell ->
                            StreakCalendarDayCell(
                                cell = cell,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Wrapping zero-orange legend + monthly totals (prevents crowding on 360dp widths)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CalendarLegendDot(
                    color = colors.accentPrimary,
                    label = "Spark ($monthSparkDays)",
                )
                CalendarLegendDot(
                    color = colors.accentPrimaryGlow,
                    label = "Blaze ($monthBlazeDays)",
                    hasRing = true,
                )
                CalendarLegendDot(
                    color = colors.semanticXp,
                    label = "Frozen ($monthFrozenDays)",
                )
                CalendarLegendDot(
                    color = colors.trackBg,
                    label = "Missed",
                )
            }
        }
    }
}

@Composable
private fun StreakCalendarDayCell(
    cell: StreakCalendarCell,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii

    if (cell.date == null || cell.dayOfMonth == null) {
        Box(modifier = modifier.aspectRatio(1f))
        return
    }

    val cellShape = RoundedCornerShape(radii.badge)
    val bgColor = when {
        cell.streakState == StreakState.BLAZE -> colors.accentPrimary
        cell.streakState == StreakState.SPARK -> colors.accentPrimary.copy(alpha = 0.55f)
        cell.streakState == StreakState.FROZEN -> colors.semanticXp.copy(alpha = 0.28f)
        cell.isFuture -> colors.bgCanvas.copy(alpha = 0.45f)
        else -> colors.trackBg
    }
    val borderColor = when {
        cell.streakState == StreakState.BLAZE -> colors.accentPrimaryGlow
        cell.streakState == StreakState.FROZEN -> colors.semanticXp
        cell.isToday -> colors.textPrimary
        else -> Color.Transparent
    }
    val borderWidth = when {
        cell.streakState == StreakState.BLAZE -> 1.5.dp
        cell.streakState == StreakState.FROZEN -> 1.5.dp
        cell.isToday -> 1.5.dp
        else -> 0.dp
    }
    val textColor = when {
        cell.streakState == StreakState.BLAZE -> colors.textPrimary
        cell.streakState == StreakState.SPARK -> colors.textPrimary
        cell.streakState == StreakState.FROZEN -> colors.semanticXp
        cell.isFuture -> colors.textMuted.copy(alpha = 0.45f)
        cell.isToday -> colors.textPrimary
        else -> colors.textSecondary
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(cellShape)
            .background(bgColor)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(borderWidth, borderColor, cellShape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = "${cell.dayOfMonth}",
            style = typography.bodySmall.tabular().copy(
                fontSize = 12.sp,
                fontWeight = if (cell.streakState != StreakState.NONE || cell.isToday) {
                    FontWeight.Bold
                } else {
                    FontWeight.Medium
                },
                color = textColor,
            ),
        )
    }
}

@Composable
private fun CalendarLegendDot(
    color: Color,
    label: String,
    hasRing: Boolean = false,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
                .then(
                    if (hasRing) {
                        Modifier.border(1.dp, colors.textPrimary, CircleShape)
                    } else {
                        Modifier
                    },
                ),
        )
        BasicText(
            text = label,
            style = typography.bodySmall.tabular().copy(
                fontSize = 11.sp,
                color = colors.textSecondary,
            ),
        )
    }
}

@Composable
private fun FreezeWalletCard(
    title: String,
    count: Int,
    maxCount: Int,
    caption: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii

    SoftElevatedCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProgressFreezeCrystalIcon(tint = accentColor, size = 18.dp)
                BasicText(
                    text = "$count / $maxCount",
                    style = typography.titleMedium.tabular().copy(
                        fontFamily = FontDisplay,
                        color = colors.textPrimary,
                    ),
                )
            }

            BasicText(
                text = title,
                style = typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            // 3-slot visual pip bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (slot in 1..maxCount) {
                    val filled = slot <= count
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(radii.pill))
                            .background(if (filled) accentColor else colors.trackBg),
                    )
                }
            }

            BasicText(
                text = caption,
                style = typography.bodySmall.tabular().copy(
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AchievementsGridSection(
    uiState: ProgressUiState,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "Achievements",
                style = typography.sectionTitle.copy(color = colors.textPrimary),
            )
            BasicText(
                text = "${uiState.unlockedAchievementLevels} / ${uiState.maxAchievementLevels} tiers",
                style = typography.bodySmall.tabular().copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.semanticMastery,
                ),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            uiState.achievements.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { achievement ->
                        AchievementTileCard(
                            achievement = achievement,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementTileCard(
    achievement: AchievementCardUiState,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii

    val tierAccent = when {
        achievement.isMaxed -> colors.semanticMastery
        achievement.currentLevel >= 5 -> colors.semanticXp
        achievement.currentLevel >= 1 -> colors.accentPrimary
        else -> colors.textSecondary
    }
    val badgeShape = RoundedCornerShape(radii.pill)

    // Flat static SoftElevatedCard to eliminate card fatigue across the 8-tile grid
    SoftElevatedCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(radii.badge))
                        .background(tierAccent.copy(alpha = 0.14f))
                        .border(1.dp, tierAccent.copy(alpha = 0.32f), RoundedCornerShape(radii.badge)),
                    contentAlignment = Alignment.Center,
                ) {
                    AchievementCategoryIcon(
                        category = achievement.category,
                        tint = tierAccent,
                        size = 20.dp,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(badgeShape)
                        .background(tierAccent.copy(alpha = 0.16f))
                        .border(1.dp, tierAccent.copy(alpha = 0.40f), badgeShape)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    BasicText(
                        text = if (achievement.isMaxed) "MAX" else "Lv ${achievement.currentLevel}/${achievement.maxLevel}",
                        style = typography.sectionOverline.tabular().copy(
                            fontSize = 10.sp,
                            color = tierAccent,
                        ),
                    )
                }
            }

            BasicText(
                text = achievement.title,
                style = typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            ThickProgressBar(
                progress = achievement.progressFraction,
                fillColor = tierAccent,
                height = 8.dp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = achievement.progressLabel,
                    style = typography.bodySmall.tabular().copy(
                        fontSize = 11.sp,
                        color = colors.textSecondary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (achievement.nextLevelXpReward != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    BasicText(
                        text = "+${achievement.nextLevelXpReward}",
                        style = typography.bodySmall.tabular().copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.semanticXp,
                        ),
                    )
                }
            }
        }
    }
}

private fun questTierAccentColor(
    tier: QuestTier,
    colors: SparkColors,
): Color = when (tier) {
    // Strictly zero-orange Midnight Ink tier palette
    QuestTier.BRONZE -> colors.textSecondary
    QuestTier.SILVER -> colors.rankSilver
    QuestTier.GOLD -> colors.subjectYellow
}
