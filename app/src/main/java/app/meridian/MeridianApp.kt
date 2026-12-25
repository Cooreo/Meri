package app.meridian

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.meridian.ui.EditorScreen
import app.meridian.ui.ListScreen
import app.meridian.ui.SettingsScreen
import app.meridian.ui.theme.MeridianTheme

@Composable
fun MeridianApp(viewModel: MeridianViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    val systemDark = configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val dark = when (state.themeMode) {
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
        ThemeMode.System -> systemDark
    }
    var screen by rememberSaveable { mutableStateOf("list") }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportBackup(uri) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importBackup(uri) }

    BackHandler(enabled = screen != "list") {
        screen = "list"
        editingId = null
    }

    MeridianTheme(darkTheme = dark) {
        when (screen) {
            "editor" -> EditorScreen(
                event = state.events.firstOrNull { it.id == editingId },
                now = state.now,
                onSave = { event ->
                    viewModel.saveEvent(event)
                    screen = "list"
                    editingId = null
                },
                onDelete = { event ->
                    viewModel.deleteEvent(event)
                    screen = "list"
                    editingId = null
                },
                onCancel = {
                    screen = "list"
                    editingId = null
                },
                onNotice = viewModel::showNotice
            )
            "settings" -> SettingsScreen(
                state = state,
                onThemeMode = viewModel::setThemeMode,
                onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                onBack = { screen = "list" }
            )
            else -> ListScreen(
                state = state,
                clock = viewModel.clock,
                dark = dark,
                onAdd = {
                    editingId = null
                    screen = "editor"
                },
                onEdit = { event ->
                    editingId = event.id
                    screen = "editor"
                },
                onSettings = { screen = "settings" },
                onExport = { exportLauncher.launch("meridian-backup.json") },
                onImport = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                onInstallUpdate = viewModel::downloadAndInstall,
                onUndo = viewModel::undoDelete,
                onDismissNotice = viewModel::clearNotice
            )
        }
    }
}
