package com.spark.app.domain.model

import java.time.LocalDate

enum class ExamStatus {
    UPCOMING,
    AWAITING_SCORE,
    ARCHIVED,
}

enum class ExamStage {
    READ,
    PRACTICE,
    REVIEW,
}

data class ExamChapterProgress(
    val chapterIndex: Int,
    val read: Boolean = false,
    val practice: Boolean = false,
    val review: Boolean = false,
)

data class Exam(
    val id: String,
    val bookId: String,
    val title: String = "",
    val examDate: LocalDate,
    val status: ExamStatus = ExamStatus.UPCOMING,
    val score: Int? = null,
    val chapters: List<ExamChapterProgress> = emptyList(),
)
