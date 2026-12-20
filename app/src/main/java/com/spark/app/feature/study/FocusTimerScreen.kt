package com.spark.app.feature.study

import android.content.Context
import android.os.PowerManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.core.designsystem.components.DrumWheelPicker
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SegmentedOption
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.SparkBottomSheet
import com.spark.app.core.designsystem.components.SparkDarkTextField
import com.spark.app.core.designsystem.components.SparkSegmentedPillSelector
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.core.designsystem.components.ThickProgressBar
import com.spark.app.domain.model.StudySessionTag
import com.spark.app.domain.model.StudyTimerMode

/**
 * Full-screen distraction-free Study Focus Timer (Task T4.5).
 *
 * Renders on pure Midnight Ink (`#0B0B14`) with `MinimalBottomBar` hidden.
 * Observes `ON_STOP` paired with `PowerManager.isInteractive` for screen-off-safe Deep Focus
 * (`+25% XP`) detection and `ON_RESUME` for instant timestamp re-sync.
 */
@Composable
fun FocusTimerScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FocusTimerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(uiState.sessionSaved) {
        if (uiState.sessionSaved) {
            onNavigateBack()
        }
    }

    // Observe ON_STOP with PowerManager.isInteractive for Deep Focus detection and ON_RESUME for clock re-sync.
    DisposableEffect(lifecycleOwner, context) {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    val isInteractive = powerManager?.isInteractive ?: true
                    viewModel.onAppStopped(isScreenInteractive = isInteractive)
                }

                Lifecycle.Event.ON_RESUME -> {
                    viewModel.syncElapsedTime()
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Prevent accidental back navigation while a session is active.
    BackHandler(enabled = uiState.phase != FocusTimerPhase.IDLE) {
        viewModel.requestFinish()
    }

    FocusTimerScreenContent(
        uiState = uiState,
        onBackClick = {
            if (uiState.phase == FocusTimerPhase.IDLE) {
                onNavigateBack()
            } else {
                viewModel.requestFinish()
            }
        },
        onSelectMode = viewModel::selectMode,
        onPomodoroMinutesChange = viewModel::updatePomodoroMinutes,
        onOpenTargetPicker = viewModel::openTargetPicker,
        onDismissTargetPicker = viewModel::dismissTargetPicker,
        onSelectTarget = viewModel::selectTarget,
        onStartTimer = viewModel::startTimer,
        onPauseTimer = viewModel::pauseTimer,
        onResumeTimer = viewModel::resumeTimer,
        onRequestFinish = viewModel::requestFinish,
        onDismissDiscardPrompt = viewModel::dismissDiscardPrompt,
        onDiscardSession = viewModel::discardSession,
        onSelectTag = viewModel::selectPostSessionTag,
        onNoteChange = viewModel::updatePostSessionNote,
        onDismissPostSession = viewModel::dismissPostSessionSheet,
        onSaveSession = viewModel::saveSession,
        modifier = modifier,
    )
}

