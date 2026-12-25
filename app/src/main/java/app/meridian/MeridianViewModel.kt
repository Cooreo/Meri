package app.meridian

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.meridian.data.BackupCodec
import app.meridian.data.EventEntity
import app.meridian.data.EventRepository
import app.meridian.data.MeridianDatabase
import app.meridian.data.ReminderScheduler
import app.meridian.domain.Category
import app.meridian.domain.ReminderOffset
import app.meridian.domain.Repeat
import app.meridian.update.ApkInstaller
import app.meridian.update.GitHubUpdateChecker
import app.meridian.update.InstallResult
import app.meridian.update.UpdateCheckResult
import app.meridian.voice.VoiceLines
import app.meridian.widget.NextEventWidget
import java.time.Clock
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiState(
    val events: List<EventEntity> = emptyList(),
    val now: ZonedDateTime = ZonedDateTime.now(),
    val notice: String? = null,
    val deletedEvent: EventEntity? = null,
    val updateAvailable: UpdateCheckResult? = null,
    val updateChecking: Boolean = false,
    val updateDownloading: Boolean = false,
    val voiceMuted: Boolean = false,
    val blobEnabled: Boolean = false,
    val userName: String = "Boss",
    val activeBlobLine: String? = null,
    val showBlobOverlay: Boolean = false,
    val eventsLoaded: Boolean = false
)

class MeridianViewModel : AndroidViewModel {
    private val repository: EventRepository
    private val scheduler: ReminderScheduler
    private val updateChecker: GitHubUpdateChecker
    private val preferences: android.content.SharedPreferences
    private val _uiState = MutableStateFlow(UiState())
    val uiState = _uiState.asStateFlow()
    private var startupBlobHandled = false

    constructor(application: Application) : this(application, Clock.systemDefaultZone())

