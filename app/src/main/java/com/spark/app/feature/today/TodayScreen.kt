package com.spark.app.feature.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.spark.app.domain.model.TaskSourceType
import com.spark.app.domain.model.TodayTask

/**
 * Today Command Center screen.
 *
 * Composition on `#0B0B14` Midnight Ink:
 * 1. Open-Canvas Top Bar (asymmetric 3-line menu icon left; unboxed Streak / XP / Freeze HUD right)
 * 2. Central Rank Hero (`54.dp` faceted Hexagonal Rank Badge + Rank label + XP subtitle + Curved Progress Arc)
 * 3. Two 50/50 Streak Condition Capsules (`Tasks` & `Study` with circular rings + direct Focus shortcut)
 * 4. Punchy Unified Tasks list (`Tasks` + muted date + `+ Add`, above Routines)
 * 5. Horizontal Tactile Routine Rail (`Routines` + `Manage` + `140×140.dp` 3D habit tiles)
 */
@Composable
fun TodayScreen(
    onOpenSettings: () -> Unit,
    onOpenFocusTimer: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TodayScreenContent(
        uiState = uiState,
        onOpenSettings = onOpenSettings,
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
    onQuickAddSizeSelected: (com.spark.app.domain.model.TaskSize) -> Unit,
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
            // 1. Open-Canvas Top Bar (menu left; unboxed Streak / XP / Freeze HUD right)
            item(key = "today_top_bar") {
                TodayTopBar(
                    currentStreak = uiState.currentStreak,
                    totalXp = uiState.totalXp,
                    mainFreezes = uiState.mainFreezes,
                    isBoosterActive = uiState.isXpBoosterActive,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                )
            }

            // Optional transient milestone / rank-up / streak celebration banner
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

            // 2. Central Rank Hero + Curved Progress Arc
            item(key = "rank_hero_arc") {
                CentralRankHeroSection(
                    rankInfo = effectiveRankInfo,
                    modifier = Modifier
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 6.dp),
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
                        .padding(top = 12.dp),
                )
            }

            // 4. Tasks Section (Primary Priority — ABOVE Routines)
            item(key = "tasks_header") {
                TodayTasksSectionHeader(
                    dateLabel = uiState.todayDateLabel,
                    onAddClick = onOpenQuickAddTask,
                    modifier = Modifier
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 20.dp, bottom = 10.dp),
                )
            }

            if (uiState.todayTasks.isEmpty()) {
                item(key = "tasks_empty") {
                    SparkEmptyState(
                        headline = "Nothing pinned for today",
                        subtitle = "Add a quick task or pin work from Study and Projects to build momentum.",
                        ctaLabel = "Add First Task",
                        onCtaClick = onOpenQuickAddTask,
                        ctaLeadingIcon = { PlusIcon(tint = colors.ctaPrimaryText, size = 16.dp) },
                        modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                    )
                }
            } else {
                itemsIndexed(
                    items = uiState.todayTasks,
                    key = { _, task -> "task_${task.id}" },
                ) { index, task ->
                    TodayTaskRow(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onDeleteOrUnpin = { onDeleteOrUnpinTask(task) },
                        modifier = Modifier
                            .padding(horizontal = spacing.screenHorizontal)
                            .padding(top = if (index == 0) 0.dp else spacing.cardStackCompact),
                    )
                }
            }

            // 5. Horizontal Tactile Routine Rail (below Tasks)
            item(key = "routines_rail") {
                RoutinesHorizontalRailSection(
                    routines = uiState.allRoutines,
                    onManageClick = onOpenRoutineManager,
                    onAddRoutineClick = onStartNewRoutine,
                    onRoutineTap = onRoutineTap,
                    modifier = Modifier.padding(top = 24.dp),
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
            onSizeSelected = onQuickAddSizeSelected,
            onSubmit = onSubmitQuickAddTask,
            onDismiss = onDismissQuickAddTask,
        )
    }
}

@Composable
private fun TodayTopBar(
    currentStreak: Int,
    totalXp: Long,
    mainFreezes: Int,
    isBoosterActive: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Asymmetric 3-line menu icon opening Settings (40dp touch target)
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) {
                    feedback.performLightClick(view)
                    onOpenSettings()
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            AsymmetricMenuIcon(
                tint = colors.textPrimary,
                size = 22.dp,
            )
        }

        // Right: Unboxed status HUD directly on #0B0B14 (optional 2x chip + Streak + XP + Freeze)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isBoosterActive) {
                val boosterShape = RoundedCornerShape(radii.pill)
                Box(
                    modifier = Modifier
                        .clip(boosterShape)
                        .background(colors.surfaceFeatured)
                        .border(1.dp, colors.accentPrimary, boosterShape)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "2x",
                        style = typography.bodySmall.tabular().copy(
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentPrimaryGlow,
                        ),
                        maxLines = 1,
                    )
                }
            }

            InlineHudStat(
                value = "$currentStreak",
                valueColor = colors.accentPrimary,
                icon = { PurpleFlameIcon(tint = colors.accentPrimary, size = 15.dp) },
            )
            InlineHudStat(
                value = formatCompactXp(totalXp),
                valueColor = colors.semanticXp,
                icon = { XpBoltIcon(tint = colors.semanticXp, size = 15.dp) },
            )
            InlineHudStat(
                value = "$mainFreezes",
                valueColor = colors.accentPrimaryGlow,
                icon = { FreezeCrystalIcon(tint = colors.accentPrimaryGlow, size = 15.dp) },
            )
        }
    }
}

