package com.spark.app.feature.today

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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Compose Canvas duotone/stroke icons for the Today feature.
 * Built strictly without Material 3 icon dependencies.
 */

@Composable
fun XpBoltIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.58f, h * 0.08f)
            lineTo(w * 0.18f, h * 0.55f)
            lineTo(w * 0.48f, h * 0.55f)
            lineTo(w * 0.40f, h * 0.92f)
            lineTo(w * 0.82f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

@Composable
fun PurpleFlameIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    innerCoreTint: Color? = null,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val outer = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            cubicTo(w * 0.72f, h * 0.28f, w * 0.84f, h * 0.50f, w * 0.82f, h * 0.68f)
            cubicTo(w * 0.80f, h * 0.84f, w * 0.66f, h * 0.93f, w * 0.50f, h * 0.93f)
            cubicTo(w * 0.34f, h * 0.93f, w * 0.20f, h * 0.84f, w * 0.18f, h * 0.68f)
            cubicTo(w * 0.16f, h * 0.52f, w * 0.26f, h * 0.34f, w * 0.38f, h * 0.22f)
            cubicTo(w * 0.40f, h * 0.32f, w * 0.45f, h * 0.35f, w * 0.48f, h * 0.25f)
            cubicTo(w * 0.49f, h * 0.18f, w * 0.50f, h * 0.13f, w * 0.50f, h * 0.08f)
            close()
        }
        drawPath(path = outer, color = tint)

        if (innerCoreTint != null) {
            val core = Path().apply {
                moveTo(w * 0.50f, h * 0.42f)
                cubicTo(w * 0.62f, h * 0.54f, w * 0.66f, h * 0.66f, w * 0.64f, h * 0.76f)
                cubicTo(w * 0.62f, h * 0.84f, w * 0.56f, h * 0.88f, w * 0.50f, h * 0.88f)
                cubicTo(w * 0.44f, h * 0.88f, w * 0.38f, h * 0.84f, w * 0.36f, h * 0.76f)
                cubicTo(w * 0.34f, h * 0.66f, w * 0.39f, h * 0.54f, w * 0.50f, h * 0.42f)
                close()
            }
            drawPath(path = core, color = innerCoreTint)
        }
    }
}

@Composable
fun FreezeCrystalIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val diamond = Path().apply {
            moveTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.84f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.90f)
            lineTo(w * 0.16f, h * 0.50f)
            close()
        }
        drawPath(path = diamond, color = tint.copy(alpha = 0.22f))
        drawPath(
            path = diamond,
            color = tint,
            style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round),
        )
    }
}

@Composable
fun CheckmarkIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.76f)
            lineTo(w * 0.84f, h * 0.26f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
fun PlusIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = 2.2.dp.toPx()
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.18f),
            end = Offset(w * 0.50f, h * 0.82f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.18f, h * 0.50f),
            end = Offset(w * 0.82f, h * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun CloseIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = 2.dp.toPx()
        drawLine(
            color = tint,
            start = Offset(w * 0.24f, h * 0.24f),
            end = Offset(w * 0.76f, h * 0.76f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.76f, h * 0.24f),
            end = Offset(w * 0.24f, h * 0.76f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun TrashIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Top lid bar
        drawLine(
            color = tint,
            start = Offset(w * 0.18f, h * 0.26f),
            end = Offset(w * 0.82f, h * 0.26f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        // Handle
        drawLine(
            color = tint,
            start = Offset(w * 0.38f, h * 0.16f),
            end = Offset(w * 0.62f, h * 0.16f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        // Body
        drawRoundRect(
            color = tint.copy(alpha = 0.16f),
            topLeft = Offset(w * 0.26f, h * 0.26f),
            size = Size(w * 0.48f, h * 0.58f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.26f, h * 0.26f),
            size = Size(w * 0.48f, h * 0.58f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = stroke,
        )
    }
}

@Composable
fun EditPencilIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.68f, h * 0.16f)
            lineTo(w * 0.84f, h * 0.32f)
            lineTo(w * 0.34f, h * 0.82f)
            lineTo(w * 0.16f, h * 0.84f)
            lineTo(w * 0.18f, h * 0.66f)
            close()
        }
        drawPath(path = path, color = tint.copy(alpha = 0.18f))
        drawPath(path = path, color = tint, style = stroke)
    }
}

@Composable
fun SettingsSlidersIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = 2.dp.toPx()
        // Top track + dot
        drawLine(tint, Offset(w * 0.15f, h * 0.32f), Offset(w * 0.85f, h * 0.32f), strokeWidth, StrokeCap.Round)
        drawCircle(tint, radius = 2.8.dp.toPx(), center = Offset(w * 0.38f, h * 0.32f))
        // Bottom track + dot
        drawLine(tint, Offset(w * 0.15f, h * 0.68f), Offset(w * 0.85f, h * 0.68f), strokeWidth, StrokeCap.Round)
        drawCircle(tint, radius = 2.8.dp.toPx(), center = Offset(w * 0.65f, h * 0.68f))
    }
}

/**
 * Asymmetric 3-line menu icon where the bottom bar is shorter than the top two.
 */
@Composable
fun AsymmetricMenuIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = 2.4.dp.toPx()
        // Top bar (full width)
        drawLine(
            color = tint,
            start = Offset(w * 0.12f, h * 0.24f),
            end = Offset(w * 0.88f, h * 0.24f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        // Middle bar (full width)
        drawLine(
            color = tint,
            start = Offset(w * 0.12f, h * 0.50f),
            end = Offset(w * 0.88f, h * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        // Bottom bar (shorter asymmetric stroke)
        drawLine(
            color = tint,
            start = Offset(w * 0.12f, h * 0.76f),
            end = Offset(w * 0.58f, h * 0.76f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Minimal clock icon for displaying optional task `scheduledTime`.
 */
@Composable
fun ClockIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 13.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.5.dp.toPx()
        val center = Offset(w * 0.50f, h * 0.50f)
        val radius = minOf(w, h) * 0.40f
        drawCircle(
            color = tint,
            radius = radius,
            center = center,
            style = Stroke(width = stroke),
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x, center.y - radius * 0.56f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x + radius * 0.44f, center.y + radius * 0.14f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Faceted Hexagonal Rank badge drawn directly on Compose [Canvas] for the Today hero.
 */
@Composable
fun TodayHexagonalRankBadge(
    rank: Int,
    modifier: Modifier = Modifier,
    size: Dp = 66.dp,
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
            val innerR = outerR * 0.82f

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

            // Upper-half faceted sheen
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
                color = highlight.copy(alpha = 0.18f),
            )

            // Crisp outer border & inner bevel
            drawPath(
                path = outerHex,
                color = accent,
                style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round),
            )
            drawPath(
                path = innerHex,
                color = highlight.copy(alpha = 0.30f),
                style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round),
            )
        }

        val digitSize = if (rank >= 10) (size.value * 0.32f).sp else (size.value * 0.38f).sp
        BasicText(
            text = "$rank",
            style = SparkTheme.typography.displayMedium.copy(
                fontFamily = FontDisplay,
                fontSize = digitSize,
                lineHeight = digitSize * 1.15f,
                color = colors.textPrimary,
            ),
        )
    }
}
