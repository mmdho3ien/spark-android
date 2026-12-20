package com.spark.app.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.SparkTheme

/**
 * Spark inverted pill toggle switch (52dp x 30dp).
 * Active: #F5F6FA track with #0B0B14 22dp thumb.
 * Inactive: #232436 track with #5D6078 22dp thumb.
 */
@Composable
fun InvertedToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = SparkTheme.colors
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val trackWidth = 52.dp
    val trackHeight = 30.dp
    val thumbSize = 22.dp
    val thumbPadding = 4.dp

    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.ctaPrimaryBg else colors.trackBg,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "invertedToggleTrackColor",
    )

    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.bgCanvas else colors.textMuted,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "invertedToggleThumbColor",
    )

    val thumbOffsetX by animateDpAsState(
        targetValue = if (checked) trackWidth - thumbSize - thumbPadding else thumbPadding,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 650f),
        label = "invertedToggleThumbOffset",
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(width = trackWidth, height = trackHeight)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(RoundedCornerShape(radii.pill))
            .background(trackColor)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = { next ->
                    feedback.performLightClick(view)
                    onCheckedChange(next)
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(x = thumbOffsetX.roundToPx(), y = 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}
