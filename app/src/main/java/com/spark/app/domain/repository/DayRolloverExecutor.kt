package com.spark.app.domain.repository

import com.spark.app.domain.engine.DayRolloverPlan

/**
 * Executes an idempotent day rollover for [uid] and commits all resulting mutations atomically.
 */
interface DayRolloverExecutor {
    suspend fun executeIfNeeded(uid: String): DayRolloverPlan?
}
