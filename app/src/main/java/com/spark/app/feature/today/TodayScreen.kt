package com.spark.app.feature.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.FontDisplay
import com.spark.app.core.designsystem.SparkColors
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.core.designsystem.components.SparkMascot
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.core.designsystem.components.ThickProgressBar
import com.spark.app.domain.model.ExamStage
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.RoutineMode
import com.spark.app.domain.model.RoutineSlot
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.TaskSourceType
import com.spark.app.domain.model.TodayTask
import kotlin.math.roundToInt

/**
 * Today Command Center screen.
 *
 * Composition:
 * 1. Editorial Header (`Today` + uppercase date left; compact inline HUD + clean circular avatar right)
 * 2. Open-Canvas "Peeking Flame" Bento Hero (`SparkMascot` floating over Hero `TactileCard` + 2-column Fuel Split)
 * 3. Horizontal Tactile Routine Rail (`LazyRow` of square-ish 3D habit tiles with slot chips & miniStreak)
 * 4. Punchy Unified Tasks list (`TactileCard.Compact` rows with circular checkbox, source dot & size tag)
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        ) {
            // 1. Editorial Header + Compact HUD
            item(key = "editorial_header") {
                TodayEditorialHeader(
                    dateLabel = uiState.todayDateLabel,
                    displayName = uiState.displayName,
                    totalXp = uiState.totalXp,
                    currentStreak = uiState.currentStreak,
                    mainFreezes = uiState.mainFreezes,
                    isBoosterActive = uiState.isXpBoosterActive,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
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
                            modifier = Modifier
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(top = 14.dp),
                        )
                    }
                }
            }

            // 2. Open-Canvas "Peeking Flame" Bento Hero
            item(key = "hero_bento") {
                PeekingFlameBentoHero(
                    hero = uiState.hero,
                    modifier = Modifier
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 14.dp),
                )
            }

            // 3. Horizontal Tactile Routine Rail (edge-to-edge LazyRow)
            item(key = "routines_rail") {
                RoutinesHorizontalRailSection(
                    routines = uiState.allRoutines,
                    onManageClick = onOpenRoutineManager,
                    onAddRoutineClick = onStartNewRoutine,
                    onRoutineTap = onRoutineTap,
                    modifier = Modifier.padding(top = 26.dp),
                )
            }

            // 4. Punchy Tasks Section Header
            item(key = "tasks_header") {
                TodayTasksSectionHeader(
                    completedCount = uiState.tasksCompletedCount,
                    totalCount = uiState.tasksTotalCount,
                    onAddClick = onOpenQuickAddTask,
                    modifier = Modifier
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 26.dp, bottom = 12.dp),
                )
            }

            if (uiState.todayTasks.isEmpty()) {
                item(key = "tasks_empty") {
                    EmptyTodayTasksState(
                        onAddFirstClick = onOpenQuickAddTask,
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
        }
    }

    // Settings Sheet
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
private fun TodayEditorialHeader(
    dateLabel: String,
    displayName: String,
    totalXp: Long,
    currentStreak: Int,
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
        // Left: Editorial DisplayLarge title + crisp uppercase date line
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(
                text = "Today",
                style = typography.displayLarge.copy(color = colors.textPrimary),
                maxLines = 1,
            )
            if (dateLabel.isNotBlank()) {
                BasicText(
                    text = dateLabel,
                    style = typography.sectionOverline.copy(color = colors.textSecondary),
                    maxLines = 1,
                )
            }
        }

        // Right: Tight inline HUD cluster + clean circular avatar trigger
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val hudShape = RoundedCornerShape(radii.pill)
            Row(
                modifier = Modifier
                    .clip(hudShape)
                    .background(if (isBoosterActive) colors.surfaceFeatured else colors.surfaceElevated)
                    .border(
                        width = 1.dp,
                        color = if (isBoosterActive) colors.semanticXp.copy(alpha = 0.7f) else colors.borderSubtle,
                        shape = hudShape,
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InlineHudStat(
                    value = formatCompactXp(totalXp) + if (isBoosterActive) " 2x" else "",
                    valueColor = colors.semanticXp,
                    icon = { XpBoltIcon(tint = colors.semanticXp, size = 13.dp) },
                )
                InlineHudStat(
                    value = "$currentStreak",
                    valueColor = colors.accentPrimary,
                    icon = { PurpleFlameIcon(tint = colors.accentPrimary, size = 13.dp) },
                )
                InlineHudStat(
                    value = "$mainFreezes",
                    valueColor = colors.accentPrimaryGlow,
                    icon = { FreezeCrystalIcon(tint = colors.accentPrimaryGlow, size = 13.dp) },
                )
            }

            val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceFeatured)
                    .border(1.5.dp, colors.accentPrimary, CircleShape)
                    .clickable(role = Role.Button) {
                        feedback.performLightClick(view)
                        onOpenSettings()
                    },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = initial,
                    style = typography.titleMedium.copy(
                        fontFamily = FontDisplay,
                        color = colors.accentPrimaryGlow,
                    ),
                )
            }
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
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        icon()
        BasicText(
            text = value,
            style = SparkTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Bold,
                color = valueColor,
                fontFeatureSettings = "tnum",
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
 * Open-Canvas "Peeking Flame" Bento Hero:
 * `SparkMascot` floats freely on the `#0B0B14` canvas with a soft radial lavender glow,
 * overlapping the top-left rim of the Hero `TactileCard` above a 2-column Bento Fuel Split.
 */
