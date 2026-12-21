package com.spark.app.core.designsystem.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.core.celebration.CelebrationEvent
import com.spark.app.core.designsystem.FontDisplay
import com.spark.app.core.designsystem.SparkColors
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.domain.engine.WeeklyChestReward
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reusable in-window full-screen Celebration Overlay built strictly on Compose Foundation & Animation
 * (zero Material 3, zero Android Dialog, zero orange).
 *
 * Displays Rank-Up, Achievement Level-Up, Project Clear, and Weekly Reward Chest celebrations
 * with radial burst particles, emblem pop-in animation, and sequential queue continuation.
 */
@Composable
fun CelebrationOverlay(
    event: CelebrationEvent?,
    remainingCount: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    var renderedEvent by remember { mutableStateOf<CelebrationEvent?>(null) }

    if (event != null) {
        renderedEvent = event
    }

    BackHandler(enabled = event != null) {
        onDismiss()
    }

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(animationSpec = tween(durationMillis = 220)),
        exit = fadeOut(animationSpec = tween(durationMillis = 180)),
        modifier = modifier.fillMaxSize(),
    ) {
        DisposableEffect(Unit) {
            onDispose {
                if (event == null) {
                    renderedEvent = null
                }
            }
        }

        val current = renderedEvent ?: return@AnimatedVisibility
        val presentation = remember(current, colors) {
            presentationFor(current, colors)
        }

        val burstProgress = remember(current.id) { Animatable(0f) }
        val emblemScale = remember(current.id) { Animatable(0.62f) }

        LaunchedEffect(current.id) {
            burstProgress.snapTo(0f)
            emblemScale.snapTo(0.62f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            )
        }
        LaunchedEffect(current.id) {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgCanvas.copy(alpha = 0.88f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.90f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
                        ),
                        exit = scaleOut(
                            targetScale = 0.94f,
                            animationSpec = tween(durationMillis = 160),
                        ),
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // Hero emblem with animated radial particle burst
                Box(
                    modifier = Modifier.size(196.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CelebrationBurstCanvas(
                        progress = burstProgress.value,
                        primaryColor = presentation.accentColor,
                        secondaryColor = presentation.secondaryColor,
                        modifier = Modifier.fillMaxSize(),
                    )
                    CelebrationHeroEmblem(
                        event = current,
                        accentColor = presentation.accentColor,
                        secondaryColor = presentation.secondaryColor,
                        size = (108f * emblemScale.value).dp,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Category badge pill
                val pillShape = RoundedCornerShape(SparkTheme.radii.pill)
                Box(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(presentation.accentColor.copy(alpha = 0.16f))
                        .border(
                            width = 1.dp,
                            color = presentation.accentColor.copy(alpha = 0.45f),
                            shape = pillShape,
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    BasicText(
                        text = presentation.categoryBadge,
                        style = SparkTheme.typography.sectionOverline.copy(
                            color = presentation.accentColor,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Hero title
                BasicText(
                    text = presentation.title,
                    style = SparkTheme.typography.displayLarge.copy(
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    ),
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Descriptive subtitle
                BasicText(
                    text = presentation.subtitle,
                    style = SparkTheme.typography.bodyMedium.copy(
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp),
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Reward highlight card
                val rewardShape = RoundedCornerShape(SparkTheme.radii.compactCard)
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .clip(rewardShape)
                        .background(colors.surfaceFeatured)
                        .border(
                            width = 1.5.dp,
                            color = presentation.accentColor.copy(alpha = 0.55f),
                            shape = rewardShape,
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    BasicText(
                        text = presentation.rewardHeadline,
                        style = SparkTheme.typography.ctaLabel.copy(
                            color = presentation.rewardColor,
                            textAlign = TextAlign.Center,
                        ),
                    )
                    if (presentation.rewardDetail != null) {
                        BasicText(
                            text = presentation.rewardDetail,
                            style = SparkTheme.typography.bodySmall.copy(
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                PrimaryPillButton(
                    text = if (remainingCount > 0) "Next" else "Continue",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(0.84f),
                )

                if (remainingCount > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    BasicText(
                        text = "+$remainingCount more unlocked",
                        style = SparkTheme.typography.bodySmall.copy(
                            color = colors.textSecondary,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        ),
                    )
                }
            }
        }
    }
}

private data class CelebrationPresentation(
    val categoryBadge: String,
    val title: String,
    val subtitle: String,
    val rewardHeadline: String,
    val rewardDetail: String?,
    val accentColor: Color,
    val secondaryColor: Color,
    val rewardColor: Color,
)

private fun presentationFor(
    event: CelebrationEvent,
    colors: SparkColors,
): CelebrationPresentation = when (event) {
    is CelebrationEvent.RankUp -> CelebrationPresentation(
        categoryBadge = "RANK UP",
        title = event.newTitle,
        subtitle = "Promoted from Rank ${event.previousRank} to Rank ${event.newRank}",
        rewardHeadline = "Rank ${event.newRank} Unlocked",
        rewardDetail = event.xpAdded?.takeIf { it > 0L }?.let { "+$it XP earned" },
        accentColor = colors.semanticXp,
        secondaryColor = colors.accentPrimaryGlow,
        rewardColor = colors.semanticXp,
    )

    is CelebrationEvent.AchievementLevelUp -> CelebrationPresentation(
        categoryBadge = "ACHIEVEMENT LEVEL UP",
        title = event.title,
        subtitle = if (event.newLevel >= 8) {
            "Mastered to maximum Level 8!"
        } else {
            "Upgraded from Level ${event.previousLevel} to Level ${event.newLevel}"
        },
        rewardHeadline = "+${event.xpAwarded} XP",
        rewardDetail = "Tier ${event.newLevel} / 8 unlocked",
        accentColor = colors.semanticMastery,
        secondaryColor = colors.accentPrimary,
        rewardColor = colors.semanticMastery,
    )

    is CelebrationEvent.ProjectClear -> CelebrationPresentation(
        categoryBadge = "PROJECT CLEARED",
        title = event.projectTitle,
        subtitle = "Every task finished — clean sweep!",
        rewardHeadline = "+${event.bonusXp} XP Clear Bonus",
        rewardDetail = if (event.totalXpEarned > event.bonusXp) {
            "+${event.totalXpEarned} total XP awarded"
        } else {
            null
        },
        accentColor = colors.semanticMastery,
        secondaryColor = colors.accentPrimaryGlow,
        rewardColor = colors.semanticMastery,
    )

    is CelebrationEvent.WeeklyChest -> when (val reward = event.reward) {
        is WeeklyChestReward.XpReward -> CelebrationPresentation(
            categoryBadge = "WEEKLY CHEST",
            title = "Chest Opened!",
            subtitle = "All 3 weekly quests completed",
            rewardHeadline = "+${if (event.xpApplied > 0L) event.xpApplied else reward.xp.toLong()} XP",
            rewardDetail = "Bonus Rank XP added to your profile",
            accentColor = colors.semanticXp,
            secondaryColor = colors.accentPrimaryGlow,
            rewardColor = colors.semanticXp,
        )

        is WeeklyChestReward.MainFreezeReward -> CelebrationPresentation(
            categoryBadge = "WEEKLY CHEST",
            title = "Chest Opened!",
            subtitle = "Streak protection secured for the week ahead",
            rewardHeadline = "+${reward.freezesAdded} Main Freeze",
            rewardDetail = "Stored in your Main Freeze Wallet",
            accentColor = colors.accentPrimary,
            secondaryColor = colors.semanticXp,
            rewardColor = colors.accentPrimaryGlow,
        )

        is WeeklyChestReward.XpBoosterOverflowReward -> CelebrationPresentation(
            categoryBadge = "FREEZE OVERFLOW BONUS",
            title = "2x XP Booster!",
            subtitle = "Main Freeze Wallet is full (3/3), so your freeze converted into double XP",
            rewardHeadline = "${reward.durationHours}h 2x XP Active",
            rewardDetail = "All eligible XP doubled for the next ${reward.durationHours} hours",
            accentColor = colors.accentPrimaryGlow,
            secondaryColor = colors.semanticXp,
            rewardColor = colors.accentPrimaryGlow,
        )
    }
}

@Composable
private fun CelebrationBurstCanvas(
    progress: Float,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
) {
    val white = SparkTheme.colors.textPrimary
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension * 0.48f

        // Expanding glow ring
        val ringAlpha = (1f - progress).coerceIn(0f, 1f) * 0.55f
        val ringRadius = maxRadius * (0.32f + 0.68f * progress)
        if (ringAlpha > 0.01f) {
            drawCircle(
                color = primaryColor.copy(alpha = ringAlpha),
                radius = ringRadius,
                center = center,
                style = Stroke(width = (3.5.dp.toPx() * (1f - progress * 0.6f)).coerceAtLeast(1f)),
            )
        }

        // 14 radial sparkles in approved Midnight Ink accents (zero orange)
        val particleCount = 14
        val particleAlpha = (1f - (progress * 1.15f - 0.15f).coerceIn(0f, 1f))
        if (particleAlpha > 0.01f) {
            for (i in 0 until particleCount) {
                val angle = (i.toDouble() / particleCount.toDouble()) * (2.0 * PI) - PI / 2.0
                val isMajor = i % 2 == 0
                val distFactor = if (isMajor) 0.94f else 0.72f
                val radius = maxRadius * (0.28f + distFactor * 0.72f * progress)
                val px = center.x + (cos(angle) * radius).toFloat()
                val py = center.y + (sin(angle) * radius).toFloat()
                val particleColor = when (i % 3) {
                    0 -> primaryColor
                    1 -> secondaryColor
                    else -> white
                }
                val dotRadius = if (isMajor) 4.dp.toPx() else 2.6.dp.toPx()
                drawCircle(
                    color = particleColor.copy(alpha = particleAlpha),
                    radius = dotRadius * (1f - progress * 0.35f),
                    center = Offset(px, py),
                )
            }
        }
    }
}

@Composable
private fun CelebrationHeroEmblem(
    event: CelebrationEvent,
    accentColor: Color,
    secondaryColor: Color,
    size: Dp,
) {
    val colors = SparkTheme.colors
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val radius = minOf(w, h) * 0.45f

            // Pointy-top hexagon backdrop
            val hexPath = Path().apply {
                for (i in 0 until 6) {
                    val angle = (PI / 3.0) * i - PI / 2.0
                    val x = cx + (radius * cos(angle)).toFloat()
                    val y = cy + (radius * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(path = hexPath, color = colors.surfaceFeatured)
            drawPath(
                path = hexPath,
                color = accentColor.copy(alpha = 0.24f),
            )
            drawPath(
                path = hexPath,
                color = accentColor,
                style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round),
            )

            // Inner motif for non-numeric emblems
            when (event) {
                is CelebrationEvent.ProjectClear -> {
                    val checkPath = Path().apply {
                        moveTo(w * 0.33f, h * 0.51f)
                        lineTo(w * 0.45f, h * 0.63f)
                        lineTo(w * 0.68f, h * 0.38f)
                    }
                    drawPath(
                        path = checkPath,
                        color = colors.textPrimary,
                        style = Stroke(
                            width = 5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }

                is CelebrationEvent.WeeklyChest -> {
                    if (event.reward is WeeklyChestReward.XpBoosterOverflowReward) {
                        val bolt = Path().apply {
                            moveTo(w * 0.54f, h * 0.27f)
                            lineTo(w * 0.36f, h * 0.53f)
                            lineTo(w * 0.50f, h * 0.53f)
                            lineTo(w * 0.45f, h * 0.73f)
                            lineTo(w * 0.65f, h * 0.46f)
                            lineTo(w * 0.51f, h * 0.46f)
                            close()
                        }
                        drawPath(path = bolt, color = colors.textPrimary)
                    } else {
                        // Crisp chest silhouette
                        drawRoundRect(
                            color = secondaryColor.copy(alpha = 0.35f),
                            topLeft = Offset(w * 0.28f, h * 0.36f),
                            size = Size(w * 0.44f, h * 0.30f),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        )
                        drawRoundRect(
                            color = colors.textPrimary,
                            topLeft = Offset(w * 0.28f, h * 0.36f),
                            size = Size(w * 0.44f, h * 0.30f),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            style = Stroke(width = 2.6.dp.toPx()),
                        )
                        drawLine(
                            color = colors.textPrimary,
                            start = Offset(w * 0.28f, h * 0.48f),
                            end = Offset(w * 0.72f, h * 0.48f),
                            strokeWidth = 2.4.dp.toPx(),
                        )
                        drawCircle(
                            color = accentColor,
                            radius = 4.dp.toPx(),
                            center = Offset(cx, h * 0.50f),
                        )
                    }
                }

                is CelebrationEvent.RankUp,
                is CelebrationEvent.AchievementLevelUp,
                -> Unit
            }
        }

        when (event) {
            is CelebrationEvent.RankUp -> {
                BasicText(
                    text = "${event.newRank}",
                    style = SparkTheme.typography.displayLarge.copy(
                        fontFamily = FontDisplay,
                        fontSize = 36.sp,
                        lineHeight = 40.sp,
                        color = colors.textPrimary,
                    ),
                )
            }

            is CelebrationEvent.AchievementLevelUp -> {
                BasicText(
                    text = "L${event.newLevel}",
                    style = SparkTheme.typography.displayLarge.copy(
                        fontFamily = FontDisplay,
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        color = colors.textPrimary,
                    ),
                )
            }

            is CelebrationEvent.ProjectClear,
            is CelebrationEvent.WeeklyChest,
            -> Unit
        }
    }
}
