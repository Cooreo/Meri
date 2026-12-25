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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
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
    val clampedProgress = if (isPast) 0f else progress.coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = if (animate) tween(380) else snap(),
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
    val pct = (clampedProgress * 100f).toInt().coerceIn(0, 100)
    val dotColor = categoryColor(occurrence.event.category)
    val shape = RoundedCornerShape(Dimens.card)
    val interaction = remember { MutableInteractionSource() }

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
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
        // Soft ambient wash inside upcoming card matching fill progress
        if (!isPast && animatedFill > 0.01f) {
            Canvas(Modifier.matchParentSize()) {
                val fillW = size.width * animatedFill.coerceIn(0f, 1f)
                val baseColor = if (completed) c.ok else dotColor
                val feather = 36.dp.toPx().coerceAtMost(fillW)
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to baseColor.copy(alpha = 0.16f),
                        ((fillW - feather) / fillW.coerceAtLeast(1f)).coerceIn(0f, 1f) to c.accent.copy(alpha = 0.10f),
                        1f to Color.Transparent,
                        startX = 0f,
                        endX = fillW.coerceAtLeast(1f)
                    ),
                    size = Size(fillW, size.height)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Top line: category dot + title + countdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .background(
                            if (isPast) dotColor.copy(alpha = 0.48f) else dotColor,
                            CircleShape
                        )
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = occurrence.event.title,
                    style = MeridianType.section,
                    color = if (isPast) c.text2 else c.text1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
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
            }

            Spacer(Modifier.height(5.dp))

            // Middle line: date + repeat + % filled (never collides on narrow screens)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(20.dp))
                val dateRepeat = buildString {
                    append(EventTimeLogic.formatCompactDateTime(occurrence.start, now))
                    if (occurrence.event.repeat != Repeat.None) {
                        append(" · ")
                        append(occurrence.event.repeat.label)
                    }
                }
                Text(
                    text = dateRepeat,
                    style = MeridianType.caption,
                    color = if (isPast) c.text3 else c.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = when {
                        isPast -> occurrence.event.category.label
                        occurrence.event.repeat != Repeat.None -> "$pct%"
                        else -> "$pct% · ${occurrence.event.category.label}"
                    },
                    style = MeridianType.tab,
                    color = if (isPast) c.text3.copy(alpha = 0.72f) else c.accentBright.copy(alpha = 0.92f),
                    maxLines = 1
                )
            }

            // Prominent liquid-filling progress bar on Upcoming events
            if (!isPast) {
                Spacer(Modifier.height(12.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                ) {
                    val barH = size.height
                    val radius = CornerRadius(barH / 2f, barH / 2f)
                    val baseColor = if (completed) c.ok else dotColor
                    // Recessed dark glass track
                    drawRoundRect(
                        color = Color(0x66040914),
                        topLeft = Offset.Zero,
                        size = Size(size.width, barH),
                        cornerRadius = radius
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.12f),
                        topLeft = Offset.Zero,
                        size = Size(size.width, barH),
                        cornerRadius = radius,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    // Luminous liquid fill
                    val fillFrac = animatedFill.coerceIn(0f, 1f)
                    if (fillFrac > 0.004f) {
                        val fillW = (size.width * fillFrac).coerceAtLeast(barH)
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                0f to c.accentDeep,
                                0.55f to baseColor,
                                1f to if (completed) Color(0xFF7BFFCA) else c.accentBright,
                                startX = 0f,
                                endX = fillW
                            ),
                            topLeft = Offset.Zero,
                            size = Size(fillW, barH),
                            cornerRadius = radius
                        )
                        // Subtle top specular gloss stripe across the filled liquid
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.36f),
                                1f to Color.Transparent,
                                startY = 0f,
                                endY = barH * 0.5f
                            ),
                            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                            size = Size((fillW - 2.dp.toPx()).coerceAtLeast(0f), barH * 0.42f),
                            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                        )
                    }
                }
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
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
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
                drawLine(
                    color = c.accentBright.copy(alpha = 0.65f),
                    start = Offset(ctr.x - r * 0.85f, ctr.y + r * 0.14f),
                    end = Offset(ctr.x + r * 0.85f, ctr.y + r * 0.14f),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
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
