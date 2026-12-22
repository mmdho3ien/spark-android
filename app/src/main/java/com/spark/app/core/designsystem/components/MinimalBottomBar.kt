package com.spark.app.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.core.designsystem.SparkTheme

private val BottomBarInactiveColor = Color(0xFF7E839E)

enum class SparkNavTab(val label: String) {
    Today("Today"),
    Study("Study"),
    Projects("Projects"),
    Progress("Progress"),
}

/**
 * Custom anti-Material 3 bottom navigation bar:
 * 68dp height + navigation bar inset, #0B0B14 background, no top divider/shadow,
 * crisp 10.5sp single-word labels, high-contrast #7E839E inactive / #F5F6FA active icons,
 * and a thin Lavender top indicator line above the active tab (zero M3 pill blobs).
 */
@Composable
fun MinimalBottomBar(
    selectedTab: SparkNavTab,
    onTabSelected: (SparkNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bgCanvas)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SparkNavTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                BottomBarIconItem(
                    tab = tab,
                    selected = isSelected,
                    activeColor = colors.textPrimary,
                    inactiveColor = BottomBarInactiveColor,
                    indicatorColor = colors.accentPrimary,
                    canvasColor = colors.bgCanvas,
                    onClick = {
                        feedback.performLightClick(view)
                        if (!isSelected) {
                            onTabSelected(tab)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun BottomBarIconItem(
    tab: SparkNavTab,
    selected: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    indicatorColor: Color,
    canvasColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = SparkTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val scale = remember { Animatable(1f) }
    var hasInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(selected) {
        if (!hasInitialized) {
            hasInitialized = true
            return@LaunchedEffect
        }
        if (selected) {
            scale.snapTo(1f)
            scale.animateTo(
                targetValue = 1.08f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 950f),
            )
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
            )
        }
    }

    val itemColor by animateColorAsState(
        targetValue = if (selected) activeColor else inactiveColor,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 600f),
        label = "bottomBarItemColor",
    )
    val indicatorProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 550f),
        label = "bottomBarIndicatorProgress",
    )

    Box(
        modifier = modifier
            .semantics {
                contentDescription = tab.label
                this.selected = selected
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle thin Lavender active indicator line cleanly anchored at top of the active tab
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .width(20.dp)
                .height(2.5.dp)
                .graphicsLayer {
                    alpha = indicatorProgress
                    scaleX = 0.4f + 0.6f * indicatorProgress
                }
                .clip(RoundedCornerShape(999.dp))
                .background(indicatorColor),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    },
            ) {
                when (tab) {
                    SparkNavTab.Today -> drawTodayIcon(color = itemColor, canvasColor = canvasColor, filled = selected)
                    SparkNavTab.Study -> drawStudyIcon(color = itemColor, canvasColor = canvasColor, filled = selected)
                    SparkNavTab.Projects -> drawProjectsIcon(color = itemColor, filled = selected)
                    SparkNavTab.Progress -> drawProgressIcon(color = itemColor, filled = selected)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            BasicText(
                text = tab.label,
                style = typography.bodySmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = itemColor,
                ),
                maxLines = 1,
            )
        }
    }
}

