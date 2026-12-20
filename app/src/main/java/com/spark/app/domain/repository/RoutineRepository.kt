package com.spark.app.domain.repository

import com.spark.app.domain.model.Routine
import kotlinx.coroutines.flow.Flow

interface RoutineRepository {
    fun observeRoutines(uid: String): Flow<List<Routine>>
    suspend fun upsertRoutine(uid: String, routine: Routine)
    suspend fun deleteRoutine(uid: String, routineId: String)
}
