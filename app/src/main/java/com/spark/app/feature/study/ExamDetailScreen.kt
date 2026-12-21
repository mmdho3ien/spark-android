package com.spark.app.feature.study

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.core.designsystem.components.CompactPrimaryPillButton
import com.spark.app.core.designsystem.components.SoftElevatedCard
import com.spark.app.core.designsystem.components.SparkConfirmSheet
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.core.designsystem.components.ThickProgressBar
import com.spark.app.core.designsystem.components.rememberTactilePressedState
import com.spark.app.core.designsystem.tabular
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.ExamStage
import com.spark.app.domain.model.ExamStatus

/**
 * Exam Detail screen (T4.3 & T4.4):
 * Displays Readiness Pulse header + chapter cards with interactive 3-stage mastery toggles
 * (`Read`, `Practice`, `Review`, awarding stage XP via XpRankEngine) + `+ Today` stage picker
 * with full bidirectional sync.
 */
@Composable
fun ExamDetailScreen(
    examId: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StudyViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val examCard = uiState.allExamsById[examId]

    ExamDetailContent(
        examCard = examCard,
        bannerMessage = uiState.bannerMessage,
        stagePickerDraft = uiState.stagePickerDraft?.takeIf { it.examId == examId },
        logScoreDraft = uiState.logScoreDraft?.takeIf { it.examId == examId },
        onNavigateBack = onNavigateBack,
        onDismissBanner = viewModel::dismissBanner,
        onToggleStage = { chapterIndex, stage ->
            viewModel.toggleExamChapterStage(examId = examId, chapterIndex = chapterIndex, stage = stage)
        },
        onOpenStagePicker = { chapterIndex, chapterTitle ->
            viewModel.openStagePickerForToday(
                examId = examId,
                chapterIndex = chapterIndex,
                chapterTitle = chapterTitle,
            )
        },
        onDismissStagePicker = viewModel::dismissStagePicker,
        onPinStageToToday = { chapterIndex, stage ->
            viewModel.pinExamStageToToday(examId = examId, chapterIndex = chapterIndex, stage = stage)
        },
        onOpenLogScore = { viewModel.openLogScoreSheet(examId) },
        onDismissLogScore = viewModel::dismissLogScoreSheet,
        onLogScoreValueChange = viewModel::updateLogScoreValue,
        onSubmitLogScore = viewModel::submitExamScore,
        onDeleteExam = {
            viewModel.deleteExam(examId)
            onNavigateBack()
        },
        modifier = modifier,
    )
}

