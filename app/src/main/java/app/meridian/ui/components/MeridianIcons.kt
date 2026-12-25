package app.meridian.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class MeridianGlyphKind {
    HOME,
    MONTH,
    PLUS,
    SEARCH,
    SETTINGS,
    CLOCK,
    CALENDAR,
    CHEVRON_LEFT,
    CHEVRON_RIGHT,
    CLOSE,
    BELL,
    CHECK,
    BACK,
    TRASH,
    DOWNLOAD,
    UPLOAD,
    WAVE
}

@Composable
fun MeridianGlyph(
    kind: MeridianGlyphKind,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    strokeWidth: Dp = 1.9.dp
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = Stroke(
            width = strokeWidth.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        when (kind) {
            MeridianGlyphKind.HOME -> {
                val roof = Path().apply {
                    moveTo(w * 0.14f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.46f)
                }
                val body = Path().apply {
                    moveTo(w * 0.24f, h * 0.42f)
                    lineTo(w * 0.24f, h * 0.84f)
                    lineTo(w * 0.76f, h * 0.84f)
                    lineTo(w * 0.76f, h * 0.42f)
                }
                val door = Path().apply {
                    moveTo(w * 0.42f, h * 0.84f)
                    lineTo(w * 0.42f, h * 0.62f)
                    lineTo(w * 0.58f, h * 0.62f)
                    lineTo(w * 0.58f, h * 0.84f)
                }
                drawPath(roof, tint, style = s)
                drawPath(body, tint, style = s)
                drawPath(door, tint, style = s)
            }
            MeridianGlyphKind.MONTH, MeridianGlyphKind.CALENDAR -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.22f),
                    size = Size(w * 0.72f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.14f),
                    style = s
                )
                drawLine(tint, Offset(w * 0.14f, h * 0.42f), Offset(w * 0.86f, h * 0.42f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.12f), Offset(w * 0.34f, h * 0.28f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.12f), Offset(w * 0.66f, h * 0.28f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                if (kind == MeridianGlyphKind.MONTH) {
                    val dotR = w * 0.048f
                    listOf(0.33f, 0.50f, 0.67f).forEach { dx ->
                        drawCircle(tint, dotR, Offset(w * dx, h * 0.58f))
                    }
                    listOf(0.33f, 0.50f).forEach { dx ->
                        drawCircle(tint, dotR, Offset(w * dx, h * 0.72f))
                    }
                }
            }
            MeridianGlyphKind.PLUS -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.18f), Offset(w * 0.50f, h * 0.82f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.50f), Offset(w * 0.82f, h * 0.50f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
            }
            MeridianGlyphKind.SEARCH -> {
                val r = w * 0.27f
                val c = Offset(w * 0.44f, h * 0.44f)
                drawCircle(tint, r, c, style = s)
                drawLine(tint, Offset(w * 0.64f, h * 0.64f), Offset(w * 0.86f, h * 0.86f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
            }
            MeridianGlyphKind.SETTINGS -> {
                val c = Offset(w * 0.50f, h * 0.50f)
                drawCircle(tint, w * 0.16f, c, style = s)
                drawCircle(tint, w * 0.28f, c, style = s)
                repeat(8) { i ->
                    val a = (i * 45f) * PI.toFloat() / 180f
                    val r1 = w * 0.30f
                    val r2 = w * 0.42f
                    drawLine(
                        color = tint,
                        start = Offset(c.x + cos(a) * r1, c.y + sin(a) * r1),
                        end = Offset(c.x + cos(a) * r2, c.y + sin(a) * r2),
                        strokeWidth = strokeWidth.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            MeridianGlyphKind.CLOCK -> {
                val c = Offset(w * 0.50f, h * 0.50f)
                drawCircle(tint, w * 0.36f, c, style = s)
                drawLine(tint, c, Offset(w * 0.50f, h * 0.29f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                drawLine(tint, c, Offset(w * 0.66f, h * 0.56f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
            }
            MeridianGlyphKind.CHEVRON_LEFT -> {
                val path = Path().apply {
                    moveTo(w * 0.62f, h * 0.22f)
                    lineTo(w * 0.34f, h * 0.50f)
                    lineTo(w * 0.62f, h * 0.78f)
                }
                drawPath(path, tint, style = s)
            }
            MeridianGlyphKind.CHEVRON_RIGHT -> {
                val path = Path().apply {
                    moveTo(w * 0.38f, h * 0.22f)
                    lineTo(w * 0.66f, h * 0.50f)
                    lineTo(w * 0.38f, h * 0.78f)
                }
                drawPath(path, tint, style = s)
            }
            MeridianGlyphKind.CLOSE -> {
                drawLine(tint, Offset(w * 0.24f, h * 0.24f), Offset(w * 0.76f, h * 0.76f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.76f, h * 0.24f), Offset(w * 0.24f, h * 0.76f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
            }
            MeridianGlyphKind.BELL -> {
                val path = Path().apply {
                    moveTo(w * 0.22f, h * 0.70f)
                    lineTo(w * 0.78f, h * 0.70f)
                    cubicTo(w * 0.72f, h * 0.60f, w * 0.72f, h * 0.38f, w * 0.68f, h * 0.28f)
                    cubicTo(w * 0.63f, h * 0.16f, w * 0.37f, h * 0.16f, w * 0.32f, h * 0.28f)
                    cubicTo(w * 0.28f, h * 0.38f, w * 0.28f, h * 0.60f, w * 0.22f, h * 0.70f)
                    close()
                }
                drawPath(path, tint, style = s)
                drawLine(tint, Offset(w * 0.42f, h * 0.82f), Offset(w * 0.58f, h * 0.82f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
            }
            MeridianGlyphKind.CHECK -> {
                val path = Path().apply {
                    moveTo(w * 0.20f, h * 0.52f)
                    lineTo(w * 0.42f, h * 0.74f)
                    lineTo(w * 0.80f, h * 0.28f)
                }
                drawPath(path, tint, style = s)
            }
            MeridianGlyphKind.BACK -> {
                val path = Path().apply {
                    moveTo(w * 0.48f, h * 0.22f)
                    lineTo(w * 0.20f, h * 0.50f)
                    lineTo(w * 0.48f, h * 0.78f)
                }
                drawPath(path, tint, style = s)
                drawLine(tint, Offset(w * 0.22f, h * 0.50f), Offset(w * 0.82f, h * 0.50f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
            }
            MeridianGlyphKind.TRASH -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.38f, h * 0.14f), Offset(w * 0.62f, h * 0.14f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                val body = Path().apply {
                    moveTo(w * 0.26f, h * 0.26f)
                    lineTo(w * 0.31f, h * 0.84f)
                    lineTo(w * 0.69f, h * 0.84f)
                    lineTo(w * 0.74f, h * 0.26f)
                }
                drawPath(body, tint, style = s)
            }
            MeridianGlyphKind.DOWNLOAD -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.66f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                val arrow = Path().apply {
                    moveTo(w * 0.28f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.68f)
                    lineTo(w * 0.72f, h * 0.46f)
                }
                drawPath(arrow, tint, style = s)
                drawLine(tint, Offset(w * 0.20f, h * 0.84f), Offset(w * 0.80f, h * 0.84f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
            }
            MeridianGlyphKind.UPLOAD -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.66f), Offset(w * 0.50f, h * 0.18f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                val arrow = Path().apply {
                    moveTo(w * 0.28f, h * 0.38f)
                    lineTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.72f, h * 0.38f)
                }
                drawPath(arrow, tint, style = s)
                drawLine(tint, Offset(w * 0.20f, h * 0.84f), Offset(w * 0.80f, h * 0.84f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
            }
            MeridianGlyphKind.WAVE -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.44f), Offset(w * 0.18f, h * 0.56f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.26f), Offset(w * 0.34f, h * 0.74f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.86f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.30f), Offset(w * 0.66f, h * 0.70f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.82f, h * 0.42f), Offset(w * 0.82f, h * 0.58f), strokeWidth = strokeWidth.toPx(), cap = StrokeCap.Round)
            }
        }
    }
}
