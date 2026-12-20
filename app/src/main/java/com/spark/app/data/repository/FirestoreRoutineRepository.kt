package com.spark.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.spark.app.data.remote.FirestoreCollections
import com.spark.app.data.remote.dto.RoutineDto
import com.spark.app.data.remote.mapper.toDomain
import com.spark.app.data.remote.mapper.toDto
import com.spark.app.data.remote.observeList
import com.spark.app.domain.model.Routine
import com.spark.app.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreRoutineRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : RoutineRepository {

    override fun observeRoutines(uid: String): Flow<List<Routine>> =
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.ROUTINES)
            .observeList { snapshot ->
                snapshot.toObject(RoutineDto::class.java)?.toDomain(id = snapshot.id)
            }

    override suspend fun upsertRoutine(uid: String, routine: Routine) {
        val collection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.ROUTINES,
        )
        val docRef = if (routine.id.isBlank()) collection.document() else collection.document(routine.id)
        docRef.set(routine.toDto(), SetOptions.merge())
    }

    override suspend fun deleteRoutine(uid: String, routineId: String) {
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.ROUTINES)
            .document(routineId)
            .delete()
    }
}
