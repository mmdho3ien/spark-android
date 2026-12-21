package com.spark.app.feature.settings

import android.content.Context
import com.spark.app.data.auth.AuthManager
import com.spark.app.data.auth.AuthUser
import com.spark.app.data.local.SparkPreferences
import com.spark.app.domain.engine.XpRankEngine
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.UserProfileRepository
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testUid = "uid-settings-test"

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `maps profile identity, current rank, and persists haptics and sound preference toggles`() =
        runTest(testDispatcher) {
            val authManager = FakeSettingsAuthManager(
                AuthUser(uid = testUid, displayName = "Maya Spark", email = "maya@spark.app"),
            )
            val profileRepo = FakeSettingsUserProfileRepository(
                UserProfile(uid = testUid, displayName = "Maya Spark", xp = 1_300L, rank = 3),
            )
            val prefs = FakeSettingsPreferences()
            val vm = SettingsViewModel(
                authManager = authManager,
                userProfileRepository = profileRepo,
                preferences = prefs,
                xpRankEngine = XpRankEngine(),
            )

            val job = launch { vm.uiState.collect {} }
            advanceUntilIdle()

            val initial = vm.uiState.value
            assertFalse(initial.isLoading)
            assertEquals("Maya Spark", initial.displayName)
            assertEquals("maya@spark.app", initial.email)
            assertNotNull(initial.rankInfo)
            assertEquals(3, initial.rankInfo!!.rank)
            assertEquals("Sparkbearer", initial.rankInfo!!.title)
            assertTrue(initial.hapticsEnabled)
            assertTrue(initial.soundEnabled)

            vm.setHapticsEnabled(false)
            vm.setSoundEnabled(false)
            advanceUntilIdle()

            assertFalse(vm.uiState.value.hapticsEnabled)
            assertFalse(vm.uiState.value.soundEnabled)
            assertFalse(prefs.hapticsFlow.value)
            assertFalse(prefs.soundFlow.value)

            job.cancel()
        }

    private class FakeSettingsAuthManager(user: AuthUser?) : AuthManager {
        override val currentUserFlow = MutableStateFlow(user)
        override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> =
            Result.failure(UnsupportedOperationException())

        override suspend fun signOut() {
            currentUserFlow.value = null
        }
    }

    private class FakeSettingsUserProfileRepository(initial: UserProfile?) : UserProfileRepository {
        private val flow = MutableStateFlow(initial)
        override fun observeProfile(uid: String): Flow<UserProfile?> = flow
        override suspend fun getProfile(uid: String): UserProfile? = flow.value
        override suspend fun upsertProfile(uid: String, profile: UserProfile) {
            flow.value = profile
        }
    }

    private class FakeSettingsPreferences : SparkPreferences {
        val hapticsFlow = MutableStateFlow(true)
        val soundFlow = MutableStateFlow(true)
        override val hapticsEnabled: Flow<Boolean> = hapticsFlow
        override val soundEnabled: Flow<Boolean> = soundFlow
        override suspend fun setHapticsEnabled(enabled: Boolean) {
            hapticsFlow.value = enabled
        }

        override suspend fun setSoundEnabled(enabled: Boolean) {
            soundFlow.value = enabled
        }
    }
}
