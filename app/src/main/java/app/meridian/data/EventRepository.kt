package app.meridian.data

import kotlinx.coroutines.flow.Flow

class EventRepository(private val dao: EventDao) {
    val events: Flow<List<EventEntity>> = dao.observeAll()

    suspend fun all(): List<EventEntity> = dao.getAll()

    suspend fun get(id: Long): EventEntity? = dao.get(id)

    suspend fun save(event: EventEntity): Long = if (event.id == 0L) {
        dao.insert(event)
    } else {
        dao.update(event)
        event.id
    }

    suspend fun delete(event: EventEntity) = dao.delete(event)

    suspend fun restore(event: EventEntity) = dao.restore(event)

    suspend fun import(events: List<EventEntity>) = dao.insertAll(events.map { it.copy(id = 0) })
}
