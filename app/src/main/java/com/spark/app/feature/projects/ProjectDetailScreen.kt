package com.spark.app.feature.projects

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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SegmentedOption
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.SparkDarkTextField
import com.spark.app.core.designsystem.components.SparkSegmentedPillSelector
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.core.designsystem.components.ThickProgressBar
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.TaskSize

/**
 * T5.2 — Project Detail screen:
 * Displays project header (back, edit, delete, color dot, deadline, progress bar, X/Y count),
 * inline `+150 XP` Project Clear Bonus confirmation banner, fast Quick-Add Task flow with
 * one-tap `S` (+15 XP) / `M` (+40 XP) / `L` (+90 XP) selector, and flat task list with
 * completion toggle, bidirectional `+ Today` / `In Today` pin toggle, and task deletion.
 */
@Composable
fun ProjectDetailScreen(
    projectId: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProjectsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val projectCard = uiState.allProjectsById[projectId]

    ProjectDetailContent(
        projectCard = projectCard,
        today = uiState.today,
        quickAddDraft = uiState.quickAddTaskDraft,
        bannerMessage = uiState.bannerMessage,
        editorDraft = uiState.projectEditorDraft?.takeIf { it.editingProjectId == projectId },
        onNavigateBack = onNavigateBack,
        onDismissBanner = viewModel::dismissBanner,
        onOpenEditProject = {
            if (projectCard != null) {
                viewModel.openEditProjectSheet(projectCard.project)
            }
        },
        onDeleteProject = {
            viewModel.deleteProject(projectId)
            onNavigateBack()
        },
        onQuickAddTitleChange = viewModel::updateQuickAddTitle,
        onQuickAddSizeSelected = viewModel::updateQuickAddSize,
        onQuickAddSubmit = { viewModel.submitQuickAddTask(projectId) },
        onToggleTaskCompletion = { taskId ->
            viewModel.toggleProjectTaskCompletion(projectId = projectId, taskId = taskId)
        },
        onTogglePinToToday = { taskId ->
            viewModel.togglePinTaskToToday(projectId = projectId, taskId = taskId)
        },
        onDeleteTask = { taskId ->
            viewModel.deleteProjectTask(projectId = projectId, taskId = taskId)
        },
        onEditorTitleChange = viewModel::updateProjectEditorTitle,
        onEditorColorSelected = viewModel::updateProjectEditorColor,
        onEditorHasDeadlineChange = viewModel::updateProjectEditorHasDeadline,
        onEditorDeadlineDaysChange = viewModel::updateProjectEditorDeadlineDays,
        onEditorSubmit = viewModel::submitProjectEditor,
        onEditorDismiss = viewModel::dismissProjectEditorSheet,
        modifier = modifier,
    )
}

