package com.spark.app.core.celebration

import android.view.View
import com.spark.app.core.feedback.FeedbackController
import com.spark.app.domain.engine.WeeklyChestReward
import com.spark.app.domain.model.AchievementCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CelebrationDispatcherTest {

    @Test
    fun `queues multiple simultaneous unlocks in strict FIFO order without dropping any`() {
        val feedback = RecordingCelebrationFeedback()
        val dispatcher = DefaultCelebrationDispatcher(feedbackController = feedback)

        val projectClear = CelebrationEvent.ProjectClear(
            projectTitle = "Portfolio Launch",
            bonusXp = 150,
            totalXpEarned = 240L,
        )
        val achievement = CelebrationEvent.AchievementLevelUp(
            category = AchievementCategory.PROJECTS_CLEARED,
            title = "Finisher",
            previousLevel = 0,
            newLevel = 1,
            xpAwarded = 50,
        )
        val rankUp = CelebrationEvent.RankUp(
            previousRank = 1,
            newRank = 2,
            newTitle = "Igniter",
            xpAdded = 290L,
        )

        dispatcher.enqueueAll(listOf(projectClear, achievement, rankUp))

        assertEquals(projectClear, dispatcher.state.value.activeEvent)
        assertEquals(2, dispatcher.state.value.remainingAfterActive)
        assertEquals(3, dispatcher.state.value.totalQueued)
        assertEquals(1, feedback.successCount)

        // Dismiss 1 -> advances to Achievement Level-Up & plays success feedback
        dispatcher.dismissCurrent()
        assertEquals(achievement, dispatcher.state.value.activeEvent)
        assertEquals(1, dispatcher.state.value.remainingAfterActive)
        assertEquals(2, feedback.successCount)

        // Dismiss 2 -> advances to Rank-Up & plays success feedback
        dispatcher.dismissCurrent()
        assertEquals(rankUp, dispatcher.state.value.activeEvent)
        assertEquals(0, dispatcher.state.value.remainingAfterActive)
        assertEquals(3, feedback.successCount)

        // Dismiss 3 -> queue empty, no extra success feedback
        dispatcher.dismissCurrent()
        assertNull(dispatcher.state.value.activeEvent)
        assertEquals(0, dispatcher.state.value.totalQueued)
        assertEquals(3, feedback.successCount)
    }

    @Test
    fun `enqueuing while a celebration is active appends behind it without interrupting or re-firing feedback`() {
        val feedback = RecordingCelebrationFeedback()
        val dispatcher = DefaultCelebrationDispatcher(feedbackController = feedback)

        val chestOverflow = CelebrationEvent.WeeklyChest(
            reward = WeeklyChestReward.XpBoosterOverflowReward(
                durationHours = 24,
                expiresAtEpochMs = 1_700_086_400_000L,
            ),
        )
        val rankUp = CelebrationEvent.RankUp(
            previousRank = 2,
            newRank = 3,
            newTitle = "Sparkbearer",
        )

        dispatcher.enqueue(chestOverflow)
        assertEquals(1, feedback.successCount)

        dispatcher.enqueue(rankUp)
        assertEquals(chestOverflow, dispatcher.state.value.activeEvent)
        assertEquals(1, dispatcher.state.value.remainingAfterActive)
        assertEquals(1, feedback.successCount)

        dispatcher.clear()
        assertNull(dispatcher.state.value.activeEvent)
        assertTrue(dispatcher.state.value.queue.isEmpty())
    }

    private class RecordingCelebrationFeedback : FeedbackController {
        var successCount = 0
            private set

        override fun performLightClick(view: View?) = Unit
        override fun performWheelTick(view: View?) = Unit
        override fun performSuccess(view: View?) {
            successCount += 1
        }
    }
}
