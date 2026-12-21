package com.spark.app.core.celebration

import androidx.compose.runtime.Immutable
import com.spark.app.domain.engine.WeeklyChestReward
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.AchievementCategory
import java.util.concurrent.atomic.AtomicLong

private val celebrationIdGenerator = AtomicLong(1L)

internal fun nextCelebrationId(): Long = celebrationIdGenerator.getAndIncrement()

/**
 * High-impact in-window celebration events queued across Spark features (T6.3).
 */
@Immutable
sealed interface CelebrationEvent {
    val id: Long

    @Immutable
    data class RankUp(
        val previousRank: Int,
        val newRank: Int,
        val newTitle: String,
        val xpAdded: Long? = null,
        override val id: Long = nextCelebrationId(),
    ) : CelebrationEvent

    @Immutable
    data class AchievementLevelUp(
        val category: AchievementCategory,
        val title: String,
        val previousLevel: Int,
        val newLevel: Int,
        val xpAwarded: Int,
        override val id: Long = nextCelebrationId(),
    ) : CelebrationEvent

    @Immutable
    data class ProjectClear(
        val projectTitle: String,
        val bonusXp: Int = XpRankEngine.PROJECT_CLEAR_XP,
        val totalXpEarned: Long,
        override val id: Long = nextCelebrationId(),
    ) : CelebrationEvent

    @Immutable
    data class WeeklyChest(
        val reward: WeeklyChestReward,
        val xpApplied: Long = 0L,
        override val id: Long = nextCelebrationId(),
    ) : CelebrationEvent
}
