package com.spark.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.spark.app.data.remote.FirestoreCollections
import com.spark.app.data.remote.dto.TodayTaskDto
import com.spark.app.data.remote.mapper.toDomain
import com.spark.app.data.remote.mapper.toDto
import com.spark.app.data.remote.observeList
import com.spark.app.domain.model.TodayTask
import com.spark.app.domain.repository.TodayTaskRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreTodayTaskRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : TodayTaskRepository {

    override fun observeTodayTasks(uid: String, date: LocalDate): Flow<List<TodayTask>> =
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.TODAY_TASKS)
            .whereEqualTo("createdDate", date.toString())
            .observeList { snapshot ->
                snapshot.toObject(TodayTaskDto::class.java)?.toDomain(id = snapshot.id)
            }

    override suspend fun upsertTask(uid: String, task: TodayTask) {
        val collection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.TODAY_TASKS,
        )
        val docRef = if (task.id.isBlank()) collection.document() else collection.document(task.id)
        docRef.set(task.toDto(), SetOptions.merge())
    }

    override suspend fun deleteTask(uid: String, taskId: String) {
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.TODAY_TASKS)
            .document(taskId)
            .delete()
    }
}
