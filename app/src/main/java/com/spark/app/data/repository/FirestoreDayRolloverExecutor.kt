package com.spark.app.data.repository

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.remote.FirestoreCollections
import com.spark.app.data.remote.dto.DailyLogDto
import com.spark.app.data.remote.dto.ExamDto
import com.spark.app.data.remote.dto.RoutineDto
import com.spark.app.data.remote.dto.UserProfileDto
import com.spark.app.data.remote.dto.WeeklyQuestCycleDto
import com.spark.app.data.remote.getOfflineSafe
import com.spark.app.data.remote.mapper.toDomain
import com.spark.app.data.remote.mapper.toDto
import com.spark.app.domain.engine.DayRolloverCoordinator
import com.spark.app.domain.engine.DayRolloverInput
import com.spark.app.domain.engine.DayRolloverPlan
import com.spark.app.domain.engine.WeeklyQuestEngine
import com.spark.app.domain.model.ExamStatus
import com.spark.app.domain.repository.DayRolloverExecutor
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Firestore atomic `WriteBatch` executor for [DayRolloverCoordinator].
 *
 * Reads the user's current profile, closed-day logs, routines, upcoming exams, and current
 * week's quest cycle using offline-safe cache fallback, delegates all rollover logic to the
 * pure [DayRolloverCoordinator], and commits every state transition in offline-safe atomic
 * `WriteBatch` chunks (staying under Firestore's 500-operation per-batch limit).
 */
@Singleton
class FirestoreDayRolloverExecutor @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val clockProvider: ClockProvider,
    private val coordinator: DayRolloverCoordinator,
    private val weeklyQuestEngine: WeeklyQuestEngine,
) : DayRolloverExecutor {

    override suspend fun executeIfNeeded(uid: String): DayRolloverPlan? {
        val userRef = FirestoreCollections.userDoc(firestore, uid)
        val userSnapshot = userRef.getOfflineSafe()
        if (userSnapshot == null || !userSnapshot.exists()) return null

        val profile = userSnapshot.toObject(UserProfileDto::class.java)
            ?.toDomain(uid = userSnapshot.id)
            ?: return null

        val today = clockProvider.today()
        val lastRollover = profile.lastRolloverDate
        if (lastRollover != null && !lastRollover.isBefore(today)) {
            return DayRolloverPlan.noOp(profile)
        }

        val dailyLogsByDate = if (lastRollover != null) {
            FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.DAILY_LOGS)
                .whereGreaterThanOrEqualTo("date", lastRollover.toString())
                .whereLessThan("date", today.toString())
                .getOfflineSafe()
                ?.documents
                ?.mapNotNull { doc ->
                    doc.toObject(DailyLogDto::class.java)?.toDomain(documentId = doc.id)
                }
                ?.associateBy { it.date }
                .orEmpty()
        } else {
            emptyMap()
        }

        val routines = FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.ROUTINES)
            .getOfflineSafe()
            ?.documents
            ?.mapNotNull { doc ->
                doc.toObject(RoutineDto::class.java)?.toDomain(id = doc.id)
            }
            .orEmpty()

        val upcomingExams = FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.EXAMS)
            .whereEqualTo("status", ExamStatus.UPCOMING.name)
            .getOfflineSafe()
            ?.documents
            ?.mapNotNull { doc ->
                doc.toObject(ExamDto::class.java)?.toDomain(id = doc.id)
            }
            .orEmpty()

        val currentMonday = weeklyQuestEngine.weekStartFor(today)
        val currentWeekDoc = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.WEEKLY_QUESTS,
        )
            .document(currentMonday.toString())
            .getOfflineSafe()
        val currentWeekCycle = if (currentWeekDoc != null && currentWeekDoc.exists()) {
            currentWeekDoc.toObject(WeeklyQuestCycleDto::class.java)
                ?.toDomain(documentId = currentWeekDoc.id)
        } else {
            null
        }

        val plan = coordinator.planRollover(
            DayRolloverInput(
                today = today,
                profile = profile,
                dailyLogsByDate = dailyLogsByDate,
                routines = routines,
                exams = upcomingExams,
                currentWeekCycle = currentWeekCycle,
            ),
        )

        if (!plan.didRollover) {
            return plan
        }

        // Build all writes with userRef last so `lastRolloverDate` commits in the final batch.
        val writes = mutableListOf<Pair<DocumentReference, Any>>()

        val dailyLogsCollection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.DAILY_LOGS,
        )
        plan.updatedDailyLogs.forEach { log ->
            writes += dailyLogsCollection.document(log.date.toString()) to log.toDto()
        }

        val routinesCollection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.ROUTINES,
        )
        plan.updatedRoutines.forEach { routine ->
            writes += routinesCollection.document(routine.id) to routine.toDto()
        }

        val examsCollection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.EXAMS,
        )
        plan.updatedExams.forEach { exam ->
            writes += examsCollection.document(exam.id) to exam.toDto()
        }

        plan.newWeeklyQuestCycle?.let { cycle ->
            val weeklyQuestsCollection = FirestoreCollections.userSubcollection(
                firestore,
                uid,
                FirestoreCollections.WEEKLY_QUESTS,
            )
            writes += weeklyQuestsCollection.document(cycle.weekStartDate.toString()) to cycle.toDto()
        }

        writes += userRef to plan.updatedProfile.toDto()

        // Enqueues atomic batch(es) into local Firestore cache immediately;
        // syncs automatically when online without blocking offline launches.
        writes.chunked(MAX_BATCH_OPS).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { (docRef, payload) ->
                batch.set(docRef, payload, SetOptions.merge())
            }
            batch.commit()
        }
        return plan
    }

    companion object {
        // Stay comfortably below Firestore's 500-operation per-WriteBatch ceiling.
        private const val MAX_BATCH_OPS = 450
    }
}
