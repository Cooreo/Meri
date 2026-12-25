package app.meridian.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.meridian.ui.system.motionAllowed
import app.meridian.ui.theme.Dimens
import app.meridian.ui.theme.LocalMeridianColors
import app.meridian.ui.theme.MeridianType
import kotlin.math.PI
import kotlin.math.sin

enum class GlassLevel { PANEL, CARD, CHIP }

@Composable
fun AmbientOceanBackground(
    modifier: Modifier = Modifier,
    accentGlow: Color = Color(0xFF1F6FEB)
) {
    val c = LocalMeridianColors.current
    val live = rememberResumed() && motionAllowed()

    val clock = rememberInfiniteTransition(label = "ocean").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22_000, easing = LinearEasing)
        ),
        label = "oceanClock"
    )
    var frozen by remember { mutableFloatStateOf(0.18f) }
    LaunchedEffect(live) {
        if (!live) frozen = clock.value
    }
    val t = if (live) clock.value else frozen

    Box(modifier = modifier.fillMaxSize()) {
        // Deep ocean base gradient
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to c.oceanTop,
                        0.28f to c.oceanMid,
                        0.68f to Color(0xFF071329),
                        1f to c.oceanDeep
                    )
                )
        )
        // Soft surface radiance + volumetric light rays + drifting particles
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft overhead caustic bloom (where the sunbeams enter the water)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF5FA8FF).copy(alpha = 0.28f),
                        accentGlow.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.56f, -h * 0.04f),
                    radius = w * 0.92f
                ),
                center = Offset(w * 0.56f, -h * 0.04f),
                radius = w * 0.92f
            )

            // Secondary cool teal-blue atmospheric wash on the left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1B5B9E).copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.08f, h * 0.34f),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.08f, h * 0.34f),
                radius = w * 0.72f
            )

            // Five soft diagonal light shafts fanning from the surface
            val rayBottom = h * 0.92f
            val rays = listOf(
                RaySpec(0.14f, 0.07f, 0.24f, -0.05f, 0.065f, 0.00f),
                RaySpec(0.32f, 0.09f, 0.28f, 0.02f, 0.085f, 0.22f),
                RaySpec(0.50f, 0.11f, 0.32f, 0.06f, 0.095f, 0.41f),
                RaySpec(0.68f, 0.08f, 0.26f, 0.11f, 0.070f, 0.63f),
                RaySpec(0.84f, 0.06f, 0.22f, 0.16f, 0.055f, 0.80f)
            )
            rays.forEach { ray ->
                val phase = (t + ray.phase) % 1f
                val sway = sin(phase * 2f * PI.toFloat()) * w * 0.038f
                val topLeftX = w * ray.topX + sway
                val topW = w * ray.topWidth
                val bottomLeftX = topLeftX + w * ray.slant - (w * ray.bottomWidth - topW) * 0.45f
                val bottomW = w * ray.bottomWidth
                val pulse = 0.78f + 0.22f * sin(phase * 2f * PI.toFloat() + 1.2f)
                val path = Path().apply {
                    moveTo(topLeftX, -h * 0.04f)
                    lineTo(topLeftX + topW, -h * 0.04f)
                    lineTo(bottomLeftX + bottomW, rayBottom)
                    lineTo(bottomLeftX, rayBottom)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        0f to Color(0xFFDCEEFF).copy(alpha = ray.alpha * pulse),
                        0.55f to Color(0xFF7CB8FF).copy(alpha = ray.alpha * 0.42f * pulse),
                        1f to Color.Transparent,
                        startY = 0f,
                        endY = rayBottom
                    )
                )
            }

            // Drifting ocean dust & soft rising micro-bubbles
            val particleCount = 26
            repeat(particleCount) { i ->
                val seedA = ((i * 73) % 100) / 100f
                val seedB = ((i * 37 + 19) % 100) / 100f
                val speed = 0.35f + (i % 4) * 0.18f
                val progress = (t * speed + seedA) % 1f
                val driftX = sin((progress * 2f + seedB) * 2f * PI.toFloat()) * 10.dp.toPx()
                val x = w * (0.04f + ((i * 0.618f) % 0.92f)) + driftX
                val y = h * (1.06f - progress * 1.14f)
                val r = if (i % 5 == 0) (3.2f + (i % 3) * 1.2f) * density else (1.1f + (i % 3) * 0.7f) * density
                val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
                val alpha = (if (i % 5 == 0) 0.14f else 0.24f) * fade
                drawCircle(
                    color = Color(0xFFE4F0FF).copy(alpha = alpha),
                    radius = r,
                    center = Offset(x, y)
                )
            }
        }

        // Gentle top & bottom vignette so status bar and floating nav always pop cleanly
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xFF061326).copy(alpha = 0.36f),
                        0.28f to Color.Transparent,
                        0.76f to Color(0xFF050B16).copy(alpha = 0.26f),
                        1f to Color(0xFF04070E).copy(alpha = 0.62f)
                    )
                )
        )
    }
}

