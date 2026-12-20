package com.spark.app.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.RoutineMode
import com.spark.app.domain.model.RoutineSlot

/**
 * T3.1 Daily Routine CRUD & Manager bottom sheet.
 * Allows creating, editing, and deleting everyday routines synced to Firestore.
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
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgCanvas.copy(alpha = 0.78f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .clip(sheetShape)
                    .background(colors.surfaceTactile)
                    .border(width = 1.5.dp, color = colors.borderTactile, shape = sheetShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.screenHorizontal, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(radii.pill))
                        .background(colors.borderTactile),
                )

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = "EVERYDAY HABITS",
                            style = typography.sectionOverline.copy(color = colors.accentPrimary),
                        )
                        BasicText(
                            text = when {
                                editor == null -> "Routine Manager"
                                editor.isEditing -> "Edit Routine"
                                else -> "New Routine"
                            },
                            style = typography.displayMedium.copy(color = colors.textPrimary),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .clickable(role = Role.Button) {
                                if (editor != null) onCancelEditor() else onDismiss()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseIcon(tint = colors.textSecondary, size = 16.dp)
                    }
                }

                if (editor != null) {
                    RoutineEditorForm(
                        editor = editor,
                        onTitleChange = onTitleChange,
                        onSlotSelected = onSlotSelected,
                        onModeSelected = onModeSelected,
                        onTargetCountChange = onTargetCountChange,
                        onSave = onSave,
                        onDelete = editor.editingRoutineId?.let { id -> { onDelete(id) } },
                    )
                } else {
                    RoutineManagerList(
                        routines = routines,
                        onStartNew = onStartNew,
                        onStartEdit = onStartEdit,
                        onDelete = onDelete,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutineManagerList(
    routines: List<Routine>,
    onStartNew: () -> Unit,
    onStartEdit: (Routine) -> Unit,
    onDelete: (String) -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (routines.isEmpty()) {
            SoftElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText(
                        text = "No daily routines yet",
                        style = typography.titleMedium.copy(color = colors.textPrimary),
                    )
                    BasicText(
                        text = "Add Morning, Day, or Night habits to build independent mini-streaks.",
                        style = typography.bodySmall.copy(color = colors.textSecondary),
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                )
                                val slotLabel = routine.slot.displayLabel()
                                val modeLabel = when (routine.mode) {
                                    RoutineMode.CHECK -> "Check"
                                    RoutineMode.COUNTER -> "Counter (${routine.targetCount}/day)"
                                }
                                BasicText(
                                    text = "$slotLabel  •  $modeLabel",
                                    style = typography.bodySmall.copy(color = colors.textSecondary),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceElevated)
                                    .clickable(role = Role.Button) { onStartEdit(routine) },
                                contentAlignment = Alignment.Center,
                            ) {
                                EditPencilIcon(tint = colors.textSecondary, size = 15.dp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceElevated)
                                    .clickable(role = Role.Button) { onDelete(routine.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                TrashIcon(tint = colors.semanticDanger, size = 15.dp)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        PrimaryPillButton(
            text = "New Routine",
            onClick = onStartNew,
            leadingIcon = { PlusIcon(tint = colors.ctaPrimaryText, size = 18.dp) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun RoutineEditorForm(
    editor: RoutineEditorState,
    onTitleChange: (String) -> Unit,
    onSlotSelected: (RoutineSlot) -> Unit,
    onModeSelected: (RoutineMode) -> Unit,
    onTargetCountChange: (Int) -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Title
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BasicText(
                text = "ROUTINE TITLE",
                style = typography.sectionOverline.copy(color = colors.textSecondary),
            )
            SparkDarkTextField(
                value = editor.title,
                onValueChange = onTitleChange,
                placeholder = "e.g., Brush teeth, Drink water, Stretch",
                onDone = { if (editor.canSave) onSave() },
            )
        }

        // Time Slot selector (Morning / Day / Night)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(
                text = "TIME SLOT",
                style = typography.sectionOverline.copy(color = colors.textSecondary),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RoutineSlot.entries.forEach { slot ->
                    val selected = editor.slot == slot
                    val pillShape = RoundedCornerShape(radii.pill)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(pillShape)
                            .background(if (selected) colors.surfaceFeatured else colors.surfaceElevated)
                            .border(
                                width = 1.5.dp,
                                color = if (selected) colors.accentPrimary else colors.borderSubtle,
                                shape = pillShape,
                            )
                            .clickable(role = Role.RadioButton) {
                                feedback.performLightClick(view)
                                onSlotSelected(slot)
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = slot.displayLabel(),
                            style = typography.bodyMedium.copy(
                                color = if (selected) colors.textPrimary else colors.textSecondary,
                            ),
                        )
                    }
                }
            }
        }

        // Mode selector (Check vs Counter)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(
                text = "TRACKING MODE",
                style = typography.sectionOverline.copy(color = colors.textSecondary),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val modes = listOf(
                    Triple(RoutineMode.CHECK, "Check", "Done once/day"),
                    Triple(RoutineMode.COUNTER, "Counter", "Tap to count up"),
                )
                modes.forEach { (mode, title, subtitle) ->
                    val selected = editor.mode == mode
                    val shape = RoundedCornerShape(radii.compactCard)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(if (selected) colors.surfaceFeatured else colors.surfaceElevated)
                            .border(
                                width = 1.5.dp,
                                color = if (selected) colors.accentPrimary else colors.borderSubtle,
                                shape = shape,
                            )
                            .clickable(role = Role.RadioButton) {
                                feedback.performLightClick(view)
                                onModeSelected(mode)
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        BasicText(
                            text = title,
                            style = typography.titleMedium.copy(
                                color = if (selected) colors.textPrimary else colors.textSecondary,
                            ),
                        )
                        BasicText(
                            text = subtitle,
                            style = typography.bodySmall.copy(
                                color = if (selected) colors.accentPrimaryGlow else colors.textMuted,
                            ),
                        )
                    }
                }
            }
        }

        // Target Count stepper (only when Counter mode is selected)
        if (editor.mode == RoutineMode.COUNTER) {
            SoftElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = "Daily target",
                            style = typography.titleMedium.copy(color = colors.textPrimary),
                        )
                        BasicText(
                            text = "Taps required to complete today",
                            style = typography.bodySmall.copy(color = colors.textSecondary),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                            style = typography.displayMedium.copy(color = colors.accentPrimaryGlow),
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

        Spacer(modifier = Modifier.height(2.dp))

        PrimaryPillButton(
            text = if (editor.isEditing) "Save Changes" else "Create Routine",
            onClick = onSave,
            enabled = editor.canSave,
            modifier = Modifier.fillMaxWidth(),
        )

        if (onDelete != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(radii.pill))
                    .clickable(role = Role.Button, onClick = onDelete)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "Delete Routine",
                    style = typography.bodyMedium.copy(color = colors.semanticDanger),
                )
            }
        }
    }
}

internal fun RoutineSlot.displayLabel(): String = when (this) {
    RoutineSlot.MORNING -> "Morning"
    RoutineSlot.DAY -> "Day"
    RoutineSlot.NIGHT -> "Night"
}
