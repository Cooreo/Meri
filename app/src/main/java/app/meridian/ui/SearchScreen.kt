package app.meridian.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import app.meridian.UiState
import app.meridian.data.EventEntity
import app.meridian.domain.Category
import app.meridian.domain.EventTimeLogic
import app.meridian.ui.components.EmptyStateCard
import app.meridian.ui.components.GlassEventRow
import app.meridian.ui.components.MeridianGlyph
import app.meridian.ui.components.MeridianGlyphKind
import app.meridian.ui.glass.GlassChip
import app.meridian.ui.glass.GlassLevel
import app.meridian.ui.glass.GlassSurface
import app.meridian.ui.theme.Dimens
import app.meridian.ui.theme.LocalMeridianColors
import app.meridian.ui.theme.MeridianType
import app.meridian.ui.theme.categoryColor
import java.time.Clock

@Composable
fun SearchScreen(
    state: UiState,
    clock: Clock,
    onAdd: () -> Unit,
    onEdit: (EventEntity) -> Unit
) {
    val c = LocalMeridianColors.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<Category?>(null) }

    val allOccurrences = remember(state.events, state.now, clock) {
        EventTimeLogic.occurrencesForList(state.events, state.now, clock)
            .distinctBy { it.event.id to it.start.toInstant() }
    }
    val filtered = remember(allOccurrences, query, selectedCategory) {
        val needle = query.trim().lowercase()
        allOccurrences.filter { occ ->
            val matchTitle = needle.isEmpty() || occ.event.title.lowercase().contains(needle)
            val matchCategory = selectedCategory == null || occ.event.category == selectedCategory
            matchTitle && matchCategory
        }
    }
    val upcomingMatches = filtered.filter { !it.start.isBefore(state.now.minusSeconds(5)) }
    val pastMatches = filtered.filter { it.start.isBefore(state.now.minusSeconds(5)) }
        .sortedByDescending { it.start.toInstant().toEpochMilli() }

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
        item {
            Column {
                Text("Search", style = MeridianType.title, color = c.text1)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Find upcoming or past events by title or category.",
                    style = MeridianType.secondary,
                    color = c.text2
                )
            }
        }

        // Glass pill search bar
        item {
            GlassSurface(
                shape = RoundedCornerShape(Dimens.pill),
                level = GlassLevel.CARD,
                shadow = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MeridianGlyph(MeridianGlyphKind.SEARCH, tint = c.accentBright, size = 19.dp)
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search events...",
                                style = MeridianType.body,
                                color = c.text3
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MeridianType.body.copy(color = c.text1),
                            cursorBrush = SolidColor(c.accentBright),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clickable { query = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            MeridianGlyph(MeridianGlyphKind.CLOSE, tint = c.text2, size = 16.dp)
                        }
                    }
                }
            }
        }

        // Category filter pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassChip(
                    label = "All",
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null }
                )
                Category.values().forEach { category ->
                    GlassChip(
                        label = category.label,
                        selected = selectedCategory == category,
                        dotColor = categoryColor(category),
                        onClick = {
                            selectedCategory = if (selectedCategory == category) null else category
                        }
                    )
                }
            }
        }

        // Results
        if (state.events.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Nothing to search yet",
                    subtitle = "Create your first event and it will be searchable instantly here.",
                    actionLabel = "Create event",
                    onAction = onAdd
                )
            }
        } else if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No matching events",
                    subtitle = "Try a shorter title or clear your category filter.",
                    actionLabel = "Clear filters",
                    onAction = {
                        query = ""
                        selectedCategory = null
                    }
                )
            }
        } else {
            item {
                Text(
                    text = "${filtered.size} ${if (filtered.size == 1) "result" else "results"}",
                    style = MeridianType.label,
                    color = c.text2
                )
            }
            if (upcomingMatches.isNotEmpty()) {
                items(
                    items = upcomingMatches,
                    key = { "su-${it.event.id}-${it.start.toInstant().toEpochMilli()}" }
                ) { occurrence ->
                    GlassEventRow(
                        occurrence = occurrence,
                        now = state.now,
                        progress = EventTimeLogic.progress(occurrence.event, occurrence, state.now, clock),
                        isPast = false,
                        onClick = { onEdit(occurrence.event) }
                    )
                }
            }
            if (pastMatches.isNotEmpty()) {
                item {
                    Text(
                        text = "Past",
                        style = MeridianType.section,
                        color = c.text2,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(
                    items = pastMatches,
                    key = { "sp-${it.event.id}-${it.start.toInstant().toEpochMilli()}" }
                ) { occurrence ->
                    GlassEventRow(
                        occurrence = occurrence,
                        now = state.now,
                        progress = 0f,
                        isPast = true,
                        onClick = { onEdit(occurrence.event) }
                    )
                }
            }
        }
    }
}
