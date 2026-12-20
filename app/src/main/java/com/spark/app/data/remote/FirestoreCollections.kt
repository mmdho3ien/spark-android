package com.spark.app.data.remote

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Central collection and subcollection path definitions for Spark's Firestore schema.
 */
object FirestoreCollections {
    const val USERS = "users"
    const val DAILY_LOGS = "dailyLogs"
    const val TODAY_TASKS = "todayTasks"
    const val ROUTINES = "routines"
    const val BOOKS = "books"
    const val HOMEWORK = "homework"
    const val EXAMS = "exams"
    const val PROJECTS = "projects"
    const val WEEKLY_QUESTS = "weeklyQuests"
    const val ACHIEVEMENTS = "achievements"
    const val STUDY_SESSIONS = "studySessions"

    fun userDoc(firestore: FirebaseFirestore, uid: String): DocumentReference =
        firestore.collection(USERS).document(uid)

    fun userSubcollection(
        firestore: FirebaseFirestore,
        uid: String,
        subcollection: String,
    ): CollectionReference = userDoc(firestore, uid).collection(subcollection)
}
