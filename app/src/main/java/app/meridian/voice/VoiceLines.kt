package app.meridian.voice

import app.meridian.data.EventEntity
import app.meridian.domain.EventTimeLogic
import java.time.Clock
import java.time.Duration
import java.time.ZonedDateTime
import kotlin.random.Random

object VoiceLines {
    private val morningGreetings = listOf(
        "Good morning, {name}. Everything ahead looks calm.",
        "Morning, {name}. Your horizon is clear for now.",
        "Rise and shine, {name}. How is your day starting?",
        "Good morning, {name}. Ready when you want to plan ahead."
    )
    private val afternoonGreetings = listOf(
        "How is your day, {name}?",
        "Good afternoon, {name}. Nothing urgent inside the next day.",
        "Checking in, {name}. Your next twenty-four hours are wide open.",
        "Afternoon, {name}. Everything is quiet on the timeline."
    )
    private val eveningGreetings = listOf(
        "Good evening, {name}. How did today treat you?",
        "Evening, {name}. You have a clear stretch ahead.",
        "Winding down, {name}? Nothing pressing on the calendar tonight.",
        "Good evening, {name}. All clear for the next twenty-four hours."
    )
    private val nightGreetings = listOf(
        "Still up, {name}? Nothing urgent is waiting tonight.",
        "Quiet night, {name}. Your schedule is clear ahead."
    )

    val allGreetingCount: Int
        get() = morningGreetings.size + afternoonGreetings.size + eveningGreetings.size + nightGreetings.size

    fun buildLine(
        events: List<EventEntity>,
        now: ZonedDateTime,
        clock: Clock,
        rawName: String,
        random: Random = Random.Default
    ): String {
        val name = rawName.trim().ifEmpty { "Boss" }
        val next = EventTimeLogic.topOccurrence(events, now, clock)
        if (next != null) {
            val seconds = Duration.between(now.toInstant(), next.start.toInstant()).seconds
            if (seconds in 1..86_400L) {
                val spoken = formatSpokenRemaining(seconds)
                return "$name, the event ${next.event.title} is close to happening. $spoken."
            }
        }
        val pool = when (now.hour) {
            in 5..11 -> morningGreetings
            in 12..17 -> afternoonGreetings
            in 18..22 -> eveningGreetings
            else -> nightGreetings
        }
        return pool[random.nextInt(pool.size)].replace("{name}", name)
    }

    fun formatSpokenRemaining(totalSeconds: Long): String {
        if (totalSeconds <= 0) return "Happening now"
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return buildString {
            when {
                hours > 0 && minutes > 0 -> {
                    append(if (hours == 1L) "1 hour" else "$hours hours")
                    append(" and ")
                    append(if (minutes == 1L) "1 minute" else "$minutes minutes")
                    append(" remaining")
                }
                hours > 0 -> {
                    append(if (hours == 1L) "1 hour" else "$hours hours")
                    append(" remaining")
                }
                minutes > 0 && seconds > 0 && minutes < 5 -> {
                    append(if (minutes == 1L) "1 minute" else "$minutes minutes")
                    append(" and ")
                    append(if (seconds == 1L) "1 second" else "$seconds seconds")
                    append(" remaining")
                }
                minutes > 0 -> {
                    append(if (minutes == 1L) "1 minute" else "$minutes minutes")
                    append(" remaining")
                }
                else -> {
                    append(if (seconds == 1L) "1 second" else "$seconds seconds")
                    append(" remaining")
                }
            }
        }
    }

    fun homeGreeting(rawName: String, hour: Int): String {
        val part = when {
            hour < 5 -> "Still up"
            hour < 12 -> "Good morning"
            hour < 18 -> "Good afternoon"
            else -> "Good evening"
        }
        val name = rawName.trim()
        return if (name.isEmpty()) part else "$part, $name"
    }
}
