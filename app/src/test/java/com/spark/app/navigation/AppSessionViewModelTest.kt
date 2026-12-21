package com.spark.app.navigation

import android.content.Context
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.data.auth.FakeDayRolloverExecutor
import com.spark.app.data.auth.FakeSessionClockProvider
import com.spark.app.data.auth.FakeSessionDailyLogRepository
import com.spark.app.data.auth.FakeUserProfileRepository
import com.spark.app.data.auth.UserSessionInitializer
import com.spark.app.domain.model.Book
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.Homework
import com.spark.app.domain.model.Project
import com.spark.app.domain.model.StudySession
import com.spark.app.domain.model.TodayTask
import com.spark.app.domain.repository.ProjectRepository
import com.spark.app.domain.repository.StudyRepository
import com.spark.app.domain.repository.TodayTaskRepository
import com.spark.app.feature.today.TodayTaskSyncDelegate
import com.spark.app.widget.RecordingWidgetStateUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class AppSessionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createSyncDelegate(): TodayTaskSyncDelegate = TodayTaskSyncDelegate(
        studyRepository = EmptySessionStudyRepository(),
        projectRepository = EmptySessionProjectRepository(),
        todayTaskRepository = EmptySessionTodayTaskRepository(),
    )

    @Test
    fun `emits SignedOut when no user is signed in`() = runTest(testDispatcher) {
        val authManager = FakeAuthManager(initialUser = null)
        val repo = FakeUserProfileRepository()
        val rollover = FakeDayRolloverExecutor()
        val widgetUpdater = RecordingWidgetStateUpdater()
        val clock = FakeSessionClockProvider()
        val viewModel = AppSessionViewModel(
            authManager = authManager,
            userProfileRepository = repo,
            userSessionInitializer = UserSessionInitializer(
                userProfileRepository = repo,
                dailyLogRepository = FakeSessionDailyLogRepository(),
                dayRolloverExecutor = rollover,
                clockProvider = clock,
                widgetStateUpdater = widgetUpdater,
            ),
            celebrationDispatcher = com.spark.app.core.celebration.NoOpCelebrationDispatcher,
            gamificationTracker = com.spark.app.domain.engine.NoOpGamificationProgressTracker,
            widgetStateUpdater = widgetUpdater,
            clockProvider = clock,
            todayTaskSyncDelegate = createSyncDelegate(),
        )

        val collectJob = launch { viewModel.sessionState.collect {} }
        advanceUntilIdle()

        assertEquals(AppSessionState.SignedOut, viewModel.sessionState.value)
        assertTrue(rollover.executedUids.isEmpty())
        assertTrue(widgetUpdater.pushes.isEmpty())
        collectJob.cancel()
    }

    @Test
    fun `initializes profile, runs rollover, pushes widget state, and resets widget on signOut`() = runTest(testDispatcher) {
        val user = AuthUser(
            uid = "uid-1",
            displayName = "Spark Tester",
            email = "tester@spark.app",
        )
        val authManager = FakeAuthManager(initialUser = user)
        val repo = FakeUserProfileRepository()
        val rollover = FakeDayRolloverExecutor()
        val widgetUpdater = RecordingWidgetStateUpdater()
        val clock = FakeSessionClockProvider()
        val syncDelegate = createSyncDelegate()
        assertTrue(syncDelegate.claimTaskXpIfFirst("today:task-1"))

        val viewModel = AppSessionViewModel(
            authManager = authManager,
            userProfileRepository = repo,
            userSessionInitializer = UserSessionInitializer(
                userProfileRepository = repo,
                dailyLogRepository = FakeSessionDailyLogRepository(),
                dayRolloverExecutor = rollover,
                clockProvider = clock,
                widgetStateUpdater = widgetUpdater,
            ),
            celebrationDispatcher = com.spark.app.core.celebration.NoOpCelebrationDispatcher,
            gamificationTracker = com.spark.app.domain.engine.NoOpGamificationProgressTracker,
            widgetStateUpdater = widgetUpdater,
            clockProvider = clock,
            todayTaskSyncDelegate = syncDelegate,
        )

        val collectJob = launch { viewModel.sessionState.collect {} }
        advanceUntilIdle()

        val signedIn = viewModel.sessionState.value as AppSessionState.SignedIn
        assertEquals(user, signedIn.user)
        assertEquals("Spark Tester", signedIn.profile?.displayName)
        assertEquals(false, signedIn.isInitializing)
        assertEquals(listOf("uid-1"), rollover.executedUids)
        assertEquals(1, widgetUpdater.pushes.size)

        viewModel.signOut()
        advanceUntilIdle()

        assertEquals(1, authManager.signOutCount)
        assertEquals(1, widgetUpdater.resetCount)
        assertEquals(AppSessionState.SignedOut, viewModel.sessionState.value)
        // Session XP dedup keys were cleared on sign-out
        assertTrue(syncDelegate.claimTaskXpIfFirst("today:task-1"))
        collectJob.cancel()
    }

    @Test
    fun `onAppForegrounded re-runs idempotent rollover only when local date advances`() = runTest(testDispatcher) {
        val user = AuthUser(
            uid = "uid-midnight",
            displayName = "Midnight Tester",
            email = "midnight@spark.app",
        )
        val authManager = FakeAuthManager(initialUser = user)
        val repo = FakeUserProfileRepository()
        val rollover = FakeDayRolloverExecutor()
        val widgetUpdater = RecordingWidgetStateUpdater()
        val clock = MutableSessionClockProvider(LocalDate.of(2026, 12, 20))

        val viewModel = AppSessionViewModel(
            authManager = authManager,
            userProfileRepository = repo,
            userSessionInitializer = UserSessionInitializer(
                userProfileRepository = repo,
                dailyLogRepository = FakeSessionDailyLogRepository(),
                dayRolloverExecutor = rollover,
                clockProvider = clock,
                widgetStateUpdater = widgetUpdater,
            ),
            celebrationDispatcher = com.spark.app.core.celebration.NoOpCelebrationDispatcher,
            gamificationTracker = com.spark.app.domain.engine.NoOpGamificationProgressTracker,
            widgetStateUpdater = widgetUpdater,
            clockProvider = clock,
            todayTaskSyncDelegate = createSyncDelegate(),
        )

        val collectJob = launch { viewModel.sessionState.collect {} }
        advanceUntilIdle()
        assertEquals(1, rollover.executedUids.size)

        // Same day foreground -> no-op
        viewModel.onAppForegrounded()
        advanceUntilIdle()
        assertEquals(1, rollover.executedUids.size)

        // Next calendar day foreground -> re-runs rollover
        clock.currentDate = LocalDate.of(2026, 12, 21)
        viewModel.onAppForegrounded()
        advanceUntilIdle()
        assertEquals(2, rollover.executedUids.size)
        assertEquals(2, widgetUpdater.pushes.size)

        collectJob.cancel()
    }
}

