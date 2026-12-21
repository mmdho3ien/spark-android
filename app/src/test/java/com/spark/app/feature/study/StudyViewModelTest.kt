package com.spark.app.feature.study

import android.content.Context
import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.core.feedback.NoOpFeedbackController
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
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
import com.spark.app.domain.model.Project
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.StudySession
import com.spark.app.domain.model.TaskSourceType
import com.spark.app.domain.model.TodayTask
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.ProjectRepository
import com.spark.app.domain.repository.StudyRepository
import com.spark.app.domain.repository.TodayTaskRepository
import com.spark.app.domain.repository.UserProfileRepository
import com.spark.app.feature.today.TodayTaskSyncDelegate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class StudyViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testUid = "uid-study-test"
    private val today = LocalDate.of(2026, 12, 20)

    private lateinit var authManager: FakeStudyAuthManager
    private lateinit var studyRepo: FakeStudyRepository
    private lateinit var todayTaskRepo: FakeStudyTodayTaskRepository
    private lateinit var dailyLogRepo: FakeStudyDailyLogRepository
    private lateinit var profileRepo: FakeStudyUserProfileRepository
    private lateinit var projectRepo: FakeStudyProjectRepository
    private lateinit var clock: FakeStudyClockProvider

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authManager = FakeStudyAuthManager(
            AuthUser(uid = testUid, displayName = "Alex Spark", email = "alex@spark.app"),
        )
        studyRepo = FakeStudyRepository()
        todayTaskRepo = FakeStudyTodayTaskRepository()
        dailyLogRepo = FakeStudyDailyLogRepository()
        profileRepo = FakeStudyUserProfileRepository(
            UserProfile(uid = testUid, displayName = "Alex Spark", xp = 0L, rank = 1),
        )
        projectRepo = FakeStudyProjectRepository()
        clock = FakeStudyClockProvider(date = today)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): StudyViewModel = StudyViewModel(
        authManager = authManager,
        studyRepository = studyRepo,
        todayTaskRepository = todayTaskRepo,
        dailyLogRepository = dailyLogRepo,
        userProfileRepository = profileRepo,
        clockProvider = clock,
        streakEngine = StreakEngine(),
        xpRankEngine = XpRankEngine(),
        feedbackController = NoOpFeedbackController,
        gamificationTracker = com.spark.app.domain.engine.NoOpGamificationProgressTracker,
    )

    @Test
    fun `book creation auto-generates Chapter 1 to N and supports inline chapter rename`() = runTest(testDispatcher) {
        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.openAddBookSheet()
        vm.updateAddBookName("Linear Algebra")
        vm.updateAddBookColor(SubjectColorPalette.MINT)
        vm.updateAddBookChapterCount(12)
        vm.submitAddBook()
        advanceUntilIdle()

        val createdBook = vm.uiState.value.books.single().book
        assertEquals("Linear Algebra", createdBook.name)
        assertEquals(SubjectColorPalette.MINT, createdBook.colorKey)
        assertEquals(12, createdBook.chapters.size)
        assertEquals("Chapter 1", createdBook.chapters.first().title)
        assertEquals("Chapter 12", createdBook.chapters.last().title)
        assertTrue(vm.uiState.value.books.single().isExpanded)

        // Inline rename Chapter 2
        vm.startRenameChapter(createdBook.id, 2, "Chapter 2")
        vm.updateChapterRenameTitle("Vector Spaces")
        vm.commitChapterRename()
        advanceUntilIdle()

        val renamedChapter = vm.uiState.value.books.single().book.chapters.first { it.index == 2 }
        assertEquals("Vector Spaces", renamedChapter.title)

        job.cancel()
    }

    @Test
    fun `homework + Today pinning syncs bidirectionally and awards XP without double-farming`() = runTest(testDispatcher) {
        val book = Book(
            id = "book-calc",
            name = "Calculus",
            colorKey = SubjectColorPalette.BLUE,
            chapters = listOf(Chapter(1, "Limits")),
        )
        studyRepo.setBooks(listOf(book))

        val vm = createViewModel()
        val syncDelegate = TodayTaskSyncDelegate(studyRepo, projectRepo, todayTaskRepo)
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        // Create homework due Tomorrow
        vm.openAddHomeworkSheet()
        vm.updateAddHomeworkBook(book.id)
        vm.updateAddHomeworkTitle("Problem Set 4")
        vm.updateAddHomeworkDeadlinePreset(HomeworkDeadlinePreset.TOMORROW)
        vm.submitAddHomework()
        advanceUntilIdle()

        val hwItem = vm.uiState.value.homeworkItems.single()
        assertEquals("Problem Set 4", hwItem.homework.title)
        assertEquals(today.plusDays(1), hwItem.homework.dueDate)
        assertEquals("Tomorrow", hwItem.dueLabel)
        assertFalse(hwItem.isPinnedToday)

        // Pin homework to Today
        vm.pinHomeworkToToday(hwItem.homework)
        advanceUntilIdle()

        val pinnedHw = vm.uiState.value.homeworkItems.single()
        assertTrue(pinnedHw.isPinnedToday)
        val linkedTodayTask = todayTaskRepo.currentTasks().single()
        assertEquals(TaskSourceType.HOMEWORK, linkedTodayTask.sourceType)
        assertEquals(pinnedHw.homework.id, linkedTodayTask.sourceId)
        assertEquals(SubjectColorPalette.BLUE, linkedTodayTask.colorKey)
        assertEquals(linkedTodayTask.id, pinnedHw.homework.linkedTodayTaskId)

        // Complete in Study -> syncs to TodayTask & awards +15 XP
        vm.toggleHomeworkCompletion(pinnedHw.homework)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.homeworkItems.single().homework.isCompleted)
        assertTrue(todayTaskRepo.currentTasks().single().isCompleted)
        assertEquals(15L, profileRepo.currentProfile().xp)

        // Uncheck & re-check -> no duplicate XP farming
        vm.toggleHomeworkCompletion(vm.uiState.value.homeworkItems.single().homework)
        advanceUntilIdle()
        assertFalse(todayTaskRepo.currentTasks().single().isCompleted)
        vm.toggleHomeworkCompletion(vm.uiState.value.homeworkItems.single().homework)
        advanceUntilIdle()
        assertEquals(15L, profileRepo.currentProfile().xp)

        // Reverse direction: uncomplete via TodayTaskSyncDelegate -> updates Study Homework
        syncDelegate.syncCompletion(
            uid = testUid,
            task = todayTaskRepo.currentTasks().single().copy(isCompleted = false),
            completed = false,
        )
        advanceUntilIdle()
        assertFalse(vm.uiState.value.homeworkItems.single().homework.isCompleted)

        job.cancel()
    }

    @Test
    fun `Readiness Pulse classifies Ahead, On Pace stages per day, and Cram Risk accurately`() {
        // 2 chapters = 6 stages total
        val aheadExam = Exam(
            id = "e-ahead",
            bookId = "b1",
            title = "Physics",
            examDate = today.plusDays(10), // 6 / 10 = 0.6 < 1.0 -> Ahead
            chapters = listOf(ExamChapterProgress(1), ExamChapterProgress(2)),
        )
        val aheadPulse = calculateExamReadinessPulse(aheadExam, today)
        assertEquals(ReadinessPulseTier.AHEAD, aheadPulse.tier)
        assertEquals("Ahead", aheadPulse.badgeLabel)
        assertEquals("in 10 days", aheadPulse.countdownLabel)

        val onPaceExam = Exam(
            id = "e-pace",
            bookId = "b1",
            title = "Chemistry",
            examDate = today.plusDays(3), // 6 / 3 = 2.0 stages/day -> ON_PACE
            chapters = listOf(ExamChapterProgress(1), ExamChapterProgress(2)),
        )
        val onPacePulse = calculateExamReadinessPulse(onPaceExam, today)
        assertEquals(ReadinessPulseTier.ON_PACE, onPacePulse.tier)
        assertEquals("2 stages/day", onPacePulse.badgeLabel)
        assertEquals("in 3 days", onPacePulse.countdownLabel)

        val cramExam = Exam(
            id = "e-cram",
            bookId = "b1",
            title = "History",
            examDate = today.plusDays(1), // 6 / 1 = 6.0 > 3.0 -> Cram Risk
            chapters = listOf(ExamChapterProgress(1), ExamChapterProgress(2)),
        )
        val cramPulse = calculateExamReadinessPulse(cramExam, today)
        assertEquals(ReadinessPulseTier.CRAM_RISK, cramPulse.tier)
        assertEquals("Cram Risk", cramPulse.badgeLabel)
        assertEquals("Tomorrow", cramPulse.countdownLabel)

        val masteredExamToday = Exam(
            id = "e-done",
            bookId = "b1",
            title = "Biology",
            examDate = today, // 0 remaining stages -> Ahead even on exam day
            chapters = listOf(ExamChapterProgress(1, read = true, practice = true, review = true)),
        )
        val masteredPulse = calculateExamReadinessPulse(masteredExamToday, today)
        assertEquals(ReadinessPulseTier.AHEAD, masteredPulse.tier)
        assertEquals("Ahead", masteredPulse.badgeLabel)
        assertEquals("Today", masteredPulse.countdownLabel)
        assertEquals(1f, masteredPulse.progressFraction, 0.001f)
    }

    @Test
    fun `exam 3-stage mastery awards stage XP and syncs bidirectionally with pinned Today stage`() = runTest(testDispatcher) {
        val book = Book(
            id = "book-bio",
            name = "Biology",
            colorKey = SubjectColorPalette.PURPLE,
            chapters = listOf(Chapter(1, "Cell Structure"), Chapter(2, "Genetics")),
        )
        studyRepo.setBooks(listOf(book))

        val vm = createViewModel()
        val syncDelegate = TodayTaskSyncDelegate(studyRepo, projectRepo, todayTaskRepo)
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        // Create exam with both chapters due in 5 days
        vm.openAddExamSheet()
        vm.updateAddExamBook(book.id)
        vm.updateAddExamTitle("Bio Midterm")
        vm.updateAddExamDaysFromToday(5)
        vm.submitAddExam()
        advanceUntilIdle()

        val examCard = vm.uiState.value.upcomingExams.single()
        assertEquals("Bio Midterm", examCard.displayTitle)
        assertEquals(2, examCard.chapters.size)
        assertEquals(6, examCard.readinessPulse.totalStages)

        // Pin Chapter 1 PRACTICE stage to Today
        vm.pinExamStageToToday(examCard.exam.id, chapterIndex = 1, stage = ExamStage.PRACTICE)
        advanceUntilIdle()

        val pinnedTask = todayTaskRepo.currentTasks().single()
        assertEquals(TaskSourceType.EXAM_STAGE, pinnedTask.sourceType)
        assertEquals("${examCard.exam.id}:1", pinnedTask.sourceId)
        assertEquals(ExamStage.PRACTICE, pinnedTask.examStage)
        assertEquals(SubjectColorPalette.PURPLE, pinnedTask.colorKey)
        assertTrue(
            vm.uiState.value.upcomingExams.single()
                .chapters.first { it.chapterIndex == 1 }
                .pinnedStagesToday.contains(ExamStage.PRACTICE),
        )

        // Toggle READ in ExamDetail -> +20 XP
        vm.toggleExamChapterStage(examCard.exam.id, chapterIndex = 1, stage = ExamStage.READ)
        advanceUntilIdle()
        assertEquals(20L, profileRepo.currentProfile().xp)
        assertTrue(vm.uiState.value.upcomingExams.single().chapters.first { it.chapterIndex == 1 }.read)

        // Toggle PRACTICE in ExamDetail -> +20 XP & syncs linked TodayTask to completed
        vm.toggleExamChapterStage(examCard.exam.id, chapterIndex = 1, stage = ExamStage.PRACTICE)
        advanceUntilIdle()
        assertEquals(40L, profileRepo.currentProfile().xp)
        assertTrue(todayTaskRepo.currentTasks().single().isCompleted)

        // Complete REVIEW from Today side via TodayTaskSyncDelegate -> updates Exam Detail
        vm.pinExamStageToToday(examCard.exam.id, chapterIndex = 1, stage = ExamStage.REVIEW)
        advanceUntilIdle()
        val reviewTask = todayTaskRepo.currentTasks().first { it.examStage == ExamStage.REVIEW }
        syncDelegate.syncCompletion(uid = testUid, task = reviewTask, completed = true)
        advanceUntilIdle()

        val ch1 = vm.uiState.value.upcomingExams.single().chapters.first { it.chapterIndex == 1 }
        assertTrue(ch1.read && ch1.practice && ch1.review)
        assertTrue(ch1.isMastered)
        assertEquals(3, vm.uiState.value.upcomingExams.single().readinessPulse.completedStages)

        job.cancel()
    }

    @Test
    fun `logging 1-20 exam scores awards tiered XP and transitions exam to ARCHIVED`() = runTest(testDispatcher) {
        val book = Book(id = "book-math", name = "Math", colorKey = SubjectColorPalette.YELLOW)
        val highExam = Exam(
            id = "exam-high",
            bookId = book.id,
            title = "Quiz 1",
            examDate = today.minusDays(2),
            status = ExamStatus.AWAITING_SCORE,
        )
        val midExam = Exam(
            id = "exam-mid",
            bookId = book.id,
            title = "Quiz 2",
            examDate = today.minusDays(1),
            status = ExamStatus.AWAITING_SCORE,
        )
        val lowExam = Exam(
            id = "exam-low",
            bookId = book.id,
            title = "Quiz 3",
            examDate = today.minusDays(1),
            status = ExamStatus.UPCOMING, // Past date UPCOMING treated as awaiting score
        )
        studyRepo.setBooks(listOf(book))
        studyRepo.setExams(listOf(highExam, midExam, lowExam))

        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(3, vm.uiState.value.awaitingScoreExams.size)
        assertTrue(vm.uiState.value.archivedExams.isEmpty())

        // High tier (18..20 -> +120 XP)
        vm.openLogScoreSheet("exam-high")
        vm.updateLogScoreValue(19)
        vm.submitExamScore()
        advanceUntilIdle()
        assertEquals(120L, profileRepo.currentProfile().xp)

        // Medium tier (14..17 -> +75 XP -> cumulative 195 XP)
        vm.openLogScoreSheet("exam-mid")
        vm.updateLogScoreValue(15)
        vm.submitExamScore()
        advanceUntilIdle()
        assertEquals(195L, profileRepo.currentProfile().xp)

        // Closure tier (1..13 -> +30 XP -> cumulative 225 XP)
        vm.openLogScoreSheet("exam-low")
        vm.updateLogScoreValue(11)
        vm.submitExamScore()
        advanceUntilIdle()
        assertEquals(225L, profileRepo.currentProfile().xp)

        assertTrue(vm.uiState.value.awaitingScoreExams.isEmpty())
        assertEquals(3, vm.uiState.value.archivedExams.size)
        val archivedHigh = vm.uiState.value.archivedExams.first { it.exam.id == "exam-high" }
        assertEquals(ExamStatus.ARCHIVED, archivedHigh.exam.status)
        assertEquals(19, archivedHigh.exam.score)
        assertNotNull(vm.uiState.value.bannerMessage)

        // Guard against duplicate scoring of already-archived exam
        vm.openLogScoreSheet("exam-high")
        vm.updateLogScoreValue(20)
        vm.submitExamScore()
        advanceUntilIdle()
        assertEquals(225L, profileRepo.currentProfile().xp)
        assertEquals(19, vm.uiState.value.archivedExams.first { it.exam.id == "exam-high" }.exam.score)

        job.cancel()
    }

    @Test
    fun `logging exam score respects active Blaze 50 percent bonus multiplier`() = runTest(testDispatcher) {
        val book = Book(id = "book-phys", name = "Physics", colorKey = SubjectColorPalette.PEACH)
        val exam = Exam(
            id = "exam-blaze",
            bookId = book.id,
            title = "Final",
            examDate = today.minusDays(1),
            status = ExamStatus.AWAITING_SCORE,
        )
        studyRepo.setBooks(listOf(book))
        studyRepo.setExams(listOf(exam))
        dailyLogRepo.setLog(DailyLog(date = today, streakState = StreakState.BLAZE))

        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        // 18 -> 120 base + 50% Blaze = 180 XP
        vm.openLogScoreSheet("exam-blaze")
        vm.updateLogScoreValue(18)
        vm.submitExamScore()
        advanceUntilIdle()

        assertEquals(180L, profileRepo.currentProfile().xp)

        job.cancel()
    }
}

