package com.spark.app.feature.study

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.SparkColors
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.core.designsystem.components.CompactPrimaryPillButton
import com.spark.app.core.designsystem.components.SparkDarkTextField
import com.spark.app.core.designsystem.components.SparkEmptyState
import com.spark.app.core.designsystem.components.SparkUnderlineTabs
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.core.designsystem.components.ThickProgressBar
import com.spark.app.core.designsystem.components.UnderlineTabItem
import com.spark.app.core.designsystem.tabular
import com.spark.app.domain.model.Homework

/**
 * Study Hub screen (Phase 4 Part 1: T4.1–T4.4).
 *
 * Composition:
 * 1. Editorial Header (`Study` + top-right Focus Timer trigger wired for T4.5)
 * 2. Custom Compose Foundation underline tabs (`Exams` | `Homework` | `Books`)
 * 3. Segment content:
 *    - Exams: upcoming exams with Readiness Pulse & progress bar, collapsible Awaiting Score, collapsed Archived
 *    - Homework: sub-5s homework list with checkbox XP & one-tap `+ Today` bidirectional sync
 *    - Books: subject color cards with expandable chapters & inline rename
 */
@Composable
fun StudyScreen(
    onOpenExamDetail: (String) -> Unit,
    onOpenFocusTimer: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StudyViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    StudyScreenContent(
        uiState = uiState,
        onOpenExamDetail = onOpenExamDetail,
        onOpenFocusTimer = onOpenFocusTimer,
        onSelectSegment = viewModel::selectSegment,
        onDismissBanner = viewModel::dismissBanner,
        // Books
        onOpenAddBook = viewModel::openAddBookSheet,
        onDismissAddBook = viewModel::dismissAddBookSheet,
        onAddBookNameChange = viewModel::updateAddBookName,
        onAddBookColorSelected = viewModel::updateAddBookColor,
        onAddBookChapterCountChange = viewModel::updateAddBookChapterCount,
        onSubmitAddBook = viewModel::submitAddBook,
        onToggleBookExpanded = viewModel::toggleBookExpanded,
        onStartRenameChapter = viewModel::startRenameChapter,
        onRenameChapterTitleChange = viewModel::updateChapterRenameTitle,
        onCommitRenameChapter = viewModel::commitChapterRename,
        onCancelRenameChapter = viewModel::cancelChapterRename,
        onDeleteBook = viewModel::deleteBook,
        // Homework
        onOpenAddHomework = viewModel::openAddHomeworkSheet,
        onDismissAddHomework = viewModel::dismissAddHomeworkSheet,
        onAddHomeworkBookSelected = viewModel::updateAddHomeworkBook,
        onAddHomeworkTitleChange = viewModel::updateAddHomeworkTitle,
        onAddHomeworkDeadlinePresetSelected = viewModel::updateAddHomeworkDeadlinePreset,
        onAddHomeworkCustomOffsetChange = viewModel::updateAddHomeworkCustomOffsetDays,
        onSubmitAddHomework = viewModel::submitAddHomework,
        onToggleHomework = viewModel::toggleHomeworkCompletion,
        onPinHomeworkToToday = viewModel::pinHomeworkToToday,
        onDeleteHomework = viewModel::deleteHomework,
        // Exams & Score Logger
        onOpenAddExam = viewModel::openAddExamSheet,
        onDismissAddExam = viewModel::dismissAddExamSheet,
        onAddExamBookSelected = viewModel::updateAddExamBook,
        onAddExamTitleChange = viewModel::updateAddExamTitle,
        onToggleAddExamChapter = viewModel::toggleAddExamChapter,
        onToggleSelectAllExamChapters = viewModel::toggleSelectAllAddExamChapters,
        onAddExamDaysChange = viewModel::updateAddExamDaysFromToday,
        onSubmitAddExam = viewModel::submitAddExam,
        onToggleAwaitingScoreSection = viewModel::toggleAwaitingScoreSection,
        onToggleArchivedSection = viewModel::toggleArchivedSection,
        onOpenLogScore = viewModel::openLogScoreSheet,
        onDismissLogScore = viewModel::dismissLogScoreSheet,
        onLogScoreValueChange = viewModel::updateLogScoreValue,
        onSubmitLogScore = viewModel::submitExamScore,
        modifier = modifier,
    )
}

