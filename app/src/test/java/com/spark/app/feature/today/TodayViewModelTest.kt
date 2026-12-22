package com.spark.app.feature.today

import android.content.Context
import com.spark.app.core.designsystem.components.FlameMood
import com.spark.app.core.feedback.NoOpFeedbackController
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.data.local.SparkPreferences
import com.spark.app.domain.engine.NoOpGamificationProgressTracker
import com.spark.app.domain.engine.RoutineEngine
import com.spark.app.domain.engine.StreakEngine
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.Book
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.ExamChapterProgress
import com.spark.app.domain.model.ExamStage
import com.spark.app.domain.model.Homework
import com.spark.app.domain.model.Project
import com.spark.app.domain.model.ProjectTask
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.RoutineMode
import com.spark.app.domain.model.RoutineSlot
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.StudySession
import com.spark.app.domain.model.TaskPriority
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
class TodayViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testUid = "uid-today-test"
    private val today = LocalDate.of(2026, 12, 20)

    private lateinit var authManager: FakeTodayAuthManager
    private lateinit var profileRepo: FakeTodayUserProfileRepository
    private lateinit var dailyLogRepo: FakeTodayDailyLogRepository
    private lateinit var taskRepo: FakeTodayTaskRepository
    private lateinit var routineRepo: FakeTodayRoutineRepository
    private lateinit var studyRepo: FakeTodayStudyRepository
    private lateinit var projectRepo: FakeTodayProjectRepository
    private lateinit var preferences: FakeSparkPreferences
    private lateinit var clock: FakeTodayClockProvider
    private lateinit var widgetUpdater: com.spark.app.widget.RecordingWidgetStateUpdater

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authManager = FakeTodayAuthManager(
            AuthUser(uid = testUid, displayName = "Alex Spark", email = "alex@spark.app"),
        )
        profileRepo = FakeTodayUserProfileRepository(
            UserProfile(uid = testUid, displayName = "Alex Spark", xp = 0L, rank = 1, currentStreak = 2, mainFreezes = 1),
        )
        dailyLogRepo = FakeTodayDailyLogRepository()
        taskRepo = FakeTodayTaskRepository()
        routineRepo = FakeTodayRoutineRepository()
        studyRepo = FakeTodayStudyRepository()
        projectRepo = FakeTodayProjectRepository()
        preferences = FakeSparkPreferences()
        clock = FakeTodayClockProvider(date = today, hour = 9)
        widgetUpdater = com.spark.app.widget.RecordingWidgetStateUpdater()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): TodayViewModel = TodayViewModel(
        authManager = authManager,
        userProfileRepository = profileRepo,
        dailyLogRepository = dailyLogRepo,
        todayTaskRepository = taskRepo,
        routineRepository = routineRepo,
        clockProvider = clock,
        streakEngine = StreakEngine(),
        routineEngine = RoutineEngine(),
        xpRankEngine = XpRankEngine(),
        taskSyncDelegate = TodayTaskSyncDelegate(studyRepo, projectRepo, taskRepo),
        feedbackController = NoOpFeedbackController,
        gamificationTracker = NoOpGamificationProgressTracker,
        widgetStateUpdater = widgetUpdater,
    )

    @Test
    fun `routine CRUD creates, edits, and deletes routines synced to repository`() = runTest(testDispatcher) {
        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        // Create a Counter routine in NIGHT slot
        vm.startNewRoutine()
        vm.updateRoutineEditorTitle("Brush teeth")
        vm.updateRoutineEditorSlot(RoutineSlot.NIGHT)
        vm.updateRoutineEditorMode(RoutineMode.COUNTER)
        vm.updateRoutineEditorTargetCount(2)
        vm.saveRoutine()
        advanceUntilIdle()

        val created = vm.uiState.value.allRoutines.single()
        assertEquals("Brush teeth", created.title)
        assertEquals(RoutineSlot.NIGHT, created.slot)
        assertEquals(RoutineMode.COUNTER, created.mode)
        assertEquals(2, created.targetCount)

        // Edit routine
        vm.startEditRoutine(created)
        vm.updateRoutineEditorTitle("Brush & Floss")
        vm.updateRoutineEditorSlot(RoutineSlot.MORNING)
        vm.saveRoutine()
        advanceUntilIdle()

        val edited = vm.uiState.value.allRoutines.single()
        assertEquals("Brush & Floss", edited.title)
        assertEquals(RoutineSlot.MORNING, edited.slot)
        assertEquals(1, vm.uiState.value.routineGroups.size)
        assertEquals("MORNING", vm.uiState.value.routineGroups.first().label)

        // Delete routine
        vm.deleteRoutine(edited.id)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.allRoutines.isEmpty())

        job.cancel()
    }

    @Test
    fun `routine tap awards 0 direct XP on daily check-off and awards milestone XP at 14 days`() = runTest(testDispatcher) {
        val counterRoutine = Routine(
            id = "r-water",
            title = "Brush teeth",
            slot = RoutineSlot.MORNING,
            mode = RoutineMode.COUNTER,
            targetCount = 2,
            currentCount = 0,
            miniStreak = 4,
        )
        val milestoneRoutine = Routine(
            id = "r-read",
            title = "Morning stretch",
            slot = RoutineSlot.MORNING,
            mode = RoutineMode.CHECK,
            targetCount = 1,
            miniStreak = 13,
            highestMilestoneAwarded = 0,
        )
        routineRepo.setRoutines(listOf(counterRoutine, milestoneRoutine))

        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        // First counter tap: 0/2 -> 1/2 (not completed yet, 0 XP)
        vm.onRoutineTap(counterRoutine)
        advanceUntilIdle()
        val afterFirst = vm.uiState.value.allRoutines.first { it.id == "r-water" }
        assertEquals(1, afterFirst.currentCount)
        assertFalse(afterFirst.isCompletedToday)
        assertEquals(0L, vm.uiState.value.totalXp)

        // Second counter tap: 1/2 -> 2/2 (completed, miniStreak = 5, still 0 direct XP)
        vm.onRoutineTap(afterFirst)
        advanceUntilIdle()
        val afterSecond = vm.uiState.value.allRoutines.first { it.id == "r-water" }
        assertEquals(2, afterSecond.currentCount)
        assertTrue(afterSecond.isCompletedToday)
        assertEquals(5, afterSecond.miniStreak)
        assertEquals(0L, vm.uiState.value.totalXp)

        // Milestone routine crosses 13 -> 14 days: awards +100 XP & shows banner
        vm.onRoutineTap(milestoneRoutine)
        advanceUntilIdle()
        assertEquals(100L, vm.uiState.value.totalXp)
        assertNotNull(vm.uiState.value.bannerMessage)
        assertTrue(vm.uiState.value.bannerMessage!!.title.contains("14-Day"))

        job.cancel()
    }

    @Test
    fun `completing tasks updates DailyLog, StreakEngine Spark and Blaze, and awards XP without double-farming`() = runTest(testDispatcher) {
        // Pre-log 90m study so tasks alone can trigger Spark (50%) and Blaze (80%, min 3 tasks)
        dailyLogRepo.setLog(DailyLog(date = today, studyMinutesLogged = 90))
        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        // Add 3 Noise tasks (TaskSize.S = +15 XP)
        listOf("Task 1", "Task 2", "Task 3").forEach { title ->
            vm.openQuickAddTask()
            vm.updateQuickAddTitle(title)
            vm.updateQuickAddPriority(TaskPriority.NOISE)
            vm.submitQuickAddTask()
            advanceUntilIdle()
        }
        assertEquals(3, vm.uiState.value.tasksTotalCount)
        assertEquals(StreakState.NONE, vm.uiState.value.hero.streakState)

        // Complete 2 of 3 (66.7% >= 50% + 90m study -> SPARK secured, +15 XP each = 30 XP, streak 2 -> 3)
        val t1 = vm.uiState.value.todayTasks.first { it.title == "Task 1" }
        vm.toggleTaskCompletion(t1)
        advanceUntilIdle()
        assertEquals(15L, vm.uiState.value.totalXp)
        assertEquals(StreakState.NONE, vm.uiState.value.hero.streakState)

        val t2 = vm.uiState.value.todayTasks.first { it.title == "Task 2" }
        vm.toggleTaskCompletion(t2)
        advanceUntilIdle()
        assertEquals(30L, vm.uiState.value.totalXp)
        assertEquals(StreakState.SPARK, vm.uiState.value.hero.streakState)
        assertEquals(FlameMood.SPARK_SECURED, vm.uiState.value.hero.flameMood)
        assertEquals(3, vm.uiState.value.currentStreak)

        // Uncheck & re-check Task 2 -> no duplicate XP farming
        val t2Completed = vm.uiState.value.todayTasks.first { it.title == "Task 2" }
        vm.toggleTaskCompletion(t2Completed)
        advanceUntilIdle()
        val t2Unchecked = vm.uiState.value.todayTasks.first { it.title == "Task 2" }
        vm.toggleTaskCompletion(t2Unchecked)
        advanceUntilIdle()
        assertEquals(30L, vm.uiState.value.totalXp)

        // Complete Task 3 (3/3 = 100% >= 80%, min 3 tasks, 90m study -> BLAZE active, +50% Blaze XP on Task 3 = +23 XP)
        val t3 = vm.uiState.value.todayTasks.first { it.title == "Task 3" }
        vm.toggleTaskCompletion(t3)
        advanceUntilIdle()
        assertEquals(StreakState.BLAZE, vm.uiState.value.hero.streakState)
        assertEquals(FlameMood.BLAZE_ACTIVE, vm.uiState.value.hero.flameMood)
        assertEquals(3, vm.uiState.value.currentStreak) // Not double-incremented on Spark -> Blaze upgrade
        assertEquals(53L, vm.uiState.value.totalXp) // 30 + round(15 * 1.5) = 30 + 23 = 53

        job.cancel()
    }

    @Test
    fun `bidirectional sync updates linked Homework, Exam Stage, and Project Task and unpins cleanly`() = runTest(testDispatcher) {
        val hw = Homework(id = "hw-1", bookId = "b-1", title = "Math sheet", dueDate = today, linkedTodayTaskId = "t-hw")
        val exam = Exam(
            id = "ex-1",
            bookId = "b-1",
            title = "Calculus Midterm",
            examDate = today.plusDays(3),
            chapters = listOf(ExamChapterProgress(chapterIndex = 2, read = false)),
        )
        val project = Project(
            id = "p-1",
            title = "Portfolio",
            colorKey = "mint",
            tasks = listOf(ProjectTask(id = "pt-1", title = "Deploy site", size = TaskSize.M, linkedTodayTaskId = "t-proj")),
        )
        studyRepo.setHomework(listOf(hw))
        studyRepo.setExams(listOf(exam))
        projectRepo.setProjects(listOf(project))

        val hwTask = TodayTask(
            id = "t-hw",
            title = "Math sheet",
            size = TaskSize.S,
            sourceType = TaskSourceType.HOMEWORK,
            sourceId = "hw-1",
            createdDate = today,
        )
        val examTask = TodayTask(
            id = "t-exam",
            title = "Ch 2 Read",
            size = TaskSize.S,
            sourceType = TaskSourceType.EXAM_STAGE,
            sourceId = "ex-1:2",
            examStage = ExamStage.READ,
            createdDate = today,
        )
        val projTask = TodayTask(
            id = "t-proj",
            title = "Deploy site",
            size = TaskSize.M,
            sourceType = TaskSourceType.PROJECT_TASK,
            sourceId = "p-1:pt-1",
            createdDate = today,
        )
        taskRepo.setTasks(listOf(hwTask, examTask, projTask))

        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        // Complete homework task -> syncs Homework.isCompleted = true
        vm.toggleTaskCompletion(hwTask)
        advanceUntilIdle()
        assertTrue(studyRepo.homeworkState.value.single().isCompleted)

        // Complete exam stage task -> syncs Chapter 2 read = true
        vm.toggleTaskCompletion(examTask)
        advanceUntilIdle()
        assertTrue(studyRepo.examsState.value.single().chapters.single().read)

        // Complete final project task -> syncs ProjectTask.isCompleted = true, Project.isCleared = true, awards M(40) + Clear(150)
        vm.toggleTaskCompletion(projTask)
        advanceUntilIdle()
        val updatedProject = projectRepo.projectsState.value.single()
        assertTrue(updatedProject.tasks.single().isCompleted)
        assertTrue(updatedProject.isCleared)
        // Total XP: hw(15) + examStage(20) + projTask(40) + projClear(150) = 225
        assertEquals(225L, vm.uiState.value.totalXp)

        // Unpin homework task -> deletes TodayTask and clears Homework.linkedTodayTaskId
        vm.deleteOrUnpinTask(hwTask)
        advanceUntilIdle()
        assertNull(studyRepo.homeworkState.value.single().linkedTodayTaskId)
        assertEquals(2, vm.uiState.value.tasksTotalCount)

        job.cancel()
    }

    @Test
    fun `resolveFlameMood maps local hours to Morning, Midday, Evening, and Night Critical`() {
        assertEquals(FlameMood.MORNING_CALM, resolveFlameMood(StreakState.NONE, 8))
        assertEquals(FlameMood.MIDDAY_FROWN, resolveFlameMood(StreakState.NONE, 14))
        assertEquals(FlameMood.EVENING_ANNOYED, resolveFlameMood(StreakState.NONE, 19))
        assertEquals(FlameMood.NIGHT_CRITICAL, resolveFlameMood(StreakState.NONE, 22))
        assertEquals(FlameMood.SPARK_SECURED, resolveFlameMood(StreakState.SPARK, 22))
        assertEquals(FlameMood.BLAZE_ACTIVE, resolveFlameMood(StreakState.BLAZE, 22))
    }

    @Test
    fun `TodayTaskSyncDelegate safely ignores failing upstream Flows without crashing`() = runTest(testDispatcher) {
        val failingStudyRepo = object : StudyRepository by studyRepo {
            override fun observeHomework(uid: String): Flow<List<Homework>> =
                kotlinx.coroutines.flow.flow { throw RuntimeException("Simulated offline stream error") }
            override fun observeExams(uid: String): Flow<List<Exam>> =
                kotlinx.coroutines.flow.flow { throw RuntimeException("Simulated offline stream error") }
        }
        val failingProjectRepo = object : ProjectRepository by projectRepo {
            override fun observeProjects(uid: String): Flow<List<Project>> =
                kotlinx.coroutines.flow.flow { throw RuntimeException("Simulated offline stream error") }
        }
        val delegate = TodayTaskSyncDelegate(
            studyRepository = failingStudyRepo,
            projectRepository = failingProjectRepo,
            todayTaskRepository = taskRepo,
        )

        val hwTask = TodayTask(
            id = "t-hw",
            title = "HW",
            sourceType = TaskSourceType.HOMEWORK,
            sourceId = "hw-1",
            createdDate = today,
        )
        val projectTask = TodayTask(
            id = "t-proj",
            title = "Proj",
            sourceType = TaskSourceType.PROJECT_TASK,
            sourceId = "p-1:pt-1",
            createdDate = today,
        )

        // Should complete gracefully without throwing
        delegate.syncCompletion(testUid, hwTask, completed = true)
        delegate.unpinSourceLink(testUid, hwTask)
        val result = delegate.syncCompletion(testUid, projectTask, completed = true)
        assertNull(result.projectClearedTitle)
    }

    @Test
    fun `hero headline shows Ignite Day 1 for zero streak at late night and Streak in Danger only for active streak`() = runTest(testDispatcher) {
        val lateClock = FakeTodayClockProvider(date = today, hour = 22)
        clock = lateClock

        // Zero streak at 22:00 -> inviting Ignite Day 1 (never Streak in Danger)
        profileRepo = FakeTodayUserProfileRepository(
            UserProfile(uid = testUid, displayName = "Alex Spark", xp = 0L, rank = 1, currentStreak = 0, mainFreezes = 0),
        )
        val zeroStreakVm = createViewModel()
        val zeroJob = launch { zeroStreakVm.uiState.collect {} }
        advanceUntilIdle()

        val zeroHero = zeroStreakVm.uiState.value.hero
        assertEquals("Sun · Dec 20", zeroStreakVm.uiState.value.todayDateLabel)
        assertEquals("Ignite Day 1", zeroHero.headline)
        assertTrue(zeroHero.isDayOnePrompt)
        assertFalse(zeroHero.isStreakAtRisk)
        assertEquals(FlameMood.MORNING_CALM, zeroHero.flameMood)
        zeroJob.cancel()

        // Active streak (> 0) at 22:00 without Spark -> Streak in Danger
        profileRepo = FakeTodayUserProfileRepository(
            UserProfile(uid = testUid, displayName = "Alex Spark", xp = 120L, rank = 2, currentStreak = 4, mainFreezes = 1),
        )
        val activeStreakVm = createViewModel()
        val activeJob = launch { activeStreakVm.uiState.collect {} }
        advanceUntilIdle()

        val activeHero = activeStreakVm.uiState.value.hero
        assertEquals("Streak in Danger", activeHero.headline)
        assertFalse(activeHero.isDayOnePrompt)
        assertTrue(activeHero.isStreakAtRisk)
        assertEquals(FlameMood.NIGHT_CRITICAL, activeHero.flameMood)
        activeJob.cancel()
    }

    @Test
    fun `completing Today task pushes updated streak and StreakState to WidgetStateUpdater`() = runTest(testDispatcher) {
        dailyLogRepo.upsertDailyLog(
            testUid,
            DailyLog(date = today, studyMinutesLogged = 35, tasksTotal = 2, tasksCompleted = 0),
        )
        val task = TodayTask(
            id = "task-widget-1",
            title = "Finish Algebra Sheet",
            size = TaskSize.M,
            isCompleted = false,
            sourceType = TaskSourceType.MANUAL,
            createdDate = today,
        )
        val otherTask = TodayTask(
            id = "task-widget-2",
            title = "Read Notes",
            size = TaskSize.S,
            isCompleted = false,
            sourceType = TaskSourceType.MANUAL,
            createdDate = today,
        )
        taskRepo.upsertTask(testUid, task)
        taskRepo.upsertTask(testUid, otherTask)

        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.toggleTaskCompletion(task)
        advanceUntilIdle()

        assertEquals(
            listOf(com.spark.app.widget.RecordedWidgetPush(currentStreak = 3, streakState = StreakState.SPARK)),
            widgetUpdater.pushes,
        )
        job.cancel()
    }

    @Test
    fun `Signal vs Noise maps cleanly to TaskSize L and S and groups legacy M as Signal`() = runTest(testDispatcher) {
        val legacyMedium = TodayTask(
            id = "legacy-m",
            title = "Legacy Medium Task",
            size = TaskSize.M,
            createdDate = today,
        )
        taskRepo.setTasks(listOf(legacyMedium))

        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        // Default priority is SIGNAL -> TaskSize.L
        vm.openQuickAddTask()
        vm.updateQuickAddTitle("Ship core feature")
        vm.submitQuickAddTask()
        advanceUntilIdle()

        // Explicit NOISE -> TaskSize.S
        vm.openQuickAddTask()
        vm.updateQuickAddTitle("Organize desktop")
        vm.updateQuickAddPriority(TaskPriority.NOISE)
        vm.submitQuickAddTask()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(2, state.signalTasks.size)
        assertEquals(1, state.noiseTasks.size)

        val signalTask = state.signalTasks.first { it.title == "Ship core feature" }
        assertEquals(TaskSize.L, signalTask.size)
        assertEquals(TaskPriority.SIGNAL, signalTask.priority)

        val noiseTask = state.noiseTasks.single()
        assertEquals("Organize desktop", noiseTask.title)
        assertEquals(TaskSize.S, noiseTask.size)
        assertEquals(TaskPriority.NOISE, noiseTask.priority)

        // Legacy M is grouped under Signal without losing its TaskSize.M
        assertTrue(state.signalTasks.any { it.id == "legacy-m" && it.size == TaskSize.M })

        job.cancel()
    }

    @Test
    fun `scheduling tasks for Tomorrow and Day After persists future dates without affecting today streak`() = runTest(testDispatcher) {
        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        // Schedule for Tomorrow
        vm.openQuickAddTask()
        vm.updateQuickAddTitle("Prepare presentation")
        vm.updateQuickAddScheduleDay(TaskScheduleDay.TOMORROW)
        vm.submitQuickAddTask()
        advanceUntilIdle()

        assertEquals("Scheduled for Tomorrow", vm.uiState.value.bannerMessage?.title)
        assertEquals(0, vm.uiState.value.tasksTotalCount)

        // Schedule for Day After with time
        vm.openQuickAddTask()
        vm.updateQuickAddTitle("Dentist appointment")
        vm.updateQuickAddScheduleDay(TaskScheduleDay.DAY_AFTER)
        vm.updateQuickAddHasTime(true)
        vm.updateQuickAddTime(hour = 14, minute = 30)
        vm.submitQuickAddTask()
        advanceUntilIdle()

        assertEquals("Scheduled for Day After", vm.uiState.value.bannerMessage?.title)
        assertEquals(0, vm.uiState.value.tasksTotalCount)

        val storedTomorrow = taskRepo.allTasks.first { it.title == "Prepare presentation" }
        assertEquals(today.plusDays(1), storedTomorrow.createdDate)
        assertNull(storedTomorrow.scheduledTime)

        val storedDayAfter = taskRepo.allTasks.first { it.title == "Dentist appointment" }
        assertEquals(today.plusDays(2), storedDayAfter.createdDate)
        assertEquals("14:30", storedDayAfter.scheduledTime)

        job.cancel()
    }

    @Test
    fun `quick-add optional scheduledTime persists HH mm and sorts timed tasks before untimed`() = runTest(testDispatcher) {
        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        // Untimed task
        vm.openQuickAddTask()
        vm.updateQuickAddTitle("Anytime task")
        vm.submitQuickAddTask()
        advanceUntilIdle()

        // Timed task at 08:15
        vm.openQuickAddTask()
        vm.updateQuickAddTitle("Morning standup")
        vm.updateQuickAddHasTime(true)
        vm.updateQuickAddTime(hour = 8, minute = 15)
        vm.submitQuickAddTask()
        advanceUntilIdle()

        val signals = vm.uiState.value.signalTasks
        assertEquals(2, signals.size)
        assertEquals("Morning standup", signals[0].title)
        assertEquals("08:15", signals[0].scheduledTime)
        assertEquals("Anytime task", signals[1].title)
        assertNull(signals[1].scheduledTime)

        job.cancel()
    }

    @Test
    fun `deleting routine from manager or editor keeps subsequent manager, editor, and tile taps responsive`() = runTest(testDispatcher) {
        val routineA = Routine(
            id = "r-1",
            title = "Drink water",
            slot = RoutineSlot.MORNING,
            mode = RoutineMode.CHECK,
            targetCount = 1,
        )
        val routineB = Routine(
            id = "r-2",
            title = "Evening read",
            slot = RoutineSlot.NIGHT,
            mode = RoutineMode.CHECK,
            targetCount = 1,
        )
        routineRepo.setRoutines(listOf(routineA, routineB))

        val vm = createViewModel()
        val job = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        // 1. Open Routine Manager and delete routineA from list view
        vm.openRoutineManager()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showRoutineManagerSheet)
        assertNull(vm.uiState.value.routineEditor)

        vm.deleteRoutine(routineA.id)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showRoutineManagerSheet)
        assertNull(vm.uiState.value.routineEditor)
        assertEquals(listOf("r-2"), vm.uiState.value.allRoutines.map { it.id })

        // 2. Dismiss manager and tap remaining routine tile on TodayScreen
        vm.dismissRoutineManager()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.showRoutineManagerSheet)

        val remaining = vm.uiState.value.allRoutines.single()
        vm.onRoutineTap(remaining)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.allRoutines.single().isCompletedToday)

        // 3. Re-open manager, open editor on remaining routine, and delete from editor
        vm.openRoutineManager()
        vm.startEditRoutine(vm.uiState.value.allRoutines.single())
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showRoutineManagerSheet)
        assertEquals("r-2", vm.uiState.value.routineEditor?.editingRoutineId)

        vm.deleteRoutine("r-2")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showRoutineManagerSheet)
        assertNull(vm.uiState.value.routineEditor)
        assertTrue(vm.uiState.value.allRoutines.isEmpty())

        // 4. Create a fresh routine immediately after deleting all routines
        vm.startNewRoutine()
        vm.updateRoutineEditorTitle("Stretch")
        vm.saveRoutine()
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.allRoutines.size)
        assertEquals("Stretch", vm.uiState.value.allRoutines.single().title)
        assertNull(vm.uiState.value.routineEditor)

        job.cancel()
    }
}

