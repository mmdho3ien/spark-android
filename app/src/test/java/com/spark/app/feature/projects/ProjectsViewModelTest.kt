package com.spark.app.feature.projects

import android.content.Context
import com.spark.app.core.designsystem.SubjectColorPalette
import com.spark.app.core.feedback.NoOpFeedbackController
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.data.local.SparkPreferences
import com.spark.app.domain.engine.RoutineEngine
import com.spark.app.domain.engine.StreakEngine
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.Book
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.Homework
import com.spark.app.domain.model.Project
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.StudySession
import com.spark.app.domain.model.TaskSize
import com.spark.app.domain.model.TaskSourceType
import com.spark.app.domain.model.TodayTask
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.ProjectRepository
import com.spark.app.domain.repository.RoutineRepository
import com.spark.app.domain.repository.StudyRepository
import com.spark.app.domain.repository.TodayTaskRepository
import com.spark.app.domain.repository.UserProfileRepository
import com.spark.app.feature.today.TodayTaskSyncDelegate
import com.spark.app.feature.today.TodayViewModel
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testUid = "uid-projects-test"
    private val today = LocalDate.of(2026, 12, 20)

    private lateinit var authManager: FakeProjectsAuthManager
    private lateinit var projectRepo: FakeProjectsRepository
    private lateinit var todayTaskRepo: FakeProjectsTodayTaskRepository
    private lateinit var dailyLogRepo: FakeProjectsDailyLogRepository
    private lateinit var profileRepo: FakeProjectsUserProfileRepository
    private lateinit var studyRepo: FakeProjectsStudyRepository
    private lateinit var routineRepo: FakeProjectsRoutineRepository
    private lateinit var preferences: FakeProjectsPreferences
    private lateinit var clock: FakeProjectsClockProvider
    private lateinit var syncDelegate: TodayTaskSyncDelegate
    private lateinit var widgetUpdater: com.spark.app.widget.RecordingWidgetStateUpdater

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authManager = FakeProjectsAuthManager(
            AuthUser(uid = testUid, displayName = "Alex Spark", email = "alex@spark.app"),
        )
        projectRepo = FakeProjectsRepository()
        todayTaskRepo = FakeProjectsTodayTaskRepository()
        dailyLogRepo = FakeProjectsDailyLogRepository()
        profileRepo = FakeProjectsUserProfileRepository(
            UserProfile(uid = testUid, displayName = "Alex Spark", xp = 0L, rank = 1),
        )
        studyRepo = FakeProjectsStudyRepository()
        routineRepo = FakeProjectsRoutineRepository()
        preferences = FakeProjectsPreferences()
        clock = FakeProjectsClockProvider(date = today)
        widgetUpdater = com.spark.app.widget.RecordingWidgetStateUpdater()
        syncDelegate = TodayTaskSyncDelegate(
            studyRepository = studyRepo,
            projectRepository = projectRepo,
            todayTaskRepository = todayTaskRepo,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createProjectsViewModel(): ProjectsViewModel = ProjectsViewModel(
        authManager = authManager,
        projectRepository = projectRepo,
        todayTaskRepository = todayTaskRepo,
        dailyLogRepository = dailyLogRepo,
        userProfileRepository = profileRepo,
        clockProvider = clock,
        streakEngine = StreakEngine(),
        xpRankEngine = XpRankEngine(),
        taskSyncDelegate = syncDelegate,
        feedbackController = NoOpFeedbackController,
        gamificationTracker = com.spark.app.domain.engine.NoOpGamificationProgressTracker,
        widgetStateUpdater = widgetUpdater,
    )

    private fun createTodayViewModel(): TodayViewModel = TodayViewModel(
        authManager = authManager,
        userProfileRepository = profileRepo,
        dailyLogRepository = dailyLogRepo,
        todayTaskRepository = todayTaskRepo,
        routineRepository = routineRepo,
        clockProvider = clock,
        streakEngine = StreakEngine(),
        routineEngine = RoutineEngine(),
        xpRankEngine = XpRankEngine(),
        taskSyncDelegate = syncDelegate,
        feedbackController = NoOpFeedbackController,
        gamificationTracker = com.spark.app.domain.engine.NoOpGamificationProgressTracker,
        widgetStateUpdater = widgetUpdater,
    )

    @Test
    fun `completing pinned project task upgrades SPARK to BLAZE and pushes live widget update`() = runTest(testDispatcher) {
        // Seed 90m study + SPARK already achieved today, with 6 consecutive Blaze days and 2 of 3 Today tasks done
        profileRepo.upsertProfile(
            testUid,
            UserProfile(
                uid = testUid,
                displayName = "Alex Spark",
                currentStreak = 7,
                mainFreezes = 0,
                consecutiveBlazeDays = 6,
            ),
        )
        dailyLogRepo.upsertDailyLog(
            testUid,
            DailyLog(
                date = today,
                studyMinutesLogged = 95,
                tasksTotal = 3,
                tasksCompleted = 2,
                streakState = com.spark.app.domain.model.StreakState.SPARK,
            ),
        )
        val project = Project(
            id = "proj-blaze",
            title = "Blaze Project",
            colorKey = SubjectColorPalette.PURPLE,
            tasks = listOf(
                com.spark.app.domain.model.ProjectTask(
                    id = "pt-3",
                    title = "Ship release",
                    size = TaskSize.M,
                    isCompleted = false,
                    linkedTodayTaskId = "today-3",
                ),
            ),
        )
        projectRepo.upsertProject(testUid, project)
        todayTaskRepo.upsertTask(
            testUid,
            TodayTask(id = "today-1", title = "Task 1", isCompleted = true, createdDate = today),
        )
        todayTaskRepo.upsertTask(
            testUid,
            TodayTask(id = "today-2", title = "Task 2", isCompleted = true, createdDate = today),
        )
        todayTaskRepo.upsertTask(
            testUid,
            TodayTask(
                id = "today-3",
                title = "Ship release",
                size = TaskSize.M,
                isCompleted = false,
                sourceType = TaskSourceType.PROJECT_TASK,
                sourceId = TodayTaskSyncDelegate.projectTaskSourceId("proj-blaze", "pt-3"),
                createdDate = today,
            ),
        )

        val vm = createProjectsViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.toggleProjectTaskCompletion("proj-blaze", "pt-3")
        advanceUntilIdle()

        val updatedProfile = profileRepo.getProfile(testUid)!!
        // 7th consecutive Blaze day -> +2 Main Freezes and counter resets to 0
        assertEquals(2, updatedProfile.mainFreezes)
        assertEquals(0, updatedProfile.consecutiveBlazeDays)
        assertTrue(widgetUpdater.pushes.isNotEmpty())
        assertEquals(com.spark.app.domain.model.StreakState.BLAZE, widgetUpdater.pushes.last().streakState)

        job.cancel()
    }

    @Test
    fun `project CRUD creates, edits with color sync, classifies deadlines, and deletes with Today cleanup`() =
        runTest(testDispatcher) {
            val vm = createProjectsViewModel()
            val job = launch { vm.uiState.collect {} }
            advanceUntilIdle()

            // Create project with Peach color and deadline in 2 days (DUE_SOON)
            vm.openCreateProjectSheet()
            vm.updateProjectEditorTitle("Portfolio Refresh")
            vm.updateProjectEditorColor(SubjectColorPalette.PEACH)
            vm.updateProjectEditorHasDeadline(true)
            vm.updateProjectEditorDeadlineDays(2)
            vm.submitProjectEditor()
            advanceUntilIdle()

            val created = vm.uiState.value.activeProjects.single()
            assertEquals("Portfolio Refresh", created.project.title)
            assertEquals(SubjectColorPalette.PEACH, created.project.colorKey)
            assertEquals(today.plusDays(2), created.project.deadline)
            assertEquals("2d left", created.deadlineLabel)
            assertEquals(ProjectDeadlineTier.DUE_SOON, created.deadlineTier)
            assertNull(vm.uiState.value.projectEditorDraft)

            // Add a task and pin it to Today
            vm.updateQuickAddTitle("Design hero banner")
            vm.updateQuickAddSize(TaskSize.M)
            vm.submitQuickAddTask(created.project.id)
            advanceUntilIdle()

            val addedTask = vm.uiState.value.allProjectsById.getValue(created.project.id).tasks.single().task
            vm.togglePinTaskToToday(created.project.id, addedTask.id)
            advanceUntilIdle()
            assertEquals(SubjectColorPalette.PEACH, todayTaskRepo.currentTasks().single().colorKey)

            // Edit project title, switch color to Mint, and remove deadline
            vm.openEditProjectSheet(vm.uiState.value.allProjectsById.getValue(created.project.id).project)
            vm.updateProjectEditorTitle("Portfolio v2")
            vm.updateProjectEditorColor(SubjectColorPalette.MINT)
            vm.updateProjectEditorHasDeadline(false)
            vm.submitProjectEditor()
            advanceUntilIdle()

            val edited = vm.uiState.value.activeProjects.single()
            assertEquals("Portfolio v2", edited.project.title)
            assertEquals(SubjectColorPalette.MINT, edited.project.colorKey)
            assertNull(edited.project.deadline)
            assertEquals(ProjectDeadlineTier.NONE, edited.deadlineTier)
            // Pinned TodayTask color stayed in sync
            assertEquals(SubjectColorPalette.MINT, todayTaskRepo.currentTasks().single().colorKey)

            // Delete project -> cleans up pinned TodayTask
            vm.deleteProject(edited.project.id)
            advanceUntilIdle()

            assertTrue(vm.uiState.value.activeProjects.isEmpty())
            assertTrue(todayTaskRepo.currentTasks().isEmpty())

            job.cancel()
        }

    @Test
    fun `task CRUD awards exact S M L XP (+15, +40, +90) and cleans up Today link on task deletion`() =
        runTest(testDispatcher) {
            val vm = createProjectsViewModel()
            val job = launch { vm.uiState.collect {} }
            advanceUntilIdle()

            vm.openCreateProjectSheet()
            vm.updateProjectEditorTitle("YouTube Launch")
            vm.submitProjectEditor()
            advanceUntilIdle()

            val projectId = vm.uiState.value.activeProjects.single().project.id

            // Add S, M, L, and an extra S task (so project does not clear during S/M/L checks)
            vm.updateQuickAddTitle("Write hooks")
            vm.updateQuickAddSize(TaskSize.S)
            vm.submitQuickAddTask(projectId)
            advanceUntilIdle()

            vm.updateQuickAddTitle("Record A-roll")
            vm.updateQuickAddSize(TaskSize.M)
            vm.submitQuickAddTask(projectId)
            advanceUntilIdle()

            vm.updateQuickAddTitle("Edit full video")
            vm.updateQuickAddSize(TaskSize.L)
            vm.submitQuickAddTask(projectId)
            advanceUntilIdle()

            vm.updateQuickAddTitle("Publish thumbnail")
            vm.updateQuickAddSize(TaskSize.S)
            vm.submitQuickAddTask(projectId)
            advanceUntilIdle()

            val tasks = vm.uiState.value.allProjectsById.getValue(projectId).tasks
            val sTask = tasks.first { it.task.title == "Write hooks" }
            val mTask = tasks.first { it.task.title == "Record A-roll" }
            val lTask = tasks.first { it.task.title == "Edit full video" }
            val extraTask = tasks.first { it.task.title == "Publish thumbnail" }

            assertEquals(15, sTask.xpValue)
            assertEquals(40, mTask.xpValue)
            assertEquals(90, lTask.xpValue)

            // Complete S -> +15 XP
            vm.toggleProjectTaskCompletion(projectId, sTask.task.id)
            advanceUntilIdle()
            assertEquals(15L, profileRepo.currentProfile().xp)

            // Complete M -> +40 XP (total 55)
            vm.toggleProjectTaskCompletion(projectId, mTask.task.id)
            advanceUntilIdle()
            assertEquals(55L, profileRepo.currentProfile().xp)

            // Complete L -> +90 XP (strictly +90, not +75; total 145)
            vm.toggleProjectTaskCompletion(projectId, lTask.task.id)
            advanceUntilIdle()
            assertEquals(145L, profileRepo.currentProfile().xp)

            // Pin extraTask to Today, then delete it from Project -> removes linked TodayTask cleanly
            vm.togglePinTaskToToday(projectId, extraTask.task.id)
            advanceUntilIdle()
            assertEquals(1, todayTaskRepo.currentTasks().size)

            vm.deleteProjectTask(projectId, extraTask.task.id)
            advanceUntilIdle()
            assertTrue(todayTaskRepo.currentTasks().isEmpty())
            assertEquals(3, vm.uiState.value.allProjectsById.getValue(projectId).totalCount)

            job.cancel()
        }

    @Test
    fun `bidirectional + Today sync keeps ProjectDetail and TodayScreen in sync without double-awarding XP`() =
        runTest(testDispatcher) {
            val projectsVm = createProjectsViewModel()
            val todayVm = createTodayViewModel()
            val pJob = launch { projectsVm.uiState.collect {} }
            val tJob = launch { todayVm.uiState.collect {} }
            advanceUntilIdle()

            // Create project with 2 tasks so clearing doesn't happen on first task
            projectsVm.openCreateProjectSheet()
            projectsVm.updateProjectEditorTitle("Android Architecture")
            projectsVm.updateProjectEditorColor(SubjectColorPalette.PURPLE)
            projectsVm.submitProjectEditor()
            advanceUntilIdle()

            val projectId = projectsVm.uiState.value.activeProjects.single().project.id
            projectsVm.updateQuickAddTitle("Implement sync delegate")
            projectsVm.updateQuickAddSize(TaskSize.M)
            projectsVm.submitQuickAddTask(projectId)
            advanceUntilIdle()

            projectsVm.updateQuickAddTitle("Write unit tests")
            projectsVm.updateQuickAddSize(TaskSize.S)
            projectsVm.submitQuickAddTask(projectId)
            advanceUntilIdle()

            val task1 = projectsVm.uiState.value.allProjectsById.getValue(projectId).tasks
                .first { it.task.title == "Implement sync delegate" }.task

            // Pin task1 to Today
            projectsVm.togglePinTaskToToday(projectId, task1.id)
            advanceUntilIdle()

            val pinnedTodayTask = todayTaskRepo.currentTasks().single()
            assertEquals(TaskSourceType.PROJECT_TASK, pinnedTodayTask.sourceType)
            assertEquals("$projectId:${task1.id}", pinnedTodayTask.sourceId)
            assertEquals(TaskSize.M, pinnedTodayTask.size)
            assertEquals(SubjectColorPalette.PURPLE, pinnedTodayTask.colorKey)
            assertTrue(
                projectsVm.uiState.value.allProjectsById.getValue(projectId).tasks
                    .first { it.task.id == task1.id }.isPinnedToday,
            )

            // 1. Complete from ProjectDetailScreen -> syncs to TodayTask & awards +40 XP
            projectsVm.toggleProjectTaskCompletion(projectId, task1.id)
            advanceUntilIdle()
            assertTrue(todayTaskRepo.currentTasks().single().isCompleted)
            assertEquals(40L, profileRepo.currentProfile().xp)

            // 2. Uncheck from TodayScreen -> syncs back to ProjectTask
            todayVm.toggleTaskCompletion(todayTaskRepo.currentTasks().single())
            advanceUntilIdle()
            assertFalse(
                projectsVm.uiState.value.allProjectsById.getValue(projectId).tasks
                    .first { it.task.id == task1.id }.task.isCompleted,
            )

            // 3. Re-check from TodayScreen -> syncs back to ProjectTask, ZERO duplicate XP!
            todayVm.toggleTaskCompletion(todayTaskRepo.currentTasks().single())
            advanceUntilIdle()
            assertTrue(
                projectsVm.uiState.value.allProjectsById.getValue(projectId).tasks
                    .first { it.task.id == task1.id }.task.isCompleted,
            )
            assertEquals(40L, profileRepo.currentProfile().xp)

            // 4. Unpin via "In Today" toggle -> removes linked TodayTask and clears link
            projectsVm.togglePinTaskToToday(projectId, task1.id)
            advanceUntilIdle()
            assertTrue(todayTaskRepo.currentTasks().isEmpty())
            assertFalse(
                projectsVm.uiState.value.allProjectsById.getValue(projectId).tasks
                    .first { it.task.id == task1.id }.isPinnedToday,
            )

            pJob.cancel()
            tJob.cancel()
        }

    @Test
    fun `Project Clear Bonus awards +150 XP once when final task completes and is strictly idempotent`() =
        runTest(testDispatcher) {
            val vm = createProjectsViewModel()
            val job = launch { vm.uiState.collect {} }
            advanceUntilIdle()

            vm.openCreateProjectSheet()
            vm.updateProjectEditorTitle("Capstone Paper")
            vm.submitProjectEditor()
            advanceUntilIdle()

            val projectId = vm.uiState.value.activeProjects.single().project.id
            // Empty project (0 tasks) must not be cleared
            assertFalse(vm.uiState.value.activeProjects.single().project.isCleared)
            assertTrue(vm.uiState.value.completedProjects.isEmpty())

            // Add 2 tasks: S (+15) and L (+90)
            vm.updateQuickAddTitle("Outline thesis")
            vm.updateQuickAddSize(TaskSize.S)
            vm.submitQuickAddTask(projectId)
            advanceUntilIdle()

            vm.updateQuickAddTitle("Write final draft")
            vm.updateQuickAddSize(TaskSize.L)
            vm.submitQuickAddTask(projectId)
            advanceUntilIdle()

            val taskS = vm.uiState.value.allProjectsById.getValue(projectId).tasks
                .first { it.task.title == "Outline thesis" }.task
            val taskL = vm.uiState.value.allProjectsById.getValue(projectId).tasks
                .first { it.task.title == "Write final draft" }.task

            // Complete first task -> +15 XP, still active
            vm.toggleProjectTaskCompletion(projectId, taskS.id)
            advanceUntilIdle()
            assertEquals(15L, profileRepo.currentProfile().xp)
            assertEquals(1, vm.uiState.value.activeProjects.size)
            assertTrue(vm.uiState.value.completedProjects.isEmpty())
            assertFalse(vm.uiState.value.allProjectsById.getValue(projectId).project.isCleared)

            // Complete final task -> +90 XP + +150 XP Project Clear Bonus = 255 total XP
            vm.toggleProjectTaskCompletion(projectId, taskL.id)
            advanceUntilIdle()
            assertEquals(15L + 90L + 150L, profileRepo.currentProfile().xp)
            assertTrue(vm.uiState.value.activeProjects.isEmpty())
            assertEquals(1, vm.uiState.value.completedProjects.size)
            assertTrue(vm.uiState.value.completedProjects.single().project.isCleared)

            val clearBanner = vm.uiState.value.bannerMessage
            assertNotNull(clearBanner)
            assertTrue(clearBanner!!.isClearBonus)
            assertTrue(clearBanner.title.contains("+150 XP"))

            // Uncheck and re-check the last task -> strictly idempotent, ZERO extra XP
            vm.dismissBanner()
            vm.toggleProjectTaskCompletion(projectId, taskL.id)
            advanceUntilIdle()
            assertEquals(1, vm.uiState.value.activeProjects.size)
            assertTrue(vm.uiState.value.allProjectsById.getValue(projectId).project.isCleared)

            vm.toggleProjectTaskCompletion(projectId, taskL.id)
            advanceUntilIdle()
            assertEquals(255L, profileRepo.currentProfile().xp)
            assertNull(vm.uiState.value.bannerMessage)

            // Add a 3rd task (+15 XP) and complete it -> awards +15 task XP only, NOT another +150 clear bonus
            vm.updateQuickAddTitle("Proofread references")
            vm.updateQuickAddSize(TaskSize.S)
            vm.submitQuickAddTask(projectId)
            advanceUntilIdle()

            val task3 = vm.uiState.value.allProjectsById.getValue(projectId).tasks
                .first { it.task.title == "Proofread references" }.task
            vm.toggleProjectTaskCompletion(projectId, task3.id)
            advanceUntilIdle()
            assertEquals(270L, profileRepo.currentProfile().xp)

            job.cancel()
        }

    @Test
    fun `formatProjectDeadline classifies overdue, due soon, normal, and completed states`() {
        val (overdueLabel, overdueTier) = formatProjectDeadline(today.minusDays(3), today)
        assertEquals("3d overdue", overdueLabel)
        assertEquals(ProjectDeadlineTier.OVERDUE, overdueTier)

        val (todayLabel, todayTier) = formatProjectDeadline(today, today)
        assertEquals("Due today", todayLabel)
        assertEquals(ProjectDeadlineTier.DUE_SOON, todayTier)

        val (tomorrowLabel, tomorrowTier) = formatProjectDeadline(today.plusDays(1), today)
        assertEquals("Due tomorrow", tomorrowLabel)
        assertEquals(ProjectDeadlineTier.DUE_SOON, tomorrowTier)

        val (normalLabel, normalTier) = formatProjectDeadline(today.plusDays(10), today)
        assertTrue(normalLabel!!.contains("10d left"))
        assertEquals(ProjectDeadlineTier.NORMAL, normalTier)

        val (_, completedTier) = formatProjectDeadline(today.minusDays(2), today, isCompleted = true)
        assertEquals(ProjectDeadlineTier.NORMAL, completedTier)
    }
}

