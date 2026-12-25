package app.meridian.domain

import app.meridian.data.EventEntity
import app.meridian.data.offsets
import java.time.Instant

data class EventDraft(
    val id: Long = 0,
    val title: String = "",
    val localDate: String? = null,
    val localTime: String? = null,
    val zoneId: String? = null,
    val instantEpochMillis: Long? = null,
    val category: Category = Category.Other,
    val repeat: Repeat = Repeat.None,
    val reminders: Set<ReminderOffset> = emptySet(),
    val createdAtEpochMillis: Long = 0
) {
    fun toEntity(): EventEntity = EventEntity(
        id = id,
        title = title.trim(),
        localDate = localDate,
        localTime = localTime,
        zoneId = zoneId,
        instantEpochMillis = instantEpochMillis,
        category = category,
        repeat = repeat,
        reminderOffsets = reminders.sortedBy { it.ordinal }.joinToString(",") { it.name },
        createdAtEpochMillis = createdAtEpochMillis
    )

    companion object {
        fun from(event: EventEntity): EventDraft = EventDraft(
            id = event.id,
            title = event.title,
            localDate = event.localDate,
            localTime = event.localTime,
            zoneId = event.zoneId,
            instantEpochMillis = event.instantEpochMillis,
            category = event.category,
            repeat = event.repeat,
            reminders = event.offsets().toSet(),
            createdAtEpochMillis = event.createdAtEpochMillis
        )

        fun quick(
            title: String,
            instant: Instant,
            createdAtEpochMillis: Long = System.currentTimeMillis()
        ): EventDraft = EventDraft(
            title = title,
            instantEpochMillis = instant.toEpochMilli(),
            reminders = setOf(ReminderOffset.AtStart),
            createdAtEpochMillis = createdAtEpochMillis
        )
    }
}
