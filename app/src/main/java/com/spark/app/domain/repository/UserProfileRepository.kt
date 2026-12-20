package com.spark.app.domain.repository

import com.spark.app.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface UserProfileRepository {
    fun observeProfile(uid: String): Flow<UserProfile?>
    suspend fun getProfile(uid: String): UserProfile?
    suspend fun upsertProfile(uid: String, profile: UserProfile)
}
