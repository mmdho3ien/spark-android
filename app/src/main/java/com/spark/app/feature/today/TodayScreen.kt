package com.spark.app.feature.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.FontDisplay
import com.spark.app.core.designsystem.SparkColors
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.CompactPrimaryPillButton
import com.spark.app.core.designsystem.components.SparkEmptyState
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.core.designsystem.tabular
import com.spark.app.domain.engine.RankInfo
import com.spark.app.domain.model.ExamStage
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.RoutineMode
import com.spark.app.domain.model.RoutineSlot
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.TaskPriority
import com.spark.app.domain.model.TaskSourceType
import com.spark.app.domain.model.TodayTask
import kotlinx.coroutines.launch

/**
 * Today Command Center screen.
 *
 * Composition on `#0B0B14` Midnight Ink:
 * 1. Open-Canvas Top Bar (scaled asymmetric menu icon left opening in-window drawer; Streak-only HUD right: `N 🔥`)
 * 2. Central Rank Hero (`66.dp` faceted Hexagonal Rank Badge + bold Rank title + XP readout + architectural flat progress bar)
 * 3. Two 50/50 Streak Condition Capsules (`Tasks` & `Study` with circular rings + direct Focus shortcut)
 * 4. Signal vs. Noise Unified Tasks list with Swipe-to-Right Delete (above Routines)
 * 5. Horizontal Tactile Routine Rail (`Routines` + `Manage` pill + `118×118.dp` minimal habit tiles)
 */
