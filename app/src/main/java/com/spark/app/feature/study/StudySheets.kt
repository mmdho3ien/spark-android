package com.spark.app.feature.study

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.core.designsystem.components.DrumWheelPicker
import com.spark.app.core.designsystem.components.PrimaryPillButton
import com.spark.app.core.designsystem.components.SegmentedOption
import com.spark.app.core.designsystem.components.SparkBottomSheet
import com.spark.app.core.designsystem.components.SparkDarkTextField
import com.spark.app.core.designsystem.components.SparkSegmentedPillSelector
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.core.designsystem.tabular
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.Book
import com.spark.app.domain.model.ExamStage
import java.time.LocalDate

/**
 * T4.1 — Fast Book Creation sheet:
 * Book Name input + 6-color Pastel-Vivid palette picker + DrumWheelPicker (1..30 chapters).
 */
@Composable
fun AddBookSheet(
    draft: AddBookDraft,
    onNameChange: (String) -> Unit,
    onColorSelected: (String) -> Unit,
    onChapterCountChange: (Int) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    SparkBottomSheet(
        title = "New Book",
        onDismiss = onDismiss,
        bodySpacing = 18.dp,
        footer = {
            PrimaryPillButton(
                text = "Create Book",
                onClick = onSubmit,
                enabled = draft.canSubmit,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        SparkDarkTextField(
            value = draft.name,
            onValueChange = onNameChange,
            placeholder = "Book or subject name",
            onDone = { if (draft.canSubmit) onSubmit() },
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BasicText(
                text = "SUBJECT COLOR",
                style = typography.sectionOverline.copy(color = colors.textSecondary),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SubjectColorPalette.options.forEach { option ->
                    val swatchColor = SubjectColorPalette.resolve(option.key, colors)
                    val isSelected = draft.colorKey.equals(option.key, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(swatchColor.copy(alpha = if (isSelected) 1f else 0.72f))
                            .border(
                                width = if (isSelected) 3.dp else 1.5.dp,
                                color = if (isSelected) colors.textPrimary else colors.borderSubtle,
                                shape = CircleShape,
                            )
                            .clickable(role = Role.RadioButton) {
                                feedback.performLightClick(view)
                                onColorSelected(option.key)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            StudyCheckIcon(tint = colors.bgCanvas, size = 18.dp)
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "CHAPTERS",
                    style = typography.sectionOverline.copy(color = colors.textSecondary),
                )
                BasicText(
                    text = "Auto-creates Chapter 1–${draft.chapterCount}",
                    style = typography.bodySmall.tabular().copy(color = colors.textMuted),
                )
            }

            DrumWheelPicker(
                range = StudyViewModel.MIN_BOOK_CHAPTERS..StudyViewModel.MAX_BOOK_CHAPTERS,
                selectedValue = draft.chapterCount,
                onValueChange = onChapterCountChange,
                itemHeight = 46.dp,
                labelFormatter = { "$it" },
            )
        }
    }
}

/**
 * T4.2 — Sub-5s Homework Composer sheet:
 * Book color pills + Title + Quick Deadline chips (Today / Tomorrow / Custom date offset).
 */
@Composable
fun AddHomeworkSheet(
    draft: AddHomeworkDraft,
    books: List<Book>,
    today: LocalDate,
    onBookSelected: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onDeadlinePresetSelected: (HomeworkDeadlinePreset) -> Unit,
    onCustomOffsetChange: (Int) -> Unit,
    onCreateBookFirst: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    val deadlineOptions = remember {
        HomeworkDeadlinePreset.entries.map { preset ->
            SegmentedOption(value = preset, label = preset.label)
        }
    }

    SparkBottomSheet(
        title = "New Homework",
        onDismiss = onDismiss,
        bodySpacing = 18.dp,
        footer = {
            if (books.isEmpty()) {
                PrimaryPillButton(
                    text = "Add a Book First",
                    onClick = onCreateBookFirst,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                PrimaryPillButton(
                    text = "Add Homework",
                    onClick = onSubmit,
                    enabled = draft.canSubmit,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) {
        if (books.isEmpty()) {
            BasicText(
                text = "Create at least one Book first so homework links cleanly to your subject palette.",
                style = typography.bodyMedium.copy(color = colors.textSecondary),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText(
                    text = "BOOK",
                    style = typography.sectionOverline.copy(color = colors.textSecondary),
                )
                BookColorPillRow(
                    books = books,
                    selectedBookId = draft.selectedBookId,
                    onBookSelected = onBookSelected,
                )
            }

            SparkDarkTextField(
                value = draft.title,
                onValueChange = onTitleChange,
                placeholder = "e.g. Problem set 4, Exercises 1–12",
                onDone = { if (draft.canSubmit) onSubmit() },
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "DEADLINE",
                        style = typography.sectionOverline.copy(color = colors.textSecondary),
                    )
                    if (draft.deadlinePreset != HomeworkDeadlinePreset.CUSTOM) {
                        BasicText(
                            text = formatShortStudyDate(draft.resolveDueDate(today)),
                            style = typography.bodySmall.tabular().copy(
                                color = colors.accentPrimaryGlow,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }

                SparkSegmentedPillSelector(
                    options = deadlineOptions,
                    selected = draft.deadlinePreset,
                    onSelected = onDeadlinePresetSelected,
                )

                if (draft.deadlinePreset == HomeworkDeadlinePreset.CUSTOM) {
                    DateOffsetStepperRow(
                        daysFromToday = draft.customOffsetDays,
                        minDays = 2,
                        maxDays = 60,
                        quickOffsets = listOf(3, 5, 7, 14),
                        today = today,
                        onDaysChange = onCustomOffsetChange,
                    )
                }
            }
        }
    }
}

/**
 * T4.3 — Add Exam sheet:
 * Select Book -> optional Title -> scrollable height-capped chapter chips -> Exam Date selector.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExamSheet(
    draft: AddExamDraft,
    books: List<Book>,
    today: LocalDate,
    onBookSelected: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onToggleChapter: (Int) -> Unit,
    onToggleSelectAllChapters: () -> Unit,
    onDaysFromTodayChange: (Int) -> Unit,
    onCreateBookFirst: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val selectedBook = remember(books, draft.selectedBookId) {
        books.firstOrNull { it.id == draft.selectedBookId }
    }

    SparkBottomSheet(
        title = "New Exam",
        onDismiss = onDismiss,
        bodySpacing = 18.dp,
        footer = {
            if (books.isEmpty()) {
                PrimaryPillButton(
                    text = "Add a Book First",
                    onClick = onCreateBookFirst,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                PrimaryPillButton(
                    text = "Create Exam",
                    onClick = onSubmit,
                    enabled = draft.canSubmit,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) {
        if (books.isEmpty()) {
            BasicText(
                text = "Create a Book with chapters first so Spark can track 3-stage mastery for your exam.",
                style = typography.bodyMedium.copy(color = colors.textSecondary),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText(
                    text = "BOOK",
                    style = typography.sectionOverline.copy(color = colors.textSecondary),
                )
                BookColorPillRow(
                    books = books,
                    selectedBookId = draft.selectedBookId,
                    onBookSelected = onBookSelected,
                )
            }

            SparkDarkTextField(
                value = draft.title,
                onValueChange = onTitleChange,
                placeholder = selectedBook?.let { "${it.name} Exam (optional)" } ?: "Exam title (optional)",
            )

            if (selectedBook != null) {
                val sortedChapters = remember(selectedBook.chapters) {
                    selectedBook.chapters.sortedBy { it.index }
                }
                val allSelected = sortedChapters.isNotEmpty() &&
                    draft.selectedChapterIndices.size == sortedChapters.size

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            text = "CHAPTERS (${draft.selectedChapterIndices.size}/${sortedChapters.size})",
                            style = typography.sectionOverline.tabular().copy(color = colors.textSecondary),
                        )
                        BasicText(
                            text = if (allSelected) "Clear" else "Select All",
                            style = typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.accentPrimaryGlow,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(radii.pill))
                                .clickable(role = Role.Button) {
                                    feedback.performLightClick(view)
                                    onToggleSelectAllChapters()
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            sortedChapters.forEach { chapter ->
                                val selected = chapter.index in draft.selectedChapterIndices
                                val chipShape = RoundedCornerShape(radii.pill)
                                Row(
                                    modifier = Modifier
                                        .clip(chipShape)
                                        .background(if (selected) colors.surfaceFeatured else colors.surfaceElevated)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) colors.accentPrimary else colors.borderSubtle,
                                            shape = chipShape,
                                        )
                                        .clickable(role = Role.Checkbox) {
                                            feedback.performLightClick(view)
                                            onToggleChapter(chapter.index)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (selected) {
                                        StudyCheckIcon(tint = colors.accentPrimaryGlow, size = 12.dp)
                                    }
                                    BasicText(
                                        text = chapter.title,
                                        style = typography.bodySmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.textPrimary else colors.textSecondary,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText(
                    text = "EXAM DATE",
                    style = typography.sectionOverline.copy(color = colors.textSecondary),
                )

                DateOffsetStepperRow(
                    daysFromToday = draft.daysFromToday,
                    minDays = 0,
                    maxDays = 180,
                    quickOffsets = listOf(3, 7, 14, 30),
                    today = today,
                    onDaysChange = onDaysFromTodayChange,
                )
            }
        }
    }
}

/**
 * T4.3 — Compact stage-picker bottom sheet for pinning an Exam Chapter Stage to Today.
 */
@Composable
fun ExamStagePickerSheet(
    draft: ExamStagePickerDraft,
    chapterDetail: ExamChapterDetailUiState?,
    onStageSelected: (ExamStage) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii

    SparkBottomSheet(
        title = "Pin Stage to Today",
        onDismiss = onDismiss,
        bodySpacing = 12.dp,
    ) {
        BasicText(
            text = "Pick which mastery stage of ${draft.chapterTitle} to add to Today.",
            style = typography.bodyMedium.copy(color = colors.textSecondary),
        )

        ExamStage.entries.forEach { stage ->
            val isCompleted = chapterDetail?.isStageCompleted(stage) == true
            val isAlreadyPinned = chapterDetail?.pinnedStagesToday?.contains(stage) == true
            val subtitle = when (stage) {
                ExamStage.READ -> "Read & understand core material"
                ExamStage.PRACTICE -> "Exercises, problems & drills"
                ExamStage.REVIEW -> "Final active recall mastery"
            }

            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                variant = TactileCardVariant.Compact,
                enabled = !isAlreadyPinned,
                borderColor = when {
                    isAlreadyPinned -> colors.borderSubtle
                    isCompleted -> colors.semanticMastery.copy(alpha = 0.55f)
                    else -> colors.borderTactile
                },
                lipColor = when {
                    isAlreadyPinned -> colors.borderSubtle
                    isCompleted -> colors.semanticMastery.copy(alpha = 0.30f)
                    else -> colors.borderTactile
                },
                onClick = { onStageSelected(stage) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        BasicText(
                            text = stage.displayLabel(),
                            style = typography.titleMedium.copy(color = colors.textPrimary),
                        )
                        BasicText(
                            text = subtitle,
                            style = typography.bodySmall.copy(color = colors.textSecondary),
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    val badgeText = when {
                        isAlreadyPinned -> "In Today"
                        isCompleted -> "Done · +Today"
                        else -> "+${XpRankEngine.EXAM_STAGE_XP} XP"
                    }
                    val badgeColor = when {
                        isAlreadyPinned -> colors.textMuted
                        isCompleted -> colors.semanticMastery
                        else -> colors.semanticXp
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(radii.pill))
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        BasicText(
                            text = badgeText,
                            style = typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }
            }
        }
    }
}

/**
 * T4.4 — Minimal 1–20 Exam Grade Logger bottom sheet (intentionally without SparkMascot).
 */
@Composable
fun LogScoreSheet(
    draft: LogScoreDraft,
    onScoreChange: (Int) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii

    val scoreColor = subjectScoreAccent(draft.selectedScore, colors)
    val baseXp = when (draft.selectedScore) {
        in 18..20 -> XpRankEngine.EXAM_SCORE_HIGH_XP
        in 14..17 -> XpRankEngine.EXAM_SCORE_MEDIUM_XP
        else -> XpRankEngine.EXAM_SCORE_CLOSURE_XP
    }
    val tierLabel = when (draft.selectedScore) {
        in 18..20 -> "High Score Bonus"
        in 14..17 -> "Solid Score Bonus"
        else -> "Closure Bonus"
    }

    SparkBottomSheet(
        title = "Log Score",
        onDismiss = onDismiss,
        bodySpacing = 16.dp,
        horizontalAlignment = Alignment.CenterHorizontally,
        footer = {
            PrimaryPillButton(
                text = "Log Score",
                onClick = onSubmit,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BasicText(
                text = "What score did you get?",
                style = typography.titleMedium.copy(
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                ),
            )
            BasicText(
                text = draft.examTitle,
                style = typography.bodySmall.copy(
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        DrumWheelPicker(
            range = StudyViewModel.MIN_EXAM_SCORE..StudyViewModel.MAX_EXAM_SCORE,
            selectedValue = draft.selectedScore,
            onValueChange = onScoreChange,
            itemHeight = 48.dp,
            labelFormatter = { "$it / 20" },
        )

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(radii.pill))
                .background(colors.surfaceElevated)
                .border(1.dp, scoreColor.copy(alpha = 0.5f), RoundedCornerShape(radii.pill))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                text = tierLabel,
                style = typography.bodySmall.copy(
                    color = colors.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            BasicText(
                text = "+$baseXp XP",
                style = typography.bodySmall.copy(
                    color = colors.semanticXp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
    }
}

@Composable
private fun BookColorPillRow(
    books: List<Book>,
    selectedBookId: String,
    onBookSelected: (String) -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = books, key = { it.id }) { book ->
            val selected = book.id == selectedBookId
            val subjectColor = SubjectColorPalette.resolve(book.colorKey, colors)
            val pillShape = RoundedCornerShape(radii.pill)

            Row(
                modifier = Modifier
                    .clip(pillShape)
                    .background(if (selected) subjectColor.copy(alpha = 0.22f) else colors.surfaceElevated)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) subjectColor else colors.borderSubtle,
                        shape = pillShape,
                    )
                    .clickable(role = Role.RadioButton) {
                        feedback.performLightClick(view)
                        onBookSelected(book.id)
                    }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(subjectColor),
                )
                BasicText(
                    text = book.name,
                    style = typography.bodySmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) colors.textPrimary else colors.textSecondary,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DateOffsetStepperRow(
    daysFromToday: Int,
    minDays: Int,
    maxDays: Int,
    quickOffsets: List<Int>,
    today: LocalDate,
    onDaysChange: (Int) -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickOffsets.forEach { offset ->
                val isSelected = daysFromToday == offset
                val chipShape = RoundedCornerShape(radii.pill)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(chipShape)
                        .background(if (isSelected) colors.surfaceFeatured else colors.surfaceElevated)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) colors.accentPrimary else colors.borderSubtle,
                            shape = chipShape,
                        )
                        .clickable(role = Role.RadioButton) {
                            feedback.performLightClick(view)
                            onDaysChange(offset)
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "+${offset}d",
                        style = typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) colors.accentPrimaryGlow else colors.textSecondary,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }
        }

        val stepperShape = RoundedCornerShape(radii.compactCard)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(stepperShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.borderSubtle, stepperShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepperButton(
                label = "−",
                enabled = daysFromToday > minDays,
                onClick = { onDaysChange((daysFromToday - 1).coerceAtLeast(minDays)) },
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val targetDate = today.plusDays(daysFromToday.toLong())
                BasicText(
                    text = formatShortStudyDate(targetDate),
                    style = typography.titleMedium.tabular().copy(
                        color = colors.textPrimary,
                    ),
                )
                val offsetCaption = when (daysFromToday) {
                    0 -> "Today"
                    1 -> "Tomorrow"
                    else -> "in $daysFromToday days"
                }
                BasicText(
                    text = offsetCaption,
                    style = typography.bodySmall.tabular().copy(
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                    ),
                )
            }
            StepperButton(
                label = "+",
                enabled = daysFromToday < maxDays,
                onClick = { onDaysChange((daysFromToday + 1).coerceAtMost(maxDays)) },
            )
        }
    }
}

@Composable
private fun StepperButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (enabled) colors.trackBg else colors.surfaceTactile)
            .border(1.dp, colors.borderSubtle, CircleShape)
            .clickable(enabled = enabled, role = Role.Button) {
                feedback.performLightClick(view)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = label,
            style = typography.titleMedium.copy(
                color = if (enabled) colors.textPrimary else colors.textMuted,
            ),
        )
    }
}

internal fun subjectScoreAccent(score: Int, colors: com.spark.app.core.designsystem.SparkColors): Color =
    when (score) {
        in 18..20 -> colors.semanticMastery
        in 14..17 -> colors.accentPrimary
        else -> colors.textSecondary
    }
