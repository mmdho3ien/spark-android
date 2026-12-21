package com.spark.app.core.designsystem.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.core.celebration.CelebrationEvent
import com.spark.app.core.designsystem.FontDisplay
import com.spark.app.core.designsystem.SparkColors
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.tabular
import com.spark.app.domain.engine.WeeklyChestReward
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed in-window Celebration Overlay built strictly on Compose Foundation & Animation
 * (zero Material 3, zero Android Dialog, strictly zero orange).
 *
 * - `RankUp` & `WeeklyChest`: full-bleed Electric Lavender (`#8A66FF`) canvas with `#0B0B14` + `#F5F6FA`
 *   bold two-tone display typography.
 * - `ProjectClear` & `AchievementLevelUp`: full-bleed Deep Electric Lavender (`#4F34B8`) canvas with
 *   Emerald (`#2CE59B`) + `#F5F6FA` bold two-tone display typography.
 *
 * Uses GPU-accelerated `graphicsLayer` scaling (no dp layout thrashing), `verticalScroll` safety for
 * compact screens and large fonts, automatic `"1 of N"` batch queue tracking, and a single tactile
 * white [PrimaryPillButton] pinned cleanly above navigation bar insets.
 */
@Composable
fun CelebrationOverlay(
    event: CelebrationEvent?,
    remainingCount: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii

    var renderedEvent by remember { mutableStateOf<CelebrationEvent?>(null) }
    var batchTotal by remember { mutableIntStateOf(0) }

    if (event != null) {
        renderedEvent = event
        val activeTotal = 1 + remainingCount.coerceAtLeast(0)
        if (activeTotal > batchTotal) {
            batchTotal = activeTotal
        }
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
                    batchTotal = 0
                }
            }
        }

        val current = renderedEvent ?: return@AnimatedVisibility
        val presentation = remember(current, colors) {
            presentationFor(current, colors)
        }

        val burstProgress = remember(current.id) { Animatable(0f) }
        val emblemScale = remember(current.id) { Animatable(0.58f) }
        val contentScale = remember(current.id) { Animatable(0.94f) }

        LaunchedEffect(current.id) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            )
        }
        LaunchedEffect(current.id) {
            emblemScale.snapTo(0.58f)
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f),
            )
        }
        LaunchedEffect(current.id) {
            contentScale.snapTo(0.94f)
            contentScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.74f, stiffness = 460f),
            )
        }

        val safeRemaining = remainingCount.coerceAtLeast(0)
        val queuePosition = (batchTotal - safeRemaining).coerceIn(1, batchTotal.coerceAtLeast(1))
        val showQueueCounter = batchTotal > 1

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(presentation.canvasColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            // Subtle full-bleed radial ambient glow (strictly lavender / emerald spectrum)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val glowCenter = Offset(size.width * 0.5f, size.height * 0.34f)
                val glowRadius = size.maxDimension * 0.58f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            presentation.ambientGlowColor,
                            Color.Transparent,
                        ),
                        center = glowCenter,
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = glowCenter,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.screenHorizontal, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Optional top queue counter ("1 of N")
                if (showQueueCounter) {
                    val counterShape = RoundedCornerShape(radii.pill)
                    Box(
                        modifier = Modifier
                            .clip(counterShape)
                            .background(colors.bgCanvas.copy(alpha = 0.22f))
                            .border(
                                width = 1.dp,
                                color = colors.textPrimary.copy(alpha = 0.22f),
                                shape = counterShape,
                            )
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        BasicText(
                            text = "$queuePosition of $batchTotal",
                            style = typography.sectionOverline.tabular().copy(
                                color = colors.textPrimary,
                            ),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Centered hero region with verticalScroll safety for small screens & large fonts
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .graphicsLayer {
                                scaleX = contentScale.value
                                scaleY = contentScale.value
                            }
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        // Hero emblem with GPU-scaled spring pop & radial particle burst
                        Box(
                            modifier = Modifier.size(204.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CelebrationBurstCanvas(
                                progress = burstProgress.value,
                                primaryColor = presentation.burstPrimaryColor,
                                secondaryColor = presentation.burstSecondaryColor,
                                tertiaryColor = presentation.burstTertiaryColor,
                                modifier = Modifier.fillMaxSize(),
                            )
                            CelebrationHeroEmblem(
                                event = current,
                                strokeColor = presentation.emblemStrokeColor,
                                innerAccentColor = presentation.emblemAccentColor,
                                size = 112.dp,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = emblemScale.value
                                    scaleY = emblemScale.value
                                },
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Compact category badge pill
                        val badgeShape = RoundedCornerShape(radii.pill)
                        Box(
                            modifier = Modifier
                                .clip(badgeShape)
                                .background(presentation.badgeContainerColor)
                                .border(
                                    width = 1.dp,
                                    color = presentation.badgeBorderColor,
                                    shape = badgeShape,
                                )
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            BasicText(
                                text = presentation.categoryBadge,
                                style = typography.sectionOverline.copy(
                                    color = presentation.badgeTextColor,
                                ),
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // High-contrast bold two-tone DisplayLarge headline
                        BasicText(
                            text = presentation.headlineLead,
                            style = typography.displayLarge.copy(
                                color = presentation.headlineLeadColor,
                                textAlign = TextAlign.Center,
                            ),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        BasicText(
                            text = presentation.headlineHighlight,
                            style = typography.displayLarge.copy(
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center,
                            ),
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Concise subtitle
                        BasicText(
                            text = presentation.subtitle,
                            style = typography.bodyMedium.copy(
                                color = presentation.subtitleColor,
                                textAlign = TextAlign.Center,
                            ),
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .padding(horizontal = 8.dp),
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // Compact high-contrast reward pill
                        val rewardPillShape = RoundedCornerShape(radii.pill)
                        Column(
                            modifier = Modifier
                                .clip(rewardPillShape)
                                .background(presentation.rewardPillBg)
                                .border(
                                    width = 1.dp,
                                    color = presentation.rewardPillBorder,
                                    shape = rewardPillShape,
                                )
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            BasicText(
                                text = presentation.rewardHeadline,
                                style = typography.titleMedium.tabular().copy(
                                    fontFamily = FontDisplay,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = presentation.rewardHeadlineColor,
                                    textAlign = TextAlign.Center,
                                ),
                            )
                            if (presentation.rewardDetail != null) {
                                BasicText(
                                    text = presentation.rewardDetail,
                                    style = typography.bodySmall.tabular().copy(
                                        color = colors.textPrimary.copy(alpha = 0.84f),
                                        textAlign = TextAlign.Center,
                                    ),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Single full-width tactile white PrimaryPillButton pinned cleanly at the bottom
                PrimaryPillButton(
                    text = if (safeRemaining > 0) "Next" else presentation.primaryCtaLabel,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private data class CelebrationPresentation(
    val canvasColor: Color,
    val ambientGlowColor: Color,
    val categoryBadge: String,
    val badgeContainerColor: Color,
    val badgeBorderColor: Color,
    val badgeTextColor: Color,
    val headlineLead: String,
    val headlineLeadColor: Color,
    val headlineHighlight: String,
    val subtitle: String,
    val subtitleColor: Color,
    val rewardHeadline: String,
    val rewardDetail: String?,
    val rewardPillBg: Color,
    val rewardPillBorder: Color,
    val rewardHeadlineColor: Color,
    val emblemStrokeColor: Color,
    val emblemAccentColor: Color,
    val burstPrimaryColor: Color,
    val burstSecondaryColor: Color,
    val burstTertiaryColor: Color,
    val primaryCtaLabel: String,
)

private fun presentationFor(
    event: CelebrationEvent,
    colors: SparkColors,
): CelebrationPresentation = when (event) {
    is CelebrationEvent.RankUp -> CelebrationPresentation(
        canvasColor = colors.celebrationLavender,
        ambientGlowColor = colors.accentPrimaryGlow.copy(alpha = 0.34f),
        categoryBadge = "RANK UP",
        badgeContainerColor = colors.bgCanvas.copy(alpha = 0.16f),
        badgeBorderColor = colors.bgCanvas.copy(alpha = 0.24f),
        badgeTextColor = colors.bgCanvas,
        headlineLead = "Rank ${event.newRank} Unlocked",
        headlineLeadColor = colors.bgCanvas,
        headlineHighlight = event.newTitle,
        subtitle = "Promoted from Rank ${event.previousRank} to Rank ${event.newRank}",
        subtitleColor = colors.bgCanvas.copy(alpha = 0.82f),
        rewardHeadline = event.xpAdded?.takeIf { it > 0L }?.let { "+$it XP Earned" } ?: "Rank ${event.newRank} Achieved",
        rewardDetail = "Keep your Spark streak alive",
        rewardPillBg = colors.bgCanvas.copy(alpha = 0.26f),
        rewardPillBorder = colors.bgCanvas.copy(alpha = 0.34f),
        rewardHeadlineColor = colors.textPrimary,
        emblemStrokeColor = colors.textPrimary,
        emblemAccentColor = colors.accentPrimaryGlow,
        burstPrimaryColor = colors.textPrimary,
        burstSecondaryColor = colors.accentPrimaryGlow,
        burstTertiaryColor = colors.bgCanvas.copy(alpha = 0.55f),
        primaryCtaLabel = "Continue",
    )

    is CelebrationEvent.AchievementLevelUp -> CelebrationPresentation(
        canvasColor = colors.celebrationDeepLavender,
        ambientGlowColor = colors.semanticMastery.copy(alpha = 0.20f),
        categoryBadge = "ACHIEVEMENT LEVEL UP",
        badgeContainerColor = colors.bgCanvas.copy(alpha = 0.30f),
        badgeBorderColor = colors.semanticMastery.copy(alpha = 0.45f),
        badgeTextColor = colors.semanticMastery,
        headlineLead = if (event.newLevel >= 8) "Max Level 8!" else "Level ${event.newLevel} Reached",
        headlineLeadColor = colors.semanticMastery,
        headlineHighlight = event.title,
        subtitle = if (event.newLevel >= 8) {
            "Mastered to maximum Level 8!"
        } else {
            "Upgraded from Level ${event.previousLevel} to Level ${event.newLevel}"
        },
        subtitleColor = colors.textPrimary.copy(alpha = 0.84f),
        rewardHeadline = "+${event.xpAwarded} XP",
        rewardDetail = "Tier ${event.newLevel} / 8 unlocked",
        rewardPillBg = colors.bgCanvas.copy(alpha = 0.34f),
        rewardPillBorder = colors.semanticMastery.copy(alpha = 0.45f),
        rewardHeadlineColor = colors.semanticMastery,
        emblemStrokeColor = colors.semanticMastery,
        emblemAccentColor = colors.semanticMastery,
        burstPrimaryColor = colors.semanticMastery,
        burstSecondaryColor = colors.accentPrimaryGlow,
        burstTertiaryColor = colors.textPrimary,
        primaryCtaLabel = "Continue",
    )

    is CelebrationEvent.ProjectClear -> CelebrationPresentation(
        canvasColor = colors.celebrationDeepLavender,
        ambientGlowColor = colors.semanticMastery.copy(alpha = 0.22f),
        categoryBadge = "PROJECT CLEARED",
        badgeContainerColor = colors.bgCanvas.copy(alpha = 0.30f),
        badgeBorderColor = colors.semanticMastery.copy(alpha = 0.45f),
        badgeTextColor = colors.semanticMastery,
        headlineLead = "Project Cleared!",
        headlineLeadColor = colors.semanticMastery,
        headlineHighlight = event.projectTitle,
        subtitle = "Every task finished — clean sweep!",
        subtitleColor = colors.textPrimary.copy(alpha = 0.84f),
        rewardHeadline = "+${event.bonusXp} XP Clear Bonus",
        rewardDetail = if (event.totalXpEarned > event.bonusXp) {
            "+${event.totalXpEarned} total XP awarded"
        } else {
            null
        },
        rewardPillBg = colors.bgCanvas.copy(alpha = 0.34f),
        rewardPillBorder = colors.semanticMastery.copy(alpha = 0.45f),
        rewardHeadlineColor = colors.semanticMastery,
        emblemStrokeColor = colors.semanticMastery,
        emblemAccentColor = colors.semanticMastery,
        burstPrimaryColor = colors.semanticMastery,
        burstSecondaryColor = colors.accentPrimaryGlow,
        burstTertiaryColor = colors.textPrimary,
        primaryCtaLabel = "Nice!",
    )

    is CelebrationEvent.WeeklyChest -> when (val reward = event.reward) {
        is WeeklyChestReward.XpReward -> CelebrationPresentation(
            canvasColor = colors.celebrationLavender,
            ambientGlowColor = colors.accentPrimaryGlow.copy(alpha = 0.34f),
            categoryBadge = "WEEKLY CHEST",
            badgeContainerColor = colors.bgCanvas.copy(alpha = 0.16f),
            badgeBorderColor = colors.bgCanvas.copy(alpha = 0.24f),
            badgeTextColor = colors.bgCanvas,
            headlineLead = "Weekly Chest",
            headlineLeadColor = colors.bgCanvas,
            headlineHighlight = "Opened!",
            subtitle = "All 3 weekly quests completed",
            subtitleColor = colors.bgCanvas.copy(alpha = 0.82f),
            rewardHeadline = "+${if (event.xpApplied > 0L) event.xpApplied else reward.xp.toLong()} XP",
            rewardDetail = "Bonus Rank XP added to your profile",
            rewardPillBg = colors.bgCanvas.copy(alpha = 0.26f),
            rewardPillBorder = colors.bgCanvas.copy(alpha = 0.34f),
            rewardHeadlineColor = colors.textPrimary,
            emblemStrokeColor = colors.textPrimary,
            emblemAccentColor = colors.semanticXp,
            burstPrimaryColor = colors.textPrimary,
            burstSecondaryColor = colors.accentPrimaryGlow,
            burstTertiaryColor = colors.bgCanvas.copy(alpha = 0.55f),
            primaryCtaLabel = "Nice!",
        )

        is WeeklyChestReward.MainFreezeReward -> CelebrationPresentation(
            canvasColor = colors.celebrationLavender,
            ambientGlowColor = colors.accentPrimaryGlow.copy(alpha = 0.34f),
            categoryBadge = "WEEKLY CHEST",
            badgeContainerColor = colors.bgCanvas.copy(alpha = 0.16f),
            badgeBorderColor = colors.bgCanvas.copy(alpha = 0.24f),
            badgeTextColor = colors.bgCanvas,
            headlineLead = "Streak Freeze",
            headlineLeadColor = colors.bgCanvas,
            headlineHighlight = "Secured!",
            subtitle = "Streak protection saved for the week ahead",
            subtitleColor = colors.bgCanvas.copy(alpha = 0.82f),
            rewardHeadline = "+${reward.freezesAdded} Main Freeze",
            rewardDetail = "Stored in your Main Freeze Wallet",
            rewardPillBg = colors.bgCanvas.copy(alpha = 0.26f),
            rewardPillBorder = colors.bgCanvas.copy(alpha = 0.34f),
            rewardHeadlineColor = colors.textPrimary,
            emblemStrokeColor = colors.textPrimary,
            emblemAccentColor = colors.accentPrimaryGlow,
            burstPrimaryColor = colors.textPrimary,
            burstSecondaryColor = colors.accentPrimaryGlow,
            burstTertiaryColor = colors.bgCanvas.copy(alpha = 0.55f),
            primaryCtaLabel = "Nice!",
        )

        is WeeklyChestReward.XpBoosterOverflowReward -> CelebrationPresentation(
            canvasColor = colors.celebrationLavender,
            ambientGlowColor = colors.accentPrimaryGlow.copy(alpha = 0.38f),
            categoryBadge = "FREEZE OVERFLOW BONUS",
            badgeContainerColor = colors.bgCanvas.copy(alpha = 0.16f),
            badgeBorderColor = colors.bgCanvas.copy(alpha = 0.24f),
            badgeTextColor = colors.bgCanvas,
            headlineLead = "2x XP Booster",
            headlineLeadColor = colors.bgCanvas,
            headlineHighlight = "Activated!",
            subtitle = "Main Freeze Wallet is full (3/3), so your freeze converted into double XP",
            subtitleColor = colors.bgCanvas.copy(alpha = 0.82f),
            rewardHeadline = "${reward.durationHours}h 2x XP Active",
            rewardDetail = "All eligible XP doubled for the next ${reward.durationHours} hours",
            rewardPillBg = colors.bgCanvas.copy(alpha = 0.26f),
            rewardPillBorder = colors.bgCanvas.copy(alpha = 0.34f),
            rewardHeadlineColor = colors.textPrimary,
            emblemStrokeColor = colors.textPrimary,
            emblemAccentColor = colors.accentPrimaryGlow,
            burstPrimaryColor = colors.textPrimary,
            burstSecondaryColor = colors.accentPrimaryGlow,
            burstTertiaryColor = colors.bgCanvas.copy(alpha = 0.55f),
            primaryCtaLabel = "Nice!",
        )
    }
}

@Composable
private fun CelebrationBurstCanvas(
    progress: Float,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension * 0.48f

        // Expanding ring ripple
        val ringAlpha = (1f - progress).coerceIn(0f, 1f) * 0.55f
        val ringRadius = maxRadius * (0.34f + 0.66f * progress)
        if (ringAlpha > 0.01f) {
            drawCircle(
                color = primaryColor.copy(alpha = ringAlpha),
                radius = ringRadius,
                center = center,
                style = Stroke(width = (3.5.dp.toPx() * (1f - progress * 0.6f)).coerceAtLeast(1f)),
            )
        }

        // 14 radial sparkles in approved Midnight Ink / Lavender / Emerald accents (zero orange)
        val particleCount = 14
        val particleAlpha = (1f - (progress * 1.15f - 0.15f).coerceIn(0f, 1f))
        if (particleAlpha > 0.01f) {
            for (i in 0 until particleCount) {
                val angle = (i.toDouble() / particleCount.toDouble()) * (2.0 * PI) - PI / 2.0
                val isMajor = i % 2 == 0
                val distFactor = if (isMajor) 0.94f else 0.72f
                val radius = maxRadius * (0.30f + distFactor * 0.70f * progress)
                val px = center.x + (cos(angle) * radius).toFloat()
                val py = center.y + (sin(angle) * radius).toFloat()
                val particleColor = when (i % 3) {
                    0 -> primaryColor
                    1 -> secondaryColor
                    else -> tertiaryColor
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
    strokeColor: Color,
    innerAccentColor: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val radius = minOf(w, h) * 0.45f

            // High-contrast Midnight Ink pointy-top hexagon badge
            val hexPath = Path().apply {
                for (i in 0 until 6) {
                    val angle = (PI / 3.0) * i - PI / 2.0
                    val x = cx + (radius * cos(angle)).toFloat()
                    val y = cy + (radius * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(path = hexPath, color = colors.bgCanvas)
            drawPath(
                path = hexPath,
                color = innerAccentColor.copy(alpha = 0.16f),
            )
            drawPath(
                path = hexPath,
                color = strokeColor,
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
                            color = innerAccentColor.copy(alpha = 0.32f),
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
                            color = innerAccentColor,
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
                    style = SparkTheme.typography.displayLarge.tabular().copy(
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
                    style = SparkTheme.typography.displayLarge.tabular().copy(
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