// region Test Fakes

private class FakeStudyAuthManager(initialUser: AuthUser?) : AuthManager {
    private val flow = MutableStateFlow(initialUser)
    override val currentUserFlow: Flow<AuthUser?> = flow
    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> =
        Result.failure(UnsupportedOperationException())
    override suspend fun signOut() {
        flow.value = null
    }
}

private class FakeStudyRepository : StudyRepository {
    private val booksFlow = MutableStateFlow<List<Book>>(emptyList())
    private val homeworkFlow = MutableStateFlow<List<Homework>>(emptyList())
    private val examsFlow = MutableStateFlow<List<Exam>>(emptyList())
    private val sessionsFlow = MutableStateFlow<List<StudySession>>(emptyList())

    fun setBooks(books: List<Book>) {
        booksFlow.value = books
    }

    fun setExams(exams: List<Exam>) {
        examsFlow.value = exams
    }

    override fun observeBooks(uid: String): Flow<List<Book>> = booksFlow
    override suspend fun upsertBook(uid: String, book: Book) {
        val current = booksFlow.value.toMutableList()
        val idx = current.indexOfFirst { it.id == book.id }
        if (idx >= 0) current[idx] = book else current.add(book)
        booksFlow.value = current
    }
    override suspend fun deleteBook(uid: String, bookId: String) {
        booksFlow.value = booksFlow.value.filterNot { it.id == bookId }
    }

