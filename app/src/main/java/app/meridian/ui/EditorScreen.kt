package app.meridian.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import app.meridian.data.EventEntity
import app.meridian.domain.Category
import app.meridian.domain.EventDraft
import app.meridian.domain.EventTimeLogic
import app.meridian.domain.ReminderOffset
import app.meridian.domain.Repeat
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    event: EventEntity?,
    now: ZonedDateTime,
    onSave: (EventEntity) -> Unit,
    onDelete: (EventEntity) -> Unit,
    onCancel: () -> Unit,
    onNotice: (String) -> Unit
) {
    val initial = remember(event?.id) {
        event?.let { EventDraft.from(it) } ?: EventDraft(
            localDate = now.toLocalDate().toString(),
            localTime = now.toLocalTime().withNano(0).toString(),
            zoneId = now.zone.id,
            createdAtEpochMillis = now.toInstant().toEpochMilli()
        )
    }
    var draft by remember(event?.id) { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    var categoryMenu by remember { mutableStateOf(false) }
    var repeatMenu by remember { mutableStateOf(false) }
    var permissionRequested by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) onNotice("Notifications denied; reminders may not appear.")
    }

    fun requestPermissionIfNeeded(reminders: Set<ReminderOffset>) {
        if (reminders.isEmpty() || permissionRequested || Build.VERSION.SDK_INT < 33) return
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            permissionRequested = true
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun save() {
        val title = draft.title.trim()
        if (title.isEmpty()) {
            error = "Enter a title."
            return
        }
        if (draft.instantEpochMillis == null) {
            val validDate = draft.localDate?.let { runCatching { LocalDate.parse(it) }.isSuccess } == true
            val validTime = draft.localTime?.let { runCatching { LocalTime.parse(it) }.isSuccess } == true
            if (!validDate || !validTime) {
                error = "Use date YYYY-MM-DD and time HH:mm."
                return
            }
        }
        requestPermissionIfNeeded(draft.reminders)
        val entity = draft.copy(
            title = title,
            createdAtEpochMillis = if (draft.createdAtEpochMillis == 0L) {
                now.toInstant().toEpochMilli()
            } else draft.createdAtEpochMillis
        ).toEntity()
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        onSave(entity)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (event == null) "Add event" else "Edit event",
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = "Quick entry",
            style = MaterialTheme.typography.titleMedium
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "In 30 seconds" to 30L,
                "In 10 minutes" to 10L * 60,
                "In 2 days" to 2L * 24 * 60 * 60
            ).forEach { (label, seconds) ->
                TextButton(onClick = {
                    val instant = now.toInstant().plusSeconds(seconds)
                    draft = draft.copy(
                        instantEpochMillis = instant.toEpochMilli(),
                        localDate = null,
                        localTime = null,
                        zoneId = null,
                        repeat = Repeat.None,
                        reminders = setOf(ReminderOffset.AtStart),
                        createdAtEpochMillis = now.toInstant().toEpochMilli()
                    )
                    error = null
                }) {
                    Text(label, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        OutlinedTextField(
            value = draft.title,
            onValueChange = { draft = draft.copy(title = it); error = null },
            label = { Text("Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (draft.instantEpochMillis == null) {
            OutlinedTextField(
                value = draft.localDate.orEmpty(),
                onValueChange = { draft = draft.copy(localDate = it) },
                label = { Text("Date") },
                placeholder = { Text("YYYY-MM-DD") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = draft.localTime.orEmpty(),
                onValueChange = { draft = draft.copy(localTime = it) },
                label = { Text("Time") },
                placeholder = { Text("HH:mm") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(
                text = "This quick event is stored as an instant.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box {
            OutlinedButton(onClick = { categoryMenu = true }) {
                Text("Category: ${draft.category.label}")
            }
            DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                Category.values().forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category.label) },
                        onClick = {
                            draft = draft.copy(category = category)
                            categoryMenu = false
                        }
                    )
                }
            }
        }
        Box {
            OutlinedButton(onClick = { repeatMenu = true }) {
                Text("Repeat: ${draft.repeat.label}")
            }
            DropdownMenu(expanded = repeatMenu, onDismissRequest = { repeatMenu = false }) {
                Repeat.values().forEach { repeat ->
                    DropdownMenuItem(
                        text = { Text(repeat.label) },
                        onClick = {
                            draft = draft.copy(repeat = if (draft.instantEpochMillis == null) repeat else Repeat.None)
                            repeatMenu = false
                        }
                    )
                }
            }
        }
        Text("Reminders", style = MaterialTheme.typography.titleMedium)
        ReminderOffset.values().forEach { offset ->
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = offset in draft.reminders,
                    onCheckedChange = { checked ->
                        val updated = if (checked) draft.reminders + offset else draft.reminders - offset
                        draft = draft.copy(reminders = updated)
                        requestPermissionIfNeeded(updated)
                    }
                )
                Text(offset.label, style = MaterialTheme.typography.bodyMedium)
            }
        }
        error?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { save() }) {
                Text("Save", style = MaterialTheme.typography.labelLarge)
            }
            if (event != null) {
                TextButton(onClick = {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    onDelete(event)
                }) {
                    Text("Delete", style = MaterialTheme.typography.labelLarge)
                }
            }
            TextButton(onClick = onCancel) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
