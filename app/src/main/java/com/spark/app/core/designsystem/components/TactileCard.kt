package com.spark.app.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.spark.app.core.designsystem.SparkTheme

enum class TactileCardVariant {
    Standard,
    Compact,
}

/**
 * Signature Spark tactile card built strictly on Compose Foundation.
 *
 * - Interactive (`onClick != null`): renders with a solid 4dp hard-edge bottom lip that physically
 *   depresses by 3dp on press with 90ms impulse spring physics and haptic feedback.
 * - Static (`onClick == null`): renders as a clean flat bordered surface with no bottom lip and no
 *   fake press affordance, preventing visual noise and card fatigue on passive display blocks.
 */
@Composable
fun TactileCard(
    modifier: Modifier = Modifier,
    variant: TactileCardVariant = TactileCardVariant.Standard,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues? = null,
    containerColor: Color = SparkTheme.colors.surfaceTactile,
    borderColor: Color = when {
        selected -> SparkTheme.colors.accentPrimary
        onClick != null -> SparkTheme.colors.borderTactile
        else -> SparkTheme.colors.borderSubtle
    },
    lipColor: Color = if (selected) SparkTheme.colors.accentPrimaryDark else SparkTheme.colors.borderTactile,
    lipHeight: Dp = SparkTheme.spacing.tactileLipHeight,
    content: @Composable BoxScope.() -> Unit,
) {
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val cornerRadius = when (variant) {
        TactileCardVariant.Standard -> radii.card
        TactileCardVariant.Compact -> radii.compactCard
    }
    val resolvedPadding = contentPadding ?: when (variant) {
        TactileCardVariant.Standard -> PaddingValues(
            horizontal = spacing.tactileStandardHorizontal,
            vertical = spacing.tactileStandardVertical,
        )
        TactileCardVariant.Compact -> PaddingValues(
            horizontal = spacing.tactileCompactHorizontal,
            vertical = spacing.tactileCompactVertical,
        )
    }

    val animatedBorderColor by animateColorAsState(
        targetValue = borderColor,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "tactileCardBorderColor",
    )

    val shape = RoundedCornerShape(cornerRadius)

    if (onClick == null) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(containerColor)
                .border(
                    width = spacing.tactileBorderWidth,
                    color = animatedBorderColor,
                    shape = shape,
                )
                .padding(resolvedPadding),
            content = content,
        )
        return
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed = rememberTactilePressedState(
        interactionSource = interactionSource,
        enabled = enabled,
    )

    val pressOffset by animateDpAsState(
        targetValue = if (enabled && isPressed) spacing.tactilePressDepth else spacing.tactilePressDepth * 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "tactileCardPressOffset",
    )

    val animatedLipColor by animateColorAsState(
        targetValue = lipColor,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "tactileCardLipColor",
    )

    Box(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    feedback.performLightClick(view)
                    onClick()
                },
            )
            .drawBehind {
                val lipPx = lipHeight.toPx()
                val radiusPx = cornerRadius.toPx()
                val faceHeight = (size.height - lipPx).coerceAtLeast(0f)
                drawRoundRect(
                    color = animatedLipColor,
                    topLeft = Offset(0f, lipPx),
                    size = Size(size.width, faceHeight),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                )
            }
            .padding(bottom = lipHeight),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(x = 0, y = pressOffset.roundToPx()) }
                .clip(shape)
                .background(containerColor)
                .border(
                    width = spacing.tactileBorderWidth,
                    color = animatedBorderColor,
                    shape = shape,
                )
                .padding(resolvedPadding),
            content = content,
        )
    }
}
