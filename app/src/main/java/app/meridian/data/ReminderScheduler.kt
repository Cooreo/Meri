package app.meridian.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import app.meridian.MainActivity
import app.meridian.domain.EventTimeLogic
import app.meridian.domain.ReminderTrigger
import java.time.Clock
import java.time.Instant
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderScheduler(private val context: Context, private val clock: Clock) {
    private val appContext = context.applicationContext

    fun schedule(event: EventEntity) {
        cancel(event.id)
        val trigger = nextTrigger(event) ?: return
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_EVENT_ID, event.id)
            putExtra(ReminderReceiver.EXTRA_OCCURRENCE_START, trigger.occurrenceStartEpochMillis)
            putExtra(ReminderReceiver.EXTRA_OFFSET_SECONDS, trigger.offset.seconds)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            event.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = appContext.getSystemService(AlarmManager::class.java)
        val triggerAt = trigger.triggerAtEpochMillis
        if (Build.VERSION.SDK_INT >= 31 && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            return
        }
        val showIntent = PendingIntent.getActivity(
            appContext,
            event.id.toInt(),
            Intent(appContext, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerAt, showIntent),
            pendingIntent
        )
    }

    fun cancel(eventId: Long) {
        val intent = Intent(appContext, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            eventId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        appContext.getSystemService(AlarmManager::class.java).cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun rescheduleAll() {
        CoroutineScope(Dispatchers.IO).launch {
            val events = MeridianDatabase.get(appContext).eventDao().getAll()
            events.forEach { schedule(it) }
        }
    }

    private fun nextTrigger(event: EventEntity): ReminderTrigger? {
        if (event.offsets().isEmpty()) return null
        val now = ZonedDateTime.now(clock)
        val first = EventTimeLogic.eventStart(event, clock) ?: return null
        val occurrences = EventTimeLogic.occurrencesBetween(
            event,
            now.minusDays(1),
            now.plusYears(2),
            clock
        ).toMutableList()
        if (!first.isBefore(now)) occurrences += app.meridian.domain.Occurrence(event, first)
        var best: ReminderTrigger? = null
        occurrences.forEach { occurrence ->
            event.offsets().forEach { offset ->
                val triggerAt = occurrence.start.toInstant().toEpochMilli() - offset.seconds * 1000
                if (triggerAt > now.toInstant().toEpochMilli() &&
                    (best == null || triggerAt < best!!.triggerAtEpochMillis)
                ) {
                    best = ReminderTrigger(
                        event.id,
                        occurrence.start.toInstant().toEpochMilli(),
                        offset,
                        triggerAt
                    )
                }
            }
        }
        return best
    }
}
