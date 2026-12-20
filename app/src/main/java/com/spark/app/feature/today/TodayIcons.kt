package com.spark.app.feature.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
