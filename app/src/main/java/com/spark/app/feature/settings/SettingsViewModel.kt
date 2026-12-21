package com.spark.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.data.local.SparkPreferences
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * MVI ViewModel for the full center-aligned Settings screen (T6.3).
 * Streams profile identity/Rank and persists `Haptic feedback` and `Sound effects`
 * directly to [SparkPreferences] (backed by `SparkPreferencesDataStore`).
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authManager: AuthManager,
    private val userProfileRepository: UserProfileRepository,
    private val preferences: SparkPreferences,
    private val xpRankEngine: XpRankEngine,
) : ViewModel() {

    private data class SettingsUserData(
        val user: AuthUser,
        val profile: UserProfile?,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val userFlow = authManager.currentUserFlow.flatMapLatest { user ->
        if (user == null) {
            flowOf<SettingsUserData?>(null)
        } else {
            userProfileRepository.observeProfile(user.uid)
                .catch { emit(null) }
                .let { profileFlow ->
                    combine(flowOf(user), profileFlow) { authUser, profile ->
                        SettingsUserData(user = authUser, profile = profile)
                    }
                }
        }
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        userFlow,
        preferences.hapticsEnabled,
        preferences.soundEnabled,
    ) { userData, hapticsEnabled, soundEnabled ->
        if (userData == null) {
            SettingsUiState(
                isLoading = true,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
            )
        } else {
            val profile = userData.profile
            val displayName = profile?.displayName?.trim().orEmpty()
                .ifEmpty { userData.user.displayName.trim() }
                .ifEmpty { userData.user.email?.substringBefore("@")?.trim().orEmpty() }
                .ifEmpty { "Spark User" }
            val rankInfo = xpRankEngine.getRankInfo(profile?.xp ?: 0L)

            SettingsUiState(
                isLoading = false,
                displayName = displayName,
                email = userData.user.email,
                rankInfo = rankInfo,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState(isLoading = true),
    )

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setHapticsEnabled(enabled)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setSoundEnabled(enabled)
        }
    }
}