@Composable
private fun FocusTimerScreenContent(
    uiState: FocusTimerUiState,
    onBackClick: () -> Unit,
    onSelectMode: (StudyTimerMode) -> Unit,
    onPomodoroMinutesChange: (Int) -> Unit,
    onOpenTargetPicker: () -> Unit,
    onDismissTargetPicker: () -> Unit,
    onSelectTarget: (String) -> Unit,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onRequestFinish: () -> Unit,
    onDismissDiscardPrompt: () -> Unit,
    onDiscardSession: () -> Unit,
    onSelectTag: (StudySessionTag) -> Unit,
    onNoteChange: (String) -> Unit,
    onDismissPostSession: () -> Unit,
    onSaveSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val spacing = SparkTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = spacing.screenHorizontal, vertical = 12.dp),
    ) {
        FocusTopBar(
            selectedTarget = uiState.selectedTarget,
            deepFocusEarned = uiState.deepFocusEarned,
            isIdle = uiState.phase == FocusTimerPhase.IDLE,
            onBackClick = onBackClick,
            onTargetClick = onOpenTargetPicker,
        )

        if (uiState.phase == FocusTimerPhase.IDLE) {
            FocusIdleSetupBody(
                uiState = uiState,
                onSelectMode = onSelectMode,
                onPomodoroMinutesChange = onPomodoroMinutesChange,
                onOpenTargetPicker = onOpenTargetPicker,
                onStartTimer = onStartTimer,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        } else {
            FocusActiveTimerBody(
                uiState = uiState,
                onPauseTimer = onPauseTimer,
                onResumeTimer = onResumeTimer,
                onRequestFinish = onRequestFinish,
                onDiscardSession = onDiscardSession,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }

    if (uiState.showTargetPicker) {
        StudyTargetPickerSheet(
            targets = uiState.availableTargets,
            selectedTargetId = uiState.selectedTarget.id,
            onSelectTarget = onSelectTarget,
            onDismiss = onDismissTargetPicker,
        )
    }

    if (uiState.showDiscardPrompt) {
        ShortSessionDiscardSheet(
            onResume = {
                onDismissDiscardPrompt()
                onResumeTimer()
            },
            onDiscard = onDiscardSession,
            onDismiss = onDismissDiscardPrompt,
        )
    }

    uiState.postSessionDraft?.let { draft ->
        PostSessionLogSheet(
            draft = draft,
            target = uiState.selectedTarget,
            onSelectTag = onSelectTag,
            onNoteChange = onNoteChange,
            onSave = onSaveSession,
            onDiscard = onDiscardSession,
            onDismiss = onDismissPostSession,
        )
    }
}

@Composable
private fun FocusTopBar(
    selectedTarget: FocusStudyTarget,
    deepFocusEarned: Boolean,
    isIdle: Boolean,
    onBackClick: () -> Unit,
    onTargetClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val targetColor = SubjectColorPalette.resolve(selectedTarget.colorKey, colors)
    val deepFocusAccent by animateColorAsState(
        targetValue = if (deepFocusEarned) colors.semanticMastery else colors.textMuted,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "deepFocusAccent",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Back button
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.surfaceElevated)
                .clickable(role = Role.Button) {
                    feedback.performLightClick(view)
                    onBackClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            StudyBackArrowIcon(tint = colors.textPrimary, size = 18.dp)
        }

        // Selected target pill (tappable in IDLE to change target)
        val pillShape = RoundedCornerShape(radii.pill)
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(pillShape)
                .background(colors.surfaceElevated)
                .border(width = 1.dp, color = colors.borderSubtle, shape = pillShape)
                .clickable(
                    enabled = isIdle,
                    role = Role.Button,
                ) {
                    feedback.performLightClick(view)
                    onTargetClick()
                }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(targetColor),
            )
            BasicText(
                text = selectedTarget.title,
                style = typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isIdle) {
                StudyChevronIcon(
                    tint = colors.textSecondary,
                    expanded = true,
                    size = 13.dp,
                )
            }
        }

        // Deep Focus (+25% XP) indicator pill
        Row(
            modifier = Modifier
                .clip(pillShape)
                .background(
                    if (deepFocusEarned) {
                        colors.semanticMastery.copy(alpha = 0.14f)
                    } else {
                        colors.surfaceElevated
                    },
                )
                .border(
                    width = 1.dp,
                    color = if (deepFocusEarned) {
                        colors.semanticMastery.copy(alpha = 0.45f)
                    } else {
                        colors.borderSubtle
                    },
                    shape = pillShape,
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            FocusShieldIcon(tint = deepFocusAccent, size = 13.dp)
            BasicText(
                text = if (deepFocusEarned) "+25%" else "Off",
                style = typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = deepFocusAccent,
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FocusIdleSetupBody(
    uiState: FocusTimerUiState,
    onSelectMode: (StudyTimerMode) -> Unit,
    onPomodoroMinutesChange: (Int) -> Unit,
    onOpenTargetPicker: () -> Unit,
    onStartTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    val modeOptions = remember {
        listOf(
            SegmentedOption(value = StudyTimerMode.POMODORO, label = "Pomodoro"),
            SegmentedOption(value = StudyTimerMode.STOPWATCH, label = "Stopwatch"),
        )
    }

    val targetColor = SubjectColorPalette.resolve(uiState.selectedTarget.colorKey, colors)

    Column(
        modifier = modifier.padding(top = 20.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Mode switcher (Pomodoro | Stopwatch)
        SparkSegmentedPillSelector(
            options = modeOptions,
            selected = uiState.mode,
            onSelected = onSelectMode,
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Linked Study Target selector card
        TactileCard(
            modifier = Modifier.fillMaxWidth(),
            variant = TactileCardVariant.Compact,
            onClick = onOpenTargetPicker,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(targetColor),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    BasicText(
                        text = uiState.selectedTarget.kind.sectionLabel,
                        style = typography.sectionOverline.copy(color = colors.textSecondary),
                        maxLines = 1,
                    )
                    BasicText(
                        text = uiState.selectedTarget.title,
                        style = typography.titleMedium.copy(color = colors.textPrimary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        text = uiState.selectedTarget.subtitle,
                        style = typography.bodySmall.copy(color = colors.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicText(
                    text = "Change",
                    style = typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.accentPrimaryGlow,
                    ),
                )
            }
        }

        // Center duration setup (DrumWheelPicker for Pomodoro, clean hero preview for Stopwatch)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            if (uiState.mode == StudyTimerMode.POMODORO) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    BasicText(
                        text = "FOCUS DURATION",
                        style = typography.sectionOverline.copy(color = colors.textSecondary),
                    )
                    DrumWheelPicker(
                        range = FocusTimerUiState.MIN_POMODORO_MINUTES..FocusTimerUiState.MAX_POMODORO_MINUTES,
                        selectedValue = uiState.pomodoroMinutes,
                        onValueChange = onPomodoroMinutesChange,
                        labelFormatter = { "$it min" },
                        modifier = Modifier.fillMaxWidth(0.76f),
                    )
                    BasicText(
                        text = "Stay in Spark for +25% Deep Focus XP · Screen lock is safe",
                        style = typography.bodySmall.copy(
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        ),
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BasicText(
                        text = "STOPWATCH MODE",
                        style = typography.sectionOverline.copy(color = colors.accentPrimaryGlow),
                    )
                    BasicText(
                        text = "00:00",
                        style = typography.timerHero.copy(color = colors.textPrimary),
                    )
                    BasicText(
                        text = "Count up freely · +25% Deep Focus XP while staying in-app",
                        style = typography.bodySmall.copy(
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        ),
                    )
                }
            }
        }

        // Primary Start CTA
        PrimaryPillButton(
            text = "Start Focus",
            onClick = onStartTimer,
            leadingIcon = {
                FocusPlayIcon(tint = colors.ctaPrimaryText, size = 18.dp)
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun FocusActiveTimerBody(
    uiState: FocusTimerUiState,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onRequestFinish: () -> Unit,
    onDiscardSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    val statusOverline = when {
        uiState.phase == FocusTimerPhase.COMPLETED -> "SESSION COMPLETE"
        uiState.phase == FocusTimerPhase.PAUSED -> "PAUSED"
        uiState.deepFocusEarned -> "DEEP FOCUS ACTIVE · +25% XP"
        else -> "DEEP FOCUS FORFEITED · MINUTES KEPT"
    }
    val statusColor = when {
        uiState.phase == FocusTimerPhase.COMPLETED -> colors.semanticMastery
        uiState.phase == FocusTimerPhase.PAUSED -> colors.accentPrimaryGlow
        uiState.deepFocusEarned -> colors.semanticMastery
        else -> colors.textMuted
    }

    Column(
        modifier = modifier.padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Centered distraction-free TimerHero + progress bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BasicText(
                text = statusOverline,
                style = typography.sectionOverline.copy(color = statusColor),
                maxLines = 1,
            )

            Spacer(modifier = Modifier.height(14.dp))

            BasicText(
                text = uiState.formattedTimerText,
                style = typography.timerHero.copy(color = colors.textPrimary),
                maxLines = 1,
            )

            Spacer(modifier = Modifier.height(22.dp))

            if (uiState.mode == StudyTimerMode.POMODORO) {
                ThickProgressBar(
                    progress = uiState.progressFraction,
                    isMastery = uiState.phase == FocusTimerPhase.COMPLETED,
                    height = 12.dp,
                    modifier = Modifier.fillMaxWidth(0.84f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                BasicText(
                    text = "${uiState.loggedWholeMinutes} / ${uiState.pomodoroMinutes} min",
                    style = typography.bodySmall.copy(
                        color = colors.textSecondary,
                        fontFeatureSettings = "tnum",
                    ),
                )
            } else {
                BasicText(
                    text = "${uiState.loggedWholeMinutes} min logged · 1 XP/min",
                    style = typography.bodySmall.copy(
                        color = colors.textSecondary,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
        }

        // Bottom tactile controls
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (uiState.phase == FocusTimerPhase.COMPLETED) {
                PrimaryPillButton(
                    text = "Log Session",
                    onClick = onRequestFinish,
                    modifier = Modifier.fillMaxWidth(),
                )
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = TactileCardVariant.Compact,
                    onClick = onDiscardSession,
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "Discard",
                            style = typography.titleMedium.copy(color = colors.textSecondary),
                        )
                    }
                }
            } else {
                val isRunning = uiState.phase == FocusTimerPhase.RUNNING
                PrimaryPillButton(
                    text = if (isRunning) "Pause" else "Resume",
                    onClick = if (isRunning) onPauseTimer else onResumeTimer,
                    leadingIcon = {
                        if (isRunning) {
                            FocusPauseIcon(tint = colors.ctaPrimaryText, size = 18.dp)
                        } else {
                            FocusPlayIcon(tint = colors.ctaPrimaryText, size = 18.dp)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                val canLog = uiState.loggedWholeMinutes >= 1
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = TactileCardVariant.Compact,
                    borderColor = if (canLog) colors.accentPrimary.copy(alpha = 0.65f) else colors.borderTactile,
                    lipColor = if (canLog) colors.accentPrimaryDark else colors.borderTactile,
                    onClick = onRequestFinish,
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = if (canLog) "Finish & Log (${uiState.loggedWholeMinutes}m)" else "Finish",
                            style = typography.titleMedium.copy(
                                color = if (canLog) colors.textPrimary else colors.textSecondary,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyTargetPickerSheet(
    targets: List<FocusStudyTarget>,
    selectedTargetId: String,
    onSelectTarget: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    val groupedTargets = remember(targets) {
        FocusTargetKind.entries.mapNotNull { kind ->
            val items = targets.filter { it.kind == kind }
            if (items.isEmpty()) null else kind to items
        }
    }

    SparkBottomSheet(
        title = "Study Target",
        onDismiss = onDismiss,
        bodySpacing = 16.dp,
    ) {
        groupedTargets.forEach { (kind, groupItems) ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicText(
                    text = kind.sectionLabel,
                    style = typography.sectionOverline.copy(color = colors.textSecondary),
                )
                groupItems.forEach { target ->
                    val isSelected = target.id == selectedTargetId
                    val subjectColor = SubjectColorPalette.resolve(target.colorKey, colors)
                    TactileCard(
                        modifier = Modifier.fillMaxWidth(),
                        variant = TactileCardVariant.Compact,
                        selected = isSelected,
                        onClick = { onSelectTarget(target.id) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(subjectColor),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                BasicText(
                                    text = target.title,
                                    style = typography.titleMedium.copy(color = colors.textPrimary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                BasicText(
                                    text = target.subtitle,
                                    style = typography.bodySmall.copy(color = colors.textSecondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isSelected) {
                                StudyCheckIcon(tint = colors.accentPrimaryGlow, size = 16.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PostSessionLogSheet(
    draft: PostSessionLogDraft,
    target: FocusStudyTarget,
    onSelectTag: (StudySessionTag) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    SparkBottomSheet(
        title = "Log Focus Session",
        onDismiss = onDismiss,
        bodySpacing = 18.dp,
        footer = {
            PrimaryPillButton(
                text = if (draft.isSaving) "Saving..." else "Save Session",
                enabled = !draft.isSaving,
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(radii.pill))
                    .clickable(
                        enabled = !draft.isSaving,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) {
                        feedback.performLightClick(view)
                        onDiscard()
                    }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "Discard session",
                    style = typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textMuted,
                    ),
                )
            }
        },
    ) {
        // Session summary subtitle
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BasicText(
                text = "${draft.durationMinutes} min · ${target.title}",
                style = typography.titleMedium.copy(
                    color = colors.textPrimary,
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (draft.xpPreview.willUnlockBlaze) {
                BasicText(
                    text = "Unlocks today's Blaze (+50% Daily XP)!",
                    style = typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.accentPrimaryGlow,
                    ),
                )
            } else if (draft.xpPreview.willUnlockSpark) {
                BasicText(
                    text = "Secures today's Spark streak!",
                    style = typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.semanticMastery,
                    ),
                )
            }
        }

        // One-tap output tags (Reading, Practice, Review, Homework)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                text = "WHAT DID YOU DO?",
                style = typography.sectionOverline.copy(color = colors.textSecondary),
            )
            val rows = remember { StudySessionTag.entries.chunked(2) }
            rows.forEach { rowTags ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowTags.forEach { tag ->
                        val isSelected = tag == draft.selectedTag
                        val chipShape = RoundedCornerShape(radii.pill)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(chipShape)
                                .background(
                                    if (isSelected) colors.surfaceFeatured else colors.surfaceElevated,
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) colors.accentPrimary else colors.borderSubtle,
                                    shape = chipShape,
                                )
                                .clickable(role = Role.RadioButton) {
                                    feedback.performLightClick(view)
                                    onSelectTag(tag)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = tag.displayLabel(),
                                style = typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) colors.textPrimary else colors.textSecondary,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Optional 1-line note
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                text = "QUICK NOTE (OPTIONAL)",
                style = typography.sectionOverline.copy(color = colors.textSecondary),
            )
            SparkDarkTextField(
                value = draft.note,
                onValueChange = onNoteChange,
                placeholder = "e.g., Finished problems 1–12",
                onDone = onSave,
            )
        }

        // Live XP breakdown preview card
        SoftElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                XpBreakdownRow(
                    label = "Study Time (${draft.durationMinutes} min)",
                    value = "+${draft.xpPreview.baseMinutesXp} XP",
                    valueColor = colors.textPrimary,
                )
                XpBreakdownRow(
                    label = "Deep Focus (+25%)",
                    value = if (draft.deepFocusEarned) {
                        "+${draft.xpPreview.deepFocusBonusXp} XP"
                    } else {
                        "Forfeited"
                    },
                    valueColor = if (draft.deepFocusEarned) colors.semanticMastery else colors.textMuted,
                )
                if (draft.xpPreview.blazeBonusXp > 0) {
                    XpBreakdownRow(
                        label = "Blaze Bonus (+50%)",
                        value = "+${draft.xpPreview.blazeBonusXp} XP",
                        valueColor = colors.accentPrimaryGlow,
                    )
                }
                if (draft.xpPreview.boosterBonusXp > 0) {
                    XpBreakdownRow(
                        label = "2x XP Booster",
                        value = "+${draft.xpPreview.boosterBonusXp} XP",
                        valueColor = colors.semanticXp,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.borderSubtle),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "Total Earned",
                        style = typography.titleMedium.copy(color = colors.textPrimary),
                    )
                    BasicText(
                        text = "+${draft.xpPreview.totalXp} XP",
                        style = typography.ctaLabel.copy(
                            color = colors.semanticXp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun XpBreakdownRow(
    label: String,
    value: String,
    valueColor: Color,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label,
            style = typography.bodySmall.copy(color = colors.textSecondary),
        )
        BasicText(
            text = value,
            style = typography.bodySmall.copy(
                fontWeight = FontWeight.Bold,
                color = valueColor,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

@Composable
private fun ShortSessionDiscardSheet(
    onResume: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    SparkBottomSheet(
        title = "Session Under 1 Min",
        onDismiss = onDismiss,
        bodySpacing = 12.dp,
        horizontalAlignment = Alignment.CenterHorizontally,
        footer = {
            PrimaryPillButton(
                text = "Resume Focus",
                onClick = onResume,
                modifier = Modifier.fillMaxWidth(),
            )
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                variant = TactileCardVariant.Compact,
                onClick = onDiscard,
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "Discard Session",
                        style = typography.titleMedium.copy(color = colors.semanticDanger),
                    )
                }
            }
        },
    ) {
        BasicText(
            text = "Focus sessions need at least 1 minute to be logged for XP and streak progress.",
            style = typography.bodyMedium.copy(
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            ),
        )
    }
}
