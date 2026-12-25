package app.meridian.domain

import app.meridian.data.EventEntity
import app.meridian.data.offsets
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Period
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min

object EventTimeLogic {
    private val dateTimeFormat: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH)

    fun eventStart(event: EventEntity, clock: Clock): ZonedDateTime? {
        event.instantEpochMillis?.let { epochMillis ->
            return Instant.ofEpochMilli(epochMillis).atZone(clock.zone)
        }
        val date = event.localDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
        val time = event.localTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: return null
        val zone = event.zoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: clock.zone
        return ZonedDateTime.of(date, time, zone)
    }

    fun occurrencesBetween(
        event: EventEntity,
        from: ZonedDateTime,
        to: ZonedDateTime,
        clock: Clock
    ): List<Occurrence> {
        val first = eventStart(event, clock) ?: return emptyList()
        if (from.isAfter(to)) return emptyList()
        if (event.repeat == Repeat.None) {
            return if (!first.isBefore(from) && !first.isAfter(to)) listOf(Occurrence(event, first)) else emptyList()
        }
        // Quick-entry events are instants and intentionally have no repeating local series.
        if (event.instantEpochMillis != null) {
            return if (!first.isBefore(from) && !first.isAfter(to)) listOf(Occurrence(event, first)) else emptyList()
        }

        val zone = first.zone
        val fromDate = from.withZoneSameInstant(zone).toLocalDate().minusDays(1)
        val toDate = to.withZoneSameInstant(zone).toLocalDate().plusDays(1)
        val firstDate = first.toLocalDate()
        val result = mutableListOf<Occurrence>()

        fun addIfInRange(date: LocalDate) {
            val start = ZonedDateTime.of(date, first.toLocalTime(), zone)
            if (!start.isBefore(from) && !start.isAfter(to)) result += Occurrence(event, start)
        }

        when (event.repeat) {
            Repeat.Daily -> {
                var date = firstDate
                while (date.isBefore(fromDate)) date = date.plusDays(1)
                while (!date.isAfter(toDate)) {
                    addIfInRange(date)
                    date = date.plusDays(1)
                }
            }
            Repeat.Weekly -> {
                var date = firstDate
                while (date.isBefore(fromDate)) date = date.plusWeeks(1)
                while (!date.isAfter(toDate)) {
                    addIfInRange(date)
                    date = date.plusWeeks(1)
                }
            }
            Repeat.Monthly -> {
                var month = YearMonth.from(firstDate)
                val lastMonth = YearMonth.from(toDate)
                while (month.isBefore(YearMonth.from(fromDate))) month = month.plusMonths(1)
                while (!month.isAfter(lastMonth)) {
                    val day = min(firstDate.dayOfMonth, month.lengthOfMonth())
                    addIfInRange(month.atDay(day))
                    month = month.plusMonths(1)
                }
            }
            Repeat.Yearly -> {
                var year = firstDate.year
                val lastYear = toDate.year
                while (year < fromDate.year) year++
                while (year <= lastYear) {
                    val month = YearMonth.of(year, firstDate.month)
                    val day = min(firstDate.dayOfMonth, month.lengthOfMonth())
                    addIfInRange(month.atDay(day))
                    year++
                }
            }
            Repeat.None -> Unit
        }
        return result.distinctBy { it.start.toInstant() }
    }

    fun nextOccurrence(event: EventEntity, now: ZonedDateTime, clock: Clock): Occurrence? {
        val first = eventStart(event, clock) ?: return null
        if (event.repeat == Repeat.None || event.instantEpochMillis != null) {
            return if (!first.isBefore(now.minusSeconds(5))) Occurrence(event, first) else null
        }
        val candidates = occurrencesBetween(event, now.minusDays(1), now.plusYears(2), clock).toMutableList()
        if (!first.isBefore(now)) candidates += Occurrence(event, first)
        return candidates
            .filter { !it.start.isBefore(now.minusSeconds(5)) }
            .minByOrNull { it.start.toInstant().toEpochMilli() }
    }

    fun previousOccurrence(
        event: EventEntity,
        occurrence: Occurrence,
        clock: Clock
    ): Occurrence? {
        if (event.repeat == Repeat.None || event.instantEpochMillis != null) return null
        val previous = occurrencesBetween(
            event,
            occurrence.start.minusYears(2),
            occurrence.start.minusNanos(1),
            clock
        ).maxByOrNull { it.start.toInstant().toEpochMilli() }
        return previous
    }

    fun progress(event: EventEntity, occurrence: Occurrence, now: ZonedDateTime, clock: Clock): Float {
        val startMillis = occurrence.start.toInstant().toEpochMilli()
        val previousMillis = previousOccurrence(event, occurrence, clock)?.start?.toInstant()?.toEpochMilli()
            ?: event.createdAtEpochMillis
        val nowMillis = now.toInstant().toEpochMilli()
        if (nowMillis <= previousMillis) return 0f
        if (nowMillis >= startMillis) return 1f
        val duration = startMillis - previousMillis
        if (duration <= 0) return 1f
        return ((nowMillis - previousMillis).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }

    fun occurrencesForList(events: List<EventEntity>, now: ZonedDateTime, clock: Clock): List<Occurrence> {
        val result = mutableListOf<Occurrence>()
        events.forEach { event ->
            val first = eventStart(event, clock)
            if (event.repeat == Repeat.None || event.instantEpochMillis != null) {
                first?.let { result += Occurrence(event, it) }
                return@forEach
            }
            val next = nextOccurrence(event, now, clock)
            if (next != null) {
                result += next
                previousOccurrence(event, next, clock)?.let { result += it }
            } else {
                first?.let { result += Occurrence(event, it) }
            }
        }
        return result.sortedBy { it.start.toInstant().toEpochMilli() }
    }

    fun topOccurrence(events: List<EventEntity>, now: ZonedDateTime, clock: Clock): Occurrence? =
        events.mapNotNull { nextOccurrence(it, now, clock) }
            .minByOrNull { it.start.toInstant().toEpochMilli() }

    fun isCompleted(occurrence: Occurrence, now: ZonedDateTime): Boolean {
        val elapsed = Duration.between(occurrence.start.toInstant(), now.toInstant()).toMillis()
        return elapsed in 0..5_000
    }

    fun formatRemaining(start: ZonedDateTime, now: ZonedDateTime): String {
        val seconds = Duration.between(now.toInstant(), start.toInstant()).seconds
        if (seconds <= 0) return "Completed"
        if (seconds < 24 * 60 * 60) {
            val hours = seconds / 3600
            val minutes = (seconds % 3600) / 60
            val secs = seconds % 60
            return "%d:%02d:%02d".format(hours, minutes, secs)
        }
        if (seconds < 30L * 24 * 60 * 60) {
            val days = seconds / (24 * 60 * 60)
            val hours = (seconds % (24 * 60 * 60)) / 3600
            return "${days.dayLabel()} ${hours.hourLabel()}"
        }
        val period = Period.between(now.toLocalDate(), start.toLocalDate())
        return when {
            period.years > 0 -> "${period.years.yearLabel()} ${period.months.monthLabel()}"
            period.months > 0 -> "${period.months.monthLabel()} ${period.days.dayLabel()}"
            else -> "${period.days.dayLabel()}"
        }
    }

    private val compactSameYearFormat = DateTimeFormatter.ofPattern("d MMM, HH:mm")

    fun formatCompactRemaining(start: ZonedDateTime, now: ZonedDateTime): String {
        val seconds = Duration.between(now.toInstant(), start.toInstant()).seconds
        if (seconds <= 0) return "Now"
        if (seconds < 24 * 60 * 60) {
            val hours = seconds / 3600
            val minutes = (seconds % 3600) / 60
            val secs = seconds % 60
            return "%d:%02d:%02d".format(hours, minutes, secs)
        }
        if (seconds < 30L * 24 * 60 * 60) {
            val days = seconds / (24 * 60 * 60)
            val hours = (seconds % (24 * 60 * 60)) / 3600
            return "${days}d ${hours}h"
        }
        val period = Period.between(now.toLocalDate(), start.toLocalDate())
        return when {
            period.years > 0 -> "${period.years}y ${period.months}mo"
            period.months > 0 -> "${period.months}mo ${period.days}d"
            else -> "${period.days}d"
        }
    }

    fun formatCompactDateTime(start: ZonedDateTime, now: ZonedDateTime): String =
        if (start.year == now.year) start.format(compactSameYearFormat) else start.format(dateTimeFormat)

    fun formatDateTime(start: ZonedDateTime): String = start.format(dateTimeFormat)

    private fun Long.dayLabel() = if (this == 1L) "1 day" else "$this days"
    private fun Long.hourLabel() = if (this == 1L) "1 hour" else "$this hours"
    private fun Int.yearLabel() = if (this == 1) "1 year" else "$this years"
    private fun Int.monthLabel() = if (this == 1) "1 month" else "$this months"
    private fun Int.dayLabel() = if (this == 1) "1 day" else "$this days"
}