@Composable
fun TodayScreen(
    onOpenDrawer: () -> Unit,
    onOpenFocusTimer: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TodayScreenContent(
        uiState = uiState,
        onOpenDrawer = onOpenDrawer,
        onOpenFocusTimer = onOpenFocusTimer,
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
        onQuickAddPrioritySelected = viewModel::updateQuickAddPriority,
        onQuickAddScheduleDaySelected = viewModel::updateQuickAddScheduleDay,
        onQuickAddHasTimeChanged = viewModel::updateQuickAddHasTime,
        onQuickAddTimeChanged = viewModel::updateQuickAddTime,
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
    onOpenDrawer: () -> Unit,
    onOpenFocusTimer: () -> Unit,
    onOpenRoutineManager: () -> Unit,
    onDismissRoutineManager: () -> Unit,
    onStartNewRoutine: () -> Unit,
    onStartEditRoutine: (Routine) -> Unit,
    onCancelRoutineEditor: () -> Unit,
    onRoutineEditorTitleChange: (String) -> Unit,
    onRoutineEditorSlotSelected: (RoutineSlot) -> Unit,
    onRoutineEditorModeSelected: (RoutineMode) -> Unit,
    onRoutineEditorTargetCountChange: (Int) -> Unit,
    onSaveRoutine: () -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onRoutineTap: (Routine) -> Unit,
    onOpenQuickAddTask: () -> Unit,
    onDismissQuickAddTask: () -> Unit,
    onQuickAddTitleChange: (String) -> Unit,
    onQuickAddPrioritySelected: (TaskPriority) -> Unit,
    onQuickAddScheduleDaySelected: (TaskScheduleDay) -> Unit,
    onQuickAddHasTimeChanged: (Boolean) -> Unit,
    onQuickAddTimeChanged: (Int, Int) -> Unit,
    onSubmitQuickAddTask: () -> Unit,
    onToggleTask: (TodayTask) -> Unit,
    onDeleteOrUnpinTask: (TodayTask) -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val spacing = SparkTheme.spacing

    var lastBanner by remember { mutableStateOf(uiState.bannerMessage) }
    if (uiState.bannerMessage != null) {
        lastBanner = uiState.bannerMessage
    }

    val effectiveRankInfo = uiState.rankInfo ?: DEFAULT_RANK_INFO
    val signalTasks = uiState.signalTasks
    val noiseTasks = uiState.noiseTasks
    val showGroupLabels = signalTasks.isNotEmpty() && noiseTasks.isNotEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 32.dp),
        ) {
            // 1. Open-Canvas Top Bar (scaled menu icon left; Streak-only HUD right)
            item(key = "today_top_bar") {
                TodayTopBar(
                    currentStreak = uiState.currentStreak,
                    streakState = uiState.hero.streakState,
                    onOpenDrawer = onOpenDrawer,
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                )
            }

            // Optional transient milestone / rank-up / streak / future-schedule banner
            item(key = "today_banner") {
                AnimatedVisibility(
                    visible = uiState.bannerMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val banner = uiState.bannerMessage ?: lastBanner
                    if (banner != null) {
                        TodayMilestoneBanner(
                            banner = banner,
                            onDismiss = onDismissBanner,
                            modifier = Modifier
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(top = 10.dp),
                        )
                    }
                }
            }

            // 2. Central Rank Hero + Architectural Flat Progress Bar
            item(key = "rank_hero") {
                CentralRankHeroSection(
                    rankInfo = effectiveRankInfo,
                    modifier = Modifier
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 10.dp),
                )
            }

            // 3. Two 50/50 Streak Condition Capsules (Tasks & Study)
            item(key = "streak_capsules") {
                StreakCapsulesRow(
                    hero = uiState.hero,
                    onEmptyTasksClick = onOpenQuickAddTask,
                    onStudyClick = onOpenFocusTimer,
                    modifier = Modifier
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 16.dp),
                )
            }

            // 4. Tasks Section (Primary Priority — ABOVE Routines)
            item(key = "tasks_header") {
                TodayTasksSectionHeader(
                    dateLabel = uiState.todayDateLabel,
                    onAddClick = onOpenQuickAddTask,
                    modifier = Modifier
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 24.dp, bottom = 12.dp),
                )
            }

            if (uiState.todayTasks.isEmpty()) {
                item(key = "tasks_empty") {
                    SparkEmptyState(
                        headline = "Nothing pinned for today",
                        subtitle = "Add your vital Signal tasks or pin work from Study and Projects.",
                        ctaLabel = "Add First Task",
                        onCtaClick = onOpenQuickAddTask,
                        ctaLeadingIcon = { PlusIcon(tint = colors.ctaPrimaryText, size = 16.dp) },
                        modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                    )
                }
            } else {
                if (signalTasks.isNotEmpty()) {
                    if (showGroupLabels) {
                        item(key = "tasks_signal_label") {
                            TaskPriorityGroupLabel(
                                label = "Signal",
                                isSignal = true,
                                modifier = Modifier
                                    .padding(horizontal = spacing.screenHorizontal)
                                    .padding(bottom = 8.dp),
                            )
                        }
                    }
                    itemsIndexed(
                        items = signalTasks,
                        key = { _, task -> "task_${task.id}" },
                    ) { index, task ->
                        SwipeToDeleteTaskRow(
                            task = task,
                            onToggle = { onToggleTask(task) },
                            onDeleteOrUnpin = { onDeleteOrUnpinTask(task) },
                            modifier = Modifier
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(top = if (index == 0) 0.dp else spacing.cardStackCompact),
                        )
                    }
                }

                if (noiseTasks.isNotEmpty()) {
                    if (showGroupLabels) {
                        item(key = "tasks_noise_label") {
                            TaskPriorityGroupLabel(
                                label = "Noise",
                                isSignal = false,
                                modifier = Modifier
                                    .padding(horizontal = spacing.screenHorizontal)
                                    .padding(top = 16.dp, bottom = 8.dp),
                            )
                        }
                    }
                    itemsIndexed(
                        items = noiseTasks,
                        key = { _, task -> "task_${task.id}" },
                    ) { index, task ->
                        SwipeToDeleteTaskRow(
                            task = task,
                            onToggle = { onToggleTask(task) },
                            onDeleteOrUnpin = { onDeleteOrUnpinTask(task) },
                            modifier = Modifier
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(top = if (index == 0) 0.dp else spacing.cardStackCompact),
                        )
                    }
                }
            }

            // 5. Horizontal Tactile Routine Rail (below Tasks)
            item(key = "routines_rail") {
                RoutinesHorizontalRailSection(
                    routines = uiState.allRoutines,
                    onManageClick = onOpenRoutineManager,
                    onAddRoutineClick = onStartNewRoutine,
                    onRoutineTap = onRoutineTap,
                    modifier = Modifier.padding(top = 28.dp),
                )
            }
        }
    }

    // Daily Routine Manager Sheet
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

    // Quick-Add Task Sheet
    if (uiState.showQuickAddTaskSheet) {
        QuickAddTaskSheet(
            state = uiState.quickAddTask,
            onTitleChange = onQuickAddTitleChange,
            onPrioritySelected = onQuickAddPrioritySelected,
            onScheduleDaySelected = onQuickAddScheduleDaySelected,
            onHasTimeChanged = onQuickAddHasTimeChanged,
            onTimeChanged = onQuickAddTimeChanged,
            onSubmit = onSubmitQuickAddTask,
            onDismiss = onDismissQuickAddTask,
        )
    }
}

