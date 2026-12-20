package com.spark.app.core.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ClockProviderTest {

    private class FakeClockProvider(
        private val currentDate: LocalDate,
        private val epochMs: Long = 0L,
        private val zoneId: ZoneId = ZoneId.of("UTC"),
    ) : ClockProvider {
        override fun today(): LocalDate = currentDate
        override fun nowEpochMs(): Long = epochMs
        override fun currentZoneId(): ZoneId = zoneId
    }

    @Test
    fun `currentWeekStartDate returns same day when today is Monday`() {
        val monday = LocalDate.of(2026, 12, 14) // Monday
        val clock = FakeClockProvider(currentDate = monday)
        assertEquals(monday, clock.currentWeekStartDate())
    }

    @Test
    fun `currentWeekStartDate returns preceding Monday when today is Sunday`() {
        val sunday = LocalDate.of(2026, 12, 20) // Sunday
        val expectedMonday = LocalDate.of(2026, 12, 14)
        val clock = FakeClockProvider(currentDate = sunday)
        assertEquals(expectedMonday, clock.currentWeekStartDate())
    }
}
