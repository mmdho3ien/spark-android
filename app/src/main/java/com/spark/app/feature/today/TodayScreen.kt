package com.spark.app.feature.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.SparkColors
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.SparkMascot
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.core.designsystem.components.ThickProgressBar
import com.spark.app.domain.model.ExamStage
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.RoutineMode
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.TaskSourceType
import com.spark.app.domain.model.TodayTask
import kotlin.math.roundToInt

/**
 * Phase 3 Today Command Center screen (T3.1, T3.2, T3.3).
 *
 * Sections:
 * 1. Top Bar (Profile/Settings trigger left; Live Stats Cluster XP / Streak / Freezes right)
 * 2. Living Flame Hero Card (`SparkMascot` + dual Spark/Blaze `ThickProgressBar` thresholds)
 * 3. Daily Routines Strip (grouped by Morning / Day / Night, check & counter taps, miniStreak only)
 * 4. Unified Today To-Do List (`TactileCard.Compact` rows with source pill, checkbox, delete/unpin)
 */
@Composable
fun TodayScreen(
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TodayScreenContent(
        uiState = uiState,
        onOpenSettings = viewModel::openSettingsSheet,
        onDismissSettings = viewModel::dismissSettingsSheet,
        onHapticsChange = viewModel::setHapticsEnabled,
        onSoundChange = viewModel::setSoundEnabled,
        onSignOut = onSignOut,
        onOpenRoutineManager = viewModel::openRoutineManager,
        onDismissRoutineManager = viewModel::dismissRoutineManager,
        onStartNewRoutine = viewModel::startNewRoutine,
        onStartEditRoutine = viewModel::startEditRoutine,
        onCancelRoutineEditor = viewModel::cancelRoutineEditor,
        onRoutineEditorTitleChange = viewModel::updateRoutineEditorTitle,
        onRoutineEditorSlotSelected = viewModel::updateRoutineEditorSlot,
        onRoutineEditorModeSelected = viewModel::updateRoutineEditorMode,
        onRoutineEditorTargetCountChange = viewModel::updateRoutineEditorTargetCount,
        onSaveRoutine = viewModel::saveRoutine,
        onDeleteRoutine = viewModel::deleteRoutine,
        onRoutineTap = viewModel::onRoutineTap,
        onOpenQuickAddTask = viewModel::openQuickAddTask,
        onDismissQuickAddTask = viewModel::dismissQuickAddTask,
        onQuickAddTitleChange = viewModel::updateQuickAddTitle,
        onQuickAddSizeSelected = viewModel::updateQuickAddSize,
        onSubmitQuickAddTask = viewModel::submitQuickAddTask,
        onToggleTask = viewModel::toggleTaskCompletion,
        onDeleteOrUnpinTask = viewModel::deleteOrUnpinTask,
        onDismissBanner = viewModel::dismissBanner,
        modifier = modifier,
    )
}

