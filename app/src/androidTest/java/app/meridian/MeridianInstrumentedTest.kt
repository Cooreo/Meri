package app.meridian

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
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
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MeridianInstrumentedTest {
    private lateinit var context: Context
    private var scenario: ActivityScenario<MainActivity>? = null

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        // Configure prefs BEFORE MainActivity starts so the startup blob doesn't cover tabs
        context.getSharedPreferences("meridian_settings", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("blob_enabled", false)
            .putBoolean("voice_muted", true)
            .putString("user_name", "Boss")
            .commit()
    }

    @After
    fun tearDown() {
        scenario?.close()
        scenario = null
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

        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitAndSave("home.png", 1600)

        // Month tab
        composeRule.onNodeWithContentDescription("Month").performClick()
        waitAndSave("month.png", 1000)

        // Search tab
        composeRule.onNodeWithContentDescription("Search").performClick()
        waitAndSave("search.png", 1000)

        // Settings tab
        composeRule.onNodeWithContentDescription("Settings").performClick()
        waitAndSave("settings.png", 1000)

        // Preview Voice Blob directly from Settings
        runCatching {
            composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Preview greeting"))
        }
        composeRule.onNodeWithText("Preview greeting").performClick()
        waitAndSave("voice-blob.png", 1000)

        // Tap subtitle prompt to dismiss overlay cleanly
        runCatching {
            composeRule.onNodeWithText("Tap anywhere", substring = true).performClick()
        }
        Thread.sleep(600)
        runCatching { composeRule.waitForIdle() }

        // Ensure overlay is dismissed before tapping + button
        composeRule.waitUntil(timeoutMillis = 8_000) {
            runCatching {
                composeRule.onAllNodes(hasText("Add event"), useUnmergedTree = true)
                true
            }.getOrDefault(false) &&
                runCatching {
                    composeRule.onNodeWithText("Tap anywhere", substring = true).assertDoesNotExist()
                    true
                }.getOrDefault(false)
        }
        Thread.sleep(450)

        // Add Event Editor
        composeRule.onNodeWithContentDescription("Add event").performClick()
        composeRule.waitUntil(timeoutMillis = 6_000) {
            runCatching {
                composeRule.onNodeWithContentDescription("Back").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }
        waitAndSave("editor.png", 900)

        // Verify custom Calendar picker dialog opens & saves a custom event
        composeRule.onNodeWithText("Date", useUnmergedTree = true).performClick()
        composeRule.waitUntil(timeoutMillis = 4_000) {
            runCatching {
                composeRule.onNodeWithText("Select").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }
        waitAndSave("calendar-picker.png", 600)
        composeRule.onNodeWithText("Select").performClick()
        Thread.sleep(300)
        composeRule.onNodeWithContentDescription("Event title").performTextInput("Team offsite")
        Thread.sleep(250)
        // Save custom event and verify it appears on Home (also dismiss notification prompt if any)
        composeRule.onNodeWithText("Save").performClick()
        Thread.sleep(600)
        // Return to Home tab (editor was opened from Settings) and confirm custom event is saved & visible
        composeRule.waitUntil(timeoutMillis = 6_000) {
            runCatching {
                composeRule.onNodeWithContentDescription("Home").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithContentDescription("Home").performClick()
        composeRule.waitUntil(timeoutMillis = 6_000) {
            runCatching {
                composeRule.onNodeWithText("Team offsite").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }
        Thread.sleep(400)

        runBlocking { MeridianDatabase.get(context).eventDao().clear() }
        waitAndSave("home-empty.png", 1400)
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
        scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario?.onActivity { it.finishAffinity() }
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
        runCatching { composeRule.waitForIdle() }
        Thread.sleep(pauseMs)
        saveScreen(filename)
    }

    private fun saveScreen(filename: String) {
        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        var bitmap: Bitmap? = null
        repeat(5) {
            if (bitmap == null) {
                bitmap = runCatching { uiAutomation.takeScreenshot() }.getOrNull()
                if (bitmap == null) Thread.sleep(250)
            }
        }
        val finalBitmap = bitmap ?: run {
            var fallback: Bitmap? = null
            scenario?.onActivity { activity ->
                val view = activity.window.decorView
                val bmp = Bitmap.createBitmap(
                    view.width.coerceAtLeast(1),
                    view.height.coerceAtLeast(1),
                    Bitmap.Config.ARGB_8888
                )
                view.draw(Canvas(bmp))
                fallback = bmp
            }
            checkNotNull(fallback) { "Could not capture screenshot for $filename" }
        }
        val directory = File(context.filesDir, "screenshots")
        directory.mkdirs()
        File(directory, filename).outputStream().use {
            finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
