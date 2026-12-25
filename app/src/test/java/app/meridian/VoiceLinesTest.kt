package app.meridian

import app.meridian.data.EventEntity
import app.meridian.domain.Category
import app.meridian.voice.VoiceLines
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceLinesTest {
    private val zone = ZoneId.of("Europe/Warsaw")
    private val nowInstant = Instant.parse("2026-12-25T14:00:00Z")
    private val clock = Clock.fixed(nowInstant, zone)
    private val now = ZonedDateTime.now(clock)

    @Test
    fun hasAtLeastTenVariedGreetings() {
        assertTrue("Expected at least 10 greetings, found ${VoiceLines.allGreetingCount}", VoiceLines.allGreetingCount >= 10)
    }

    @Test
    fun announcesUpcomingEventWithin24Hours() {
        val soon = now.plusHours(2).plusMinutes(15)
        val event = EventEntity(
            id = 1,
            title = "Design review",
            localDate = soon.toLocalDate().toString(),
            localTime = soon.toLocalTime().toString(),
            zoneId = zone.id,
            category = Category.Work,
            createdAtEpochMillis = now.minusHours(2).toInstant().toEpochMilli()
        )
        val line = VoiceLines.buildLine(listOf(event), now, clock, "Boss", Random(0))
        assertTrue(line.startsWith("Boss, the event Design review is close to happening."))
        assertTrue(line.contains("2 hours and 15 minutes remaining"))
    }

    @Test
    fun fallsBackToGreetingWhenNoEventWithin24Hours() {
        val later = now.plusDays(3)
        val event = EventEntity(
            id = 2,
            title = "Flight",
            localDate = later.toLocalDate().toString(),
            localTime = later.toLocalTime().toString(),
            zoneId = zone.id,
            category = Category.Travel,
            createdAtEpochMillis = now.minusHours(1).toInstant().toEpochMilli()
        )
        val line = VoiceLines.buildLine(listOf(event), now, clock, "Alex", Random(1))
        assertTrue("Expected personalized greeting, got: $line", line.contains("Alex"))
        assertTrue("Should not announce >24h event", !line.contains("Flight"))
    }

    @Test
    fun homeGreetingTracksTimeOfDay() {
        assertEquals("Good morning, Boss", VoiceLines.homeGreeting("Boss", 8))
        assertEquals("Good afternoon, Boss", VoiceLines.homeGreeting("Boss", 14))
        assertEquals("Good evening, Boss", VoiceLines.homeGreeting("Boss", 20))
        assertEquals("Still up, Boss", VoiceLines.homeGreeting("Boss", 2))
    }
}
