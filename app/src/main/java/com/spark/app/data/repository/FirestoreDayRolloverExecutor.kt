package com.spark.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.remote.FirestoreCollections
import com.spark.app.data.remote.dto.DailyLogDto
import com.spark.app.data.remote.dto.ExamDto
import com.spark.app.data.remote.dto.RoutineDto
import com.spark.app.data.remote.dto.UserProfileDto
import com.spark.app.data.remote.dto.WeeklyQuestCycleDto
import com.spark.app.data.remote.mapper.toDomain
import com.spark.app.data.remote.mapper.toDto
import com.spark.app.domain.engine.DayRolloverCoordinator
import com.spark.app.domain.engine.DayRolloverInput
import com.spark.app.domain.engine.DayRolloverPlan
import com.spark.app.domain.engine.WeeklyQuestEngine
import com.spark.app.domain.model.ExamStatus
import com.spark.app.domain.repository.DayRolloverExecutor
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Firestore atomic `WriteBatch` executor for [DayRolloverCoordinator].
 *
 * Reads the user's current profile, closed-day logs, routines, upcoming exams, and current
 * week's quest cycle, delegates all rollover logic to the pure [DayRolloverCoordinator],
 * and commits every state transition in a single offline-safe atomic `WriteBatch`.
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
        val userSnapshot = userRef.get().await()
        if (!userSnapshot.exists()) return null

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
                .get()
                .await()
                .documents
                .mapNotNull { doc ->
                    doc.toObject(DailyLogDto::class.java)?.toDomain(documentId = doc.id)
                }
                .associateBy { it.date }
        } else {
            emptyMap()
        }

        val routines = FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.ROUTINES)
            .get()
            .await()
            .documents
            .mapNotNull { doc ->
                doc.toObject(RoutineDto::class.java)?.toDomain(id = doc.id)
            }

        val upcomingExams = FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.EXAMS)
            .whereEqualTo("status", ExamStatus.UPCOMING.name)
            .get()
            .await()
            .documents
            .mapNotNull { doc ->
                doc.toObject(ExamDto::class.java)?.toDomain(id = doc.id)
            }

        val currentMonday = weeklyQuestEngine.weekStartFor(today)
        val currentWeekDoc = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.WEEKLY_QUESTS,
        )
            .document(currentMonday.toString())
            .get()
            .await()
        val currentWeekCycle = if (currentWeekDoc.exists()) {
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

        val batch = firestore.batch()
        batch.set(userRef, plan.updatedProfile.toDto(), SetOptions.merge())

        val dailyLogsCollection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.DAILY_LOGS,
        )
        plan.updatedDailyLogs.forEach { log ->
            batch.set(
                dailyLogsCollection.document(log.date.toString()),
                log.toDto(),
                SetOptions.merge(),
            )
        }

        val routinesCollection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.ROUTINES,
        )
        plan.updatedRoutines.forEach { routine ->
            batch.set(
                routinesCollection.document(routine.id),
                routine.toDto(),
                SetOptions.merge(),
            )
        }

        val examsCollection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.EXAMS,
        )
        plan.updatedExams.forEach { exam ->
            batch.set(
                examsCollection.document(exam.id),
                exam.toDto(),
                SetOptions.merge(),
            )
        }

        plan.newWeeklyQuestCycle?.let { cycle ->
            val weeklyQuestsCollection = FirestoreCollections.userSubcollection(
                firestore,
                uid,
                FirestoreCollections.WEEKLY_QUESTS,
            )
            batch.set(
                weeklyQuestsCollection.document(cycle.weekStartDate.toString()),
                cycle.toDto(),
                SetOptions.merge(),
            )
        }

        // Enqueues the atomic batch into the local Firestore cache immediately;
        // syncs automatically when online without blocking offline launches.
        batch.commit()
        return plan
    }
}
