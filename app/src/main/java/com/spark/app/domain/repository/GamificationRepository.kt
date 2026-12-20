package com.spark.app.domain.repository

import com.spark.app.domain.model.Achievement
import com.spark.app.domain.model.WeeklyQuestCycle
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface GamificationRepository {
    fun observeWeeklyQuestCycle(uid: String, weekStartDate: LocalDate): Flow<WeeklyQuestCycle?>
    suspend fun upsertWeeklyQuestCycle(uid: String, cycle: WeeklyQuestCycle)

    fun observeAchievements(uid: String): Flow<List<Achievement>>
    suspend fun upsertAchievement(uid: String, achievement: Achievement)
}
