package app.meridian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import app.meridian.UiState
import app.meridian.data.EventEntity
import app.meridian.domain.EventTimeLogic
import app.meridian.ui.theme.HairlineDark
import app.meridian.ui.theme.HairlineLight
import java.time.Clock
import java.time.Duration

@Composable
fun ListScreen(
    state: UiState,
    clock: Clock,
    dark: Boolean,
    onAdd: () -> Unit,
    onEdit: (EventEntity) -> Unit,
    onSettings: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onInstallUpdate: () -> Unit,
    onUndo: () -> Unit,
    onDismissNotice: () -> Unit
) {
    val now = state.now
    val occurrences = remember(state.events, now, clock) {
        EventTimeLogic.occurrencesForList(state.events, now, clock)
    }.distinctBy { it.event.id to it.start.toInstant() }
    val upcoming = occurrences.filter { !it.start.isBefore(now) }
    val past = occurrences.filter { it.start.isBefore(now) }
    val top = remember(state.events, now, clock) { EventTimeLogic.topOccurrence(state.events, now, clock) }
    val topCompleted = top?.let { EventTimeLogic.isCompleted(it, now) } == true
    val topExpanded = top?.let {
        Duration.between(now.toInstant(), it.start.toInstant()).seconds in -86_400L..86_400L
    } == true
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(top?.event?.id, top?.start, topCompleted) {
        if (topCompleted) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.notice) {
        state.notice?.let { snackbarHostState.showSnackbar(it) }
        onDismissNotice()
    }
    val hairline = if (dark) HairlineDark else HairlineLight

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Meridian",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (state.events.isNotEmpty()) {
                    TextButton(onClick = onAdd) { Text("Add event") }
                }
                TextButton(onClick = onSettings) { Text("Settings") }
            }
            if (state.updateAvailable != null) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Update available.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onInstallUpdate) { Text("Install") }
                }
                HorizontalDivider(color = hairline, thickness = 1.dp)
            }
            top?.let { occurrence ->
                EventProgressBar(
                    occurrence = occurrence,
                    now = now,
                    progress = EventTimeLogic.progress(occurrence.event, occurrence, now, clock),
                    dark = dark,
                    expanded = topExpanded,
                    onClick = { onEdit(occurrence.event) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
            if (state.events.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(onClick = onExport) { Text("Export backup") }
                    TextButton(onClick = onImport) { Text("Import backup") }
                }
            }
            LazyColumn(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.events.isEmpty()) {
                    item {
                        Column(
                            Modifier.padding(vertical = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text("No events yet.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            Button(onClick = onAdd) { Text("Add event") }
                        }
                    }
                } else {
                    if (upcoming.isEmpty()) {
                        item { Text("No upcoming events.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface) }
                    } else {
                        item { Text("Upcoming events", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface) }
                        items(upcoming, key = { it.event.id to it.start.toInstant().toEpochMilli() }) { occurrence ->
                            EventProgressBar(
                                occurrence = occurrence,
                                now = now,
                                progress = EventTimeLogic.progress(occurrence.event, occurrence, now, clock),
                                dark = dark,
                                compact = true,
                                onClick = { onEdit(occurrence.event) }
                            )
                            HorizontalDivider(color = hairline, thickness = 1.dp)
                        }
                    }
                    if (past.isNotEmpty()) {
                        item { Text("Past events", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface) }
                        items(past, key = { it.event.id to it.start.toInstant().toEpochMilli() }) { occurrence ->
                            EventProgressBar(
                                occurrence = occurrence,
                                now = now,
                                progress = 0f,
                                dark = dark,
                                compact = true,
                                onClick = { onEdit(occurrence.event) }
                            )
                            HorizontalDivider(color = hairline, thickness = 1.dp)
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter)) { data ->
            Snackbar(
                action = {
                    if (state.deletedEvent != null) {
                        TextButton(onClick = onUndo) {
                            Text("Undo", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            ) {
                Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
