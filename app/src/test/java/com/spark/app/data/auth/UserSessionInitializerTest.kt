package com.spark.app.data.auth

import com.spark.app.domain.engine.DayRolloverPlan
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.DayRolloverExecutor
import com.spark.app.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class UserSessionInitializerTest {

    @Test
    fun `provisions initial profile and executes rollover for new user`() = runTest {
        val repo = FakeUserProfileRepository()
        val rollover = FakeDayRolloverExecutor()
        val initializer = UserSessionInitializer(repo, rollover)

        val authUser = AuthUser(
            uid = "uid-new",
            displayName = "Alex Spark",
            email = "alex@example.com",
            photoUrl = "https://example.com/photo.png",
        )

        initializer.ensureInitialized(authUser)

        val saved = repo.getProfile("uid-new")
        assertNotNull(saved)
        assertEquals("uid-new", saved?.uid)
        assertEquals("Alex Spark", saved?.displayName)
        assertEquals("https://example.com/photo.png", saved?.photoUrl)
        assertEquals(0L, saved?.xp)
        assertEquals(1, saved?.rank)
        assertEquals(listOf("uid-new"), rollover.executedUids)
    }

    @Test
    fun `uses email prefix when displayName is blank`() = runTest {
        val repo = FakeUserProfileRepository()
        val rollover = FakeDayRolloverExecutor()
        val initializer = UserSessionInitializer(repo, rollover)

        initializer.ensureInitialized(
            AuthUser(
                uid = "uid-email",
                displayName = "   ",
                email = "study.hero@example.com",
            ),
        )

        assertEquals("study.hero", repo.getProfile("uid-email")?.displayName)
    }

    @Test
    fun `falls back to default displayName when name and email are absent`() = runTest {
        val repo = FakeUserProfileRepository()
        val rollover = FakeDayRolloverExecutor()
        val initializer = UserSessionInitializer(repo, rollover)

        initializer.ensureInitialized(
            AuthUser(
                uid = "uid-anon",
                displayName = "",
                email = null,
            ),
        )

        assertEquals(
            UserSessionInitializer.DEFAULT_DISPLAY_NAME,
            repo.getProfile("uid-anon")?.displayName,
        )
    }

    @Test
    fun `preserves existing profile and still runs rollover for returning user`() = runTest {
        val existing = UserProfile(
            uid = "uid-returning",
            displayName = "Existing Name",
            xp = 420L,
            rank = 3,
            currentStreak = 7,
            lastRolloverDate = LocalDate.of(2026, 12, 19),
        )
        val repo = FakeUserProfileRepository(initial = mapOf(existing.uid to existing))
        val rollover = FakeDayRolloverExecutor()
        val initializer = UserSessionInitializer(repo, rollover)

        initializer.ensureInitialized(
            AuthUser(
                uid = "uid-returning",
                displayName = "Google Changed Name",
                email = "returning@example.com",
            ),
        )

        assertEquals(0, repo.upsertCount)
        assertEquals(existing, repo.getProfile("uid-returning"))
        assertEquals(listOf("uid-returning"), rollover.executedUids)
    }
}

internal class FakeUserProfileRepository(
    initial: Map<String, UserProfile> = emptyMap(),
) : UserProfileRepository {

    private val profiles = MutableStateFlow(initial)
    var upsertCount: Int = 0
        private set

    override fun observeProfile(uid: String): Flow<UserProfile?> =
        profiles.map { it[uid] }

    override suspend fun getProfile(uid: String): UserProfile? =
        profiles.value[uid]

    override suspend fun upsertProfile(uid: String, profile: UserProfile) {
        upsertCount++
        profiles.value = profiles.value + (uid to profile)
    }
}

internal class FakeDayRolloverExecutor : DayRolloverExecutor {
    val executedUids = mutableListOf<String>()

    override suspend fun executeIfNeeded(uid: String): DayRolloverPlan? {
        executedUids += uid
        return null
    }
}