private fun DrawScope.drawTodayIcon(color: Color, canvasColor: Color, filled: Boolean) {
    val w = size.width
    val h = size.height
    val strokeWidth = 2.dp.toPx()
    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val housePath = Path().apply {
        moveTo(w * 0.50f, h * 0.13f)
        lineTo(w * 0.87f, h * 0.44f)
        lineTo(w * 0.87f, h * 0.81f)
        cubicTo(w * 0.87f, h * 0.86f, w * 0.83f, h * 0.89f, w * 0.78f, h * 0.89f)
        lineTo(w * 0.22f, h * 0.89f)
        cubicTo(w * 0.17f, h * 0.89f, w * 0.13f, h * 0.86f, w * 0.13f, h * 0.81f)
        lineTo(w * 0.13f, h * 0.44f)
        close()
    }

    if (filled) {
        drawPath(path = housePath, color = color, style = Fill)
        // Subtle door cutout in Midnight Ink canvas color for crisp geometry
        drawRoundRect(
            color = canvasColor,
            topLeft = Offset(w * 0.41f, h * 0.59f),
            size = Size(w * 0.18f, h * 0.30f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        )
    } else {
        drawPath(path = housePath, color = color, style = stroke)
        drawLine(
            color = color,
            start = Offset(w * 0.40f, h * 0.70f),
            end = Offset(w * 0.60f, h * 0.70f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawStudyIcon(color: Color, canvasColor: Color, filled: Boolean) {
    val w = size.width
    val h = size.height
    val strokeWidth = 2.dp.toPx()
    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Left open book page
    val leftPage = Path().apply {
        moveTo(w * 0.50f, h * 0.25f)
        cubicTo(w * 0.40f, h * 0.17f, w * 0.24f, h * 0.17f, w * 0.12f, h * 0.22f)
        lineTo(w * 0.12f, h * 0.78f)
        cubicTo(w * 0.24f, h * 0.74f, w * 0.40f, h * 0.75f, w * 0.50f, h * 0.84f)
        close()
    }

    // Right open book page
    val rightPage = Path().apply {
        moveTo(w * 0.50f, h * 0.25f)
        cubicTo(w * 0.60f, h * 0.17f, w * 0.76f, h * 0.17f, w * 0.88f, h * 0.22f)
        lineTo(w * 0.88f, h * 0.78f)
        cubicTo(w * 0.76f, h * 0.74f, w * 0.60f, h * 0.75f, w * 0.50f, h * 0.84f)
        close()
    }

    if (filled) {
        drawPath(path = leftPage, color = color, style = Fill)
        drawPath(path = rightPage, color = color, style = Fill)
        drawLine(
            color = canvasColor,
            start = Offset(w * 0.50f, h * 0.24f),
            end = Offset(w * 0.50f, h * 0.85f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
        )
    } else {
        drawPath(path = leftPage, color = color, style = stroke)
        drawPath(path = rightPage, color = color, style = stroke)
    }
}

private fun DrawScope.drawProjectsIcon(color: Color, filled: Boolean) {
    val w = size.width
    val h = size.height
    val strokeWidth = 2.dp.toPx()
    val style = if (filled) Fill else Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val cellSize = w * 0.34f
    val corner = CornerRadius(w * 0.09f, w * 0.09f)
    val startA = w * 0.12f
    val startB = w * 0.54f

    val positions = listOf(
        Offset(startA, startA),
        Offset(startB, startA),
        Offset(startA, startB),
        Offset(startB, startB),
    )
    positions.forEach { topLeft ->
        drawRoundRect(
            color = color,
            topLeft = topLeft,
            size = Size(cellSize, cellSize),
            cornerRadius = corner,
            style = style,
        )
    }
}

private fun DrawScope.drawProgressIcon(color: Color, filled: Boolean) {
    val w = size.width
    val h = size.height
    val strokeWidth = 2.dp.toPx()
    val style = if (filled) Fill else Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val barWidth = w * 0.20f
    val corner = CornerRadius(w * 0.08f, w * 0.08f)
    val bottom = h * 0.86f

    // 3 ascending rounded bars
    val bars = listOf(
        Triple(w * 0.12f, h * 0.54f, bottom - h * 0.54f),
        Triple(w * 0.40f, h * 0.34f, bottom - h * 0.34f),
        Triple(w * 0.68f, h * 0.16f, bottom - h * 0.16f),
    )
    bars.forEach { (x, y, barHeight) ->
        drawRoundRect(
            color = color,
            topLeft = Offset(x, y),
            size = Size(barWidth, barHeight),
            cornerRadius = corner,
            style = style,
        )
    }
}
