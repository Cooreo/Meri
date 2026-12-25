package app.meridian.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.meridian.ui.glass.AmbientOceanBackground
import app.meridian.ui.glass.GlassLevel
import app.meridian.ui.glass.GlassSurface
import app.meridian.ui.system.motionAllowed
import app.meridian.ui.theme.Dimens
import app.meridian.ui.theme.LocalMeridianColors
import app.meridian.ui.theme.MeridianType
import app.meridian.voice.VoiceEngine
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun VoiceBlobOverlay(
    line: String,
    voiceMuted: Boolean,
    onDismiss: () -> Unit
) {
    val c = LocalMeridianColors.current
    val context = LocalContext.current
    val animate = motionAllowed()
    val engine = remember(context) { VoiceEngine(context) }

    var isSpeaking by remember { mutableStateOf(true) }
    var targetPulse by remember { mutableFloatStateOf(0.55f) }
    val energy by animateFloatAsState(
        targetValue = if (isSpeaking) targetPulse else 0.14f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 240f),
        label = "voiceEnergy"
    )

    // Lifecycle: speak line on mount, clean up immediately on tap/dispose
    DisposableEffect(line, voiceMuted) {
        engine.speak(
            text = line,
            muted = voiceMuted,
            callbacks = object : VoiceEngine.Callbacks {
                override fun onSpeechState(speaking: Boolean, pulse: Float) {
                    isSpeaking = speaking
                    targetPulse = pulse
                }

                override fun onFinished() {
                    isSpeaking = false
                    targetPulse = 0.1f
                }
            }
        )
        onDispose {
            engine.release()
        }
    }

    // Gentle rhythmic modulation while active (ensures organic reaction even when TTS lacks PCM)
    LaunchedEffect(line, isSpeaking, voiceMuted) {
        if (!isSpeaking) {
            delay(1_100)
            onDismiss()
            return@LaunchedEffect
        }
        val started = System.currentTimeMillis()
        val maxDuration = if (voiceMuted) 4_800L else (3_600L + line.length * 68L).coerceAtMost(9_500L)
        while (isSpeaking && System.currentTimeMillis() - started < maxDuration) {
            val t = (System.currentTimeMillis() - started) / 1000f
            val syllable = 0.35f +
                0.32f * kotlin.math.abs(sin(t * 4.4f)) +
                0.24f * kotlin.math.abs(sin(t * 7.9f + 0.8f))
            targetPulse = syllable.coerceIn(0.25f, 1.0f)
            delay(90)
        }
        if (System.currentTimeMillis() - started >= maxDuration) {
            isSpeaking = false
            delay(400)
            onDismiss()
        }
    }

    val phase = if (animate) {
        rememberInfiniteTransition(label = "blob").animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "blobPhase"
        ).value
    } else {
        0.5f
    }

    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    engine.stop()
                    onDismiss()
                }
            )
    ) {
        AmbientOceanBackground(accentGlow = Color(0xFF2E7CF6))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "MERIDIAN",
                style = MeridianType.label,
                color = c.text2.copy(alpha = 0.85f),
                modifier = Modifier.padding(top = 12.dp)
            )

            // Fluid multi-layered organic morphing voice blob
            Canvas(
                modifier = Modifier.size(280.dp)
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val baseR = size.minDimension * 0.30f
                val amp = baseR * (0.06f + energy * 0.14f)

                // Ambient halo bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            c.accentBright.copy(alpha = 0.28f + energy * 0.22f),
                            c.accent.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = size.minDimension * 0.56f
                    ),
                    radius = size.minDimension * 0.56f,
                    center = Offset(cx, cy)
                )

                // Outer translucent fluid membrane
                val outerPath = blobPath(
                    cx = cx,
                    cy = cy,
                    baseRadius = baseR * (1.06f + energy * 0.10f),
                    amplitude = amp * 1.15f,
                    phase = phase * 1.0f,
                    seed = 0.4f
                )
                drawPath(
                    path = outerPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF5B9BFF).copy(alpha = 0.34f),
                            Color(0xFF1E5EE0).copy(alpha = 0.22f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                )
                drawPath(
                    path = outerPath,
                    color = Color.White.copy(alpha = 0.28f),
                    style = Stroke(width = 1.4.dp.toPx())
                )

                // Mid fluid body
                val midPath = blobPath(
                    cx = cx,
                    cy = cy,
                    baseRadius = baseR * (0.94f + energy * 0.09f),
                    amplitude = amp * 0.85f,
                    phase = -phase * 1.3f,
                    seed = 1.8f
                )
                drawPath(
                    path = midPath,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF9AC5FF).copy(alpha = 0.92f),
                            c.accent.copy(alpha = 0.90f),
                            c.accentDeep.copy(alpha = 0.96f)
                        ),
                        center = Offset(cx - baseR * 0.24f, cy - baseR * 0.28f),
                        radius = baseR * 1.45f
                    )
                )

                // Inner specular highlight blob
                val innerPath = blobPath(
                    cx = cx - baseR * 0.12f,
                    cy = cy - baseR * 0.14f,
                    baseRadius = baseR * (0.48f + energy * 0.08f),
                    amplitude = amp * 0.48f,
                    phase = phase * 2.0f,
                    seed = 3.1f
                )
                drawPath(
                    path = innerPath,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.56f),
                            Color(0xFFB5D6FF).copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(cx - baseR * 0.22f, cy - baseR * 0.24f),
                        radius = baseR * 0.72f
                    )
                )
            }

            // Subtitle glass pill + tap-to-skip hint
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassSurface(
                    shape = RoundedCornerShape(Dimens.card),
                    level = GlassLevel.PANEL,
                    tint = Color(0xC90E1B33),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = line,
                        style = MeridianType.section,
                        color = c.text1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 18.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (voiceMuted) "Muted · Tap anywhere to continue" else "Tap anywhere to skip",
                    style = MeridianType.caption,
                    color = c.text2.copy(alpha = 0.78f)
                )
            }
        }
    }
}

private fun blobPath(
    cx: Float,
    cy: Float,
    baseRadius: Float,
    amplitude: Float,
    phase: Float,
    seed: Float
): Path {
    val steps = 72
    val path = Path()
    for (i in 0..steps) {
        val angle = (i.toFloat() / steps) * (2f * PI).toFloat()
        val harmonic = 0.50f * sin(angle * 3f + phase + seed) +
            0.30f * sin(angle * 5f - phase * 1.4f + seed * 1.7f) +
            0.20f * cos(angle * 2f + phase * 0.9f)
        val r = baseRadius + amplitude * harmonic
        val x = cx + cos(angle) * r
        val y = cy + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
