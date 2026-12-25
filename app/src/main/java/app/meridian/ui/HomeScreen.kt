package app.meridian.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meridian.UiState
import app.meridian.data.EventEntity
import app.meridian.domain.EventTimeLogic
import app.meridian.ui.components.EmptyStateCard
import app.meridian.ui.components.GlassEventRow
import app.meridian.ui.glass.GlassButton
import app.meridian.ui.glass.GlassCard
import app.meridian.ui.glass.StatChip
import app.meridian.ui.theme.Dimens
import app.meridian.ui.theme.LocalMeridianColors
import app.meridian.ui.theme.MeridianType
import app.meridian.voice.VoiceLines
import java.time.Clock

@Composable
fun HomeScreen(
    state: UiState,
    clock: Clock,
    onAdd: () -> Unit,
    onQuickAdd: (String, Long) -> Unit,
    onEdit: (EventEntity) -> Unit,
    onInstallUpdate: () -> Unit
) {
    val c = LocalMeridianColors.current
    val now = state.now
    val occurrences = remember(state.events, now, clock) {
        EventTimeLogic.occurrencesForList(state.events, now, clock)
    }.distinctBy { it.event.id to it.start.toInstant() }
    val upcoming = occurrences.filter { !it.start.isBefore(now.minusSeconds(5)) }
    val past = occurrences.filter { it.start.isBefore(now.minusSeconds(5)) }
        .sortedByDescending { it.start.toInstant().toEpochMilli() }
    val top = remember(state.events, now, clock) {
        EventTimeLogic.topOccurrence(state.events, now, clock)
    }
    val topCompleted = top?.let { EventTimeLogic.isCompleted(it, now) } == true
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(top?.event?.id, top?.start, topCompleted) {
        if (topCompleted) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val greeting = VoiceLines.homeGreeting(state.userName, now.hour)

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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Clean greeting + upcoming count pill
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MeridianType.title.copy(fontSize = 26.sp, lineHeight = 30.sp),
                        color = c.text1,
                        maxLines = 3
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            top != null -> "Next up: ${top.event.title}"
                            else -> "Your timeline is clear."
                        },
                        style = MeridianType.secondary,
                        color = c.text2,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(10.dp))
                StatChip(
                    value = upcoming.size.toString(),
                    label = if (upcoming.size == 1) "event" else "events",
                    dotColor = if (upcoming.isNotEmpty()) c.accentBright else c.text3
                )
            }
        }

        // Update available banner
        state.updateAvailable?.let { update ->
            item {
                GlassCard(
                    tint = c.accent.copy(alpha = 0.24f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Update ${update.versionName} available",
                                style = MeridianType.emphasis,
                                color = c.text1
                            )
                            Text(
                                text = "Install seamlessly without losing events.",
                                style = MeridianType.caption,
                                color = c.text2
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        GlassButton(
                            label = if (state.updateDownloading) "Downloading..." else "Install",
                            onClick = onInstallUpdate,
                            enabled = !state.updateDownloading,
                            prominent = true,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Empty state or full Upcoming & Past timeline with filling progress bars
        if (state.events.isEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                EmptyStateCard(
                    title = "Add your first event",
                    subtitle = "Track birthdays, flights, deadlines, or quick countdowns — each bar fills live toward the moment it arrives.",
                    actionLabel = "Create event",
                    onAction = onAdd
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Upcoming",
                        style = MeridianType.section,
                        color = c.text1,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${upcoming.size}",
                        style = MeridianType.caption,
                        color = c.text2
                    )
                }
            }
            if (upcoming.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Nothing upcoming",
                        subtitle = "Your past events are safe below. Tap + whenever you want to add something new.",
                        actionLabel = "New event",
                        onAction = onAdd
                    )
                }
            } else {
                items(
                    items = upcoming,
                    key = { "u-${it.event.id}-${it.start.toInstant().toEpochMilli()}" }
                ) { occurrence ->
                    GlassEventRow(
                        occurrence = occurrence,
                        now = now,
                        progress = EventTimeLogic.progress(occurrence.event, occurrence, now, clock),
                        isPast = false,
                        onClick = { onEdit(occurrence.event) }
                    )
                }
            }

            if (past.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Past",
                            style = MeridianType.section,
                            color = c.text2,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${past.size}",
                            style = MeridianType.caption,
                            color = c.text3
                        )
                    }
                }
                items(
                    items = past,
                    key = { "p-${it.event.id}-${it.start.toInstant().toEpochMilli()}" }
                ) { occurrence ->
                    GlassEventRow(
                        occurrence = occurrence,
                        now = now,
                        progress = 0f,
                        isPast = true,
                        onClick = { onEdit(occurrence.event) }
                    )
                }
            }
        }
    }
}