@Composable
private fun TodayTopBar(
    currentStreak: Int,
    streakState: StreakState,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val isBlaze = streakState == StreakState.BLAZE
    val isSpark = streakState == StreakState.SPARK
    val targetFlameColor = when {
        isBlaze -> colors.accentPrimaryGlow
        isSpark -> colors.accentPrimary
        else -> colors.textMuted
    }
    val animatedFlameColor by animateColorAsState(
        targetValue = targetFlameColor,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "topBarStreakColor",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Scaled asymmetric 3-line menu icon opening the in-window slide-over drawer
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) {
                    feedback.performLightClick(view)
                    onOpenDrawer()
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            AsymmetricMenuIcon(
                tint = colors.textPrimary,
                size = 26.dp,
            )
        }

        // Right: Streak-only HUD with numeral BEFORE the flame icon (e.g., `6 🔥`)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            BasicText(
                text = "$currentStreak",
                style = typography.displayMedium.tabular().copy(
                    fontFamily = FontDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    lineHeight = 24.sp,
                    color = animatedFlameColor,
                ),
                maxLines = 1,
            )
            PurpleFlameIcon(
                tint = animatedFlameColor,
                size = 25.dp,
                innerCoreTint = if (isBlaze) colors.textPrimary.copy(alpha = 0.72f) else null,
            )
        }
    }
}

@Composable
private fun TodayMilestoneBanner(
    banner: TodayBannerMessage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    TactileCard(
        modifier = modifier.fillMaxWidth(),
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
                    style = typography.bodySmall.copy(
                        color = if (banner.isXpAccent) colors.semanticXp else colors.textSecondary,
                    ),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            CloseIcon(tint = colors.textSecondary, size = 14.dp)
        }
    }
}

/**
 * Central Rank Hero:
 * - Centered `66.dp` faceted Hexagonal Rank Badge
 * - Bold `26.sp` Bricolage Grotesque Rank title + crisp tabular XP readout
 * - Architectural flat pill progress bar (`~82%` width, `11.dp` height, quarter ticks, solid Lavender fill)
 */
@Composable
private fun CentralRankHeroSection(
    rankInfo: RankInfo,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    val xpIntoRank = (rankInfo.totalXp - rankInfo.currentRankFloorXp).coerceAtLeast(0L)
    val rankSpan = (rankInfo.nextRankThresholdXp - rankInfo.currentRankFloorXp).coerceAtLeast(1L)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TodayHexagonalRankBadge(
            rank = rankInfo.rank,
            size = 66.dp,
        )

        Spacer(modifier = Modifier.height(10.dp))

        BasicText(
            text = "Rank ${rankInfo.rank} · ${rankInfo.title}",
            style = typography.displayMedium.copy(
                fontFamily = FontDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                lineHeight = 30.sp,
                letterSpacing = (-0.02).em,
                color = colors.textPrimary,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(4.dp))

        BasicText(
            text = "$xpIntoRank / $rankSpan XP",
            style = typography.bodyMedium.tabular().copy(
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textSecondary,
            ),
            maxLines = 1,
        )

        Spacer(modifier = Modifier.height(14.dp))

        ArchitecturalRankProgressBar(
            progress = rankInfo.progressFraction,
            modifier = Modifier.fillMaxWidth(0.82f),
        )
    }
}

