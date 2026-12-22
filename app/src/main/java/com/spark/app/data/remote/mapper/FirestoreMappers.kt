package com.spark.app.data.remote.mapper

import com.spark.app.data.remote.dto.AchievementDto
import com.spark.app.data.remote.dto.BookDto
import com.spark.app.data.remote.dto.ChapterDto
import com.spark.app.data.remote.dto.DailyLogDto
import com.spark.app.data.remote.dto.ExamChapterProgressDto
import com.spark.app.data.remote.dto.ExamDto
import com.spark.app.data.remote.dto.HomeworkDto
import com.spark.app.data.remote.dto.ProjectDto
import com.spark.app.data.remote.dto.ProjectTaskDto
import com.spark.app.data.remote.dto.RoutineDto
import com.spark.app.data.remote.dto.StudySessionDto
import com.spark.app.data.remote.dto.TodayTaskDto
import com.spark.app.data.remote.dto.UserProfileDto
import com.spark.app.data.remote.dto.WeeklyQuestCycleDto
import com.spark.app.data.remote.dto.WeeklyQuestDto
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
import java.time.LocalDate

private fun String?.toLocalDateOrNull(): LocalDate? =
    this?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

private fun String?.toLocalDateOrFallback(fallback: LocalDate = LocalDate.ofEpochDay(0)): LocalDate =
    toLocalDateOrNull() ?: fallback

private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T =
    this?.let { raw -> enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } } ?: default

private inline fun <reified T : Enum<T>> String?.toEnumOrNull(): T? =
    this?.let { raw -> enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } }

// --- UserProfile ---

fun UserProfileDto.toDomain(uid: String): UserProfile = UserProfile(
    uid = uid,
    displayName = displayName,
    photoUrl = photoUrl,
    xp = xp,
    rank = rank,
    currentStreak = currentStreak,
    longestStreak = longestStreak,
    mainFreezes = mainFreezes,
    routineFreezes = routineFreezes,
    consecutiveSparkDays = consecutiveSparkDays,
    consecutiveBlazeDays = consecutiveBlazeDays,
    consecutiveRoutineDays = consecutiveRoutineDays,
    xpBoosterExpiresAtEpochMs = xpBoosterExpiresAtEpochMs,
    lastRolloverDate = lastRolloverDate.toLocalDateOrNull(),
)

fun UserProfile.toDto(): UserProfileDto = UserProfileDto(
    displayName = displayName,
    photoUrl = photoUrl,
    xp = xp,
    rank = rank,
    currentStreak = currentStreak,
    longestStreak = longestStreak,
    mainFreezes = mainFreezes,
    routineFreezes = routineFreezes,
    consecutiveSparkDays = consecutiveSparkDays,
    consecutiveBlazeDays = consecutiveBlazeDays,
    consecutiveRoutineDays = consecutiveRoutineDays,
    xpBoosterExpiresAtEpochMs = xpBoosterExpiresAtEpochMs,
    lastRolloverDate = lastRolloverDate?.toString(),
)

// --- DailyLog ---

fun DailyLogDto.toDomain(documentId: String): DailyLog = DailyLog(
    date = date.toLocalDateOrNull() ?: documentId.toLocalDateOrFallback(),
    studyMinutesLogged = studyMinutesLogged,
    tasksTotal = tasksTotal,
    tasksCompleted = tasksCompleted,
    streakState = streakState.toEnumOrDefault(StreakState.NONE),
    blazeBonusAwarded = blazeBonusAwarded,
)

fun DailyLog.toDto(): DailyLogDto = DailyLogDto(
    date = date.toString(),
    studyMinutesLogged = studyMinutesLogged,
    tasksTotal = tasksTotal,
    tasksCompleted = tasksCompleted,
    streakState = streakState.name,
    blazeBonusAwarded = blazeBonusAwarded,
)

// --- TodayTask ---

fun TodayTaskDto.toDomain(id: String): TodayTask = TodayTask(
    id = id,
    title = title,
    size = size.toEnumOrDefault(TaskSize.S),
    isCompleted = isCompleted,
    sourceType = sourceType.toEnumOrDefault(TaskSourceType.MANUAL),
    sourceId = sourceId,
    examStage = examStage.toEnumOrNull<ExamStage>(),
    colorKey = colorKey,
    createdDate = createdDate.toLocalDateOrFallback(),
    scheduledTime = scheduledTime?.takeIf { it.isNotBlank() },
)