    override fun observeHomework(uid: String): Flow<List<Homework>> = homeworkFlow
    override suspend fun upsertHomework(uid: String, homework: Homework) {
        val current = homeworkFlow.value.toMutableList()
        val idx = current.indexOfFirst { it.id == homework.id }
        if (idx >= 0) current[idx] = homework else current.add(homework)
        homeworkFlow.value = current
    }
    override suspend fun deleteHomework(uid: String, homeworkId: String) {
        homeworkFlow.value = homeworkFlow.value.filterNot { it.id == homeworkId }
    }

    override fun observeExams(uid: String): Flow<List<Exam>> = examsFlow
    override suspend fun upsertExam(uid: String, exam: Exam) {
        val current = examsFlow.value.toMutableList()
        val idx = current.indexOfFirst { it.id == exam.id }
        if (idx >= 0) current[idx] = exam else current.add(exam)
        examsFlow.value = current
    }
    override suspend fun deleteExam(uid: String, examId: String) {
        examsFlow.value = examsFlow.value.filterNot { it.id == examId }
    }

    override fun observeStudySessions(uid: String, date: LocalDate): Flow<List<StudySession>> =
        sessionsFlow.map { list -> list.filter { it.date == date } }
    override suspend fun logStudySession(uid: String, session: StudySession) {
        sessionsFlow.value = sessionsFlow.value + session
    }
}