@Composable
private fun TodayScreenContent(
    uiState: TodayUiState,
    onOpenSettings: () -> Unit,
    onDismissSettings: () -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onOpenRoutineManager: () -> Unit,
    onDismissRoutineManager: () -> Unit,
    onStartNewRoutine: () -> Unit,
    onStartEditRoutine: (Routine) -> Unit,
    onCancelRoutineEditor: () -> Unit,
    onRoutineEditorTitleChange: (String) -> Unit,
    onRoutineEditorSlotSelected: (com.spark.app.domain.model.RoutineSlot) -> Unit,
    onRoutineEditorModeSelected: (RoutineMode) -> Unit,
    onRoutineEditorTargetCountChange: (Int) -> Unit,
    onSaveRoutine: () -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onRoutineTap: (Routine) -> Unit,
    onOpenQuickAddTask: () -> Unit,
    onDismissQuickAddTask: () -> Unit,
    onQuickAddTitleChange: (String) -> Unit,
    onQuickAddSizeSelected: (com.spark.app.domain.model.TaskSize) -> Unit,
    onSubmitQuickAddTask: () -> Unit,
    onToggleTask: (TodayTask) -> Unit,
    onDeleteOrUnpinTask: (TodayTask) -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 14.dp,
                bottom = 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // 1. Top Stats Bar
            item(key = "top_bar") {
                TodayTopStatsBar(
                    displayName = uiState.displayName,
                    totalXp = uiState.totalXp,
                    currentStreak = uiState.currentStreak,
                    mainFreezes = uiState.mainFreezes,
                    isBoosterActive = uiState.isXpBoosterActive,
                    onOpenSettings = onOpenSettings,
                )
            }

            // Optional transient milestone / rank-up / streak celebration banner
            if (uiState.bannerMessage != null) {
                item(key = "banner_${uiState.bannerMessage.id}") {
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        TodayMilestoneBanner(
                            banner = uiState.bannerMessage,
                            onDismiss = onDismissBanner,
                        )
                    }
                }
            }

            // 2. Living Flame Hero Card
            item(key = "hero_card") {
                LivingFlameHeroCard(hero = uiState.hero)
            }

            // 3. Daily Routines Strip
            item(key = "routines_section") {
                DailyRoutinesSection(
                    routineGroups = uiState.routineGroups,
                    onManageClick = onOpenRoutineManager,
                    onAddFirstClick = onStartNewRoutine,
                    onRoutineTap = onRoutineTap,
                )
            }

            // 4. Unified Today To-Do List Header
            item(key = "tasks_header") {
                TodayTasksSectionHeader(
                    completedCount = uiState.tasksCompletedCount,
                    totalCount = uiState.tasksTotalCount,
                    onAddClick = onOpenQuickAddTask,
                )
            }

            if (uiState.todayTasks.isEmpty()) {
                item(key = "tasks_empty") {
                    SoftElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                BasicText(
                                    text = "Your Today list is clear",
                                    style = typography.titleMedium.copy(color = colors.textPrimary),
                                )
                                BasicText(
                                    text = "Add tasks here or pin items from Study & Projects.",
                                    style = typography.bodySmall.copy(color = colors.textSecondary),
                                )
                            }
                        }
                    }
                }
            } else {
                items(
                    items = uiState.todayTasks,
                    key = { task -> "task_${task.id}" },
                ) { task ->
                    TodayTaskRow(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onDeleteOrUnpin = { onDeleteOrUnpinTask(task) },
                    )
                }
            }
        }
    }

    // Temporary Profile & Settings Sheet
    if (uiState.showSettingsSheet) {
        QuickSettingsSheet(
            displayName = uiState.displayName,
            email = uiState.email,
            rankInfo = uiState.rankInfo,
            hapticsEnabled = uiState.hapticsEnabled,
            soundEnabled = uiState.soundEnabled,
            onHapticsChange = onHapticsChange,
            onSoundChange = onSoundChange,
            onSignOut = onSignOut,
            onDismiss = onDismissSettings,
        )
    }

    // T3.1 Daily Routine Manager Sheet
    if (uiState.showRoutineManagerSheet) {
        RoutineManagerSheet(
            routines = uiState.allRoutines,
            editor = uiState.routineEditor,
            onStartNew = onStartNewRoutine,
            onStartEdit = onStartEditRoutine,
            onCancelEditor = onCancelRoutineEditor,
            onTitleChange = onRoutineEditorTitleChange,
            onSlotSelected = onRoutineEditorSlotSelected,
            onModeSelected = onRoutineEditorModeSelected,
            onTargetCountChange = onRoutineEditorTargetCountChange,
            onSave = onSaveRoutine,
            onDelete = onDeleteRoutine,
            onDismiss = onDismissRoutineManager,
        )
    }

    // T3.3 Quick-Add Task Sheet
    if (uiState.showQuickAddTaskSheet) {
        QuickAddTaskSheet(
            state = uiState.quickAddTask,
            onTitleChange = onQuickAddTitleChange,
            onSizeSelected = onQuickAddSizeSelected,
            onSubmit = onSubmitQuickAddTask,
            onDismiss = onDismissQuickAddTask,
        )
    }
}

