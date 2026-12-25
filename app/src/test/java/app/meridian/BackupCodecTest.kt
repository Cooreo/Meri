package app.meridian

import app.meridian.data.BackupCodec
import app.meridian.data.EventEntity
import app.meridian.domain.Category
import app.meridian.domain.Repeat
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupCodecTest {
    @Test
    fun backupRoundTripPreservesEventFields() {
        val event = EventEntity(
            id = 42,
            title = "Dentist",
            localDate = "2026-04-30",
            localTime = "09:30",
            zoneId = "Europe/Warsaw",
            category = Category.Health,
            repeat = Repeat.Yearly,
            reminderOffsets = "AtStart,OneHour",
            createdAtEpochMillis = 123456
        )
        val decoded = BackupCodec.decode(BackupCodec.encode(listOf(event))).single()
        assertEquals(0, decoded.id)
        assertEquals(event.title, decoded.title)
        assertEquals(event.localDate, decoded.localDate)
        assertEquals(event.localTime, decoded.localTime)
        assertEquals(event.zoneId, decoded.zoneId)
        assertEquals(event.category, decoded.category)
        assertEquals(event.repeat, decoded.repeat)
        assertEquals(event.reminderOffsets, decoded.reminderOffsets)
        assertEquals(event.createdAtEpochMillis, decoded.createdAtEpochMillis)
    }
}
