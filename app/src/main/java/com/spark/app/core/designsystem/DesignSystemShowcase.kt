package com.spark.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.spark.app.core.designsystem.components.DrumWheelPicker
import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.core.designsystem.components.InvertedToggleSwitch
import com.spark.app.core.designsystem.components.MinimalBottomBar
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.SparkMascot
import com.spark.app.core.designsystem.components.SparkNavTab
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.core.designsystem.components.ThickProgressBar
import kotlin.math.roundToInt

/**
 * Temporary interactive gallery for testing Phase 1 Spark Design System components on a physical device:
 * Bricolage Grotesque + Plus Jakarta Sans typography, quick-tap 3D press physics, SoundPool/Haptics,
 * SparkMascot (6 moods), DrumWheelPicker (1..20), and MinimalBottomBar.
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

    var selectedTab by remember { mutableStateOf(SparkNavTab.Today) }
    var selectedMood by remember { mutableStateOf(FlameMood.MORNING_CALM) }
    var selectedScore by remember { mutableIntStateOf(16) }
    var standardTapCount by remember { mutableIntStateOf(0) }
    var compactCompleted by remember { mutableStateOf(false) }
    var selectedCardActive by remember { mutableStateOf(true) }
    var progress by remember { mutableFloatStateOf(0.45f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionVertical),
        ) {
            // Header synced with MinimalBottomBar active tab
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BasicText(
                    text = "PHASE 1 SHOWCASE · ${selectedTab.label.uppercase()}",
                    style = typography.sectionOverline.copy(color = colors.accentPrimary),
                )
                BasicText(
                    text = selectedTab.label,
                    style = typography.displayLarge.copy(color = colors.textPrimary),
                )
                BasicText(
                    text = "Bricolage Grotesque · Quick-tap 3D physics · Mascot · Wheel · Bottom bar",
                    style = typography.bodySmall.copy(color = colors.textSecondary),
                )
            }

            // Section 1: Interactive SparkMascot (All 6 Mood States)
            ShowcaseSection(title = "SPARK MASCOT · 6 MOOD STATES") {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = TactileCardVariant.Standard,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            SparkMascot(
                                mood = selectedMood,
                                size = 124.dp,
                            )
                            SparkMascot(
                                mood = selectedMood,
                                size = 56.dp,
                            )
                        }
                        BasicText(
                            text = selectedMood.displayName,
                            style = typography.displayMedium.copy(color = colors.textPrimary),
                        )
                        BasicText(
                            text = moodDescription(selectedMood),
                            style = typography.bodySmall.copy(color = colors.textSecondary),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.cardStackCompact))

                val moodRows = remember { FlameMood.entries.chunked(3) }
                Column(verticalArrangement = Arrangement.spacedBy(spacing.cardStackCompact)) {
                    moodRows.forEach { rowMoods ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.cardStackCompact),
                        ) {
                            rowMoods.forEach { mood ->
                                val isSelected = mood == selectedMood
                                TactileCard(
                                    modifier = Modifier.weight(1f),
                                    variant = TactileCardVariant.Compact,
                                    selected = isSelected,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    onClick = { selectedMood = mood },
                                ) {
                                    BasicText(
                                        text = shortMoodLabel(mood),
                                        style = typography.bodySmall.copy(
                                            color = if (isSelected) colors.textPrimary else colors.textSecondary,
                                        ),
                                        maxLines = 1,
                                        modifier = Modifier.align(Alignment.Center),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: Live DrumWheelPicker (1..20 Score Preview)
            ShowcaseSection(title = "DRUM WHEEL PICKER · 1–20 SCORE") {
                SoftElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    text = "What score did you get?",
                                    style = typography.displayMedium.copy(color = colors.textPrimary),
                                )
                                BasicText(
                                    text = "Scroll or tap a row to test snap & tick haptics",
                                    style = typography.bodySmall.copy(color = colors.textSecondary),
                                )
                            }
                            BasicText(
                                text = "$selectedScore/20",
                                style = typography.displayMedium.copy(color = colors.accentPrimaryGlow),
                            )
                        }

                        DrumWheelPicker(
                            range = 1..20,
                            selectedValue = selectedScore,
                            onValueChange = { selectedScore = it },
                        )
                    }
                }
            }

            // Section 3: PrimaryPillButton & ThickProgressBar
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

            // Section 4: TactileCard Variants (Quick-Tap Impulse Test)
            ShowcaseSection(title = "TACTILE CARDS · QUICK-TAP TEST") {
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
                                    text = "Quick-tap or hold to feel 3dp spring impulse",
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

            // Section 5: Feedback Controls (DataStore-backed)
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
                            subtitle = "SoundPool ready for res/raw/sfx_click, sfx_tick, sfx_success",
                            checked = soundEnabled,
                            onCheckedChange = onSoundChanged,
                        )
                    }
                }
            }

            // Section 6: Dual Typography Scale (Bricolage Grotesque + Plus Jakarta Sans)
            ShowcaseSection(title = "TYPOGRAPHY SCALE") {
                SoftElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        TypographySampleRow(
                            label = "TimerHero · Bricolage Grotesque 800 · 64/68sp",
                            sample = "25:00",
                            style = typography.timerHero.copy(color = colors.textPrimary),
                        )
                        TypographySampleRow(
                            label = "DisplayLarge · Bricolage Grotesque 800 · 32/36sp",
                            sample = "Today",
                            style = typography.displayLarge.copy(color = colors.textPrimary),
                        )
                        TypographySampleRow(
                            label = "DisplayMedium · Bricolage Grotesque 800 · 24/28sp",
                            sample = "What score did you get?",
                            style = typography.displayMedium.copy(color = colors.textPrimary),
                        )
                        TypographySampleRow(
                            label = "CtaLabel · Bricolage Grotesque 800 · 20/24sp",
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

            Spacer(modifier = Modifier.height(8.dp))
        }

        // Anchored MinimalBottomBar (68dp + navigation bar inset)
        MinimalBottomBar(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
        )
    }
}

private fun shortMoodLabel(mood: FlameMood): String = when (mood) {
    FlameMood.MORNING_CALM -> "Morning"
    FlameMood.MIDDAY_FROWN -> "Midday"
    FlameMood.EVENING_ANNOYED -> "Evening"
    FlameMood.NIGHT_CRITICAL -> "Critical"
    FlameMood.SPARK_SECURED -> "Spark"
    FlameMood.BLAZE_ACTIVE -> "Blaze"
}

private fun moodDescription(mood: FlameMood): String = when (mood) {
    FlameMood.MORNING_CALM -> "Bright lavender #9C7CFF · Relaxed happy eyes"
    FlameMood.MIDDAY_FROWN -> "Muted lavender #7D63CC · Slightly lowered brows"
    FlameMood.EVENING_ANNOYED -> "Deep purple #5E42B5 · Sharp eyes, tense posture"
    FlameMood.NIGHT_CRITICAL -> "Contracted dark violet #472E96 · Subtle jitter & urgent glare"
    FlameMood.SPARK_SECURED -> "Vibrant #9C7CFF · Crisp white core highlight & cheerful eyes"
    FlameMood.BLAZE_ACTIVE -> "Enlarged radiant lavender-white aura · Peak daily output"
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