// region Fakes

private class FakeProjectsAuthManager(user: AuthUser?) : AuthManager {
    private val state = MutableStateFlow(user)
    override val currentUserFlow: Flow<AuthUser?> = state
    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> =
        Result.failure(UnsupportedOperationException())
    override suspend fun signOut() {
        state.value = null
    }
}

private class FakeProjectsRepository : ProjectRepository {
    private val projectsFlow = MutableStateFlow<List<Project>>(emptyList())
    override fun observeProjects(uid: String): Flow<List<Project>> = projectsFlow
    override fun observeProject(uid: String, projectId: String): Flow<Project?> =
        projectsFlow.map { list -> list.firstOrNull { it.id == projectId } }

    override suspend fun upsertProject(uid: String, project: Project) {
        val current = projectsFlow.value.toMutableList()
        val index = current.indexOfFirst { it.id == project.id }
        if (index >= 0) current[index] = project else current.add(project)
        projectsFlow.value = current
    }

    override suspend fun deleteProject(uid: String, projectId: String) {
        projectsFlow.value = projectsFlow.value.filterNot { it.id == projectId }
    }
}

private class FakeProjectsTodayTaskRepository : TodayTaskRepository {
    private val tasksFlow = MutableStateFlow<List<TodayTask>>(emptyList())
    fun currentTasks(): List<TodayTask> = tasksFlow.value
    override fun observeTodayTasks(uid: String, date: LocalDate): Flow<List<TodayTask>> =
        tasksFlow.map { list -> list.filter { it.createdDate == date } }