private data class RaySpec(
    val topX: Float,
    val topWidth: Float,
    val bottomWidth: Float,
    val slant: Float,
    val alpha: Float,
    val phase: Float
)

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Dimens.card),
    tint: Color? = null,
    shadow: Boolean = true,
    level: GlassLevel = GlassLevel.CARD,
    rimHighlight: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val c = LocalMeridianColors.current
    val fill = tint ?: when (level) {
        GlassLevel.PANEL -> c.glassPanelTint
        GlassLevel.CARD -> c.glassTint
        GlassLevel.CHIP -> c.glassChipTint
    }
    val shadowModifier = if (shadow && level != GlassLevel.CHIP) {
        Modifier.shadow(
            elevation = if (level == GlassLevel.PANEL) 22.dp else 14.dp,
            shape = shape,
            clip = false,
            ambientColor = Color(0xFF1A5CD9).copy(alpha = 0.28f),
            spotColor = Color(0xFF040A16).copy(alpha = 0.55f)
        )
    } else {
        Modifier
    }
    val rimStart = rimHighlight ?: c.glassRimStart
    val rimEnd = if (rimHighlight != null) rimHighlight.copy(alpha = 0.20f) else c.glassRimEnd
    val borderWidth = if (level == GlassLevel.CHIP) 0.9.dp else 1.dp

    Box(
        modifier = modifier
            .then(shadowModifier)
            .clip(shape)
            .background(fill, shape)
            .background(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (level == GlassLevel.CHIP) 0.08f else 0.11f),
                    0.44f to Color.Transparent
                ),
                shape
            )
            .border(
                width = borderWidth,
                brush = Brush.linearGradient(listOf(rimStart, rimEnd)),
                shape = shape
            )
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Dimens.card),
    tint: Color? = null,
    shadow: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(Dimens.cardPadding),
    content: @Composable ColumnScope.() -> Unit
) {
    GlassSurface(modifier = modifier, shape = shape, tint = tint, shadow = shadow, level = GlassLevel.CARD) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun pressScale(interaction: MutableInteractionSource): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val moving = motionAllowed()
    val scale by animateFloatAsState(
        targetValue = if (pressed && moving) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 700f),
        label = "pressScale"
    )
    return Modifier.graphicsLayer {
        scaleX = if (moving) scale else 1f
        scaleY = if (moving) scale else 1f
    }
}

@Composable
fun GlassButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    prominent: Boolean = false,
    destructive: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 11.dp)
) {
    val c = LocalMeridianColors.current
    val shape = RoundedCornerShape(Dimens.pill)
    val tint = when {
        !enabled -> c.glassChipTint.copy(alpha = 0.45f)
        destructive -> c.danger.copy(alpha = 0.24f)
        prominent -> c.accent.copy(alpha = 0.92f)
        else -> null
    }
    val rim = when {
        prominent && enabled -> Color(0xFF9EC3FF).copy(alpha = 0.65f)
        destructive && enabled -> c.danger.copy(alpha = 0.55f)
        else -> null
    }
    val textColor = when {
        !enabled -> c.text3
        destructive -> c.danger
        prominent -> Color.White
        else -> c.text1
    }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true
    ) {
        GlassSurface(
            modifier = Modifier
                .defaultMinSize(minHeight = 44.dp)
                .then(if (enabled) pressScale(interaction) else Modifier),
            shape = shape,
            tint = tint,
            shadow = prominent && enabled,
            level = if (prominent) GlassLevel.CARD else GlassLevel.CHIP,
            rimHighlight = rim
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = label,
                    color = textColor,
                    style = MeridianType.emphasis,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun GlassChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    dotColor: Color? = null,
    leading: (@Composable () -> Unit)? = null
) {
    val c = LocalMeridianColors.current
    val shape = RoundedCornerShape(Dimens.pill)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true
    ) {
        GlassSurface(
            modifier = Modifier
                .defaultMinSize(minHeight = 38.dp)
                .then(pressScale(interaction)),
            shape = shape,
            tint = if (selected) c.accent.copy(alpha = 0.80f) else null,
            shadow = false,
            level = GlassLevel.CHIP,
            rimHighlight = if (selected) Color(0xFF9BC2FF).copy(alpha = 0.65f) else null
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (dotColor != null) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(if (selected) Color.White else dotColor, RoundedCornerShape(Dimens.pill))
                    )
                    Spacer(Modifier.width(7.dp))
                }
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = label,
                    color = if (selected) Color.White else c.text1,
                    style = MeridianType.secondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlassChipRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(8.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(8.dp),
    content: @Composable FlowRowScope.() -> Unit
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        content = content
    )
}

@Composable
fun StatChip(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val c = LocalMeridianColors.current
    val shape = RoundedCornerShape(Dimens.pill)
    val interaction = remember { MutableInteractionSource() }
    val base = if (onClick != null) {
        modifier
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .minimumInteractiveComponentSize()
    } else {
        modifier
    }
    Box(modifier = base, contentAlignment = Alignment.Center) {
        GlassSurface(
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .then(if (onClick != null) pressScale(interaction) else Modifier),
            shape = shape,
            shadow = false,
            level = GlassLevel.CHIP
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 13.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (dotColor != null) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .background(dotColor, RoundedCornerShape(Dimens.pill))
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = value,
                    style = MeridianType.emphasis,
                    color = c.text1,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MeridianType.tab,
                    color = c.text2,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun GlassIconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val c = LocalMeridianColors.current
    val shape = RoundedCornerShape(Dimens.pill)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(Dimens.touch)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .then(pressScale(interaction))
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier.size(42.dp),
            shape = shape,
            tint = if (selected) c.accent.copy(alpha = 0.78f) else null,
            shadow = false,
            level = GlassLevel.CHIP
        ) {
            Box(Modifier.size(20.dp).align(Alignment.Center), contentAlignment = Alignment.Center, content = content)
        }
    }
}

@Composable
private fun rememberResumed(): Boolean {
    val owner = LocalLifecycleOwner.current
    var resumed by remember { mutableStateOf(true) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> resumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> resumed = false
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return resumed
}