private class FakeStudyTodayTaskRepository : TodayTaskRepository {
    private val tasksFlow = MutableStateFlow<List<TodayTask>>(emptyList())

    fun currentTasks(): List<TodayTask> = tasksFlow.value

    override fun observeTodayTasks(uid: String, date: LocalDate): Flow<List<TodayTask>> =
        tasksFlow.map { list -> list.filter { it.createdDate == date } }

    override suspend fun upsertTask(uid: String, task: TodayTask) {
        val current = tasksFlow.value.toMutableList()
        val idx = current.indexOfFirst { it.id == task.id }
        if (idx >= 0) current[idx] = task else current.add(task)
        tasksFlow.value = current
    }

    override suspend fun deleteTask(uid: String, taskId: String) {
        tasksFlow.value = tasksFlow.value.filterNot { it.id == taskId }
    }
}

private class FakeStudyDailyLogRepository : DailyLogRepository {
    private val logsFlow = MutableStateFlow<Map<LocalDate, DailyLog>>(emptyMap())

    fun setLog(log: DailyLog) {
        logsFlow.value = logsFlow.value + (log.date to log)
    }

    override fun observeDailyLog(uid: String, date: LocalDate): Flow<DailyLog?> =
        logsFlow.map { it[date] }

    override fun observeDailyLogs(uid: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<DailyLog>> =
        logsFlow.map { map ->
            map.values.filter { log -> !log.date.isBefore(fromDate) && !log.date.isAfter(toDate) }
        }

    override suspend fun upsertDailyLog(uid: String, log: DailyLog) {
        logsFlow.value = logsFlow.value + (log.date to log)
    }
}

private class FakeStudyUserProfileRepository(initial: UserProfile) : UserProfileRepository {
    private val profileFlow = MutableStateFlow<UserProfile?>(initial)

