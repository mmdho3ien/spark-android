package com.spark.app.domain.engine

import com.spark.app.domain.model.ExamStage
import com.spark.app.domain.model.QuestTier
import com.spark.app.domain.model.TaskSize
import com.spark.app.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class XpRankEngineTest {

    private val engine = XpRankEngine()

    @Test
    fun `base XP formulas match PRD values across all pillars`() {
        // Study timer: base + 25% Deep Focus
        assertEquals(60, engine.studySessionBaseXp(durationMinutes = 60, deepFocusEarned = false))
        assertEquals(75, engine.studySessionBaseXp(durationMinutes = 60, deepFocusEarned = true))

        // Tasks S / M / L
        assertEquals(15, engine.taskBaseXp(TaskSize.S))
        assertEquals(40, engine.taskBaseXp(TaskSize.M))
        assertEquals(90, engine.taskBaseXp(TaskSize.L))

        // Project Clear
        assertEquals(150, engine.projectClearBaseXp())

        // Exam Scores 1..20
        assertEquals(120, engine.examScoreBaseXp(20))
        assertEquals(120, engine.examScoreBaseXp(18))
        assertEquals(75, engine.examScoreBaseXp(17))
        assertEquals(75, engine.examScoreBaseXp(14))
        assertEquals(30, engine.examScoreBaseXp(13))
        assertEquals(30, engine.examScoreBaseXp(1))
        assertEquals(0, engine.examScoreBaseXp(0))

        // Exam Stages & Weekly Quests
        assertEquals(20, engine.examStageBaseXp(ExamStage.READ))
        assertEquals(20, engine.examStageBaseXp(ExamStage.PRACTICE))
        assertEquals(20, engine.examStageBaseXp(ExamStage.REVIEW))
        assertEquals(50, engine.weeklyQuestBaseXp(QuestTier.BRONZE))
        assertEquals(100, engine.weeklyQuestBaseXp(QuestTier.SILVER))
        assertEquals(175, engine.weeklyQuestBaseXp(QuestTier.GOLD))
    }

    @Test
    fun `applies blaze 50 percent bonus and active 2x XP booster accurately`() {
        val nowMs = 1_000_000L
        val activeProfile = UserProfile(xpBoosterExpiresAtEpochMs = nowMs + 60_000L)
        val expiredProfile = UserProfile(xpBoosterExpiresAtEpochMs = nowMs)

        assertTrue(engine.isXpBoosterActive(activeProfile, nowMs))
        assertFalse(engine.isXpBoosterActive(expiredProfile, nowMs))

        // Base only
        val baseOnly = engine.calculateXp(100, expiredProfile, isBlazeActive = false, nowEpochMs = nowMs)
        assertEquals(100, baseOnly.totalXp)

        // Blaze (+50%) only
        val blazeOnly = engine.calculateXp(100, expiredProfile, isBlazeActive = true, nowEpochMs = nowMs)
        assertEquals(50, blazeOnly.blazeBonusXp)
        assertEquals(0, blazeOnly.boosterBonusXp)
        assertEquals(150, blazeOnly.totalXp)

        // 2x Booster only
        val boosterOnly = engine.calculateXp(100, activeProfile, isBlazeActive = false, nowEpochMs = nowMs)
        assertEquals(0, boosterOnly.blazeBonusXp)
        assertEquals(100, boosterOnly.boosterBonusXp)
        assertEquals(200, boosterOnly.totalXp)

        // Blaze (+50%) + 2x Booster stacked: 100 -> 150 -> 300
        val both = engine.calculateXp(100, activeProfile, isBlazeActive = true, nowEpochMs = nowMs)
        assertEquals(50, both.blazeBonusXp)
        assertEquals(150, both.boosterBonusXp)
        assertEquals(300, both.totalXp)
    }

    @Test
    fun `rank ladder escalates linearly and emits rank-up events`() {
        val novice = engine.getRankInfo(0L)
        assertEquals(1, novice.rank)
        assertEquals("Novice", novice.title)
        assertEquals(0f, novice.progressFraction, 0.0001f)
        assertEquals(500L, novice.xpToNextRank)

        val halfNovice = engine.getRankInfo(250L)
        assertEquals(1, halfNovice.rank)
        assertEquals(0.5f, halfNovice.progressFraction, 0.0001f)

        val igniter = engine.getRankInfo(500L)
        assertEquals(2, igniter.rank)
        assertEquals("Igniter", igniter.title)

        // Apply XP without rank up
        val noRankUp = engine.applyXp(UserProfile(xp = 100L, rank = 1), xpToAdd = 200L)
        assertNull(noRankUp.rankUpEvent)
        assertEquals(300L, noRankUp.updatedProfile.xp)
        assertEquals(1, noRankUp.updatedProfile.rank)

        // Apply XP causing multi-rank jump (Novice -> Vanguard)
        val multiJump = engine.applyXp(UserProfile(xp = 100L, rank = 1), xpToAdd = 2_200L)
        assertNotNull(multiJump.rankUpEvent)
        assertEquals(1, multiJump.rankUpEvent?.previousRank)
        assertEquals(4, multiJump.rankUpEvent?.newRank)
        assertEquals("Vanguard", multiJump.rankUpEvent?.newTitle)
        assertEquals(4, multiJump.updatedProfile.rank)

        // Beyond Apex scales cleanly without overflow
        val beyondApex = engine.getRankInfo(20_500L)
        assertEquals(11, beyondApex.rank)
        assertEquals("Apex +1", beyondApex.title)
    }
}
