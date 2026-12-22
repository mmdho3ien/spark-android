package com.spark.app.feature.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.core.designsystem.FontDisplay
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SegmentedOption
import com.spark.app.core.designsystem.components.SparkBottomSheet
import com.spark.app.core.designsystem.components.SparkConfirmSheet
import com.spark.app.core.designsystem.components.SparkDarkTextField
import com.spark.app.core.designsystem.components.SparkSegmentedPillSelector
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.core.designsystem.tabular
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.RoutineMode
import com.spark.app.domain.model.RoutineSlot

/**
 * Daily Routine Manager & Quick-Composer bottom sheet.
 * Matches the airy sheet craft of [QuickAddTaskSheet]: spacious title input, crisp 3-pill
 * Morning / Day / Night selector, 2-card Check / Counter mode selector, neat target stepper,
 * and pinned tactile [PrimaryPillButton].
 */
@Composable
fun RoutineManagerSheet(
    routines: List<Routine>,
    editor: RoutineEditorState?,
    onStartNew: () -> Unit,
    onStartEdit: (Routine) -> Unit,
    onCancelEditor: () -> Unit,
    onTitleChange: (String) -> Unit,
    onSlotSelected: (RoutineSlot) -> Unit,
    onModeSelected: (RoutineMode) -> Unit,
    onTargetCountChange: (Int) -> Unit,
    onSave: () -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    var pendingDeleteRoutine by remember { mutableStateOf<Pair<String, String>?>(null) }

    val sheetTitle = when {
        editor == null -> "Routines"
        editor.isEditing -> "Edit Routine"
        else -> "New Routine"
    }

    SparkBottomSheet(
        title = sheetTitle,
        onDismiss = onDismiss,
        onCloseClick = {
            if (editor != null) onCancelEditor() else onDismiss()
        },
        bodySpacing = 18.dp,
        footer = {
            if (editor != null) {
                PrimaryPillButton(
                    text = if (editor.isEditing) "Save Changes" else "Create Routine",
                    onClick = onSave,
                    enabled = editor.canSave,
                    modifier = Modifier.fillMaxWidth(),
                )
                val deleteId = editor.editingRoutineId
                if (deleteId != null) {
                    val routineName = editor.existingRoutine?.title ?: editor.title.trim().ifEmpty { "this routine" }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(radii.pill))
                            .clickable(role = Role.Button) {
                                feedback.performLightClick(view)
                                pendingDeleteRoutine = deleteId to routineName
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "Delete Routine",
                            style = typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.semanticDanger,
                            ),
                        )
                    }
                }
            } else {
                PrimaryPillButton(
                    text = "New Routine",
                    onClick = onStartNew,
                    leadingIcon = { PlusIcon(tint = colors.ctaPrimaryText, size = 18.dp) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) {
        if (editor != null) {
            RoutineEditorFormBody(
                editor = editor,
                onTitleChange = onTitleChange,
                onSlotSelected = onSlotSelected,
                onModeSelected = onModeSelected,
                onTargetCountChange = onTargetCountChange,
                onSave = onSave,
            )
        } else {
            RoutineManagerListBody(
                routines = routines,
                onStartEdit = onStartEdit,
                onRequestDelete = { routine ->
                    pendingDeleteRoutine = routine.id to routine.title
                },
            )
        }
    }

    pendingDeleteRoutine?.let { (routineId, routineTitle) ->
        SparkConfirmSheet(
            title = "Delete Routine?",
            message = "\"$routineTitle\" and its daily streak will be removed.",
            confirmLabel = "Delete Routine",
            onConfirm = {
                pendingDeleteRoutine = null
                onDelete(routineId)
            },
            onDismiss = { pendingDeleteRoutine = null },
        )
    }
}

@Composable
private fun RoutineManagerListBody(
    routines: List<Routine>,
    onStartEdit: (Routine) -> Unit,
    onRequestDelete: (Routine) -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    if (routines.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = "No daily routines yet.",
                style = typography.bodyMedium.copy(
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                ),
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            routines.forEach { routine ->
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = TactileCardVariant.Compact,
                    onClick = { onStartEdit(routine) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            BasicText(
                                text = routine.title,
                                style = typography.titleMedium.copy(color = colors.textPrimary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val slotLabel = routine.slot.displayLabel()
                            val modeLabel = when (routine.mode) {
                                RoutineMode.CHECK -> "Check"
                                RoutineMode.COUNTER -> "Counter (${routine.targetCount}/day)"
                            }
                            BasicText(
                                text = "$slotLabel · $modeLabel",
                                style = typography.bodySmall.tabular().copy(color = colors.textSecondary),
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated)
                                .clickable(role = Role.Button) {
                                    feedback.performLightClick(view)
                                    onRequestDelete(routine)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            TrashIcon(tint = colors.semanticDanger, size = 16.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineEditorFormBody(
    editor: RoutineEditorState,
    onTitleChange: (String) -> Unit,
    onSlotSelected: (RoutineSlot) -> Unit,
    onModeSelected: (RoutineMode) -> Unit,
    onTargetCountChange: (Int) -> Unit,
    onSave: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val slotOptions = remember {
        RoutineSlot.entries.map { slot ->
            SegmentedOption(value = slot, label = slot.displayLabel())
        }
    }

    // 1. Spacious title input
    SparkDarkTextField(
        value = editor.title,
        onValueChange = onTitleChange,
        placeholder = "Routine name (e.g. Drink water)",
        onDone = { if (editor.canSave) onSave() },
    )

    // 2. Crisp 3-pill Morning / Day / Night selector
    SparkSegmentedPillSelector(
        options = slotOptions,
        selected = editor.slot,
        onSelected = onSlotSelected,
    )

    // 3. Clean 2-card Check / Counter mode selector
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RoutineModeChoiceCard(
            title = "Check",
            subtitle = "Once per day",
            isSelected = editor.mode == RoutineMode.CHECK,
            onClick = { onModeSelected(RoutineMode.CHECK) },
            modifier = Modifier.weight(1f),
        )
        RoutineModeChoiceCard(
            title = "Counter",
            subtitle = "Track daily reps",
            isSelected = editor.mode == RoutineMode.COUNTER,
            onClick = { onModeSelected(RoutineMode.COUNTER) },
            modifier = Modifier.weight(1f),
        )
    }

    // 4. Neat Target Count stepper (animated when Counter mode is selected)
    AnimatedVisibility(
        visible = editor.mode == RoutineMode.COUNTER,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        val stepperShape = RoundedCornerShape(SparkTheme.radii.compactCard)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(stepperShape)
                .background(colors.surfaceElevated)
                .border(width = 1.dp, color = colors.borderSubtle, shape = stepperShape)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "Daily target",
                style = typography.bodyMedium.copy(color = colors.textPrimary),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val canDecrement = editor.targetCount > TodayViewModel.MIN_COUNTER_TARGET
                val canIncrement = editor.targetCount < TodayViewModel.MAX_COUNTER_TARGET
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.trackBg)
                        .clickable(enabled = canDecrement, role = Role.Button) {
                            feedback.performWheelTick(view)
                            onTargetCountChange(editor.targetCount - 1)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "−",
                        style = typography.titleMedium.copy(
                            color = if (canDecrement) colors.textPrimary else colors.textMuted,
                        ),
                    )
                }
                BasicText(
                    text = "${editor.targetCount}",
                    style = typography.displayMedium.tabular().copy(
                        color = colors.accentPrimaryGlow,
                    ),
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.trackBg)
                        .clickable(enabled = canIncrement, role = Role.Button) {
                            feedback.performWheelTick(view)
                            onTargetCountChange(editor.targetCount + 1)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "+",
                        style = typography.titleMedium.copy(
                            color = if (canIncrement) colors.textPrimary else colors.textMuted,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutineModeChoiceCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val feedback = SparkTheme.feedback
    val view = LocalView.current
    val shape = RoundedCornerShape(SparkTheme.radii.compactCard)

    val containerBg by animateColorAsState(
        targetValue = if (isSelected) colors.surfaceFeatured else colors.surfaceTactile,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
        label = "routineModeCardBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.accentPrimary else colors.borderSubtle,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
        label = "routineModeCardBorder",
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(containerBg)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = shape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
            ) {
                feedback.performLightClick(view)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.accentPrimary else colors.textMuted.copy(alpha = 0.5f)),
            )
            BasicText(
                text = title,
                style = typography.titleMedium.copy(
                    fontFamily = FontDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = if (isSelected) colors.textPrimary else colors.textSecondary,
                ),
                maxLines = 1,
            )
        }
        BasicText(
            text = subtitle,
            style = typography.bodySmall.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = if (isSelected) colors.textSecondary else colors.textMuted,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun RoutineSlot.displayLabel(): String = when (this) {
    RoutineSlot.MORNING -> "Morning"
    RoutineSlot.DAY -> "Day"
    RoutineSlot.NIGHT -> "Night"
}