@Composable
private fun TodayTopStatsBar(
    displayName: String,
    totalXp: Long,
    currentStreak: Int,
    mainFreezes: Int,
    isBoosterActive: Boolean,
    onOpenSettings: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Profile / Settings trigger
        val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(radii.pill))
                .background(colors.surfaceElevated)
                .border(1.5.dp, colors.borderTactile, RoundedCornerShape(radii.pill))
                .clickable(role = Role.Button) {
                    feedback.performLightClick(view)
                    onOpenSettings()
                }
                .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceFeatured)
                    .border(1.dp, colors.accentPrimary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = initial,
                    style = typography.bodySmall.copy(color = colors.accentPrimaryGlow),
                )
            }
            SettingsSlidersIcon(tint = colors.textSecondary, size = 16.dp)
        }

        // Right: Live Stats Cluster (Total XP, Current Streak, Main Freezes)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Total XP pill (#5EA4FF)
            StatChip(
                text = formatCompactXp(totalXp) + if (isBoosterActive) " 2x" else "",
                textColor = colors.semanticXp,
                containerColor = if (isBoosterActive) colors.surfaceFeatured else colors.surfaceElevated,
                borderColor = if (isBoosterActive) colors.semanticXp else colors.borderSubtle,
                icon = { XpBoltIcon(tint = colors.semanticXp, size = 14.dp) },
            )
            // Current Streak pill (Lavender Purple)
            StatChip(
                text = "$currentStreak",
                textColor = colors.accentPrimaryGlow,
                containerColor = colors.surfaceElevated,
                borderColor = colors.borderSubtle,
                icon = { PurpleFlameIcon(tint = colors.accentPrimary, size = 14.dp) },
            )
            // Main Freezes pill
            StatChip(
                text = "$mainFreezes",
                textColor = colors.textPrimary,
                containerColor = colors.surfaceElevated,
                borderColor = colors.borderSubtle,
                icon = { FreezeCrystalIcon(tint = colors.accentPrimaryGlow, size = 14.dp) },
            )
        }
    }
}

@Composable
private fun StatChip(
    text: String,
    textColor: Color,
    containerColor: Color,
    borderColor: Color,
    icon: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(SparkTheme.radii.pill)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        icon()
        BasicText(
            text = text,
            style = SparkTheme.typography.bodySmall.copy(color = textColor),
            maxLines = 1,
        )
    }
}

@Composable
private fun TodayMilestoneBanner(
    banner: TodayBannerMessage,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        variant = TactileCardVariant.Compact,
        containerColor = colors.surfaceFeatured,
        borderColor = if (banner.isXpAccent) colors.accentPrimary else colors.semanticMastery,
        lipColor = colors.accentPrimaryDark,
        onClick = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                BasicText(
                    text = banner.title,
                    style = typography.titleMedium.copy(color = colors.textPrimary),
                )
                BasicText(
                    text = banner.subtitle,
                    style = typography.bodySmall.copy(color = colors.semanticXp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            CloseIcon(tint = colors.textSecondary, size = 14.dp)
        }
    }
}