fun TodayTask.toDto(): TodayTaskDto = TodayTaskDto(
    title = title,
    size = size.name,
    isCompleted = isCompleted,
    sourceType = sourceType.name,
    sourceId = sourceId,
    examStage = examStage?.name,
    colorKey = colorKey,
    createdDate = createdDate.toString(),
    scheduledTime = scheduledTime?.takeIf { it.isNotBlank() },
)

// --- Routine ---

fun RoutineDto.toDomain(id: String): Routine = Routine(
    id = id,
    title = title,
    slot = slot.toEnumOrDefault(RoutineSlot.MORNING),
    mode = mode.toEnumOrDefault(RoutineMode.CHECK),
    targetCount = targetCount.coerceAtLeast(1),
    currentCount = currentCount.coerceAtLeast(0),
    isCompletedToday = isCompletedToday,
    miniStreak = miniStreak.coerceAtLeast(0),
    lastCompletedDate = lastCompletedDate.toLocalDateOrNull(),
    highestMilestoneAwarded = highestMilestoneAwarded.coerceAtLeast(0),
)

fun Routine.toDto(): RoutineDto = RoutineDto(
    title = title,
    slot = slot.name,
    mode = mode.name,
    targetCount = targetCount,
    currentCount = currentCount,
    isCompletedToday = isCompletedToday,
    miniStreak = miniStreak,
    lastCompletedDate = lastCompletedDate?.toString(),
    highestMilestoneAwarded = highestMilestoneAwarded,
)

// --- Book & Chapter ---

fun ChapterDto.toDomain(): Chapter = Chapter(
    index = index,
    title = title,
)

fun Chapter.toDto(): ChapterDto = ChapterDto(
    index = index,
    title = title,
)

fun BookDto.toDomain(id: String): Book = Book(
    id = id,
    name = name,
    colorKey = colorKey,
    chapters = chapters.map(ChapterDto::toDomain),
)

fun Book.toDto(): BookDto = BookDto(
    name = name,
    colorKey = colorKey,
    chapters = chapters.map(Chapter::toDto),
)

// --- Homework ---

fun HomeworkDto.toDomain(id: String): Homework = Homework(
    id = id,
    bookId = bookId,
    title = title,
    dueDate = dueDate.toLocalDateOrFallback(),
    isCompleted = isCompleted,
    linkedTodayTaskId = linkedTodayTaskId,
)

fun Homework.toDto(): HomeworkDto = HomeworkDto(
    bookId = bookId,
    title = title,
    dueDate = dueDate.toString(),
    isCompleted = isCompleted,
    linkedTodayTaskId = linkedTodayTaskId,
)

// --- Exam & ExamChapterProgress ---

fun ExamChapterProgressDto.toDomain(): ExamChapterProgress = ExamChapterProgress(
    chapterIndex = chapterIndex,
    read = read,
    practice = practice,
    review = review,
)

fun ExamChapterProgress.toDto(): ExamChapterProgressDto = ExamChapterProgressDto(
    chapterIndex = chapterIndex,
    read = read,
    practice = practice,
    review = review,
)

fun ExamDto.toDomain(id: String): Exam = Exam(
    id = id,
    bookId = bookId,
    title = title,
    examDate = examDate.toLocalDateOrFallback(),
    status = status.toEnumOrDefault(ExamStatus.UPCOMING),
    score = score,
    chapters = chapters.map(ExamChapterProgressDto::toDomain),
)

fun Exam.toDto(): ExamDto = ExamDto(
    bookId = bookId,
    title = title,
    examDate = examDate.toString(),
    status = status.name,
    score = score,
    chapters = chapters.map(ExamChapterProgress::toDto),
)

// --- StudySession ---