// region Lightweight In-Memory Fakes

private class FakeTodayAuthManager(user: AuthUser?) : AuthManager {
    private val flow = MutableStateFlow(user)
    override val currentUserFlow: Flow<AuthUser?> = flow
    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> =
        Result.failure(UnsupportedOperationException())
    override suspend fun signOut() { flow.value = null }
}

private class FakeTodayUserProfileRepository(initial: UserProfile?) : UserProfileRepository {
    private val state = MutableStateFlow(initial)
    override fun observeProfile(uid: String): Flow<UserProfile?> = state
    override suspend fun getProfile(uid: String): UserProfile? = state.value
    override suspend fun upsertProfile(uid: String, profile: UserProfile) { state.value = profile }
}

private class FakeTodayDailyLogRepository : DailyLogRepository {
    private val logs = MutableStateFlow<Map<LocalDate, DailyLog>>(emptyMap())
    fun setLog(log: DailyLog) { logs.value = logs.value + (log.date to log) }
    override fun observeDailyLog(uid: String, date: LocalDate): Flow<DailyLog?> =
        logs.map { it[date] }
    override fun observeDailyLogs(uid: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<DailyLog>> =
        logs.map { it.values.filter { log -> !log.date.isBefore(fromDate) && !log.date.isAfter(toDate) } }
    override suspend fun upsertDailyLog(uid: String, log: DailyLog) { setLog(log) }
}

private class FakeTodayTaskRepository : TodayTaskRepository {
    private val tasks = MutableStateFlow<List<TodayTask>>(emptyList())
    val allTasks: List<TodayTask> get() = tasks.value
    fun setTasks(items: List<TodayTask>) { tasks.value = items }
    override fun observeTodayTasks(uid: String, date: LocalDate): Flow<List<TodayTask>> =
        tasks.map { list -> list.filter { it.createdDate == date } }
    override suspend fun upsertTask(uid: String, task: TodayTask) {
        val current = tasks.value.toMutableList()
        val idx = current.indexOfFirst { it.id == task.id }
        if (idx >= 0) current[idx] = task else current.add(task)
        tasks.value = current
    }
    override suspend fun deleteTask(uid: String, taskId: String) {
        tasks.value = tasks.value.filterNot { it.id == taskId }
    }
}

private class FakeTodayRoutineRepository : RoutineRepository {
    private val routines = MutableStateFlow<List<Routine>>(emptyList())
    fun setRoutines(items: List<Routine>) { routines.value = items }
    override fun observeRoutines(uid: String): Flow<List<Routine>> = routines
    override suspend fun upsertRoutine(uid: String, routine: Routine) {
        val current = routines.value.toMutableList()
        val idx = current.indexOfFirst { it.id == routine.id }
        if (idx >= 0) current[idx] = routine else current.add(routine)
        routines.value = current
    }
    override suspend fun deleteRoutine(uid: String, routineId: String) {
        routines.value = routines.value.filterNot { it.id == routineId }
    }
}

private class FakeTodayStudyRepository : StudyRepository {
    val homeworkState = MutableStateFlow<List<Homework>>(emptyList())
    val examsState = MutableStateFlow<List<Exam>>(emptyList())
    fun setHomework(items: List<Homework>) { homeworkState.value = items }
    fun setExams(items: List<Exam>) { examsState.value = items }

