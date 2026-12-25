package app.meridian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.meridian.UiState
import app.meridian.data.EventEntity
import app.meridian.domain.EventTimeLogic
import app.meridian.ui.components.EmptyStateCard
import app.meridian.ui.components.GlassEventRow
import app.meridian.ui.components.MeridianGlyph
import app.meridian.ui.components.MeridianGlyphKind
import app.meridian.ui.glass.GlassButton
import app.meridian.ui.glass.GlassCard
import app.meridian.ui.glass.GlassChip
import app.meridian.ui.glass.GlassIconButton
import app.meridian.ui.theme.Dimens
import app.meridian.ui.theme.LocalMeridianColors
import app.meridian.ui.theme.MeridianType
import app.meridian.ui.theme.categoryColor
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MonthScreen(
    state: UiState,
    clock: Clock,
    onAddOnDate: (LocalDate) -> Unit,
    onEdit: (EventEntity) -> Unit
) {
    val c = LocalMeridianColors.current
    val today = state.now.toLocalDate()
    var visibleMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }

    val monthTitleFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH) }
    val dayTitleFormatter = remember { DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH) }

    val monthStart = visibleMonth.atDay(1).atStartOfDay(state.now.zone)
    val monthEnd = visibleMonth.atEndOfMonth().atTime(23, 59, 59).atZone(state.now.zone)

    val monthOccurrences = remember(state.events, visibleMonth, clock) {
        state.events.flatMap { event ->
            EventTimeLogic.occurrencesBetween(event, monthStart, monthEnd, clock)
        }
    }
    val byDay = remember(monthOccurrences, state.now.zone) {
        monthOccurrences.groupBy { it.start.withZoneSameInstant(state.now.zone).toLocalDate() }
    }
    val selectedOccurrences = remember(byDay, selectedDate) {
        byDay[selectedDate].orEmpty().sortedBy { it.start.toInstant().toEpochMilli() }
    }

    // Build Monday-first calendar grid cells
    val firstOfMonth = visibleMonth.atDay(1)
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - 1) // Mon=1..Sun=7 -> 0..6
    val totalDays = visibleMonth.lengthOfMonth()
    val rows = ((leadingBlanks + totalDays) + 6) / 7

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = Dimens.screenPadding,
            end = Dimens.screenPadding,
            top = 12.dp,
            bottom = Dimens.navBarHeight + 36.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = visibleMonth.format(monthTitleFormatter),
                        style = MeridianType.title,
                        color = c.text1
                    )
                    Text(
                        text = "${monthOccurrences.size} ${if (monthOccurrences.size == 1) "event" else "events"} this month",
                        style = MeridianType.secondary,
                        color = c.text2
                    )
                }
                if (visibleMonth != YearMonth.from(today) || selectedDate != today) {
                    GlassChip(
                        label = "Today",
                        onClick = {
                            visibleMonth = YearMonth.from(today)
                            selectedDate = today
                        }
                    )
                    Spacer(Modifier.width(6.dp))
                }
                GlassIconButton(
                    contentDescription = "Previous month",
                    onClick = { visibleMonth = visibleMonth.minusMonths(1) }
                ) {
                    MeridianGlyph(MeridianGlyphKind.CHEVRON_LEFT, tint = c.text1, size = 18.dp)
                }
                GlassIconButton(
                    contentDescription = "Next month",
                    onClick = { visibleMonth = visibleMonth.plusMonths(1) }
                ) {
                    MeridianGlyph(MeridianGlyphKind.CHEVRON_RIGHT, tint = c.text1, size = 18.dp)
                }
            }
        }

        // Calendar grid card
        item {
            GlassCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp)) {
                // Weekday labels (Mon..Sun)
                Row(Modifier.fillMaxWidth()) {
                    listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { day ->
                        Text(
                            text = day,
                            style = MeridianType.tab,
                            color = c.text3,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(rows) { row ->
                        Row(Modifier.fillMaxWidth()) {
                            repeat(7) { col ->
                                val cellIndex = row * 7 + col
                                val dayNumber = cellIndex - leadingBlanks + 1
                                if (dayNumber in 1..totalDays) {
                                    val date = visibleMonth.atDay(dayNumber)
                                    val dayEvents = byDay[date].orEmpty()
                                    val isToday = date == today
                                    val isSelected = date == selectedDate
                                    val dotColors = dayEvents
                                        .map { categoryColor(it.event.category) }
                                        .distinct()
                                        .take(3)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.95f)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .then(
                                                when {
                                                    isSelected -> Modifier.background(c.accent.copy(alpha = 0.85f))
                                                    isToday -> Modifier
                                                        .background(c.accent.copy(alpha = 0.16f))
                                                        .border(1.dp, c.accentBright.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                                    else -> Modifier
                                                }
                                            )
                                            .clickable { selectedDate = date },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = dayNumber.toString(),
                                                style = if (isSelected || isToday) MeridianType.emphasis else MeridianType.secondary,
                                                color = when {
                                                    isSelected -> Color.White
                                                    isToday -> c.accentBright
                                                    dayEvents.isNotEmpty() -> c.text1
                                                    else -> c.text2
                                                }
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.height(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                dotColors.forEach { dot ->
                                                    Box(
                                                        Modifier
                                                            .size(5.dp)
                                                            .background(
                                                                if (isSelected) Color.White else dot,
                                                                CircleShape
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Box(Modifier.weight(1f).aspectRatio(0.95f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected day header + Add button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = selectedDate.format(dayTitleFormatter),
                        style = MeridianType.section,
                        color = c.text1
                    )
                    Text(
                        text = if (selectedOccurrences.isEmpty()) "No events scheduled"
                        else "${selectedOccurrences.size} ${if (selectedOccurrences.size == 1) "event" else "events"}",
                        style = MeridianType.caption,
                        color = c.text2
                    )
                }
                GlassButton(
                    label = "Add event",
                    onClick = { onAddOnDate(selectedDate) },
                    prominent = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }

        if (selectedOccurrences.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Open day",
                    subtitle = "No events fall on ${selectedDate.format(dayTitleFormatter)}. Tap above to schedule one here."
                )
            }
        } else {
            items(
                items = selectedOccurrences,
                key = { "m-${it.event.id}-${it.start.toInstant().toEpochMilli()}" }
            ) { occurrence ->
                val isPast = occurrence.start.isBefore(state.now.minusSeconds(5))
                GlassEventRow(
                    occurrence = occurrence,
                    now = state.now,
                    progress = if (isPast) 0f else EventTimeLogic.progress(occurrence.event, occurrence, state.now, clock),
                    isPast = isPast,
                    onClick = { onEdit(occurrence.event) }
                )
            }
        }
    }
}
