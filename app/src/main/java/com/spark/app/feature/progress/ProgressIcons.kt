package com.spark.app.feature.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.core.designsystem.FontDisplay
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.domain.model.AchievementCategory
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Glossy hexagonal Rank badge drawn directly on Compose [Canvas] using Midnight Ink tokens.
 */
@Composable
fun HexagonalRankBadge(
    rank: Int,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
) {
    val colors = SparkTheme.colors
    val accent = when {
        rank >= 8 -> colors.semanticMastery
        rank >= 4 -> colors.semanticXp
        else -> colors.accentPrimary
    }
    val highlight = when {
        rank >= 8 -> colors.accentPrimaryGlow
        rank >= 4 -> colors.textPrimary
        else -> colors.accentPrimaryGlow
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerR = minOf(this.size.width, this.size.height) * 0.46f
            val innerR = outerR * 0.84f

            fun hexPath(radius: Float): Path = Path().apply {
                for (i in 0 until 6) {
                    val angle = (PI / 3.0) * i - PI / 2.0
                    val x = cx + (radius * cos(angle)).toFloat()
                    val y = cy + (radius * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }

            val outerHex = hexPath(outerR)
            val innerHex = hexPath(innerR)

            // Base metallic dark gradient
            drawPath(
                path = outerHex,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.surfaceFeatured,
                        colors.surfaceTactile,
                    ),
                ),
            )
            // Subtle upper-half glossy sheen
            val sheenPath = Path().apply {
                val topAngle = -PI / 2.0
                val leftAngle = -PI / 2.0 - PI / 3.0
                val rightAngle = -PI / 2.0 + PI / 3.0
                moveTo(cx + (outerR * cos(topAngle)).toFloat(), cy + (outerR * sin(topAngle)).toFloat())
                lineTo(cx + (outerR * cos(rightAngle)).toFloat(), cy + (outerR * sin(rightAngle)).toFloat())
                lineTo(cx, cy + outerR * 0.05f)
                lineTo(cx + (outerR * cos(leftAngle)).toFloat(), cy + (outerR * sin(leftAngle)).toFloat())
                close()
            }
            drawPath(
                path = sheenPath,
                color = highlight.copy(alpha = 0.16f),
            )

            // Crisp outer border & subtle inner bevel
            drawPath(
                path = outerHex,
                color = accent,
                style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Round),
            )
            drawPath(
                path = innerHex,
                color = highlight.copy(alpha = 0.30f),
                style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round),
            )
        }

        BasicText(
            text = "$rank",
            style = SparkTheme.typography.displayLarge.copy(
                fontFamily = FontDisplay,
                fontSize = 28.sp,
                lineHeight = 32.sp,
                color = colors.textPrimary,
            ),
        )
    }
}

