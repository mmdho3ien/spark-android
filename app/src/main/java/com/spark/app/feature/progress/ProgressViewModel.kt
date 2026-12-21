package com.spark.app.feature.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spark.app.core.celebration.CelebrationDispatcher
import com.spark.app.core.celebration.CelebrationEvent
import com.spark.app.core.feedback.FeedbackController
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.domain.engine.AchievementEngine
import com.spark.app.domain.engine.RoutineEngine
import com.spark.app.domain.engine.StreakEngine
import com.spark.app.domain.engine.WeeklyChestReward
import com.spark.app.domain.engine.WeeklyQuestEngine
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.Achievement
import com.spark.app.domain.model.AchievementCategory
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.QuestTier
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.model.WeeklyQuestCycle
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.GamificationRepository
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Collections
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

/**
 * MVI ViewModel for the Progress Gamification Hub (T6.1 + T6.2).
 *
 * Coordinates:
 * - Hexagonal Rank & XP progression + live 24h 2x XP Booster countdown.
 * - Monthly Streak Calendar (Spark / Blaze / Frozen / Missed) & Main/Routine Freeze Wallets.
 * - Weekly Quests (`Bronze`, `Silver`, `Gold`), strict `1x` weekly reroll, and Reward Chest claim
 *   with automatic `3/3` freeze -> `24h 2x XP Booster` overflow conversion.
 * - All 8 Day-1 visible 8-tier Achievements (`Level 1..8`).
 */