@Composable
private fun PeekingFlameBentoHero(
    hero: HeroFlameUiState,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    val isBlaze = hero.streakState == StreakState.BLAZE
    val isSpark = hero.streakState == StreakState.SPARK
    val isAtRisk = hero.isStreakAtRisk

    val containerColor = if (isBlaze) colors.surfaceFeatured else colors.surfaceTactile
    val borderColor = when {
        isBlaze -> colors.accentPrimaryGlow
        isSpark -> colors.accentPrimary
        isAtRisk -> colors.accentPrimaryDark
        else -> colors.borderTactile
    }
    val lipColor = when {
        isBlaze || isSpark -> colors.accentPrimaryDark
        else -> colors.borderTactile
    }

    val showBlazeBars = hero.isBlazeTargetMode
    val taskProgress = if (showBlazeBars) hero.blazeTaskProgress else hero.sparkTaskProgress
    val studyProgress = if (showBlazeBars) hero.blazeStudyProgress else hero.sparkStudyProgress

    val taskFigure = if (hero.tasksTotal > 0) {
        "${hero.tasksCompleted}/${hero.tasksTotal}"
    } else {
        "0%"
    }
    val taskThresholdLabel = if (showBlazeBars) {
        if (hero.meetsBlazeTaskFloor) {
            val pct = if (hero.tasksTotal > 0) {
                ((hero.tasksCompleted.toFloat() / hero.tasksTotal) * 100f).roundToInt()
            } else 0
            "Blaze 80% · $pct%"
        } else {
            "Min ${hero.blazeMinTasks} tasks"
        }
    } else {
        "Spark 50% · Blaze 80%"
    }
    val studyThresholdLabel = if (showBlazeBars) {
        "Blaze ${hero.blazeTargetMinutes}m"
    } else {
        "Spark ${hero.sparkTargetMinutes}m · Blaze ${hero.blazeTargetMinutes}m"
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // Soft open-canvas radial lavender glow behind the peeking flame (no box, no border)
        val glowCore = when {
            isBlaze -> colors.accentPrimaryGlow
            isAtRisk -> colors.accentPrimaryDark
            else -> colors.accentPrimary
        }
        Canvas(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 2.dp)
                .size(116.dp),
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowCore.copy(alpha = if (isBlaze) 0.36f else 0.24f),
                        colors.accentPrimaryGlow.copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.46f),
                    radius = size.width * 0.54f,
                ),
                radius = size.width * 0.54f,
                center = Offset(size.width * 0.5f, size.height * 0.46f),
            )
        }

        // Main Hero TactileCard shifted down so SparkMascot peeks cleanly over its top-left rim
        TactileCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 36.dp),
            variant = TactileCardVariant.Standard,
            containerColor = containerColor,
            borderColor = borderColor,
            lipColor = lipColor,
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Top Status Row (indented cleanly to clear the peeking mascot)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(modifier = Modifier.width(86.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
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

                        if (hero.isDayOnePrompt) {
                            BasicText(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = colors.textPrimary)) {
                                        append("Ignite ")
                                    }
                                    withStyle(SpanStyle(color = colors.accentPrimary)) {
                                        append("Day 1")
                                    }
                                },
                                style = typography.displayMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            BasicText(
                                text = hero.headline,
                                style = typography.displayMedium.copy(
                                    color = when {
                                        isAtRisk -> colors.semanticDanger
                                        isBlaze -> colors.accentPrimaryGlow
                                        else -> colors.textPrimary
                                    },
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // 2-Column Bento Fuel Split (Tasks left | Study right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BentoFuelTile(
                        label = "Tasks",
                        figure = taskFigure,
                        thresholdHint = taskThresholdLabel,
                        progress = taskProgress,
                        isMastery = taskProgress >= 1f,
                        modifier = Modifier.weight(1f),
                    )
                    BentoFuelTile(
                        label = "Study",
                        figure = "${hero.studyMinutesLogged}m",
                        thresholdHint = studyThresholdLabel,
                        progress = studyProgress,
                        isMastery = studyProgress >= 1f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Open-canvas SparkMascot layered above the card's top-left border
        SparkMascot(
            mood = hero.flameMood,
            size = 86.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 2.dp),
        )
    }
}