fun StudySessionDto.toDomain(id: String): StudySession = StudySession(
    id = id,
    date = date.toLocalDateOrFallback(),
    bookId = bookId,
    linkedEntityId = linkedEntityId,
    mode = mode.toEnumOrDefault(StudyTimerMode.POMODORO),
    durationMinutes = durationMinutes.coerceAtLeast(0),
    deepFocusEarned = deepFocusEarned,
    tag = tag.toEnumOrDefault(StudySessionTag.READING),
    note = note,
    xpEarned = xpEarned.coerceAtLeast(0),
)

fun StudySession.toDto(): StudySessionDto = StudySessionDto(
    date = date.toString(),
    bookId = bookId,
    linkedEntityId = linkedEntityId,
    mode = mode.name,
    durationMinutes = durationMinutes,
    deepFocusEarned = deepFocusEarned,
    tag = tag.name,
    note = note,
    xpEarned = xpEarned,
)

// --- Project & ProjectTask ---

fun ProjectTaskDto.toDomain(): ProjectTask = ProjectTask(
    id = id,
    title = title,
    size = size.toEnumOrDefault(TaskSize.S),
    isCompleted = isCompleted,
    linkedTodayTaskId = linkedTodayTaskId,
)

fun ProjectTask.toDto(): ProjectTaskDto = ProjectTaskDto(
    id = id,
    title = title,
    size = size.name,
    isCompleted = isCompleted,
    linkedTodayTaskId = linkedTodayTaskId,
)

fun ProjectDto.toDomain(id: String): Project = Project(
    id = id,
    title = title,
    colorKey = colorKey,
    deadline = deadline.toLocalDateOrNull(),
    isCleared = isCleared,
    tasks = tasks.map(ProjectTaskDto::toDomain),
)

fun Project.toDto(): ProjectDto = ProjectDto(
    title = title,
    colorKey = colorKey,
    deadline = deadline?.toString(),
    isCleared = isCleared,
    tasks = tasks.map(ProjectTask::toDto),
)

// --- WeeklyQuest & WeeklyChestState ---

fun WeeklyQuestDto.toDomain(fallbackWeekStart: LocalDate): WeeklyQuest = WeeklyQuest(
    id = id,
    weekStartDate = weekStartDate.toLocalDateOrFallback(fallbackWeekStart),
    tier = tier.toEnumOrDefault(QuestTier.BRONZE),
    type = type,
    target = target.coerceAtLeast(1),
    progress = progress.coerceAtLeast(0),
    isCompleted = isCompleted,
    isRerolled = isRerolled,
)

fun WeeklyQuest.toDto(): WeeklyQuestDto = WeeklyQuestDto(
    id = id,
    weekStartDate = weekStartDate.toString(),
    tier = tier.name,
    type = type,
    target = target,
    progress = progress,
    isCompleted = isCompleted,
    isRerolled = isRerolled,
)

fun WeeklyQuestCycleDto.toDomain(documentId: String): WeeklyQuestCycle {
    val startDate = weekStartDate.toLocalDateOrNull() ?: documentId.toLocalDateOrFallback()
    return WeeklyQuestCycle(
        weekStartDate = startDate,
        quests = quests.map { it.toDomain(startDate) },
        chestState = WeeklyChestState(
            weekStartDate = startDate,
            isUnlocked = isChestUnlocked,
            isClaimed = isChestClaimed,
            rerollUsed = rerollUsed,
        ),
    )
}

fun WeeklyQuestCycle.toDto(): WeeklyQuestCycleDto = WeeklyQuestCycleDto(
    weekStartDate = weekStartDate.toString(),
    isChestUnlocked = chestState.isUnlocked,
    isChestClaimed = chestState.isClaimed,
    rerollUsed = chestState.rerollUsed,
    quests = quests.map(WeeklyQuest::toDto),
)

// --- Achievement ---

fun AchievementDto.toDomain(id: String): Achievement = Achievement(
    id = id,
    category = category.toEnumOrDefault(AchievementCategory.STUDY_HOURS),
    currentLevel = currentLevel.coerceIn(0, Achievement.MAX_LEVEL),
    currentProgress = currentProgress.coerceAtLeast(0L),
)

fun Achievement.toDto(): AchievementDto = AchievementDto(
    category = category.name,
    currentLevel = currentLevel.coerceIn(0, Achievement.MAX_LEVEL),
    currentProgress = currentProgress.coerceAtLeast(0L),
)
