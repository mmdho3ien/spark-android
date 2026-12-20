package com.spark.app.domain.model

import java.time.LocalDate

data class ProjectTask(
    val id: String,
    val title: String,
    val size: TaskSize = TaskSize.S,
    val isCompleted: Boolean = false,
    val linkedTodayTaskId: String? = null,
)

data class Project(
    val id: String,
    val title: String,
    val colorKey: String,
    val deadline: LocalDate? = null,
    val isCleared: Boolean = false,
    val tasks: List<ProjectTask> = emptyList(),
)
