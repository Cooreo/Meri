package app.meridian.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.app.NotificationManagerCompat
import app.meridian.data.EventEntity
import app.meridian.domain.Category
import app.meridian.domain.EventDraft
import app.meridian.domain.ReminderOffset
import app.meridian.domain.Repeat
import app.meridian.ui.components.MeridianGlyph
import app.meridian.ui.components.MeridianGlyphKind
import app.meridian.ui.glass.GlassButton
import app.meridian.ui.glass.GlassCard
import app.meridian.ui.glass.GlassChip
import app.meridian.ui.glass.GlassChipRow
import app.meridian.ui.glass.GlassIconButton
import app.meridian.ui.glass.GlassLevel
import app.meridian.ui.glass.GlassSurface
import app.meridian.ui.theme.Dimens
import app.meridian.ui.theme.LocalMeridianColors
import app.meridian.ui.theme.MeridianType
import app.meridian.ui.theme.categoryColor
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    event: EventEntity?,
    initialDate: LocalDate? = null,
    now: ZonedDateTime,
    onSave: (EventEntity) -> Unit,
    onDelete: (EventEntity) -> Unit,
    onCancel: () -> Unit,
    onNotice: (String) -> Unit
) {
    val c = LocalMeridianColors.current
    val initial = remember(event?.id, initialDate) {
        event?.let { EventDraft.from(it) } ?: EventDraft(
            localDate = (initialDate ?: now.toLocalDate()).toString(),
            localTime = now.plusHours(1).withMinute(0).withSecond(0).withNano(0).toLocalTime().toString(),
            zoneId = now.zone.id,
            reminders = setOf(ReminderOffset.AtStart),
            createdAtEpochMillis = now.toInstant().toEpochMilli()
        )
    }
    var draft by remember(event?.id, initialDate) { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var permissionRequested by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) onNotice("Notifications denied; reminders may not appear.")
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH) }

    val parsedDate = remember(draft.localDate, draft.instantEpochMillis) {
        when {
            draft.instantEpochMillis != null ->
                Instant.ofEpochMilli(draft.instantEpochMillis!!).atZone(now.zone).toLocalDate()
            else -> draft.localDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: now.toLocalDate()
        }
    }
    val parsedTime = remember(draft.localTime, draft.instantEpochMillis) {
        when {
            draft.instantEpochMillis != null ->
                Instant.ofEpochMilli(draft.instantEpochMillis!!).atZone(now.zone).toLocalTime()
            else -> draft.localTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: now.toLocalTime().withNano(0)
        }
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
            error = "Enter a title for your event."
            return
        }
        requestPermissionIfNeeded(draft.reminders)
        val normalized = if (draft.instantEpochMillis == null) {
            draft.copy(
                title = title,
                localDate = parsedDate.toString(),
                localTime = parsedTime.withSecond(0).withNano(0).toString(),
                zoneId = draft.zoneId ?: now.zone.id,
                createdAtEpochMillis = if (draft.createdAtEpochMillis == 0L) now.toInstant().toEpochMilli() else draft.createdAtEpochMillis
            )
        } else {
            draft.copy(
                title = title,
                createdAtEpochMillis = if (draft.createdAtEpochMillis == 0L) now.toInstant().toEpochMilli() else draft.createdAtEpochMillis
            )
        }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onSave(normalized.toEntity())
    }

    if (showDatePicker) {
        val initialMillis = parsedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = c.bg1),
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        draft = draft.copy(
                            localDate = picked.toString(),
                            localTime = parsedTime.withSecond(0).withNano(0).toString(),
                            zoneId = now.zone.id,
                            instantEpochMillis = null
                        )
                        error = null
                    }
                    showDatePicker = false
                }) {
                    Text("Select", color = c.accentBright, style = MeridianType.emphasis)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = c.text2, style = MeridianType.body)
                }
            }
        ) {
            DatePicker(
                state = pickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = c.bg1,
                    titleContentColor = c.text2,
                    headlineContentColor = c.text1,
                    weekdayContentColor = c.text2,
                    subheadContentColor = c.text2,
                    navigationContentColor = c.text1,
                    yearContentColor = c.text2,
                    currentYearContentColor = c.accentBright,
                    selectedYearContentColor = Color.White,
                    selectedYearContainerColor = c.accent,
                    dayContentColor = c.text1,
                    selectedDayContentColor = Color.White,
                    selectedDayContainerColor = c.accent,
                    todayContentColor = c.accentBright,
                    todayDateBorderColor = c.accentBright
                )
            )
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = parsedTime.hour,
            initialMinute = parsedTime.minute,
            is24Hour = true
        )
        Dialog(onDismissRequest = { showTimePicker = false }) {
            GlassCard(
                tint = Color(0xF00E182B),
                contentPadding = PaddingValues(22.dp)
            ) {
                Text("Select time", style = MeridianType.section, color = c.text1)
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(
                        state = timeState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = c.bg2,
                            clockDialSelectedContentColor = Color.White,
                            clockDialUnselectedContentColor = c.text1,
                            selectorColor = c.accent,
                            containerColor = c.bg1,
                            timeSelectorSelectedContainerColor = c.accent.copy(alpha = 0.85f),
                            timeSelectorUnselectedContainerColor = c.bg2,
                            timeSelectorSelectedContentColor = Color.White,
                            timeSelectorUnselectedContentColor = c.text1
                        )
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    GlassButton(label = "Cancel", onClick = { showTimePicker = false })
                    Spacer(Modifier.width(8.dp))
                    GlassButton(
                        label = "Set time",
                        prominent = true,
                        onClick = {
                            val picked = LocalTime.of(timeState.hour, timeState.minute)
                            draft = draft.copy(
                                localDate = parsedDate.toString(),
                                localTime = picked.toString(),
                                zoneId = now.zone.id,
                                instantEpochMillis = null
                            )
                            error = null
                            showTimePicker = false
                        }
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.screenPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(contentDescription = "Back", onClick = onCancel) {
                MeridianGlyph(MeridianGlyphKind.BACK, tint = c.text1, size = 20.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (event == null) "New event" else "Edit event",
                    style = MeridianType.title,
                    color = c.text1
                )
                Text(
                    text = if (draft.instantEpochMillis != null) "Quick countdown" else "Exact date and local time",
                    style = MeridianType.secondary,
                    color = c.text2
                )
            }
        }

        // Title input
        GlassCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
            Text("Title", style = MeridianType.label, color = c.text2)
            Spacer(Modifier.height(8.dp))
            BasicTextField(
                value = draft.title,
                onValueChange = { draft = draft.copy(title = it); error = null },
                singleLine = true,
                textStyle = MeridianType.section.copy(color = c.text1),
                cursorBrush = SolidColor(c.accentBright),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x66060C18))
                            .border(1.dp, c.glassRimStart, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 13.dp)
                    ) {
                        if (draft.title.isEmpty()) {
                            Text(
                                text = "Flight, deadline, anniversary...",
                                style = MeridianType.body,
                                color = c.text3
                            )
                        }
                        inner()
                    }
                }
            )
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = MeridianType.secondary, color = c.danger)
            }
        }

        // Quick countdown shortcuts
        GlassCard(contentPadding = PaddingValues(18.dp)) {
            Text("Quick countdown", style = MeridianType.label, color = c.text2)
            Spacer(Modifier.height(10.dp))
            GlassChipRow {
                listOf(
                    "In 30 seconds" to 30L,
                    "In 10 minutes" to 10L * 60,
                    "In 2 days" to 2L * 24 * 60 * 60
                ).forEach { (label, seconds) ->
                    GlassChip(
                        label = label,
                        onClick = {
                            val target = now.toInstant().plusSeconds(seconds)
                            draft = draft.copy(
                                instantEpochMillis = target.toEpochMilli(),
                                localDate = null,
                                localTime = null,
                                zoneId = null,
                                repeat = Repeat.None,
                                reminders = setOf(ReminderOffset.AtStart),
                                createdAtEpochMillis = now.toInstant().toEpochMilli()
                            )
                            error = null
                        },
                        leading = {
                            MeridianGlyph(MeridianGlyphKind.CLOCK, tint = c.accentBright, size = 14.dp)
                        }
                    )
                }
            }
        }

        // Exact Date & Time pickers (always visible!)
        GlassCard(contentPadding = PaddingValues(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Date & time", style = MeridianType.label, color = c.text2, modifier = Modifier.weight(1f))
                if (draft.instantEpochMillis != null) {
                    Text(
                        text = "Countdown starts now",
                        style = MeridianType.tab,
                        color = c.accentBright
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PickerTile(
                    label = "Date",
                    value = parsedDate.format(dateFormatter),
                    glyph = MeridianGlyphKind.CALENDAR,
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1.3f)
                )
                PickerTile(
                    label = "Time",
                    value = parsedTime.format(timeFormatter),
                    glyph = MeridianGlyphKind.CLOCK,
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(0.9f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Tap date or time to pick an exact moment in ${now.zone.id}.",
                style = MeridianType.caption,
                color = c.text3
            )
        }

        // Category chips
        GlassCard(contentPadding = PaddingValues(18.dp)) {
            Text("Category", style = MeridianType.label, color = c.text2)
            Spacer(Modifier.height(10.dp))
            GlassChipRow {
                Category.values().forEach { category ->
                    GlassChip(
                        label = category.label,
                        selected = draft.category == category,
                        dotColor = categoryColor(category),
                        onClick = { draft = draft.copy(category = category) }
                    )
                }
            }
        }

        // Reminder chips (multi-select)
        GlassCard(contentPadding = PaddingValues(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MeridianGlyph(MeridianGlyphKind.BELL, tint = c.accentBright, size = 15.dp)
                Spacer(Modifier.width(7.dp))
                Text("Reminders", style = MeridianType.label, color = c.text2)
            }
            Spacer(Modifier.height(10.dp))
            GlassChipRow {
                ReminderOffset.values().forEach { offset ->
                    val selected = offset in draft.reminders
                    GlassChip(
                        label = offset.label,
                        selected = selected,
                        onClick = {
                            val updated = if (selected) draft.reminders - offset else draft.reminders + offset
                            draft = draft.copy(reminders = updated)
                            requestPermissionIfNeeded(updated)
                        }
                    )
                }
            }
        }

        // Repeat chips
        GlassCard(contentPadding = PaddingValues(18.dp)) {
            Text("Repeat", style = MeridianType.label, color = c.text2)
            Spacer(Modifier.height(10.dp))
            GlassChipRow {
                Repeat.values().forEach { repeat ->
                    GlassChip(
                        label = repeat.label,
                        selected = draft.repeat == repeat,
                        onClick = {
                            draft = if (repeat != Repeat.None && draft.instantEpochMillis != null) {
                                draft.copy(
                                    localDate = parsedDate.toString(),
                                    localTime = parsedTime.withSecond(0).withNano(0).toString(),
                                    zoneId = now.zone.id,
                                    instantEpochMillis = null,
                                    repeat = repeat
                                )
                            } else {
                                draft.copy(repeat = repeat)
                            }
                        }
                    )
                }
            }
        }

        // Actions
        Spacer(Modifier.height(4.dp))
        GlassButton(
            label = if (event == null) "Save event" else "Save changes",
            onClick = { save() },
            prominent = true,
            modifier = Modifier.fillMaxWidth(),
            leading = { MeridianGlyph(MeridianGlyphKind.CHECK, tint = Color.White, size = 18.dp) }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (event != null) {
                GlassButton(
                    label = "Delete",
                    destructive = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDelete(event)
                    },
                    modifier = Modifier.weight(1f),
                    leading = { MeridianGlyph(MeridianGlyphKind.TRASH, tint = c.danger, size = 16.dp) }
                )
            }
            GlassButton(
                label = "Cancel",
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun PickerTile(
    label: String,
    value: String,
    glyph: MeridianGlyphKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalMeridianColors.current
    GlassSurface(
        modifier = modifier
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(Dimens.inner),
        level = GlassLevel.CHIP,
        shadow = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MeridianGlyph(glyph, tint = c.accentBright, size = 14.dp)
                Spacer(Modifier.width(6.dp))
                Text(label, style = MeridianType.tab, color = c.text2)
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = value,
                style = MeridianType.emphasis,
                color = c.text1,
                maxLines = 1
            )
        }
    }
}
