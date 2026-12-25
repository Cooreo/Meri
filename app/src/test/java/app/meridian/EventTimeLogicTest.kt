package app.meridian

import app.meridian.data.EventEntity
import app.meridian.domain.Category
import app.meridian.domain.EventTimeLogic
import app.meridian.domain.Repeat
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EventTimeLogicTest {
    private val zone: ZoneId = ZoneId.of("Europe/Warsaw")
    private val clock: Clock = Clock.fixed(Instant.parse("2024-01-01T00:00:00Z"), zone)

    private fun event(
        date: String,
        repeat: Repeat = Repeat.None,
        createdAt: String = "2024-01-01T00:00:00Z"
    ) = EventEntity(
        title = "Test",
        localDate = date,
        localTime = "09:00",
        zoneId = zone.id,
        category = Category.Other,
        repeat = repeat,
        createdAtEpochMillis = Instant.parse(createdAt).toEpochMilli()
    )

    @Test
    fun daylightSavingKeepsLocalTime() {
        val item = event("2024-03-30", Repeat.Daily)
        val from = ZonedDateTime.of(2024, 3, 30, 0, 0, zone)
        val to = ZonedDateTime.of(2024, 4, 2, 0, 0, zone)
        val occurrences = EventTimeLogic.occurrencesBetween(item, from, to, clock)
        assertEquals(3, occurrences.size)
        occurrences.forEach {
            assertEquals(9, it.start.toLocalTime().hour)
            assertEquals(zone, it.start.zone)
        }
        assertEquals(23 * 60 * 60L, Duration.between(occurrences[0].start, occurrences[1].start).seconds)
        assertEquals(24 * 60 * 60L, Duration.between(occurrences[1].start, occurrences[2].start).seconds)
    }

    @Test
    fun leapDayFallsBackWithoutShiftingLaterYears() {
        val item = event("2024-02-29", Repeat.Yearly)
        val occurrences = EventTimeLogic.occurrencesBetween(
            item,
            ZonedDateTime.of(2024, 1, 1, 0, 0, zone),
            ZonedDateTime.of(2028, 12, 31, 0, 0, zone),
            clock
        )
        assertEquals(
            listOf("2024-02-29", "2025-02-28", "2026-02-28", "2027-02-28", "2028-02-29"),
            occurrences.map { it.start.toLocalDate().toString() }
        )
    }

    @Test
    fun thirtyFirstAnchorsEachMonth() {
        val item = event("2024-01-31", Repeat.Monthly)
        val occurrences = EventTimeLogic.occurrencesBetween(
            item,
            ZonedDateTime.of(2024, 1, 1, 0, 0, zone),
            ZonedDateTime.of(2024, 6, 1, 0, 0, zone),
            clock
        )
        assertEquals(
            listOf("2024-01-31", "2024-02-29", "2024-03-31", "2024-04-30", "2024-05-31"),
            occurrences.map { it.start.toLocalDate().toString() }
        )
    }

    @Test
    fun progressIsHalfwayBetweenCreationAndStart() {
        val item = event("2024-01-11")
        val occurrence = app.meridian.domain.Occurrence(item, EventTimeLogic.eventStart(item, clock)!!)
        val now = ZonedDateTime.of(2024, 1, 6, 0, 0, zone)
        assertEquals(0.5f, EventTimeLogic.progress(item, occurrence, now, clock), 0.001f)
    }

    @Test
    fun repeatingProgressUsesPreviousOccurrence() {
        val item = event("2024-01-01", Repeat.Daily)
        val now = ZonedDateTime.of(2024, 1, 9, 21, 0, zone)
        val next = EventTimeLogic.nextOccurrence(item, now, clock)!!
        assertEquals(0.5f, EventTimeLogic.progress(item, next, now, clock), 0.001f)
    }

    @Test
    fun lastDayUsesHoursMinutesSeconds() {
        val start = ZonedDateTime.of(2024, 1, 2, 0, 0, 10, zone)
        val now = ZonedDateTime.of(2024, 1, 1, 0, 0, zone)
        assertEquals("0:00:10", EventTimeLogic.formatRemaining(start, now))
    }

    @Test
    fun farFutureUsesYearsAndMonths() {
        val start = ZonedDateTime.of(2035, 6, 1, 9, 0, zone)
        val now = ZonedDateTime.of(2024, 1, 1, 9, 0, zone)
        assertTrue(EventTimeLogic.formatRemaining(start, now).contains("years"))
    }
}
