package com.spark.app.domain.engine

import com.spark.app.domain.model.QuestTier
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.model.WeeklyChestState
import com.spark.app.domain.model.WeeklyQuest
import com.spark.app.domain.model.WeeklyQuestCycle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Internal template for a hidden Weekly Quest in Spark's client-side pool.
 */
data class QuestTemplate(
    val type: String,
    val tier: QuestTier,
    val target: Int,
    val title: String,
)

/**
 * Result of attempting to use the weekly 1x free reroll on an active quest.
 */
data class QuestRerollResult(
    val updatedCycle: WeeklyQuestCycle,
    val didReroll: Boolean,
    val replacedQuest: WeeklyQuest? = null,
    val newQuest: WeeklyQuest? = null,
)

/**
 * Result of recording progress toward a quest type in the current weekly cycle.
 */
data class QuestProgressResult(
    val updatedCycle: WeeklyQuestCycle,
    val newlyCompletedQuests: List<WeeklyQuest>,
    val chestNewlyUnlocked: Boolean,
)

/**
 * Reward granted when opening the Weekly Reward Chest.
 */
sealed interface WeeklyChestReward {
    data class XpReward(val xp: Int) : WeeklyChestReward
    data class MainFreezeReward(val freezesAdded: Int) : WeeklyChestReward
    data class XpBoosterOverflowReward(
        val durationHours: Int,
        val expiresAtEpochMs: Long,
    ) : WeeklyChestReward
}

/**
 * Result of attempting to claim the Weekly Reward Chest.
 */
data class ChestClaimResult(
    val updatedCycle: WeeklyQuestCycle,
    val updatedProfile: UserProfile,
    val didClaim: Boolean,
    val reward: WeeklyChestReward? = null,
)

/**
 * Pure domain engine for Weekly Quests & Reward Chest:
 * - Hardcoded hidden pool across `BRONZE`, `SILVER`, and `GOLD` tiers.
 * - Deterministic Monday `00:00` draw of 3 quests (1 per tier).
 * - `1x` free weekly reroll (same tier, non-duplicate).
 * - Chest unlock when all 3 quests complete, with `3/3` Main Freeze overflow
 *   automatically converting into a `24-Hour 2x XP Booster`.
 */
@Singleton
class WeeklyQuestEngine @Inject constructor() {

