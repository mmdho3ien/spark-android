package com.spark.app.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp

/**
 * Modular mood states for the Spark Purple Flame character.
 * Strictly lavender/purple/white spectrum (zero orange).
 */
enum class FlameMood(val displayName: String) {
    MORNING_CALM("Morning Calm"),
    MIDDAY_FROWN("Midday Frown"),
    EVENING_ANNOYED("Evening Annoyed"),
    NIGHT_CRITICAL("Night Critical"),
    SPARK_SECURED("Spark Secured"),
    BLAZE_ACTIVE("Blaze Active"),
}

private val FlameLavenderBright = Color(0xFF9C7CFF)
private val FlameLavenderGlow = Color(0xFFC4B0FF)
private val FlameLavenderMidday = Color(0xFF7D63CC)
private val FlamePurpleEvening = Color(0xFF5E42B5)
private val FlameVioletNight = Color(0xFF472E96)
private val FlameCoreWhite = Color(0xFFF5F6FA)
private val FlamePupilDark = Color(0xFF0B0B14)

/**
 * Standalone modular Purple Flame mascot rendered with custom Compose Canvas vector paths.
 * Isolated so artwork can be upgraded in future iterations without touching calling screens.
 */
@Composable
fun SparkMascot(
    mood: FlameMood,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val targetBodyColor = when (mood) {
        FlameMood.MORNING_CALM -> FlameLavenderBright
        FlameMood.MIDDAY_FROWN -> FlameLavenderMidday
        FlameMood.EVENING_ANNOYED -> FlamePurpleEvening
        FlameMood.NIGHT_CRITICAL -> FlameVioletNight
        FlameMood.SPARK_SECURED -> FlameLavenderBright
        FlameMood.BLAZE_ACTIVE -> FlameLavenderBright
    }

    val targetCoreColor = when (mood) {
        FlameMood.MORNING_CALM -> FlameLavenderGlow.copy(alpha = 0.52f)
        FlameMood.MIDDAY_FROWN -> FlameLavenderBright.copy(alpha = 0.30f)
        FlameMood.EVENING_ANNOYED -> FlameLavenderMidday.copy(alpha = 0.28f)
        FlameMood.NIGHT_CRITICAL -> FlamePurpleEvening.copy(alpha = 0.34f)
        FlameMood.SPARK_SECURED -> FlameCoreWhite.copy(alpha = 0.90f)
        FlameMood.BLAZE_ACTIVE -> FlameCoreWhite.copy(alpha = 0.96f)
    }

    val targetScale = when (mood) {
        FlameMood.NIGHT_CRITICAL -> 0.80f
        FlameMood.EVENING_ANNOYED -> 0.94f
        FlameMood.BLAZE_ACTIVE -> 1.06f
        else -> 1.0f
    }

    val bodyColor by animateColorAsState(
        targetValue = targetBodyColor,
        animationSpec = tween(durationMillis = 260),
        label = "mascotBodyColor",
    )
    val coreColor by animateColorAsState(
        targetValue = targetCoreColor,
        animationSpec = tween(durationMillis = 260),
        label = "mascotCoreColor",
    )
    val bodyScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "mascotBodyScale",
    )

    // Subtle micro-jitter for NIGHT_CRITICAL urgency
    val jitterX: Float
    val jitterY: Float
    if (mood == FlameMood.NIGHT_CRITICAL) {
        val jitterTransition = rememberInfiniteTransition(label = "nightCriticalJitter")
        val jx by jitterTransition.animateFloat(
            initialValue = -1.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 75, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "jitterX",
        )
        val jy by jitterTransition.animateFloat(
            initialValue = -1.0f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 95, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "jitterY",
        )
        jitterX = jx
        jitterY = jy
    } else {
        jitterX = 0f
        jitterY = 0f
    }

    // Gentle breathing aura pulse for BLAZE_ACTIVE
    val blazePulse: Float = if (mood == FlameMood.BLAZE_ACTIVE) {
        val pulseTransition = rememberInfiniteTransition(label = "blazeAuraPulse")
        val p by pulseTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "blazePulse",
        )
        p
    } else {
        1f
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Spark mascot: ${mood.displayName}" },
    ) {
        val w = this.size.width
        val h = this.size.height
        val jitterPxX = jitterX * (w / 100f)
        val jitterPxY = jitterY * (h / 100f)

        // Outer radiant aura for BLAZE_ACTIVE and subtle glow for SPARK_SECURED
        if (mood == FlameMood.BLAZE_ACTIVE) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FlameCoreWhite.copy(alpha = 0.34f),
                        FlameLavenderGlow.copy(alpha = 0.28f),
                        FlameLavenderBright.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.50f, h * 0.56f),
                    radius = w * 0.52f * blazePulse,
                ),
                radius = w * 0.52f * blazePulse,
                center = Offset(w * 0.50f, h * 0.56f),
            )
        } else if (mood == FlameMood.SPARK_SECURED) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FlameLavenderGlow.copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.50f, h * 0.58f),
                    radius = w * 0.44f,
                ),
                radius = w * 0.44f,
                center = Offset(w * 0.50f, h * 0.58f),
            )
        }

        withTransform({
            translate(left = jitterPxX, top = jitterPxY)
            scale(
                scaleX = bodyScale,
                scaleY = bodyScale,
                pivot = Offset(w * 0.50f, h * 0.86f),
            )
        }) {
            // Secondary outer blaze silhouette halo
            if (mood == FlameMood.BLAZE_ACTIVE) {
                val auraPath = buildFlamePath(
                    w = w,
                    h = h,
                    topY = 0.04f,
                    widthSpread = 1.12f,
                )
                drawPath(
                    path = auraPath,
                    color = FlameLavenderGlow.copy(alpha = 0.42f),
                )
            }

            // Primary geometric flame silhouette
            val widthSpread = when (mood) {
                FlameMood.EVENING_ANNOYED -> 0.93f
                FlameMood.NIGHT_CRITICAL -> 0.88f
                FlameMood.BLAZE_ACTIVE -> 1.03f
                else -> 1.0f
            }
            val mainFlamePath = buildFlamePath(
                w = w,
                h = h,
                topY = 0.10f,
                widthSpread = widthSpread,
            )
            drawPath(
                path = mainFlamePath,
                color = bodyColor,
            )

            // Inner core teardrop highlight
            val corePath = buildInnerCorePath(
                w = w,
                h = h,
                brightCore = mood == FlameMood.SPARK_SECURED || mood == FlameMood.BLAZE_ACTIVE,
            )
            drawPath(
                path = corePath,
                color = coreColor,
            )

            // Expressive high-contrast eyes
            drawMascotEyes(
                w = w,
                h = h,
                mood = mood,
                bodyColor = bodyColor,
            )

            // Radiant 4-point lavender-white sparkles for BLAZE_ACTIVE
            if (mood == FlameMood.BLAZE_ACTIVE) {
                drawFourPointSparkle(
                    center = Offset(w * 0.18f, h * 0.24f),
                    radius = w * 0.065f * blazePulse,
                    color = FlameCoreWhite,
                )
                drawFourPointSparkle(
                    center = Offset(w * 0.84f, h * 0.28f),
                    radius = w * 0.055f * (2f - blazePulse),
                    color = FlameLavenderGlow,
                )
            }
        }
    }
}

