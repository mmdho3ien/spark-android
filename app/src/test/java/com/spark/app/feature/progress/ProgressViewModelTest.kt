package com.spark.app.feature.progress

import android.content.Context
import com.spark.app.core.celebration.CelebrationEvent
import com.spark.app.core.celebration.DefaultCelebrationDispatcher
import com.spark.app.core.feedback.NoOpFeedbackController
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.domain.engine.AchievementEngine
import com.spark.app.domain.engine.WeeklyChestReward
import com.spark.app.domain.engine.WeeklyQuestEngine
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.Achievement
import com.spark.app.domain.model.AchievementCategory
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.QuestTier
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.model.WeeklyChestState
import com.spark.app.domain.model.WeeklyQuest
import com.spark.app.domain.model.WeeklyQuestCycle
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.GamificationRepository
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testUid = "uid-progress-test"
    private val today = LocalDate.of(2026, 12, 20) // Sunday
    private val monday = LocalDate.of(2026, 12, 14) // Monday of same week
    private val baseEpochMs = 1_766_200_000_000L

    private lateinit var authManager: FakeProgressAuthManager
    private lateinit var profileRepo: FakeProgressUserProfileRepository
    private lateinit var dailyLogRepo: FakeProgressDailyLogRepository
    private lateinit var gamificationRepo: FakeProgressGamificationRepository
    private lateinit var clock: FakeProgressClockProvider
    private lateinit var celebrationDispatcher: DefaultCelebrationDispatcher

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authManager = FakeProgressAuthManager(
            AuthUser(uid = testUid, displayName = "Alex Spark", email = "alex@spark.app"),
        )
        profileRepo = FakeProgressUserProfileRepository(
            UserProfile(
                uid = testUid,
                displayName = "Alex Spark",
                xp = 350L,
                rank = 1,
                currentStreak = 6,
                longestStreak = 12,
                mainFreezes = 2,
                routineFreezes = 1,
                consecutiveSparkDays = 4,
                consecutiveRoutineDays = 3,
            ),
        )
        dailyLogRepo = FakeProgressDailyLogRepository()
        gamificationRepo = FakeProgressGamificationRepository()
        clock = FakeProgressClockProvider(date = today, epochMs = baseEpochMs)
        celebrationDispatcher = DefaultCelebrationDispatcher(NoOpFeedbackController)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): ProgressViewModel = ProgressViewModel(
        authManager = authManager,
        userProfileRepository = profileRepo,
        dailyLogRepository = dailyLogRepo,
        gamificationRepository = gamificationRepo,
        clockProvider = clock,
        xpRankEngine = XpRankEngine(),
        weeklyQuestEngine = WeeklyQuestEngine(),
        achievementEngine = AchievementEngine(),
        celebrationDispatcher = celebrationDispatcher,
        feedbackController = NoOpFeedbackController,
    )

    @Test
    fun `lazily initializes Monday weekly quests, enforces 1x weekly reroll limit, and blocks rerolling completed quests`() =
        runTest(testDispatcher) {
            val vm = createViewModel()
            val job = launch { vm.uiState.collect {} }
            advanceUntilIdle()

            // Initial Monday cycle should have been auto-persisted with Bronze, Silver, Gold
            val initialState = vm.uiState.value
            assertFalse(initialState.isLoading)
            assertEquals(3, initialState.quests.size)
            assertEquals(listOf(QuestTier.BRONZE, QuestTier.SILVER, QuestTier.GOLD), initialState.quests.map { it.tier })
            assertFalse(initialState.rerollUsed)
            assertTrue(initialState.quests.all { it.canReroll })

            // First reroll on Bronze succeeds and flips rerollUsed = true
            val bronzeBefore = initialState.quests.first { it.tier == QuestTier.BRONZE }
            val silverBefore = initialState.quests.first { it.tier == QuestTier.SILVER }
            vm.rerollQuest(bronzeBefore.id)
            advanceUntilIdle()

            val afterFirstReroll = vm.uiState.value
            val bronzeAfter = afterFirstReroll.quests.first { it.tier == QuestTier.BRONZE }
            assertTrue(afterFirstReroll.rerollUsed)
            assertTrue(bronzeAfter.isRerolled)
            assertNotEquals(bronzeBefore.title, bronzeAfter.title)
            assertTrue(afterFirstReroll.quests.none { it.canReroll })

            // Second reroll attempt in the same week is strictly ignored
            vm.rerollQuest(silverBefore.id)
            advanceUntilIdle()

            val silverAfter = vm.uiState.value.quests.first { it.tier == QuestTier.SILVER }
            assertEquals(silverBefore.title, silverAfter.title)
            assertFalse(silverAfter.isRerolled)

            job.cancel()
        }

    @Test
    fun `claiming unlocked Reward Chest with 3 of 3 Main Freezes converts overflow into persisted 24h 2x XP Booster and queues celebration`() =
        runTest(testDispatcher) {
            profileRepo.setProfile(
                UserProfile(
                    uid = testUid,
                    displayName = "Alex Spark",
                    xp = 600L,
                    rank = 2,
                    mainFreezes = 3, // Full wallet!
                    routineFreezes = 2,
                ),
            )
            gamificationRepo.setCycle(buildUnlockedCycle(weekStart = monday))

            val vm = createViewModel()
            val job = launch { vm.uiState.collect {} }
            advanceUntilIdle()

            assertTrue(vm.uiState.value.isChestUnlocked)
            assertFalse(vm.uiState.value.isChestClaimed)
            assertTrue(vm.uiState.value.willFreezeOverflowToBooster)
            assertFalse(vm.uiState.value.isXpBoosterActive)

            // Force freeze roll while mainFreezes == 3/3 -> converts to 24h 2x XP Booster
            vm.claimRewardChest(forceFreezeRoll = true)
            advanceUntilIdle()

            val expectedExpiry = baseEpochMs + WeeklyQuestEngine.BOOSTER_DURATION_MS
            val savedProfile = profileRepo.currentProfile()
            assertEquals(3, savedProfile.mainFreezes) // Still capped at 3
            assertEquals(expectedExpiry, savedProfile.xpBoosterExpiresAtEpochMs)

            val updatedState = vm.uiState.value
            assertTrue(updatedState.isChestClaimed)
            assertTrue(updatedState.isXpBoosterActive)
            assertEquals(expectedExpiry, updatedState.boosterExpiresAtEpochMs)
            assertNotNull(updatedState.boosterRemainingLabel)
            assertTrue(updatedState.boosterRemainingLabel!!.contains("24h"))

            // Celebration queue receives WeeklyChest with XpBoosterOverflowReward
            val activeCelebration = celebrationDispatcher.state.value.activeEvent
            assertTrue(activeCelebration is CelebrationEvent.WeeklyChest)
            val chestEvent = activeCelebration as CelebrationEvent.WeeklyChest
            assertTrue(chestEvent.reward is WeeklyChestReward.XpBoosterOverflowReward)
            assertEquals(24, (chestEvent.reward as WeeklyChestReward.XpBoosterOverflowReward).durationHours)

            // Advancing clock past 24h expires booster cleanly on refresh
            clock.epochMs = expectedExpiry + 1_000L
            vm.refreshBoosterClock()
            advanceUntilIdle()
            assertFalse(vm.uiState.value.isXpBoosterActive)
            assertNull(vm.uiState.value.boosterRemainingLabel)

            // Attempting to claim again is strictly a no-op
            vm.claimRewardChest(forceFreezeRoll = false)
            advanceUntilIdle()
            assertEquals(600L, profileRepo.currentProfile().xp)
            assertEquals(1, celebrationDispatcher.state.value.totalQueued)

            job.cancel()
        }

    @Test
    fun `claiming unlocked Reward Chest XP payout awards XP and queues WeeklyChest followed by RankUp when crossing rank`() =
        runTest(testDispatcher) {
            // Rank 1 -> Rank 2 threshold is 500 XP; user starts at 350 XP -> +200 XP crosses into Rank 2 (550 XP)
            gamificationRepo.setCycle(buildUnlockedCycle(weekStart = monday))

            val vm = createViewModel()
            val job = launch { vm.uiState.collect {} }
            advanceUntilIdle()

            vm.claimRewardChest(forceFreezeRoll = false)
            advanceUntilIdle()

            val savedProfile = profileRepo.currentProfile()
            assertEquals(550L, savedProfile.xp)
            assertEquals(2, savedProfile.rank)
            assertTrue(vm.uiState.value.isChestClaimed)

            // Queue should hold WeeklyChest first, then RankUp second
            assertEquals(2, celebrationDispatcher.state.value.totalQueued)
            assertTrue(celebrationDispatcher.state.value.activeEvent is CelebrationEvent.WeeklyChest)

            celebrationDispatcher.dismissCurrent()
            val next = celebrationDispatcher.state.value.activeEvent
            assertTrue(next is CelebrationEvent.RankUp)
            assertEquals(2, (next as CelebrationEvent.RankUp).newRank)
            assertEquals("Igniter", next.newTitle)

            job.cancel()
        }

    @Test
    fun `claiming unlocked Reward Chest adds +1 Main Freeze when wallet is below 3`() =
        runTest(testDispatcher) {
            profileRepo.setProfile(
                UserProfile(uid = testUid, displayName = "Alex Spark", mainFreezes = 1),
            )
            gamificationRepo.setCycle(buildUnlockedCycle(weekStart = monday))

            val vm = createViewModel()
            val job = launch { vm.uiState.collect {} }
            advanceUntilIdle()

            vm.claimRewardChest(forceFreezeRoll = true)
            advanceUntilIdle()

            assertEquals(2, profileRepo.currentProfile().mainFreezes)
            assertNull(profileRepo.currentProfile().xpBoosterExpiresAtEpochMs)
            val celebration = celebrationDispatcher.state.value.activeEvent as CelebrationEvent.WeeklyChest
            assertTrue(celebration.reward is WeeklyChestReward.MainFreezeReward)

            job.cancel()
        }

    @Test
    fun `displays all 8 visible Day-1 achievements with accurate level 1 to 8 progression and maxed state`() =
        runTest(testDispatcher) {
            gamificationRepo.setAchievements(
                listOf(
                    Achievement(
                        id = "study_hours",
                        category = AchievementCategory.STUDY_HOURS,
                        currentLevel = 3,
                        currentProgress = 35L, // L3=25, L4=50 -> (35-25)/(50-25) = 0.4f
                    ),
                    Achievement(
                        id = "projects_cleared",
                        category = AchievementCategory.PROJECTS_CLEARED,
                        currentLevel = 8,
                        currentProgress = 50L, // Maxed at Level 8
                    ),
                ),
            )

            val vm = createViewModel()
            val job = launch { vm.uiState.collect {} }
            advanceUntilIdle()

            val achievements = vm.uiState.value.achievements
            assertEquals(8, achievements.size)
            assertEquals(AchievementCategory.entries, achievements.map { it.category })
            assertEquals(11, vm.uiState.value.unlockedAchievementLevels) // 3 + 8
            assertEquals(64, vm.uiState.value.maxAchievementLevels)

            val studyCard = achievements.first { it.category == AchievementCategory.STUDY_HOURS }
            assertEquals(3, studyCard.currentLevel)
            assertEquals(50L, studyCard.nextThreshold)
            assertEquals(0.4f, studyCard.progressFraction, 0.001f)
            assertFalse(studyCard.isMaxed)

            val projectsCard = achievements.first { it.category == AchievementCategory.PROJECTS_CLEARED }
            assertEquals(8, projectsCard.currentLevel)
            assertTrue(projectsCard.isMaxed)
            assertEquals(1f, projectsCard.progressFraction, 0.001f)
            assertNull(projectsCard.nextThreshold)

            val untouchedCard = achievements.first { it.category == AchievementCategory.HIGH_GRADES }
            assertEquals(0, untouchedCard.currentLevel)
            assertEquals(1L, untouchedCard.nextThreshold)

            job.cancel()
        }

    @Test
    fun `streak calendar renders Spark Blaze Frozen days and clamps month navigation to current month`() =
        runTest(testDispatcher) {
            dailyLogRepo.upsertDailyLog(
                testUid,
                DailyLog(date = LocalDate.of(2026, 12, 18), streakState = StreakState.SPARK),
            )
            dailyLogRepo.upsertDailyLog(
                testUid,
                DailyLog(date = LocalDate.of(2026, 12, 19), streakState = StreakState.BLAZE),
            )
            dailyLogRepo.upsertDailyLog(
                testUid,
                DailyLog(date = LocalDate.of(2026, 12, 17), streakState = StreakState.FROZEN),
            )

            val vm = createViewModel()
            val job = launch { vm.uiState.collect {} }
            advanceUntilIdle()

            val decState = vm.uiState.value
            assertEquals(YearMonth.of(2026, 12), decState.displayedMonth)
            assertFalse(decState.canNavigateNextMonth)
            assertEquals(1, decState.monthSparkDays)
            assertEquals(1, decState.monthBlazeDays)
            assertEquals(1, decState.monthFrozenDays)

            val cell17 = decState.calendarCells.first { it.date == LocalDate.of(2026, 12, 17) }
            val cell18 = decState.calendarCells.first { it.date == LocalDate.of(2026, 12, 18) }
            val cell19 = decState.calendarCells.first { it.date == LocalDate.of(2026, 12, 19) }
            val cell20 = decState.calendarCells.first { it.date == LocalDate.of(2026, 12, 20) }
            val cell25 = decState.calendarCells.first { it.date == LocalDate.of(2026, 12, 25) }

            assertEquals(StreakState.FROZEN, cell17.streakState)
            assertEquals(StreakState.SPARK, cell18.streakState)
            assertEquals(StreakState.BLAZE, cell19.streakState)
            assertTrue(cell20.isToday)
            assertTrue(cell25.isFuture)

            // Navigate to previous month -> November 2026, canNavigateNextMonth becomes true
            vm.showPreviousMonth()
            advanceUntilIdle()
            assertEquals(YearMonth.of(2026, 11), vm.uiState.value.displayedMonth)
            assertTrue(vm.uiState.value.canNavigateNextMonth)

            // Navigate forward -> clamps at December 2026
            vm.showNextMonth()
            vm.showNextMonth()
            advanceUntilIdle()
            assertEquals(YearMonth.of(2026, 12), vm.uiState.value.displayedMonth)
            assertFalse(vm.uiState.value.canNavigateNextMonth)

            job.cancel()
        }

    private fun buildUnlockedCycle(weekStart: LocalDate): WeeklyQuestCycle = WeeklyQuestCycle(
        weekStartDate = weekStart,
        quests = listOf(
            WeeklyQuest(
                id = "${weekStart}_bronze",
                weekStartDate = weekStart,
                tier = QuestTier.BRONZE,
                type = "BRONZE_TASKS_5",
                target = 5,
                progress = 5,
                isCompleted = true,
            ),
            WeeklyQuest(
                id = "${weekStart}_silver",
                weekStartDate = weekStart,
                tier = QuestTier.SILVER,
                type = "SILVER_STUDY_180M",
                target = 180,
                progress = 180,
                isCompleted = true,
            ),
            WeeklyQuest(
                id = "${weekStart}_gold",
                weekStartDate = weekStart,
                tier = QuestTier.GOLD,
                type = "GOLD_PROJECT_CLEAR_1",
                target = 1,
                progress = 1,
                isCompleted = true,
            ),
        ),
        chestState = WeeklyChestState(
            weekStartDate = weekStart,
            isUnlocked = true,
            isClaimed = false,
            rerollUsed = false,
        ),
    )

    private class FakeProgressAuthManager(user: AuthUser?) : AuthManager {
        override val currentUserFlow = MutableStateFlow(user)
        override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> =
            Result.failure(UnsupportedOperationException())

        override suspend fun signOut() {
            currentUserFlow.value = null
        }
    }

    private class FakeProgressUserProfileRepository(initial: UserProfile) : UserProfileRepository {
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

    private class FakeProgressDailyLogRepository : DailyLogRepository {
        private val logsFlow = MutableStateFlow<Map<LocalDate, DailyLog>>(emptyMap())

        override fun observeDailyLog(uid: String, date: LocalDate): Flow<DailyLog?> =
            logsFlow.map { it[date] }

        override fun observeDailyLogs(uid: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<DailyLog>> =
            logsFlow.map { map ->
                map.values.filter { !it.date.isBefore(fromDate) && !it.date.isAfter(toDate) }
            }

        override suspend fun upsertDailyLog(uid: String, log: DailyLog) {
            logsFlow.value = logsFlow.value + (log.date to log)
        }
    }

    private class FakeProgressGamificationRepository : GamificationRepository {
        private val cyclesFlow = MutableStateFlow<Map<LocalDate, WeeklyQuestCycle>>(emptyMap())
        private val achievementsFlow = MutableStateFlow<List<Achievement>>(emptyList())

        fun setCycle(cycle: WeeklyQuestCycle) {
            cyclesFlow.value = cyclesFlow.value + (cycle.weekStartDate to cycle)
        }

        fun setAchievements(list: List<Achievement>) {
            achievementsFlow.value = list
        }

        override fun observeWeeklyQuestCycle(uid: String, weekStartDate: LocalDate): Flow<WeeklyQuestCycle?> =
            cyclesFlow.map { it[weekStartDate] }

        override suspend fun upsertWeeklyQuestCycle(uid: String, cycle: WeeklyQuestCycle) {
            cyclesFlow.value = cyclesFlow.value + (cycle.weekStartDate to cycle)
        }

        override fun observeAchievements(uid: String): Flow<List<Achievement>> = achievementsFlow

        override suspend fun upsertAchievement(uid: String, achievement: Achievement) {
            achievementsFlow.value = achievementsFlow.value
                .filterNot { it.id == achievement.id } + achievement
        }
    }

    private class FakeProgressClockProvider(
        var date: LocalDate,
        var epochMs: Long,
    ) : ClockProvider {
        override fun nowEpochMs(): Long = epochMs
        override fun today(): LocalDate = date
        override fun currentZoneId(): ZoneId = ZoneId.of("UTC")
    }
}
