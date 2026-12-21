package com.spark.app.core.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.SparkTheme

/**
 * Lightweight, centered confirmation sheet built on [SparkBottomSheet] (100% in-window via
 * [SparkSheetOverlayHost], never Android `Dialog`).
 *
 * Designed for destructive confirmations (Delete Exam, Delete Project, Sign Out) with a centered
 * title, concise 1-line warning copy, tactile [PrimaryPillButton] action ([SparkColors.semanticDanger]
 * when [destructive] is true), and a subtle cancel text action.
 */
@Composable
fun SparkConfirmSheet(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    cancelLabel: String = "Cancel",
    destructive: Boolean = true,
    isLoading: Boolean = false,
    showCloseButton: Boolean = false,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    SparkBottomSheet(
        title = title,
        onDismiss = {
            if (!isLoading) {
                onDismiss()
            }
        },
        modifier = modifier,
        showCloseButton = showCloseButton,
        bodySpacing = 12.dp,
        horizontalAlignment = Alignment.CenterHorizontally,
        footer = {
            PrimaryPillButton(
                text = confirmLabel,
                onClick = onConfirm,
                isLoading = isLoading,
                containerColor = if (destructive) colors.semanticDanger else colors.ctaPrimaryBg,
                lipColor = if (destructive) colors.semanticDangerLip else colors.ctaPrimaryLip,
                contentColor = if (destructive) colors.textPrimary else colors.ctaPrimaryText,
                modifier = Modifier.fillMaxWidth(),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .alpha(if (isLoading) 0.5f else 1f)
                    .clip(RoundedCornerShape(radii.pill))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = !isLoading,
                        role = Role.Button,
                    ) {
                        feedback.performLightClick(view)
                        onDismiss()
                    },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = cancelLabel,
                    style = typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    ),
                )
            }
        },
    ) {
        BasicText(
            text = message,
            style = typography.bodyMedium.copy(
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            ),
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}
