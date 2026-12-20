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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.TaskSize

/**
 * T3.3 Quick-add Today task bottom sheet:
 * Title input + one-tap S / M / L size pills (defaulting to S) + PrimaryPillButton.
 */
@Composable
fun QuickAddTaskSheet(
    state: QuickAddTaskState,
    onTitleChange: (String) -> Unit,
    onSizeSelected: (TaskSize) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = "TODAY'S LIST",
                            style = typography.sectionOverline.copy(color = colors.accentPrimary),
                        )
                        BasicText(
                            text = "Add Task",
                            style = typography.displayMedium.copy(color = colors.textPrimary),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseIcon(tint = colors.textSecondary, size = 16.dp)
                    }
                }

                // Title input
                SparkDarkTextField(
                    value = state.title,
                    onValueChange = onTitleChange,
                    placeholder = "What needs to get done today?",
                    onDone = {
                        if (state.canAdd) onSubmit()
                    },
                )

                // One-tap S / M / L size pills
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText(
                        text = "TASK SIZE",
                        style = typography.sectionOverline.copy(color = colors.textSecondary),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val sizeOptions = listOf(
                            Triple(TaskSize.S, "S", "+${XpRankEngine.TASK_S_XP} XP"),
                            Triple(TaskSize.M, "M", "+${XpRankEngine.TASK_M_XP} XP"),
                            Triple(TaskSize.L, "L", "+${XpRankEngine.TASK_L_XP} XP"),
                        )
                        sizeOptions.forEach { (size, label, xpHint) ->
                            val isSelected = state.size == size
                            val pillShape = RoundedCornerShape(radii.badge)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(pillShape)
                                    .background(
                                        if (isSelected) colors.surfaceFeatured else colors.surfaceElevated,
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isSelected) colors.accentPrimary else colors.borderSubtle,
                                        shape = pillShape,
                                    )
                                    .clickable(role = Role.RadioButton) {
                                        feedback.performLightClick(view)
                                        onSizeSelected(size)
                                    }
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                BasicText(
                                    text = label,
                                    style = typography.titleMedium.copy(
                                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                                    ),
                                )
                                BasicText(
                                    text = xpHint,
                                    style = typography.bodySmall.copy(
                                        color = if (isSelected) colors.semanticXp else colors.textMuted,
                                    ),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                PrimaryPillButton(
                    text = "Add to Today",
                    onClick = onSubmit,
                    enabled = state.canAdd,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * Reusable Midnight Ink text input built strictly on Compose Foundation [BasicTextField].
 */
@Composable
internal fun SparkDarkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val shape = RoundedCornerShape(SparkTheme.radii.compactCard)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceElevated)
            .border(width = 1.5.dp, color = colors.borderTactile, shape = shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (value.isEmpty()) {
            BasicText(
                text = placeholder,
                style = typography.bodyMedium.copy(color = colors.textMuted),
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = typography.titleMedium.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accentPrimary),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = { onDone?.invoke() },
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
