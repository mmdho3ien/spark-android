package com.spark.app.data.auth

import com.spark.app.core.time.ClockProvider
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.DayRolloverExecutor
import com.spark.app.domain.repository.UserProfileRepository
import com.spark.app.widget.WidgetStateUpdater
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Ensures an authenticated user has a provisioned [UserProfile] document in Firestore,
 * executes [DayRolloverExecutor] idempotently on sign-in and session restore,
 * and pushes the fresh post-rollover state to the Living Widget.
 */
@Singleton
class UserSessionInitializer @Inject constructor(
    private val userProfileRepository: UserProfileRepository,
    private val dailyLogRepository: DailyLogRepository,
    private val dayRolloverExecutor: DayRolloverExecutor,
    private val clockProvider: ClockProvider,
    private val widgetStateUpdater: WidgetStateUpdater,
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

        val rolloverPlan = dayRolloverExecutor.executeIfNeeded(user.uid)
        val latestProfile = rolloverPlan?.updatedProfile
            ?: userProfileRepository.getProfile(user.uid)
        val todayLog = dailyLogRepository
            .observeDailyLog(user.uid, clockProvider.today())
            .catch { emit(null) }
            .first()

        widgetStateUpdater.updateLiveState(
            currentStreak = latestProfile?.currentStreak ?: 0,
            streakState = todayLog?.streakState ?: StreakState.NONE,
        )
    }

    companion object {
        const val DEFAULT_DISPLAY_NAME = "Spark User"
    }
}
