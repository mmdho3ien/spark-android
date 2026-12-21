package com.spark.app.feature.study

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.core.feedback.FeedbackController
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.domain.engine.GamificationAction
import com.spark.app.domain.engine.GamificationProgressTracker
import com.spark.app.domain.engine.StreakEngine
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.Book
import com.spark.app.domain.model.Chapter
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.ExamChapterProgress
import com.spark.app.domain.model.ExamStage
import com.spark.app.domain.model.ExamStatus
import com.spark.app.domain.model.Homework
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.TaskSize
import com.spark.app.domain.model.TaskSourceType
import com.spark.app.domain.model.TodayTask
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.StudyRepository
import com.spark.app.domain.repository.TodayTaskRepository
import com.spark.app.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

/**
 * MVI ViewModel for the Study Hub (`Exams`, `Homework`, `Books`) and Exam Detail screen (T4.1–T4.4).
 * Coordinates fast book chapter generation, homework tracking with bidirectional `+ Today` sync,
 * 3-stage exam mastery & Readiness Pulse, `1–20` Awaiting Score logging, and gamification tracking.
 */
@HiltViewModel
class StudyViewModel @Inject constructor(
    private val authManager: AuthManager,
    private val studyRepository: StudyRepository,
    private val todayTaskRepository: TodayTaskRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val userProfileRepository: UserProfileRepository,
    private val clockProvider: ClockProvider,
    private val streakEngine: StreakEngine,
    private val xpRankEngine: XpRankEngine,
    private val feedbackController: FeedbackController,
    private val gamificationTracker: GamificationProgressTracker,
) : ViewModel() {

    private data class StudySessionData(
        val user: AuthUser,
        val profile: UserProfile?,
        val dailyLog: DailyLog?,
        val books: List<Book>,
        val homework: List<Homework>,
        val exams: List<Exam>,
        val todayTasks: List<TodayTask>,
    )

    private data class StudyUiControlState(
        val selectedSegment: StudySegment = StudySegment.EXAMS,
        val expandedBookIds: Set<String> = emptySet(),
        val awaitingScoreExpanded: Boolean = true,
        val archivedExpanded: Boolean = false,
        val chapterRenameDraft: ChapterRenameDraft? = null,
        val addBookDraft: AddBookDraft? = null,
        val addHomeworkDraft: AddHomeworkDraft? = null,
        val addExamDraft: AddExamDraft? = null,
        val stagePickerDraft: ExamStagePickerDraft? = null,
        val logScoreDraft: LogScoreDraft? = null,
        val bannerMessage: StudyBannerMessage? = null,
    )

    private val controlState = MutableStateFlow(StudyUiControlState())
    private val bannerIdCounter = AtomicLong(1L)

    // Prevents uncheck/re-check XP farming within a session.
    private val xpAwardedKeys = mutableSetOf<String>()

    private var latestSession: StudySessionData? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val sessionFlow = authManager.currentUserFlow.flatMapLatest { user ->
        if (user == null) {
            flowOf<StudySessionData?>(null)
        } else {
            val today = clockProvider.today()
            val studyCollectionsFlow = combine(
                studyRepository.observeBooks(user.uid).catch { emit(emptyList()) },
                studyRepository.observeHomework(user.uid).catch { emit(emptyList()) },
                studyRepository.observeExams(user.uid).catch { emit(emptyList()) },
            ) { books, homework, exams ->
                Triple(books, homework, exams)
            }
            val dailyContextFlow = combine(
                userProfileRepository.observeProfile(user.uid).catch { emit(null) },
                dailyLogRepository.observeDailyLog(user.uid, today).catch { emit(null) },
                todayTaskRepository.observeTodayTasks(user.uid, today).catch { emit(emptyList()) },
            ) { profile, dailyLog, todayTasks ->
                Triple(profile, dailyLog, todayTasks)
            }

            combine(studyCollectionsFlow, dailyContextFlow) { (books, homework, exams), (profile, dailyLog, todayTasks) ->
                StudySessionData(
                    user = user,
                    profile = profile,
                    dailyLog = dailyLog,
                    books = books,
                    homework = homework,
                    exams = exams,
                    todayTasks = todayTasks,
                )
            }
        }
    }

    val uiState: StateFlow<StudyUiState> = combine(
        sessionFlow,
        controlState,
    ) { session, control ->
        latestSession = session
        val today = clockProvider.today()
        if (session == null) {
            StudyUiState(
                isLoading = true,
                today = today,
                selectedSegment = control.selectedSegment,
                awaitingScoreExpanded = control.awaitingScoreExpanded,
                archivedExpanded = control.archivedExpanded,
                chapterRenameDraft = control.chapterRenameDraft,
                addBookDraft = control.addBookDraft,
                addHomeworkDraft = control.addHomeworkDraft,
                addExamDraft = control.addExamDraft,
                stagePickerDraft = control.stagePickerDraft,
                logScoreDraft = control.logScoreDraft,
                bannerMessage = control.bannerMessage,
            )
        } else {
            buildUiState(session = session, control = control, today = today)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = StudyUiState(isLoading = true, today = clockProvider.today()),
    )

    private fun buildUiState(
        session: StudySessionData,
        control: StudyUiControlState,
        today: java.time.LocalDate,
    ): StudyUiState {
        val sortedBooks = session.books.sortedBy { it.name.lowercase() }
        val booksById = sortedBooks.associateBy { it.id }

        val bookItems = sortedBooks.map { book ->
            BookItemUiState(
                book = book.copy(chapters = book.chapters.sortedBy { it.index }),
                isExpanded = book.id in control.expandedBookIds,
            )
        }

        val todayTasks = session.todayTasks
        val homeworkItems = session.homework
            .sortedWith(
                compareBy<Homework> { it.isCompleted }
                    .thenBy { it.dueDate }
                    .thenBy { it.title.lowercase() },
            )
            .map { hw ->
                val book = booksById[hw.bookId]
                val (dueLabel, isOverdue) = formatHomeworkDueBadge(hw.dueDate, today)
                val pinned = todayTasks.any { task ->
                    task.id == hw.linkedTodayTaskId ||
                        (task.sourceType == TaskSourceType.HOMEWORK && task.sourceId == hw.id)
                }
                HomeworkItemUiState(
                    homework = hw,
                    bookName = book?.name ?: "General",
                    colorKey = book?.colorKey ?: SubjectColorPalette.BLUE,
                    dueLabel = dueLabel,
                    isOverdue = isOverdue && !hw.isCompleted,
                    isPinnedToday = pinned,
                )
            }

        val examCards = session.exams.map { exam ->
            val book = booksById[exam.bookId]
            val bookChaptersByIndex = book?.chapters?.associateBy { it.index }.orEmpty()
            val pulse = calculateExamReadinessPulse(exam = exam, today = today)
            val isEffectivelyAwaiting = exam.status == ExamStatus.AWAITING_SCORE ||
                (exam.status == ExamStatus.UPCOMING && today.isAfter(exam.examDate))

            val chapterDetails = exam.chapters
                .sortedBy { it.chapterIndex }
                .map { progress ->
                    val compositeSourceId = examStageSourceId(exam.id, progress.chapterIndex)
                    val pinnedStages = todayTasks
                        .filter { it.sourceType == TaskSourceType.EXAM_STAGE && it.sourceId == compositeSourceId }
                        .mapNotNull { it.examStage }
                        .toSet()

                    ExamChapterDetailUiState(
                        chapterIndex = progress.chapterIndex,
                        chapterTitle = bookChaptersByIndex[progress.chapterIndex]?.title
                            ?: "Chapter ${progress.chapterIndex}",
                        read = progress.read,
                        practice = progress.practice,
                        review = progress.review,
                        pinnedStagesToday = pinnedStages,
                    )
                }

            val displayTitle = exam.title.trim().ifEmpty {
                book?.name?.takeIf { it.isNotBlank() }?.let { "$it Exam" } ?: "Exam"
            }

            ExamCardUiState(
                exam = exam,
                displayTitle = displayTitle,
                bookName = book?.name ?: "General",
                colorKey = book?.colorKey ?: SubjectColorPalette.BLUE,
                examDateLabel = formatShortStudyDate(exam.examDate),
                readinessPulse = pulse,
                chapters = chapterDetails,
                isEffectivelyAwaitingScore = isEffectivelyAwaiting,
            )
        }

        val upcomingExams = examCards
            .filter { it.exam.status == ExamStatus.UPCOMING && !it.isEffectivelyAwaitingScore }
            .sortedBy { it.exam.examDate }

        val awaitingScoreExams = examCards
            .filter { it.isEffectivelyAwaitingScore && it.exam.status != ExamStatus.ARCHIVED }
            .sortedBy { it.exam.examDate }

        val archivedExams = examCards
            .filter { it.exam.status == ExamStatus.ARCHIVED }
            .sortedByDescending { it.exam.examDate }

        return StudyUiState(
            isLoading = false,
            today = today,
            selectedSegment = control.selectedSegment,
            books = bookItems,
            homeworkItems = homeworkItems,
            upcomingExams = upcomingExams,
            awaitingScoreExams = awaitingScoreExams,
            archivedExams = archivedExams,
            awaitingScoreExpanded = control.awaitingScoreExpanded,
            archivedExpanded = control.archivedExpanded,
            chapterRenameDraft = control.chapterRenameDraft,
            addBookDraft = control.addBookDraft,
            addHomeworkDraft = control.addHomeworkDraft,
            addExamDraft = control.addExamDraft,
            stagePickerDraft = control.stagePickerDraft,
            logScoreDraft = control.logScoreDraft,
            bannerMessage = control.bannerMessage,
        )
    }

    // region Segment & Section Controls

    fun selectSegment(segment: StudySegment) {
        controlState.update { it.copy(selectedSegment = segment) }
    }

    fun toggleAwaitingScoreSection() {
        controlState.update { it.copy(awaitingScoreExpanded = !it.awaitingScoreExpanded) }
    }

    fun toggleArchivedSection() {
        controlState.update { it.copy(archivedExpanded = !it.archivedExpanded) }
    }

    fun dismissBanner() {
        controlState.update { it.copy(bannerMessage = null) }
    }

    // endregion

    // region T4.1 — Books & Fast Chapter Creation

    fun openAddBookSheet() {
        controlState.update { it.copy(addBookDraft = AddBookDraft()) }
    }

    fun dismissAddBookSheet() {
        controlState.update { it.copy(addBookDraft = null) }
    }

    fun updateAddBookName(name: String) {
        controlState.update { state ->
            state.copy(addBookDraft = state.addBookDraft?.copy(name = name))
        }
    }

    fun updateAddBookColor(colorKey: String) {
        controlState.update { state ->
            state.copy(addBookDraft = state.addBookDraft?.copy(colorKey = colorKey))
        }
    }

    fun updateAddBookChapterCount(count: Int) {
        val clamped = count.coerceIn(MIN_BOOK_CHAPTERS, MAX_BOOK_CHAPTERS)
        controlState.update { state ->
            state.copy(addBookDraft = state.addBookDraft?.copy(chapterCount = clamped))
        }
    }

    fun submitAddBook() {
        val session = latestSession ?: return
        val draft = controlState.value.addBookDraft ?: return
        val trimmedName = draft.name.trim()
        if (trimmedName.isEmpty()) return

        val chapterCount = draft.chapterCount.coerceIn(MIN_BOOK_CHAPTERS, MAX_BOOK_CHAPTERS)
        val generatedChapters = (1..chapterCount).map { index ->
            Chapter(index = index, title = "Chapter $index")
        }
        val newBook = Book(
            id = UUID.randomUUID().toString(),
            name = trimmedName,
            colorKey = draft.colorKey,
            chapters = generatedChapters,
        )

        viewModelScope.launch {
            studyRepository.upsertBook(session.user.uid, newBook)
            feedbackController.performSuccess()
            controlState.update { state ->
                state.copy(
                    addBookDraft = null,
                    expandedBookIds = state.expandedBookIds + newBook.id,
                )
            }
        }
    }

    fun toggleBookExpanded(bookId: String) {
        controlState.update { state ->
            val next = if (bookId in state.expandedBookIds) {
                state.expandedBookIds - bookId
            } else {
                state.expandedBookIds + bookId
            }
            val clearRename = state.chapterRenameDraft?.bookId == bookId && bookId !in next
            state.copy(
                expandedBookIds = next,
                chapterRenameDraft = if (clearRename) null else state.chapterRenameDraft,
            )
        }
    }

    fun startRenameChapter(bookId: String, chapterIndex: Int, currentTitle: String) {
        controlState.update { state ->
            state.copy(
                expandedBookIds = state.expandedBookIds + bookId,
                chapterRenameDraft = ChapterRenameDraft(
                    bookId = bookId,
                    chapterIndex = chapterIndex,
                    title = currentTitle,
                ),
            )
        }
    }

    fun updateChapterRenameTitle(title: String) {
        controlState.update { state ->
            state.copy(chapterRenameDraft = state.chapterRenameDraft?.copy(title = title))
        }
    }

    fun cancelChapterRename() {
        controlState.update { it.copy(chapterRenameDraft = null) }
    }

    fun commitChapterRename() {
        val session = latestSession ?: return
        val draft = controlState.value.chapterRenameDraft ?: return
        val trimmed = draft.title.trim()
        if (trimmed.isEmpty()) return

        val targetBook = session.books.firstOrNull { it.id == draft.bookId } ?: return
        val updatedChapters = targetBook.chapters.map { chapter ->
            if (chapter.index == draft.chapterIndex) chapter.copy(title = trimmed) else chapter
        }

        viewModelScope.launch {
            studyRepository.upsertBook(session.user.uid, targetBook.copy(chapters = updatedChapters))
            feedbackController.performLightClick()
            controlState.update { it.copy(chapterRenameDraft = null) }
        }
    }

    fun deleteBook(bookId: String) {
        val session = latestSession ?: return
        viewModelScope.launch {
            studyRepository.deleteBook(session.user.uid, bookId)
            controlState.update { state ->
                state.copy(
                    expandedBookIds = state.expandedBookIds - bookId,
                    chapterRenameDraft = state.chapterRenameDraft?.takeUnless { it.bookId == bookId },
                )
            }
        }
    }

    // endregion

    // region T4.2 — Homework Tracker with + Today Shortcut

    fun openAddHomeworkSheet() {
        val defaultBookId = latestSession?.books
            ?.sortedBy { it.name.lowercase() }
            ?.firstOrNull()
            ?.id
            .orEmpty()
        controlState.update {
            it.copy(addHomeworkDraft = AddHomeworkDraft(selectedBookId = defaultBookId))
        }
    }

    fun dismissAddHomeworkSheet() {
        controlState.update { it.copy(addHomeworkDraft = null) }
    }

    fun updateAddHomeworkBook(bookId: String) {
        controlState.update { state ->
            state.copy(addHomeworkDraft = state.addHomeworkDraft?.copy(selectedBookId = bookId))
        }
    }

    fun updateAddHomeworkTitle(title: String) {
        controlState.update { state ->
            state.copy(addHomeworkDraft = state.addHomeworkDraft?.copy(title = title))
        }
    }

    fun updateAddHomeworkDeadlinePreset(preset: HomeworkDeadlinePreset) {
        controlState.update { state ->
            state.copy(addHomeworkDraft = state.addHomeworkDraft?.copy(deadlinePreset = preset))
        }
    }

    fun updateAddHomeworkCustomOffsetDays(days: Int) {
        val clamped = days.coerceIn(2, 60)
        controlState.update { state ->
            state.copy(
                addHomeworkDraft = state.addHomeworkDraft?.copy(
                    deadlinePreset = HomeworkDeadlinePreset.CUSTOM,
                    customOffsetDays = clamped,
                ),
            )
        }
    }

    fun submitAddHomework() {
        val session = latestSession ?: return
        val draft = controlState.value.addHomeworkDraft ?: return
        val trimmedTitle = draft.title.trim()
        if (draft.selectedBookId.isBlank() || trimmedTitle.isEmpty()) return

        val today = clockProvider.today()
        val newHomework = Homework(
            id = UUID.randomUUID().toString(),
            bookId = draft.selectedBookId,
            title = trimmedTitle,
            dueDate = draft.resolveDueDate(today),
            isCompleted = false,
            linkedTodayTaskId = null,
        )

        viewModelScope.launch {
            studyRepository.upsertHomework(session.user.uid, newHomework)
            feedbackController.performSuccess()
            controlState.update { it.copy(addHomeworkDraft = null) }
        }
    }

    fun toggleHomeworkCompletion(homework: Homework) {
        val session = latestSession ?: return
        val nextCompleted = !homework.isCompleted
        val updatedHomework = homework.copy(isCompleted = nextCompleted)

        viewModelScope.launch {
            studyRepository.upsertHomework(session.user.uid, updatedHomework)

            // Bidirectional sync to Today if linked to a TodayTask for today.
            val linkedTask = session.todayTasks.firstOrNull { task ->
                task.id == homework.linkedTodayTaskId ||
                    (task.sourceType == TaskSourceType.HOMEWORK && task.sourceId == homework.id)
            }
            val updatedTodayTasks = if (linkedTask != null && linkedTask.isCompleted != nextCompleted) {
                val syncedTask = linkedTask.copy(isCompleted = nextCompleted)
                todayTaskRepository.upsertTask(session.user.uid, syncedTask)
                session.todayTasks.map { if (it.id == syncedTask.id) syncedTask else it }
            } else {
                session.todayTasks
            }

            if (nextCompleted) {
                feedbackController.performSuccess()
            } else {
                feedbackController.performLightClick()
            }

            val hwKey = if (nextCompleted) "hw:${homework.id}" else null
            val baseXp = if (nextCompleted && hwKey != null && xpAwardedKeys.add(hwKey)) {
                xpRankEngine.taskBaseXp(TaskSize.S)
            } else {
                0
            }

            reconcileStudySideEffects(
                session = session,
                updatedTodayTasks = updatedTodayTasks,
                todayTasksChanged = linkedTask != null && linkedTask.isCompleted != nextCompleted,
                baseXpToAward = baseXp,
                completedTaskKey = hwKey,
                customBannerTitle = null,
                customBannerSubtitle = null,
            )
        }
    }

    fun pinHomeworkToToday(homework: Homework) {
        val session = latestSession ?: return
        val alreadyPinned = session.todayTasks.any { task ->
            task.id == homework.linkedTodayTaskId ||
                (task.sourceType == TaskSourceType.HOMEWORK && task.sourceId == homework.id)
        }
        if (alreadyPinned) return

        val today = clockProvider.today()
        val book = session.books.firstOrNull { it.id == homework.bookId }
        val newTodayTask = TodayTask(
            id = UUID.randomUUID().toString(),
            title = homework.title,
            size = TaskSize.S,
            isCompleted = homework.isCompleted,
            sourceType = TaskSourceType.HOMEWORK,
            sourceId = homework.id,
            colorKey = book?.colorKey,
            createdDate = today,
        )

        viewModelScope.launch {
            todayTaskRepository.upsertTask(session.user.uid, newTodayTask)
            studyRepository.upsertHomework(
                session.user.uid,
                homework.copy(linkedTodayTaskId = newTodayTask.id),
            )
            feedbackController.performLightClick()

            reconcileStudySideEffects(
                session = session,
                updatedTodayTasks = session.todayTasks + newTodayTask,
                todayTasksChanged = true,
                baseXpToAward = 0,
                customBannerTitle = "Pinned to Today",
                customBannerSubtitle = homework.title,
            )
        }
    }

    fun deleteHomework(homeworkId: String) {
        val session = latestSession ?: return
        viewModelScope.launch {
            studyRepository.deleteHomework(session.user.uid, homeworkId)
        }
    }

    // endregion

    // region T4.3 — Exam Engine (3-Stage Mastery & Readiness Pulse)

    fun openAddExamSheet() {
        val firstBook = latestSession?.books
            ?.sortedBy { it.name.lowercase() }
            ?.firstOrNull()
        val initialChapters = firstBook?.chapters?.map { it.index }?.toSet().orEmpty()
        controlState.update {
            it.copy(
                addExamDraft = AddExamDraft(
                    selectedBookId = firstBook?.id.orEmpty(),
                    selectedChapterIndices = initialChapters,
                    daysFromToday = 7,
                ),
            )
        }
    }

    fun dismissAddExamSheet() {
        controlState.update { it.copy(addExamDraft = null) }
    }

    fun updateAddExamBook(bookId: String) {
        val book = latestSession?.books?.firstOrNull { it.id == bookId }
        val allChapterIndices = book?.chapters?.map { it.index }?.toSet().orEmpty()
        controlState.update { state ->
            state.copy(
                addExamDraft = state.addExamDraft?.copy(
                    selectedBookId = bookId,
                    selectedChapterIndices = allChapterIndices,
                ),
            )
        }
    }

    fun updateAddExamTitle(title: String) {
        controlState.update { state ->
            state.copy(addExamDraft = state.addExamDraft?.copy(title = title))
        }
    }

    fun toggleAddExamChapter(chapterIndex: Int) {
        controlState.update { state ->
            val draft = state.addExamDraft ?: return@update state
            val next = if (chapterIndex in draft.selectedChapterIndices) {
                draft.selectedChapterIndices - chapterIndex
            } else {
                draft.selectedChapterIndices + chapterIndex
            }
            state.copy(addExamDraft = draft.copy(selectedChapterIndices = next))
        }
    }

    fun toggleSelectAllAddExamChapters() {
        controlState.update { state ->
            val draft = state.addExamDraft ?: return@update state
            val book = latestSession?.books?.firstOrNull { it.id == draft.selectedBookId }
                ?: return@update state
            val allIndices = book.chapters.map { it.index }.toSet()
            val next = if (draft.selectedChapterIndices.size == allIndices.size) {
                emptySet()
            } else {
                allIndices
            }
            state.copy(addExamDraft = draft.copy(selectedChapterIndices = next))
        }
    }

    fun updateAddExamDaysFromToday(days: Int) {
        val clamped = days.coerceIn(0, 180)
        controlState.update { state ->
            state.copy(addExamDraft = state.addExamDraft?.copy(daysFromToday = clamped))
        }
    }

    fun submitAddExam() {
        val session = latestSession ?: return
        val draft = controlState.value.addExamDraft ?: return
        if (!draft.canSubmit) return

        val book = session.books.firstOrNull { it.id == draft.selectedBookId } ?: return
        val today = clockProvider.today()
        val resolvedTitle = draft.title.trim().ifEmpty { "${book.name} Exam" }
        val chapters = draft.selectedChapterIndices
            .sorted()
            .map { chapterIndex -> ExamChapterProgress(chapterIndex = chapterIndex) }

        val newExam = Exam(
            id = UUID.randomUUID().toString(),
            bookId = book.id,
            title = resolvedTitle,
            examDate = draft.resolveExamDate(today),
            status = ExamStatus.UPCOMING,
            score = null,
            chapters = chapters,
        )

        viewModelScope.launch {
            studyRepository.upsertExam(session.user.uid, newExam)
            feedbackController.performSuccess()
            controlState.update { it.copy(addExamDraft = null) }
        }
    }

    fun toggleExamChapterStage(
        examId: String,
        chapterIndex: Int,
        stage: ExamStage,
    ) {
        val session = latestSession ?: return
        val exam = session.exams.firstOrNull { it.id == examId } ?: return
        val currentChapter = exam.chapters.firstOrNull { it.chapterIndex == chapterIndex } ?: return

        val nextCompleted = when (stage) {
            ExamStage.READ -> !currentChapter.read
            ExamStage.PRACTICE -> !currentChapter.practice
            ExamStage.REVIEW -> !currentChapter.review
        }

        val updatedChapters = exam.chapters.map { chapter ->
            if (chapter.chapterIndex == chapterIndex) {
                when (stage) {
                    ExamStage.READ -> chapter.copy(read = nextCompleted)
                    ExamStage.PRACTICE -> chapter.copy(practice = nextCompleted)
                    ExamStage.REVIEW -> chapter.copy(review = nextCompleted)
                }
            } else {
                chapter
            }
        }

        val compositeSourceId = examStageSourceId(examId, chapterIndex)

        viewModelScope.launch {
            studyRepository.upsertExam(session.user.uid, exam.copy(chapters = updatedChapters))

            // Bidirectional sync to linked TodayTask if pinned today.
            val linkedTask = session.todayTasks.firstOrNull { task ->
                task.sourceType == TaskSourceType.EXAM_STAGE &&
                    task.sourceId == compositeSourceId &&
                    task.examStage == stage
            }
            val updatedTodayTasks = if (linkedTask != null && linkedTask.isCompleted != nextCompleted) {
                val syncedTask = linkedTask.copy(isCompleted = nextCompleted)
                todayTaskRepository.upsertTask(session.user.uid, syncedTask)
                session.todayTasks.map { if (it.id == syncedTask.id) syncedTask else it }
            } else {
                session.todayTasks
            }

            if (nextCompleted) {
                feedbackController.performSuccess()
            } else {
                feedbackController.performLightClick()
            }

            val xpKey = "exam_stage:$examId:$chapterIndex:${stage.name}"
            val baseXp = if (nextCompleted && xpAwardedKeys.add(xpKey)) {
                xpRankEngine.examStageBaseXp(stage)
            } else {
                0
            }

            reconcileStudySideEffects(
                session = session,
                updatedTodayTasks = updatedTodayTasks,
                todayTasksChanged = linkedTask != null && linkedTask.isCompleted != nextCompleted,
                baseXpToAward = baseXp,
                completedExamStageKey = if (nextCompleted) xpKey else null,
                customBannerTitle = null,
                customBannerSubtitle = null,
            )
        }
    }

    fun openStagePickerForToday(examId: String, chapterIndex: Int, chapterTitle: String) {
        controlState.update {
            it.copy(
                stagePickerDraft = ExamStagePickerDraft(
                    examId = examId,
                    chapterIndex = chapterIndex,
                    chapterTitle = chapterTitle,
                ),
            )
        }
    }

    fun dismissStagePicker() {
        controlState.update { it.copy(stagePickerDraft = null) }
    }

    fun pinExamStageToToday(
        examId: String,
        chapterIndex: Int,
        stage: ExamStage,
    ) {
        val session = latestSession ?: return
        val exam = session.exams.firstOrNull { it.id == examId } ?: return
        val chapterProgress = exam.chapters.firstOrNull { it.chapterIndex == chapterIndex } ?: return
        val compositeSourceId = examStageSourceId(examId, chapterIndex)

        val alreadyPinned = session.todayTasks.any { task ->
            task.sourceType == TaskSourceType.EXAM_STAGE &&
                task.sourceId == compositeSourceId &&
                task.examStage == stage
        }
        if (alreadyPinned) {
            controlState.update { it.copy(stagePickerDraft = null) }
            return
        }

        val book = session.books.firstOrNull { it.id == exam.bookId }
        val chapterTitle = book?.chapters?.firstOrNull { it.index == chapterIndex }?.title
            ?: "Chapter $chapterIndex"
        val prefix = book?.name?.takeIf { it.isNotBlank() } ?: exam.title.ifBlank { "Exam" }
        val stageDone = when (stage) {
            ExamStage.READ -> chapterProgress.read
            ExamStage.PRACTICE -> chapterProgress.practice
            ExamStage.REVIEW -> chapterProgress.review
        }

        val newTodayTask = TodayTask(
            id = UUID.randomUUID().toString(),
            title = "$prefix · $chapterTitle",
            size = TaskSize.S,
            isCompleted = stageDone,
            sourceType = TaskSourceType.EXAM_STAGE,
            sourceId = compositeSourceId,
            examStage = stage,
            colorKey = book?.colorKey,
            createdDate = clockProvider.today(),
        )

        viewModelScope.launch {
            todayTaskRepository.upsertTask(session.user.uid, newTodayTask)
            feedbackController.performLightClick()
            controlState.update { it.copy(stagePickerDraft = null) }

            reconcileStudySideEffects(
                session = session,
                updatedTodayTasks = session.todayTasks + newTodayTask,
                todayTasksChanged = true,
                baseXpToAward = 0,
                customBannerTitle = "Pinned to Today",
                customBannerSubtitle = "${stage.displayLabel()} · $chapterTitle",
            )
        }
    }

    fun deleteExam(examId: String) {
        val session = latestSession ?: return
        viewModelScope.launch {
            studyRepository.deleteExam(session.user.uid, examId)
            controlState.update { state ->
                state.copy(
                    logScoreDraft = state.logScoreDraft?.takeUnless { it.examId == examId },
                    stagePickerDraft = state.stagePickerDraft?.takeUnless { it.examId == examId },
                )
            }
        }
    }

    // endregion

    // region T4.4 — Awaiting Score & 1–20 Grade Logger

    fun openLogScoreSheet(examId: String) {
        val session = latestSession ?: return
        val exam = session.exams.firstOrNull { it.id == examId } ?: return
        val book = session.books.firstOrNull { it.id == exam.bookId }
        val displayTitle = exam.title.trim().ifEmpty {
            book?.name?.takeIf { it.isNotBlank() }?.let { "$it Exam" } ?: "Exam"
        }

        controlState.update {
            it.copy(
                logScoreDraft = LogScoreDraft(
                    examId = exam.id,
                    examTitle = displayTitle,
                    bookName = book?.name ?: "General",
                    colorKey = book?.colorKey ?: SubjectColorPalette.BLUE,
                    selectedScore = (exam.score ?: DEFAULT_SCORE_SELECTION).coerceIn(MIN_EXAM_SCORE, MAX_EXAM_SCORE),
                ),
            )
        }
    }

    fun dismissLogScoreSheet() {
        controlState.update { it.copy(logScoreDraft = null) }
    }

    fun updateLogScoreValue(score: Int) {
        val clamped = score.coerceIn(MIN_EXAM_SCORE, MAX_EXAM_SCORE)
        controlState.update { state ->
            state.copy(logScoreDraft = state.logScoreDraft?.copy(selectedScore = clamped))
        }
    }

    fun submitExamScore() {
        val session = latestSession ?: return
        val draft = controlState.value.logScoreDraft ?: return
        val exam = session.exams.firstOrNull { it.id == draft.examId } ?: return
        if (exam.status == ExamStatus.ARCHIVED && exam.score != null) {
            controlState.update { it.copy(logScoreDraft = null) }
            return
        }

        val score = draft.selectedScore.coerceIn(MIN_EXAM_SCORE, MAX_EXAM_SCORE)
        val archivedExam = exam.copy(
            score = score,
            status = ExamStatus.ARCHIVED,
        )
        val baseXp = xpRankEngine.examScoreBaseXp(score)

        viewModelScope.launch {
            studyRepository.upsertExam(session.user.uid, archivedExam)
            feedbackController.performSuccess()
            controlState.update { it.copy(logScoreDraft = null) }

            reconcileStudySideEffects(
                session = session,
                updatedTodayTasks = session.todayTasks,
                todayTasksChanged = false,
                baseXpToAward = baseXp,
                loggedHighGradeExamId = if (score >= HIGH_GRADE_THRESHOLD) exam.id else null,
                customBannerTitle = "Score Logged: $score/20",
                customBannerSubtitle = draft.examTitle,
            )
        }
    }

    // endregion

    private suspend fun reconcileStudySideEffects(
        session: StudySessionData,
        updatedTodayTasks: List<TodayTask>,
        todayTasksChanged: Boolean,
        baseXpToAward: Int,
        customBannerTitle: String?,
        customBannerSubtitle: String?,
        completedTaskKey: String? = null,
        completedExamStageKey: String? = null,
        loggedHighGradeExamId: String? = null,
    ) {
        val uid = session.user.uid
        val today = clockProvider.today()
        val nowMs = clockProvider.nowEpochMs()
        val existingLog = session.dailyLog ?: DailyLog(date = today)

        val effectiveStreakState = if (todayTasksChanged) {
            val tasksTotal = updatedTodayTasks.size
            val tasksCompleted = updatedTodayTasks.count { it.isCompleted }
            val evaluated = streakEngine.evaluateDailyState(
                tasksTotal = tasksTotal,
                tasksCompleted = tasksCompleted,
                studyMinutesLogged = existingLog.studyMinutesLogged,
            )
            val resolved = maxStreakTier(existingLog.streakState, evaluated)
            val updatedLog = existingLog.copy(
                tasksTotal = tasksTotal,
                tasksCompleted = tasksCompleted,
                streakState = resolved,
                blazeBonusAwarded = existingLog.blazeBonusAwarded || resolved == StreakState.BLAZE,
            )
            dailyLogRepository.upsertDailyLog(uid, updatedLog)
            resolved
        } else {
            val evaluated = streakEngine.evaluateDailyState(
                tasksTotal = updatedTodayTasks.size,
                tasksCompleted = updatedTodayTasks.count { it.isCompleted },
                studyMinutesLogged = existingLog.studyMinutesLogged,
            )
            maxStreakTier(existingLog.streakState, evaluated)
        }

        val initialProfile = session.profile ?: UserProfile(
            uid = uid,
            displayName = session.user.displayName,
            photoUrl = session.user.photoUrl,
        )
        var workingProfile = initialProfile
        var profileChanged = false
        var bannerTitle = customBannerTitle
        var bannerSubtitle = customBannerSubtitle
        var primaryXpAdded = 0L

        val newlyQualifiedSpark = todayTasksChanged &&
            existingLog.streakState == StreakState.NONE &&
            (effectiveStreakState == StreakState.SPARK || effectiveStreakState == StreakState.BLAZE)
        val newlyQualifiedBlaze = todayTasksChanged &&
            existingLog.streakState != StreakState.BLAZE &&
            effectiveStreakState == StreakState.BLAZE

        if (newlyQualifiedSpark) {
            val qualified = streakEngine.recordQualifiedDay(workingProfile, effectiveStreakState)
            workingProfile = qualified.updatedProfile
            profileChanged = true
        }

        if (baseXpToAward > 0) {
            val xpCalc = xpRankEngine.calculateXp(
                baseXp = baseXpToAward,
                profile = workingProfile,
                isBlazeActive = effectiveStreakState == StreakState.BLAZE,
                nowEpochMs = nowMs,
            )
            val xpAward = xpRankEngine.applyXp(workingProfile, xpCalc.totalXp.toLong())
            workingProfile = xpAward.updatedProfile
            primaryXpAdded = xpAward.xpAdded
            profileChanged = true

            if (xpAward.rankUpEvent != null) {
                bannerTitle = "Rank Up: ${xpAward.rankUpEvent.newTitle}!"
                bannerSubtitle = "Reached Rank ${xpAward.rankUpEvent.newRank} · +${xpAward.xpAdded} XP"
            } else if (bannerTitle != null && bannerSubtitle != null) {
                bannerSubtitle = "$bannerSubtitle · +${xpAward.xpAdded} XP"
            }
        }

        if (profileChanged) {
            userProfileRepository.upsertProfile(uid, workingProfile)
        }

        if (completedTaskKey != null || completedExamStageKey != null || loggedHighGradeExamId != null ||
            newlyQualifiedSpark || newlyQualifiedBlaze || primaryXpAdded > 0L
        ) {
            gamificationTracker.recordProgress(
                GamificationAction(
                    uid = uid,
                    today = today,
                    nowEpochMs = nowMs,
                    profileBeforeAction = initialProfile,
                    profileAfterPrimaryAction = workingProfile,
                    isBlazeActive = effectiveStreakState == StreakState.BLAZE,
                    primaryXpAdded = primaryXpAdded,
                    completedTaskKey = completedTaskKey,
                    isTodayTaskCompletion = false,
                    completedExamStageKey = completedExamStageKey,
                    loggedHighGradeExamId = loggedHighGradeExamId,
                    sparkQualifiedToday = newlyQualifiedSpark,
                    blazeQualifiedToday = newlyQualifiedBlaze,
                ),
            )
        }

        if (bannerTitle != null && bannerSubtitle != null) {
            showBanner(title = bannerTitle, subtitle = bannerSubtitle)
        }
    }

    private fun showBanner(title: String, subtitle: String) {
        val nextId = bannerIdCounter.getAndIncrement()
        controlState.update {
            it.copy(
                bannerMessage = StudyBannerMessage(
                    id = nextId,
                    title = title,
                    subtitle = subtitle,
                    isXpAccent = true,
                ),
            )
        }
    }

    private fun maxStreakTier(a: StreakState, b: StreakState): StreakState {
        fun rank(state: StreakState): Int = when (state) {
            StreakState.NONE -> 0
            StreakState.FROZEN -> 1
            StreakState.SPARK -> 2
            StreakState.BLAZE -> 3
        }
        return if (rank(a) >= rank(b)) a else b
    }

    companion object {
        const val MIN_BOOK_CHAPTERS = 1
        const val MAX_BOOK_CHAPTERS = 30
        const val MIN_EXAM_SCORE = 1
        const val MAX_EXAM_SCORE = 20
        const val DEFAULT_SCORE_SELECTION = 16
        const val HIGH_GRADE_THRESHOLD = 18

        fun examStageSourceId(examId: String, chapterIndex: Int): String = "$examId:$chapterIndex"
    }
}
