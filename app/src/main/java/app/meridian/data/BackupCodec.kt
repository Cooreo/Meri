package app.meridian.data

import app.meridian.domain.Category
import app.meridian.domain.Repeat
import org.json.JSONArray
import org.json.JSONObject

object BackupCodec {
    fun encode(events: List<EventEntity>): String {
        val array = JSONArray()
        events.forEach { event ->
            array.put(
                JSONObject()
                    .put("title", event.title)
                    .put("localDate", event.localDate)
                    .put("localTime", event.localTime)
                    .put("zoneId", event.zoneId)
                    .put("instantEpochMillis", event.instantEpochMillis)
                    .put("category", event.category.name)
                    .put("repeat", event.repeat.name)
                    .put("reminders", event.reminderOffsets)
                    .put("createdAtEpochMillis", event.createdAtEpochMillis)
            )
        }
        return JSONObject().put("version", 1).put("events", array).toString(2)
    }

    fun decode(json: String): List<EventEntity> {
        val root = JSONObject(json)
        require(root.getInt("version") == 1) { "Unsupported backup version" }
        val array = root.getJSONArray("events")
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val title = item.getString("title").trim()
            require(title.isNotEmpty()) { "Event title is empty" }
            val instant = if (item.isNull("instantEpochMillis")) null else item.getLong("instantEpochMillis")
            val localDate = optionalString(item, "localDate")
            val localTime = optionalString(item, "localTime")
            require(instant != null || (localDate != null && localTime != null)) { "Event time is missing" }
            EventEntity(
                title = title,
                localDate = localDate,
                localTime = localTime,
                zoneId = optionalString(item, "zoneId"),
                instantEpochMillis = instant,
                category = Category.valueOf(item.getString("category")),
                repeat = Repeat.valueOf(item.getString("repeat")),
                reminderOffsets = item.optString("reminders", ""),
                createdAtEpochMillis = item.getLong("createdAtEpochMillis")
            )
        }
    }

    private fun optionalString(obj: JSONObject, key: String): String? =
        if (obj.isNull(key)) null else obj.getString(key)
}