    /**
     * Normalizes any [date] to the Monday of its local week.
     */
    fun weekStartFor(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /**
     * Deterministically draws 3 quests (1 Bronze, 1 Silver, 1 Gold) for the Monday week of [weekStartDate].
     */
    fun drawWeeklyCycle(
        weekStartDate: LocalDate,
        seedSalt: Long = 0L,
    ): WeeklyQuestCycle {
        val monday = weekStartFor(weekStartDate)
        val rng = Random(monday.toEpochDay() * 31_337L + seedSalt)

        val quests = listOf(QuestTier.BRONZE, QuestTier.SILVER, QuestTier.GOLD).map { tier ->
            val candidates = HIDDEN_POOL.filter { it.tier == tier }
            val chosen = candidates[rng.nextInt(candidates.size)]
            WeeklyQuest(
                id = "${monday}_${tier.name.lowercase()}",
                weekStartDate = monday,
                tier = tier,
                type = chosen.type,
                target = chosen.target,
                progress = 0,
                isCompleted = false,
                isRerolled = false,
            )
        }

        return WeeklyQuestCycle(
            weekStartDate = monday,
            quests = quests,
            chestState = WeeklyChestState(
                weekStartDate = monday,
                isUnlocked = false,
                isClaimed = false,
                rerollUsed = false,
            ),
        )
    }

    /**
     * Replaces a single incomplete quest with a non-duplicate quest from the same tier.
     * Enforces the strict `1x` reroll per week limit.
     */
    fun rerollQuest(
        cycle: WeeklyQuestCycle,
        questId: String,
        seedSalt: Long = 0L,
    ): QuestRerollResult {
        if (cycle.chestState.rerollUsed) {
            return QuestRerollResult(updatedCycle = cycle, didReroll = false)
        }

        val targetIndex = cycle.quests.indexOfFirst { it.id == questId }
        if (targetIndex == -1) {
            return QuestRerollResult(updatedCycle = cycle, didReroll = false)
        }

        val currentQuest = cycle.quests[targetIndex]
        if (currentQuest.isCompleted) {
            return QuestRerollResult(updatedCycle = cycle, didReroll = false)
        }

        val activeTypes = cycle.quests.map { it.type }.toSet()
        val candidates = HIDDEN_POOL.filter { template ->
            template.tier == currentQuest.tier && template.type !in activeTypes
        }
        if (candidates.isEmpty()) {
            return QuestRerollResult(updatedCycle = cycle, didReroll = false)
        }

        val rng = Random(cycle.weekStartDate.toEpochDay() * 997L + questId.hashCode() + seedSalt)
        val replacementTemplate = candidates[rng.nextInt(candidates.size)]
        val replacementQuest = currentQuest.copy(
            type = replacementTemplate.type,
            target = replacementTemplate.target,
            progress = 0,
            isCompleted = false,
            isRerolled = true,
        )

        val updatedQuests = cycle.quests.toMutableList().apply {
            set(targetIndex, replacementQuest)
        }

        return QuestRerollResult(
            updatedCycle = cycle.copy(
                quests = updatedQuests,
                chestState = cycle.chestState.copy(rerollUsed = true),
            ),
            didReroll = true,
            replacedQuest = currentQuest,
            newQuest = replacementQuest,
        )
    }

    /**
     * Advances progress on any active quest matching [questType] by [delta] and unlocks
     * the Weekly Reward Chest once all 3 quests are complete.
     */
    fun recordProgress(
        cycle: WeeklyQuestCycle,
        questType: String,
        delta: Int,
    ): QuestProgressResult {
        if (delta <= 0 || cycle.quests.isEmpty()) {
            return QuestProgressResult(
                updatedCycle = cycle,
                newlyCompletedQuests = emptyList(),
                chestNewlyUnlocked = false,
            )
        }

        val newlyCompleted = mutableListOf<WeeklyQuest>()
        val updatedQuests = cycle.quests.map { quest ->
            if (quest.type != questType || quest.isCompleted) {
                quest
            } else {
                val nextProgress = (quest.progress + delta).coerceAtMost(quest.target)
                val completedNow = nextProgress >= quest.target
                val updated = quest.copy(
                    progress = nextProgress,
                    isCompleted = completedNow,
                )
                if (completedNow) {
                    newlyCompleted.add(updated)
                }
                updated
            }
        }

        val allCompleted = updatedQuests.isNotEmpty() && updatedQuests.all { it.isCompleted }
        val chestNewlyUnlocked = allCompleted && !cycle.chestState.isUnlocked

        return QuestProgressResult(
            updatedCycle = cycle.copy(
                quests = updatedQuests,
                chestState = cycle.chestState.copy(
                    isUnlocked = cycle.chestState.isUnlocked || allCompleted,
                ),
            ),
            newlyCompletedQuests = newlyCompleted,
            chestNewlyUnlocked = chestNewlyUnlocked,
        )
    }

    /**
     * Claims the Weekly Reward Chest when unlocked and unclaimed.
     *
     * Awards either bonus XP or `+1 Main Freeze`. If `+1 Main Freeze` is rolled while
     * `profile.mainFreezes >= StreakEngine.MAX_MAIN_FREEZES` (3), automatically converts
     * the reward into a **24-Hour 2x XP Booster**.
     */
    fun claimRewardChest(
        cycle: WeeklyQuestCycle,
        profile: UserProfile,
        nowEpochMs: Long,
        seedSalt: Long = 0L,
        forceFreezeRoll: Boolean? = null,
    ): ChestClaimResult {
        if (!cycle.chestState.isUnlocked || cycle.chestState.isClaimed) {
            return ChestClaimResult(
                updatedCycle = cycle,
                updatedProfile = profile,
                didClaim = false,
                reward = null,
            )
        }

        val rolledFreeze = forceFreezeRoll ?: run {
            val rng = Random(cycle.weekStartDate.toEpochDay() * 7_919L + seedSalt)
            rng.nextBoolean()
        }

        val (updatedProfile, reward) = if (rolledFreeze) {
            if (profile.mainFreezes >= StreakEngine.MAX_MAIN_FREEZES) {
                val baseStartMs = maxOf(nowEpochMs, profile.xpBoosterExpiresAtEpochMs ?: 0L)
                val expiresAtMs = baseStartMs + BOOSTER_DURATION_MS
                profile.copy(xpBoosterExpiresAtEpochMs = expiresAtMs) to
                    WeeklyChestReward.XpBoosterOverflowReward(
                        durationHours = BOOSTER_DURATION_HOURS,
                        expiresAtEpochMs = expiresAtMs,
                    )
            } else {
                profile.copy(mainFreezes = profile.mainFreezes + 1) to
                    WeeklyChestReward.MainFreezeReward(freezesAdded = 1)
            }
        } else {
            profile to WeeklyChestReward.XpReward(xp = XpRankEngine.WEEKLY_CHEST_XP)
        }

        return ChestClaimResult(
            updatedCycle = cycle.copy(
                chestState = cycle.chestState.copy(isClaimed = true),
            ),
            updatedProfile = updatedProfile,
            didClaim = true,
            reward = reward,
        )
    }

    /**
     * Looks up the display title for a quest [type] from the internal pool.
     */
    fun titleForQuestType(type: String): String =
        HIDDEN_POOL.firstOrNull { it.type == type }?.title ?: type

    companion object {
        const val BOOSTER_DURATION_HOURS = 24
        const val BOOSTER_DURATION_MS = 24L * 60L * 60L * 1_000L

        private val HIDDEN_POOL: List<QuestTemplate> = listOf(
            // BRONZE tier
            QuestTemplate(
                type = "BRONZE_TASKS_5",
                tier = QuestTier.BRONZE,
                target = 5,
                title = "Complete 5 Today tasks",
            ),
            QuestTemplate(
                type = "BRONZE_STUDY_60M",
                tier = QuestTier.BRONZE,
                target = 60,
                title = "Log 60 minutes of focused study",
            ),
            QuestTemplate(
                type = "BRONZE_EXAM_STAGES_2",
                tier = QuestTier.BRONZE,
                target = 2,
                title = "Finish 2 exam chapter stages",
            ),
            QuestTemplate(
                type = "BRONZE_ROUTINES_2D",
                tier = QuestTier.BRONZE,
                target = 2,
                title = "Complete all routines on 2 days",
            ),

            // SILVER tier
            QuestTemplate(
                type = "SILVER_TASKS_15",
                tier = QuestTier.SILVER,
                target = 15,
                title = "Complete 15 tasks across Today or Projects",
            ),
            QuestTemplate(
                type = "SILVER_STUDY_180M",
                tier = QuestTier.SILVER,
                target = 180,
                title = "Log 3 hours of focused study",
            ),
            QuestTemplate(
                type = "SILVER_SPARK_DAYS_3",
                tier = QuestTier.SILVER,
                target = 3,
                title = "Reach Spark streak on 3 days",
            ),
            QuestTemplate(
                type = "SILVER_EXAM_STAGES_6",
                tier = QuestTier.SILVER,
                target = 6,
                title = "Finish 6 exam chapter stages",
            ),

            // GOLD tier
            QuestTemplate(
                type = "GOLD_BLAZE_DAYS_3",
                tier = QuestTier.GOLD,
                target = 3,
                title = "Ignite Blaze on 3 days",
            ),
            QuestTemplate(
                type = "GOLD_STUDY_360M",
                tier = QuestTier.GOLD,
                target = 360,
                title = "Log 6 hours of focused study",
            ),
            QuestTemplate(
                type = "GOLD_TASKS_25",
                tier = QuestTier.GOLD,
                target = 25,
                title = "Complete 25 tasks this week",
            ),
            QuestTemplate(
                type = "GOLD_PROJECT_CLEAR_1",
                tier = QuestTier.GOLD,
                target = 1,
                title = "Clear 1 full project",
            ),
        )
    }
}
