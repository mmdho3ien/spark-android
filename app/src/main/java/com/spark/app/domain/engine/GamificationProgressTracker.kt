package com.spark.app.domain.engine

import com.spark.app.core.celebration.CelebrationDispatcher
import com.spark.app.core.celebration.CelebrationEvent
import com.spark.app.domain.model.Achievement
import com.spark.app.domain.model.AchievementCategory
import com.spark.app.domain.model.ExamStatus
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.GamificationRepository
import com.spark.app.domain.repository.ProjectRepository
import com.spark.app.domain.repository.StudyRepository
import com.spark.app.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Structured cross-feature event reported after a primary user action in Today, Study,
 * Focus Timer, or Projects so Weekly Quests, 8-tier Achievements, and Celebrations
 * stay synchronized and strictly idempotent.
 */
data class GamificationAction(
    val uid: String,
    val today: LocalDate,
    val nowEpochMs: Long,
    val profileBeforeAction: UserProfile,
    val profileAfterPrimaryAction: UserProfile,
    val isBlazeActive: Boolean,
    val primaryXpAdded: Long = 0L,
    val completedTaskKey: String? = null,
    val isTodayTaskCompletion: Boolean = false,
    val completedExamStageKey: String? = null,
    val loggedHighGradeExamId: String? = null,
    val studyMinutesLoggedDelta: Int = 0,
    val projectClearedTitle: String? = null,
    val projectClearedBonusXp: Int = XpRankEngine.PROJECT_CLEAR_XP,
    val sparkQualifiedToday: Boolean = false,
    val blazeQualifiedToday: Boolean = false,
    val allRoutinesCompletedToday: Boolean = false,
)

/**
 * Evaluates Weekly Quest progress, 8-tier Achievement progression, bonus XP payouts,
 * and queued [CelebrationEvent]s across all Spark feature ViewModels.
 */
interface GamificationProgressTracker {
    suspend fun recordProgress(action: GamificationAction): UserProfile
    fun clearSessionDeduplication()
}

/**
 * No-op tracker for isolated unit tests that assert base feature XP without quest/achievement payouts.
 */
object NoOpGamificationProgressTracker : GamificationProgressTracker {
    override suspend fun recordProgress(action: GamificationAction): UserProfile =
        action.profileAfterPrimaryAction

    override fun clearSessionDeduplication() = Unit
}

