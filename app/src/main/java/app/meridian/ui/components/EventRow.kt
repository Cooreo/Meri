package app.meridian.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.meridian.domain.EventTimeLogic
import app.meridian.domain.Occurrence
import app.meridian.domain.Repeat
import app.meridian.ui.glass.GlassButton
import app.meridian.ui.glass.GlassCard
import app.meridian.ui.glass.GlassLevel
import app.meridian.ui.glass.GlassSurface
import app.meridian.ui.glass.pressScale
import app.meridian.ui.system.motionAllowed
import app.meridian.ui.theme.Dimens
import app.meridian.ui.theme.LocalMeridianColors
import app.meridian.ui.theme.MeridianType
import app.meridian.ui.theme.categoryColor
import java.time.Duration
import java.time.ZonedDateTime

@Composable
fun GlassEventRow(
    occurrence: Occurrence,
    now: ZonedDateTime,
    progress: Float,
    isPast: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalMeridianColors.current
    val animate = motionAllowed()
    val animatedFill by animateFloatAsState(
        targetValue = if (isPast) 0f else progress.coerceIn(0f, 1f),
        animationSpec = if (animate) tween(320) else snap(),
        label = "rowProgress"
    )
    val completed = !isPast && EventTimeLogic.isCompleted(occurrence, now)
    val isLast24h = !isPast &&
        Duration.between(now.toInstant(), occurrence.start.toInstant()).seconds in 0..86_400L
    val remaining = when {
        completed -> "Now"
        isPast -> "Past"
        else -> EventTimeLogic.formatCompactRemaining(occurrence.start, now)
    }
    val dotColor = categoryColor(occurrence.event.category)
    val shape = RoundedCornerShape(Dimens.card)
    val interaction = remember { MutableInteractionSource() }

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(82.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .then(pressScale(interaction)),
        shape = shape,
        tint = if (isPast) Color(0x880D1628) else c.glassTint,
        shadow = !isPast,
        level = if (isPast) GlassLevel.CHIP else GlassLevel.CARD
    ) {
        // Interior smooth liquid progress wash + slim bottom accent track (no harsh line cutting across text)
        if (!isPast && animatedFill > 0.005f) {
            Canvas(Modifier.fillMaxSize()) {
                val fillW = size.width * animatedFill.coerceIn(0f, 1f)
                val baseColor = if (completed) c.ok else dotColor
                val feather = 28.dp.toPx().coerceAtMost(fillW)
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to baseColor.copy(alpha = 0.20f),
                        ((fillW - feather) / fillW.coerceAtLeast(1f)).coerceIn(0f, 1f) to c.accent.copy(alpha = 0.14f),
                        1f to Color.Transparent,
                        startX = 0f,
                        endX = fillW.coerceAtLeast(1f)
                    ),
                    size = Size(fillW, size.height)
                )
                // Sleek bottom progress bar inside card border
                val barH = 3.dp.toPx()
                val padX = 16.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.10f),
                    topLeft = Offset(padX, size.height - barH - 6.dp.toPx()),
                    size = Size(usableW, barH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barH, barH)
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(baseColor.copy(alpha = 0.90f), c.accentBright.copy(alpha = 0.95f))
                    ),
                    topLeft = Offset(padX, size.height - barH - 6.dp.toPx()),
                    size = Size((usableW * animatedFill.coerceIn(0f, 1f)).coerceAtLeast(barH), barH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barH, barH)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 15.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(9.dp)
                    .background(
                        if (isPast) dotColor.copy(alpha = 0.48f) else dotColor,
                        RoundedCornerShape(Dimens.pill)
                    )
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = occurrence.event.title,
                    style = MeridianType.emphasis,
                    color = if (isPast) c.text2 else c.text1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = EventTimeLogic.formatCompactDateTime(occurrence.start, now),
                        style = MeridianType.caption,
                        color = if (isPast) c.text3 else c.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (occurrence.event.repeat != Repeat.None) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "· ${occurrence.event.repeat.label}",
                            style = MeridianType.tab,
                            color = c.accentBright.copy(alpha = if (isPast) 0.55f else 0.92f),
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = remaining,
                    style = if (isLast24h) MeridianType.countdown else MeridianType.emphasis,
                    color = when {
                        completed -> c.ok
                        isPast -> c.text3
                        isLast24h -> c.accentBright
                        else -> c.text1
                    },
                    maxLines = 1
                )
                Text(
                    text = occurrence.event.category.label,
                    style = MeridianType.tab,
                    color = if (isPast) c.text3.copy(alpha = 0.7f) else c.text2
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = LocalMeridianColors.current
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Minimal geometric horizon + meridian arc mark
            Canvas(Modifier.size(72.dp)) {
                val r = size.minDimension * 0.42f
                val ctr = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(c.accent.copy(alpha = 0.28f), Color.Transparent),
                        center = ctr,
                        radius = size.minDimension * 0.52f
                    ),
                    center = ctr,
                    radius = size.minDimension * 0.52f
                )
                drawCircle(
                    color = c.accentBright.copy(alpha = 0.42f),
                    radius = r,
                    center = ctr,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.20f),
                    radius = r * 0.62f,
                    center = ctr,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                // Horizon line
                drawLine(
                    color = c.accentBright.copy(alpha = 0.65f),
                    start = Offset(ctr.x - r * 0.85f, ctr.y + r * 0.14f),
                    end = Offset(ctr.x + r * 0.85f, ctr.y + r * 0.14f),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Meridian dot on the arc
                drawCircle(
                    color = c.accentBright,
                    radius = 4.5.dp.toPx(),
                    center = Offset(ctr.x, ctr.y - r * 0.62f)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MeridianType.section,
                color = c.text1,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MeridianType.secondary,
                color = c.text2,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                GlassButton(
                    label = actionLabel,
                    onClick = onAction,
                    prominent = true
                )
            }
        }
    }
}
