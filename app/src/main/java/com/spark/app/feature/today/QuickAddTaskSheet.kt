package com.spark.app.feature.today

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SegmentedOption
import com.spark.app.core.designsystem.components.SparkBottomSheet
import com.spark.app.core.designsystem.components.SparkDarkTextField
import com.spark.app.core.designsystem.components.SparkSegmentedPillSelector
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.TaskSize

/**
 * Minimal quick-composer bottom sheet for adding a Today task:
 * Centered "New Task" header, spacious 56dp text input, single-row S / M / L segmented pill
 * selector (+15 / +40 / +90 XP), and pinned PrimaryPillButton.
 */
@Composable
fun QuickAddTaskSheet(
    state: QuickAddTaskState,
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
        title = "New Task",
        onDismiss = onDismiss,
        bodySpacing = 20.dp,
        footer = {
            PrimaryPillButton(
                text = "Add to Today",
                onClick = onSubmit,
                enabled = state.canAdd,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        SparkDarkTextField(
            value = state.title,
            onValueChange = onTitleChange,
            placeholder = "What needs to get done?",
            onDone = {
                if (state.canAdd) onSubmit()
            },
        )

        SparkSegmentedPillSelector(
            options = sizeOptions,
            selected = state.size,
            onSelected = onSizeSelected,
        )
    }
}
