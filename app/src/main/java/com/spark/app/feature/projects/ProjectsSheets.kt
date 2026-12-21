package com.spark.app.feature.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.core.designsystem.components.InvertedToggleSwitch
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SegmentedOption
import com.spark.app.core.designsystem.components.SparkBottomSheet
import com.spark.app.core.designsystem.components.SparkDarkTextField
import com.spark.app.core.designsystem.components.SparkSegmentedPillSelector
import com.spark.app.core.designsystem.tabular
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.TaskSize
import java.time.LocalDate

/**
 * Quick-Add Project Task bottom sheet built on [SparkBottomSheet]:
 * Spacious text input + one-tap S (+15 XP) / M (+40 XP) / L (+90 XP) effort selector + CTA.
 */
@Composable
fun QuickAddProjectTaskSheet(
    draft: QuickAddProjectTaskDraft,
    onTitleChange: (String) -> Unit,
    onSizeSelected: (TaskSize) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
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

    SparkBottomSheet(
        title = "New Project Task",
        onDismiss = onDismiss,
        bodySpacing = 20.dp,
        footer = {
            PrimaryPillButton(
                text = "Add Task",
                onClick = onSubmit,
                enabled = draft.canSubmit,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        SparkDarkTextField(
            value = draft.title,
            onValueChange = onTitleChange,
            placeholder = "What's the next deliverable?",
            onDone = {
                if (draft.canSubmit) onSubmit()
            },
        )

        SparkSegmentedPillSelector(
            options = sizeOptions,
            selected = draft.size,
            onSelected = onSizeSelected,
        )
    }
}

/**
 * T5.1 — Add / Edit Project sheet built on the in-window [SparkBottomSheet]
 * with [SparkDarkTextField], 6-color [SubjectColorPalette] swatches, and optional
 * deadline toggle + quick-offset date stepper.
 */
@Composable
fun AddProjectSheet(
    draft: ProjectEditorDraft,
    today: LocalDate,
    onTitleChange: (String) -> Unit,
    onColorSelected: (String) -> Unit,
    onHasDeadlineChange: (Boolean) -> Unit,
    onDeadlineDaysChange: (Int) -> Unit,
    onSubmit: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    SparkBottomSheet(
        title = if (draft.isEditing) "Edit Project" else "New Project",
        onDismiss = onDismiss,
        bodySpacing = 18.dp,
        footer = {
            PrimaryPillButton(
                text = if (draft.isEditing) "Save Changes" else "Create Project",
                onClick = onSubmit,
                enabled = draft.canSubmit,
                modifier = Modifier.fillMaxWidth(),
            )
            if (draft.isEditing && onDelete != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(radii.pill))
                        .clickable(role = Role.Button) {
                            feedback.performLightClick(view)
                            onDelete()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "Delete Project",
                        style = typography.bodyMedium.copy(
                            color = colors.semanticDanger,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        },
    ) {
        SparkDarkTextField(
            value = draft.title,
            onValueChange = onTitleChange,
            placeholder = "e.g. Portfolio Site, YouTube Series",
            onDone = { if (draft.canSubmit) onSubmit() },
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BasicText(
                text = "PROJECT COLOR",
                style = typography.sectionOverline.copy(color = colors.textSecondary),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SubjectColorPalette.options.forEach { option ->
                    val swatchColor = SubjectColorPalette.resolve(option.key, colors)
                    val isSelected = draft.colorKey.equals(option.key, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(swatchColor.copy(alpha = if (isSelected) 1f else 0.72f))
                            .border(
                                width = if (isSelected) 3.dp else 1.5.dp,
                                color = if (isSelected) colors.textPrimary else colors.borderSubtle,
                                shape = CircleShape,
                            )
                            .clickable(role = Role.RadioButton) {
                                feedback.performLightClick(view)
                                onColorSelected(option.key)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            ProjectCheckIcon(tint = colors.bgCanvas, size = 18.dp)
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BasicText(
                        text = "DEADLINE",
                        style = typography.sectionOverline.copy(color = colors.textSecondary),
                    )
                    if (!draft.hasDeadline) {
                        BasicText(
                            text = "Optional target date",
                            style = typography.bodySmall.copy(
                                color = colors.textMuted,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                }
                InvertedToggleSwitch(
                    checked = draft.hasDeadline,
                    onCheckedChange = onHasDeadlineChange,
                )
            }

            if (draft.hasDeadline) {
                ProjectDeadlineStepper(
                    daysFromToday = draft.deadlineDaysFromToday,
                    today = today,
                    onDaysChange = onDeadlineDaysChange,
                )
            }
        }
    }
}

@Composable
private fun ProjectDeadlineStepper(
    daysFromToday: Int,
    today: LocalDate,
    onDaysChange: (Int) -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val quickOffsets = listOf(3, 7, 14, 30)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickOffsets.forEach { offset ->
                val isSelected = daysFromToday == offset
                val chipShape = RoundedCornerShape(radii.pill)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(chipShape)
                        .background(if (isSelected) colors.surfaceFeatured else colors.surfaceElevated)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) colors.accentPrimary else colors.borderSubtle,
                            shape = chipShape,
                        )
                        .clickable(role = Role.RadioButton) {
                            feedback.performLightClick(view)
                            onDaysChange(offset)
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "+${offset}d",
                        style = typography.bodySmall.tabular().copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) colors.accentPrimaryGlow else colors.textSecondary,
                        ),
                    )
                }
            }
        }

        val stepperShape = RoundedCornerShape(radii.compactCard)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(stepperShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.borderSubtle, stepperShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DeadlineStepButton(
                label = "−",
                enabled = daysFromToday > 0,
                onClick = { onDaysChange((daysFromToday - 1).coerceAtLeast(0)) },
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val targetDate = today.plusDays(daysFromToday.toLong())
                BasicText(
                    text = formatShortProjectDate(targetDate),
                    style = typography.titleMedium.tabular().copy(
                        color = colors.textPrimary,
                    ),
                )
                val caption = when {
                    daysFromToday < 0 -> "${-daysFromToday}d overdue"
                    daysFromToday == 0 -> "Today"
                    daysFromToday == 1 -> "Tomorrow"
                    else -> "in $daysFromToday days"
                }
                BasicText(
                    text = caption,
                    style = typography.bodySmall.tabular().copy(
                        fontSize = 12.sp,
                        color = if (daysFromToday < 0) colors.semanticDanger else colors.textSecondary,
                    ),
                )
            }
            DeadlineStepButton(
                label = "+",
                enabled = daysFromToday < ProjectsViewModel.MAX_DEADLINE_OFFSET_DAYS,
                onClick = {
                    onDaysChange((daysFromToday + 1).coerceAtMost(ProjectsViewModel.MAX_DEADLINE_OFFSET_DAYS))
                },
            )
        }
    }
}

@Composable
private fun DeadlineStepButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (enabled) colors.trackBg else colors.surfaceTactile)
            .border(1.dp, colors.borderSubtle, CircleShape)
            .clickable(enabled = enabled, role = Role.Button) {
                feedback.performLightClick(view)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = label,
            style = typography.titleMedium.copy(
                color = if (enabled) colors.textPrimary else colors.textMuted,
            ),
        )
    }
}
