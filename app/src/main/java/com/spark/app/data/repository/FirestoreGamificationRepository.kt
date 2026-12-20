package com.spark.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.spark.app.data.remote.FirestoreCollections
import com.spark.app.data.remote.dto.AchievementDto
import com.spark.app.data.remote.dto.WeeklyQuestCycleDto
import com.spark.app.data.remote.mapper.toDomain
import com.spark.app.data.remote.mapper.toDto
import com.spark.app.data.remote.observeDocument
import com.spark.app.data.remote.observeList
import com.spark.app.domain.model.Achievement
import com.spark.app.domain.model.WeeklyQuestCycle
import com.spark.app.domain.repository.GamificationRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreGamificationRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : GamificationRepository {

    override fun observeWeeklyQuestCycle(
        uid: String,
        weekStartDate: LocalDate,
    ): Flow<WeeklyQuestCycle?> =
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.WEEKLY_QUESTS)
            .document(weekStartDate.toString())
            .observeDocument { snapshot ->
                snapshot.toObject(WeeklyQuestCycleDto::class.java)
                    ?.toDomain(documentId = snapshot.id)
            }

    override suspend fun upsertWeeklyQuestCycle(uid: String, cycle: WeeklyQuestCycle) {
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.WEEKLY_QUESTS)
            .document(cycle.weekStartDate.toString())
            .set(cycle.toDto(), SetOptions.merge())
    }

    override fun observeAchievements(uid: String): Flow<List<Achievement>> =
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.ACHIEVEMENTS)
            .observeList { snapshot ->
                snapshot.toObject(AchievementDto::class.java)?.toDomain(id = snapshot.id)
            }

    override suspend fun upsertAchievement(uid: String, achievement: Achievement) {
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.ACHIEVEMENTS)
            .document(achievement.id)
            .set(achievement.toDto(), SetOptions.merge())
    }
}
