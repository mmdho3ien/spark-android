package com.spark.app.domain.repository

import com.spark.app.domain.model.DailyLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface DailyLogRepository {
    fun observeDailyLog(uid: String, date: LocalDate): Flow<DailyLog?>
    fun observeDailyLogs(uid: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<DailyLog>>
    suspend fun upsertDailyLog(uid: String, log: DailyLog)
}
