package com.spark.app.domain.model

import java.time.LocalDate

enum class TaskSize {
    S,
    M,
    L,
}

/**
 * Steve Jobs' "Signal vs. Noise" priority paradigm for Today tasks:
 * - [SIGNAL]: Vital tasks that must be finished today (maps to [TaskSize.L] for new tasks; legacy [TaskSize.M] also treated as Signal).
 * - [NOISE]: Secondary/optional tasks that can wait (maps to [TaskSize.S]).
 */
enum class TaskPriority {
    SIGNAL,
    NOISE,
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
    val scheduledTime: String? = null,
) {
    val priority: TaskPriority
        get() = when (size) {
            TaskSize.L, TaskSize.M -> TaskPriority.SIGNAL
            TaskSize.S -> TaskPriority.NOISE
        }
}

fun TaskPriority.toTaskSize(): TaskSize = when (this) {
    TaskPriority.SIGNAL -> TaskSize.L
    TaskPriority.NOISE -> TaskSize.S
}