@Composable
private fun StudyScreenContent(
    uiState: StudyUiState,
    onOpenExamDetail: (String) -> Unit,
    onOpenFocusTimer: () -> Unit,
    onSelectSegment: (StudySegment) -> Unit,
    onDismissBanner: () -> Unit,
    onOpenAddBook: () -> Unit,
    onDismissAddBook: () -> Unit,
    onAddBookNameChange: (String) -> Unit,
    onAddBookColorSelected: (String) -> Unit,
    onAddBookChapterCountChange: (Int) -> Unit,
    onSubmitAddBook: () -> Unit,
    onToggleBookExpanded: (String) -> Unit,
    onStartRenameChapter: (String, Int, String) -> Unit,
    onRenameChapterTitleChange: (String) -> Unit,
    onCommitRenameChapter: () -> Unit,
    onCancelRenameChapter: () -> Unit,
    onDeleteBook: (String) -> Unit,
    onOpenAddHomework: () -> Unit,
    onDismissAddHomework: () -> Unit,
    onAddHomeworkBookSelected: (String) -> Unit,
    onAddHomeworkTitleChange: (String) -> Unit,
    onAddHomeworkDeadlinePresetSelected: (HomeworkDeadlinePreset) -> Unit,
    onAddHomeworkCustomOffsetChange: (Int) -> Unit,
    onSubmitAddHomework: () -> Unit,
    onToggleHomework: (Homework) -> Unit,
    onPinHomeworkToToday: (Homework) -> Unit,
    onDeleteHomework: (String) -> Unit,
    onOpenAddExam: () -> Unit,
    onDismissAddExam: () -> Unit,
    onAddExamBookSelected: (String) -> Unit,
    onAddExamTitleChange: (String) -> Unit,
    onToggleAddExamChapter: (Int) -> Unit,
    onToggleSelectAllExamChapters: () -> Unit,
    onAddExamDaysChange: (Int) -> Unit,
    onSubmitAddExam: () -> Unit,
    onToggleAwaitingScoreSection: () -> Unit,
    onToggleArchivedSection: () -> Unit,
    onOpenLogScore: (String) -> Unit,
    onDismissLogScore: () -> Unit,
    onLogScoreValueChange: (Int) -> Unit,
    onSubmitLogScore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val spacing = SparkTheme.spacing

    val tabItems = remember(uiState.upcomingExams.size, uiState.homeworkItems.size, uiState.books.size) {
        listOf(
            UnderlineTabItem(
                value = StudySegment.EXAMS,
                label = StudySegment.EXAMS.label,
                badge = uiState.upcomingExams.size.takeIf { it > 0 }?.toString(),
            ),
            UnderlineTabItem(
                value = StudySegment.HOMEWORK,
                label = StudySegment.HOMEWORK.label,
                badge = uiState.homeworkItems.count { !it.homework.isCompleted }.takeIf { it > 0 }?.toString(),
            ),
            UnderlineTabItem(
                value = StudySegment.BOOKS,
                label = StudySegment.BOOKS.label,
                badge = uiState.books.size.takeIf { it > 0 }?.toString(),
            ),
        )
    }

    val rawBooks = remember(uiState.books) { uiState.books.map { it.book } }
    var lastBanner by remember { mutableStateOf(uiState.bannerMessage) }
    if (uiState.bannerMessage != null) {
        lastBanner = uiState.bannerMessage
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
        ) {
            // 1. Editorial Header + Focus Timer trigger
            item(key = "study_header") {
                StudyEditorialHeader(
                    onOpenFocusTimer = onOpenFocusTimer,
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                )
            }

            // Optional transient XP / Rank-Up / Pin banner
            item(key = "study_banner") {
                AnimatedVisibility(
                    visible = uiState.bannerMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val banner = uiState.bannerMessage ?: lastBanner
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

            // 2. Clean Underline Tab Switcher (Exams | Homework | Books)
            item(key = "study_segments") {
                SparkUnderlineTabs(
                    tabs = tabItems,
                    selected = uiState.selectedSegment,
                    onSelected = onSelectSegment,
                    modifier = Modifier
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(top = 14.dp),
                )
            }

            // 3. Active Segment Content
            when (uiState.selectedSegment) {
                StudySegment.EXAMS -> {
                    item(key = "exams_header") {
                        SegmentActionHeader(
                            title = "Upcoming Exams",
                            countLabel = if (uiState.upcomingExams.isNotEmpty()) "${uiState.upcomingExams.size}" else null,
                            addLabel = "Add Exam",
                            onAddClick = onOpenAddExam,
                            modifier = Modifier
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(top = 22.dp, bottom = 12.dp),
                        )
                    }

                    if (uiState.upcomingExams.isEmpty()) {
                        item(key = "exams_empty") {
                            SparkEmptyState(
                                headline = "No upcoming exams",
                                subtitle = "Track chapters through Read, Practice & Review with live Readiness Pulse.",
                                ctaLabel = "Create First Exam",
                                onCtaClick = onOpenAddExam,
                                ctaLeadingIcon = { StudyPlusIcon(tint = colors.ctaPrimaryText, size = 16.dp) },
                                modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = uiState.upcomingExams,
                            key = { _, item -> "exam_${item.exam.id}" },
                        ) { index, examCard ->
                            UpcomingExamCard(
                                item = examCard,
                                onClick = { onOpenExamDetail(examCard.exam.id) },
                                modifier = Modifier
                                    .padding(horizontal = spacing.screenHorizontal)
                                    .padding(top = if (index == 0) 0.dp else spacing.cardStackStandard),
                            )
                        }
                    }

                    // Collapsible Awaiting Score Section (T4.4)
                    if (uiState.awaitingScoreExams.isNotEmpty()) {
                        item(key = "awaiting_score_header") {
                            CollapsibleSectionHeader(
                                title = "Awaiting Score",
                                count = uiState.awaitingScoreExams.size,
                                expanded = uiState.awaitingScoreExpanded,
                                accentColor = colors.accentPrimaryGlow,
                                onToggle = onToggleAwaitingScoreSection,
                                modifier = Modifier
                                    .padding(horizontal = spacing.screenHorizontal)
                                    .padding(top = 24.dp, bottom = 10.dp),
                            )
                        }

                        if (uiState.awaitingScoreExpanded) {
                            itemsIndexed(
                                items = uiState.awaitingScoreExams,
                                key = { _, item -> "awaiting_${item.exam.id}" },
                            ) { index, examCard ->
                                AwaitingScoreExamCard(
                                    item = examCard,
                                    onCardClick = { onOpenExamDetail(examCard.exam.id) },
                                    onLogScoreClick = { onOpenLogScore(examCard.exam.id) },
                                    modifier = Modifier
                                        .padding(horizontal = spacing.screenHorizontal)
                                        .padding(top = if (index == 0) 0.dp else spacing.cardStackStandard),
                                )
                            }
                        }
                    }

                    // Collapsed Archived Exams Section (T4.4)
                    if (uiState.archivedExams.isNotEmpty()) {
                        item(key = "archived_header") {
                            CollapsibleSectionHeader(
                                title = "Archived",
                                count = uiState.archivedExams.size,
                                expanded = uiState.archivedExpanded,
                                accentColor = colors.textSecondary,
                                onToggle = onToggleArchivedSection,
                                modifier = Modifier
                                    .padding(horizontal = spacing.screenHorizontal)
                                    .padding(top = 24.dp, bottom = 10.dp),
                            )
                        }

                        if (uiState.archivedExpanded) {
                            itemsIndexed(
                                items = uiState.archivedExams,
                                key = { _, item -> "archived_${item.exam.id}" },
                            ) { index, examCard ->
                                ArchivedExamRow(
                                    item = examCard,
                                    onClick = { onOpenExamDetail(examCard.exam.id) },
                                    modifier = Modifier
                                        .padding(horizontal = spacing.screenHorizontal)
                                        .padding(top = if (index == 0) 0.dp else spacing.cardStackCompact),
                                )
                            }
                        }
                    }
                }

                StudySegment.HOMEWORK -> {
                    val completedCount = uiState.homeworkItems.count { it.homework.isCompleted }
                    val totalCount = uiState.homeworkItems.size

                    item(key = "homework_header") {
                        SegmentActionHeader(
                            title = "Homework",
                            countLabel = if (totalCount > 0) "$completedCount/$totalCount" else null,
                            addLabel = "Add",
                            onAddClick = onOpenAddHomework,
                            modifier = Modifier
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(top = 22.dp, bottom = 12.dp),
                        )
                    }

                    if (uiState.homeworkItems.isEmpty()) {
                        item(key = "homework_empty") {
                            SparkEmptyState(
                                headline = "All caught up on homework",
                                subtitle = "Log assignments in seconds and pin them straight to Today.",
                                ctaLabel = "Add Homework",
                                onCtaClick = onOpenAddHomework,
                                ctaLeadingIcon = { StudyPlusIcon(tint = colors.ctaPrimaryText, size = 16.dp) },
                                modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = uiState.homeworkItems,
                            key = { _, item -> "hw_${item.homework.id}" },
                        ) { index, hwItem ->
                            HomeworkRowCard(
                                item = hwItem,
                                onToggleComplete = { onToggleHomework(hwItem.homework) },
                                onPinToToday = { onPinHomeworkToToday(hwItem.homework) },
                                onDelete = { onDeleteHomework(hwItem.homework.id) },
                                modifier = Modifier
                                    .padding(horizontal = spacing.screenHorizontal)
                                    .padding(top = if (index == 0) 0.dp else spacing.cardStackCompact),
                            )
                        }
                    }
                }

                StudySegment.BOOKS -> {
                    item(key = "books_header") {
                        SegmentActionHeader(
                            title = "Your Books",
                            countLabel = if (uiState.books.isNotEmpty()) "${uiState.books.size}" else null,
                            addLabel = "Add Book",
                            onAddClick = onOpenAddBook,
                            modifier = Modifier
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(top = 22.dp, bottom = 12.dp),
                        )
                    }

                    if (uiState.books.isEmpty()) {
                        item(key = "books_empty") {
                            SparkEmptyState(
                                headline = "No books added yet",
                                subtitle = "Pick a subject color and chapter count — Spark generates chapters automatically.",
                                ctaLabel = "Create First Book",
                                onCtaClick = onOpenAddBook,
                                ctaLeadingIcon = { StudyPlusIcon(tint = colors.ctaPrimaryText, size = 16.dp) },
                                modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = uiState.books,
                            key = { _, item -> "book_${item.book.id}" },
                        ) { index, bookItem ->
                            BookExpandableCard(
                                item = bookItem,
                                renameDraft = uiState.chapterRenameDraft?.takeIf { it.bookId == bookItem.book.id },
                                onToggleExpand = { onToggleBookExpanded(bookItem.book.id) },
                                onStartRenameChapter = { chapterIndex, title ->
                                    onStartRenameChapter(bookItem.book.id, chapterIndex, title)
                                },
                                onRenameTitleChange = onRenameChapterTitleChange,
                                onCommitRename = onCommitRenameChapter,
                                onCancelRename = onCancelRenameChapter,
                                onDeleteBook = { onDeleteBook(bookItem.book.id) },
                                modifier = Modifier
                                    .padding(horizontal = spacing.screenHorizontal)
                                    .padding(top = if (index == 0) 0.dp else spacing.cardStackStandard),
                            )
                        }
                    }
                }
            }
        }
    }

    // Sheets (all rendered in-window via SparkBottomSheet)
    uiState.addBookDraft?.let { draft ->
        AddBookSheet(
            draft = draft,
            onNameChange = onAddBookNameChange,
            onColorSelected = onAddBookColorSelected,
            onChapterCountChange = onAddBookChapterCountChange,
            onSubmit = onSubmitAddBook,
            onDismiss = onDismissAddBook,
        )
    }

    uiState.addHomeworkDraft?.let { draft ->
        AddHomeworkSheet(
            draft = draft,
            books = rawBooks,
            today = uiState.today,
            onBookSelected = onAddHomeworkBookSelected,
            onTitleChange = onAddHomeworkTitleChange,
            onDeadlinePresetSelected = onAddHomeworkDeadlinePresetSelected,
            onCustomOffsetChange = onAddHomeworkCustomOffsetChange,
            onCreateBookFirst = {
                onDismissAddHomework()
                onSelectSegment(StudySegment.BOOKS)
                onOpenAddBook()
            },
            onSubmit = onSubmitAddHomework,
            onDismiss = onDismissAddHomework,
        )
    }

    uiState.addExamDraft?.let { draft ->
        AddExamSheet(
            draft = draft,
            books = rawBooks,
            today = uiState.today,
            onBookSelected = onAddExamBookSelected,
            onTitleChange = onAddExamTitleChange,
            onToggleChapter = onToggleAddExamChapter,
            onToggleSelectAllChapters = onToggleSelectAllExamChapters,
            onDaysFromTodayChange = onAddExamDaysChange,
            onCreateBookFirst = {
                onDismissAddExam()
                onSelectSegment(StudySegment.BOOKS)
                onOpenAddBook()
            },
            onSubmit = onSubmitAddExam,
            onDismiss = onDismissAddExam,
        )
    }

    uiState.logScoreDraft?.let { draft ->
        LogScoreSheet(
            draft = draft,
            onScoreChange = onLogScoreValueChange,
            onSubmit = onSubmitLogScore,
            onDismiss = onDismissLogScore,
        )
    }
}

@Composable
private fun StudyEditorialHeader(
    onOpenFocusTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = "Study",
            style = typography.displayLarge.copy(color = colors.textPrimary),
            maxLines = 1,
        )

        // Balanced secondary Focus Timer pill (38dp height matching CompactPrimaryPillButton)
        val pillShape = RoundedCornerShape(radii.pill)
        Row(
            modifier = Modifier
                .height(38.dp)
                .clip(pillShape)
                .background(colors.surfaceElevated)
                .border(width = 1.5.dp, color = colors.accentPrimary.copy(alpha = 0.7f), shape = pillShape)
                .clickable(role = Role.Button) {
                    feedback.performLightClick(view)
                    onOpenFocusTimer()
                }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            FocusTimerIcon(tint = colors.accentPrimaryGlow, size = 16.dp)
            BasicText(
                text = "Focus",
                style = typography.compactCtaLabel.copy(color = colors.textPrimary),
            )
        }
    }
}

@Composable
internal fun StudyBannerCard(
    banner: StudyBannerMessage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        variant = TactileCardVariant.Compact,
        containerColor = colors.surfaceFeatured,
        borderColor = colors.accentPrimary,
        lipColor = colors.accentPrimaryDark,
        onClick = onDismiss,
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
                    text = banner.title,
                    style = typography.titleMedium.copy(color = colors.textPrimary),
                )
                BasicText(
                    text = banner.subtitle,
                    style = typography.bodySmall.copy(color = colors.semanticXp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            StudyCloseIcon(tint = colors.textSecondary, size = 14.dp)
        }
    }
}

@Composable
private fun SegmentActionHeader(
    title: String,
    countLabel: String?,
    addLabel: String,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                text = title,
                style = typography.sectionTitle.copy(color = colors.textPrimary),
            )
            if (countLabel != null) {
                BasicText(
                    text = countLabel,
                    style = typography.bodySmall.tabular().copy(
                        color = colors.textMuted,
                    ),
                )
            }
        }

        CompactPrimaryPillButton(
            text = addLabel,
            onClick = onAddClick,
            leadingIcon = { StudyPlusIcon(tint = colors.ctaPrimaryText, size = 13.dp) },
        )
    }
}