private fun buildFlamePath(
    w: Float,
    h: Float,
    topY: Float,
    widthSpread: Float,
): Path {
    val cx = w * 0.50f
    fun x(offsetFromCenter: Float): Float = cx + (offsetFromCenter * widthSpread * w)

    return Path().apply {
        // Peak tip slightly curved for lively organic silhouette
        moveTo(x(0.02f), h * topY)
        // Right shoulder & side lick
        cubicTo(
            x(0.16f), h * (topY + 0.14f),
            x(0.24f), h * 0.30f,
            x(0.21f), h * 0.42f,
        )
        cubicTo(
            x(0.28f), h * 0.35f,
            x(0.35f), h * 0.41f,
            x(0.35f), h * 0.57f,
        )
        // Rounded right base
        cubicTo(
            x(0.35f), h * 0.78f,
            x(0.20f), h * 0.90f,
            x(0.00f), h * 0.90f,
        )
        // Rounded left base
        cubicTo(
            x(-0.20f), h * 0.90f,
            x(-0.35f), h * 0.78f,
            x(-0.35f), h * 0.57f,
        )
        // Left shoulder & upper sweep back to tip
        cubicTo(
            x(-0.35f), h * 0.40f,
            x(-0.24f), h * 0.30f,
            x(-0.18f), h * 0.38f,
        )
        cubicTo(
            x(-0.20f), h * 0.24f,
            x(-0.08f), h * (topY + 0.08f),
            x(0.02f), h * topY,
        )
        close()
    }
}

