package app.meridian.domain

import java.time.ZonedDateTime

enum class Category(val label: String) {
    Work("Work"),
    Personal("Personal"),
    Health("Health"),
    Travel("Travel"),
    Other("Other")
}

enum class Repeat(val label: String) {
    None("None"),
    Daily("Daily"),
    Weekly("Weekly"),
    Monthly("Monthly"),
    Yearly("Yearly")
}

enum class ReminderOffset(val label: String, val seconds: Long) {
    AtStart("At start", 0),
    TenMinutes("10 min before", 10 * 60),
    OneHour("1 h before", 60 * 60),
    OneDay("1 day before", 24 * 60 * 60)
}

data class Occurrence(
    val event: app.meridian.data.EventEntity,
    val start: ZonedDateTime
)

data class ReminderTrigger(
    val eventId: Long,
    val occurrenceStartEpochMillis: Long,
    val offset: ReminderOffset,
    val triggerAtEpochMillis: Long
)
