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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.core.designsystem.FontDisplay
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.DrumWheelPicker
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SegmentedOption
import com.spark.app.core.designsystem.components.SparkBottomSheet
import com.spark.app.core.designsystem.components.SparkDarkTextField
import com.spark.app.core.designsystem.components.SparkSegmentedPillSelector
import com.spark.app.core.designsystem.tabular
import com.spark.app.domain.model.TaskPriority
import java.util.Locale

private val MINUTE_STEPS = listOf(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55)

/**
 * Airy, craft-focused bottom sheet for adding a task:
 * 1. Generous title input ("What needs to get done?")
 * 2. Side-by-side Signal vs. Noise priority cards
 * 3. 3-option Date pill selector (Today | Tomorrow | Day After)
 * 4. Optional Time toggle (Anytime | Set time) with inline dual DrumWheelPicker
 * 5. Pinned full-width PrimaryPillButton("Add Task")
 */
@Composable
fun QuickAddTaskSheet(
    state: QuickAddTaskState,
    onTitleChange: (String) -> Unit,
    onPrioritySelected: (TaskPriority) -> Unit,
    onScheduleDaySelected: (TaskScheduleDay) -> Unit,
    onHasTimeChanged: (Boolean) -> Unit,
    onTimeChanged: (Int, Int) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    val dayOptions = remember {
        TaskScheduleDay.entries.map { day ->
            SegmentedOption(value = day, label = day.label)
        }
    }

    val timeToggleOptions = remember(state.hasScheduledTime, state.scheduledHour, state.scheduledMinute) {
        val activeTimeLabel = if (state.hasScheduledTime) {
            state.formattedScheduledTime ?: "Set time"
        } else {
            "Set time"
        }
        listOf(
            SegmentedOption(value = false, label = "Anytime"),
            SegmentedOption(value = true, label = activeTimeLabel),
        )
    }

    SparkBottomSheet(
        title = "New Task",
        onDismiss = onDismiss,
        bodySpacing = 18.dp,
        footer = {
            PrimaryPillButton(
                text = "Add Task",
                onClick = onSubmit,
                enabled = state.canAdd,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        // 1. Generous title input
        SparkDarkTextField(
            value = state.title,
            onValueChange = onTitleChange,
            placeholder = "What needs to get done?",
            onDone = {
                if (state.canAdd) onSubmit()
            },
        )

        // 2. Signal vs. Noise side-by-side priority cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PriorityChoiceCard(
                title = "Signal",
                subtitle = "Must finish today",
                isSelected = state.priority == TaskPriority.SIGNAL,
                accentColor = colors.accentPrimary,
                selectedContainerColor = colors.surfaceFeatured,
                onClick = { onPrioritySelected(TaskPriority.SIGNAL) },
                modifier = Modifier.weight(1f),
            )
            PriorityChoiceCard(
                title = "Noise",
                subtitle = "Can wait / secondary",
                isSelected = state.priority == TaskPriority.NOISE,
                accentColor = colors.textSecondary,
                selectedContainerColor = colors.surfaceElevated,
                onClick = { onPrioritySelected(TaskPriority.NOISE) },
                modifier = Modifier.weight(1f),
            )
        }

        // 3. Date selector: Today | Tomorrow | Day After
        SparkSegmentedPillSelector(
            options = dayOptions,
            selected = state.scheduleDay,
            onSelected = onScheduleDaySelected,
        )

        // 4. Optional Time toggle + sleek inline dual DrumWheelPicker
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SparkSegmentedPillSelector(
                options = timeToggleOptions,
                selected = state.hasScheduledTime,
                onSelected = onHasTimeChanged,
            )

            AnimatedVisibility(
                visible = state.hasScheduledTime,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                val pickerShape = RoundedCornerShape(SparkTheme.radii.compactCard)
                val selectedMinuteIndex = remember(state.scheduledMinute) {
                    MINUTE_STEPS.indices.minByOrNull { idx ->
                        kotlin.math.abs(MINUTE_STEPS[idx] - state.scheduledMinute)
                    } ?: 0
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(pickerShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.borderSubtle, pickerShape)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DrumWheelPicker(
                        range = 0..23,
                        selectedValue = state.scheduledHour,
                        onValueChange = { hour -> onTimeChanged(hour, state.scheduledMinute) },
                        itemHeight = 36.dp,
                        labelFormatter = { String.format(Locale.US, "%02d", it) },
                        modifier = Modifier.weight(1f),
                    )
                    BasicText(
                        text = ":",
                        style = typography.displayMedium.tabular().copy(
                            fontFamily = FontDisplay,
                            color = colors.accentPrimaryGlow,
                        ),
                    )
                    DrumWheelPicker(
                        items = MINUTE_STEPS,
                        selectedIndex = selectedMinuteIndex,
                        onSelectedIndexChange = { idx ->
                            val minute = MINUTE_STEPS.getOrElse(idx) { 0 }
                            onTimeChanged(state.scheduledHour, minute)
                        },
                        itemHeight = 36.dp,
                        itemLabel = { String.format(Locale.US, "%02d", it) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PriorityChoiceCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    accentColor: Color,
    selectedContainerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val feedback = SparkTheme.feedback
    val view = LocalView.current
    val shape = RoundedCornerShape(SparkTheme.radii.compactCard)

    val containerBg by animateColorAsState(
        targetValue = if (isSelected) selectedContainerColor else colors.surfaceTactile,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
        label = "priorityCardBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accentColor else colors.borderSubtle,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
        label = "priorityCardBorder",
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
                    .background(if (isSelected) accentColor else colors.textMuted.copy(alpha = 0.5f)),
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