/**
 * Refined, architectural flat pill progress bar (`11.dp` tall) on `#232436` track with
 * sharp solid `#9C7CFF` spring fill and subtle quarter-segment hairlines — zero neon orb.
 */
@Composable
private fun ArchitecturalRankProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val pillShape = RoundedCornerShape(SparkTheme.radii.pill)
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 400f),
        label = "rankBarProgress",
    )

    Box(
        modifier = modifier
            .height(11.dp)
            .clip(pillShape)
            .background(colors.trackBg)
            .border(width = 1.dp, color = colors.borderSubtle, shape = pillShape),
    ) {
        if (animatedProgress > 0.004f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = animatedProgress)
                    .clip(pillShape)
                    .background(colors.accentPrimary),
            )
        }

        // Subtle crisp architectural quarter-segment ticks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tickColor = colors.bgCanvas.copy(alpha = 0.42f)
            val tickWidth = 1.dp.toPx()
            listOf(0.25f, 0.50f, 0.75f).forEach { fraction ->
                val x = size.width * fraction
                drawLine(
                    color = tickColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = tickWidth,
                )
            }
        }
    }
}

/**
 * Two 50/50 soft-surface streak condition capsules (`Tasks` & `Study`) below the Rank hero.
 */
@Composable
private fun StreakCapsulesRow(
    hero: HeroFlameUiState,
    onEmptyTasksClick: () -> Unit,
    onStudyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tasksBlazeMet = hero.streakState == StreakState.BLAZE ||
        (hero.blazeTaskProgress >= 1f && hero.meetsBlazeTaskFloor)
    val tasksSparkMet = hero.isBlazeTargetMode || hero.sparkTaskProgress >= 1f

    val tasksRingProgress = when {
        tasksBlazeMet -> 1f
        tasksSparkMet -> hero.blazeTaskProgress
        else -> hero.sparkTaskProgress
    }
    val tasksGoalLabel = when {
        tasksBlazeMet -> "Blaze ✓"
        tasksSparkMet -> "Blaze 80%"
        else -> "Spark 50%"
    }

    val studyBlazeMet = hero.streakState == StreakState.BLAZE || hero.blazeStudyProgress >= 1f
    val studySparkMet = hero.isBlazeTargetMode || hero.sparkStudyProgress >= 1f

    val studyRingProgress = when {
        studyBlazeMet -> 1f
        studySparkMet -> hero.blazeStudyProgress
        else -> hero.sparkStudyProgress
    }
    val studyGoalLabel = when {
        studyBlazeMet -> "Blaze ✓"
        studySparkMet -> "Blaze ${hero.blazeTargetMinutes}m"
        else -> "Spark ${hero.sparkTargetMinutes}m"
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StreakConditionCapsule(
            primaryValue = "${hero.tasksCompleted}/${hero.tasksTotal}",
            goalLabel = tasksGoalLabel,
            progress = tasksRingProgress,
            isTargetMet = tasksBlazeMet,
            onClick = if (hero.tasksTotal == 0) onEmptyTasksClick else null,
            modifier = Modifier.weight(1f),
        )
        StreakConditionCapsule(
            primaryValue = "${hero.studyMinutesLogged}m",
            goalLabel = studyGoalLabel,
            progress = studyRingProgress,
            isTargetMet = studyBlazeMet,
            onClick = onStudyClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StreakConditionCapsule(
    primaryValue: String,
    goalLabel: String,
    progress: Float,
    isTargetMet: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val shape = RoundedCornerShape(radii.compactCard)
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button) {
            feedback.performLightClick(view)
            onClick()
        }
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceElevated)
            .border(1.dp, colors.borderSubtle, shape)
            .then(clickableModifier)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StreakCircularRing(
            progress = progress,
            isTargetMet = isTargetMet,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            BasicText(
                text = primaryValue,
                style = typography.titleMedium.tabular().copy(
                    fontFamily = FontDisplay,
                    color = colors.textPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                text = goalLabel,
                style = typography.bodySmall.tabular().copy(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = if (isTargetMet) FontWeight.Bold else FontWeight.Medium,
                    color = if (isTargetMet) colors.semanticMastery else colors.textSecondary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StreakCircularRing(
    progress: Float,
    isTargetMet: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "streakRingProgress",
    )
    val ringColor by animateColorAsState(
        targetValue = if (isTargetMet) colors.semanticMastery else colors.accentPrimary,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 450f),
        label = "streakRingColor",
    )

    Box(
        modifier = modifier.size(38.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4.5.dp.toPx()
            val inset = strokePx / 2f
            val diameter = (size.minDimension - strokePx).coerceAtLeast(1f)
            val arcTopLeft = Offset(inset, inset)
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = colors.trackBg,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx),
            )

            if (animatedProgress > 0.005f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        if (isTargetMet) {
            CheckmarkIcon(
                tint = colors.semanticMastery,
                size = 13.dp,
            )
        }
    }
}

private val DEFAULT_RANK_INFO = RankInfo(
    rank = 1,
    title = "Novice",
    totalXp = 0L,
    currentRankFloorXp = 0L,
    nextRankThresholdXp = 500L,
    progressFraction = 0f,
    xpToNextRank = 500L,
)

@Composable
private fun RoutinesHorizontalRailSection(
    routines: List<Routine>,
    onManageClick: () -> Unit,
    onAddRoutineClick: () -> Unit,
    onRoutineTap: (Routine) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    var selectedSlot by remember { mutableStateOf<RoutineSlot?>(null) }
    val populatedSlots = remember(routines) { routines.map { it.slot }.toSet() }
    val effectiveSelectedSlot = selectedSlot?.takeIf { it in populatedSlots }

    val displayedRoutines = remember(routines, effectiveSelectedSlot) {
        val base = if (effectiveSelectedSlot != null) {
            routines.filter { it.slot == effectiveSelectedSlot }
        } else {
            routines
        }
        base.sortedWith(
            compareBy<Routine> { it.isCompletedToday }
                .thenBy { it.slot.ordinal }
                .thenBy { it.title.lowercase() },
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Section header: prominent 25sp ExtraBold title + CompactPrimaryPillButton("Manage")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "Routines",
                style = typography.displayMedium.copy(
                    fontFamily = FontDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 25.sp,
                    lineHeight = 29.sp,
                    letterSpacing = (-0.02).em,
                    color = colors.textPrimary,
                ),
            )

            CompactPrimaryPillButton(
                text = "Manage",
                onClick = onManageClick,
            )
        }

        // Subtle Morning · Day · Night slot filter chips
        if (routines.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoutineSlot.entries.forEach { slot ->
                    val hasItems = slot in populatedSlots
                    val isSelected = effectiveSelectedSlot == slot
                    val chipShape = RoundedCornerShape(radii.pill)
                    Box(
                        modifier = Modifier
                            .clip(chipShape)
                            .background(
                                when {
                                    isSelected -> colors.surfaceFeatured
                                    hasItems -> colors.surfaceElevated
                                    else -> Color.Transparent
                                },
                            )
                            .border(
                                width = 1.dp,
                                color = when {
                                    isSelected -> colors.accentPrimary
                                    hasItems -> colors.borderSubtle
                                    else -> colors.borderSubtle.copy(alpha = 0.5f)
                                },
                                shape = chipShape,
                            )
                            .clickable(enabled = hasItems, role = Role.Button) {
                                feedback.performLightClick(view)
                                selectedSlot = if (isSelected) null else slot
                            }
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                    ) {
                        BasicText(
                            text = slot.displayLabel(),
                            style = typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isSelected -> colors.accentPrimaryGlow
                                    hasItems -> colors.textSecondary
                                    else -> colors.textMuted
                                },
                            ),
                        )
                    }
                }
            }
        }

        // Edge-to-edge Horizontal Tactile Routine Rail (minimal 118×118dp tiles)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (displayedRoutines.isEmpty()) {
                item(key = "add_routine_tile") {
                    AddRoutineRailTile(onClick = onAddRoutineClick)
                }
            } else {
                items(
                    items = displayedRoutines,
                    key = { routine -> "routine_tile_${routine.id}" },
                ) { routine ->
                    RoutineRailTile(
                        routine = routine,
                        onTap = { onRoutineTap(routine) },
                    )
                }
                item(key = "trailing_add_routine_tile") {
                    CompactAddRoutineTile(onClick = onAddRoutineClick)
                }
            }
        }
    }
}

