package com.spark.app.domain.engine

import com.spark.app.domain.model.QuestTier
import com.spark.app.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeeklyQuestEngineTest {

    private val engine = WeeklyQuestEngine()

    @Test
    fun `deterministic Monday draw returns 1 Bronze, 1 Silver, and 1 Gold quest`() {
        val wednesday = LocalDate.of(2026, 12, 16)
        val expectedMonday = LocalDate.of(2026, 12, 14)

        val cycleA = engine.drawWeeklyCycle(wednesday)
        val cycleB = engine.drawWeeklyCycle(expectedMonday)

        assertEquals(expectedMonday, cycleA.weekStartDate)
        assertEquals(cycleA, cycleB)
        assertEquals(3, cycleA.quests.size)
        assertEquals(
            listOf(QuestTier.BRONZE, QuestTier.SILVER, QuestTier.GOLD),
            cycleA.quests.map { it.tier },
        )
        assertFalse(cycleA.chestState.isUnlocked)
        assertFalse(cycleA.chestState.isClaimed)
        assertFalse(cycleA.chestState.rerollUsed)
    }

    @Test
    fun `1x weekly reroll replaces incomplete quest with non-duplicate from same tier and blocks second reroll`() {
        val cycle = engine.drawWeeklyCycle(LocalDate.of(2026, 12, 14))
        val silverQuest = cycle.quests.first { it.tier == QuestTier.SILVER }

        val firstReroll = engine.rerollQuest(cycle, silverQuest.id)
        assertTrue(firstReroll.didReroll)
        assertTrue(firstReroll.updatedCycle.chestState.rerollUsed)
        assertNotNull(firstReroll.newQuest)
        assertEquals(QuestTier.SILVER, firstReroll.newQuest?.tier)
        assertNotEquals(silverQuest.type, firstReroll.newQuest?.type)
        assertTrue(firstReroll.newQuest!!.isRerolled)

        // Second reroll in the same week must be rejected
        val bronzeQuest = firstReroll.updatedCycle.quests.first { it.tier == QuestTier.BRONZE }
        val secondReroll = engine.rerollQuest(firstReroll.updatedCycle, bronzeQuest.id)
        assertFalse(secondReroll.didReroll)
        assertEquals(firstReroll.updatedCycle, secondReroll.updatedCycle)
    }

    @Test
    fun `completing all 3 quests unlocks reward chest`() {
        var cycle = engine.drawWeeklyCycle(LocalDate.of(2026, 12, 14))
        val q0 = cycle.quests[0]
        val q1 = cycle.quests[1]
        val q2 = cycle.quests[2]

        val p0 = engine.recordProgress(cycle, q0.type, q0.target)
        assertEquals(1, p0.newlyCompletedQuests.size)
        assertFalse(p0.chestNewlyUnlocked)
        cycle = p0.updatedCycle

        val p1 = engine.recordProgress(cycle, q1.type, q1.target)
        assertFalse(p1.chestNewlyUnlocked)
        cycle = p1.updatedCycle

        val p2 = engine.recordProgress(cycle, q2.type, q2.target)
        assertTrue(p2.chestNewlyUnlocked)
        assertTrue(p2.updatedCycle.chestState.isUnlocked)
    }

    @Test
    fun `3 of 3 main freeze chest overflow automatically converts into 24h 2x XP booster`() {
        var cycle = engine.drawWeeklyCycle(LocalDate.of(2026, 12, 14))
        cycle.quests.forEach { quest ->
            cycle = engine.recordProgress(cycle, quest.type, quest.target).updatedCycle
        }
        assertTrue(cycle.chestState.isUnlocked)

        val nowMs = 1_700_000_000_000L
        val fullWalletProfile = UserProfile(uid = "u1", mainFreezes = 3)

        val overflowClaim = engine.claimRewardChest(
            cycle = cycle,
            profile = fullWalletProfile,
            nowEpochMs = nowMs,
            forceFreezeRoll = true,
        )

        assertTrue(overflowClaim.didClaim)
        assertTrue(overflowClaim.updatedCycle.chestState.isClaimed)
        assertEquals(3, overflowClaim.updatedProfile.mainFreezes)

        val reward = overflowClaim.reward as? WeeklyChestReward.XpBoosterOverflowReward
        assertNotNull(reward)
        assertEquals(24, reward?.durationHours)
        assertEquals(nowMs + WeeklyQuestEngine.BOOSTER_DURATION_MS, reward?.expiresAtEpochMs)
        assertEquals(reward?.expiresAtEpochMs, overflowClaim.updatedProfile.xpBoosterExpiresAtEpochMs)

        // Claiming a second time is a no-op
        val doubleClaim = engine.claimRewardChest(
            cycle = overflowClaim.updatedCycle,
            profile = overflowClaim.updatedProfile,
            nowEpochMs = nowMs,
            forceFreezeRoll = true,
        )
        assertFalse(doubleClaim.didClaim)
        assertNull(doubleClaim.reward)
    }

    @Test
    fun `chest adds main freeze when wallet is below 3 and grants XP on XP roll`() {
        var cycle = engine.drawWeeklyCycle(LocalDate.of(2026, 12, 14))
        cycle.quests.forEach { quest ->
            cycle = engine.recordProgress(cycle, quest.type, quest.target).updatedCycle
        }

        val freezeClaim = engine.claimRewardChest(
            cycle = cycle,
            profile = UserProfile(uid = "u1", mainFreezes = 1),
            nowEpochMs = 1_000L,
            forceFreezeRoll = true,
        )
        assertTrue(freezeClaim.didClaim)
        assertEquals(2, freezeClaim.updatedProfile.mainFreezes)
        assertEquals(WeeklyChestReward.MainFreezeReward(1), freezeClaim.reward)

        val xpClaim = engine.claimRewardChest(
            cycle = cycle,
            profile = UserProfile(uid = "u1", mainFreezes = 3),
            nowEpochMs = 1_000L,
            forceFreezeRoll = false,
        )
        assertTrue(xpClaim.didClaim)
        assertEquals(WeeklyChestReward.XpReward(XpRankEngine.WEEKLY_CHEST_XP), xpClaim.reward)
    }
}
