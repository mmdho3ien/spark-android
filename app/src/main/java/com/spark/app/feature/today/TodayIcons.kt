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
import com.spark.app.domain.model.RoutineSlot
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
 * Jewel-crafted faceted Hexagonal Rank crest drawn directly on Compose [Canvas] for the Today hero.
 *
 * Layered construction:
 * 1. Soft ambient lavender radial glow behind the crest
 * 2. Outer metallic lavender gradient bezel (`#D2C2FF → #9C7CFF → #5B3AC4`)
 * 3. Deep violet faceted interior (`#2E2261 → #141129`)
 * 4. Translucent top-half white specular facet sheen + subtle inner bevel
 * 5. Heavy condensed `30.sp` ExtraBold rank numeral
 */
@Composable
fun TodayHexagonalRankBadge(
    rank: Int,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
) {
    val colors = SparkTheme.colors
    val ambientGlowColor = Color(0xFF9C7CFF)
    val bezelTop = Color(0xFFD2C2FF)
    val bezelMid = Color(0xFF9C7CFF)
    val bezelBottom = Color(0xFF5B3AC4)
    val interiorTop = Color(0xFF2E2261)
    val interiorBottom = Color(0xFF141129)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val minDim = minOf(this.size.width, this.size.height)
            val outerR = minDim * 0.44f
            val innerR = outerR * 0.84f
            val bevelR = outerR * 0.78f

            fun hexPath(radius: Float): Path = Path().apply {
                for (i in 0 until 6) {
                    val angle = (PI / 3.0) * i - PI / 2.0
                    val x = cx + (radius * cos(angle)).toFloat()
                    val y = cy + (radius * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }

            // 1. Soft ambient lavender radial glow behind the jewel
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ambientGlowColor.copy(alpha = 0.28f),
                        ambientGlowColor.copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = minDim * 0.54f,
                ),
                radius = minDim * 0.54f,
                center = Offset(cx, cy),
            )

            val outerHex = hexPath(outerR)
            val innerHex = hexPath(innerR)
            val bevelHex = hexPath(bevelR)

            // 2. Outer metallic lavender gradient shell
            drawPath(
                path = outerHex,
                brush = Brush.linearGradient(
                    colors = listOf(bezelTop, bezelMid, bezelBottom),
                    start = Offset(cx, cy - outerR),
                    end = Offset(cx, cy + outerR),
                ),
            )

            // 3. Deep violet interior gem face
            drawPath(
                path = innerHex,
                brush = Brush.verticalGradient(
                    colors = listOf(interiorTop, interiorBottom),
                    startY = cy - innerR,
                    endY = cy + innerR,
                ),
            )

            // 4. Translucent top-half white specular facet sheen
            val topAngle = -PI / 2.0
            val leftAngle = -PI / 2.0 - PI / 3.0
            val rightAngle = -PI / 2.0 + PI / 3.0
            val sheenPath = Path().apply {
                moveTo(cx + (innerR * cos(topAngle)).toFloat(), cy + (innerR * sin(topAngle)).toFloat())
                lineTo(cx + (innerR * cos(rightAngle)).toFloat(), cy + (innerR * sin(rightAngle)).toFloat())
                lineTo(cx, cy + innerR * 0.04f)
                lineTo(cx + (innerR * cos(leftAngle)).toFloat(), cy + (innerR * sin(leftAngle)).toFloat())
                close()
            }
            drawPath(
                path = sheenPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.05f),
                    ),
                    startY = cy - innerR,
                    endY = cy + innerR * 0.04f,
                ),
            )

            // Subtle crisp inner facet rim & outer metallic highlight edge
            drawPath(
                path = bevelHex,
                color = Color.White.copy(alpha = 0.14f),
                style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round),
            )
            drawPath(
                path = outerHex,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.42f),
                        bezelMid.copy(alpha = 0.35f),
                        bezelBottom.copy(alpha = 0.65f),
                    ),
                    startY = cy - outerR,
                    endY = cy + outerR,
                ),
                style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round),
            )
        }

        val scaleFactor = size.value / 74f
        val digitSize = ((if (rank >= 10) 26f else 30f) * scaleFactor).sp
        BasicText(
            text = "$rank",
            style = SparkTheme.typography.displayMedium.copy(
                fontFamily = FontDisplay,
                fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                fontSize = digitSize,
                lineHeight = digitSize * 1.08f,
                color = colors.textPrimary,
            ),
            maxLines = 1,
        )
    }
}

