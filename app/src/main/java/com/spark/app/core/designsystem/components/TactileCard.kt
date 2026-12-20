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
import androidx.compose.ui.unit.IntOffset
import com.spark.app.core.designsystem.SparkTheme

enum class TactileCardVariant {
    Standard,
    Compact,
}

/**
 * Signature Spark 3D tactile card built strictly on Compose Foundation.
 * Features a solid 4dp hard-edge bottom lip that physically collapses to 1dp on press.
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
    borderColor: Color = if (selected) SparkTheme.colors.accentPrimary else SparkTheme.colors.borderTactile,
    lipColor: Color = if (selected) SparkTheme.colors.accentPrimaryDark else SparkTheme.colors.borderTactile,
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

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed = rememberTactilePressedState(
        interactionSource = interactionSource,
        enabled = onClick != null && enabled,
    )

    val pressOffset by animateDpAsState(
        targetValue = if (onClick != null && enabled && isPressed) spacing.tactilePressDepth else spacing.tactilePressDepth * 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "tactileCardPressOffset",
    )

    val animatedBorderColor by animateColorAsState(
        targetValue = borderColor,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "tactileCardBorderColor",
    )

    val animatedLipColor by animateColorAsState(
        targetValue = lipColor,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "tactileCardLipColor",
    )

    val shape = RoundedCornerShape(cornerRadius)
    val lipHeight = spacing.tactileLipHeight

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = {
                feedback.performLightClick(view)
                onClick()
            },
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(clickableModifier)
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
