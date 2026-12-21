package com.spark.app.feature.projects

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.ThickProgressBar

/**
 * T5.1 — Work & Projects Hub screen:
 * Active projects in [TactileCard]s with color accents, optional deadline chips, [ThickProgressBar],
 * task counts (`X/Y tasks`), visually separated Completed (100% cleared) section,
 * minimal empty state, and in-window [AddProjectSheet].
 */
@Composable
fun ProjectsScreen(
    onOpenProjectDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProjectsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ProjectsContent(
        uiState = uiState,
        onOpenProjectDetail = onOpenProjectDetail,
        onOpenCreateProject = viewModel::openCreateProjectSheet,
        onToggleCompletedSection = viewModel::toggleCompletedSection,
        onDismissBanner = viewModel::dismissBanner,
        onEditorTitleChange = viewModel::updateProjectEditorTitle,
        onEditorColorSelected = viewModel::updateProjectEditorColor,
        onEditorHasDeadlineChange = viewModel::updateProjectEditorHasDeadline,
        onEditorDeadlineDaysChange = viewModel::updateProjectEditorDeadlineDays,
        onEditorSubmit = viewModel::submitProjectEditor,
        onEditorDelete = { projectId -> viewModel.deleteProject(projectId) },
        onEditorDismiss = viewModel::dismissProjectEditorSheet,
        modifier = modifier,
    )
}

@Composable
private fun ProjectsContent(
    uiState: ProjectsUiState,
    onOpenProjectDetail: (String) -> Unit,
    onOpenCreateProject: () -> Unit,
    onToggleCompletedSection: () -> Unit,
    onDismissBanner: () -> Unit,
    onEditorTitleChange: (String) -> Unit,
    onEditorColorSelected: (String) -> Unit,
    onEditorHasDeadlineChange: (Boolean) -> Unit,
    onEditorDeadlineDaysChange: (Int) -> Unit,
    onEditorSubmit: () -> Unit,
    onEditorDelete: (String) -> Unit,
    onEditorDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val isEmpty = !uiState.isLoading &&
        uiState.activeProjects.isEmpty() &&
        uiState.completedProjects.isEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        ) {
            // Header: clean "Projects" title + "+ New" action pill
            item(key = "projects_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "Projects",
                        style = typography.displayLarge.copy(color = colors.textPrimary),
                    )

                    val pillShape = RoundedCornerShape(radii.pill)
                    Row(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(colors.surfaceElevated)
                            .border(1.5.dp, colors.borderTactile, pillShape)
                            .clickable(role = Role.Button) {
                                feedback.performLightClick(view)
                                onOpenCreateProject()
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ProjectPlusIcon(tint = colors.accentPrimaryGlow, size = 14.dp)
                        BasicText(
                            text = "New",
                            style = typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            ),
                        )
                    }
                }
            }

            if (uiState.bannerMessage != null) {
                item(key = "projects_banner_${uiState.bannerMessage.id}") {
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        ProjectBannerCard(
                            banner = uiState.bannerMessage,
                            onDismiss = onDismissBanner,
                            modifier = Modifier
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(top = 16.dp),
                        )
                    }
                }
            }

            if (isEmpty) {
                item(key = "projects_empty_state") {
                    SoftElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenHorizontal)
                            .padding(top = 24.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                BasicText(
                                    text = "No projects yet",
                                    style = typography.displayMedium.copy(color = colors.textPrimary),
                                )
                                BasicText(
                                    text = "Break work into S, M, and L tasks, pin priorities to Today, and earn +150 XP when a project clears.",
                                    style = typography.bodyMedium.copy(color = colors.textSecondary),
                                )
                            }
                            PrimaryPillButton(
                                text = "+ New Project",
                                onClick = onOpenCreateProject,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else {
                // Active Projects Section
                if (uiState.activeProjects.isNotEmpty()) {
                    item(key = "active_section_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(top = 22.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                text = "ACTIVE (${uiState.activeProjects.size})",
                                style = typography.sectionOverline.copy(color = colors.textSecondary),
                            )
                        }
                    }

                    items(
                        items = uiState.activeProjects,
                        key = { "active_${it.project.id}" },
                    ) { card ->
                        ProjectSummaryCard(
                            card = card,
                            onClick = { onOpenProjectDetail(card.project.id) },
                            modifier = Modifier
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(bottom = spacing.cardStackStandard),
                        )
                    }
                }

                // Completed (100% cleared) Projects Section
                if (uiState.completedProjects.isNotEmpty()) {
                    item(key = "completed_section_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(top = 14.dp, bottom = 10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) {
                                    feedback.performLightClick(view)
                                    onToggleCompletedSection()
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BasicText(
                                    text = "COMPLETED (${uiState.completedProjects.size})",
                                    style = typography.sectionOverline.copy(color = colors.semanticMastery),
                                )
                            }
                            ProjectChevronIcon(
                                tint = colors.textSecondary,
                                expanded = uiState.completedSectionExpanded,
                                size = 16.dp,
                            )
                        }
                    }

                    if (uiState.completedSectionExpanded) {
                        items(
                            items = uiState.completedProjects,
                            key = { "completed_${it.project.id}" },
                        ) { card ->
                            ProjectSummaryCard(
                                card = card,
                                onClick = { onOpenProjectDetail(card.project.id) },
                                modifier = Modifier
                                    .padding(horizontal = spacing.screenHorizontal)
                                    .padding(bottom = spacing.cardStackStandard),
                            )
                        }
                    }
                }
            }
        }

        val editorDraft = uiState.projectEditorDraft
        if (editorDraft != null) {
            AddProjectSheet(
                draft = editorDraft,
                today = uiState.today,
                onTitleChange = onEditorTitleChange,
                onColorSelected = onEditorColorSelected,
                onHasDeadlineChange = onEditorHasDeadlineChange,
                onDeadlineDaysChange = onEditorDeadlineDaysChange,
                onSubmit = onEditorSubmit,
                onDelete = editorDraft.editingProjectId?.let { id -> { onEditorDelete(id) } },
                onDismiss = onEditorDismiss,
            )
        }
    }
}

