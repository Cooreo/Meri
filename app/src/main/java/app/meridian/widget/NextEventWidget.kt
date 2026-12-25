package app.meridian.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import app.meridian.MainActivity
import app.meridian.R
import app.meridian.data.MeridianDatabase
import app.meridian.domain.EventTimeLogic
import java.time.Clock
import java.time.Duration
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NextEventWidget : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, NextEventWidget::class.java))
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { updateWidgets(appContext, manager, ids) }
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val clock = Clock.systemDefaultZone()
            val now = ZonedDateTime.now(clock)
            val events = MeridianDatabase.get(context).eventDao().getAll()
            val top = EventTimeLogic.topOccurrence(events, now, clock)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingOpen = PendingIntent.getActivity(
                context,
                9001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_next_event)
                views.setOnClickPendingIntent(R.id.widget_root, pendingOpen)

                if (top == null) {
                    views.setTextViewText(R.id.widget_category, "")
                    views.setTextViewText(R.id.widget_title, "No upcoming events")
                    views.setTextViewText(R.id.widget_countdown, "All clear")
                    views.setTextViewText(R.id.widget_subtitle, "Tap to add an event")
                    views.setViewVisibility(R.id.widget_chronometer, View.GONE)
                    views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
                    views.setProgressBar(R.id.widget_progress, 100, 0, false)
                } else {
                    val remainingSeconds = Duration.between(now.toInstant(), top.start.toInstant()).seconds
                    val pct = (EventTimeLogic.progress(top.event, top, now, clock) * 100f).toInt().coerceIn(0, 100)
                    views.setTextViewText(R.id.widget_category, top.event.category.label.uppercase())
                    views.setTextViewText(R.id.widget_title, top.event.title)
                    views.setTextViewText(R.id.widget_subtitle, EventTimeLogic.formatDateTime(top.start))
                    views.setProgressBar(R.id.widget_progress, 100, pct, false)

                    if (remainingSeconds in 1..86_400L) {
                        val base = SystemClock.elapsedRealtime() + remainingSeconds * 1_000L
                        views.setChronometer(R.id.widget_chronometer, base, null, true)
                        views.setChronometerCountDown(R.id.widget_chronometer, true)
                        views.setViewVisibility(R.id.widget_chronometer, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_countdown, View.GONE)
                    } else {
                        views.setTextViewText(
                            R.id.widget_countdown,
                            if (remainingSeconds <= 0) "Now" else EventTimeLogic.formatRemaining(top.start, now)
                        )
                        views.setViewVisibility(R.id.widget_chronometer, View.GONE)
                        views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
                    }
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
