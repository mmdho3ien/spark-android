package com.spark.app.domain.engine

import com.spark.app.domain.model.Achievement
import com.spark.app.domain.model.AchievementCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementEngineTest {

    private val engine = AchievementEngine()

    @Test
    fun `all 8 PRD categories are initialized Day 1 with 8 escalating thresholds and XP rewards`() {
        val initial = engine.initialAchievements()
        assertEquals(8, initial.size)
        assertEquals(AchievementCategory.entries.toSet(), initial.map { it.category }.toSet())

        AchievementCategory.entries.forEach { category ->
            val def = engine.definitionFor(category)
            assertEquals(8, def.levelThresholds.size)
            assertEquals(8, def.levelXpRewards.size)
            for (i in 1 until 8) {
                assertTrue("Thresholds must strictly escalate for $category", def.levelThresholds[i] > def.levelThresholds[i - 1])
                assertTrue("XP rewards must strictly escalate for $category", def.levelXpRewards[i] > def.levelXpRewards[i - 1])
            }
        }
    }

    @Test
    fun `multi-level jump sums escalating XP across all newly crossed levels`() {
        val achievement = Achievement(
            id = "study_hours",
            category = AchievementCategory.STUDY_HOURS,
            currentLevel = 0,
            currentProgress = 0L,
        )
        // STUDY_HOURS thresholds: 2, 10, 25, 50, ...
        // Progress = 30 crosses Levels 1, 2, and 3 -> 50 + 100 + 175 = 325 XP
        val result = engine.evaluateProgress(achievement, newProgress = 30L)
        assertEquals(3, result.updatedAchievement.currentLevel)
        assertEquals(30L, result.updatedAchievement.currentProgress)
        assertEquals(50 + 100 + 175, result.xpAwarded)
        assertNotNull(result.levelUpEvent)
        assertEquals(0, result.levelUpEvent?.previousLevel)
        assertEquals(3, result.levelUpEvent?.newLevel)
        assertEquals(3, result.levelUpEvent?.levelsGained)
    }

    @Test
    fun `caps at level 8 and never downgrades on lower progress`() {
        val achievement = Achievement(
            id = "tasks_completed",
            category = AchievementCategory.TASKS_COMPLETED,
            currentLevel = 0,
            currentProgress = 0L,
        )
        val maxed = engine.evaluateProgress(achievement, newProgress = 50_000L)
        assertEquals(Achievement.MAX_LEVEL, maxed.updatedAchievement.currentLevel)
        assertEquals(AchievementEngine.DEFAULT_LEVEL_XP_REWARDS.sum(), maxed.xpAwarded)
        assertEquals(1f, engine.progressFractionToNextLevel(maxed.updatedAchievement), 0.0001f)

        // Subsequent progress beyond Level 8 yields 0 XP and no event
        val extra = engine.evaluateProgress(maxed.updatedAchievement, newProgress = 60_000L)
        assertEquals(0, extra.xpAwarded)
        assertNull(extra.levelUpEvent)

        // Lower progress never downgrades level or progress
        val lower = engine.evaluateProgress(maxed.updatedAchievement, newProgress = 10L)
        assertEquals(Achievement.MAX_LEVEL, lower.updatedAchievement.currentLevel)
        assertEquals(50_000L, lower.updatedAchievement.currentProgress)
        assertEquals(0, lower.xpAwarded)
        assertNull(lower.levelUpEvent)
    }
}