// region Exams Segment Components

@Composable
private fun UpcomingExamCard(
    item: ExamCardUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val subjectColor = SubjectColorPalette.resolve(item.colorKey, colors)
    val pulse = item.readinessPulse
    val isMastered = pulse.totalStages > 0 && pulse.completedStages == pulse.totalStages

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        variant = TactileCardVariant.Standard,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top row: Book color tag + countdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SubjectColorTagPill(
                    label = item.bookName,
                    color = subjectColor,
                )
                BasicText(
                    text = "${pulse.countdownLabel} · ${item.examDateLabel}",
                    style = typography.bodySmall.tabular().copy(
                        color = if (pulse.daysLeft <= 1) colors.semanticDanger else colors.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }

            // Middle row: Exam title + Readiness Pulse badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = item.displayTitle,
                    style = typography.titleMedium.copy(color = colors.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(10.dp))
                ReadinessPulseBadge(pulse = pulse)
            }

            // Bottom progress row + ThickProgressBar
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "${pulse.completedStages}/${pulse.totalStages} stages · ${item.chapters.size} chapters",
                        style = typography.bodySmall.tabular().copy(
                            color = colors.textSecondary,
                        ),
                    )
                    BasicText(
                        text = "${(pulse.progressFraction * 100).toInt()}%",
                        style = typography.bodySmall.tabular().copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isMastered) colors.semanticMastery else colors.textPrimary,
                        ),
                    )
                }

                ThickProgressBar(
                    progress = pulse.progressFraction,
                    isMastery = isMastered,
                    height = 10.dp,
                )
            }
        }
    }
}

