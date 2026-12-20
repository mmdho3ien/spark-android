package com.spark.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.spark.app.data.remote.FirestoreCollections
import com.spark.app.data.remote.dto.DailyLogDto
import com.spark.app.data.remote.mapper.toDomain
import com.spark.app.data.remote.mapper.toDto
import com.spark.app.data.remote.observeDocument
import com.spark.app.data.remote.observeList
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.repository.DailyLogRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreDailyLogRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : DailyLogRepository {

    override fun observeDailyLog(uid: String, date: LocalDate): Flow<DailyLog?> =
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.DAILY_LOGS)
            .document(date.toString())
            .observeDocument { snapshot ->
                snapshot.toObject(DailyLogDto::class.java)?.toDomain(documentId = snapshot.id)
            }

    override fun observeDailyLogs(
        uid: String,
        fromDate: LocalDate,
        toDate: LocalDate,
    ): Flow<List<DailyLog>> =
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.DAILY_LOGS)
            .whereGreaterThanOrEqualTo("date", fromDate.toString())
            .whereLessThanOrEqualTo("date", toDate.toString())
            .observeList { snapshot ->
                snapshot.toObject(DailyLogDto::class.java)?.toDomain(documentId = snapshot.id)
            }

    override suspend fun upsertDailyLog(uid: String, log: DailyLog) {
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.DAILY_LOGS)
            .document(log.date.toString())
            .set(log.toDto(), SetOptions.merge())
    }
}