    override fun observeBooks(uid: String): Flow<List<Book>> = MutableStateFlow(emptyList())
    override suspend fun upsertBook(uid: String, book: Book) = Unit
    override suspend fun deleteBook(uid: String, bookId: String) = Unit

    override fun observeHomework(uid: String): Flow<List<Homework>> = homeworkState
    override suspend fun upsertHomework(uid: String, homework: Homework) {
        val current = homeworkState.value.toMutableList()
        val idx = current.indexOfFirst { it.id == homework.id }
        if (idx >= 0) current[idx] = homework else current.add(homework)
        homeworkState.value = current
    }
    override suspend fun deleteHomework(uid: String, homeworkId: String) {
        homeworkState.value = homeworkState.value.filterNot { it.id == homeworkId }
    }

    override fun observeExams(uid: String): Flow<List<Exam>> = examsState
    override suspend fun upsertExam(uid: String, exam: Exam) {
        val current = examsState.value.toMutableList()
        val idx = current.indexOfFirst { it.id == exam.id }
        if (idx >= 0) current[idx] = exam else current.add(exam)
        examsState.value = current
    }
    override suspend fun deleteExam(uid: String, examId: String) {
        examsState.value = examsState.value.filterNot { it.id == examId }
    }

    override fun observeStudySessions(uid: String, date: LocalDate): Flow<List<StudySession>> =
        MutableStateFlow(emptyList())
    override suspend fun logStudySession(uid: String, session: StudySession) = Unit
}

private class FakeTodayProjectRepository : ProjectRepository {
    val projectsState = MutableStateFlow<List<Project>>(emptyList())
    fun setProjects(items: List<Project>) { projectsState.value = items }

