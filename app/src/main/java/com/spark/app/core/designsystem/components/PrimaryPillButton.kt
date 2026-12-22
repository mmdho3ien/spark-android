package com.spark.app.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.SparkTheme

private val DisabledCtaContainer = Color(0xFF191B2B)
private val DisabledCtaLip = Color(0xFF232538)
private val DisabledCtaText = Color(0xFF5E637D)

/**
 * High-contrast primary pill CTA button with a 4dp solid lip and 3dp tactile press physics.
 *
 * When [isLoading] is true, taps are blocked while keeping the button crisp at full `1f` opacity
 * with a built-in Compose Foundation loading spinner.
 * When `!enabled && !isLoading`, renders a genuinely dark, muted disabled surface (`#191B2B` fill,
 * `#232538` bottom lip, `#5E637D` text at `1f` opacity) so it never looks washed-out or clickable.
 */
@Composable
fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    containerColor: Color = SparkTheme.colors.ctaPrimaryBg,
    lipColor: Color = SparkTheme.colors.ctaPrimaryLip,
    contentColor: Color = SparkTheme.colors.ctaPrimaryText,
) {
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val isInteractive = enabled && !isLoading
    val isDisabled = !enabled && !isLoading
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed = rememberTactilePressedState(
        interactionSource = interactionSource,
        enabled = isInteractive,
    )

    val pressOffset by animateDpAsState(
        targetValue = if (isInteractive && isPressed) spacing.tactilePressDepth else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "primaryPillPressOffset",
    )
    val resolvedContainerColor by animateColorAsState(
        targetValue = if (isDisabled) DisabledCtaContainer else containerColor,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 650f),
        label = "primaryPillContainerColor",
    )
    val resolvedLipColor by animateColorAsState(
        targetValue = if (isDisabled) DisabledCtaLip else lipColor,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 650f),
        label = "primaryPillLipColor",
    )
    val resolvedContentColor by animateColorAsState(
        targetValue = if (isDisabled) DisabledCtaText else contentColor,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 650f),
        label = "primaryPillContentColor",
    )

    val pillShape = RoundedCornerShape(radii.pill)
    val lipHeight = spacing.tactileLipHeight

    Box(
        modifier = modifier
            .height(56.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = isInteractive,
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
                    color = resolvedLipColor,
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
                .background(resolvedContainerColor)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (isLoading) {
                Box(
                    modifier = Modifier.size(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SparkInlineSpinner(color = resolvedContentColor, size = 18.dp)
                }
                Spacer(modifier = Modifier.width(8.dp))
            } else if (leadingIcon != null) {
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
                style = typography.ctaLabel.copy(color = resolvedContentColor),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!isLoading && trailingIcon != null) {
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

/**
 * Compact inline tactile white pill button for section actions (`+ Add`, `+ Add Exam`, `Log Score`).
 * Matches [PrimaryPillButton]'s tactile bottom lip (3dp) and spring press physics at a 38dp inline height.
 */
@Composable
fun CompactPrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    containerColor: Color = SparkTheme.colors.ctaPrimaryBg,
    lipColor: Color = SparkTheme.colors.ctaPrimaryLip,
    contentColor: Color = SparkTheme.colors.ctaPrimaryText,
) {
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val isInteractive = enabled && !isLoading
    val isDisabled = !enabled && !isLoading
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed = rememberTactilePressedState(
        interactionSource = interactionSource,
        enabled = isInteractive,
    )

    val lipHeight = 3.dp
    val pressDepth = 2.dp
    val pressOffset by animateDpAsState(
        targetValue = if (isInteractive && isPressed) pressDepth else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "compactPillPressOffset",
    )
    val resolvedContainerColor by animateColorAsState(
        targetValue = if (isDisabled) DisabledCtaContainer else containerColor,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 650f),
        label = "compactPillContainerColor",
    )
    val resolvedLipColor by animateColorAsState(
        targetValue = if (isDisabled) DisabledCtaLip else lipColor,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 650f),
        label = "compactPillLipColor",
    )
    val resolvedContentColor by animateColorAsState(
        targetValue = if (isDisabled) DisabledCtaText else contentColor,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 650f),
        label = "compactPillContentColor",
    )

    val pillShape = RoundedCornerShape(radii.pill)

    Box(
        modifier = modifier
            .height(38.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = isInteractive,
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
                    color = resolvedLipColor,
                    topLeft = Offset(0f, lipPx),
                    size = Size(size.width, faceHeight),
                    cornerRadius = CornerRadius(pillRadius, pillRadius),
                )
            }
            .padding(bottom = lipHeight),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .offset { IntOffset(x = 0, y = pressOffset.roundToPx()) }
                .clip(pillShape)
                .background(resolvedContainerColor)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (isLoading) {
                Box(
                    modifier = Modifier.size(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SparkInlineSpinner(color = resolvedContentColor, size = 14.dp, strokeWidth = 2.dp)
                }
                Spacer(modifier = Modifier.width(6.dp))
            } else if (leadingIcon != null) {
                Box(
                    modifier = Modifier.size(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    leadingIcon()
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            BasicText(
                text = text,
                style = typography.compactCtaLabel.copy(color = resolvedContentColor),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!isLoading && trailingIcon != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier.size(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    trailingIcon()
                }
            }
        }
    }
}

/**
 * Lightweight Compose Foundation loading spinner for active CTA states (zero Material 3).
 */
@Composable
internal fun SparkInlineSpinner(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    strokeWidth: Dp = 2.4.dp,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sparkInlineSpinner")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sparkInlineSpinnerRotation",
    )

    Canvas(modifier = modifier.size(size)) {
        val strokePx = strokeWidth.toPx()
        val inset = strokePx / 2f
        val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
        drawArc(
            color = color.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokePx),
        )
        drawArc(
            color = color,
            startAngle = rotation,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
    }
}
