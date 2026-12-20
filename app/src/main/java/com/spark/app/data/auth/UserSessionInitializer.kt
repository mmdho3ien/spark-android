package com.spark.app.data.auth

import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.DayRolloverExecutor
import com.spark.app.domain.repository.UserProfileRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Ensures an authenticated user has a provisioned [UserProfile] document in Firestore
 * and executes [DayRolloverExecutor] idempotently on sign-in and session restore.
 */
@Singleton
class UserSessionInitializer @Inject constructor(
    private val userProfileRepository: UserProfileRepository,
    private val dayRolloverExecutor: DayRolloverExecutor,
) {
    suspend fun ensureInitialized(user: AuthUser) {
        val existingProfile = userProfileRepository.getProfile(user.uid)
        if (existingProfile == null) {
            val fallbackName = user.displayName.trim()
                .ifEmpty { user.email?.substringBefore("@")?.trim().orEmpty() }
                .ifEmpty { DEFAULT_DISPLAY_NAME }

            userProfileRepository.upsertProfile(
                uid = user.uid,
                profile = UserProfile(
                    uid = user.uid,
                    displayName = fallbackName,
                    photoUrl = user.photoUrl,
                ),
            )
        }

        dayRolloverExecutor.executeIfNeeded(user.uid)
    }

    companion object {
        const val DEFAULT_DISPLAY_NAME = "Spark User"
    }
}