    constructor(application: Application, clock: Clock) : super(application) {
        this.clock = clock
        repository = EventRepository(MeridianDatabase.get(application).eventDao())
        scheduler = ReminderScheduler(application, clock)
        updateChecker = GitHubUpdateChecker(application)
        preferences = application.getSharedPreferences("meridian_settings", Context.MODE_PRIVATE)
        val blobEnabled = preferences.getBoolean(KEY_BLOB_ENABLED, false)
        val voiceMuted = preferences.getBoolean(KEY_VOICE_MUTED, false)
        val userName = preferences.getString(KEY_USER_NAME, DEFAULT_NAME) ?: DEFAULT_NAME
        _uiState.value = UiState(
            now = ZonedDateTime.now(clock),
            voiceMuted = voiceMuted,
            blobEnabled = blobEnabled,
            userName = userName
        )
        viewModelScope.launch {
            repository.events.collect { events ->
                val shouldLaunchBlob = !startupBlobHandled && _uiState.value.blobEnabled
                if (shouldLaunchBlob) startupBlobHandled = true
                val line = if (shouldLaunchBlob) {
                    VoiceLines.buildLine(
                        events = events,
                        now = ZonedDateTime.now(clock),
                        clock = clock,
                        rawName = _uiState.value.userName
                    )
                } else null
                _uiState.update { state ->
                    state.copy(
                        events = events,
                        eventsLoaded = true,
                        showBlobOverlay = if (shouldLaunchBlob) true else state.showBlobOverlay,
                        activeBlobLine = line ?: state.activeBlobLine
                    )
                }
                NextEventWidget.refreshAll(getApplication())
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

    fun dismissBlobOverlay() {
        _uiState.update { it.copy(showBlobOverlay = false) }
    }

    fun previewVoiceBlob() {
        val current = _uiState.value
        val line = VoiceLines.buildLine(
            events = current.events,
            now = ZonedDateTime.now(clock),
            clock = clock,
            rawName = current.userName
        )
        _uiState.update { it.copy(showBlobOverlay = true, activeBlobLine = line) }
    }

    fun setVoiceMuted(muted: Boolean) {
        preferences.edit().putBoolean(KEY_VOICE_MUTED, muted).apply()
        _uiState.update { it.copy(voiceMuted = muted) }
    }

    fun setBlobEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_BLOB_ENABLED, enabled).apply()
        _uiState.update {
            it.copy(
                blobEnabled = enabled,
                showBlobOverlay = if (!enabled) false else it.showBlobOverlay
            )
        }
    }

    fun setUserName(name: String) {
        val clean = name.trim().ifEmpty { DEFAULT_NAME }.take(32)
        preferences.edit().putString(KEY_USER_NAME, clean).apply()
        _uiState.update { it.copy(userName = clean, notice = "Saved name.") }
    }

    fun quickAddEvent(title: String, offsetSeconds: Long, category: Category = Category.Other) {
        val now = ZonedDateTime.now(clock)
        val target = now.toInstant().plusSeconds(offsetSeconds)
        val event = EventEntity(
            title = title,
            instantEpochMillis = target.toEpochMilli(),
            category = category,
            repeat = Repeat.None,
            reminderOffsets = ReminderOffset.AtStart.name,
            createdAtEpochMillis = now.toInstant().toEpochMilli()
        )
        saveEvent(event)
    }

    fun saveEvent(event: EventEntity) {
        viewModelScope.launch {
            val id = repository.save(event)
            val saved = repository.get(id) ?: event.copy(id = id)
            scheduler.schedule(saved)
            NextEventWidget.refreshAll(getApplication())
            _uiState.update { it.copy(notice = "Event saved.", deletedEvent = null) }
        }
    }

    fun deleteEvent(event: EventEntity) {
        viewModelScope.launch {
            scheduler.cancel(event.id)
            repository.delete(event)
            NextEventWidget.refreshAll(getApplication())
            _uiState.update { it.copy(deletedEvent = event, notice = "Event deleted.") }
        }
    }

    fun undoDelete() {
        val event = _uiState.value.deletedEvent ?: return
        viewModelScope.launch {
            repository.restore(event)
            scheduler.schedule(event)
            NextEventWidget.refreshAll(getApplication())
            _uiState.update { it.copy(deletedEvent = null, notice = "Event restored.") }
        }
    }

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
                            result.available && manual -> "Update ${result.versionName} available."
                            result.available -> it.notice
                            manual -> "You are up to date."
                            else -> it.notice
                        }
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(updateChecking = false, notice = if (manual) "Update check unavailable." else it.notice)
                }
            }
        }
    }

    fun downloadAndInstall() {
        if (_uiState.value.updateDownloading) return
        val url = _uiState.value.updateAvailable?.downloadUrl
        if (url.isNullOrBlank()) {
            _uiState.update { it.copy(notice = "Update check unavailable.") }
            return
        }
        val app = getApplication<Application>()
        if (!ApkInstaller.canInstallPackages(app)) {
            ApkInstaller.openInstallPermissionSettings(app)
            _uiState.update {
                it.copy(notice = "Allow Meridian to install updates in Settings, then tap Install again.")
            }
            return
        }
        _uiState.update { it.copy(updateDownloading = true, notice = "Downloading update...") }
        viewModelScope.launch {
            try {
                val apk = withContext(Dispatchers.IO) { updateChecker.download(url) }
                when (val result = ApkInstaller.install(app, apk)) {
                    is InstallResult.Success -> _uiState.update {
                        it.copy(updateDownloading = false, notice = "Confirm installation in Android.")
                    }
                    is InstallResult.NeedsPermission -> _uiState.update {
                        it.copy(
                            updateDownloading = false,
                            notice = "Allow Meridian to install updates in Settings, then tap Install again."
                        )
                    }
                    is InstallResult.Error -> _uiState.update {
                        it.copy(updateDownloading = false, notice = result.message)
                    }
                }
            } catch (error: Exception) {
                val detail = error.message?.takeIf { it.isNotBlank() } ?: "The update could not be downloaded."
                _uiState.update { it.copy(updateDownloading = false, notice = detail) }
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
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(notice = "Backup exported.") }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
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
                NextEventWidget.refreshAll(getApplication())
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(notice = "Imported ${events.size} events.") }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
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

    companion object {
        const val DEFAULT_NAME = "Boss"
        private const val KEY_VOICE_MUTED = "voice_muted"
        private const val KEY_BLOB_ENABLED = "blob_enabled"
        private const val KEY_USER_NAME = "user_name"
    }
}
