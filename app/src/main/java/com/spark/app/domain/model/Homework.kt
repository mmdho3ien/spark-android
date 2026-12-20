package com.spark.app.domain.model

import java.time.LocalDate

data class Homework(
    val id: String,
    val bookId: String,
    val title: String,
    val dueDate: LocalDate,
    val isCompleted: Boolean = false,
    val linkedTodayTaskId: String? = null,
)
