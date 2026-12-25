package app.meridian

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.meridian.data.BackupCodec
import app.meridian.data.EventEntity
import app.meridian.data.EventRepository
import app.meridian.data.MeridianDatabase
import app.meridian.data.ReminderScheduler
import app.meridian.update.ApkInstaller
import app.meridian.update.GitHubUpdateChecker
import app.meridian.update.InstallResult
import app.meridian.update.UpdateCheckResult
import java.time.Clock
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ThemeMode { Light, Dark, System }

data class UiState(
    val events: List<EventEntity> = emptyList(),
    val now: ZonedDateTime = ZonedDateTime.now(),
    val themeMode: ThemeMode = ThemeMode.System,
    val notice: String? = null,
    val deletedEvent: EventEntity? = null,
    val updateAvailable: UpdateCheckResult? = null,
    val updateChecking: Boolean = false
)

class MeridianViewModel : AndroidViewModel {
    private val repository: EventRepository
    private val scheduler: ReminderScheduler
    private val updateChecker: GitHubUpdateChecker
    private val preferences: android.content.SharedPreferences
    private val _uiState = MutableStateFlow(UiState())
    val uiState = _uiState.asStateFlow()

    constructor(application: Application) : this(application, Clock.systemDefaultZone())

    constructor(application: Application, clock: Clock) : super(application) {
        this.clock = clock
        repository = EventRepository(MeridianDatabase.get(application).eventDao())
        scheduler = ReminderScheduler(application, clock)
        updateChecker = GitHubUpdateChecker(application)
        preferences = application.getSharedPreferences("meridian_settings", android.content.Context.MODE_PRIVATE)
        _uiState.value = UiState(now = ZonedDateTime.now(clock), themeMode = readTheme())
        viewModelScope.launch {
            repository.events.collect { events ->
                _uiState.update { it.copy(events = events) }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(1_000)
                _uiState.update { it.copy(now = ZonedDateTime.now(clock)) }
            }
        }
        checkForUpdates(manual = false)
    }

    val clock: Clock

    fun saveEvent(event: EventEntity) {
        viewModelScope.launch {
            val id = repository.save(event)
            val saved = repository.get(id) ?: event.copy(id = id)
            scheduler.schedule(saved)
            _uiState.update { it.copy(notice = "Event saved.", deletedEvent = null) }
        }
    }

    fun deleteEvent(event: EventEntity) {
        viewModelScope.launch {
            scheduler.cancel(event.id)
            repository.delete(event)
            _uiState.update { it.copy(deletedEvent = event, notice = "Event deleted.") }
        }
    }

    fun undoDelete() {
        val event = _uiState.value.deletedEvent ?: return
        viewModelScope.launch {
            repository.restore(event)
            scheduler.schedule(event)
            _uiState.update { it.copy(deletedEvent = null, notice = "Event restored.") }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        preferences.edit().putString("theme_mode", mode.name).apply()
        _uiState.update { it.copy(themeMode = mode) }
    }

    private fun readTheme(): ThemeMode = runCatching {
        ThemeMode.valueOf(preferences.getString("theme_mode", ThemeMode.System.name) ?: ThemeMode.System.name)
    }.getOrDefault(ThemeMode.System)

    fun checkForUpdates(manual: Boolean) {
        if (_uiState.value.updateChecking) return
        _uiState.update { it.copy(updateChecking = true) }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { updateChecker.check() }
                _uiState.update {
                    it.copy(
                        updateAvailable = if (result.available) result else null,
                        updateChecking = false,
                        notice = when {
                            result.available && manual -> "Update available."
                            result.available -> it.notice
                            manual -> "Up to date."
                            else -> it.notice
                        }
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(updateChecking = false, notice = if (manual) "Update check unavailable." else it.notice)
                }
            }
        }
    }

    fun downloadAndInstall() {
        val url = _uiState.value.updateAvailable?.downloadUrl
        if (url.isNullOrBlank()) {
            _uiState.update { it.copy(notice = "Update check unavailable.") }
            return
        }
        viewModelScope.launch {
            try {
                val apk = withContext(Dispatchers.IO) { updateChecker.download(url) }
                when (val result = ApkInstaller.install(getApplication(), apk)) {
                    is InstallResult.Success -> _uiState.update { it.copy(notice = "Confirm installation in Android.") }
                    is InstallResult.Error -> _uiState.update { it.copy(notice = result.message) }
                }
            } catch (error: Exception) {
                _uiState.update { it.copy(notice = "The update could not be downloaded.") }
            }
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = BackupCodec.encode(repository.all())
                val context = getApplication<Application>()
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("No output stream")
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    _uiState.update { it.copy(notice = "Backup exported.") }
                }
            } catch (error: Exception) {
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    _uiState.update { it.copy(notice = "Backup could not be exported.") }
                }
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("No input stream")
                val events = BackupCodec.decode(json)
                repository.import(events)
                scheduler.rescheduleAll()
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    _uiState.update { it.copy(notice = "Imported ${events.size} events.") }
                }
            } catch (error: Exception) {
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    _uiState.update { it.copy(notice = "Backup could not be imported.") }
                }
            }
        }
    }

    fun showNotice(message: String) {
        _uiState.update { it.copy(notice = message) }
    }

    fun clearNotice() {
        _uiState.update { it.copy(notice = null) }
    }
}