@Composable
private fun BentoFuelTile(
    label: String,
    figure: String,
    thresholdHint: String,
    progress: Float,
    isMastery: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceElevated)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            BasicText(
                text = figure,
                style = typography.displayMedium.copy(
                    color = if (isMastery) colors.semanticMastery else colors.textPrimary,
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
            )
            BasicText(
                text = label,
                style = typography.bodySmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                ),
                maxLines = 1,
            )
        }

        ThickProgressBar(
            progress = progress,
            isMastery = isMastery,
            height = 8.dp,
        )

        BasicText(
            text = thresholdHint,
            style = typography.bodySmall.copy(
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = if (isMastery) colors.semanticMastery else colors.textMuted,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        BasicText(
            text = label,
            style = typography.sectionOverline.copy(
                fontSize = 10.sp,
                lineHeight = 14.sp,
                color = textColor,
            ),
        )
    }
}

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
                    style = typography.ctaLabel.copy(color = colors.textPrimary),
                )
                if (routines.isNotEmpty()) {
                    val doneCount = routines.count { it.isCompletedToday }
                    BasicText(
                        text = "$doneCount/${routines.size}",
                        style = typography.bodySmall.copy(
                            color = if (doneCount == routines.size) colors.semanticMastery
                            else colors.textMuted,
                            fontFeatureSettings = "tnum",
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
            .width(128.dp)
            .height(140.dp),
        variant = TactileCardVariant.Compact,
        enabled = !isDone,
        onClick = onTap,
        contentPadding = PaddingValues(12.dp),
        containerColor = if (isDone) colors.surfaceTactile else colors.surfaceTactile,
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
                        style = typography.bodySmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (routine.miniStreak > 0) colors.accentPrimaryGlow else colors.textMuted,
                            fontFeatureSettings = "tnum",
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
                                width = 2.dp,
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
                            style = typography.bodyMedium.copy(
                                fontFamily = FontDisplay,
                                color = if (isDone) colors.semanticMastery else colors.accentPrimaryGlow,
                                fontFeatureSettings = "tnum",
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
            .width(148.dp)
            .height(112.dp),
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
                text = "+ Add Routine",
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
    completedCount: Int,
    totalCount: Int,
    onAddClick: () -> Unit,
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                text = "Tasks",
                style = typography.ctaLabel.copy(color = colors.textPrimary),
            )
            if (totalCount > 0) {
                BasicText(
                    text = "$completedCount/$totalCount",
                    style = typography.bodySmall.copy(
                        color = if (completedCount == totalCount) colors.semanticMastery
                        else colors.textMuted,
                        fontFeatureSettings = "tnum",
                    ),
                )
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
            PlusIcon(tint = colors.ctaPrimaryText, size = 12.dp)
            BasicText(
                text = "Add",
                style = typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.ctaPrimaryText,
                ),
            )
        }
    }
}

@Composable
private fun EmptyTodayTasksState(
    onAddFirstClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BasicText(
            text = "Nothing pinned for today.",
            style = typography.bodyMedium.copy(color = colors.textSecondary),
        )
        TactileCard(
            modifier = Modifier.fillMaxWidth(),
            variant = TactileCardVariant.Compact,
            onClick = onAddFirstClick,
            borderColor = colors.accentPrimary.copy(alpha = 0.5f),
            lipColor = colors.accentPrimaryDark,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlusIcon(tint = colors.accentPrimaryGlow, size = 15.dp)
                Spacer(modifier = Modifier.width(8.dp))
                BasicText(
                    text = "Add first task",
                    style = typography.titleMedium.copy(color = colors.textPrimary),
                )
            }
        }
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
            // Bold circular tactile checkbox
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (task.isCompleted) colors.semanticMastery else Color.Transparent)
                    .border(
                        width = 2.dp,
                        color = if (task.isCompleted) colors.semanticMastery else sourceColor,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (task.isCompleted) {
                    CheckmarkIcon(tint = colors.bgCanvas, size = 13.dp)
                }
            }

            // Clear task title (+ subtle origin tag only when linked from Study/Project)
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
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = sourceColor,
                        ),
                        maxLines = 1,
                    )
                }
            }

            // Subtle colored source dot + compact S/M/L badge + unobtrusive delete/unpin
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(sourceColor),
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.surfaceElevated)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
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
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDeleteOrUnpin),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLinked) {
                        CloseIcon(tint = colors.textMuted, size = 13.dp)
                    } else {
                        TrashIcon(tint = colors.textMuted, size = 13.dp)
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
