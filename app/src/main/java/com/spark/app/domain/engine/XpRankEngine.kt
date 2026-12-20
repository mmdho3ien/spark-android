package com.spark.app.domain.engine

import com.spark.app.domain.model.ExamStage
import com.spark.app.domain.model.QuestTier
import com.spark.app.domain.model.TaskSize
import com.spark.app.domain.model.UserProfile
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Breakdown of an XP award after applying optional Blaze (+50%) and 2x XP Booster multipliers.
 */
data class XpCalculation(
    val baseXp: Int,
    val blazeBonusXp: Int,
    val boosterBonusXp: Int,
    val totalXp: Int,
)

/**
 * Snapshot of a user's current position on Spark's linear escalating Rank ladder.
 */
data class RankInfo(
    val rank: Int,
    val title: String,
    val totalXp: Long,
    val currentRankFloorXp: Long,
    val nextRankThresholdXp: Long,
    val progressFraction: Float,
    val xpToNextRank: Long,
)

/**
 * Emitted when an XP award advances the user to a higher rank.
 */
data class RankUpEvent(
    val previousRank: Int,
    val newRank: Int,
    val newTitle: String,
)

/**
 * Result of applying an XP award to [UserProfile].
 */
data class XpAwardResult(
    val updatedProfile: UserProfile,
    val xpAdded: Long,
    val rankInfo: RankInfo,
    val rankUpEvent: RankUpEvent?,
)

/**
 * Pure domain engine calculating XP awards across all Spark pillars,
 * applying Blaze (+50%) and 2x XP Booster multipliers, and evaluating the Rank ladder.
 */
@Singleton
class XpRankEngine @Inject constructor() {

    /**
     * Base XP for a completed Study Focus Timer session (`1 XP / min`, plus `+25%` Deep Focus Bonus).
     */
    fun studySessionBaseXp(durationMinutes: Int, deepFocusEarned: Boolean): Int {
        val safeMinutes = durationMinutes.coerceAtLeast(0)
        if (safeMinutes == 0) return 0
        val base = safeMinutes * BASE_XP_PER_STUDY_MINUTE
        return if (deepFocusEarned) {
            (base * (1.0 + DEEP_FOCUS_BONUS_RATE)).roundToInt()
        } else {
            base
        }
    }

    /**
     * Base XP for completing a sized task (`S = +15`, `M = +40`, `L = +90`).
     */
    fun taskBaseXp(size: TaskSize): Int = when (size) {
        TaskSize.S -> TASK_S_XP
        TaskSize.M -> TASK_M_XP
        TaskSize.L -> TASK_L_XP
    }

    /**
     * Base XP for clearing the final task of a Project (`+150`).
     */
    fun projectClearBaseXp(): Int = PROJECT_CLEAR_XP

    /**
     * Base XP for logging an exam score (`18-20 = +120`, `14-17 = +75`, `1-13 = +30`).
     */
    fun examScoreBaseXp(score: Int): Int = when (score) {
        in 18..20 -> EXAM_SCORE_HIGH_XP
        in 14..17 -> EXAM_SCORE_MEDIUM_XP
        in 1..13 -> EXAM_SCORE_CLOSURE_XP
        else -> 0
    }

    /**
     * Base XP for completing an Exam chapter stage (`READ`, `PRACTICE`, `REVIEW`).
     */
    fun examStageBaseXp(stage: ExamStage): Int = when (stage) {
        ExamStage.READ,
        ExamStage.PRACTICE,
        ExamStage.REVIEW,
        -> EXAM_STAGE_XP
    }

    /**
     * Base XP for completing a Weekly Quest tier.
     */
    fun weeklyQuestBaseXp(tier: QuestTier): Int = when (tier) {
        QuestTier.BRONZE -> QUEST_BRONZE_XP
        QuestTier.SILVER -> QUEST_SILVER_XP
        QuestTier.GOLD -> QUEST_GOLD_XP
    }

    /**
     * Base XP when the Weekly Reward Chest rolls an XP payout.
     */
    fun weeklyChestBaseXp(): Int = WEEKLY_CHEST_XP

    /**
     * Returns true if the user currently has an active 24-Hour 2x XP Booster.
     */
    fun isXpBoosterActive(profile: UserProfile, nowEpochMs: Long): Boolean {
        val expiresAt = profile.xpBoosterExpiresAtEpochMs ?: return false
        return nowEpochMs < expiresAt
    }

    /**
     * Applies Blaze `+50%` daily XP bonus and active `2x XP Booster` multiplier to [baseXp].
     */
    fun calculateXp(
        baseXp: Int,
        isBlazeActive: Boolean,
        isBoosterActive: Boolean,
    ): XpCalculation {
        val safeBase = baseXp.coerceAtLeast(0)
        if (safeBase == 0) {
            return XpCalculation(baseXp = 0, blazeBonusXp = 0, boosterBonusXp = 0, totalXp = 0)
        }
        val blazeBonus = if (isBlazeActive) (safeBase * BLAZE_XP_BONUS_RATE).roundToInt() else 0
        val afterBlaze = safeBase + blazeBonus
        val boosterBonus = if (isBoosterActive) afterBlaze else 0
        return XpCalculation(
            baseXp = safeBase,
            blazeBonusXp = blazeBonus,
            boosterBonusXp = boosterBonus,
            totalXp = afterBlaze + boosterBonus,
        )
    }