@Composable
private fun LivingFlameHeroCard(
    hero: HeroFlameUiState,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii

    val isBlaze = hero.streakState == StreakState.BLAZE
    val isSpark = hero.streakState == StreakState.SPARK
    val isCritical = hero.flameMood == FlameMood.NIGHT_CRITICAL

    val containerColor = if (isBlaze) colors.surfaceFeatured else colors.surfaceTactile
    val borderColor = when {
        isBlaze -> colors.accentPrimaryGlow
        isSpark -> colors.accentPrimary
        isCritical -> colors.accentPrimaryDark
        else -> colors.borderTactile
    }
    val lipColor = when {
        isBlaze || isSpark -> colors.accentPrimaryDark
        else -> colors.borderTactile
    }

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        variant = TactileCardVariant.Standard,
        containerColor = containerColor,
        borderColor = borderColor,
        lipColor = lipColor,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Row: SparkMascot + Status Headline/Subtitle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(radii.card))
                        .background(
                            if (isBlaze) colors.bgCanvas.copy(alpha = 0.45f)
                            else colors.surfaceElevated,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    SparkMascot(
                        mood = hero.flameMood,
                        size = 68.dp,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Status pill badges (Spark & Blaze)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TierStatusPill(
                            label = "SPARK",
                            isUnlocked = isSpark || isBlaze,
                            isActiveTarget = !isSpark && !isBlaze,
                        )
                        TierStatusPill(
                            label = "BLAZE",
                            isUnlocked = isBlaze,
                            isActiveTarget = isSpark,
                        )
                    }

                    BasicText(
                        text = hero.headline,
                        style = typography.displayMedium.copy(
                            color = if (isCritical) colors.semanticDanger else colors.textPrimary,
                        ),
                    )
                    BasicText(
                        text = hero.subtitle,
                        style = typography.bodySmall.copy(color = colors.textSecondary),
                    )
                }
            }

            // Dual-Threshold Progress Bars (Spark: >=50% tasks + 30m study; Blaze: >=80% min 3 tasks + 90m study)
            val showBlazeBars = hero.isBlazeTargetMode
            val taskTargetLabel = if (showBlazeBars) {
                if (hero.meetsBlazeTaskFloor) {
                    val pct = if (hero.tasksTotal > 0) {
                        ((hero.tasksCompleted.toFloat() / hero.tasksTotal) * 100f).roundToInt()
                    } else 0
                    "${hero.tasksCompleted}/${hero.tasksTotal} ($pct% / 80%)"
                } else {
                    "${hero.tasksCompleted}/${hero.tasksTotal} (min ${hero.blazeMinTasks} tasks)"
                }
            } else {
                val pct = if (hero.tasksTotal > 0) {
                    ((hero.tasksCompleted.toFloat() / hero.tasksTotal) * 100f).roundToInt()
                } else 0
                "${hero.tasksCompleted}/${hero.tasksTotal} ($pct% / 50%)"
            }

            val studyTargetMinutes = if (showBlazeBars) hero.blazeTargetMinutes else hero.sparkTargetMinutes
            val taskProgress = if (showBlazeBars) hero.blazeTaskProgress else hero.sparkTaskProgress
            val studyProgress = if (showBlazeBars) hero.blazeStudyProgress else hero.sparkStudyProgress

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ThresholdProgressRow(
                    label = if (showBlazeBars) "Blaze Tasks" else "Spark Tasks",
                    valueText = taskTargetLabel,
                    progress = taskProgress,
                    isMastery = taskProgress >= 1f,
                )
                ThresholdProgressRow(
                    label = if (showBlazeBars) "Blaze Study" else "Spark Study",
                    valueText = "${hero.studyMinutesLogged}m / ${studyTargetMinutes}m",
                    progress = studyProgress,
                    isMastery = studyProgress >= 1f,
                )
            }
        }
    }
}

@Composable
private fun TierStatusPill(
    label: String,
    isUnlocked: Boolean,
    isActiveTarget: Boolean,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val shape = RoundedCornerShape(SparkTheme.radii.pill)

    val bg = when {
        isUnlocked -> colors.semanticMastery.copy(alpha = 0.16f)
        isActiveTarget -> colors.accentPrimary.copy(alpha = 0.16f)
        else -> colors.surfaceElevated
    }
    val textColor = when {
        isUnlocked -> colors.semanticMastery
        isActiveTarget -> colors.accentPrimaryGlow
        else -> colors.textMuted
    }

    Box(
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        BasicText(
            text = label,
            style = typography.sectionOverline.copy(color = textColor),
        )
    }
}

@Composable
private fun ThresholdProgressRow(
    label: String,
    valueText: String,
    progress: Float,
    isMastery: Boolean,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = label,
                style = typography.bodySmall.copy(color = colors.textSecondary),
            )
            BasicText(
                text = valueText,
                style = typography.bodySmall.copy(
                    color = if (isMastery) colors.semanticMastery else colors.textPrimary,
                ),
            )
        }
        ThickProgressBar(
            progress = progress,
            isMastery = isMastery,
            height = 10.dp,
        )
    }
}