    override fun observeProjects(uid: String): Flow<List<Project>> = projectsState
    override fun observeProject(uid: String, projectId: String): Flow<Project?> =
        projectsState.map { list -> list.firstOrNull { it.id == projectId } }
    override suspend fun upsertProject(uid: String, project: Project) {
        val current = projectsState.value.toMutableList()
        val idx = current.indexOfFirst { it.id == project.id }
        if (idx >= 0) current[idx] = project else current.add(project)
        projectsState.value = current
    }
    override suspend fun deleteProject(uid: String, projectId: String) {
        projectsState.value = projectsState.value.filterNot { it.id == projectId }
    }
}

private class FakeSparkPreferences : SparkPreferences {
    private val haptics = MutableStateFlow(true)
    private val sound = MutableStateFlow(true)
    override val hapticsEnabled: Flow<Boolean> = haptics
    override val soundEnabled: Flow<Boolean> = sound
    override suspend fun setHapticsEnabled(enabled: Boolean) { haptics.value = enabled }
    override suspend fun setSoundEnabled(enabled: Boolean) { sound.value = enabled }
}

private class FakeTodayClockProvider(
    private val date: LocalDate,
    private val hour: Int,
) : ClockProvider {
    private val zone = ZoneId.of("UTC")
    override fun today(): LocalDate = date
    override fun nowEpochMs(): Long =
        LocalDateTime.of(date.year, date.month, date.dayOfMonth, hour, 0).atZone(zone).toInstant().toEpochMilli()
    override fun currentZoneId(): ZoneId = zone
}

// endregion