@Composable
private fun AwaitingScoreExamCard(
    item: ExamCardUiState,
    onCardClick: () -> Unit,
    onLogScoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val subjectColor = SubjectColorPalette.resolve(item.colorKey, colors)

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        variant = TactileCardVariant.Standard,
        borderColor = colors.accentPrimary.copy(alpha = 0.65f),
        lipColor = colors.accentPrimaryDark,
        onClick = onCardClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                SubjectColorTagPill(label = item.bookName, color = subjectColor)
                BasicText(
                    text = item.displayTitle,
                    style = typography.titleMedium.copy(color = colors.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = "Held ${item.examDateLabel} · ${item.readinessPulse.completedStages}/${item.readinessPulse.totalStages} stages",
                    style = typography.bodySmall.tabular().copy(
                        color = colors.textSecondary,
                    ),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            CompactPrimaryPillButton(
                text = "Log Score",
                onClick = onLogScoreClick,
            )
        }
    }
}

@Composable
private fun ArchivedExamRow(
    item: ExamCardUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val subjectColor = SubjectColorPalette.resolve(item.colorKey, colors)
    val score = item.exam.score
    val scoreAccent = if (score != null) subjectScoreAccent(score, colors) else colors.textMuted

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        variant = TactileCardVariant.Compact,
        borderColor = colors.borderSubtle,
        lipColor = colors.borderSubtle,
        onClick = onClick,
    ) {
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
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(subjectColor),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BasicText(
                        text = item.displayTitle,
                        style = typography.titleMedium.copy(color = colors.textPrimary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        text = "${item.bookName} · ${item.examDateLabel}",
                        style = typography.bodySmall.copy(color = colors.textSecondary),
                        maxLines = 1,
                    )
                }
            }

            if (score != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(radii.pill))
                        .background(scoreAccent.copy(alpha = 0.16f))
                        .border(1.dp, scoreAccent.copy(alpha = 0.55f), RoundedCornerShape(radii.pill))
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    BasicText(
                        text = "$score/20",
                        style = typography.bodySmall.tabular().copy(
                            fontWeight = FontWeight.Bold,
                            color = scoreAccent,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsibleSectionHeader(
    title: String,
    count: Int,
    expanded: Boolean,
    accentColor: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radii.badge))
            .clickable(role = Role.Button) {
                feedback.performLightClick(view)
                onToggle()
            }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                text = title,
                style = typography.sectionTitle.copy(color = accentColor),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(radii.pill))
                    .background(colors.surfaceElevated)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                BasicText(
                    text = "$count",
                    style = typography.bodySmall.tabular().copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                    ),
                )
            }
        }
        StudyChevronIcon(tint = colors.textSecondary, expanded = expanded, size = 16.dp)
    }
}