@Composable
private fun ProjectDetailContent(
    projectCard: ProjectCardUiState?,
    today: java.time.LocalDate,
    quickAddDraft: QuickAddProjectTaskDraft,
    bannerMessage: ProjectBannerMessage?,
    editorDraft: ProjectEditorDraft?,
    onNavigateBack: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenEditProject: () -> Unit,
    onDeleteProject: () -> Unit,
    onQuickAddTitleChange: (String) -> Unit,
    onQuickAddSizeSelected: (TaskSize) -> Unit,
    onQuickAddSubmit: () -> Unit,
    onToggleTaskCompletion: (String) -> Unit,
    onTogglePinToToday: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onEditorTitleChange: (String) -> Unit,
    onEditorColorSelected: (String) -> Unit,
    onEditorHasDeadlineChange: (Boolean) -> Unit,
    onEditorDeadlineDaysChange: (Int) -> Unit,
    onEditorSubmit: () -> Unit,
    onEditorDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii

    val sizeOptions = remember {
        listOf(
            SegmentedOption(
                value = TaskSize.S,
                label = "S",
                badge = "+${XpRankEngine.TASK_S_XP}",
            ),
            SegmentedOption(
                value = TaskSize.M,
                label = "M",
                badge = "+${XpRankEngine.TASK_M_XP}",
            ),
            SegmentedOption(
                value = TaskSize.L,
                label = "L",
                badge = "+${XpRankEngine.TASK_L_XP}",
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        if (projectCard == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.screenHorizontal, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ProjectDetailTopBar(
                    onBack = onNavigateBack,
                    onEdit = null,
                    onDelete = null,
                )
                BasicText(
                    text = "Project not found.",
                    style = typography.titleMedium.copy(color = colors.textSecondary),
                )
            }
            return@Box
        }

        val accentColor = SubjectColorPalette.resolve(projectCard.project.colorKey, colors)
        val progressFill = if (projectCard.isFullyCompleted) colors.semanticMastery else accentColor

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
        ) {
            item(key = "detail_top_bar") {
                ProjectDetailTopBar(
                    onBack = onNavigateBack,
                    onEdit = onOpenEditProject,
                    onDelete = onDeleteProject,
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                )
            }

            if (bannerMessage != null) {
                item(key = "detail_banner_${bannerMessage.id}") {
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        ProjectBannerCard(
                            banner = bannerMessage,
                            onDismiss = onDismissBanner,
                            modifier = Modifier
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(top = 14.dp),
                        )
                    }
                }
            }

            // Project Header Summary Card
            item(key = "project_header_card") {
                SoftElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 16.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(accentColor),
                                )
                                BasicText(
                                    text = projectCard.project.title,
                                    style = typography.displayMedium.copy(color = colors.textPrimary),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (projectCard.deadlineLabel != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                ProjectDeadlineChip(
                                    label = projectCard.deadlineLabel,
                                    tier = projectCard.deadlineTier,
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = "${projectCard.completedCount}/${projectCard.totalCount} tasks completed",
                                    style = typography.bodySmall.copy(
                                        color = colors.textSecondary,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                                BasicText(
                                    text = "${(projectCard.progressFraction * 100).toInt()}%",
                                    style = typography.titleMedium.copy(
                                        color = if (projectCard.isFullyCompleted) colors.semanticMastery else colors.textPrimary,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }

                            ThickProgressBar(
                                progress = projectCard.progressFraction,
                                fillColor = progressFill,
                                height = 12.dp,
                            )
                        }

                        if (projectCard.project.isCleared) {
                            val clearedShape = RoundedCornerShape(radii.pill)
                            Row(
                                modifier = Modifier
                                    .clip(clearedShape)
                                    .background(colors.semanticMastery.copy(alpha = 0.14f))
                                    .border(1.dp, colors.semanticMastery.copy(alpha = 0.6f), clearedShape)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ProjectCheckIcon(tint = colors.semanticMastery, size = 14.dp)
                                BasicText(
                                    text = "Project Clear Bonus Claimed (+${XpRankEngine.PROJECT_CLEAR_XP} XP)",
                                    style = typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.semanticMastery,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // Quick-Add Task Composer
            item(key = "quick_add_task_card") {
                SoftElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 18.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BasicText(
                            text = "QUICK-ADD TASK",
                            style = typography.sectionOverline.copy(color = colors.textSecondary),
                        )

                        SparkDarkTextField(
                            value = quickAddDraft.title,
                            onValueChange = onQuickAddTitleChange,
                            placeholder = "What's the next deliverable?",
                            onDone = {
                                if (quickAddDraft.canSubmit) onQuickAddSubmit()
                            },
                        )

                        SparkSegmentedPillSelector(
                            options = sizeOptions,
                            selected = quickAddDraft.size,
                            onSelected = onQuickAddSizeSelected,
                        )

                        PrimaryPillButton(
                            text = "Add Task",
                            onClick = onQuickAddSubmit,
                            enabled = quickAddDraft.canSubmit,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Task List Section Header
            item(key = "tasks_section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 24.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "TASKS (${projectCard.totalCount})",
                        style = typography.sectionOverline.copy(color = colors.textSecondary),
                    )
                    if (!projectCard.project.isCleared && projectCard.totalCount > 0) {
                        BasicText(
                            text = "Clear all for +${XpRankEngine.PROJECT_CLEAR_XP} XP",
                            style = typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.semanticXp,
                            ),
                        )
                    }
                }
            }

            if (projectCard.tasks.isEmpty()) {
                item(key = "tasks_empty_hint") {
                    SoftElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenHorizontal),
                    ) {
                        BasicText(
                            text = "Add your first task above and tag its effort (S / M / L) to start tracking progress.",
                            style = typography.bodyMedium.copy(color = colors.textSecondary),
                        )
                    }
                }
            } else {
                items(
                    items = projectCard.tasks,
                    key = { it.task.id },
                ) { taskItem ->
                    ProjectTaskRow(
                        item = taskItem,
                        onToggleComplete = { onToggleTaskCompletion(taskItem.task.id) },
                        onTogglePinToday = { onTogglePinToToday(taskItem.task.id) },
                        onDelete = { onDeleteTask(taskItem.task.id) },
                        modifier = Modifier
                            .padding(horizontal = spacing.screenHorizontal)
                            .padding(bottom = spacing.cardStackCompact),
                    )
                }
            }
        }

        if (editorDraft != null) {
            AddProjectSheet(
                draft = editorDraft,
                today = today,
                onTitleChange = onEditorTitleChange,
                onColorSelected = onEditorColorSelected,
                onHasDeadlineChange = onEditorHasDeadlineChange,
                onDeadlineDaysChange = onEditorDeadlineDaysChange,
                onSubmit = onEditorSubmit,
                onDelete = onDeleteProject,
                onDismiss = onEditorDismiss,
            )
        }
    }
}

@Composable
private fun ProjectDetailTopBar(
    onBack: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.borderSubtle, CircleShape)
                .clickable(role = Role.Button) {
                    feedback.performLightClick(view)
                    onBack()
                },
            contentAlignment = Alignment.Center,
        ) {
            ProjectBackArrowIcon(tint = colors.textPrimary, size = 20.dp)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onEdit != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.borderSubtle, CircleShape)
                        .clickable(role = Role.Button) {
                            feedback.performLightClick(view)
                            onEdit()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    ProjectEditIcon(tint = colors.textPrimary, size = 18.dp)
                }
            }
            if (onDelete != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.borderSubtle, CircleShape)
                        .clickable(role = Role.Button) {
                            feedback.performLightClick(view)
                            onDelete()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    ProjectTrashIcon(tint = colors.semanticDanger, size = 18.dp)
                }
            }
        }
    }
}