private val ROUTINE_TILE_SIZE = 118.dp

@Composable
private fun RoutineRailTile(
    routine: Routine,
    onTap: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii

    val isDone = routine.isCompletedToday
    val borderColor by animateColorAsState(
        targetValue = if (isDone) colors.semanticMastery.copy(alpha = 0.55f) else colors.borderTactile,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "routineTileBorder",
    )
    val lipColor by animateColorAsState(
        targetValue = if (isDone) colors.semanticMastery.copy(alpha = 0.30f) else colors.borderTactile,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "routineTileLip",
    )

    TactileCard(
        modifier = Modifier
            .width(ROUTINE_TILE_SIZE)
            .height(ROUTINE_TILE_SIZE),
        variant = TactileCardVariant.Compact,
        enabled = !isDone,
        onClick = onTap,
        contentPadding = PaddingValues(11.dp),
        containerColor = colors.surfaceTactile,
        borderColor = borderColor,
        lipColor = lipColor,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top: minimal miniStreak pill (no redundant slot tag)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(radii.pill))
                    .background(colors.surfaceElevated)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                PurpleFlameIcon(
                    tint = if (routine.miniStreak > 0) colors.accentPrimary else colors.textMuted,
                    size = 11.dp,
                )
                BasicText(
                    text = "${routine.miniStreak}",
                    style = typography.bodySmall.tabular().copy(
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (routine.miniStreak > 0) colors.accentPrimaryGlow else colors.textMuted,
                    ),
                )
            }

            // Middle: Crisp routine title
            BasicText(
                text = routine.title,
                style = typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    color = if (isDone) colors.textSecondary else colors.textPrimary,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            // Bottom: Tactile check circle or counter pill
            when (routine.mode) {
                RoutineMode.CHECK -> {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (isDone) colors.semanticMastery else colors.surfaceElevated)
                            .border(
                                width = 1.5.dp,
                                color = if (isDone) colors.semanticMastery else colors.accentPrimary,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isDone) {
                            CheckmarkIcon(tint = colors.bgCanvas, size = 14.dp)
                        }
                    }
                }

                RoutineMode.COUNTER -> {
                    val counterShape = RoundedCornerShape(radii.pill)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(counterShape)
                            .background(
                                if (isDone) colors.semanticMastery.copy(alpha = 0.18f)
                                else colors.surfaceFeatured,
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isDone) colors.semanticMastery else colors.accentPrimary,
                                shape = counterShape,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (isDone) {
                            CheckmarkIcon(tint = colors.semanticMastery, size = 12.dp)
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        BasicText(
                            text = "${routine.currentCount}/${routine.targetCount}",
                            style = typography.bodySmall.tabular().copy(
                                fontFamily = FontDisplay,
                                fontWeight = FontWeight.Bold,
                                color = if (isDone) colors.semanticMastery else colors.accentPrimaryGlow,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddRoutineRailTile(
    onClick: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    TactileCard(
        modifier = Modifier
            .width(ROUTINE_TILE_SIZE)
            .height(ROUTINE_TILE_SIZE),
        variant = TactileCardVariant.Compact,
        onClick = onClick,
        containerColor = colors.surfaceTactile,
        borderColor = colors.accentPrimary.copy(alpha = 0.55f),
        lipColor = colors.accentPrimaryDark,
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceFeatured)
                    .border(1.5.dp, colors.accentPrimary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                PlusIcon(tint = colors.accentPrimaryGlow, size = 14.dp)
            }
            BasicText(
                text = "Add Routine",
                style = typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CompactAddRoutineTile(
    onClick: () -> Unit,
) {
    val colors = SparkTheme.colors

    TactileCard(
        modifier = Modifier
            .width(58.dp)
            .height(ROUTINE_TILE_SIZE),
        variant = TactileCardVariant.Compact,
        onClick = onClick,
        containerColor = colors.surfaceTactile,
        borderColor = colors.borderSubtle,
        lipColor = colors.borderSubtle,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                PlusIcon(tint = colors.textSecondary, size = 15.dp)
            }
        }
    }
}

@Composable
private fun TodayTasksSectionHeader(
    dateLabel: String,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BasicText(
                text = "Tasks",
                style = typography.displayMedium.copy(
                    fontFamily = FontDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 25.sp,
                    lineHeight = 29.sp,
                    letterSpacing = (-0.02).em,
                    color = colors.textPrimary,
                ),
                maxLines = 1,
            )
            if (dateLabel.isNotBlank()) {
                BasicText(
                    text = dateLabel,
                    style = typography.bodySmall.copy(color = colors.textMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        CompactPrimaryPillButton(
            text = "Add",
            onClick = onAddClick,
            leadingIcon = { PlusIcon(tint = colors.ctaPrimaryText, size = 13.dp) },
        )
    }
}

@Composable
private fun TaskPriorityGroupLabel(
    label: String,
    isSignal: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (isSignal) colors.accentPrimary else colors.textMuted.copy(alpha = 0.6f)),
        )
        BasicText(
            text = label,
            style = typography.bodySmall.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSignal) colors.accentPrimaryGlow else colors.textMuted,
            ),
        )
    }
}

/**
 * Pure Compose Foundation Swipe-to-Right to Delete wrapper for task rows.
 * Swiping right reveals a crisp `#FF5C7A` SemanticDanger backdrop + trash icon,
 * firing haptic feedback at threshold and snapping cleanly to delete/unpin.
 */
@Composable
private fun SwipeToDeleteTaskRow(
    task: TodayTask,
    onToggle: () -> Unit,
    onDeleteOrUnpin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val cardShape = RoundedCornerShape(radii.compactCard)
    val offsetX = remember(task.id) { Animatable(0f) }
    var rowWidthPx by remember(task.id) { mutableFloatStateOf(1f) }
    var hasCrossedThreshold by remember(task.id) { mutableStateOf(false) }

    val minThresholdPx = with(density) { 92.dp.toPx() }
    val deleteThresholdPx = (rowWidthPx * 0.34f).coerceAtLeast(minThresholdPx)

    val draggableState = rememberDraggableState { delta ->
        val next = (offsetX.value + delta).coerceIn(0f, rowWidthPx)
        val nowCrossed = next >= deleteThresholdPx
        if (nowCrossed && !hasCrossedThreshold) {
            feedback.performLightClick(view)
        }
        hasCrossedThreshold = nowCrossed
        scope.launch {
            offsetX.snapTo(next)
        }
    }

    val revealFraction = (offsetX.value / deleteThresholdPx).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { rowWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .clip(cardShape),
    ) {
        // Revealed SemanticDanger delete/unpin backdrop behind the card
        if (offsetX.value > 0.5f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.semanticDanger.copy(alpha = (0.28f + 0.72f * revealFraction).coerceIn(0f, 1f)))
                    .padding(start = 20.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                val iconScale = 0.85f + 0.20f * revealFraction
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                        alpha = (0.4f + 0.6f * revealFraction).coerceIn(0f, 1f)
                    },
                ) {
                    TrashIcon(tint = colors.ctaPrimaryBg, size = 18.dp)
                    BasicText(
                        text = if (task.sourceType != TaskSourceType.MANUAL) "Unpin" else "Delete",
                        style = typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.ctaPrimaryBg,
                        ),
                    )
                }
            }
        }

        // Foreground draggable Signal or Noise task card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offsetX.value
                }
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = { velocity ->
                        val shouldDelete = offsetX.value >= deleteThresholdPx ||
                            (velocity > 900f && offsetX.value > deleteThresholdPx * 0.45f)
                        if (shouldDelete) {
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = rowWidthPx,
                                    animationSpec = tween(durationMillis = 160),
                                )
                                onDeleteOrUnpin()
                            }
                        } else {
                            hasCrossedThreshold = false
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
                                )
                            }
                        }
                    },
                ),
        ) {
            TodayTaskCard(
                task = task,
                onToggle = onToggle,
            )
        }
    }
}

