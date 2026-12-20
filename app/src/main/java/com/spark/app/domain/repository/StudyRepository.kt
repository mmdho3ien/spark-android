package com.spark.app.domain.repository

import com.spark.app.domain.model.Book
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.Homework
import com.spark.app.domain.model.StudySession
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface StudyRepository {
    fun observeBooks(uid: String): Flow<List<Book>>
    suspend fun upsertBook(uid: String, book: Book)
    suspend fun deleteBook(uid: String, bookId: String)

    fun observeHomework(uid: String): Flow<List<Homework>>
    suspend fun upsertHomework(uid: String, homework: Homework)
    suspend fun deleteHomework(uid: String, homeworkId: String)

    fun observeExams(uid: String): Flow<List<Exam>>
    suspend fun upsertExam(uid: String, exam: Exam)
    suspend fun deleteExam(uid: String, examId: String)

    fun observeStudySessions(uid: String, date: LocalDate): Flow<List<StudySession>>
    suspend fun logStudySession(uid: String, session: StudySession)
}