@Composable
internal fun ReadinessPulseBadge(
    pulse: ReadinessPulseUiState,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val badgeColor = readinessPulseColor(pulse.tier, colors)
    val pillShape = RoundedCornerShape(radii.pill)

    Row(
        modifier = modifier
            .clip(pillShape)
            .background(badgeColor.copy(alpha = 0.16f))
            .border(1.dp, badgeColor.copy(alpha = 0.55f), pillShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(badgeColor),
        )
        BasicText(
            text = pulse.badgeLabel,
            style = typography.bodySmall.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                color = badgeColor,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
        )
    }
}

internal fun readinessPulseColor(tier: ReadinessPulseTier, colors: SparkColors): Color = when (tier) {
    ReadinessPulseTier.AHEAD -> colors.semanticMastery
    ReadinessPulseTier.ON_PACE -> colors.accentPrimary
    ReadinessPulseTier.CRAM_RISK -> colors.semanticDanger
}

@Composable
internal fun SubjectColorTagPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val pillShape = RoundedCornerShape(radii.pill)

    Row(
        modifier = modifier
            .clip(pillShape)
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.45f), pillShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        BasicText(
            text = label,
            style = typography.bodySmall.copy(
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = color,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// endregion

// region Homework Segment Components

@Composable
private fun HomeworkRowCard(
    item: HomeworkItemUiState,
    onToggleComplete: () -> Unit,
    onPinToToday: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val hw = item.homework
    val subjectColor = SubjectColorPalette.resolve(item.colorKey, colors)
    val dueColor = when {
        hw.isCompleted -> colors.textMuted
        item.isOverdue -> colors.semanticDanger
        item.dueLabel == "Today" -> colors.accentPrimaryGlow
        else -> colors.textSecondary
    }

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        variant = TactileCardVariant.Compact,
        borderColor = if (hw.isCompleted) colors.borderSubtle else colors.borderTactile,
        lipColor = if (hw.isCompleted) colors.borderSubtle else colors.borderTactile,
        onClick = onToggleComplete,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Circular tactile checkbox
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (hw.isCompleted) colors.semanticMastery else Color.Transparent)
                    .border(
                        width = 2.dp,
                        color = if (hw.isCompleted) colors.semanticMastery else subjectColor,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (hw.isCompleted) {
                    StudyCheckIcon(tint = colors.bgCanvas, size = 13.dp)
                }
            }

            // Title + Book color pill + due badge
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                BasicText(
                    text = hw.title,
                    style = typography.titleMedium.copy(
                        color = if (hw.isCompleted) colors.textMuted else colors.textPrimary,
                        textDecoration = if (hw.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(subjectColor),
                        )
                        BasicText(
                            text = item.bookName,
                            style = typography.bodySmall.copy(
                                fontSize = 12.sp,
                                color = subjectColor,
                            ),
                            maxLines = 1,
                        )
                    }

                    BasicText(
                        text = "·",
                        style = typography.bodySmall.copy(color = colors.textMuted),
                    )

                    BasicText(
                        text = item.dueLabel,
                        style = typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = if (item.isOverdue || item.dueLabel == "Today") FontWeight.Bold else FontWeight.Medium,
                            color = dueColor,
                        ),
                        maxLines = 1,
                    )
                }
            }

            // One-tap "+ Today" pill or "Today" indicator + de-crowded 40dp delete touch target
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val pillShape = RoundedCornerShape(radii.pill)
                val pinned = item.isPinnedToday
                Row(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(if (pinned) colors.semanticMastery.copy(alpha = 0.14f) else colors.surfaceFeatured)
                        .border(
                            width = 1.dp,
                            color = if (pinned) colors.semanticMastery.copy(alpha = 0.5f) else colors.accentPrimary,
                            shape = pillShape,
                        )
                        .clickable(enabled = !pinned, role = Role.Button) {
                            feedback.performLightClick(view)
                            onPinToToday()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (pinned) {
                        StudyCheckIcon(tint = colors.semanticMastery, size = 11.dp)
                    }
                    BasicText(
                        text = if (pinned) "Today" else "+ Today",
                        style = typography.bodySmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (pinned) colors.semanticMastery else colors.accentPrimaryGlow,
                        ),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            feedback.performLightClick(view)
                            onDelete()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    StudyTrashIcon(tint = colors.textMuted, size = 14.dp)
                }
            }
        }
    }
}

