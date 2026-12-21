package com.spark.app.navigation

import android.content.Context
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.data.auth.FakeDayRolloverExecutor
import com.spark.app.data.auth.FakeSessionClockProvider
import com.spark.app.data.auth.FakeSessionDailyLogRepository
import com.spark.app.data.auth.FakeUserProfileRepository
import com.spark.app.data.auth.UserSessionInitializer
import com.spark.app.widget.RecordingWidgetStateUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppSessionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `emits SignedOut when no user is signed in`() = runTest(testDispatcher) {
        val authManager = FakeAuthManager(initialUser = null)
        val repo = FakeUserProfileRepository()
        val rollover = FakeDayRolloverExecutor()
        val widgetUpdater = RecordingWidgetStateUpdater()
        val viewModel = AppSessionViewModel(
            authManager = authManager,
            userProfileRepository = repo,
            userSessionInitializer = UserSessionInitializer(
                userProfileRepository = repo,
                dailyLogRepository = FakeSessionDailyLogRepository(),
                dayRolloverExecutor = rollover,
                clockProvider = FakeSessionClockProvider(),
                widgetStateUpdater = widgetUpdater,
            ),
            celebrationDispatcher = com.spark.app.core.celebration.NoOpCelebrationDispatcher,
            gamificationTracker = com.spark.app.domain.engine.NoOpGamificationProgressTracker,
            widgetStateUpdater = widgetUpdater,
        )

        val collectJob = launch { viewModel.sessionState.collect {} }
        advanceUntilIdle()

        assertEquals(AppSessionState.SignedOut, viewModel.sessionState.value)
        assertTrue(rollover.executedUids.isEmpty())
        assertTrue(widgetUpdater.pushes.isEmpty())
        collectJob.cancel()
    }

    @Test
    fun `initializes profile, runs rollover, pushes widget state, and resets widget on signOut`() = runTest(testDispatcher) {
        val user = AuthUser(
            uid = "uid-1",
            displayName = "Spark Tester",
            email = "tester@spark.app",
        )
        val authManager = FakeAuthManager(initialUser = user)
        val repo = FakeUserProfileRepository()
        val rollover = FakeDayRolloverExecutor()
        val widgetUpdater = RecordingWidgetStateUpdater()
        val viewModel = AppSessionViewModel(
            authManager = authManager,
            userProfileRepository = repo,
            userSessionInitializer = UserSessionInitializer(
                userProfileRepository = repo,
                dailyLogRepository = FakeSessionDailyLogRepository(),
                dayRolloverExecutor = rollover,
                clockProvider = FakeSessionClockProvider(),
                widgetStateUpdater = widgetUpdater,
            ),
            celebrationDispatcher = com.spark.app.core.celebration.NoOpCelebrationDispatcher,
            gamificationTracker = com.spark.app.domain.engine.NoOpGamificationProgressTracker,
            widgetStateUpdater = widgetUpdater,
        )

        val collectJob = launch { viewModel.sessionState.collect {} }
        advanceUntilIdle()

        val signedIn = viewModel.sessionState.value as AppSessionState.SignedIn
        assertEquals(user, signedIn.user)
        assertEquals("Spark Tester", signedIn.profile?.displayName)
        assertEquals(false, signedIn.isInitializing)
        assertEquals(listOf("uid-1"), rollover.executedUids)
        assertEquals(1, widgetUpdater.pushes.size)

        viewModel.signOut()
        advanceUntilIdle()

        assertEquals(1, authManager.signOutCount)
        assertEquals(1, widgetUpdater.resetCount)
        assertEquals(AppSessionState.SignedOut, viewModel.sessionState.value)
        collectJob.cancel()
    }
}

private class FakeAuthManager(
    initialUser: AuthUser?,
) : AuthManager {
    private val userFlow = MutableStateFlow(initialUser)
    var signOutCount: Int = 0
        private set

    override val currentUserFlow: Flow<AuthUser?> = userFlow

    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> =
        Result.failure(UnsupportedOperationException("Not used in session test"))

    override suspend fun signOut() {
        signOutCount++
        userFlow.value = null
    }
}
