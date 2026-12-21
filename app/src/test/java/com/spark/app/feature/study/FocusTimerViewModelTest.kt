package com.spark.app.feature.study

import android.content.Context
import android.view.View
import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.core.feedback.FeedbackController
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.domain.engine.StreakEngine
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.Book
import com.spark.app.domain.model.Chapter
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.Homework
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.StudySession
import com.spark.app.domain.model.StudySessionTag
import com.spark.app.domain.model.StudyTimerMode
import com.spark.app.domain.model.TaskSize
import com.spark.app.domain.model.TodayTask
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.StudyRepository
import com.spark.app.domain.repository.TodayTaskRepository
import com.spark.app.domain.repository.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class FocusTimerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testUid = "uid-focus-test"
    private val today = LocalDate.of(2026, 12, 20)

    private lateinit var authManager: FakeFocusAuthManager
    private lateinit var studyRepo: FakeFocusStudyRepository
    private lateinit var todayTaskRepo: FakeFocusTodayTaskRepository
    private lateinit var dailyLogRepo: FakeFocusDailyLogRepository
    private lateinit var profileRepo: FakeFocusUserProfileRepository
    private lateinit var clock: FakeFocusClockProvider
    private lateinit var feedback: RecordingFeedbackController
    private lateinit var widgetUpdater: com.spark.app.widget.RecordingWidgetStateUpdater

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authManager = FakeFocusAuthManager(
            AuthUser(uid = testUid, displayName = "Alex Spark", email = "alex@spark.app"),
        )
        studyRepo = FakeFocusStudyRepository()
        todayTaskRepo = FakeFocusTodayTaskRepository()
        dailyLogRepo = FakeFocusDailyLogRepository()
        profileRepo = FakeFocusUserProfileRepository(
            UserProfile(uid = testUid, displayName = "Alex Spark", xp = 0L, rank = 1),
        )
        clock = FakeFocusClockProvider(
            date = today,
            epochMs = 1_700_000_000_000L,
        )
        feedback = RecordingFeedbackController()
        widgetUpdater = com.spark.app.widget.RecordingWidgetStateUpdater()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): FocusTimerViewModel = FocusTimerViewModel(
        authManager = authManager,
        studyRepository = studyRepo,
        todayTaskRepository = todayTaskRepo,
        dailyLogRepository = dailyLogRepo,
        userProfileRepository = profileRepo,
        clockProvider = clock,
        streakEngine = StreakEngine(),
        xpRankEngine = XpRankEngine(),
        feedbackController = feedback,
        gamificationTracker = com.spark.app.domain.engine.NoOpGamificationProgressTracker,
        widgetStateUpdater = widgetUpdater,
    )

    @Test
    fun `timestamp elapsed math stays accurate across pause resume and Pomodoro completion`() = runTest(testDispatcher) {
        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        try {
            advanceUntilIdle()

            vm.selectMode(StudyTimerMode.POMODORO)
            vm.updatePomodoroMinutes(30)
            vm.startTimer()
            runCurrent()

            // Advance clock by 12 minutes (simulating screen off without relying on delay ticks)
            clock.advanceMinutes(12)
            vm.syncElapsedTime()
            runCurrent()
            assertEquals(12 * 60_000L, vm.uiState.value.elapsedMs)
            assertEquals("18:00", vm.uiState.value.formattedTimerText)

            // Pause for 10 minutes -> elapsed must NOT advance while paused
            vm.pauseTimer()
            clock.advanceMinutes(10)
            vm.syncElapsedTime()
            runCurrent()
            assertEquals(FocusTimerPhase.PAUSED, vm.uiState.value.phase)
            assertEquals(12 * 60_000L, vm.uiState.value.elapsedMs)

            // Resume and advance 18 more minutes -> completes 30m Pomodoro automatically
            vm.resumeTimer()
            clock.advanceMinutes(18)
            vm.syncElapsedTime()
            runCurrent()

            assertEquals(FocusTimerPhase.COMPLETED, vm.uiState.value.phase)
            assertEquals(30 * 60_000L, vm.uiState.value.elapsedMs)
            assertEquals("00:00", vm.uiState.value.formattedTimerText)
            assertNotNull(vm.uiState.value.postSessionDraft)
            assertEquals(30, vm.uiState.value.postSessionDraft?.durationMinutes)
            assertEquals(1, feedback.successCount)
        } finally {
            vm.discardSession()
            job.cancel()
        }
    }

    @Test
    fun `screen off preserves Deep Focus while app switch forfeits only the 25 percent bonus`() = runTest(testDispatcher) {
        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        try {
            advanceUntilIdle()

            vm.selectMode(StudyTimerMode.STOPWATCH)
            vm.startTimer()
            runCurrent()
            assertTrue(vm.uiState.value.deepFocusEarned)

            // 1. Screen locked (isInteractive == false) -> Deep Focus remains intact
            vm.onAppStopped(isScreenInteractive = false)
            clock.advanceMinutes(20)
            vm.syncElapsedTime()
            runCurrent()
            assertTrue(vm.uiState.value.deepFocusEarned)
            assertEquals(20, vm.uiState.value.loggedWholeMinutes)

            // 2. User switches to another app while screen is awake (isInteractive == true) -> forfeits +25% bonus only
            vm.onAppStopped(isScreenInteractive = true)
            clock.advanceMinutes(10)
            vm.syncElapsedTime()
            runCurrent()
            assertFalse(vm.uiState.value.deepFocusEarned)
            // Study minutes are NEVER deleted or penalized
            assertEquals(30, vm.uiState.value.loggedWholeMinutes)

            vm.requestFinish()
            runCurrent()
            val draft = vm.uiState.value.postSessionDraft
            assertNotNull(draft)
            assertEquals(30, draft?.durationMinutes)
            assertFalse(draft!!.deepFocusEarned)
            assertEquals(30, draft.xpPreview.baseMinutesXp)
            assertEquals(0, draft.xpPreview.deepFocusBonusXp)
            assertEquals(30, draft.xpPreview.totalXp)
        } finally {
            vm.discardSession()
            job.cancel()
        }
    }

    @Test
    fun `saving 30m Deep Focus session logs StudySession updates DailyLog triggers Spark and awards 25 percent bonus XP`() =
        runTest(testDispatcher) {
            val book = Book(
                id = "book-phys",
                name = "Physics",
                colorKey = SubjectColorPalette.MINT,
                chapters = listOf(Chapter(1, "Kinematics")),
            )
            studyRepo.setBooks(listOf(book))
            // 1 of 2 Today tasks completed (50% -> qualifies for Spark once 30m study is logged)
            todayTaskRepo.setTasks(
                listOf(
                    TodayTask(id = "t1", title = "Task 1", size = TaskSize.S, isCompleted = true, createdDate = today),
                    TodayTask(id = "t2", title = "Task 2", size = TaskSize.S, isCompleted = false, createdDate = today),
                ),
            )

            val vm = createViewModel()
            val job = launch { vm.uiState.collect {} }
            try {
                advanceUntilIdle()

                // Auto-selects the available Book target
                assertEquals("book_book-phys", vm.uiState.value.selectedTarget.id)

                vm.selectMode(StudyTimerMode.STOPWATCH)
                vm.startTimer()
                clock.advanceMinutes(30)
                vm.requestFinish()
                runCurrent()

                val draft = vm.uiState.value.postSessionDraft
                assertNotNull(draft)
                assertTrue(draft!!.xpPreview.willUnlockSpark)
                assertEquals(30, draft.xpPreview.baseMinutesXp)
                assertEquals(8, draft.xpPreview.deepFocusBonusXp) // round(30 * 1.25) = 38 -> +8 bonus
                assertEquals(38, draft.xpPreview.totalXp)

                vm.selectPostSessionTag(StudySessionTag.PRACTICE)
                vm.updatePostSessionNote("Worked through kinematics sets")
                vm.saveSession()
                advanceUntilIdle()

                // Verify StudySession logged
                val savedSession = studyRepo.loggedSessions.single()
                assertEquals("book-phys", savedSession.bookId)
                assertEquals(StudyTimerMode.STOPWATCH, savedSession.mode)
                assertEquals(30, savedSession.durationMinutes)
                assertTrue(savedSession.deepFocusEarned)
                assertEquals(StudySessionTag.PRACTICE, savedSession.tag)
                assertEquals("Worked through kinematics sets", savedSession.note)
                assertEquals(38, savedSession.xpEarned)

                // Verify DailyLog updated and Spark streak triggered
                val savedLog = dailyLogRepo.currentLog(today)
                assertNotNull(savedLog)
                assertEquals(30, savedLog?.studyMinutesLogged)
                assertEquals(StreakState.SPARK, savedLog?.streakState)

                // Verify UserProfile streak + XP updated
                val savedProfile = profileRepo.currentProfile()
                assertEquals(1, savedProfile.currentStreak)
                assertEquals(38L, savedProfile.xp)
                assertTrue(vm.uiState.value.sessionSaved)
                assertTrue(feedback.successCount >= 1)
            } finally {
                vm.discardSession()
                job.cancel()
            }
        }

    @Test
    fun `saving session crossing 90m upgrades to Blaze and applies Deep Focus Blaze and Booster XP multipliers`() =
        runTest(testDispatcher) {
            // 3 of 3 Today tasks completed (100% >= 80%, meets 3-task floor) + 60m already logged
            todayTaskRepo.setTasks(
                listOf(
                    TodayTask(id = "t1", title = "A", isCompleted = true, createdDate = today),
                    TodayTask(id = "t2", title = "B", isCompleted = true, createdDate = today),
                    TodayTask(id = "t3", title = "C", isCompleted = true, createdDate = today),
                ),
            )
            dailyLogRepo.setLog(
                DailyLog(
                    date = today,
                    studyMinutesLogged = 60,
                    tasksTotal = 3,
                    tasksCompleted = 3,
                    streakState = StreakState.SPARK,
                ),
            )
            profileRepo.setProfile(
                UserProfile(
                    uid = testUid,
                    displayName = "Alex Spark",
                    xp = 100L,
                    rank = 1,
                    currentStreak = 4,
                    longestStreak = 4,
                    xpBoosterExpiresAtEpochMs = clock.nowEpochMs() + 3_600_000L, // 2x booster active
                ),
            )

            val vm = createViewModel()
            val job = launch { vm.uiState.collect {} }
            try {
                advanceUntilIdle()

                // No study items exist -> General Study fallback is active
                assertEquals(FocusTimerUiState.GENERAL_STUDY_BOOK_ID, vm.uiState.value.selectedTarget.bookId)

                vm.selectMode(StudyTimerMode.POMODORO)
                vm.updatePomodoroMinutes(30)
                vm.startTimer()
                clock.advanceMinutes(30)
                vm.syncElapsedTime()
                runCurrent()

                // 30m + Deep Focus (+25%) = 38 base
                // Blaze (+50% of 38 = 19) -> 57
                // 2x Booster -> 114 total XP
                val draft = vm.uiState.value.postSessionDraft
                assertNotNull(draft)
                assertTrue(draft!!.xpPreview.willUnlockBlaze)
                assertEquals(114, draft.xpPreview.totalXp)

                vm.saveSession()
                advanceUntilIdle()

                val savedLog = dailyLogRepo.currentLog(today)
                assertEquals(90, savedLog?.studyMinutesLogged)
                assertEquals(StreakState.BLAZE, savedLog?.streakState)
                assertTrue(savedLog?.blazeBonusAwarded == true)

                val savedProfile = profileRepo.currentProfile()
                // Streak must NOT double-increment on SPARK -> BLAZE upgrade
                assertEquals(4, savedProfile.currentStreak)
                assertEquals(1, savedProfile.consecutiveBlazeDays)
                assertEquals(214L, savedProfile.xp) // 100 + 114
                assertEquals(
                    listOf(com.spark.app.widget.RecordedWidgetPush(currentStreak = 4, streakState = StreakState.BLAZE)),
                    widgetUpdater.pushes,
                )
            } finally {
                vm.discardSession()
                job.cancel()
            }
        }

    @Test
    fun `finishing under 1 minute opens discard prompt and discarding writes nothing`() = runTest(testDispatcher) {
        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        try {
            advanceUntilIdle()

            vm.selectMode(StudyTimerMode.STOPWATCH)
            vm.startTimer()
            clock.advanceSeconds(42)
            vm.requestFinish()
            runCurrent()

            assertTrue(vm.uiState.value.showDiscardPrompt)
            assertNull(vm.uiState.value.postSessionDraft)

            vm.discardSession()
            advanceUntilIdle()

            assertEquals(FocusTimerPhase.IDLE, vm.uiState.value.phase)
            assertFalse(vm.uiState.value.showDiscardPrompt)
            assertTrue(studyRepo.loggedSessions.isEmpty())
            assertNull(dailyLogRepo.currentLog(today))
            assertEquals(0L, profileRepo.currentProfile().xp)
        } finally {
            vm.discardSession()
            job.cancel()
        }
    }
}

