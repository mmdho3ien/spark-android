package com.spark.app.core.time

import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure time abstraction for testable local-date boundaries (00:00 rollover, Monday quest resets)
 * and epoch timestamps across domain engines and repositories.
 */
interface ClockProvider {
    fun today(): LocalDate
    fun nowEpochMs(): Long
    fun currentZoneId(): ZoneId

    /**
     * Returns the current local hour of day (`0..23`) for time-aware FlameMood states.
     */
    fun currentHour(): Int =
        Instant.ofEpochMilli(nowEpochMs()).atZone(currentZoneId()).hour

    /**
     * Returns the Monday of the current local week for Weekly Quest cycle keying.
     */
    fun currentWeekStartDate(): LocalDate =
        today().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}

@Singleton
class SystemClockProvider @Inject constructor() : ClockProvider {
    private val clock: Clock
        get() = Clock.systemDefaultZone()

    override fun today(): LocalDate = LocalDate.now(clock)

    override fun nowEpochMs(): Long = clock.millis()

    override fun currentZoneId(): ZoneId = clock.zone
}
