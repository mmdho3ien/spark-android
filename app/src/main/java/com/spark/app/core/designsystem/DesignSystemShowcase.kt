package com.spark.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.components.InvertedToggleSwitch
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.core.designsystem.components.ThickProgressBar
import kotlin.math.roundToInt

/**
 * Temporary interactive gallery for testing Spark's Midnight Ink palette, dual typography,
 * 3D tactile press physics, and DataStore-backed haptic/sound feedback on a physical device.
 */
@Composable
fun DesignSystemShowcaseScreen(
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    onHapticsChanged: (Boolean) -> Unit,
    onSoundChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    var standardTapCount by remember { mutableIntStateOf(0) }
    var compactCompleted by remember { mutableStateOf(false) }
    var selectedCardActive by remember { mutableStateOf(true) }
    var progress by remember { mutableFloatStateOf(0.35f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.screenHorizontal, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.sectionVertical),
    ) {
        // Header
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText(
                text = "DESIGN SYSTEM SHOWCASE",
                style = typography.sectionOverline.copy(color = colors.accentPrimary),
            )
            BasicText(
                text = "Spark Midnight Ink",
                style = typography.displayLarge.copy(color = colors.textPrimary),
            )
            BasicText(
                text = "Tap cards, buttons, and switches to test 3D press physics and feedback.",
                style = typography.bodySmall.copy(color = colors.textSecondary),
            )
        }

        // Section 1: Feedback Controls (DataStore-backed)
        ShowcaseSection(title = "FEEDBACK CONTROLS") {
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                variant = TactileCardVariant.Standard,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SettingsToggleRow(
                        title = "Haptic feedback",
                        subtitle = "Persisted via SparkPreferencesDataStore",
                        checked = hapticsEnabled,
                        onCheckedChange = onHapticsChanged,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.borderSubtle),
                    )
                    SettingsToggleRow(
                        title = "Sound effects",
                        subtitle = "Respects ringer silent mode safely",
                        checked = soundEnabled,
                        onCheckedChange = onSoundChanged,
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.cardStackCompact))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.cardStackCompact),
            ) {
                TactileCard(
                    modifier = Modifier.weight(1f),
                    variant = TactileCardVariant.Compact,
                    onClick = { feedback.performWheelTick(view) },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = "Wheel Tick",
                            style = typography.titleMedium.copy(color = colors.textPrimary),
                        )
                        BasicText(
                            text = "Test snap haptic",
                            style = typography.bodySmall.copy(color = colors.textSecondary),
                        )
                    }
                }
                TactileCard(
                    modifier = Modifier.weight(1f),
                    variant = TactileCardVariant.Compact,
                    onClick = { feedback.performSuccess(view) },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = "Success Chime",
                            style = typography.titleMedium.copy(color = colors.semanticMastery),
                        )
                        BasicText(
                            text = "Test celebration",
                            style = typography.bodySmall.copy(color = colors.textSecondary),
                        )
                    }
                }
            }
        }

        // Section 2: PrimaryPillButton & ThickProgressBar
        ShowcaseSection(title = "CTA & PROGRESS") {
            val percent = (progress * 100f).roundToInt()

            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                variant = TactileCardVariant.Standard,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            text = "Daily Spark Progress",
                            style = typography.titleMedium.copy(color = colors.textPrimary),
                        )
                        BasicText(
                            text = "$percent%",
                            style = typography.displayMedium.copy(
                                color = if (percent >= 100) colors.semanticMastery else colors.accentPrimary,
                            ),
                        )
                    }

                    ThickProgressBar(
                        progress = progress,
                        isMastery = false,
                    )

                    BasicText(
                        text = "MASTERY VARIANT (EMERALD)",
                        style = typography.sectionOverline.copy(color = colors.textSecondary),
                    )

                    ThickProgressBar(
                        progress = progress,
                        isMastery = true,
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.cardStackStandard))

            PrimaryPillButton(
                text = if (percent >= 100) "Reset Progress" else "Boost Progress (+15%)",
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { SparkBoltIcon(color = colors.ctaPrimaryText) },
                onClick = {
                    val next = if (progress >= 1f) 0.15f else (progress + 0.15f).coerceAtMost(1f)
                    progress = next
                    if (next >= 1f) {
                        feedback.performSuccess(view)
                    }
                },
            )
        }

        // Section 3: TactileCard Variants
        ShowcaseSection(title = "TACTILE CARDS") {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.cardStackStandard)) {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = TactileCardVariant.Standard,
                    onClick = { standardTapCount += 1 },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BasicText(
                                text = "TactileCard · Standard",
                                style = typography.titleMedium.copy(color = colors.textPrimary),
                            )
                            BasicText(
                                text = "16dp / 18dp padding · 22dp radius · 4dp lip",
                                style = typography.bodySmall.copy(color = colors.textSecondary),
                            )
                        }
                        BasicText(
                            text = "${standardTapCount}x",
                            style = typography.displayMedium.copy(color = colors.semanticXp),
                        )
                    }
                }

                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = TactileCardVariant.Compact,
                    onClick = { compactCompleted = !compactCompleted },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (compactCompleted) colors.semanticMastery else colors.subjectBlue,
                                    ),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    text = "TactileCard · Compact",
                                    style = typography.titleMedium.copy(color = colors.textPrimary),
                                )
                                BasicText(
                                    text = "12dp / 14dp padding · 18dp radius",
                                    style = typography.bodySmall.copy(color = colors.textSecondary),
                                )
                            }
                        }
                        BasicText(
                            text = if (compactCompleted) "DONE" else "TODO",
                            style = typography.sectionOverline.copy(
                                color = if (compactCompleted) colors.semanticMastery else colors.textMuted,
                            ),
                        )
                    }
                }

                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = TactileCardVariant.Standard,
                    selected = selectedCardActive,
                    onClick = { selectedCardActive = !selectedCardActive },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BasicText(
                            text = if (selectedCardActive) {
                                "TactileCard · Selected"
                            } else {
                                "TactileCard · Unselected"
                            },
                            style = typography.titleMedium.copy(color = colors.textPrimary),
                        )
                        BasicText(
                            text = "Tap to toggle #6F4CE0 deep lavender lip vs #25273B lip.",
                            style = typography.bodySmall.copy(color = colors.textSecondary),
                        )
                    }
                }
            }
        }

        // Section 4: SoftElevatedCard
        ShowcaseSection(title = "SOFT ELEVATED CARD") {
            SoftElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicText(
                        text = "Borderless SurfaceElevated (#1B1C2B)",
                        style = typography.titleMedium.copy(color = colors.textPrimary),
                    )
                    BasicText(
                        text = "22dp radius container used for character speech bubbles, routine groups, and setup checklists.",
                        style = typography.bodyMedium.copy(color = colors.textSecondary),
                    )
                }
            }
        }

        // Section 5: Dual Typography Scale
        ShowcaseSection(title = "TYPOGRAPHY SCALE") {
            SoftElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    TypographySampleRow(
                        label = "TimerHero · Barlow Condensed 900 · 64/68sp",
                        sample = "25:00",
                        style = typography.timerHero.copy(color = colors.textPrimary),
                    )
                    TypographySampleRow(
                        label = "DisplayLarge · Barlow Condensed 800 · 32/36sp",
                        sample = "Today",
                        style = typography.displayLarge.copy(color = colors.textPrimary),
                    )
                    TypographySampleRow(
                        label = "DisplayMedium · Barlow Condensed 800 · 24/28sp",
                        sample = "What score did you get?",
                        style = typography.displayMedium.copy(color = colors.textPrimary),
                    )
                    TypographySampleRow(
                        label = "CtaLabel · Barlow Condensed 800 · 20/24sp",
                        sample = "Start Focus",
                        style = typography.ctaLabel.copy(color = colors.accentPrimaryGlow),
                    )
                    TypographySampleRow(
                        label = "TitleMedium · Plus Jakarta Sans 700 · 17/22sp",
                        sample = "Organic Chemistry — Chapter 4",
                        style = typography.titleMedium.copy(color = colors.textPrimary),
                    )
                    TypographySampleRow(
                        label = "BodyMedium · Plus Jakarta Sans 600 · 15/20sp",
                        sample = "Complete 30 minutes of focused study to secure Spark.",
                        style = typography.bodyMedium.copy(color = colors.textSecondary),
                    )
                    TypographySampleRow(
                        label = "BodySmall · Plus Jakarta Sans 500 · 13/18sp",
                        sample = "Due tomorrow · 3/5 chapters practiced",
                        style = typography.bodySmall.copy(color = colors.textSecondary),
                    )
                    TypographySampleRow(
                        label = "SectionOverline · Plus Jakarta Sans 700 · 12/16sp",
                        sample = "MORNING · YOUR BOOKS · APP",
                        style = typography.sectionOverline.copy(color = colors.textMuted),
                    )
                }
            }
        }

        // Color Palette Strip
        ShowcaseSection(title = "SUBJECT PALETTE") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val swatches = listOf(
                    colors.accentPrimary,
                    colors.semanticXp,
                    colors.semanticMastery,
                    colors.subjectBlue,
                    colors.subjectPink,
                    colors.subjectMint,
                    colors.subjectYellow,
                    colors.subjectPurple,
                    colors.subjectPeach,
                )
                swatches.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(SparkTheme.radii.badge))
                            .background(swatch),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ShowcaseSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicText(
            text = title,
            style = SparkTheme.typography.sectionOverline.copy(color = SparkTheme.colors.textSecondary),
        )
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText(
                text = title,
                style = SparkTheme.typography.titleMedium.copy(color = SparkTheme.colors.textPrimary),
            )
            BasicText(
                text = subtitle,
                style = SparkTheme.typography.bodySmall.copy(color = SparkTheme.colors.textSecondary),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        InvertedToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun TypographySampleRow(
    label: String,
    sample: String,
    style: TextStyle,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicText(
            text = label,
            style = SparkTheme.typography.bodySmall.copy(color = SparkTheme.colors.textMuted),
        )
        BasicText(
            text = sample,
            style = style,
        )
    }
}

@Composable
private fun SparkBoltIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val stroke = Stroke(
            width = 2.2.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        val w = size.width
        val h = size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.58f, h * 0.08f)
            lineTo(w * 0.22f, h * 0.54f)
            lineTo(w * 0.52f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.92f)
            lineTo(w * 0.78f, h * 0.46f)
            lineTo(w * 0.48f, h * 0.46f)
            close()
        }
        drawPath(path = path, color = color, style = stroke)
        drawLine(
            color = color.copy(alpha = 0.2f),
            start = Offset(w * 0.5f, h * 0.35f),
            end = Offset(w * 0.5f, h * 0.65f),
            strokeWidth = 2.dp.toPx(),
        )
    }
}
