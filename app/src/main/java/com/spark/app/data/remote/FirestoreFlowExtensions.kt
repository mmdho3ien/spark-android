package com.spark.app.data.remote

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Observes a single Firestore document as a reactive Flow, automatically removing the
 * snapshot listener when collection is cancelled.
 */
fun <T> DocumentReference.observeDocument(
    mapper: (DocumentSnapshot) -> T?,
): Flow<T?> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            close(error)
            return@addSnapshotListener
        }
        val mapped = if (snapshot != null && snapshot.exists()) {
            mapper(snapshot)
        } else {
            null
        }
        trySend(mapped)
    }
    awaitClose { registration.remove() }
}

/**
 * Observes a Firestore query or collection as a reactive Flow of mapped domain items.
 */
fun <T> Query.observeList(
    mapper: (DocumentSnapshot) -> T?,
): Flow<List<T>> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            close(error)
            return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull(mapper).orEmpty()
        trySend(items)
    }
    awaitClose { registration.remove() }
}