@Composable
private fun ProjectSummaryCard(
    card: ProjectCardUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val accentColor = SubjectColorPalette.resolve(card.project.colorKey, colors)
    val progressFill = if (card.isFullyCompleted) colors.semanticMastery else accentColor

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                    BasicText(
                        text = card.project.title,
                        style = typography.titleMedium.copy(
                            color = if (card.isFullyCompleted) colors.textSecondary else colors.textPrimary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                when {
                    card.isFullyCompleted -> {
                        val badgeShape = RoundedCornerShape(radii.pill)
                        Row(
                            modifier = Modifier
                                .clip(badgeShape)
                                .background(colors.semanticMastery.copy(alpha = 0.14f))
                                .border(1.dp, colors.semanticMastery.copy(alpha = 0.6f), badgeShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ProjectCheckIcon(tint = colors.semanticMastery, size = 12.dp)
                            BasicText(
                                text = "Cleared",
                                style = typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.semanticMastery,
                                ),
                            )
                        }
                    }
                    card.deadlineLabel != null -> {
                        ProjectDeadlineChip(
                            label = card.deadlineLabel,
                            tier = card.deadlineTier,
                        )
                    }
                }
            }

            ThickProgressBar(
                progress = card.progressFraction,
                fillColor = progressFill,
                height = 10.dp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val taskCountLabel = if (card.totalCount == 0) {
                    "No tasks yet"
                } else {
                    "${card.completedCount}/${card.totalCount} tasks"
                }
                BasicText(
                    text = taskCountLabel,
                    style = typography.bodySmall.copy(
                        color = colors.textSecondary,
                        fontFeatureSettings = "tnum",
                    ),
                )
                BasicText(
                    text = "${(card.progressFraction * 100).toInt()}%",
                    style = typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (card.isFullyCompleted) colors.semanticMastery else colors.textPrimary,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
        }
    }
}

@Composable
internal fun ProjectDeadlineChip(
    label: String,
    tier: ProjectDeadlineTier,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii

    val isUrgent = tier == ProjectDeadlineTier.OVERDUE || tier == ProjectDeadlineTier.DUE_SOON
    val contentColor = if (isUrgent) colors.semanticDanger else colors.textSecondary
    val bgColor = if (isUrgent) colors.semanticDanger.copy(alpha = 0.14f) else colors.surfaceElevated
    val borderColor = if (isUrgent) colors.semanticDanger.copy(alpha = 0.55f) else colors.borderSubtle
    val shape = RoundedCornerShape(radii.pill)

    Row(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        ProjectCalendarIcon(tint = contentColor, size = 12.dp)
        BasicText(
            text = label,
            style = typography.bodySmall.copy(
                fontSize = 12.sp,
                fontWeight = if (isUrgent) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
    }
}

@Composable
internal fun ProjectBannerCard(
    banner: ProjectBannerMessage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val shape = RoundedCornerShape(radii.compactCard)
    val bgColor = if (banner.isClearBonus) colors.surfaceFeatured else colors.surfaceElevated
    val borderColor = if (banner.isClearBonus) colors.accentPrimary else colors.borderTactile

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(1.5.dp, borderColor, shape)
            .clickable(role = Role.Button) {
                feedback.performLightClick(view)
                onDismiss()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (banner.isClearBonus) {
            ProjectSparkleIcon(tint = colors.accentPrimaryGlow, size = 22.dp)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText(
                text = banner.title,
                style = typography.titleMedium.copy(
                    color = if (banner.isClearBonus) colors.semanticXp else colors.textPrimary,
                ),
            )
            BasicText(
                text = banner.subtitle,
                style = typography.bodySmall.copy(color = colors.textSecondary),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BasicText(
            text = "Dismiss",
            style = typography.bodySmall.copy(
                color = colors.textMuted,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}