    /**
     * Convenience overload checking [UserProfile.xpBoosterExpiresAtEpochMs] against [nowEpochMs].
     */
    fun calculateXp(
        baseXp: Int,
        profile: UserProfile,
        isBlazeActive: Boolean,
        nowEpochMs: Long,
    ): XpCalculation = calculateXp(
        baseXp = baseXp,
        isBlazeActive = isBlazeActive,
        isBoosterActive = isXpBoosterActive(profile, nowEpochMs),
    )

    /**
     * Resolves the user's current Rank, title, and progress toward the next rank from [totalXp].
     */
    fun getRankInfo(totalXp: Long): RankInfo {
        val safeXp = totalXp.coerceAtLeast(0L)

        // Check named ladder ranks 1..10
        for (index in NAMED_RANKS.indices) {
            val current = NAMED_RANKS[index]
            val nextFloor = if (index + 1 < NAMED_RANKS.size) {
                NAMED_RANKS[index + 1].minXp
            } else {
                current.minXp + APEX_CONTINUATION_STEP_XP
            }

            if (safeXp < nextFloor) {
                val span = (nextFloor - current.minXp).coerceAtLeast(1L)
                val progress = ((safeXp - current.minXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                return RankInfo(
                    rank = current.rank,
                    title = current.title,
                    totalXp = safeXp,
                    currentRankFloorXp = current.minXp,
                    nextRankThresholdXp = nextFloor,
                    progressFraction = progress,
                    xpToNextRank = (nextFloor - safeXp).coerceAtLeast(0L),
                )
            }
        }

        // Open-ended linear scaling beyond Rank 10 (Apex II, Apex III, ...)
        val lastNamed = NAMED_RANKS.last()
        val extraXp = safeXp - lastNamed.minXp
        val extraTiers = (extraXp / APEX_CONTINUATION_STEP_XP).toInt()
        val rank = lastNamed.rank + extraTiers
        val floorXp = lastNamed.minXp + extraTiers * APEX_CONTINUATION_STEP_XP
        val nextFloorXp = floorXp + APEX_CONTINUATION_STEP_XP
        val progress = ((safeXp - floorXp).toFloat() / APEX_CONTINUATION_STEP_XP.toFloat()).coerceIn(0f, 1f)
        val title = if (extraTiers == 0) lastNamed.title else "${lastNamed.title} +$extraTiers"

        return RankInfo(
            rank = rank,
            title = title,
            totalXp = safeXp,
            currentRankFloorXp = floorXp,
            nextRankThresholdXp = nextFloorXp,
            progressFraction = progress,
            xpToNextRank = (nextFloorXp - safeXp).coerceAtLeast(0L),
        )
    }

    /**
     * Applies [xpToAdd] to [profile], updates `xp` and `rank`, and returns a [RankUpEvent]
     * if the user crossed one or more rank boundaries.
     */
    fun applyXp(
        profile: UserProfile,
        xpToAdd: Long,
    ): XpAwardResult {
        val safeDelta = xpToAdd.coerceAtLeast(0L)
        val previousRank = getRankInfo(profile.xp).rank.coerceAtLeast(profile.rank)
        val newTotalXp = profile.xp + safeDelta
        val newRankInfo = getRankInfo(newTotalXp)
        val rankUpEvent = if (newRankInfo.rank > previousRank) {
            RankUpEvent(
                previousRank = previousRank,
                newRank = newRankInfo.rank,
                newTitle = newRankInfo.title,
            )
        } else {
            null
        }

        return XpAwardResult(
            updatedProfile = profile.copy(
                xp = newTotalXp,
                rank = newRankInfo.rank,
            ),
            xpAdded = safeDelta,
            rankInfo = newRankInfo,
            rankUpEvent = rankUpEvent,
        )
    }

    private data class RankTier(
        val rank: Int,
        val title: String,
        val minXp: Long,
    )

    companion object {
        const val BASE_XP_PER_STUDY_MINUTE = 1
        const val DEEP_FOCUS_BONUS_RATE = 0.25
        const val BLAZE_XP_BONUS_RATE = 0.50

        const val TASK_S_XP = 15
        const val TASK_M_XP = 40
        const val TASK_L_XP = 90
        const val PROJECT_CLEAR_XP = 150

        const val EXAM_SCORE_HIGH_XP = 120
        const val EXAM_SCORE_MEDIUM_XP = 75
        const val EXAM_SCORE_CLOSURE_XP = 30
        const val EXAM_STAGE_XP = 20

        const val QUEST_BRONZE_XP = 50
        const val QUEST_SILVER_XP = 100
        const val QUEST_GOLD_XP = 175
        const val WEEKLY_CHEST_XP = 200

        const val APEX_CONTINUATION_STEP_XP = 4_000L

        private val NAMED_RANKS: List<RankTier> = listOf(
            RankTier(rank = 1, title = "Novice", minXp = 0L),
            RankTier(rank = 2, title = "Igniter", minXp = 500L),
            RankTier(rank = 3, title = "Sparkbearer", minXp = 1_250L),
            RankTier(rank = 4, title = "Vanguard", minXp = 2_250L),
            RankTier(rank = 5, title = "Blazewalker", minXp = 3_500L),
            RankTier(rank = 6, title = "Architect", minXp = 5_000L),
            RankTier(rank = 7, title = "Luminary", minXp = 7_000L),
            RankTier(rank = 8, title = "Ascendant", minXp = 9_500L),
            RankTier(rank = 9, title = "Sovereign", minXp = 12_500L),
            RankTier(rank = 10, title = "Apex", minXp = 16_000L),
        )
    }
}
