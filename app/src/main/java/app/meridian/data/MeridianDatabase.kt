package app.meridian.data

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import android.content.Context
import kotlinx.coroutines.flow.Flow

@Database(entities = [EventEntity::class], version = 1, exportSchema = false)
@TypeConverters(EventConverters::class)
abstract class MeridianDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao

    companion object {
        @Volatile
        private var instance: MeridianDatabase? = null

        fun get(context: Context): MeridianDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                MeridianDatabase::class.java,
                "meridian.db"
            ).build().also { instance = it }
        }
    }
}

@androidx.room.Dao
interface EventDao {
    @androidx.room.Query("SELECT * FROM events ORDER BY createdAtEpochMillis ASC")
    fun observeAll(): Flow<List<EventEntity>>

    @androidx.room.Query("SELECT * FROM events")
    suspend fun getAll(): List<EventEntity>

    @androidx.room.Query("SELECT * FROM events WHERE id = :id")
    suspend fun get(id: Long): EventEntity?

    @androidx.room.Insert
    suspend fun insert(event: EventEntity): Long

    @androidx.room.Insert
    suspend fun insertAll(events: List<EventEntity>)

    @androidx.room.Update
    suspend fun update(event: EventEntity)

    @androidx.room.Delete
    suspend fun delete(event: EventEntity)

    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun restore(event: EventEntity)

    @androidx.room.Query("DELETE FROM events")
    suspend fun clear()
}
