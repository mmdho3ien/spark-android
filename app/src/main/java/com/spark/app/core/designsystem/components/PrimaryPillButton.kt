package com.spark.app.core.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.SparkTheme

/**
 * High-contrast white primary pill CTA button with a 4dp solid lip and 3dp tactile press physics.
 */
@Composable
fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressOffset by animateDpAsState(
        targetValue = if (enabled && isPressed) spacing.tactilePressDepth else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "primaryPillPressOffset",
    )

    val pillShape = RoundedCornerShape(radii.pill)
    val lipHeight = spacing.tactileLipHeight

    Box(
        modifier = modifier
            .height(56.dp)
            .alpha(if (enabled) 1f else 0.5f)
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
                val faceHeight = (size.height - lipPx).coerceAtLeast(0f)
                val pillRadius = faceHeight / 2f
                drawRoundRect(
                    color = colors.ctaPrimaryLip,
                    topLeft = Offset(0f, lipPx),
                    size = Size(size.width, faceHeight),
                    cornerRadius = CornerRadius(pillRadius, pillRadius),
                )
            }
            .padding(bottom = lipHeight),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(x = 0, y = pressOffset.roundToPx()) }
                .clip(pillShape)
                .background(colors.ctaPrimaryBg)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Box(
                    modifier = Modifier.size(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    leadingIcon()
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            BasicText(
                text = text,
                style = typography.ctaLabel.copy(color = colors.ctaPrimaryText),
                maxLines = 1,
            )

            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier.size(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    trailingIcon()
                }
            }
        }
    }
}
