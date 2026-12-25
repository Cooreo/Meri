package app.meridian

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.meridian.ui.EditorScreen
import app.meridian.ui.HomeScreen
import app.meridian.ui.MonthScreen
import app.meridian.ui.SearchScreen
import app.meridian.ui.SettingsScreen
import app.meridian.ui.VoiceBlobOverlay
import app.meridian.ui.components.FloatingNavBar
import app.meridian.ui.components.NavTab
import app.meridian.ui.glass.AmbientOceanBackground
import app.meridian.ui.system.motionAllowed
import app.meridian.ui.theme.Dimens
import app.meridian.ui.theme.LocalMeridianColors
import app.meridian.ui.theme.MeridianTheme
import app.meridian.ui.theme.MeridianType
import java.time.LocalDate

@Composable
fun MeridianApp(viewModel: MeridianViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(NavTab.HOME) }
    var editingOpen by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var prefillDateIso by rememberSaveable { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportBackup(uri) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importBackup(uri) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.notice) {
        state.notice?.let { snackbarHostState.showSnackbar(it) }
        viewModel.clearNotice()
    }

    BackHandler(enabled = editingOpen || currentTab != NavTab.HOME || state.showBlobOverlay) {
        when {
            state.showBlobOverlay -> viewModel.dismissBlobOverlay()
            editingOpen -> {
                editingOpen = false
                editingId = null
                prefillDateIso = null
            }
            else -> currentTab = NavTab.HOME
        }
    }

    MeridianTheme {
        val c = LocalMeridianColors.current
        val animate = motionAllowed()
        val accentGlow = when (currentTab) {
            NavTab.HOME -> Color(0xFF2E7CF6)
            NavTab.MONTH -> Color(0xFF1A84A8)
            NavTab.SEARCH -> Color(0xFF4C5CE6)
            NavTab.SETTINGS -> Color(0xFF1A4B8C)
        }

        Box(Modifier.fillMaxSize()) {
            AmbientOceanBackground(accentGlow = accentGlow)

            AnimatedContent(
                targetState = if (editingOpen) "editor" else currentTab.name,
                transitionSpec = {
                    if (animate) {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    } else {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    }
                },
                label = "screenTransition"
            ) { route ->
                when (route) {
                    "editor" -> EditorScreen(
                        event = state.events.firstOrNull { it.id == editingId },
                        initialDate = prefillDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                        now = state.now,
                        onSave = { event ->
                            viewModel.saveEvent(event)
                            editingOpen = false
                            editingId = null
                            prefillDateIso = null
                        },
                        onDelete = { event ->
                            viewModel.deleteEvent(event)
                            editingOpen = false
                            editingId = null
                            prefillDateIso = null
                        },
                        onCancel = {
                            editingOpen = false
                            editingId = null
                            prefillDateIso = null
                        },
                        onNotice = viewModel::showNotice
                    )
                    NavTab.MONTH.name -> MonthScreen(
                        state = state,
                        clock = viewModel.clock,
                        onAddOnDate = { date ->
                            editingId = null
                            prefillDateIso = date.toString()
                            editingOpen = true
                        },
                        onEdit = { event ->
                            editingId = event.id
                            prefillDateIso = null
                            editingOpen = true
                        }
                    )
                    NavTab.SEARCH.name -> SearchScreen(
                        state = state,
                        clock = viewModel.clock,
                        onAdd = {
                            editingId = null
                            prefillDateIso = null
                            editingOpen = true
                        },
                        onEdit = { event ->
                            editingId = event.id
                            prefillDateIso = null
                            editingOpen = true
                        }
                    )
                    NavTab.SETTINGS.name -> SettingsScreen(
                        state = state,
                        onVoiceMuted = viewModel::setVoiceMuted,
                        onBlobEnabled = viewModel::setBlobEnabled,
                        onSaveName = viewModel::setUserName,
                        onPreviewBlob = viewModel::previewVoiceBlob,
                        onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                        onInstallUpdate = viewModel::downloadAndInstall,
                        onExport = { exportLauncher.launch("meridian-backup.json") },
                        onImport = { importLauncher.launch(arrayOf("application/json", "text/plain")) }
                    )
                    else -> HomeScreen(
                        state = state,
                        clock = viewModel.clock,
                        onAdd = {
                            editingId = null
                            prefillDateIso = null
                            editingOpen = true
                        },
                        onQuickAdd = { title, seconds ->
                            viewModel.quickAddEvent(title, seconds)
                        },
                        onEdit = { event ->
                            editingId = event.id
                            prefillDateIso = null
                            editingOpen = true
                        },
                        onInstallUpdate = viewModel::downloadAndInstall
                    )
                }
            }

            if (!editingOpen) {
                FloatingNavBar(
                    current = currentTab,
                    onSelect = { currentTab = it },
                    onAdd = {
                        editingId = null
                        prefillDateIso = null
                        editingOpen = true
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (editingOpen) 16.dp else 94.dp, start = 20.dp, end = 20.dp)
            ) { data ->
                Snackbar(
                    shape = RoundedCornerShape(Dimens.pill),
                    containerColor = Color(0xEB10203A),
                    contentColor = c.text1,
                    action = {
                        if (state.deletedEvent != null) {
                            TextButton(onClick = viewModel::undoDelete) {
                                Text("Undo", color = c.accentBright, style = MeridianType.emphasis)
                            }
                        }
                    }
                ) {
                    Text(data.visuals.message, color = c.text1, style = MeridianType.secondary)
                }
            }

            AnimatedVisibility(
                visible = state.showBlobOverlay && state.activeBlobLine != null,
                enter = fadeIn(tween(260)),
                exit = fadeOut(tween(340))
            ) {
                VoiceBlobOverlay(
                    line = state.activeBlobLine.orEmpty(),
                    voiceMuted = state.voiceMuted,
                    onDismiss = viewModel::dismissBlobOverlay
                )
            }
        }
    }
}