private fun buildInnerCorePath(
    w: Float,
    h: Float,
    brightCore: Boolean,
): Path {
    val top = if (brightCore) 0.36f else 0.43f
    val halfW = if (brightCore) 0.20f else 0.17f
    return Path().apply {
        moveTo(w * 0.50f, h * top)
        cubicTo(
            w * (0.50f + halfW * 0.85f), h * (top + 0.14f),
            w * (0.50f + halfW), h * 0.72f,
            w * 0.50f, h * 0.84f,
        )
        cubicTo(
            w * (0.50f - halfW), h * 0.72f,
            w * (0.50f - halfW * 0.85f), h * (top + 0.14f),
            w * 0.50f, h * top,
        )
        close()
    }
}

private fun DrawScope.drawMascotEyes(
    w: Float,
    h: Float,
    mood: FlameMood,
    bodyColor: Color,
) {
    val eyeY = h * 0.58f
    val leftEyeX = w * 0.39f
    val rightEyeX = w * 0.61f

    val eyeWidth = w * 0.165f
    val eyeHeight = when (mood) {
        FlameMood.EVENING_ANNOYED -> h * 0.17f
        FlameMood.NIGHT_CRITICAL -> h * 0.16f
        FlameMood.BLAZE_ACTIVE -> h * 0.21f
        else -> h * 0.20f
    }

    // White sclera ovals
    drawOval(
        color = FlameCoreWhite,
        topLeft = Offset(leftEyeX - eyeWidth / 2f, eyeY - eyeHeight / 2f),
        size = Size(eyeWidth, eyeHeight),
    )
    drawOval(
        color = FlameCoreWhite,
        topLeft = Offset(rightEyeX - eyeWidth / 2f, eyeY - eyeHeight / 2f),
        size = Size(eyeWidth, eyeHeight),
    )

    // Pupils
    val pupilRadius = when (mood) {
        FlameMood.NIGHT_CRITICAL -> w * 0.036f
        FlameMood.BLAZE_ACTIVE -> w * 0.048f
        else -> w * 0.044f
    }
    val pupilOffsetY = when (mood) {
        FlameMood.MIDDAY_FROWN -> h * 0.012f
        FlameMood.EVENING_ANNOYED -> h * 0.008f
        FlameMood.NIGHT_CRITICAL -> h * 0.006f
        else -> 0f
    }
    val leftPupilCenter = Offset(leftEyeX + w * 0.008f, eyeY + pupilOffsetY)
    val rightPupilCenter = Offset(rightEyeX - w * 0.008f, eyeY + pupilOffsetY)

    drawCircle(color = FlamePupilDark, radius = pupilRadius, center = leftPupilCenter)
    drawCircle(color = FlamePupilDark, radius = pupilRadius, center = rightPupilCenter)

    // Crisp specular catchlights for friendly / energized states
    if (mood == FlameMood.MORNING_CALM || mood == FlameMood.SPARK_SECURED || mood == FlameMood.BLAZE_ACTIVE) {
        val glintRadius = w * 0.015f
        drawCircle(
            color = FlameCoreWhite,
            radius = glintRadius,
            center = Offset(leftPupilCenter.x - pupilRadius * 0.35f, leftPupilCenter.y - pupilRadius * 0.35f),
        )
        drawCircle(
            color = FlameCoreWhite,
            radius = glintRadius,
            center = Offset(rightPupilCenter.x - pupilRadius * 0.35f, rightPupilCenter.y - pupilRadius * 0.35f),
        )
    }

    // Mood-specific eyelids / brows / cheerful cheeks
    when (mood) {
        FlameMood.MORNING_CALM -> {
            // Relaxed open eyes — no heavy lids needed
        }

        FlameMood.MIDDAY_FROWN -> {
            // Slightly lowered flat-angled upper lids
            val lidStroke = w * 0.036f
            drawLine(
                color = bodyColor,
                start = Offset(leftEyeX - eyeWidth * 0.62f, eyeY - eyeHeight * 0.42f),
                end = Offset(leftEyeX + eyeWidth * 0.58f, eyeY - eyeHeight * 0.28f),
                strokeWidth = lidStroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = bodyColor,
                start = Offset(rightEyeX - eyeWidth * 0.58f, eyeY - eyeHeight * 0.28f),
                end = Offset(rightEyeX + eyeWidth * 0.62f, eyeY - eyeHeight * 0.42f),
                strokeWidth = lidStroke,
                cap = StrokeCap.Round,
            )
        }

        FlameMood.EVENING_ANNOYED -> {
            // Sharp V-angled furrowed lids
            val lidStroke = w * 0.052f
            drawLine(
                color = bodyColor,
                start = Offset(leftEyeX - eyeWidth * 0.65f, eyeY - eyeHeight * 0.50f),
                end = Offset(leftEyeX + eyeWidth * 0.60f, eyeY - eyeHeight * 0.14f),
                strokeWidth = lidStroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = bodyColor,
                start = Offset(rightEyeX - eyeWidth * 0.60f, eyeY - eyeHeight * 0.14f),
                end = Offset(rightEyeX + eyeWidth * 0.65f, eyeY - eyeHeight * 0.50f),
                strokeWidth = lidStroke,
                cap = StrokeCap.Round,
            )
        }

        FlameMood.NIGHT_CRITICAL -> {
            // Urgent glare: steep angled brows + subtle dark inner brow lines
            val lidStroke = w * 0.056f
            drawLine(
                color = bodyColor,
                start = Offset(leftEyeX - eyeWidth * 0.65f, eyeY - eyeHeight * 0.54f),
                end = Offset(leftEyeX + eyeWidth * 0.60f, eyeY - eyeHeight * 0.08f),
                strokeWidth = lidStroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = bodyColor,
                start = Offset(rightEyeX - eyeWidth * 0.60f, eyeY - eyeHeight * 0.08f),
                end = Offset(rightEyeX + eyeWidth * 0.65f, eyeY - eyeHeight * 0.54f),
                strokeWidth = lidStroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = FlamePupilDark,
                start = Offset(leftEyeX - eyeWidth * 0.52f, eyeY - eyeHeight * 0.52f),
                end = Offset(leftEyeX + eyeWidth * 0.48f, eyeY - eyeHeight * 0.16f),
                strokeWidth = w * 0.024f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = FlamePupilDark,
                start = Offset(rightEyeX - eyeWidth * 0.48f, eyeY - eyeHeight * 0.16f),
                end = Offset(rightEyeX + eyeWidth * 0.52f, eyeY - eyeHeight * 0.52f),
                strokeWidth = w * 0.024f,
                cap = StrokeCap.Round,
            )
        }

        FlameMood.SPARK_SECURED -> {
            // Cheerful bottom-cheek lift under the eyes
            val cheekRadiusX = eyeWidth * 0.55f
            val cheekRadiusY = eyeHeight * 0.34f
            drawOval(
                color = bodyColor,
                topLeft = Offset(leftEyeX - cheekRadiusX, eyeY + eyeHeight * 0.32f),
                size = Size(cheekRadiusX * 2f, cheekRadiusY * 2f),
            )
            drawOval(
                color = bodyColor,
                topLeft = Offset(rightEyeX - cheekRadiusX, eyeY + eyeHeight * 0.32f),
                size = Size(cheekRadiusX * 2f, cheekRadiusY * 2f),
            )
        }

        FlameMood.BLAZE_ACTIVE -> {
            // Energized cheerful bottom-cheek lift + bright expressive eyes
            val cheekRadiusX = eyeWidth * 0.54f
            val cheekRadiusY = eyeHeight * 0.30f
            drawOval(
                color = bodyColor,
                topLeft = Offset(leftEyeX - cheekRadiusX, eyeY + eyeHeight * 0.34f),
                size = Size(cheekRadiusX * 2f, cheekRadiusY * 2f),
            )
            drawOval(
                color = bodyColor,
                topLeft = Offset(rightEyeX - cheekRadiusX, eyeY + eyeHeight * 0.34f),
                size = Size(cheekRadiusX * 2f, cheekRadiusY * 2f),
            )
        }
    }
}

private fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.4f, center.y - inner * 0.4f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.4f, center.y + inner * 0.4f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.4f, center.y + inner * 0.4f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.4f, center.y - inner * 0.4f, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}