@Composable
private fun ProjectTaskRow(
    item: ProjectTaskUiState,
    onToggleComplete: () -> Unit,
    onTogglePinToday: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val isDone = item.task.isCompleted
    val checkBg by animateColorAsState(
        targetValue = if (isDone) colors.semanticMastery else colors.surfaceElevated,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "projectTaskCheckBg",
    )
    val checkBorder by animateColorAsState(
        targetValue = if (isDone) colors.semanticMastery else colors.borderTactile,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "projectTaskCheckBorder",
    )

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        variant = TactileCardVariant.Compact,
        onClick = onToggleComplete,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(checkBg)
                        .border(2.dp, checkBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isDone) {
                        ProjectCheckIcon(tint = colors.bgCanvas, size = 14.dp)
                    }
                }

                BasicText(
                    text = item.task.title,
                    style = typography.titleMedium.copy(
                        color = if (isDone) colors.textMuted else colors.textPrimary,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            feedback.performLightClick(view)
                            onDelete()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    ProjectTrashIcon(tint = colors.textMuted, size = 16.dp)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 38.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Effort Size & XP Badge
                val badgeShape = RoundedCornerShape(radii.badge)
                Row(
                    modifier = Modifier
                        .clip(badgeShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.borderSubtle, badgeShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BasicText(
                        text = item.task.size.name,
                        style = typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        ),
                    )
                    BasicText(
                        text = "+${item.xpValue} XP",
                        style = typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.semanticXp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }

                // One-tap "+ Today" / "In Today" Pin Toggle
                val pinShape = RoundedCornerShape(radii.pill)
                val pinBg = if (item.isPinnedToday) colors.surfaceFeatured else colors.surfaceElevated
                val pinBorder = if (item.isPinnedToday) colors.accentPrimary else colors.borderSubtle
                val pinTextColor = if (item.isPinnedToday) colors.accentPrimaryGlow else colors.textSecondary

                Row(
                    modifier = Modifier
                        .clip(pinShape)
                        .background(pinBg)
                        .border(
                            width = if (item.isPinnedToday) 1.5.dp else 1.dp,
                            color = pinBorder,
                            shape = pinShape,
                        )
                        .clickable(role = Role.Button) {
                            feedback.performLightClick(view)
                            onTogglePinToday()
                        }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (item.isPinnedToday) {
                        ProjectCheckIcon(tint = pinTextColor, size = 12.dp)
                    } else {
                        ProjectPlusIcon(tint = pinTextColor, size = 11.dp)
                    }
                    BasicText(
                        text = if (item.isPinnedToday) "In Today" else "Today",
                        style = typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = pinTextColor,
                        ),
                    )
                }
            }
        }
    }
}
