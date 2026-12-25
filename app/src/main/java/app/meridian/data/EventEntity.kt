package app.meridian.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import app.meridian.domain.Category
import app.meridian.domain.Repeat
import app.meridian.domain.ReminderOffset

@Entity(tableName = "events")
@TypeConverters(EventConverters::class)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val localDate: String? = null,
    val localTime: String? = null,
    val zoneId: String? = null,
    val instantEpochMillis: Long? = null,
    val category: Category = Category.Other,
    val repeat: Repeat = Repeat.None,
    val reminderOffsets: String = "",
    val createdAtEpochMillis: Long
)

class EventConverters {
    @TypeConverter
    fun categoryFromString(value: String): Category = Category.valueOf(value)

    @TypeConverter
    fun categoryToString(value: Category): String = value.name

    @TypeConverter
    fun repeatFromString(value: String): Repeat = Repeat.valueOf(value)

    @TypeConverter
    fun repeatToString(value: Repeat): String = value.name
}

fun EventEntity.offsets(): List<ReminderOffset> = reminderOffsets
    .split(',')
    .mapNotNull { value -> value.takeIf { it.isNotBlank() }?.let { runCatching { ReminderOffset.valueOf(it) }.getOrNull() } }
    .distinct()