@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val authManager: AuthManager,
    private val userProfileRepository: UserProfileRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val gamificationRepository: GamificationRepository,
    private val clockProvider: ClockProvider,
    private val xpRankEngine: XpRankEngine,
    private val weeklyQuestEngine: WeeklyQuestEngine,
    private val achievementEngine: AchievementEngine,
    private val celebrationDispatcher: CelebrationDispatcher,
    private val feedbackController: FeedbackController,
) : ViewModel() {

    private data class ProgressSessionData(
        val user: AuthUser,
        val profile: UserProfile?,
        val dailyLogs: List<DailyLog>,
        val todayLog: DailyLog?,
        val weeklyCycle: WeeklyQuestCycle?,
        val achievements: List<Achievement>,
        val displayedMonth: YearMonth,
    )

    private val displayedMonthFlow = MutableStateFlow(YearMonth.from(clockProvider.today()))
    private val clockTickFlow = MutableStateFlow(0L)
    private val tickCounter = AtomicLong(1L)
    private val initializedWeeks: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    private var latestSession: ProgressSessionData? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val sessionFlow = combine(
        authManager.currentUserFlow,
        displayedMonthFlow,
    ) { user, month ->
        user to month
    }.flatMapLatest { (user, month) ->
        if (user == null) {
            flowOf<ProgressSessionData?>(null)
        } else {
            val today = clockProvider.today()
            val monday = weeklyQuestEngine.weekStartFor(today)
            val monthStart = month.atDay(1)
            val monthEnd = month.atEndOfMonth()

            val profileAndLogsFlow = combine(
                userProfileRepository.observeProfile(user.uid).catch { emit(null) },
                dailyLogRepository.observeDailyLogs(user.uid, monthStart, monthEnd).catch { emit(emptyList()) },
                dailyLogRepository.observeDailyLog(user.uid, today).catch { emit(null) },
            ) { profile, logs, todayLog ->
                Triple(profile, logs, todayLog)
            }

            val gamificationFlow = combine(
                gamificationRepository.observeWeeklyQuestCycle(user.uid, monday).catch { emit(null) },
                gamificationRepository.observeAchievements(user.uid).catch { emit(emptyList()) },
            ) { cycle, achievements ->
                cycle to achievements
            }

            combine(profileAndLogsFlow, gamificationFlow) { (profile, logs, todayLog), (cycle, achievements) ->
                if (cycle == null) {
                    ensureWeeklyCycleInitialized(uid = user.uid, monday = monday)
                }
                ProgressSessionData(
                    user = user,
                    profile = profile,
                    dailyLogs = logs,
                    todayLog = todayLog,
                    weeklyCycle = cycle,
                    achievements = achievements,
                    displayedMonth = month,
                )
            }
        }
    }

    val uiState: StateFlow<ProgressUiState> = combine(
        sessionFlow,
        clockTickFlow,
    ) { session, _ ->
        latestSession = session
        if (session == null) {
            val currentMonth = displayedMonthFlow.value
            ProgressUiState(
                isLoading = true,
                displayedMonth = currentMonth,
                displayedMonthLabel = formatYearMonthLabel(currentMonth),
            )
        } else {
            buildUiState(session)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ProgressUiState(
            isLoading = true,
            displayedMonth = YearMonth.from(clockProvider.today()),
            displayedMonthLabel = formatYearMonthLabel(YearMonth.from(clockProvider.today())),
        ),
    )

    private fun buildUiState(session: ProgressSessionData): ProgressUiState {
        val today = clockProvider.today()
        val nowMs = clockProvider.nowEpochMs()
        val currentMonth = YearMonth.from(today)

        val profile = session.profile ?: UserProfile(
            uid = session.user.uid,
            displayName = session.user.displayName,
            photoUrl = session.user.photoUrl,
        )
        val rankInfo = xpRankEngine.getRankInfo(profile.xp)
        val isBoosterActive = xpRankEngine.isXpBoosterActive(profile, nowMs)
        val boosterRemainingLabel = if (isBoosterActive) {
            val expiresAt = profile.xpBoosterExpiresAtEpochMs ?: nowMs
            formatBoosterRemaining((expiresAt - nowMs).coerceAtLeast(0L))
        } else {
            null
        }

        // Monthly Streak Calendar (Monday-first grid)
        val logsByDate = session.dailyLogs.associateBy { it.date }
        val cells = buildCalendarCells(
            month = session.displayedMonth,
            today = today,
            logsByDate = logsByDate,
        )
        val monthSparkDays = session.dailyLogs.count { it.streakState == StreakState.SPARK }
        val monthBlazeDays = session.dailyLogs.count { it.streakState == StreakState.BLAZE }
        val monthFrozenDays = session.dailyLogs.count { it.streakState == StreakState.FROZEN }

        // Weekly Quests (fallback to deterministic Monday draw until Firestore emits)
        val monday = weeklyQuestEngine.weekStartFor(today)
        val cycle = session.weeklyCycle ?: weeklyQuestEngine.drawWeeklyCycle(weekStartDate = monday)
        val tierOrder = mapOf(
            QuestTier.BRONZE to 0,
            QuestTier.SILVER to 1,
            QuestTier.GOLD to 2,
        )
        val questItems = cycle.quests
            .sortedBy { tierOrder[it.tier] ?: 99 }
            .map { quest ->
                val safeTarget = quest.target.coerceAtLeast(1)
                val safeProgress = quest.progress.coerceIn(0, safeTarget)
                val fraction = (safeProgress.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
                WeeklyQuestItemUiState(
                    id = quest.id,
                    tier = quest.tier,
                    tierLabel = when (quest.tier) {
                        QuestTier.BRONZE -> "Bronze"
                        QuestTier.SILVER -> "Silver"
                        QuestTier.GOLD -> "Gold"
                    },
                    title = weeklyQuestEngine.titleForQuestType(quest.type),
                    progress = safeProgress,
                    target = safeTarget,
                    progressFraction = fraction,
                    rewardXp = xpRankEngine.weeklyQuestBaseXp(quest.tier),
                    isCompleted = quest.isCompleted,
                    isRerolled = quest.isRerolled,
                    canReroll = !cycle.chestState.rerollUsed && !quest.isCompleted,
                )
            }

        // All 8 Achievements visible from Day 1 in canonical category order
        val storedByCategory = session.achievements.associateBy { it.category }
        val mergedAchievements = achievementEngine.initialAchievements().map { defaultAchievement ->
            storedByCategory[defaultAchievement.category] ?: defaultAchievement
        }
        val achievementCards = mergedAchievements.map { achievement ->
            val definition = achievementEngine.definitionFor(achievement.category)
            val clampedLevel = achievement.currentLevel.coerceIn(0, Achievement.MAX_LEVEL)
            val isMaxed = clampedLevel >= Achievement.MAX_LEVEL
            val nextThreshold = if (isMaxed) null else definition.thresholdForLevel(clampedLevel + 1)
            val nextRewardXp = if (isMaxed) null else definition.xpRewardForLevel(clampedLevel + 1)
            val unitSuffix = unitSuffixForAchievement(achievement.category)
            val progressLabel = if (isMaxed || nextThreshold == null) {
                "Maxed · Lv ${Achievement.MAX_LEVEL}"
            } else {
                "${achievement.currentProgress} / $nextThreshold$unitSuffix"
            }

            AchievementCardUiState(
                id = achievement.id,
                category = achievement.category,
                title = definition.title,
                description = definition.description,
                currentLevel = clampedLevel,
                maxLevel = Achievement.MAX_LEVEL,
                currentProgress = achievement.currentProgress,
                nextThreshold = nextThreshold,
                progressFraction = achievementEngine.progressFractionToNextLevel(achievement),
                progressLabel = progressLabel,
                nextLevelXpReward = nextRewardXp,
                isMaxed = isMaxed,
            )
        }

        val unlockedLevels = achievementCards.sumOf { it.currentLevel }

        return ProgressUiState(
            isLoading = false,
            displayName = profile.displayName.ifBlank { session.user.displayName.ifBlank { "Spark User" } },
            rankInfo = rankInfo,
            totalXp = profile.xp,
            isXpBoosterActive = isBoosterActive,
            boosterExpiresAtEpochMs = if (isBoosterActive) profile.xpBoosterExpiresAtEpochMs else null,
            boosterRemainingLabel = boosterRemainingLabel,
            displayedMonth = session.displayedMonth,
            displayedMonthLabel = formatYearMonthLabel(session.displayedMonth),
            canNavigateNextMonth = session.displayedMonth.isBefore(currentMonth),
            calendarCells = cells,
            currentStreak = profile.currentStreak,
            longestStreak = profile.longestStreak,
            monthSparkDays = monthSparkDays,
            monthBlazeDays = monthBlazeDays,
            monthFrozenDays = monthFrozenDays,
            mainFreezes = profile.mainFreezes.coerceIn(0, StreakEngine.MAX_MAIN_FREEZES),
            maxMainFreezes = StreakEngine.MAX_MAIN_FREEZES,
            routineFreezes = profile.routineFreezes.coerceIn(0, RoutineEngine.MAX_ROUTINE_FREEZES),
            maxRoutineFreezes = RoutineEngine.MAX_ROUTINE_FREEZES,
            consecutiveSparkDays = profile.consecutiveSparkDays,
            consecutiveRoutineDays = profile.consecutiveRoutineDays,
            quests = questItems,
            completedQuestsCount = questItems.count { it.isCompleted },
            totalQuestsCount = questItems.size.coerceAtLeast(3),
            rerollUsed = cycle.chestState.rerollUsed,
            isChestUnlocked = cycle.chestState.isUnlocked,
            isChestClaimed = cycle.chestState.isClaimed,
            willFreezeOverflowToBooster = profile.mainFreezes >= StreakEngine.MAX_MAIN_FREEZES,
            achievements = achievementCards,
            unlockedAchievementLevels = unlockedLevels,
            maxAchievementLevels = AchievementCategory.entries.size * Achievement.MAX_LEVEL,
        )
    }

    // region Calendar & Live Booster Clock

    fun showPreviousMonth() {
        displayedMonthFlow.update { it.minusMonths(1) }
    }

    fun showNextMonth() {
        val currentMonth = YearMonth.from(clockProvider.today())
        displayedMonthFlow.update { current ->
            val next = current.plusMonths(1)
            if (next.isAfter(currentMonth)) currentMonth else next
        }
    }

    /**
     * Triggers a lightweight recomputation of the active `2x XP Booster` countdown
     * from [ClockProvider.nowEpochMs]. Called by a lifecycle-scoped ticker in [ProgressScreen]
     * only while a booster is active.
     */
    fun refreshBoosterClock() {
        clockTickFlow.value = tickCounter.getAndIncrement()
    }

    // endregion

    // region Weekly Quests Reroll & Reward Chest Claim (T6.1)

    /**
     * Replaces one incomplete weekly quest with another from the same tier.
     * Strictly enforces the `1x` free reroll per week limit via [WeeklyQuestEngine.rerollQuest].
     */
    fun rerollQuest(questId: String) {
        val session = latestSession ?: return
        val today = clockProvider.today()
        val monday = weeklyQuestEngine.weekStartFor(today)
        val currentCycle = session.weeklyCycle ?: weeklyQuestEngine.drawWeeklyCycle(weekStartDate = monday)

        val result = weeklyQuestEngine.rerollQuest(
            cycle = currentCycle,
            questId = questId,
        )
        if (!result.didReroll) return

        viewModelScope.launch {
            gamificationRepository.upsertWeeklyQuestCycle(session.user.uid, result.updatedCycle)
            feedbackController.performLightClick()
        }
    }

    /**
     * Claims the unlocked Weekly Reward Chest:
     * - Grants XP (applied via [XpRankEngine], checking for Rank-Up), `+1 Main Freeze`,
     *   or automatically converts an overflow freeze when `mainFreezes == 3/3` into a
     *   persisted **24-Hour 2x XP Booster** on [UserProfile].
     * - Enqueues [CelebrationEvent.WeeklyChest] (and [CelebrationEvent.RankUp] if crossed).
     */
    fun claimRewardChest(forceFreezeRoll: Boolean? = null) {
        val session = latestSession ?: return
        val today = clockProvider.today()
        val nowMs = clockProvider.nowEpochMs()
        val monday = weeklyQuestEngine.weekStartFor(today)
        val currentCycle = session.weeklyCycle ?: return
        val baseProfile = session.profile ?: UserProfile(
            uid = session.user.uid,
            displayName = session.user.displayName,
            photoUrl = session.user.photoUrl,
        )

        val claimResult = weeklyQuestEngine.claimRewardChest(
            cycle = currentCycle,
            profile = baseProfile,
            nowEpochMs = nowMs,
            seedSalt = session.user.uid.hashCode().toLong(),
            forceFreezeRoll = forceFreezeRoll,
        )
        if (!claimResult.didClaim) return
        val claimedReward = claimResult.reward ?: return

        var finalProfile = claimResult.updatedProfile
        val celebrations = mutableListOf<CelebrationEvent>()
        var xpApplied = 0L

        when (claimedReward) {
            is WeeklyChestReward.XpReward -> {
                val isBlazeActive = session.todayLog?.streakState == StreakState.BLAZE
                val xpCalc = xpRankEngine.calculateXp(
                    baseXp = claimedReward.xp,
                    profile = finalProfile,
                    isBlazeActive = isBlazeActive,
                    nowEpochMs = nowMs,
                )
                val xpAward = xpRankEngine.applyXp(finalProfile, xpCalc.totalXp.toLong())
                finalProfile = xpAward.updatedProfile
                xpApplied = xpAward.xpAdded

                celebrations += CelebrationEvent.WeeklyChest(
                    reward = claimedReward,
                    xpApplied = xpApplied,
                )
                xpAward.rankUpEvent?.let { rankUp ->
                    celebrations += CelebrationEvent.RankUp(
                        previousRank = rankUp.previousRank,
                        newRank = rankUp.newRank,
                        newTitle = rankUp.newTitle,
                        xpAdded = xpApplied,
                    )
                }
            }

            is WeeklyChestReward.MainFreezeReward,
            is WeeklyChestReward.XpBoosterOverflowReward,
            -> {
                celebrations += CelebrationEvent.WeeklyChest(
                    reward = claimedReward,
                    xpApplied = 0L,
                )
            }
        }

        viewModelScope.launch {
            gamificationRepository.upsertWeeklyQuestCycle(session.user.uid, claimResult.updatedCycle)
            userProfileRepository.upsertProfile(session.user.uid, finalProfile)
            celebrationDispatcher.enqueueAll(celebrations)
        }
    }

    // endregion

    private fun ensureWeeklyCycleInitialized(uid: String, monday: LocalDate) {
        val key = "$uid:$monday"
        if (!initializedWeeks.add(key)) return
        val drawn = weeklyQuestEngine.drawWeeklyCycle(weekStartDate = monday)
        viewModelScope.launch {
            gamificationRepository.upsertWeeklyQuestCycle(uid, drawn)
        }
    }

    private fun buildCalendarCells(
        month: YearMonth,
        today: LocalDate,
        logsByDate: Map<LocalDate, DailyLog>,
    ): List<StreakCalendarCell> {
        val firstDay = month.atDay(1)
        val leadingEmpty = (firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value).coerceAtLeast(0)
        val cells = ArrayList<StreakCalendarCell>(leadingEmpty + month.lengthOfMonth())

        repeat(leadingEmpty) {
            cells += StreakCalendarCell(date = null)
        }

        for (day in 1..month.lengthOfMonth()) {
            val date = month.atDay(day)
            val log = logsByDate[date]
            cells += StreakCalendarCell(
                date = date,
                dayOfMonth = day,
                streakState = log?.streakState ?: StreakState.NONE,
                isToday = date == today,
                isFuture = date.isAfter(today),
            )
        }

        val trailingEmpty = (7 - (cells.size % 7)) % 7
        repeat(trailingEmpty) {
            cells += StreakCalendarCell(date = null)
        }

        return cells
    }
}