    fun currentProfile(): UserProfile = profileFlow.value!!

    override fun observeProfile(uid: String): Flow<UserProfile?> = profileFlow
    override suspend fun getProfile(uid: String): UserProfile? = profileFlow.value
    override suspend fun upsertProfile(uid: String, profile: UserProfile) {
        profileFlow.value = profile
    }
}

private class FakeStudyProjectRepository : ProjectRepository {
    private val projectsFlow = MutableStateFlow<List<Project>>(emptyList())
    override fun observeProjects(uid: String): Flow<List<Project>> = projectsFlow
    override fun observeProject(uid: String, projectId: String): Flow<Project?> =
        projectsFlow.map { list -> list.firstOrNull { it.id == projectId } }
    override suspend fun upsertProject(uid: String, project: Project) {
        projectsFlow.value = projectsFlow.value + project
    }
    override suspend fun deleteProject(uid: String, projectId: String) {
        projectsFlow.value = projectsFlow.value.filterNot { it.id == projectId }
    }
}

private class FakeStudyClockProvider(
    private val date: LocalDate,
    private val hour: Int = 10,
) : ClockProvider {
    private val zone = ZoneId.of("UTC")
    override fun today(): LocalDate = date
    override fun nowEpochMs(): Long =
        LocalDateTime.of(date.year, date.month, date.dayOfMonth, hour, 0).atZone(zone).toInstant().toEpochMilli()
    override fun currentZoneId(): ZoneId = zone
}

// endregion
