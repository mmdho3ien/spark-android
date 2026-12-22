package com.spark.app.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.core.designsystem.SparkTheme

/**
 * Option entry for [SparkSegmentedPillSelector].
 */
data class SegmentedOption<T>(
    val value: T,
    val label: String,
    val badge: String? = null,
)

/**
 * Airy single-row segmented pill selector built strictly on Compose Foundation.
 */
@Composable
fun <T> SparkSegmentedPillSelector(
    options: List<SegmentedOption<T>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val pillShape = RoundedCornerShape(radii.pill)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(pillShape)
            .background(colors.surfaceElevated)
            .border(width = 1.dp, color = colors.borderSubtle, shape = pillShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val isSelected = option.value == selected
            val segmentBg by animateColorAsState(
                targetValue = if (isSelected) colors.surfaceFeatured else Color.Transparent,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 550f),
                label = "segmentBg",
            )
            val segmentBorder by animateColorAsState(
                targetValue = if (isSelected) colors.accentPrimary else Color.Transparent,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 550f),
                label = "segmentBorder",
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(pillShape)
                    .background(segmentBg)
                    .border(
                        width = if (isSelected) 1.5.dp else 0.dp,
                        color = segmentBorder,
                        shape = pillShape,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.RadioButton,
                    ) {
                        feedback.performLightClick(view)
                        onSelected(option.value)
                    },
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = option.label,
                    style = typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (option.badge != null) {
                    BasicText(
                        text = option.badge,
                        style = typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) colors.semanticXp else colors.textMuted,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Reusable spacious Midnight Ink text input built strictly on Compose Foundation [BasicTextField].
 * 56dp height, soft #1B1C2B surface, 18dp compactCard radius, and 17sp typography with subtle focus accent.
 */
@Composable
fun SparkDarkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
    containerColor: Color = SparkTheme.colors.surfaceElevated,
    unfocusedBorderColor: Color = SparkTheme.colors.borderSubtle,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val shape = RoundedCornerShape(SparkTheme.radii.compactCard)
    var isFocused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) colors.accentPrimary else unfocusedBorderColor,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 550f),
        label = "textFieldBorder",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(containerColor)
            .border(width = 1.5.dp, color = borderColor, shape = shape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            BasicText(
                text = placeholder,
                style = typography.titleMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    color = colors.textMuted,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                color = colors.textPrimary,
            ),
            cursorBrush = SolidColor(colors.accentPrimary),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = { onDone?.invoke() },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused },
        )
    }
}

private val MatteSelectorSurface = Color(0xFF171826)

/**
 * Clean borderless bottom-underlined title input (`18.sp` Medium) for craft-focused bottom sheets.
 * Displays a subtle bottom hairline that smoothly transitions to [SparkTheme.colors.accentPrimary] on focus.
 */
@Composable
fun SparkUnderlineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    var isFocused by remember { mutableStateOf(false) }

    val underlineColor by animateColorAsState(
        targetValue = if (isFocused) colors.accentPrimary else colors.borderSubtle,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 550f),
        label = "underlineFieldColor",
    )

    androidx.compose.foundation.layout.Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                BasicText(
                    text = placeholder,
                    style = typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        color = colors.textMuted,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = typography.titleMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    color = colors.textPrimary,
                ),
                cursorBrush = SolidColor(colors.accentPrimary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onDone?.invoke() },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isFocused) 1.5.dp else 1.dp)
                .background(underlineColor),
        )
    }
}

/**
 * Matte pill selector (`#171826` resting surface) where the selected pill uses Spark's brand
 * Lavender treatment (`accentPrimary` at 15% alpha fill + crisp `1.5.dp` `accentPrimary` border +
 * `textPrimary` label), reserving solid white strictly for primary CTA buttons.
 */
@Composable
fun <T> SparkMattePillSelector(
    options: List<SegmentedOption<T>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val pillShape = RoundedCornerShape(radii.pill)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val isSelected = option.value == selected
            val chipBg by animateColorAsState(
                targetValue = if (isSelected) colors.accentPrimary.copy(alpha = 0.15f) else MatteSelectorSurface,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 550f),
                label = "mattePillBg",
            )
            val chipBorder by animateColorAsState(
                targetValue = if (isSelected) colors.accentPrimary else Color.Transparent,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 550f),
                label = "mattePillBorder",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 550f),
                label = "mattePillText",
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(pillShape)
                    .background(chipBg)
                    .border(width = 1.5.dp, color = chipBorder, shape = pillShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.RadioButton,
                    ) {
                        feedback.performLightClick(view)
                        onSelected(option.value)
                    }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = option.label,
                    style = typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = textColor,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
