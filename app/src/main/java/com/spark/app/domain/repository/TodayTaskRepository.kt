package com.spark.app.domain.repository

import com.spark.app.domain.model.TodayTask
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface TodayTaskRepository {
    fun observeTodayTasks(uid: String, date: LocalDate): Flow<List<TodayTask>>
    suspend fun upsertTask(uid: String, task: TodayTask)
    suspend fun deleteTask(uid: String, taskId: String)
}