@Composable
private fun DailyRoutinesSection(
    routineGroups: List<RoutineSlotGroup>,
    onManageClick: () -> Unit,
    onAddFirstClick: () -> Unit,
    onRoutineTap: (Routine) -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "DAILY ROUTINES",
                style = typography.sectionOverline.copy(color = colors.textSecondary),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(radii.pill))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.borderTactile, RoundedCornerShape(radii.pill))
                    .clickable(role = Role.Button) {
                        feedback.performLightClick(view)
                        onManageClick()
                    }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                BasicText(
                    text = "Manage",
                    style = typography.bodySmall.copy(color = colors.accentPrimaryGlow),
                )
            }
        }

        if (routineGroups.isEmpty()) {
            SoftElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        BasicText(
                            text = "Build daily routines",
                            style = typography.titleMedium.copy(color = colors.textPrimary),
                        )
                        BasicText(
                            text = "Group Morning, Day & Night habits with independent streaks.",
                            style = typography.bodySmall.copy(color = colors.textSecondary),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(radii.pill))
                            .background(colors.accentPrimary)
                            .clickable(role = Role.Button) {
                                feedback.performLightClick(view)
                                onAddFirstClick()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        BasicText(
                            text = "+ Add",
                            style = typography.bodySmall.copy(color = colors.ctaPrimaryText),
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                routineGroups.forEach { group ->
                    SoftElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BasicText(
                                text = group.label,
                                style = typography.sectionOverline.copy(color = colors.accentPrimary),
                            )
                            group.routines.forEach { routine ->
                                RoutineStripRow(
                                    routine = routine,
                                    onTap = { onRoutineTap(routine) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineStripRow(
    routine: Routine,
    onTap: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii

    val isDone = routine.isCompletedToday
    val rowBg by animateColorAsState(
        targetValue = if (isDone) colors.bgCanvas.copy(alpha = 0.55f) else colors.surfaceTactile,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "routineRowBg",
    )
    val rowBorder by animateColorAsState(
        targetValue = if (isDone) colors.semanticMastery.copy(alpha = 0.45f) else colors.borderTactile,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "routineRowBorder",
    )
    val rowShape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(rowBg)
            .border(1.dp, rowBorder, rowShape)
            .clickable(enabled = !isDone, role = Role.Button, onClick = onTap)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Leading indicator: Check circle or Counter progress pill
        when (routine.mode) {
            RoutineMode.CHECK -> {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isDone) colors.semanticMastery else Color.Transparent)
                        .border(
                            width = 1.8.dp,
                            color = if (isDone) colors.semanticMastery else colors.accentPrimary,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isDone) {
                        CheckmarkIcon(tint = colors.bgCanvas, size = 12.dp)
                    }
                }
            }

            RoutineMode.COUNTER -> {
                val pillShape = RoundedCornerShape(radii.pill)
                Box(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(
                            if (isDone) colors.semanticMastery.copy(alpha = 0.18f)
                            else colors.surfaceFeatured,
                        )
                        .border(
                            width = 1.dp,
                            color = if (isDone) colors.semanticMastery else colors.accentPrimary,
                            shape = pillShape,
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "${routine.currentCount}/${routine.targetCount}",
                        style = typography.bodySmall.copy(
                            color = if (isDone) colors.semanticMastery else colors.accentPrimaryGlow,
                        ),
                    )
                }
            }
        }

        // Routine title
        BasicText(
            text = routine.title,
            style = typography.bodyMedium.copy(
                color = if (isDone) colors.textSecondary else colors.textPrimary,
                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        // Individual miniStreak count ONLY (strictly NO "X days until milestone" indicators)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            PurpleFlameIcon(
                tint = if (routine.miniStreak > 0) colors.accentPrimary else colors.textMuted,
                size = 13.dp,
            )
            BasicText(
                text = "${routine.miniStreak}d",
                style = typography.bodySmall.copy(
                    color = if (routine.miniStreak > 0) colors.accentPrimaryGlow else colors.textMuted,
                ),
            )
        }
    }
}

@Composable
private fun TodayTasksSectionHeader(
    completedCount: Int,
    totalCount: Int,
    onAddClick: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                text = "TODAY'S TASKS",
                style = typography.sectionOverline.copy(color = colors.textSecondary),
            )
            if (totalCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(radii.pill))
                        .background(colors.surfaceElevated)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    BasicText(
                        text = "$completedCount/$totalCount",
                        style = typography.bodySmall.copy(
                            color = if (completedCount == totalCount) colors.semanticMastery
                            else colors.textSecondary,
                        ),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(radii.pill))
                .background(colors.ctaPrimaryBg)
                .clickable(role = Role.Button) {
                    feedback.performLightClick(view)
                    onAddClick()
                }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PlusIcon(tint = colors.ctaPrimaryText, size = 13.dp)
            BasicText(
                text = "Add Task",
                style = typography.bodySmall.copy(color = colors.ctaPrimaryText),
            )
        }
    }
}

