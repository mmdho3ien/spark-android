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
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SegmentedOption
import com.spark.app.core.designsystem.components.SparkBottomSheet
import com.spark.app.core.designsystem.components.SparkDarkTextField
import com.spark.app.core.designsystem.components.SparkMattePillSelector
import com.spark.app.core.designsystem.tabular
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.RoutineMode
import com.spark.app.domain.model.RoutineSlot

private val RoutineRowBorder = Color(0xFF222436)
private val StepperSurfaceBg = Color(0xFF171826)

/**
 * Knowunity-grade Daily Routine Manager & Quick-Composer bottom sheet.
 *
 * Uses a soft-red trash icon button with inline 2-tap `Trash` → `Confirm` confirmation directly on
 * each routine row (and editor footer) — zero nested `SparkConfirmSheet`, guaranteeing subsequent
 * sheet and tile taps remain 100% responsive after any deletion.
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

    var confirmingEditorDelete by remember(editor?.editingRoutineId) { mutableStateOf(false) }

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
        showCloseButton = false,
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
                    val deleteBg by animateColorAsState(
                        targetValue = if (confirmingEditorDelete) colors.semanticDanger else Color.Transparent,
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
                        label = "editorDeleteBg",
                    )
                    val deleteTextColor by animateColorAsState(
                        targetValue = if (confirmingEditorDelete) colors.textPrimary else colors.semanticDanger,
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
                        label = "editorDeleteText",
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(radii.pill))
                            .background(deleteBg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) {
                                feedback.performLightClick(view)
                                if (confirmingEditorDelete) {
                                    confirmingEditorDelete = false
                                    onDelete(deleteId)
                                } else {
                                    confirmingEditorDelete = true
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = if (confirmingEditorDelete) "Confirm Delete" else "Delete Routine",
                            style = typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = deleteTextColor,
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
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun RoutineManagerListBody(
    routines: List<Routine>,
    onStartEdit: (Routine) -> Unit,
    onDelete: (String) -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    var confirmingDeleteId by remember(routines) { mutableStateOf<String?>(null) }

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
                val isConfirming = confirmingDeleteId == routine.id
                val rowShape = RoundedCornerShape(radii.compactCard)
                val pillShape = RoundedCornerShape(radii.pill)
                val slotBadgeShape = RoundedCornerShape(11.dp)

                val deleteActionBg by animateColorAsState(
                    targetValue = if (isConfirming) {
                        colors.semanticDanger
                    } else {
                        colors.semanticDanger.copy(alpha = 0.12f)
                    },
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
                    label = "routineDeleteBg",
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(colors.bgCanvas)
                        .border(width = 1.5.dp, color = RoutineRowBorder, shape = rowShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                        ) {
                            feedback.performLightClick(view)
                            confirmingDeleteId = null
                            onStartEdit(routine)
                        }
                        .padding(start = 12.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Distinct slot icon: Sunrise (Morning), Sun (Day), Crescent Moon (Night)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(slotBadgeShape)
                            .background(StepperSurfaceBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        RoutineSlotIcon(
                            slot = routine.slot,
                            tint = colors.accentPrimaryGlow,
                            size = 18.dp,
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        BasicText(
                            text = routine.title,
                            style = typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary,
                            ),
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (!isConfirming) {
                        Spacer(modifier = Modifier.width(6.dp))
                        ChevronRightIcon(
                            tint = colors.textMuted,
                            size = 14.dp,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Soft-red trash icon button -> inline 2-tap Confirm pill (zero nested sheet)
                    if (isConfirming) {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(pillShape)
                                .background(deleteActionBg)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                ) {
                                    feedback.performLightClick(view)
                                    confirmingDeleteId = null
                                    onDelete(routine.id)
                                }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = "Confirm",
                                style = typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                ),
                                maxLines = 1,
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(deleteActionBg)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                ) {
                                    feedback.performLightClick(view)
                                    confirmingDeleteId = routine.id
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            TrashIcon(
                                tint = colors.semanticDanger.copy(alpha = 0.88f),
                                size = 16.dp,
                            )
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

    // 1. Rounded dark title input
    SparkDarkTextField(
        value = editor.title,
        onValueChange = onTitleChange,
        placeholder = "Routine name (e.g. Drink water)",
        containerColor = StepperSurfaceBg,
        unfocusedBorderColor = colors.borderTactile,
        onDone = { if (editor.canSave) onSave() },
    )

    // 2. Matte 3-pill Morning / Day / Night selector (active = Lavender tint + border)
    SparkMattePillSelector(
        options = slotOptions,
        selected = editor.slot,
        onSelected = onSlotSelected,
    )

    // 3. Matte 2-card Check / Counter mode selector (active = Lavender tint + border)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MatteChoiceCard(
            title = "Check",
            subtitle = "Once per day",
            isSelected = editor.mode == RoutineMode.CHECK,
            onClick = { onModeSelected(RoutineMode.CHECK) },
            modifier = Modifier.weight(1f),
        )
        MatteChoiceCard(
            title = "Counter",
            subtitle = "Track daily reps",
            isSelected = editor.mode == RoutineMode.COUNTER,
            onClick = { onModeSelected(RoutineMode.COUNTER) },
            modifier = Modifier.weight(1f),
        )
    }

    // 4. Target Count stepper (animated when Counter mode is selected)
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
                .background(StepperSurfaceBg)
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
                        color = colors.textPrimary,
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

internal fun RoutineSlot.displayLabel(): String = when (this) {
    RoutineSlot.MORNING -> "Morning"
    RoutineSlot.DAY -> "Day"
    RoutineSlot.NIGHT -> "Night"
}
