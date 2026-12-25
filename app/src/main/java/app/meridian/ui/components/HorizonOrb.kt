package app.meridian.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meridian.domain.EventTimeLogic
import app.meridian.domain.Occurrence
import app.meridian.ui.glass.pressScale
import app.meridian.ui.system.motionAllowed
import app.meridian.ui.theme.Dimens
import app.meridian.ui.theme.LocalMeridianColors
import app.meridian.ui.theme.MeridianType
import app.meridian.ui.theme.categoryColor
import java.time.Duration
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HorizonOrb(
    occurrence: Occurrence?,
    now: ZonedDateTime,
    progress: Float,
    modifier: Modifier = Modifier,
    diameter: Dp = 256.dp,
    onClick: (() -> Unit)? = null
) {
    val c = LocalMeridianColors.current
    val animate = motionAllowed()
    val targetFraction = if (occurrence == null) 0f else progress.coerceIn(0f, 1f)
    val animatedLevel = animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (animate) {
            spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow)
        } else {
            tween(0)
        },
        label = "orbFill"
    ).value
    val shown = if (animate) animatedLevel else targetFraction

    val phase = if (animate) {
        rememberInfiniteTransition(label = "orbWave").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6_400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbPhase"
        ).value
    } else {
        0f
    }

    val completed = occurrence != null && EventTimeLogic.isCompleted(occurrence, now)
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(completed, occurrence?.event?.id) {
        if (completed && animate) {
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(950))
        }
    }

    val bubbles = remember {
        List(9) { i ->
            val seed = (i * 37 % 100) / 100f
            OrbBubble(
                x = 0.14f + seed * 0.72f,
                radius = 2.0f + (i % 3) * 1.1f,
                speed = 0.45f + (i % 4) * 0.15f,
                offset = seed,
                alpha = 0.24f + (i % 3) * 0.10f
            )
        }
    }

    val isLast24h = occurrence != null &&
        Duration.between(now.toInstant(), occurrence.start.toInstant()).seconds in 0..86_400L
    val remaining = when {
        occurrence == null -> "All clear"
        completed -> "Now"
        else -> EventTimeLogic.formatRemaining(occurrence.start, now)
    }
    val pct = (shown * 100f).roundToInt().coerceIn(0, 100)
    val interaction = remember { MutableInteractionSource() }
    val description = when {
        occurrence == null -> "No upcoming events"
        completed -> "${occurrence.event.title} is happening now"
        else -> "${occurrence.event.title}, $remaining remaining, $pct percent elapsed"
    }

    Box(
        modifier = modifier
            .size(diameter)
            .drawBehind {
                // Soft blue floor reflection beneath the orb
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            c.accent.copy(alpha = if (occurrence != null) 0.34f else 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height * 0.96f),
                        radius = size.width * 0.48f
                    ),
                    topLeft = Offset(size.width * 0.12f, size.height * 0.88f),
                    size = Size(size.width * 0.76f, size.height * 0.19f)
                )
            }
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = onClick
                        )
                        .then(pressScale(interaction))
                } else {
                    Modifier
                }
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        ) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Dark glass vessel body with subtle radial vignette
            drawCircle(color = Color(0xFF0A1424).copy(alpha = 0.76f), radius = radius)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFF03060C).copy(alpha = 0.62f)),
                    center = center,
                    radius = radius
                ),
                radius = radius
            )
            // Soft upper-left internal glass sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.34f, size.height * 0.22f),
                    radius = radius * 0.95f
                ),
                radius = radius
            )

            // Subtle hairline guide ring when empty
            val disc = Path().apply { addOval(Rect(Offset.Zero, Size(size.width, size.height))) }
            if (occurrence == null || shown <= 0.01f) {
                val lineY = size.height * 0.74f
                drawLine(
                    color = c.accentBright.copy(alpha = 0.26f),
                    start = Offset(size.width * 0.18f, lineY),
                    end = Offset(size.width * 0.82f, lineY),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Liquid fill clipped inside the orb
            val liquidLevel = if (occurrence == null) 0f else shown.coerceAtLeast(0.06f)
            val surfaceY = size.height * (1f - liquidLevel)
            val amplitude = if (animate && occurrence != null) 6.5.dp.toPx() else 0f

            clipPath(disc) {
                if (liquidLevel > 0f) {
                    val fillTop = if (completed) c.ok.copy(alpha = 0.86f) else c.accentBright.copy(alpha = 0.86f)
                    val fillBottom = if (completed) Color(0xFF147A53).copy(alpha = 0.96f) else c.accentDeep.copy(alpha = 0.96f)
                    drawOrbWave(
                        width = size.width,
                        height = size.height,
                        surfaceY = surfaceY,
                        amplitude = amplitude,
                        phase = phase,
                        layer = 0f,
                        top = fillTop,
                        bottom = fillBottom
                    )
                    drawOrbWave(
                        width = size.width,
                        height = size.height,
                        surfaceY = surfaceY - 2.dp.toPx(),
                        amplitude = amplitude * 0.58f,
                        phase = phase,
                        layer = 0.36f,
                        top = Color.White.copy(alpha = 0.26f),
                        bottom = Color.Transparent
                    )
                    if (animate) {
                        bubbles.forEach { b ->
                            val travel = (phase * b.speed + b.offset) % 1f
                            val y = size.height - travel * (size.height - surfaceY)
                            if (y > surfaceY + 4f) {
                                val fade = (1f - travel).coerceIn(0f, 1f)
                                drawCircle(
                                    color = Color.White.copy(alpha = b.alpha * fade),
                                    radius = b.radius.dp.toPx(),
                                    center = Offset(size.width * b.x, y)
                                )
                            }
                        }
                    }
                    // Luminous inner floor glow proportional to fill
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.08f + 0.16f * liquidLevel),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.50f, size.height * 0.86f),
                            radius = radius * (0.45f + 0.45f * liquidLevel)
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.86f),
                        radius = radius
                    )
                }
            }

            // Specular highlight arc (upper left glass sphere reflection)
            drawArc(
                color = Color.White.copy(alpha = 0.32f),
                startAngle = 200f,
                sweepAngle = 54f,
                useCenter = false,
                topLeft = Offset(size.width * 0.12f, size.height * 0.10f),
                size = Size(size.width * 0.62f, size.height * 0.62f),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )

            // Crisp outer glass rim with top-left illumination
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.10f))
                ),
                radius = radius - 0.8.dp.toPx(),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Subtle progress pulse ring at completion
            if (completed && animate) {
                val p = pulse.value.coerceIn(0f, 1f)
                if (p < 1f) {
                    drawCircle(
                        color = c.ok.copy(alpha = (1f - p) * 0.55f),
                        radius = radius * (0.86f + 0.14f * p),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }
            }
        }

        // Centered orb readout
        Column(
            modifier = Modifier.padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (occurrence != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .background(categoryColor(occurrence.event.category), RoundedCornerShape(Dimens.pill))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = occurrence.event.title,
                        style = MeridianType.emphasis,
                        color = Color.White.copy(alpha = 0.94f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = remaining,
                    style = (if (isLast24h) {
                        MeridianType.orbValue
                    } else {
                        MeridianType.orbValue.copy(fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = (-0.6).sp)
                    }).copy(
                        shadow = androidx.compose.ui.graphics.Shadow(
                            color = Color(0x88000000),
                            offset = Offset(0f, 3f),
                            blurRadius = 10f
                        )
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (completed) "Happening now" else "$pct% elapsed",
                    style = MeridianType.label,
                    color = if (completed) Color(0xFFB8FFE0) else Color(0xFFD5E5FF),
                    textAlign = TextAlign.Center
                )
                if (!completed) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = EventTimeLogic.formatDateTime(occurrence.start),
                        style = MeridianType.caption,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = "0",
                    style = MeridianType.orbValue.copy(fontSize = 54.sp, lineHeight = 58.sp),
                    color = c.text1.copy(alpha = 0.90f)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "UPCOMING EVENTS",
                    style = MeridianType.label,
                    color = c.text2
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Horizon is clear",
                    style = MeridianType.secondary,
                    color = c.accentBright
                )
            }
        }
    }
}

private data class OrbBubble(
    val x: Float,
    val radius: Float,
    val speed: Float,
    val offset: Float,
    val alpha: Float
)

private fun DrawScope.drawOrbWave(
    width: Float,
    height: Float,
    surfaceY: Float,
    amplitude: Float,
    phase: Float,
    layer: Float,
    top: Color,
    bottom: Color
) {
    val path = Path().apply {
        moveTo(0f, surfaceY)
        if (amplitude > 0f) {
            val step = width / 44f
            var x = 0f
            while (x < width) {
                val angle = (x / width * 2f + phase + layer) * 2f * PI.toFloat()
                lineTo(x, surfaceY + sin(angle) * amplitude)
                x += step
            }
            val endAngle = (2f + phase + layer) * 2f * PI.toFloat()
            lineTo(width, surfaceY + sin(endAngle) * amplitude)
        } else {
            lineTo(width, surfaceY)
        }
        lineTo(width, height)
        lineTo(0f, height)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(top, bottom),
            startY = surfaceY,
            endY = height
        )
    )
}