// endregion

// region Books Segment Components

@Composable
private fun BookExpandableCard(
    item: BookItemUiState,
    renameDraft: ChapterRenameDraft?,
    onToggleExpand: () -> Unit,
    onStartRenameChapter: (Int, String) -> Unit,
    onRenameTitleChange: (String) -> Unit,
    onCommitRename: () -> Unit,
    onCancelRename: () -> Unit,
    onDeleteBook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val book = item.book
    val subjectColor = SubjectColorPalette.resolve(book.colorKey, colors)
    val borderColor by animateColorAsState(
        targetValue = if (item.isExpanded) subjectColor.copy(alpha = 0.55f) else colors.borderTactile,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "bookCardBorder",
    )

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        variant = TactileCardVariant.Standard,
        borderColor = borderColor,
        onClick = onToggleExpand,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(radii.badge))
                        .background(subjectColor.copy(alpha = 0.16f))
                        .border(1.5.dp, subjectColor.copy(alpha = 0.6f), RoundedCornerShape(radii.badge)),
                    contentAlignment = Alignment.Center,
                ) {
                    StudyBookIcon(tint = subjectColor, size = 20.dp)
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    BasicText(
                        text = book.name,
                        style = typography.titleMedium.copy(color = colors.textPrimary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val chapterText = if (book.chapters.size == 1) "1 chapter" else "${book.chapters.size} chapters"
                    BasicText(
                        text = chapterText,
                        style = typography.bodySmall.tabular().copy(
                            color = colors.textSecondary,
                        ),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) {
                                feedback.performLightClick(view)
                                onDeleteBook()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        StudyTrashIcon(tint = colors.textMuted, size = 15.dp)
                    }

                    StudyChevronIcon(
                        tint = colors.textSecondary,
                        expanded = item.isExpanded,
                        size = 18.dp,
                    )
                }
            }

            if (item.isExpanded) {
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.borderSubtle),
                )
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    book.chapters.forEach { chapter ->
                        val activeRename = renameDraft?.takeIf { it.chapterIndex == chapter.index }
                        if (activeRename != null) {
                            InlineChapterRenameRow(
                                chapterIndex = chapter.index,
                                value = activeRename.title,
                                canSave = activeRename.canSave,
                                accentColor = subjectColor,
                                onValueChange = onRenameTitleChange,
                                onSave = onCommitRename,
                                onCancel = onCancelRename,
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(radii.badge))
                                    .background(colors.surfaceElevated)
                                    .clickable(role = Role.Button) {
                                        feedback.performLightClick(view)
                                        onStartRenameChapter(chapter.index, chapter.title)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    BasicText(
                                        text = "${chapter.index}",
                                        style = typography.bodySmall.tabular().copy(
                                            fontWeight = FontWeight.Bold,
                                            color = subjectColor,
                                        ),
                                    )
                                    BasicText(
                                        text = chapter.title,
                                        style = typography.bodyMedium.copy(color = colors.textPrimary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                StudyEditIcon(tint = colors.textMuted, size = 14.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineChapterRenameRow(
    chapterIndex: Int,
    value: String,
    canSave: Boolean,
    accentColor: Color,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                text = "$chapterIndex",
                style = typography.bodySmall.tabular().copy(
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                ),
            )

            SparkDarkTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = "Chapter $chapterIndex",
                onDone = { if (canSave) onSave() },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(radii.pill))
                    .clickable(role = Role.Button) {
                        feedback.performLightClick(view)
                        onCancel()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "Cancel",
                    style = typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary,
                    ),
                )
            }

            CompactPrimaryPillButton(
                text = "Save",
                onClick = onSave,
                enabled = canSave,
            )
        }
    }
}

// endregion
