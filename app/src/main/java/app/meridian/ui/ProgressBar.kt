package app.meridian.ui

import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.meridian.domain.EventTimeLogic
import app.meridian.domain.Occurrence
import app.meridian.ui.theme.HairlineDark
import app.meridian.ui.theme.HairlineLight
import app.meridian.ui.theme.SecondaryDark
import app.meridian.ui.theme.SecondaryLight
import app.meridian.ui.theme.TextDark
import app.meridian.ui.theme.TextLight
import app.meridian.ui.theme.AccentDark
import app.meridian.ui.theme.AccentLight
import app.meridian.ui.theme.BackgroundDark
import app.meridian.ui.theme.BackgroundLight
import app.meridian.ui.theme.SurfaceDark
import app.meridian.ui.theme.SurfaceLight
import app.meridian.ui.theme.categoryColor
import java.time.ZonedDateTime

@Composable
fun EventProgressBar(
    occurrence: Occurrence,
    now: ZonedDateTime,
    progress: Float,
    dark: Boolean,
    expanded: Boolean = false,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getString(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE) == "0"
        }.getOrDefault(false)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = if (reducedMotion) snap() else tween(250),
        label = "event progress"
    )
    val baseHeight = when {
        expanded -> 176
        compact -> 88
        else -> 112
    }
    val height = baseHeight.dp * density.fontScale.coerceIn(1f, 2f)
    val surface = if (dark) SurfaceDark else SurfaceLight
    val accent = if (dark) AccentDark else AccentLight
    val hairline = if (dark) HairlineDark else HairlineLight
    val secondary = if (dark) SecondaryDark else SecondaryLight
    val primaryText = if (dark) TextDark else TextLight
    val onAccent = if (dark) BackgroundDark else androidx.compose.ui.graphics.Color.White
    val completed = EventTimeLogic.isCompleted(occurrence, now)
    val remaining = when {
        completed -> "Completed"
        occurrence.start.isBefore(now) -> "Past"
        else -> EventTimeLogic.formatRemaining(occurrence.start, now)
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .clickable(enabled = onClick != null) { onClick?.invoke() }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(surface)
            drawRect(
                accent,
                size = Size(size.width * animatedProgress.coerceIn(0f, 1f), size.height)
            )
            drawRect(hairline, style = Stroke(width = 1.dp.toPx()))
        }
        ClippedCopy(animatedProgress, left = true) {
            ProgressText(
                occurrence = occurrence,
                remaining = remaining,
                dark = dark,
                expanded = expanded,
                compact = compact,
                color = onAccent,
                secondaryColor = onAccent
            )
        }
        ClippedCopy(animatedProgress, left = false) {
            ProgressText(
                occurrence = occurrence,
                remaining = remaining,
                dark = dark,
                expanded = expanded,
                compact = compact,
                color = primaryText,
                secondaryColor = secondary
            )
        }
    }
}

@Composable
private fun ClippedCopy(fraction: Float, left: Boolean, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent {
                val edge = size.width * fraction.coerceIn(0f, 1f)
                val drawScope = this
                if (left) {
                    clipRect(0f, 0f, edge, size.height) { drawScope.drawContent() }
                } else {
                    clipRect(edge, 0f, size.width, size.height) { drawScope.drawContent() }
                }
            }
    ) {
        content()
    }
}

@Composable
private fun ProgressText(
    occurrence: Occurrence,
    remaining: String,
    dark: Boolean,
    expanded: Boolean,
    compact: Boolean,
    color: Color,
    secondaryColor: Color
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = if (compact) 8.dp else 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(
                text = occurrence.event.title,
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(8.dp)
                    .background(categoryColor(occurrence.event.category, dark), RoundedCornerShape(2.dp))
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = EventTimeLogic.formatDateTime(occurrence.start),
            style = MaterialTheme.typography.labelMedium,
            color = secondaryColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = remaining,
            style = if (expanded) MaterialTheme.typography.displayLarge else MaterialTheme.typography.titleMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
