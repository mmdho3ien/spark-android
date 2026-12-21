package com.spark.app.data.auth

import com.spark.app.core.time.ClockProvider
import com.spark.app.domain.engine.DayRolloverPlan
import com.spark.app.domain.model.DailyLog
import com.spark.app.domain.model.StreakState
import com.spark.app.domain.model.UserProfile
import com.spark.app.domain.repository.DailyLogRepository
import com.spark.app.domain.repository.DayRolloverExecutor
import com.spark.app.domain.repository.UserProfileRepository
import com.spark.app.widget.RecordedWidgetPush
import com.spark.app.widget.RecordingWidgetStateUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class UserSessionInitializerTest {

    private val today = LocalDate.of(2026, 12, 20)

    private fun createInitializer(
        repo: FakeUserProfileRepository,
        rollover: FakeDayRolloverExecutor,
        dailyLogRepo: FakeSessionDailyLogRepository = FakeSessionDailyLogRepository(),
        widgetUpdater: RecordingWidgetStateUpdater = RecordingWidgetStateUpdater(),
    ): UserSessionInitializer = UserSessionInitializer(
        userProfileRepository = repo,
        dailyLogRepository = dailyLogRepo,
        dayRolloverExecutor = rollover,
        clockProvider = FakeSessionClockProvider(today),
        widgetStateUpdater = widgetUpdater,
    )

    @Test
    fun `provisions initial profile and executes rollover for new user`() = runTest {
        val repo = FakeUserProfileRepository()
        val rollover = FakeDayRolloverExecutor()
        val widgetUpdater = RecordingWidgetStateUpdater()
        val initializer = createInitializer(repo, rollover, widgetUpdater = widgetUpdater)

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
        assertEquals(
            listOf(RecordedWidgetPush(currentStreak = 0, streakState = StreakState.NONE)),
            widgetUpdater.pushes,
        )
    }

    @Test
    fun `uses email prefix when displayName is blank`() = runTest {
        val repo = FakeUserProfileRepository()
        val rollover = FakeDayRolloverExecutor()
        val initializer = createInitializer(repo, rollover)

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
        val initializer = createInitializer(repo, rollover)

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
    fun `preserves existing profile, runs rollover, and pushes post-rollover state to widget`() = runTest {
        val existing = UserProfile(
            uid = "uid-returning",
            displayName = "Existing Name",
            xp = 420L,
            rank = 3,
            currentStreak = 7,
            lastRolloverDate = LocalDate.of(2026, 12, 19),
        )
        val repo = FakeUserProfileRepository(initial = mapOf(existing.uid to existing))
        val dailyLogRepo = FakeSessionDailyLogRepository(
            initial = mapOf(today to DailyLog(date = today, streakState = StreakState.SPARK)),
        )
        val rollover = FakeDayRolloverExecutor(
            planToReturn = DayRolloverPlan(
                didRollover = true,
                daysProcessed = 1,
                updatedProfile = existing.copy(currentStreak = 7, lastRolloverDate = today),
            ),
        )
        val widgetUpdater = RecordingWidgetStateUpdater()
        val initializer = createInitializer(
            repo = repo,
            rollover = rollover,
            dailyLogRepo = dailyLogRepo,
            widgetUpdater = widgetUpdater,
        )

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
        assertEquals(
            listOf(RecordedWidgetPush(currentStreak = 7, streakState = StreakState.SPARK)),
            widgetUpdater.pushes,
        )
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

internal class FakeSessionDailyLogRepository(
    initial: Map<LocalDate, DailyLog> = emptyMap(),
) : DailyLogRepository {
    private val logs = MutableStateFlow(initial)

    override fun observeDailyLog(uid: String, date: LocalDate): Flow<DailyLog?> =
        logs.map { it[date] }

    override fun observeDailyLogs(uid: String, fromDate: LocalDate, toDate: LocalDate): Flow<List<DailyLog>> =
        logs.map { map -> map.values.filter { !it.date.isBefore(fromDate) && !it.date.isAfter(toDate) } }

    override suspend fun upsertDailyLog(uid: String, log: DailyLog) {
        logs.value = logs.value + (log.date to log)
    }
}

internal class FakeSessionClockProvider(
    private val date: LocalDate = LocalDate.of(2026, 12, 20),
) : ClockProvider {
    override fun today(): LocalDate = date
    override fun nowEpochMs(): Long = 1_766_221_200_000L
    override fun currentZoneId(): ZoneId = ZoneId.of("UTC")
}

internal class FakeDayRolloverExecutor(
    private val planToReturn: DayRolloverPlan? = null,
) : DayRolloverExecutor {
    val executedUids = mutableListOf<String>()

    override suspend fun executeIfNeeded(uid: String): DayRolloverPlan? {
        executedUids += uid
        return planToReturn
    }
}
