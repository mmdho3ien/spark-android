package com.spark.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.spark.app.data.remote.FirestoreCollections
import com.spark.app.data.remote.dto.BookDto
import com.spark.app.data.remote.dto.ExamDto
import com.spark.app.data.remote.dto.HomeworkDto
import com.spark.app.data.remote.dto.StudySessionDto
import com.spark.app.data.remote.mapper.toDomain
import com.spark.app.data.remote.mapper.toDto
import com.spark.app.data.remote.observeList
import com.spark.app.domain.model.Book
import com.spark.app.domain.model.Exam
import com.spark.app.domain.model.Homework
import com.spark.app.domain.model.StudySession
import com.spark.app.domain.repository.StudyRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreStudyRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : StudyRepository {

    override fun observeBooks(uid: String): Flow<List<Book>> =
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.BOOKS)
            .observeList { snapshot ->
                snapshot.toObject(BookDto::class.java)?.toDomain(id = snapshot.id)
            }

    override suspend fun upsertBook(uid: String, book: Book) {
        val collection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.BOOKS,
        )
        val docRef = if (book.id.isBlank()) collection.document() else collection.document(book.id)
        docRef.set(book.toDto(), SetOptions.merge())
    }

    override suspend fun deleteBook(uid: String, bookId: String) {
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.BOOKS)
            .document(bookId)
            .delete()
    }

    override fun observeHomework(uid: String): Flow<List<Homework>> =
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.HOMEWORK)
            .observeList { snapshot ->
                snapshot.toObject(HomeworkDto::class.java)?.toDomain(id = snapshot.id)
            }

    override suspend fun upsertHomework(uid: String, homework: Homework) {
        val collection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.HOMEWORK,
        )
        val docRef = if (homework.id.isBlank()) collection.document() else collection.document(homework.id)
        docRef.set(homework.toDto(), SetOptions.merge())
    }

    override suspend fun deleteHomework(uid: String, homeworkId: String) {
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.HOMEWORK)
            .document(homeworkId)
            .delete()
    }

    override fun observeExams(uid: String): Flow<List<Exam>> =
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.EXAMS)
            .observeList { snapshot ->
                snapshot.toObject(ExamDto::class.java)?.toDomain(id = snapshot.id)
            }

    override suspend fun upsertExam(uid: String, exam: Exam) {
        val collection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.EXAMS,
        )
        val docRef = if (exam.id.isBlank()) collection.document() else collection.document(exam.id)
        docRef.set(exam.toDto(), SetOptions.merge())
    }

    override suspend fun deleteExam(uid: String, examId: String) {
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.EXAMS)
            .document(examId)
            .delete()
    }

    override fun observeStudySessions(uid: String, date: LocalDate): Flow<List<StudySession>> =
        FirestoreCollections.userSubcollection(firestore, uid, FirestoreCollections.STUDY_SESSIONS)
            .whereEqualTo("date", date.toString())
            .observeList { snapshot ->
                snapshot.toObject(StudySessionDto::class.java)?.toDomain(id = snapshot.id)
            }

    override suspend fun logStudySession(uid: String, session: StudySession) {
        val collection = FirestoreCollections.userSubcollection(
            firestore,
            uid,
            FirestoreCollections.STUDY_SESSIONS,
        )
        val docRef = if (session.id.isBlank()) collection.document() else collection.document(session.id)
        docRef.set(session.toDto(), SetOptions.merge())
    }
}
