package com.spark.app.data.remote

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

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

/**
 * Performs an offline-safe one-shot document read.
 *
 * When the device is offline (e.g. Airplane Mode) and the document is not yet cached locally,
 * Firestore's default `get()` throws `FirebaseFirestoreException(UNAVAILABLE)`. This helper
 * falls back to `Source.CACHE` and returns `null` if uncached rather than crashing.
 */
suspend fun DocumentReference.getOfflineSafe(): DocumentSnapshot? {
    return try {
        get().await()
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseFirestoreException) {
        if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
            try {
                get(Source.CACHE).await()
            } catch (cacheError: CancellationException) {
                throw cacheError
            } catch (_: FirebaseFirestoreException) {
                null
            }
        } else {
            throw e
        }
    }
}

/**
 * Performs an offline-safe one-shot query read, falling back to `Source.CACHE` if offline.
 */
suspend fun Query.getOfflineSafe(): QuerySnapshot? {
    return try {
        get().await()
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseFirestoreException) {
        if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
            try {
                get(Source.CACHE).await()
            } catch (cacheError: CancellationException) {
                throw cacheError
            } catch (_: FirebaseFirestoreException) {
                null
            }
        } else {
            throw e
        }
    }
}