@Composable
private fun ExamDetailContent(
    examCard: ExamCardUiState?,
    bannerMessage: StudyBannerMessage?,
    stagePickerDraft: ExamStagePickerDraft?,
    logScoreDraft: LogScoreDraft?,
    onNavigateBack: () -> Unit,
    onDismissBanner: () -> Unit,
    onToggleStage: (Int, ExamStage) -> Unit,
    onOpenStagePicker: (Int, String) -> Unit,
    onDismissStagePicker: () -> Unit,
    onPinStageToToday: (Int, ExamStage) -> Unit,
    onOpenLogScore: () -> Unit,
    onDismissLogScore: () -> Unit,
    onLogScoreValueChange: (Int) -> Unit,
    onSubmitLogScore: () -> Unit,
    onDeleteExam: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var lastBanner by remember { mutableStateOf(bannerMessage) }
    if (bannerMessage != null) {
        lastBanner = bannerMessage
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        if (examCard == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.screenHorizontal, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ExamDetailTopBar(
                    bookName = null,
                    subjectColor = colors.accentPrimary,
                    showLogScore = false,
                    onBack = onNavigateBack,
                    onLogScore = {},
                    onDelete = null,
                )
                BasicText(
                    text = "Exam not found.",
                    style = typography.titleMedium.copy(color = colors.textSecondary),
                )
            }
            return@Box
        }

        val subjectColor = SubjectColorPalette.resolve(examCard.colorKey, colors)
        val pulse = examCard.readinessPulse
        val isMastered = pulse.totalStages > 0 && pulse.completedStages == pulse.totalStages
        val isArchived = examCard.exam.status == ExamStatus.ARCHIVED

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
        ) {
            item(key = "detail_top_bar") {
                ExamDetailTopBar(
                    bookName = examCard.bookName,
                    subjectColor = subjectColor,
                    showLogScore = examCard.isEffectivelyAwaitingScore && !isArchived,
                    onBack = onNavigateBack,
                    onLogScore = onOpenLogScore,
                    onDelete = { showDeleteConfirm = true },
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                )
            }

            item(key = "detail_banner") {
                AnimatedVisibility(
                    visible = bannerMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val banner = bannerMessage ?: lastBanner
                    if (banner != null) {
                        StudyBannerCard(
                            banner = banner,
                            onDismiss = onDismissBanner,
                            modifier = Modifier
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(top = 14.dp),
                        )
                    }
                }
            }

            // Readiness Pulse Header
            item(key = "readiness_header") {
                SoftElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 18.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                BasicText(
                                    text = examCard.displayTitle,
                                    style = typography.displayMedium.copy(color = colors.textPrimary),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                BasicText(
                                    text = "${pulse.countdownLabel} · ${examCard.examDateLabel}",
                                    style = typography.bodySmall.tabular().copy(
                                        color = if (pulse.daysLeft <= 1 && !isArchived) colors.semanticDanger else colors.textSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            if (isArchived && examCard.exam.score != null) {
                                val score = examCard.exam.score
                                val scoreColor = subjectScoreAccent(score, colors)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(radii.pill))
                                        .background(scoreColor.copy(alpha = 0.16f))
                                        .border(1.5.dp, scoreColor, RoundedCornerShape(radii.pill))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    BasicText(
                                        text = "$score / 20",
                                        style = typography.titleMedium.tabular().copy(
                                            color = scoreColor,
                                        ),
                                    )
                                }
                            } else {
                                ReadinessPulseBadge(pulse = pulse)
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = "${pulse.completedStages} of ${pulse.totalStages} stages mastered",
                                    style = typography.bodySmall.tabular().copy(
                                        color = colors.textSecondary,
                                    ),
                                )
                                BasicText(
                                    text = "${(pulse.progressFraction * 100).toInt()}%",
                                    style = typography.titleMedium.tabular().copy(
                                        color = if (isMastered) colors.semanticMastery else colors.textPrimary,
                                    ),
                                )
                            }

                            ThickProgressBar(
                                progress = pulse.progressFraction,
                                isMastery = isMastered,
                                height = 12.dp,
                            )
                        }
                    }
                }
            }

            // Chapters section header
            item(key = "chapters_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 24.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "Chapter Mastery",
                        style = typography.sectionTitle.copy(color = colors.textPrimary),
                    )
                    BasicText(
                        text = "+${XpRankEngine.EXAM_STAGE_XP} XP / stage",
                        style = typography.bodySmall.tabular().copy(
                            color = colors.semanticXp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }

            itemsIndexed(
                items = examCard.chapters,
                key = { _, chapter -> "chapter_${chapter.chapterIndex}" },
            ) { index, chapter ->
                ExamChapterMasteryCard(
                    chapter = chapter,
                    subjectColor = subjectColor,
                    onToggleStage = { stage -> onToggleStage(chapter.chapterIndex, stage) },
                    onPinToToday = { onOpenStagePicker(chapter.chapterIndex, chapter.chapterTitle) },
                    modifier = Modifier
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = if (index == 0) 0.dp else spacing.cardStackStandard),
                )
            }
        }

        // Compact Stage Picker Bottom Sheet for "+ Today"
        if (stagePickerDraft != null) {
            val matchedChapter = examCard.chapters.firstOrNull {
                it.chapterIndex == stagePickerDraft.chapterIndex
            }
            ExamStagePickerSheet(
                draft = stagePickerDraft,
                chapterDetail = matchedChapter,
                onStageSelected = { stage ->
                    feedback.performLightClick(view)
                    onPinStageToToday(stagePickerDraft.chapterIndex, stage)
                },
                onDismiss = onDismissStagePicker,
            )
        }

        // Log Score Sheet if launched from Exam Detail
        if (logScoreDraft != null) {
            LogScoreSheet(
                draft = logScoreDraft,
                onScoreChange = onLogScoreValueChange,
                onSubmit = onSubmitLogScore,
                onDismiss = onDismissLogScore,
            )
        }

        if (showDeleteConfirm) {
            SparkConfirmSheet(
                title = "Delete Exam?",
                message = "\"${examCard.displayTitle}\" and its chapter mastery progress will be removed.",
                confirmLabel = "Delete Exam",
                onConfirm = {
                    showDeleteConfirm = false
                    onDeleteExam()
                },
                onDismiss = { showDeleteConfirm = false },
            )
        }
    }
}

@Composable
private fun ExamDetailTopBar(
    bookName: String?,
    subjectColor: androidx.compose.ui.graphics.Color,
    showLogScore: Boolean,
    onBack: () -> Unit,
    onLogScore: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.borderSubtle, CircleShape)
                    .clickable(role = Role.Button) {
                        feedback.performLightClick(view)
                        onBack()
                    },
                contentAlignment = Alignment.Center,
            ) {
                StudyBackArrowIcon(tint = colors.textPrimary, size = 18.dp)
            }

            if (bookName != null) {
                SubjectColorTagPill(label = bookName, color = subjectColor)
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showLogScore) {
                CompactPrimaryPillButton(
                    text = "Log Score",
                    onClick = onLogScore,
                )
            }

            if (onDelete != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.borderSubtle, CircleShape)
                        .clickable(role = Role.Button) {
                            feedback.performLightClick(view)
                            onDelete()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    StudyTrashIcon(tint = colors.textMuted, size = 16.dp)
                }
            }
        }
    }
}

