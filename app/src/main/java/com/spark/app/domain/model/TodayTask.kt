package com.spark.app.domain.model

import java.time.LocalDate

enum class TaskSize {
    S,
    M,
    L,
}

enum class TaskSourceType {
    MANUAL,
    HOMEWORK,
    EXAM_STAGE,
    PROJECT_TASK,
}

data class TodayTask(
    val id: String,
    val title: String,
    val size: TaskSize = TaskSize.S,
    val isCompleted: Boolean = false,
    val sourceType: TaskSourceType = TaskSourceType.MANUAL,
    val sourceId: String? = null,
    val examStage: ExamStage? = null,
    val colorKey: String? = null,
    val createdDate: LocalDate,
)