@Composable
private fun InlineHudStat(
    value: String,
    valueColor: Color,
    icon: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon()
        BasicText(
            text = value,
            style = SparkTheme.typography.bodySmall.tabular().copy(
                fontWeight = FontWeight.Bold,
                color = valueColor,
            ),
            maxLines = 1,
        )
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
                    style = typography.bodySmall.copy(color = colors.semanticXp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            CloseIcon(tint = colors.textSecondary, size = 14.dp)
        }
    }
}

/**
 * Compact (~136dp) Central Rank Hero:
 * - Centered `54.dp` faceted Hexagonal Rank Badge
 * - Centered `Rank X · Title` + tabular `current / target XP` subtitle
 * - Full-width shallow upward horizon-like [CurvedRankProgressArc]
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
            size = 54.dp,
        )

        Spacer(modifier = Modifier.height(6.dp))

        BasicText(
            text = "Rank ${rankInfo.rank} · ${rankInfo.title}",
            style = typography.titleMedium.copy(
                fontFamily = FontDisplay,
                color = colors.textPrimary,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(2.dp))

        BasicText(
            text = "$xpIntoRank / $rankSpan XP",
            style = typography.bodySmall.tabular().copy(
                color = colors.textSecondary,
            ),
            maxLines = 1,
        )

        Spacer(modifier = Modifier.height(10.dp))

        CurvedRankProgressArc(
            progress = rankInfo.progressFraction,
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
        )
    }
}

/**
 * Shallow upward horizon-like curved progress arc drawn on Compose [Canvas] with
 * `7.dp` rounded stroke, `#232436` track, animated Lavender gradient fill, and a luminous tip highlight.
 */
@Composable
private fun CurvedRankProgressArc(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
        label = "curvedRankArcProgress",
    )

    Canvas(modifier = modifier) {
        val strokePx = 7.dp.toPx()
        val inset = strokePx / 2f + 2.dp.toPx()
        val startX = inset
        val endX = (size.width - inset).coerceAtLeast(startX + 1f)
        val baseY = size.height - inset
        val apexY = inset
        // Control point y such that the quadratic Bézier midpoint at t = 0.5 hits apexY exactly.
        val controlY = 2f * apexY - baseY

        val p0 = Offset(startX, baseY)
        val p1 = Offset((startX + endX) / 2f, controlY)
        val p2 = Offset(endX, baseY)

        val trackPath = Path().apply {
            moveTo(p0.x, p0.y)
            quadraticTo(p1.x, p1.y, p2.x, p2.y)
        }
        drawPath(
            path = trackPath,
            color = colors.trackBg,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )

        val t = animatedProgress.coerceIn(0f, 1f)
        if (t > 0.004f) {
            // Exact quadratic Bézier subdivision at parameter t via De Casteljau's algorithm
            val q0 = Offset(
                x = p0.x + (p1.x - p0.x) * t,
                y = p0.y + (p1.y - p0.y) * t,
            )
            val q1 = Offset(
                x = p1.x + (p2.x - p1.x) * t,
                y = p1.y + (p2.y - p1.y) * t,
            )
            val tip = Offset(
                x = q0.x + (q1.x - q0.x) * t,
                y = q0.y + (q1.y - q0.y) * t,
            )

            val fillPath = Path().apply {
                moveTo(p0.x, p0.y)
                quadraticTo(q0.x, q0.y, tip.x, tip.y)
            }
            drawPath(
                path = fillPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(colors.accentPrimary, colors.accentPrimaryGlow),
                    startX = startX,
                    endX = endX,
                ),
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Subtle luminous tip highlight
            drawCircle(
                color = colors.accentPrimaryGlow.copy(alpha = 0.34f),
                radius = strokePx * 0.92f,
                center = tip,
            )
            drawCircle(
                color = colors.textPrimary.copy(alpha = 0.85f),
                radius = strokePx * 0.30f,
                center = tip,
            )
        }
    }
}