@Composable
private fun TodayTaskRow(
    task: TodayTask,
    onToggle: () -> Unit,
    onDeleteOrUnpin: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii

    val sourceColor = resolveTaskSourceColor(task, colors)
    val sourceLabel = resolveTaskSourceLabel(task)
    val isLinked = task.sourceType != TaskSourceType.MANUAL

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        variant = TactileCardVariant.Compact,
        selected = false,
        borderColor = if (task.isCompleted) colors.borderSubtle else colors.borderTactile,
        lipColor = if (task.isCompleted) colors.borderSubtle else colors.borderTactile,
        onClick = onToggle,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Tactile Checkbox
            val checkboxShape = RoundedCornerShape(8.dp)
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(checkboxShape)
                    .background(if (task.isCompleted) colors.semanticMastery else Color.Transparent)
                    .border(
                        width = 1.8.dp,
                        color = if (task.isCompleted) colors.semanticMastery else sourceColor,
                        shape = checkboxShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (task.isCompleted) {
                    CheckmarkIcon(tint = colors.bgCanvas, size = 14.dp)
                }
            }

            // Title + Source indicator & size pill
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BasicText(
                    text = task.title,
                    style = typography.titleMedium.copy(
                        color = if (task.isCompleted) colors.textMuted else colors.textPrimary,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Color-coded source pill (Manual / Study / Project)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(radii.pill))
                            .background(sourceColor.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(sourceColor),
                        )
                        BasicText(
                            text = sourceLabel,
                            style = typography.bodySmall.copy(color = sourceColor),
                        )
                    }

                    // Size badge (S / M / L)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        BasicText(
                            text = task.size.name,
                            style = typography.bodySmall.copy(color = colors.textSecondary),
                        )
                    }
                }
            }

            // Delete (Manual) or Unpin (Linked Study/Project) action
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .clickable(role = Role.Button, onClick = onDeleteOrUnpin),
                contentAlignment = Alignment.Center,
            ) {
                if (isLinked) {
                    CloseIcon(tint = colors.textSecondary, size = 14.dp)
                } else {
                    TrashIcon(tint = colors.textMuted, size = 14.dp)
                }
            }
        }
    }
}

private fun resolveTaskSourceColor(task: TodayTask, colors: SparkColors): Color {
    val paletteColor = when (task.colorKey?.lowercase()) {
        "blue" -> colors.subjectBlue
        "pink" -> colors.subjectPink
        "mint" -> colors.subjectMint
        "yellow" -> colors.subjectYellow
        "purple" -> colors.subjectPurple
        "peach" -> colors.subjectPeach
        else -> null
    }
    if (paletteColor != null) return paletteColor

    return when (task.sourceType) {
        TaskSourceType.MANUAL -> colors.accentPrimary
        TaskSourceType.HOMEWORK,
        TaskSourceType.EXAM_STAGE,
        -> colors.subjectBlue
        TaskSourceType.PROJECT_TASK -> colors.subjectMint
    }
}

private fun resolveTaskSourceLabel(task: TodayTask): String = when (task.sourceType) {
    TaskSourceType.MANUAL -> "Manual"
    TaskSourceType.HOMEWORK -> "Study"
    TaskSourceType.EXAM_STAGE -> when (task.examStage) {
        ExamStage.READ -> "Study • Read"
        ExamStage.PRACTICE -> "Study • Practice"
        ExamStage.REVIEW -> "Study • Review"
        null -> "Study"
    }
    TaskSourceType.PROJECT_TASK -> "Project"
}

private fun formatCompactXp(xp: Long): String = when {
    xp >= 10_000L -> "${xp / 1_000L}k"
    else -> xp.toString()
}