/**
 * Dispatches the custom Compose Canvas icon for each [RoutineSlot]:
 * Sunrise (Morning), Sun (Day), Crescent Moon (Night).
 */
@Composable
fun RoutineSlotIcon(
    slot: RoutineSlot,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    when (slot) {
        RoutineSlot.MORNING -> SunriseSlotIcon(tint = tint, modifier = modifier, size = size)
        RoutineSlot.DAY -> SunSlotIcon(tint = tint, modifier = modifier, size = size)
        RoutineSlot.NIGHT -> CrescentMoonSlotIcon(tint = tint, modifier = modifier, size = size)
    }
}

/**
 * Custom Compose Canvas Sunrise icon for Morning routines: horizon line, rising half-sun, and 3 top rays.
 */
@Composable
fun SunriseSlotIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokePx = 1.7.dp.toPx()
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val horizonY = h * 0.74f
        val sunRadius = w * 0.24f
        val arcTopLeft = Offset(w * 0.50f - sunRadius, horizonY - sunRadius)
        val arcSize = Size(sunRadius * 2f, sunRadius * 2f)

        // Soft tinted half-sun fill
        drawArc(
            color = tint.copy(alpha = 0.20f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = arcTopLeft,
            size = arcSize,
        )
        // Rising half-sun arc stroke
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = stroke,
        )
        // Horizon line
        drawLine(
            color = tint,
            start = Offset(w * 0.14f, horizonY),
            end = Offset(w * 0.86f, horizonY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
        // 3 crisp rising rays (center, top-left, top-right)
        val rayAnglesDeg = listOf(-90.0, -135.0, -45.0)
        val innerR = sunRadius + w * 0.10f
        val outerR = sunRadius + w * 0.20f
        rayAnglesDeg.forEach { deg ->
            val rad = deg * PI / 180.0
            val sx = w * 0.50f + (innerR * cos(rad)).toFloat()
            val sy = horizonY + (innerR * sin(rad)).toFloat()
            val ex = w * 0.50f + (outerR * cos(rad)).toFloat()
            val ey = horizonY + (outerR * sin(rad)).toFloat()
            drawLine(
                color = tint,
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Custom Compose Canvas Sun icon for Day routines: core circle with subtle fill and 8 radiating rays.
 */
@Composable
fun SunSlotIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokePx = 1.7.dp.toPx()
        val center = Offset(w * 0.50f, h * 0.50f)
        val coreR = minOf(w, h) * 0.21f
        val innerR = minOf(w, h) * 0.32f
        val outerR = minOf(w, h) * 0.43f

        drawCircle(
            color = tint.copy(alpha = 0.20f),
            radius = coreR,
            center = center,
        )
        drawCircle(
            color = tint,
            radius = coreR,
            center = center,
            style = Stroke(width = strokePx),
        )
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val sx = center.x + (innerR * cos(angle)).toFloat()
            val sy = center.y + (innerR * sin(angle)).toFloat()
            val ex = center.x + (outerR * cos(angle)).toFloat()
            val ey = center.y + (outerR * sin(angle)).toFloat()
            drawLine(
                color = tint,
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Custom Compose Canvas Crescent Moon icon for Night routines.
 */
@Composable
fun CrescentMoonSlotIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val moonPath = Path().apply {
            moveTo(w * 0.56f, h * 0.16f)
            cubicTo(w * 0.34f, h * 0.18f, w * 0.18f, h * 0.35f, w * 0.19f, h * 0.56f)
            cubicTo(w * 0.20f, h * 0.75f, w * 0.37f, h * 0.87f, w * 0.57f, h * 0.85f)
            cubicTo(w * 0.70f, h * 0.84f, w * 0.80f, h * 0.76f, w * 0.84f, h * 0.65f)
            cubicTo(w * 0.72f, h * 0.68f, w * 0.58f, h * 0.63f, w * 0.51f, h * 0.52f)
            cubicTo(w * 0.44f, h * 0.40f, w * 0.47f, h * 0.25f, w * 0.56f, h * 0.16f)
            close()
        }
        drawPath(path = moonPath, color = tint.copy(alpha = 0.20f))
        drawPath(path = moonPath, color = tint, style = stroke)
    }
}

/**
 * Subtle right chevron icon indicating row tap-to-edit affordance.
 */
@Composable
fun ChevronRightIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.36f, h * 0.22f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.78f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
