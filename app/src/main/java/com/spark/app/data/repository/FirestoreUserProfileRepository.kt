package com.spark.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.spark.app.data.remote.FirestoreCollections
import com.spark.app.data.remote.dto.UserProfileDto
import com.spark.app.data.remote.getOfflineSafe
import com.spark.app.data.remote.mapper.toDomain
import com.spark.app.data.remote.mapper.toDto
import com.spark.app.data.remote.observeDocument
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreUserProfileRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : UserProfileRepository {

    override fun observeProfile(uid: String): Flow<UserProfile?> =
        FirestoreCollections.userDoc(firestore, uid).observeDocument { snapshot ->
            snapshot.toObject(UserProfileDto::class.java)?.toDomain(uid = snapshot.id)
        }

    override suspend fun getProfile(uid: String): UserProfile? {
        val snapshot = FirestoreCollections.userDoc(firestore, uid).getOfflineSafe()
        if (snapshot == null || !snapshot.exists()) return null
        return snapshot.toObject(UserProfileDto::class.java)?.toDomain(uid = snapshot.id)
    }

    /**
     * Enqueues an optimistic offline-first write to the local Firestore cache;
     * syncs automatically to the cloud when connectivity is available.
     */
    override suspend fun upsertProfile(uid: String, profile: UserProfile) {
        FirestoreCollections.userDoc(firestore, uid)
            .set(profile.toDto(), SetOptions.merge())
    }
}
