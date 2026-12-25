package app.meridian

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Environment
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.meridian.data.EventEntity
import app.meridian.data.MeridianDatabase
import app.meridian.data.ReminderScheduler
import app.meridian.domain.Category
import app.meridian.domain.ReminderOffset
import java.io.File
import java.time.Clock
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MeridianInstrumentedTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        runBlocking { MeridianDatabase.get(context).eventDao().clear() }
    }

    @Test
    fun captureRealScreensInBothThemes() {
        val now = ZonedDateTime.now()
        val upcoming = now.plusHours(2).withNano(0)
        val past = now.minusDays(1).withNano(0)
        runBlocking {
            val dao = MeridianDatabase.get(context).eventDao()
            dao.insert(scheduledEvent("Design review", upcoming, Category.Work))
            dao.insert(scheduledEvent("Dentist", past, Category.Health))
        }
        capture("Dark", "home-dark.png")
        capture("Light", "home-light.png")
    }

    @Test
    fun tenSecondReminderFiresAfterTaskIsRemoved() {
        val event = EventEntity(
            title = "10 second reminder",
            instantEpochMillis = System.currentTimeMillis() + 10_000,
            reminderOffsets = ReminderOffset.AtStart.name,
            createdAtEpochMillis = System.currentTimeMillis()
        )
        val id = runBlocking { MeridianDatabase.get(context).eventDao().insert(event) }
        val scheduled = event.copy(id = id)
        val scheduler = ReminderScheduler(context, Clock.systemDefaultZone())
        scheduler.schedule(scheduled)
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { it.finishAffinity() }
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val deadline = System.currentTimeMillis() + 30_000
        var found = false
        while (System.currentTimeMillis() < deadline && !found) {
            found = notificationManager.activeNotifications.any {
                it.packageName == context.packageName &&
                    it.notification.extras.getString(Notification.EXTRA_TITLE) == event.title
            }
            if (!found) Thread.sleep(500)
        }
        assertTrue("The 10-second reminder did not post a notification", found)
        scheduler.cancel(id)
        scenario.close()
    }

    private fun scheduledEvent(title: String, start: ZonedDateTime, category: Category) = EventEntity(
        title = title,
        localDate = start.toLocalDate().toString(),
        localTime = start.toLocalTime().toString(),
        zoneId = start.zone.id,
        category = category,
        createdAtEpochMillis = System.currentTimeMillis() - 3_600_000
    )

    private fun capture(theme: String, filename: String) {
        context.getSharedPreferences("meridian_settings", Context.MODE_PRIVATE)
            .edit().putString("theme_mode", theme).commit()
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        Thread.sleep(750)
        var activity: MainActivity? = null
        scenario.onActivity { activity = it }
        val view = activity!!.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val directory = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "screenshots")
        directory.mkdirs()
        File(directory, filename).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        scenario.close()
    }
}
