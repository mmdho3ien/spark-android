package com.spark.app.navigation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spark.app.core.celebration.CelebrationDispatcher
import com.spark.app.core.celebration.CelebrationQueueState
import com.spark.app.core.time.ClockProvider
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.data.auth.UserSessionInitializer
import com.spark.app.domain.engine.GamificationProgressTracker
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.UserProfileRepository
import com.spark.app.feature.today.TodayTaskSyncDelegate
import com.spark.app.widget.WidgetStateUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@Immutable
sealed interface AppSessionState {
    data object Loading : AppSessionState
    data object SignedOut : AppSessionState

    @Immutable
    data class SignedIn(
        val user: AuthUser,
        val profile: UserProfile?,
        val isInitializing: Boolean,
        val initError: String? = null,
    ) : AppSessionState
}

@HiltViewModel
class AppSessionViewModel @Inject constructor(
    private val authManager: AuthManager,
    private val userProfileRepository: UserProfileRepository,
    private val userSessionInitializer: UserSessionInitializer,
    private val celebrationDispatcher: CelebrationDispatcher,
    private val gamificationTracker: GamificationProgressTracker,
    private val widgetStateUpdater: WidgetStateUpdater,
    private val clockProvider: ClockProvider,
    private val todayTaskSyncDelegate: TodayTaskSyncDelegate,
) : ViewModel() {

    private data class InitStatus(
        val uid: String? = null,
        val isInitializing: Boolean = false,
        val error: String? = null,
    )

    private val initStatus = MutableStateFlow(InitStatus())
    private var lastInitializedUid: String? = null
    private var lastRolloverCheckedDate: LocalDate? = null
    private var activeUser: AuthUser? = null

    val celebrationState: StateFlow<CelebrationQueueState> = celebrationDispatcher.state

    @OptIn(ExperimentalCoroutinesApi::class)
    val sessionState: StateFlow<AppSessionState> = authManager.currentUserFlow
        .onEach { user ->
            activeUser = user
            if (user == null) {
                lastInitializedUid = null
                lastRolloverCheckedDate = null
                initStatus.value = InitStatus()
                celebrationDispatcher.clear()
                gamificationTracker.clearSessionDeduplication()
                todayTaskSyncDelegate.clearSessionDeduplication()
            } else if (lastInitializedUid != user.uid) {
                lastInitializedUid = user.uid
                lastRolloverCheckedDate = clockProvider.today()
                initializeSession(user)
            }
        }
        .flatMapLatest { user ->
            if (user == null) {
                flowOf<AppSessionState>(AppSessionState.SignedOut)
            } else {
                combine(
                    userProfileRepository.observeProfile(user.uid).catch { emit(null) },
                    initStatus,
                ) { profile, status ->
                    AppSessionState.SignedIn(
                        user = user,
                        profile = profile,
                        isInitializing = status.uid == user.uid && status.isInitializing,
                        initError = if (status.uid == user.uid) status.error else null,
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AppSessionState.Loading,
        )

    /**
     * Called when the Activity returns to the foreground (`ON_RESUME`).
     * Re-runs the idempotent day rollover if the local calendar date has advanced while the
     * app process stayed alive overnight.
     */
    fun onAppForegrounded() {
        val user = activeUser ?: return
        val today = clockProvider.today()
        if (lastRolloverCheckedDate != today) {
            lastRolloverCheckedDate = today
            initializeSession(user)
        }
    }

    private fun initializeSession(user: AuthUser) {
        viewModelScope.launch {
            initStatus.value = InitStatus(uid = user.uid, isInitializing = true)
            try {
                userSessionInitializer.ensureInitialized(user)
                initStatus.value = InitStatus(uid = user.uid, isInitializing = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                initStatus.value = InitStatus(
                    uid = user.uid,
                    isInitializing = false,
                    error = e.localizedMessage ?: "Profile sync delayed — will retry automatically.",
                )
            }
        }
    }

    fun dismissCelebration() {
        celebrationDispatcher.dismissCurrent()
    }

    fun signOut() {
        viewModelScope.launch {
            celebrationDispatcher.clear()
            gamificationTracker.clearSessionDeduplication()
            todayTaskSyncDelegate.clearSessionDeduplication()
            widgetStateUpdater.resetToDefault()
            authManager.signOut()
        }
    }
}