@Composable
private fun ExamChapterMasteryCard(
    chapter: ExamChapterDetailUiState,
    subjectColor: androidx.compose.ui.graphics.Color,
    onToggleStage: (ExamStage) -> Unit,
    onPinToToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val cardBorder by animateColorAsState(
        targetValue = if (chapter.isMastered) colors.semanticMastery.copy(alpha = 0.6f) else colors.borderSubtle,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "chapterCardBorder",
    )

    val titleStartsWithChapterPrefix = remember(chapter.chapterTitle, chapter.chapterIndex) {
        chapter.chapterTitle.trim().startsWith("chapter ${chapter.chapterIndex}", ignoreCase = true)
    }

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        variant = TactileCardVariant.Standard,
        borderColor = cardBorder,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top row: optional CH N badge + title + "+ Today" shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!titleStartsWithChapterPrefix) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(radii.badge))
                                .background(subjectColor.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            BasicText(
                                text = "CH ${chapter.chapterIndex}",
                                style = typography.bodySmall.tabular().copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = subjectColor,
                                ),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = chapter.chapterTitle,
                            style = typography.titleMedium.copy(color = colors.textPrimary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        BasicText(
                            text = "${chapter.completedCount}/3 stages",
                            style = typography.bodySmall.tabular().copy(
                                fontSize = 12.sp,
                                color = if (chapter.isMastered) colors.semanticMastery else colors.textSecondary,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                val hasPinnedStages = chapter.pinnedStagesToday.isNotEmpty()
                val pillShape = RoundedCornerShape(radii.pill)
                Box(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(if (hasPinnedStages) colors.surfaceFeatured else colors.surfaceElevated)
                        .border(
                            width = 1.dp,
                            color = if (hasPinnedStages) colors.accentPrimary else colors.borderTactile,
                            shape = pillShape,
                        )
                        .clickable(role = Role.Button) {
                            feedback.performLightClick(view)
                            onPinToToday()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    BasicText(
                        text = if (hasPinnedStages) "In Today" else "+ Today",
                        style = typography.bodySmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentPrimaryGlow,
                        ),
                    )
                }
            }

            // 3 interactive mastery stage toggles (Read | Practice | Review)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExamStage.entries.forEach { stage ->
                    ExamStageMasteryButton(
                        stage = stage,
                        completed = chapter.isStageCompleted(stage),
                        isPinnedToday = stage in chapter.pinnedStagesToday,
                        onClick = { onToggleStage(stage) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamStageMasteryButton(
    stage: ExamStage,
    completed: Boolean,
    isPinnedToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed = rememberTactilePressedState(interactionSource = interactionSource, enabled = true)
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 2.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "stagePressOffset",
    )

    val bg by animateColorAsState(
        targetValue = when {
            completed -> colors.semanticMastery.copy(alpha = 0.18f)
            isPinnedToday -> colors.surfaceFeatured
            else -> colors.surfaceElevated
        },
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 550f),
        label = "stageBg",
    )
    val border by animateColorAsState(
        targetValue = when {
            completed -> colors.semanticMastery
            isPinnedToday -> colors.accentPrimary
            else -> colors.borderSubtle
        },
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 550f),
        label = "stageBorder",
    )

    val stageShape = RoundedCornerShape(radii.badge)

    Column(
        modifier = modifier
            .height(48.dp)
            .offset { IntOffset(0, pressOffset.roundToPx()) }
            .clip(stageShape)
            .background(bg)
            .border(width = 1.5.dp, color = border, shape = stageShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Checkbox,
            ) {
                feedback.performLightClick(view)
                onClick()
            }
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (completed) {
                StudyCheckIcon(tint = colors.semanticMastery, size = 12.dp)
            }
            BasicText(
                text = stage.displayLabel(),
                style = typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        completed -> colors.semanticMastery
                        isPinnedToday -> colors.accentPrimaryGlow
                        else -> colors.textSecondary
                    },
                ),
                maxLines = 1,
            )
        }
        if (isPinnedToday && !completed) {
            BasicText(
                text = "In Today",
                style = typography.bodySmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.accentPrimaryGlow,
                ),
                maxLines = 1,
            )
        }
    }
}
