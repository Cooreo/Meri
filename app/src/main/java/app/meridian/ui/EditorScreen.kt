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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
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
        CalendarPickerDialog(
            initialDate = parsedDate,
            today = now.toLocalDate(),
            onSelect = { picked ->
                draft = draft.copy(
                    localDate = picked.toString(),
                    localTime = parsedTime.withSecond(0).withNano(0).toString(),
                    zoneId = now.zone.id,
                    instantEpochMillis = null
                )
                error = null
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        CustomTimePickerDialog(
            initialTime = parsedTime,
            onSelect = { picked ->
                draft = draft.copy(
                    localDate = parsedDate.toString(),
                    localTime = picked.toString(),
                    zoneId = now.zone.id,
                    instantEpochMillis = null
                )
                error = null
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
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
        // Header with Back + Save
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
                    text = if (draft.instantEpochMillis != null) "Quick countdown" else "Local date & time",
                    style = MeridianType.secondary,
                    color = c.text2,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            GlassButton(
                label = "Save",
                prominent = true,
                onClick = { save() },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
            )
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
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Event title" },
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

        // Exact Date & Time pickers (custom ocean-glass dialogs)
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
                    modifier = Modifier.weight(1.35f)
                )
                PickerTile(
                    label = "Time",
                    value = parsedTime.format(timeFormatter),
                    glyph = MeridianGlyphKind.CLOCK,
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(0.85f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Tap date or time to pick an exact moment in ${now.zone.id}.",
                style = MeridianType.caption,
                color = c.text3
            )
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

        // Bottom actions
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
private fun CalendarPickerDialog(
    initialDate: LocalDate,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalMeridianColors.current
    var month by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var selected by remember { mutableStateOf(initialDate) }
    val monthName = remember(month) {
        month.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH))
    }
    val yearLabel = remember(month) { month.year.toString() }
    val firstDay = month.atDay(1)
    val leadingBlanks = (firstDay.dayOfWeek.value - 1) // Monday = 0
    val daysInMonth = month.lengthOfMonth()
    val rows = ((leadingBlanks + daysInMonth) + 6) / 7
    val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            tint = Color(0xF50B1426),
            contentPadding = PaddingValues(20.dp)
        ) {
            // Month navigation header: <  December / 2026  >
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    contentDescription = "Previous month",
                    onClick = { month = month.minusMonths(1) }
                ) {
                    MeridianGlyph(MeridianGlyphKind.CHEVRON_LEFT, tint = c.text1, size = 18.dp)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = monthName,
                        style = MeridianType.section.copy(fontSize = 18.sp, lineHeight = 21.sp),
                        color = c.text1,
                        maxLines = 1
                    )
                    Text(
                        text = yearLabel,
                        style = MeridianType.tab,
                        color = c.text2,
                        maxLines = 1
                    )
                }
                GlassIconButton(
                    contentDescription = "Next month",
                    onClick = { month = month.plusMonths(1) }
                ) {
                    MeridianGlyph(MeridianGlyphKind.CHEVRON_RIGHT, tint = c.text1, size = 18.dp)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Year jump pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassChip(label = "Today", onClick = {
                    month = YearMonth.from(today)
                    selected = today
                })
                GlassChip(label = "-1 yr", onClick = { month = month.minusYears(1) })
                GlassChip(label = "+1 yr", onClick = { month = month.plusYears(1) })
            }

            Spacer(Modifier.height(14.dp))

            // Weekday header
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEach { day ->
                    Text(
                        text = day,
                        style = MeridianType.tab,
                        color = c.text3,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            // Calendar grid
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(rows) { row ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        repeat(7) { col ->
                            val index = row * 7 + col
                            val dayNum = index - leadingBlanks + 1
                            if (dayNum in 1..daysInMonth) {
                                val date = month.atDay(dayNum)
                                val isSelected = date == selected
                                val isToday = date == today
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .then(
                                            when {
                                                isSelected -> Modifier.background(c.accent)
                                                isToday -> Modifier
                                                    .background(c.accent.copy(alpha = 0.16f))
                                                    .border(
                                                        1.dp,
                                                        c.accentBright.copy(alpha = 0.7f),
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                else -> Modifier
                                            }
                                        )
                                        .clickable { selected = date },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = if (isSelected || isToday) MeridianType.emphasis else MeridianType.secondary,
                                        color = when {
                                            isSelected -> Color.White
                                            isToday -> c.accentBright
                                            else -> c.text1
                                        }
                                    )
                                }
                            } else {
                                Box(Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(label = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                GlassButton(
                    label = "Select",
                    prominent = true,
                    onClick = { onSelect(selected) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CustomTimePickerDialog(
    initialTime: LocalTime,
    onSelect: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalMeridianColors.current
    var hour by remember { mutableIntStateOf(initialTime.hour) }
    var minute by remember { mutableIntStateOf(initialTime.minute) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            tint = Color(0xF50B1426),
            contentPadding = PaddingValues(22.dp)
        ) {
            Text("Select time", style = MeridianType.section, color = c.text1)
            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Hour stepper
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GlassButton(
                        label = "+",
                        onClick = { hour = (hour + 1) % 24 },
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "%02d".format(hour),
                        style = MeridianType.orbValue.copy(fontSize = 44.sp, lineHeight = 48.sp),
                        color = c.text1
                    )
                    Spacer(Modifier.height(10.dp))
                    GlassButton(
                        label = "−",
                        onClick = { hour = (hour + 23) % 24 },
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                    )
                }

                Text(
                    text = ":",
                    style = MeridianType.orbValue.copy(fontSize = 40.sp),
                    color = c.accentBright,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // Minute stepper
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GlassButton(
                        label = "+",
                        onClick = { minute = (minute + 5) % 60 },
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "%02d".format(minute),
                        style = MeridianType.orbValue.copy(fontSize = 44.sp, lineHeight = 48.sp),
                        color = c.text1
                    )
                    Spacer(Modifier.height(10.dp))
                    GlassButton(
                        label = "−",
                        onClick = { minute = (minute + 55) % 60 },
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                GlassChip(label = "-1m", onClick = { minute = (minute + 59) % 60 })
                Spacer(Modifier.width(8.dp))
                GlassChip(label = "+1m", onClick = { minute = (minute + 1) % 60 })
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                listOf(9 to 0, 12 to 0, 18 to 0, 21 to 0).forEach { (h, m) ->
                    GlassChip(
                        label = "%02d:%02d".format(h, m),
                        selected = hour == h && minute == m,
                        onClick = { hour = h; minute = m }
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(label = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                GlassButton(
                    label = "Set time",
                    prominent = true,
                    onClick = { onSelect(LocalTime.of(hour, minute)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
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