/**
 * Two 50/50 soft-surface streak condition capsules (`Tasks` & `Study`) below the curved arc.
 * Uses `SurfaceElevated` + `1.dp` `borderSubtle` (no heavy 4dp lip) so they stay lighter than
 * the interactive `TactileCard` task rows directly below.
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
        // Section header: bold Routines title + subtle Manage text action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicText(
                    text = "Routines",
                    style = typography.sectionTitle.copy(color = colors.textPrimary),
                )
                if (routines.isNotEmpty()) {
                    val doneCount = routines.count { it.isCompletedToday }
                    BasicText(
                        text = "$doneCount/${routines.size}",
                        style = typography.bodySmall.tabular().copy(
                            color = if (doneCount == routines.size) colors.semanticMastery
                            else colors.textMuted,
                        ),
                    )
                }
            }

            BasicText(
                text = "Manage",
                style = typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.accentPrimaryGlow,
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(radii.pill))
                    .clickable(role = Role.Button) {
                        feedback.performLightClick(view)
                        onManageClick()
                    }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }

        // Subtle Morning · Day · Night slot filter chips when routines span slots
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

        // Edge-to-edge Horizontal Tactile Routine Rail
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
            .width(140.dp)
            .height(140.dp),
        variant = TactileCardVariant.Compact,
        enabled = !isDone,
        onClick = onTap,
        contentPadding = PaddingValues(12.dp),
        containerColor = colors.surfaceTactile,
        borderColor = borderColor,
        lipColor = lipColor,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top row: crisp miniStreak pill (🔥 N) + subtle slot cue
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(radii.pill))
                        .background(colors.surfaceElevated)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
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

                BasicText(
                    text = routine.slot.shortTag(),
                    style = typography.sectionOverline.copy(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        color = colors.textMuted,
                    ),
                )
            }

            // Middle: Routine title
            BasicText(
                text = routine.title,
                style = typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    color = if (isDone) colors.textSecondary else colors.textPrimary,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            // Bottom: Big tactile check circle or 1/2 counter pill
            when (routine.mode) {
                RoutineMode.CHECK -> {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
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
                            CheckmarkIcon(tint = colors.bgCanvas, size = 16.dp)
                        }
                    }
                }

                RoutineMode.COUNTER -> {
                    val counterShape = RoundedCornerShape(radii.pill)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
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
                            CheckmarkIcon(tint = colors.semanticMastery, size = 13.dp)
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        BasicText(
                            text = "${routine.currentCount}/${routine.targetCount}",
                            style = typography.bodyMedium.tabular().copy(
                                fontFamily = FontDisplay,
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
            .width(140.dp)
            .height(140.dp),
        variant = TactileCardVariant.Compact,
        onClick = onClick,
        containerColor = colors.surfaceTactile,
        borderColor = colors.accentPrimary.copy(alpha = 0.55f),
        lipColor = colors.accentPrimaryDark,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceFeatured)
                    .border(1.5.dp, colors.accentPrimary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                PlusIcon(tint = colors.accentPrimaryGlow, size = 16.dp)
            }
            BasicText(
                text = "Add Routine",
                style = typography.bodyMedium.copy(color = colors.textPrimary),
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
            .width(64.dp)
            .height(140.dp),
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
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                PlusIcon(tint = colors.textSecondary, size = 16.dp)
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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                text = "Tasks",
                style = typography.sectionTitle.copy(color = colors.textPrimary),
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
private fun TodayTaskRow(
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

    val sourceColor = resolveTaskSourceColor(task, colors)
    val isLinked = task.sourceType != TaskSourceType.MANUAL

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        variant = TactileCardVariant.Compact,
        borderColor = if (task.isCompleted) colors.borderSubtle else colors.borderTactile,
        lipColor = if (task.isCompleted) colors.borderSubtle else colors.borderTactile,
        onClick = onToggle,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Bold circular tactile checkbox tinted by source color
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (task.isCompleted) colors.semanticMastery else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (task.isCompleted) colors.semanticMastery else sourceColor,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (task.isCompleted) {
                    CheckmarkIcon(tint = colors.bgCanvas, size = 13.dp)
                }
            }

            // Clear task title (+ calm muted origin label only when linked from Study/Project)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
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
                if (isLinked) {
                    BasicText(
                        text = resolveTaskSourceLabel(task),
                        style = typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = colors.textSecondary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Compact S/M/L tag (SparkRadii.badge) + 40dp delete/unpin touch target with haptic feedback
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(radii.badge))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(radii.badge))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    BasicText(
                        text = task.size.name,
                        style = typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary,
                        ),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            feedback.performLightClick(view)
                            onDeleteOrUnpin()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLinked) {
                        CloseIcon(tint = colors.textMuted, size = 14.dp)
                    } else {
                        TrashIcon(tint = colors.textMuted, size = 14.dp)
                    }
                }
            }
        }
    }
}

private fun RoutineSlot.shortTag(): String = when (this) {
    RoutineSlot.MORNING -> "AM"
    RoutineSlot.DAY -> "DAY"
    RoutineSlot.NIGHT -> "PM"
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

private fun formatCompactXp(xp: Long): String = when {
    xp >= 10_000L -> "${xp / 1_000L}k"
    else -> xp.toString()
}
