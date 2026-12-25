package app.meridian

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.meridian.data.EventEntity
import app.meridian.data.MeridianDatabase
import app.meridian.data.ReminderScheduler
import app.meridian.domain.Category
import app.meridian.domain.ReminderOffset
import app.meridian.domain.Repeat
import java.io.File
import java.time.Clock
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MeridianInstrumentedTest {
    private lateinit var context: Context

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("meridian_settings", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("blob_enabled", false)
            .putBoolean("voice_muted", true)
            .putString("user_name", "Boss")
            .commit()
    }

    @Test
    fun captureAllRedesignScreens() {
        val now = ZonedDateTime.now().withNano(0)
        runBlocking {
            val dao = MeridianDatabase.get(context).eventDao()
            dao.clear()
            dao.insert(
                scheduledEvent(
                    title = "Product launch",
                    start = now.plusHours(3).plusMinutes(42),
                    category = Category.Work,
                    createdAgoMinutes = 260
                )
            )
            dao.insert(
                scheduledEvent(
                    title = "Flight to Tokyo",
                    start = now.plusDays(4).plusHours(6),
                    category = Category.Travel,
                    createdAgoMinutes = 10_000
                )
            )
            dao.insert(
                scheduledEvent(
                    title = "Dentist checkup",
                    start = now.plusDays(9).withHour(10).withMinute(30),
                    category = Category.Health,
                    repeat = Repeat.Monthly,
                    createdAgoMinutes = 14_000
                )
            )
            dao.insert(
                scheduledEvent(
                    title = "Mom's birthday",
                    start = now.plusDays(14).withHour(9).withMinute(0),
                    category = Category.Personal,
                    repeat = Repeat.Yearly,
                    createdAgoMinutes = 20_000
                )
            )
            dao.insert(
                scheduledEvent(
                    title = "Design review",
                    start = now.minusDays(1),
                    category = Category.Work,
                    createdAgoMinutes = 5_000
                )
            )
        }

        // Wait for Room flow to populate
        waitAndSave("home.png", 1200)

        // Month tab
        composeRule.onNodeWithContentDescription("Month").performClick()
        waitAndSave("month.png", 800)

        // Search tab
        composeRule.onNodeWithContentDescription("Search").performClick()
        waitAndSave("search.png", 800)

        // Settings tab
        composeRule.onNodeWithContentDescription("Settings").performClick()
        waitAndSave("settings.png", 800)

        // Preview Voice Blob directly from Settings (scroll into view first on shorter screens)
        composeRule.onNodeWithText("Preview greeting").performScrollTo().performClick()
        waitAndSave("voice-blob.png", 950)

        // Tap center to dismiss overlay
        InstrumentationRegistry.getInstrumentation().uiAutomation.apply {
            val d = context.resources.displayMetrics
            val down = android.view.MotionEvent.obtain(
                android.os.SystemClock.uptimeMillis(),
                android.os.SystemClock.uptimeMillis(),
                android.view.MotionEvent.ACTION_DOWN,
                d.widthPixels / 2f,
                d.heightPixels / 2f,
                0
            )
            val up = android.view.MotionEvent.obtain(
                android.os.SystemClock.uptimeMillis(),
                android.os.SystemClock.uptimeMillis() + 50,
                android.view.MotionEvent.ACTION_UP,
                d.widthPixels / 2f,
                d.heightPixels / 2f,
                0
            )
            injectInputEvent(down, true)
            injectInputEvent(up, true)
            down.recycle()
            up.recycle()
        }
        composeRule.waitForIdle()
        Thread.sleep(500)

        // Add Event Editor
        composeRule.onNodeWithContentDescription("Add event").performClick()
        waitAndSave("editor.png", 800)

        // Back to home & clear events to capture designed empty state
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Home").performClick()
        composeRule.waitForIdle()

        runBlocking { MeridianDatabase.get(context).eventDao().clear() }
        waitAndSave("home-empty.png", 1200)
    }

    @Test
    fun tenSecondReminderFiresAfterTaskIsRemoved() {
        val event = EventEntity(
            title = "10 second reminder",
            instantEpochMillis = System.currentTimeMillis() + 10_000,
            reminderOffsets = ReminderOffset.AtStart.name,
            createdAtEpochMillis = System.currentTimeMillis()
        )
        val id = runBlocking {
            val dao = MeridianDatabase.get(context).eventDao()
            dao.clear()
            dao.insert(event)
        }
        val scheduled = event.copy(id = id)
        val scheduler = ReminderScheduler(context, Clock.systemDefaultZone())
        scheduler.schedule(scheduled)
        composeRule.activityRule.scenario.onActivity { it.finishAffinity() }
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
    }

    private fun scheduledEvent(
        title: String,
        start: ZonedDateTime,
        category: Category,
        repeat: Repeat = Repeat.None,
        createdAgoMinutes: Long = 120
    ) = EventEntity(
        title = title,
        localDate = start.toLocalDate().toString(),
        localTime = start.toLocalTime().toString(),
        zoneId = start.zone.id,
        category = category,
        repeat = repeat,
        createdAtEpochMillis = System.currentTimeMillis() - createdAgoMinutes * 60_000L
    )

    private fun waitAndSave(filename: String, pauseMs: Long) {
        composeRule.waitForIdle()
        Thread.sleep(pauseMs)
        saveScreen(filename)
    }

    private fun saveScreen(filename: String) {
        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        var bitmap: Bitmap? = null
        repeat(4) {
            if (bitmap == null) {
                bitmap = runCatching { uiAutomation.takeScreenshot() }.getOrNull()
                if (bitmap == null) Thread.sleep(250)
            }
        }
        val finalBitmap = bitmap ?: run {
            var activity: MainActivity? = null
            composeRule.activityRule.scenario.onActivity { activity = it }
            val view = activity!!.window.decorView
            Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888).also { bmp ->
                view.draw(android.graphics.Canvas(bmp))
            }
        }
        val directory = File(context.filesDir, "screenshots")
        directory.mkdirs()
        File(directory, filename).outputStream().use {
            finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