// region Test Fakes

private class FakeFocusAuthManager(user: AuthUser?) : AuthManager {
    private val state = MutableStateFlow(user)
    override val currentUserFlow: Flow<AuthUser?> = state
    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> =
        Result.failure(UnsupportedOperationException())
    override suspend fun signOut() {
        state.value = null
    }
}

private class FakeFocusStudyRepository : StudyRepository {
    private val booksState = MutableStateFlow<List<Book>>(emptyList())
    private val homeworkState = MutableStateFlow<List<Homework>>(emptyList())
    private val examsState = MutableStateFlow<List<Exam>>(emptyList())
    private val sessionsState = MutableStateFlow<List<StudySession>>(emptyList())

    val loggedSessions: List<StudySession> get() = sessionsState.value

    fun setBooks(books: List<Book>) {
        booksState.value = books
    }

    override fun observeBooks(uid: String): Flow<List<Book>> = booksState
    override suspend fun upsertBook(uid: String, book: Book) {
        booksState.value = booksState.value.filterNot { it.id == book.id } + book
    }
    override suspend fun deleteBook(uid: String, bookId: String) {
        booksState.value = booksState.value.filterNot { it.id == bookId }
    }
    override fun observeHomework(uid: String): Flow<List<Homework>> = homeworkState
    override suspend fun upsertHomework(uid: String, homework: Homework) {
        homeworkState.value = homeworkState.value.filterNot { it.id == homework.id } + homework
    }
    override suspend fun deleteHomework(uid: String, homeworkId: String) {
        homeworkState.value = homeworkState.value.filterNot { it.id == homeworkId }
    }
    override fun observeExams(uid: String): Flow<List<Exam>> = examsState
    override suspend fun upsertExam(uid: String, exam: Exam) {
        examsState.value = examsState.value.filterNot { it.id == exam.id } + exam
    }
    override suspend fun deleteExam(uid: String, examId: String) {
        examsState.value = examsState.value.filterNot { it.id == examId }
    }
    override fun observeStudySessions(uid: String, date: LocalDate): Flow<List<StudySession>> =
        sessionsState.map { list -> list.filter { it.date == date } }
    override suspend fun logStudySession(uid: String, session: StudySession) {
        sessionsState.value = sessionsState.value + session
    }
}

