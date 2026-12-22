package com.spark.app.data.remote.mapper

import com.spark.app.data.remote.dto.AchievementDto
import com.spark.app.data.remote.dto.DailyLogDto
import com.spark.app.data.remote.dto.TodayTaskDto
import com.spark.app.domain.model.Achievement
import com.spark.app.domain.model.AchievementCategory
import com.spark.app.domain.model.Book
import com.spark.app.domain.model.Chapter
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.ExamChapterProgress
import com.spark.app.domain.model.ExamStage
import com.spark.app.domain.model.ExamStatus
import com.spark.app.domain.model.Homework
import com.spark.app.domain.model.Project
import com.spark.app.domain.model.ProjectTask
import com.spark.app.domain.model.QuestTier
import com.spark.app.domain.model.Routine
import com.spark.app.domain.model.RoutineMode
import com.spark.app.domain.model.RoutineSlot
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.StudySession
import com.spark.app.domain.model.StudySessionTag
import com.spark.app.domain.model.StudyTimerMode
import com.spark.app.domain.model.TaskSize
import com.spark.app.domain.model.TaskSourceType
import com.spark.app.domain.model.TodayTask
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.model.WeeklyChestState
import com.spark.app.domain.model.WeeklyQuest
import com.spark.app.domain.model.WeeklyQuestCycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class FirestoreMappersTest {

    @Test
    fun `UserProfile round-trips through DTO accurately`() {
        val original = UserProfile(
            uid = "user-123",
            displayName = "Aria",
            photoUrl = "https://example.com/aria.png",
            xp = 4250L,
            rank = 4,
            currentStreak = 12,
            longestStreak = 21,
            mainFreezes = 2,
            routineFreezes = 3,
            consecutiveSparkDays = 5,
            consecutiveBlazeDays = 3,
            consecutiveRoutineDays = 6,
            xpBoosterExpiresAtEpochMs = 1_760_000_000_000L,
            lastRolloverDate = LocalDate.of(2026, 12, 20),
        )

        val roundTripped = original.toDto().toDomain(uid = original.uid)
        assertEquals(original, roundTripped)
    }

    @Test
    fun `DailyLog round-trips and falls back to documentId date when field is blank`() {
        val original = DailyLog(
            date = LocalDate.of(2026, 12, 19),
            studyMinutesLogged = 95,
            tasksTotal = 5,
            tasksCompleted = 4,
            streakState = StreakState.BLAZE,
            blazeBonusAwarded = true,
        )
        assertEquals(original, original.toDto().toDomain(documentId = "2026-12-19"))

        val fallback = DailyLogDto(date = "", streakState = "UNKNOWN_STATE")
            .toDomain(documentId = "2026-12-18")
        assertEquals(LocalDate.of(2026, 12, 18), fallback.date)
        assertEquals(StreakState.NONE, fallback.streakState)
    }

    @Test
    fun `TodayTask round-trips including examStage, scheduledTime, and unknown enum fallbacks`() {
        val original = TodayTask(
            id = "task-1",
            title = "Practice Chapter 3",
            size = TaskSize.M,
            isCompleted = true,
            sourceType = TaskSourceType.EXAM_STAGE,
            sourceId = "exam-7:3",
            examStage = ExamStage.PRACTICE,
            colorKey = "indigo",
            createdDate = LocalDate.of(2026, 12, 20),
            scheduledTime = "14:30",
        )
        assertEquals(original, original.toDto().toDomain(id = original.id))

        val defensive = TodayTaskDto(
            title = "Fallback task",
            size = "INVALID",
            sourceType = "INVALID",
            examStage = "INVALID",
            createdDate = "2026-12-20",
            scheduledTime = "   ",
        ).toDomain(id = "task-2")
        assertEquals(TaskSize.S, defensive.size)
        assertEquals(TaskSourceType.MANUAL, defensive.sourceType)
        assertNull(defensive.examStage)
        assertNull(defensive.scheduledTime)
    }

    @Test
    fun `Routine round-trips through DTO accurately`() {
        val original = Routine(
            id = "routine-1",
            title = "Drink Water",
            slot = RoutineSlot.DAY,
            mode = RoutineMode.COUNTER,
            targetCount = 8,
            currentCount = 5,
            isCompletedToday = false,
            miniStreak = 14,
            lastCompletedDate = LocalDate.of(2026, 12, 19),
            highestMilestoneAwarded = 14,
        )
        assertEquals(original, original.toDto().toDomain(id = original.id))
    }

    @Test
    fun `Study entities Book, Homework, Exam, and StudySession round-trip accurately`() {
        val book = Book(
            id = "book-1",
            name = "Calculus II",
            colorKey = "violet",
            chapters = listOf(Chapter(1, "Chapter 1"), Chapter(2, "Integration")),
        )
        assertEquals(book, book.toDto().toDomain(id = book.id))

        val homework = Homework(
            id = "hw-1",
            bookId = "book-1",
            title = "Problem Set 4",
            dueDate = LocalDate.of(2026, 12, 22),
            isCompleted = false,
            linkedTodayTaskId = "task-9",
        )
        assertEquals(homework, homework.toDto().toDomain(id = homework.id))

        val exam = Exam(
            id = "exam-1",
            bookId = "book-1",
            title = "Midterm",
            examDate = LocalDate.of(2026, 12, 28),
            status = ExamStatus.AWAITING_SCORE,
            score = 19,
            chapters = listOf(
                ExamChapterProgress(chapterIndex = 1, read = true, practice = true, review = false),
            ),
        )
        assertEquals(exam, exam.toDto().toDomain(id = exam.id))

        val session = StudySession(
            id = "session-1",
            date = LocalDate.of(2026, 12, 20),
            bookId = "book-1",
            linkedEntityId = "exam-1",
            mode = StudyTimerMode.STOPWATCH,
            durationMinutes = 45,
            deepFocusEarned = true,
            tag = StudySessionTag.PRACTICE,
            note = "Finished mock problems",
            xpEarned = 112,
        )
        assertEquals(session, session.toDto().toDomain(id = session.id))
    }

    @Test
    fun `Project and embedded ProjectTasks round-trip accurately`() {
        val project = Project(
            id = "proj-1",
            title = "Spark Android",
            colorKey = "lavender",
            deadline = LocalDate.of(2027, 1, 15),
            isCleared = false,
            tasks = listOf(
                ProjectTask(
                    id = "pt-1",
                    title = "Build repositories",
                    size = TaskSize.L,
                    isCompleted = true,
                    linkedTodayTaskId = "today-4",
                ),
            ),
        )
        assertEquals(project, project.toDto().toDomain(id = project.id))
    }

    @Test
    fun `WeeklyQuestCycle and Achievement round-trip and clamp levels to 0 to 8`() {
        val weekStart = LocalDate.of(2026, 12, 14)
        val cycle = WeeklyQuestCycle(
            weekStartDate = weekStart,
            quests = listOf(
                WeeklyQuest(
                    id = "q-bronze",
                    weekStartDate = weekStart,
                    tier = QuestTier.BRONZE,
                    type = "STUDY_MINUTES",
                    target = 120,
                    progress = 90,
                    isCompleted = false,
                    isRerolled = false,
                ),
                WeeklyQuest(
                    id = "q-gold",
                    weekStartDate = weekStart,
                    tier = QuestTier.GOLD,
                    type = "BLAZE_DAYS",
                    target = 3,
                    progress = 3,
                    isCompleted = true,
                    isRerolled = true,
                ),
            ),
            chestState = WeeklyChestState(
                weekStartDate = weekStart,
                isUnlocked = false,
                isClaimed = false,
                rerollUsed = true,
            ),
        )
        assertEquals(cycle, cycle.toDto().toDomain(documentId = weekStart.toString()))

        val achievement = Achievement(
            id = "ach-study",
            category = AchievementCategory.STUDY_HOURS,
            currentLevel = 5,
            currentProgress = 640L,
        )
        assertEquals(achievement, achievement.toDto().toDomain(id = achievement.id))

        val clamped = AchievementDto(
            category = "BLAZE_DAYS",
            currentLevel = 99,
            currentProgress = -5L,
        ).toDomain(id = "ach-blaze")
        assertEquals(Achievement.MAX_LEVEL, clamped.currentLevel)
        assertEquals(0L, clamped.currentProgress)
    }
}