@Singleton
class DefaultGamificationProgressTracker @Inject constructor(
    private val gamificationRepository: GamificationRepository,
    private val userProfileRepository: UserProfileRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val studyRepository: StudyRepository,
    private val projectRepository: ProjectRepository,
    private val weeklyQuestEngine: WeeklyQuestEngine,
    private val achievementEngine: AchievementEngine,
    private val xpRankEngine: XpRankEngine,
    private val celebrationDispatcher: CelebrationDispatcher,
) : GamificationProgressTracker {

    private val claimedActionKeys: MutableSet<String> =
        Collections.synchronizedSet(mutableSetOf())

    override fun clearSessionDeduplication() {
        claimedActionKeys.clear()
    }

    override suspend fun recordProgress(action: GamificationAction): UserProfile {
        val uid = action.uid
        val celebrations = mutableListOf<CelebrationEvent>()
        var workingProfile = action.profileAfterPrimaryAction
        var extraXpAwarded = false

        val initialRank = xpRankEngine.getRankInfo(action.profileBeforeAction.xp)
            .rank
            .coerceAtLeast(action.profileBeforeAction.rank)

        // 1. Project Clear celebration takes first slot in queue
        if (action.projectClearedTitle != null) {
            celebrations += CelebrationEvent.ProjectClear(
                projectTitle = action.projectClearedTitle,
                bonusXp = action.projectClearedBonusXp,
                totalXpEarned = action.primaryXpAdded.coerceAtLeast(action.projectClearedBonusXp.toLong()),
            )
        }

        // 2. Determine deduplicated action deltas
        val isNewTaskCompletion = action.completedTaskKey != null &&
            claimedActionKeys.add("$uid:task:${action.completedTaskKey}")
        val isNewTodayTaskCompletion = isNewTaskCompletion && action.isTodayTaskCompletion
        val isNewExamStageCompletion = action.completedExamStageKey != null &&
            claimedActionKeys.add("$uid:exam_stage:${action.completedExamStageKey}")
        val isNewHighGrade = action.loggedHighGradeExamId != null &&
            claimedActionKeys.add("$uid:high_grade:${action.loggedHighGradeExamId}")
        val isNewSparkDay = action.sparkQualifiedToday &&
            claimedActionKeys.add("$uid:spark:${action.today}")
        val isNewBlazeDay = action.blazeQualifiedToday &&
            claimedActionKeys.add("$uid:blaze:${action.today}")
        val isNewRoutineConsistencyDay = action.allRoutinesCompletedToday &&
            claimedActionKeys.add("$uid:routines_full:${action.today}")
        val studyMinutesDelta = action.studyMinutesLoggedDelta.coerceAtLeast(0)
        val projectClearedNow = action.projectClearedTitle != null

        // 3. Evaluate Weekly Quests
        val questDeltas = buildList {
            if (isNewTodayTaskCompletion) {
                add("BRONZE_TASKS_5" to 1)
            }
            if (isNewTaskCompletion) {
                add("SILVER_TASKS_15" to 1)
                add("GOLD_TASKS_25" to 1)
            }
            if (studyMinutesDelta > 0) {
                add("BRONZE_STUDY_60M" to studyMinutesDelta)
                add("SILVER_STUDY_180M" to studyMinutesDelta)
                add("GOLD_STUDY_360M" to studyMinutesDelta)
            }
            if (isNewExamStageCompletion) {
                add("BRONZE_EXAM_STAGES_2" to 1)
                add("SILVER_EXAM_STAGES_6" to 1)
            }
            if (isNewRoutineConsistencyDay) {
                add("BRONZE_ROUTINES_2D" to 1)
            }
            if (isNewSparkDay) {
                add("SILVER_SPARK_DAYS_3" to 1)
            }
            if (isNewBlazeDay) {
                add("GOLD_BLAZE_DAYS_3" to 1)
            }
            if (projectClearedNow) {
                add("GOLD_PROJECT_CLEAR_1" to 1)
            }
        }

        if (questDeltas.isNotEmpty()) {
            val monday = weeklyQuestEngine.weekStartFor(action.today)
            val existingCycle = runCatching {
                gamificationRepository.observeWeeklyQuestCycle(uid, monday).first()
            }.getOrNull()

            var cycle = existingCycle ?: weeklyQuestEngine.drawWeeklyCycle(weekStartDate = monday)
            var cycleDirty = existingCycle == null

            questDeltas.forEach { (questType, delta) ->
                val result = weeklyQuestEngine.recordProgress(
                    cycle = cycle,
                    questType = questType,
                    delta = delta,
                )
                if (result.updatedCycle != cycle) {
                    cycle = result.updatedCycle
                    cycleDirty = true
                }
                result.newlyCompletedQuests.forEach { completedQuest ->
                    val questBaseXp = xpRankEngine.weeklyQuestBaseXp(completedQuest.tier)
                    val xpCalc = xpRankEngine.calculateXp(
                        baseXp = questBaseXp,
                        profile = workingProfile,
                        isBlazeActive = action.isBlazeActive,
                        nowEpochMs = action.nowEpochMs,
                    )
                    val award = xpRankEngine.applyXp(workingProfile, xpCalc.totalXp.toLong())
                    workingProfile = award.updatedProfile
                    if (award.xpAdded > 0L) {
                        extraXpAwarded = true
                    }
                }
            }

            if (cycleDirty) {
                gamificationRepository.upsertWeeklyQuestCycle(uid, cycle)
            }
        }

        // 4. Evaluate 8-Tier Achievements
        val achievementTargets = resolveAchievementTargets(
            action = action,
            workingProfile = workingProfile,
            isNewTaskCompletion = isNewTaskCompletion,
            isNewExamStageCompletion = isNewExamStageCompletion,
            isNewHighGrade = isNewHighGrade,
            studyMinutesDelta = studyMinutesDelta,
            projectClearedNow = projectClearedNow,
            isNewBlazeDay = isNewBlazeDay,
            isNewRoutineConsistencyDay = isNewRoutineConsistencyDay,
        )

        if (achievementTargets.isNotEmpty()) {
            val storedAchievements = runCatching {
                gamificationRepository.observeAchievements(uid).first()
            }.getOrDefault(emptyList())
            val achievementsByCategory = achievementEngine.initialAchievements()
                .associateBy { it.category }
                .toMutableMap()
            storedAchievements.forEach { stored ->
                achievementsByCategory[stored.category] = stored
            }

            achievementTargets.forEach { (category, targetComputation) ->
                val current = achievementsByCategory.getValue(category)
                val nextProgress = targetComputation(current)
                val evaluation = achievementEngine.evaluateProgress(
                    achievement = current,
                    newProgress = nextProgress,
                )

                if (evaluation.updatedAchievement != current) {
                    gamificationRepository.upsertAchievement(uid, evaluation.updatedAchievement)
                }

                val levelUp = evaluation.levelUpEvent
                if (levelUp != null && evaluation.xpAwarded > 0) {
                    val xpCalc = xpRankEngine.calculateXp(
                        baseXp = evaluation.xpAwarded,
                        profile = workingProfile,
                        isBlazeActive = action.isBlazeActive,
                        nowEpochMs = action.nowEpochMs,
                    )
                    val award = xpRankEngine.applyXp(workingProfile, xpCalc.totalXp.toLong())
                    workingProfile = award.updatedProfile
                    if (award.xpAdded > 0L) {
                        extraXpAwarded = true
                    }
                    celebrations += CelebrationEvent.AchievementLevelUp(
                        category = levelUp.category,
                        title = levelUp.title,
                        previousLevel = levelUp.previousLevel,
                        newLevel = levelUp.newLevel,
                        xpAwarded = award.xpAdded.toInt().coerceAtLeast(evaluation.xpAwarded),
                    )
                }
            }
        }

        // 5. Persist bonus quest/achievement XP if applied
        if (extraXpAwarded) {
            userProfileRepository.upsertProfile(uid, workingProfile)
        }

        // 6. Emit a single consolidated Rank-Up celebration if the full chain crossed a rank boundary
        val finalRankInfo = xpRankEngine.getRankInfo(workingProfile.xp)
        if (finalRankInfo.rank > initialRank) {
            val totalDeltaXp = (workingProfile.xp - action.profileBeforeAction.xp).coerceAtLeast(0L)
            celebrations += CelebrationEvent.RankUp(
                previousRank = initialRank,
                newRank = finalRankInfo.rank,
                newTitle = finalRankInfo.title,
                xpAdded = totalDeltaXp.takeIf { it > 0L },
            )
        }

        if (celebrations.isNotEmpty()) {
            celebrationDispatcher.enqueueAll(celebrations)
        }

        return workingProfile
    }

    private suspend fun resolveAchievementTargets(
        action: GamificationAction,
        workingProfile: UserProfile,
        isNewTaskCompletion: Boolean,
        isNewExamStageCompletion: Boolean,
        isNewHighGrade: Boolean,
        studyMinutesDelta: Int,
        projectClearedNow: Boolean,
        isNewBlazeDay: Boolean,
        isNewRoutineConsistencyDay: Boolean,
    ): List<Pair<AchievementCategory, (Achievement) -> Long>> {
        val targets = mutableListOf<Pair<AchievementCategory, (Achievement) -> Long>>()

        if (studyMinutesDelta > 0) {
            val logs = runCatching {
                dailyLogRepository.observeDailyLogs(
                    uid = action.uid,
                    fromDate = STUDY_HISTORY_START_DATE,
                    toDate = action.today,
                ).first()
            }.getOrDefault(emptyList())
            val totalHoursFromLogs = logs.sumOf { it.studyMinutesLogged.coerceAtLeast(0).toLong() } / 60L
            targets += AchievementCategory.STUDY_HOURS to { current ->
                maxOf(current.currentProgress, totalHoursFromLogs)
            }
        }

        if (isNewExamStageCompletion) {
            val exams = runCatching {
                studyRepository.observeExams(action.uid).first()
            }.getOrDefault(emptyList())
            val canonicalStages = exams.sumOf { exam ->
                exam.chapters.sumOf { ch ->
                    (if (ch.read) 1L else 0L) +
                        (if (ch.practice) 1L else 0L) +
                        (if (ch.review) 1L else 0L)
                }
            }
            targets += AchievementCategory.EXAM_MASTERY to { current ->
                maxOf(current.currentProgress + 1L, canonicalStages)
            }
        }

        if (isNewHighGrade) {
            val exams = runCatching {
                studyRepository.observeExams(action.uid).first()
            }.getOrDefault(emptyList())
            val highGradeCount = exams.count { exam ->
                exam.status == ExamStatus.ARCHIVED && (exam.score ?: 0) >= HIGH_GRADE_MIN_SCORE
            }.toLong()
            targets += AchievementCategory.HIGH_GRADES to { current ->
                maxOf(current.currentProgress + 1L, highGradeCount)
            }
        }

        if (isNewTaskCompletion) {
            targets += AchievementCategory.TASKS_COMPLETED to { current ->
                current.currentProgress + 1L
            }
        }

        if (projectClearedNow) {
            val projects = runCatching {
                projectRepository.observeProjects(action.uid).first()
            }.getOrDefault(emptyList())
            val clearedCount = projects.count { it.isCleared }.toLong()
            targets += AchievementCategory.PROJECTS_CLEARED to { current ->
                maxOf(current.currentProgress + 1L, clearedCount)
            }
        }

        if (isNewBlazeDay) {
            targets += AchievementCategory.BLAZE_DAYS to { current ->
                current.currentProgress + 1L
            }
        }

        if (workingProfile.longestStreak > 0 &&
            (workingProfile.longestStreak > action.profileBeforeAction.longestStreak || action.sparkQualifiedToday || action.blazeQualifiedToday)
        ) {
            val longest = workingProfile.longestStreak.toLong()
            targets += AchievementCategory.STREAK_LENGTH to { current ->
                maxOf(current.currentProgress, longest)
            }
        }

        if (isNewRoutineConsistencyDay) {
            targets += AchievementCategory.ROUTINE_CONSISTENCY to { current ->
                current.currentProgress + 1L
            }
        }

        return targets
    }

    companion object {
        private const val HIGH_GRADE_MIN_SCORE = 18
        private val STUDY_HISTORY_START_DATE: LocalDate = LocalDate.of(2020, 1, 1)
    }
}