@Composable
fun ProgressSettingsIcon(
    tint: Color,
    size: Dp = 20.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outerR = this.size.minDimension * 0.42f
        val innerR = this.size.minDimension * 0.17f
        val stroke = 1.9.dp.toPx()

        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val start = Offset(
                cx + (outerR * 0.72f * cos(angle)).toFloat(),
                cy + (outerR * 0.72f * sin(angle)).toFloat(),
            )
            val end = Offset(
                cx + (outerR * cos(angle)).toFloat(),
                cy + (outerR * sin(angle)).toFloat(),
            )
            drawLine(
                color = tint,
                start = start,
                end = end,
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(
            color = tint.copy(alpha = 0.20f),
            radius = outerR * 0.70f,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = tint,
            radius = outerR * 0.70f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
        drawCircle(
            color = tint,
            radius = innerR,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
    }
}

@Composable
fun ProgressBoltIcon(
    tint: Color,
    size: Dp = 14.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.56f, h * 0.08f)
            lineTo(w * 0.22f, h * 0.54f)
            lineTo(w * 0.48f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.92f)
            lineTo(w * 0.78f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

@Composable
fun ProgressFreezeCrystalIcon(
    tint: Color,
    size: Dp = 18.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val diamond = Path().apply {
            moveTo(cx, h * 0.08f)
            lineTo(w * 0.84f, cy)
            lineTo(cx, h * 0.92f)
            lineTo(w * 0.16f, cy)
            close()
        }
        drawPath(path = diamond, color = tint.copy(alpha = 0.22f))
        drawPath(
            path = diamond,
            color = tint,
            style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round),
        )
        drawLine(
            color = tint.copy(alpha = 0.65f),
            start = Offset(cx, h * 0.24f),
            end = Offset(cx, h * 0.76f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun ProgressRerollIcon(
    tint: Color,
    size: Dp = 14.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.7.dp.toPx()
        val inset = w * 0.16f
        val arcSize = Size(w - inset * 2f, h - inset * 2f)
        drawArc(
            color = tint,
            startAngle = -55f,
            sweepAngle = 280f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        val arrow = Path().apply {
            moveTo(w * 0.78f, h * 0.12f)
            lineTo(w * 0.82f, h * 0.36f)
            lineTo(w * 0.58f, h * 0.34f)
        }
        drawPath(
            path = arrow,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun ProgressCheckIcon(
    tint: Color,
    size: Dp = 15.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.74f)
            lineTo(w * 0.84f, h * 0.26f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun ProgressChevronIcon(
    pointingRight: Boolean,
    tint: Color,
    size: Dp = 16.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            if (pointingRight) {
                moveTo(w * 0.36f, h * 0.20f)
                lineTo(w * 0.68f, h * 0.50f)
                lineTo(w * 0.36f, h * 0.80f)
            } else {
                moveTo(w * 0.64f, h * 0.20f)
                lineTo(w * 0.32f, h * 0.50f)
                lineTo(w * 0.64f, h * 0.80f)
            }
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun ProgressChestIcon(
    accent: Color,
    isUnlocked: Boolean,
    isClaimed: Boolean,
    size: Dp = 36.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()
        val fillAlpha = when {
            isUnlocked && !isClaimed -> 0.26f
            isClaimed -> 0.16f
            else -> 0.10f
        }
        val boxTop = h * 0.26f
        val boxHeight = h * 0.54f
        val boxLeft = w * 0.12f
        val boxWidth = w * 0.76f
        val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

        drawRoundRect(
            color = accent.copy(alpha = fillAlpha),
            topLeft = Offset(boxLeft, boxTop),
            size = Size(boxWidth, boxHeight),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = accent,
            topLeft = Offset(boxLeft, boxTop),
            size = Size(boxWidth, boxHeight),
            cornerRadius = corner,
            style = Stroke(width = stroke),
        )
        // Lid seam
        val seamY = boxTop + boxHeight * 0.38f
        drawLine(
            color = accent,
            start = Offset(boxLeft, seamY),
            end = Offset(boxLeft + boxWidth, seamY),
            strokeWidth = stroke,
        )
        // Center clasp
        drawCircle(
            color = accent,
            radius = 3.2.dp.toPx(),
            center = Offset(w / 2f, seamY),
        )
        // Unlocked shimmer rays above lid
        if (isUnlocked && !isClaimed) {
            drawLine(
                color = accent,
                start = Offset(w * 0.50f, h * 0.06f),
                end = Offset(w * 0.50f, h * 0.16f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = accent,
                start = Offset(w * 0.28f, h * 0.12f),
                end = Offset(w * 0.34f, h * 0.19f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = accent,
                start = Offset(w * 0.72f, h * 0.12f),
                end = Offset(w * 0.66f, h * 0.19f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Custom duotone Compose [Canvas] icon tailored to each of the 8 PRD Achievement categories.
 */
@Composable
fun AchievementCategoryIcon(
    category: AchievementCategory,
    tint: Color,
    size: Dp = 24.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val stroke = 1.9.dp.toPx()
        val fill = tint.copy(alpha = 0.20f)

        when (category) {
            AchievementCategory.STUDY_HOURS -> {
                // Focus clock
                val r = minOf(w, h) * 0.38f
                drawCircle(color = fill, radius = r, center = Offset(cx, cy))
                drawCircle(color = tint, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke))
                drawLine(color = tint, start = Offset(cx, cy), end = Offset(cx, cy - r * 0.55f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(color = tint, start = Offset(cx, cy), end = Offset(cx + r * 0.45f, cy + r * 0.15f), strokeWidth = stroke, cap = StrokeCap.Round)
            }

            AchievementCategory.EXAM_MASTERY -> {
                // 3-stage stacked bars
                val barW = w * 0.18f
                val heights = listOf(h * 0.30f, h * 0.50f, h * 0.70f)
                val xs = listOf(w * 0.18f, w * 0.41f, w * 0.64f)
                heights.forEachIndexed { idx, bh ->
                    val top = h * 0.86f - bh
                    val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    drawRoundRect(color = fill, topLeft = Offset(xs[idx], top), size = Size(barW, bh), cornerRadius = corner)
                    drawRoundRect(color = tint, topLeft = Offset(xs[idx], top), size = Size(barW, bh), cornerRadius = corner, style = Stroke(width = stroke))
                }
            }

            AchievementCategory.HIGH_GRADES -> {
                // 5-point honor star
                val starPath = Path().apply {
                    val outer = minOf(w, h) * 0.42f
                    val inner = outer * 0.46f
                    for (i in 0 until 10) {
                        val r = if (i % 2 == 0) outer else inner
                        val angle = -PI / 2.0 + i * (PI / 5.0)
                        val px = cx + (r * cos(angle)).toFloat()
                        val py = cy + (r * sin(angle)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(path = starPath, color = fill)
                drawPath(path = starPath, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
            }

            AchievementCategory.TASKS_COMPLETED -> {
                // Rounded check box
                val inset = w * 0.16f
                val boxSize = Size(w - inset * 2f, h - inset * 2f)
                val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                drawRoundRect(color = fill, topLeft = Offset(inset, inset), size = boxSize, cornerRadius = corner)
                drawRoundRect(color = tint, topLeft = Offset(inset, inset), size = boxSize, cornerRadius = corner, style = Stroke(width = stroke))
                val check = Path().apply {
                    moveTo(w * 0.31f, h * 0.52f)
                    lineTo(w * 0.45f, h * 0.66f)
                    lineTo(w * 0.70f, h * 0.36f)
                }
                drawPath(path = check, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            AchievementCategory.PROJECTS_CLEARED -> {
                // Crowned flag / completion pennant
                val poleX = w * 0.28f
                drawLine(color = tint, start = Offset(poleX, h * 0.16f), end = Offset(poleX, h * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
                val flag = Path().apply {
                    moveTo(poleX, h * 0.18f)
                    lineTo(w * 0.80f, h * 0.32f)
                    lineTo(poleX, h * 0.50f)
                    close()
                }
                drawPath(path = flag, color = fill)
                drawPath(path = flag, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
            }

            AchievementCategory.BLAZE_DAYS -> {
                // Radiant twin-peak lavender flame
                val flame = Path().apply {
                    moveTo(cx, h * 0.12f)
                    cubicTo(w * 0.84f, h * 0.40f, w * 0.82f, h * 0.82f, cx, h * 0.88f)
                    cubicTo(w * 0.18f, h * 0.82f, w * 0.16f, h * 0.40f, cx, h * 0.12f)
                    close()
                }
                drawPath(path = flame, color = fill)
                drawPath(path = flame, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
                drawCircle(color = tint, radius = w * 0.10f, center = Offset(cx, h * 0.64f))
            }

            AchievementCategory.STREAK_LENGTH -> {
                // Interlocking infinity / unbroken chain link
                val r = h * 0.19f
                drawCircle(color = fill, radius = r, center = Offset(w * 0.36f, cy))
                drawCircle(color = fill, radius = r, center = Offset(w * 0.64f, cy))
                drawCircle(color = tint, radius = r, center = Offset(w * 0.36f, cy), style = Stroke(width = stroke))
                drawCircle(color = tint, radius = r, center = Offset(w * 0.64f, cy), style = Stroke(width = stroke))
            }

            AchievementCategory.ROUTINE_CONSISTENCY -> {
                // Circular daily habit loop
                val r = minOf(w, h) * 0.35f
                drawCircle(color = fill, radius = r, center = Offset(cx, cy))
                drawArc(
                    color = tint,
                    startAngle = -60f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawCircle(color = tint, radius = 2.6.dp.toPx(), center = Offset(cx, cy))
            }
        }
    }
}