private class FakeFocusTodayTaskRepository : TodayTaskRepository {
    private val state = MutableStateFlow<List<TodayTask>>(emptyList())
    fun setTasks(tasks: List<TodayTask>) {
        state.value = tasks
    }
    override fun observeTodayTasks(uid: String, date: LocalDate): Flow<List<TodayTask>> =
        state.map { list -> list.filter { it.createdDate == date } }
    override suspend fun upsertTask(uid: String, task: TodayTask) {
        state.value = state.value.filterNot { it.id == task.id } + task
    }
    override suspend fun deleteTask(uid: String, taskId: String) {
        state.value = state.value.filterNot { it.id == taskId }
    }
}

private class FakeFocusDailyLogRepository : DailyLogRepository {
    private val logs = MutableStateFlow<Map<LocalDate, DailyLog>>(emptyMap())
    fun setLog(log: DailyLog) {
        logs.value = logs.value + (log.date to log)
    }
    fun currentLog(date: LocalDate): DailyLog? = logs.value[date]
    override fun observeDailyLog(uid: String, date: LocalDate): Flow<DailyLog?> =
        logs.map { it[date] }
    override fun observeDailyLogs(uid: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<DailyLog>> =
        logs.map { map -> map.values.filter { !it.date.isBefore(fromDate) && !it.date.isAfter(toDate) } }
    override suspend fun upsertDailyLog(uid: String, log: DailyLog) {
        logs.value = logs.value + (log.date to log)
    }
}

private class FakeFocusUserProfileRepository(initial: UserProfile) : UserProfileRepository {
    private val state = MutableStateFlow<UserProfile?>(initial)
    fun currentProfile(): UserProfile = state.value!!
    fun setProfile(profile: UserProfile) {
        state.value = profile
    }
    override fun observeProfile(uid: String): Flow<UserProfile?> = state
    override suspend fun getProfile(uid: String): UserProfile? = state.value
    override suspend fun upsertProfile(uid: String, profile: UserProfile) {
        state.value = profile
    }
}

private class FakeFocusClockProvider(
    private val date: LocalDate,
    private var epochMs: Long,
    private val zone: ZoneId = ZoneId.of("UTC"),
) : ClockProvider {
    override fun today(): LocalDate = date
    override fun nowEpochMs(): Long = epochMs
    override fun currentZoneId(): ZoneId = zone

    fun advanceSeconds(seconds: Long) {
        epochMs += seconds * 1_000L
    }

    fun advanceMinutes(minutes: Long) {
        epochMs += minutes * 60_000L
    }
}

private class RecordingFeedbackController : FeedbackController {
    var clickCount = 0
    var tickCount = 0
    var successCount = 0

    override fun performLightClick(view: View?) {
        clickCount++
    }

    override fun performWheelTick(view: View?) {
        tickCount++
    }

    override fun performSuccess(view: View?) {
        successCount++
    }
}

// endregion