    override suspend fun upsertTask(uid: String, task: TodayTask) {
        val current = tasksFlow.value.toMutableList()
        val index = current.indexOfFirst { it.id == task.id }
        if (index >= 0) current[index] = task else current.add(task)
        tasksFlow.value = current
    }

    override suspend fun deleteTask(uid: String, taskId: String) {
        tasksFlow.value = tasksFlow.value.filterNot { it.id == taskId }
    }
}

private class FakeProjectsDailyLogRepository : DailyLogRepository {
    private val logsFlow = MutableStateFlow<Map<LocalDate, DailyLog>>(emptyMap())
    override fun observeDailyLog(uid: String, date: LocalDate): Flow<DailyLog?> =
        logsFlow.map { it[date] }

    override fun observeDailyLogs(uid: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<DailyLog>> =
        logsFlow.map { map -> map.values.filter { !it.date.isBefore(fromDate) && !it.date.isAfter(toDate) } }

    override suspend fun upsertDailyLog(uid: String, log: DailyLog) {
        logsFlow.value = logsFlow.value + (log.date to log)
    }
}

private class FakeProjectsUserProfileRepository(initial: UserProfile) : UserProfileRepository {
    private val profileFlow = MutableStateFlow<UserProfile?>(initial)
    fun currentProfile(): UserProfile = profileFlow.value!!
    override fun observeProfile(uid: String): Flow<UserProfile?> = profileFlow
    override suspend fun getProfile(uid: String): UserProfile? = profileFlow.value
    override suspend fun upsertProfile(uid: String, profile: UserProfile) {
        profileFlow.value = profile
    }
}

private class FakeProjectsStudyRepository : StudyRepository {
    override fun observeBooks(uid: String): Flow<List<Book>> = MutableStateFlow(emptyList())
    override suspend fun upsertBook(uid: String, book: Book) = Unit
    override suspend fun deleteBook(uid: String, bookId: String) = Unit
    override fun observeHomework(uid: String): Flow<List<Homework>> = MutableStateFlow(emptyList())
    override suspend fun upsertHomework(uid: String, homework: Homework) = Unit
    override suspend fun deleteHomework(uid: String, homeworkId: String) = Unit
    override fun observeExams(uid: String): Flow<List<Exam>> = MutableStateFlow(emptyList())
    override suspend fun upsertExam(uid: String, exam: Exam) = Unit
    override suspend fun deleteExam(uid: String, examId: String) = Unit
    override fun observeStudySessions(uid: String, date: LocalDate): Flow<List<StudySession>> =
        MutableStateFlow(emptyList())
    override suspend fun logStudySession(uid: String, session: StudySession) = Unit
}

private class FakeProjectsRoutineRepository : RoutineRepository {
    override fun observeRoutines(uid: String): Flow<List<Routine>> = MutableStateFlow(emptyList())
    override suspend fun upsertRoutine(uid: String, routine: Routine) = Unit
    override suspend fun deleteRoutine(uid: String, routineId: String) = Unit
}

private class FakeProjectsPreferences : SparkPreferences {
    private val haptics = MutableStateFlow(true)
    private val sound = MutableStateFlow(true)
    override val hapticsEnabled: Flow<Boolean> = haptics
    override val soundEnabled: Flow<Boolean> = sound
    override suspend fun setHapticsEnabled(enabled: Boolean) {
        haptics.value = enabled
    }
    override suspend fun setSoundEnabled(enabled: Boolean) {
        sound.value = enabled
    }
}

private class FakeProjectsClockProvider(private val date: LocalDate) : ClockProvider {
    private val zone = ZoneId.of("UTC")
    override fun today(): LocalDate = date
    override fun nowEpochMs(): Long =
        LocalDateTime.of(date.year, date.month, date.dayOfMonth, 10, 0).atZone(zone).toInstant().toEpochMilli()
    override fun currentZoneId(): ZoneId = zone
}

// endregion
