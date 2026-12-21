package com.spark.app.domain.engine

import com.spark.app.core.celebration.CelebrationEvent
import com.spark.app.core.celebration.DefaultCelebrationDispatcher
import com.spark.app.core.feedback.NoOpFeedbackController
import com.spark.app.domain.model.Achievement
import com.spark.app.domain.model.AchievementCategory
import com.spark.app.domain.model.Book
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.ExamChapterProgress
import com.spark.app.domain.model.ExamStatus
import com.spark.app.domain.model.Homework
import com.spark.app.domain.model.Project
import com.spark.app.domain.model.QuestTier
import com.spark.app.domain.model.StudySession
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.model.WeeklyChestState
import com.spark.app.domain.model.WeeklyQuest
import com.spark.app.domain.model.WeeklyQuestCycle
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.GamificationRepository
import com.spark.app.domain.repository.ProjectRepository
import com.spark.app.domain.repository.StudyRepository
import com.spark.app.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class GamificationProgressTrackerTest {

    private val uid = "uid-tracker-test"
    private val today = LocalDate.of(2026, 12, 20)
    private val monday = LocalDate.of(2026, 12, 14)
    private val nowMs = 1_766_200_000_000L

    private lateinit var gamificationRepo: InMemoryGamificationRepository
    private lateinit var profileRepo: InMemoryUserProfileRepository
    private lateinit var dailyLogRepo: InMemoryDailyLogRepository
    private lateinit var studyRepo: InMemoryStudyRepository
    private lateinit var projectRepo: InMemoryProjectRepository
    private lateinit var celebrationDispatcher: DefaultCelebrationDispatcher
    private lateinit var tracker: DefaultGamificationProgressTracker

    @Before
    fun setUp() {
        gamificationRepo = InMemoryGamificationRepository()
        profileRepo = InMemoryUserProfileRepository(
            UserProfile(uid = uid, displayName = "Alex Spark", xp = 0L, rank = 1),
        )
        dailyLogRepo = InMemoryDailyLogRepository()
        studyRepo = InMemoryStudyRepository()
        projectRepo = InMemoryProjectRepository()
        celebrationDispatcher = DefaultCelebrationDispatcher(NoOpFeedbackController)
        tracker = DefaultGamificationProgressTracker(
            gamificationRepository = gamificationRepo,
            userProfileRepository = profileRepo,
            dailyLogRepository = dailyLogRepo,
            studyRepository = studyRepo,
            projectRepository = projectRepo,
            weeklyQuestEngine = WeeklyQuestEngine(),
            achievementEngine = AchievementEngine(),
            xpRankEngine = XpRankEngine(),
            celebrationDispatcher = celebrationDispatcher,
        )
    }

    @Test
    fun `deduplicates canonical task keys across Today and Projects so linked tasks never double-count`() = runTest {
        gamificationRepo.setCycle(
            WeeklyQuestCycle(
                weekStartDate = monday,
                quests = listOf(
                    WeeklyQuest(
                        id = "${monday}_bronze",
                        weekStartDate = monday,
                        tier = QuestTier.BRONZE,
                        type = "BRONZE_TASKS_5",
                        target = 5,
                    ),
                    WeeklyQuest(
                        id = "${monday}_silver",
                        weekStartDate = monday,
                        tier = QuestTier.SILVER,
                        type = "SILVER_TASKS_15",
                        target = 15,
                    ),
                    WeeklyQuest(
                        id = "${monday}_gold",
                        weekStartDate = monday,
                        tier = QuestTier.GOLD,
                        type = "GOLD_TASKS_25",
                        target = 25,
                    ),
                ),
                chestState = WeeklyChestState(weekStartDate = monday),
            ),
        )

        val sharedKey = "project_task:p1:t1"
        val profile = profileRepo.currentProfile()

        // First completion from Today
        tracker.recordProgress(
            GamificationAction(
                uid = uid,
                today = today,
                nowEpochMs = nowMs,
                profileBeforeAction = profile,
                profileAfterPrimaryAction = profile,
                isBlazeActive = false,
                completedTaskKey = sharedKey,
                isTodayTaskCompletion = true,
            ),
        )

        // Duplicate completion with the exact same canonical key from Projects (e.g., uncheck/re-check)
        tracker.recordProgress(
            GamificationAction(
                uid = uid,
                today = today,
                nowEpochMs = nowMs,
                profileBeforeAction = profile,
                profileAfterPrimaryAction = profile,
                isBlazeActive = false,
                completedTaskKey = sharedKey,
                isTodayTaskCompletion = false,
            ),
        )

        val cycle = gamificationRepo.cycleFor(monday)!!
        assertEquals(1, cycle.quests.first { it.type == "BRONZE_TASKS_5" }.progress)
        assertEquals(1, cycle.quests.first { it.type == "SILVER_TASKS_15" }.progress)
        assertEquals(1, cycle.quests.first { it.type == "GOLD_TASKS_25" }.progress)

        val tasksAchievement = gamificationRepo.achievementFor(AchievementCategory.TASKS_COMPLETED)!!
        assertEquals(1L, tasksAchievement.currentProgress)
    }

    @Test
    fun `simultaneous Project Clear, Gold Quest completion, Achievement Level-Up, and Rank-Up queues all celebrations in order`() =
        runTest {
            // Start user at 300 XP (Rank 1 -> Rank 2 is 500 XP)
            val beforeProfile = UserProfile(uid = uid, displayName = "Alex Spark", xp = 300L, rank = 1)
            // Primary action adds +150 XP clear bonus -> 450 XP (still Rank 1)
            val afterPrimaryProfile = beforeProfile.copy(xp = 450L, rank = 1)
            profileRepo.setProfile(afterPrimaryProfile)
            projectRepo.upsertProject(
                uid,
                Project(id = "p1", title = "Capstone App", colorKey = "PURPLE", isCleared = true),
            )
            gamificationRepo.setCycle(
                WeeklyQuestCycle(
                    weekStartDate = monday,
                    quests = listOf(
                        WeeklyQuest("${monday}_bronze", monday, QuestTier.BRONZE, "BRONZE_TASKS_5", 5, 5, true),
                        WeeklyQuest("${monday}_silver", monday, QuestTier.SILVER, "SILVER_TASKS_15", 15, 15, true),
                        WeeklyQuest("${monday}_gold", monday, QuestTier.GOLD, "GOLD_PROJECT_CLEAR_1", 1, 0, false),
                    ),
                    chestState = WeeklyChestState(weekStartDate = monday),
                ),
            )

            // Tracker adds Gold Quest (+175 XP) + PROJECTS_CLEARED L1 (+50 XP) -> 675 XP -> Rank 2!
            val finalProfile = tracker.recordProgress(
                GamificationAction(
                    uid = uid,
                    today = today,
                    nowEpochMs = nowMs,
                    profileBeforeAction = beforeProfile,
                    profileAfterPrimaryAction = afterPrimaryProfile,
                    isBlazeActive = false,
                    primaryXpAdded = 150L,
                    projectClearedTitle = "Capstone App",
                ),
            )

            assertEquals(675L, finalProfile.xp)
            assertEquals(2, finalProfile.rank)
            assertEquals(675L, profileRepo.currentProfile().xp)
            assertTrue(gamificationRepo.cycleFor(monday)!!.chestState.isUnlocked)

            val clearedAchievement = gamificationRepo.achievementFor(AchievementCategory.PROJECTS_CLEARED)!!
            assertEquals(1, clearedAchievement.currentLevel)

            // Queue order: ProjectClear -> AchievementLevelUp -> RankUp (all 3 preserved!)
            assertEquals(3, celebrationDispatcher.state.value.totalQueued)
            assertTrue(celebrationDispatcher.state.value.activeEvent is CelebrationEvent.ProjectClear)

            celebrationDispatcher.dismissCurrent()
            val second = celebrationDispatcher.state.value.activeEvent
            assertTrue(second is CelebrationEvent.AchievementLevelUp)
            assertEquals(AchievementCategory.PROJECTS_CLEARED, (second as CelebrationEvent.AchievementLevelUp).category)
            assertEquals(1, second.newLevel)

            celebrationDispatcher.dismissCurrent()
            val third = celebrationDispatcher.state.value.activeEvent
            assertTrue(third is CelebrationEvent.RankUp)
            assertEquals(1, (third as CelebrationEvent.RankUp).previousRank)
            assertEquals(2, third.newRank)
        }

    @Test
    fun `accumulates study hours across multiple sessions and evaluates exam mastery and high grades accurately`() =
        runTest {
            val baseProfile = profileRepo.currentProfile()

            // Two 60-minute sessions across two days = 2 hours -> unlocks STUDY_HOURS Level 1
            dailyLogRepo.upsertDailyLog(uid, DailyLog(date = today.minusDays(1), studyMinutesLogged = 60))
            dailyLogRepo.upsertDailyLog(uid, DailyLog(date = today, studyMinutesLogged = 60))

            tracker.recordProgress(
                GamificationAction(
                    uid = uid,
                    today = today,
                    nowEpochMs = nowMs,
                    profileBeforeAction = baseProfile,
                    profileAfterPrimaryAction = baseProfile,
                    isBlazeActive = false,
                    studyMinutesLoggedDelta = 60,
                ),
            )

            val studyAchievement = gamificationRepo.achievementFor(AchievementCategory.STUDY_HOURS)!!
            assertEquals(2L, studyAchievement.currentProgress)
            assertEquals(1, studyAchievement.currentLevel)

            // Exam with 3 completed stages + archived score 19/20 -> unlocks EXAM_MASTERY L1 and HIGH_GRADES L1
            studyRepo.upsertExam(
                uid,
                Exam(
                    id = "e1",
                    bookId = "b1",
                    title = "Calculus Final",
                    examDate = today.minusDays(1),
                    status = ExamStatus.ARCHIVED,
                    score = 19,
                    chapters = listOf(
                        ExamChapterProgress(chapterIndex = 1, read = true, practice = true, review = true),
                    ),
                ),
            )

            val current = profileRepo.currentProfile()
            tracker.recordProgress(
                GamificationAction(
                    uid = uid,
                    today = today,
                    nowEpochMs = nowMs,
                    profileBeforeAction = current,
                    profileAfterPrimaryAction = current,
                    isBlazeActive = false,
                    completedExamStageKey = "exam_stage:e1:1:REVIEW",
                    loggedHighGradeExamId = "e1",
                ),
            )

            assertEquals(1, gamificationRepo.achievementFor(AchievementCategory.EXAM_MASTERY)!!.currentLevel)
            assertEquals(1, gamificationRepo.achievementFor(AchievementCategory.HIGH_GRADES)!!.currentLevel)
        }

    private class InMemoryGamificationRepository : GamificationRepository {
        private val cycles = MutableStateFlow<Map<LocalDate, WeeklyQuestCycle>>(emptyMap())
        private val achievements = MutableStateFlow<Map<AchievementCategory, Achievement>>(emptyMap())

        fun setCycle(cycle: WeeklyQuestCycle) {
            cycles.value = cycles.value + (cycle.weekStartDate to cycle)
        }

        fun cycleFor(weekStart: LocalDate): WeeklyQuestCycle? = cycles.value[weekStart]
        fun achievementFor(category: AchievementCategory): Achievement? = achievements.value[category]

        override fun observeWeeklyQuestCycle(uid: String, weekStartDate: LocalDate): Flow<WeeklyQuestCycle?> =
            cycles.map { it[weekStartDate] }

        override suspend fun upsertWeeklyQuestCycle(uid: String, cycle: WeeklyQuestCycle) {
            cycles.value = cycles.value + (cycle.weekStartDate to cycle)
        }

        override fun observeAchievements(uid: String): Flow<List<Achievement>> =
            achievements.map { it.values.toList() }

        override suspend fun upsertAchievement(uid: String, achievement: Achievement) {
            achievements.value = achievements.value + (achievement.category to achievement)
        }
    }

    private class InMemoryUserProfileRepository(initial: UserProfile) : UserProfileRepository {
        private val flow = MutableStateFlow<UserProfile?>(initial)
        fun currentProfile(): UserProfile = flow.value!!
        fun setProfile(profile: UserProfile) {
            flow.value = profile
        }

        override fun observeProfile(uid: String): Flow<UserProfile?> = flow
        override suspend fun getProfile(uid: String): UserProfile? = flow.value
        override suspend fun upsertProfile(uid: String, profile: UserProfile) {
            flow.value = profile
        }
    }

    private class InMemoryDailyLogRepository : DailyLogRepository {
        private val logs = MutableStateFlow<Map<LocalDate, DailyLog>>(emptyMap())
        override fun observeDailyLog(uid: String, date: LocalDate): Flow<DailyLog?> = logs.map { it[date] }
        override fun observeDailyLogs(uid: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<DailyLog>> =
            logs.map { map -> map.values.filter { !it.date.isBefore(fromDate) && !it.date.isAfter(toDate) } }

        override suspend fun upsertDailyLog(uid: String, log: DailyLog) {
            logs.value = logs.value + (log.date to log)
        }
    }

    private class InMemoryStudyRepository : StudyRepository {
        private val books = MutableStateFlow<List<Book>>(emptyList())
        private val homework = MutableStateFlow<List<Homework>>(emptyList())
        private val exams = MutableStateFlow<List<Exam>>(emptyList())
        private val sessions = MutableStateFlow<List<StudySession>>(emptyList())

        override fun observeBooks(uid: String): Flow<List<Book>> = books
        override suspend fun upsertBook(uid: String, book: Book) {
            books.value = books.value.filterNot { it.id == book.id } + book
        }

        override suspend fun deleteBook(uid: String, bookId: String) {
            books.value = books.value.filterNot { it.id == bookId }
        }

        override fun observeHomework(uid: String): Flow<List<Homework>> = homework
        override suspend fun upsertHomework(uid: String, homework: Homework) {
            this.homework.value = this.homework.value.filterNot { it.id == homework.id } + homework
        }

        override suspend fun deleteHomework(uid: String, homeworkId: String) {
            homework.value = homework.value.filterNot { it.id == homeworkId }
        }

        override fun observeExams(uid: String): Flow<List<Exam>> = exams
        override suspend fun upsertExam(uid: String, exam: Exam) {
            exams.value = exams.value.filterNot { it.id == exam.id } + exam
        }

        override suspend fun deleteExam(uid: String, examId: String) {
            exams.value = exams.value.filterNot { it.id == examId }
        }

        override fun observeStudySessions(uid: String, date: LocalDate): Flow<List<StudySession>> =
            sessions.map { list -> list.filter { it.date == date } }

        override suspend fun logStudySession(uid: String, session: StudySession) {
            sessions.value = sessions.value + session
        }
    }

    private class InMemoryProjectRepository : ProjectRepository {
        private val projects = MutableStateFlow<List<Project>>(emptyList())
        override fun observeProjects(uid: String): Flow<List<Project>> = projects
        override fun observeProject(uid: String, projectId: String): Flow<Project?> =
            projects.map { list -> list.firstOrNull { it.id == projectId } }

        override suspend fun upsertProject(uid: String, project: Project) {
            projects.value = projects.value.filterNot { it.id == project.id } + project
        }

        override suspend fun deleteProject(uid: String, projectId: String) {
            projects.value = projects.value.filterNot { it.id == projectId }
        }
    }
}