@Composable
private fun TodayTaskCard(
    task: TodayTask,
    onToggle: () -> Unit,
) {
    val colors = SparkTheme.colors
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val isSignal = task.priority == TaskPriority.SIGNAL

    if (isSignal) {
        TactileCard(
            modifier = Modifier.fillMaxWidth(),
            variant = TactileCardVariant.Compact,
            containerColor = colors.surfaceTactile,
            borderColor = if (task.isCompleted) colors.borderSubtle else colors.accentPrimary.copy(alpha = 0.42f),
            lipColor = if (task.isCompleted) colors.borderSubtle else colors.accentPrimaryDark.copy(alpha = 0.65f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            onClick = onToggle,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Distinct Lavender vertical accent bar marking Signal priority
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(radii.pill))
                        .background(if (task.isCompleted) colors.borderSubtle else colors.accentPrimary),
                )
                Spacer(modifier = Modifier.width(12.dp))
                TodayTaskCardInnerContent(
                    task = task,
                    isSignal = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    } else {
        // Quieter, understated Noise card surface
        val shape = RoundedCornerShape(radii.compactCard)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surfaceElevated.copy(alpha = if (task.isCompleted) 0.55f else 0.85f))
                .border(1.dp, colors.borderSubtle, shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                ) {
                    feedback.performLightClick(view)
                    onToggle()
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            TodayTaskCardInnerContent(
                task = task,
                isSignal = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TodayTaskCardInnerContent(
    task: TodayTask,
    isSignal: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val sourceColor = resolveTaskSourceColor(task, colors)
    val isLinked = task.sourceType != TaskSourceType.MANUAL

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Tactile circular checkbox
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (task.isCompleted) colors.semanticMastery else Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = when {
                        task.isCompleted -> colors.semanticMastery
                        isSignal -> sourceColor
                        else -> colors.textMuted
                    },
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (task.isCompleted) {
                CheckmarkIcon(tint = colors.bgCanvas, size = 13.dp)
            }
        }

        // Title + optional linked origin subtitle
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText(
                text = task.title,
                style = typography.titleMedium.copy(
                    fontSize = if (isSignal) 16.sp else 15.sp,
                    fontWeight = if (isSignal) FontWeight.Bold else FontWeight.SemiBold,
                    color = when {
                        task.isCompleted -> colors.textMuted
                        isSignal -> colors.textPrimary
                        else -> colors.textSecondary
                    },
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (isLinked) {
                BasicText(
                    text = resolveTaskSourceLabel(task),
                    style = typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = colors.textMuted,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Subtle optional scheduledTime pill (zero S/M/L badges, zero trash button)
        val scheduledTime = task.scheduledTime
        if (!scheduledTime.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(SparkTheme.radii.pill))
                    .background(colors.bgCanvas.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                ClockIcon(
                    tint = if (task.isCompleted) colors.textMuted else colors.textSecondary,
                    size = 12.dp,
                )
                BasicText(
                    text = scheduledTime,
                    style = typography.bodySmall.tabular().copy(
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (task.isCompleted) colors.textMuted else colors.textSecondary,
                    ),
                    maxLines = 1,
                )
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
        ExamStage.READ -> "Study · Read"
        ExamStage.PRACTICE -> "Study · Practice"
        ExamStage.REVIEW -> "Study · Review"
        null -> "Study"
    }
    TaskSourceType.PROJECT_TASK -> "Project"
}
