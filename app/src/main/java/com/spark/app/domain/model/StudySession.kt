package com.spark.app.domain.model

import java.time.LocalDate

enum class StudyTimerMode {
    POMODORO,
    STOPWATCH,
}

enum class StudySessionTag {
    READING,
    PRACTICE,
    REVIEW,
    HOMEWORK,
}

data class StudySession(
    val id: String,
    val date: LocalDate,
    val bookId: String,
    val linkedEntityId: String? = null,
    val mode: StudyTimerMode = StudyTimerMode.POMODORO,
    val durationMinutes: Int = 0,
    val deepFocusEarned: Boolean = false,
    val tag: StudySessionTag = StudySessionTag.READING,
    val note: String? = null,
    val xpEarned: Int = 0,
)
