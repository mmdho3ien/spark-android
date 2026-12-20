package com.spark.app.data.remote.dto

import com.google.firebase.firestore.PropertyName

data class ChapterDto(
    val index: Int = 1,
    val title: String = "",
)

data class BookDto(
    val name: String = "",
    val colorKey: String = "",
    val chapters: List<ChapterDto> = emptyList(),
)

data class HomeworkDto(
    val bookId: String = "",
    val title: String = "",
    val dueDate: String = "",
    @get:PropertyName("isCompleted")
    @set:PropertyName("isCompleted")
    var isCompleted: Boolean = false,
    val linkedTodayTaskId: String? = null,
)

data class ExamChapterProgressDto(
    val chapterIndex: Int = 1,
    val read: Boolean = false,
    val practice: Boolean = false,
    val review: Boolean = false,
)

data class ExamDto(
    val bookId: String = "",
    val title: String = "",
    val examDate: String = "",
    val status: String = "UPCOMING",
    val score: Int? = null,
    val chapters: List<ExamChapterProgressDto> = emptyList(),
)

data class StudySessionDto(
    val date: String = "",
    val bookId: String = "",
    val linkedEntityId: String? = null,
    val mode: String = "POMODORO",
    val durationMinutes: Int = 0,
    val deepFocusEarned: Boolean = false,
    val tag: String = "READING",
    val note: String? = null,
    val xpEarned: Int = 0,
)