private class MutableSessionClockProvider(
    var currentDate: LocalDate,
) : ClockProvider {
    override fun today(): LocalDate = currentDate
    override fun nowEpochMs(): Long = 1_700_000_000_000L
    override fun currentZoneId(): ZoneId = ZoneId.of("UTC")
}

private class EmptySessionStudyRepository : StudyRepository {
    override fun observeBooks(uid: String): Flow<List<Book>> = flowOf(emptyList())
    override suspend fun upsertBook(uid: String, book: Book) = Unit
    override suspend fun deleteBook(uid: String, bookId: String) = Unit
    override fun observeHomework(uid: String): Flow<List<Homework>> = flowOf(emptyList())
    override suspend fun upsertHomework(uid: String, homework: Homework) = Unit
    override suspend fun deleteHomework(uid: String, homeworkId: String) = Unit
    override fun observeExams(uid: String): Flow<List<Exam>> = flowOf(emptyList())
    override suspend fun upsertExam(uid: String, exam: Exam) = Unit
    override suspend fun deleteExam(uid: String, examId: String) = Unit
    override fun observeStudySessions(uid: String, date: LocalDate): Flow<List<StudySession>> = flowOf(emptyList())
    override suspend fun logStudySession(uid: String, session: StudySession) = Unit
}

private class EmptySessionProjectRepository : ProjectRepository {
    override fun observeProjects(uid: String): Flow<List<Project>> = flowOf(emptyList())
    override fun observeProject(uid: String, projectId: String): Flow<Project?> = flowOf(null)
    override suspend fun upsertProject(uid: String, project: Project) = Unit
    override suspend fun deleteProject(uid: String, projectId: String) = Unit
}

private class EmptySessionTodayTaskRepository : TodayTaskRepository {
    override fun observeTodayTasks(uid: String, date: LocalDate): Flow<List<TodayTask>> = flowOf(emptyList())
    override suspend fun upsertTask(uid: String, task: TodayTask) = Unit
    override suspend fun deleteTask(uid: String, taskId: String) = Unit
}

private class FakeAuthManager(
    initialUser: AuthUser?,
) : AuthManager {
    private val userFlow = MutableStateFlow(initialUser)
    var signOutCount: Int = 0
        private set

    override val currentUserFlow: Flow<AuthUser?> = userFlow

    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> =
        Result.failure(UnsupportedOperationException("Not used in session test"))

    override suspend fun signOut() {
        signOutCount++
        userFlow.value = null
    }
}
