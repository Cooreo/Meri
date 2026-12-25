package app.meridian.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meridian.R
import app.meridian.domain.Category

data class MeridianColors(
    val bg0: Color = Color(0xFF05070D),
    val bg1: Color = Color(0xFF0A101C),
    val bg2: Color = Color(0xFF111A2E),
    val oceanTop: Color = Color(0xFF10325E),
    val oceanMid: Color = Color(0xFF0A1E3E),
    val oceanDeep: Color = Color(0xFF050B18),
    val text1: Color = Color(0xFFF4F7FF),
    val text2: Color = Color(0xFFB3BFD8),
    val text3: Color = Color(0xFF8C9BB8),
    val accent: Color = Color(0xFF2E7CF6),
    val accentBright: Color = Color(0xFF5B9BFF),
    val accentDeep: Color = Color(0xFF1D5FE0),
    val ok: Color = Color(0xFF3ECF8E),
    val warn: Color = Color(0xFFF5B84D),
    val danger: Color = Color(0xFFF26D6D),
    // Translucent navy glass with crisp rim highlights (reference technique)
    val glassTint: Color = Color(0xB8121F38),
    val glassPanelTint: Color = Color(0xD00D182C),
    val glassChipTint: Color = Color(0xAD14233F),
    val glassRimStart: Color = Color(0x38FFFFFF),
    val glassRimEnd: Color = Color(0x10FFFFFF),
    val glassInner: Color = Color(0x16FFFFFF),
    val scrimTop: Color = Color(0x52000000),
    val scrimBottom: Color = Color(0x88040812)
)

val LocalMeridianColors = staticCompositionLocalOf { MeridianColors() }

object Dimens {
    val pill = 999.dp
    val card = 24.dp
    val inner = 18.dp
    val screenPadding = 20.dp
    val cardPadding = 18.dp
    val rhythm = 8.dp
    val gap = 12.dp
    val touch = 48.dp
    val navBarHeight = 96.dp
}

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_bold, FontWeight.Bold)
)

object MeridianType {
    val display = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.1).sp
    )
    val title = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.7).sp
    )
    val orbValue = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Bold,
        fontSize = 38.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum"
    )
    val countdown = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    )
    val section = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.3).sp
    )
    val emphasis = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    )
    val body = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    )
    val secondary = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
    val caption = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
    val label = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
    )
    val tab = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.2.sp
    )
}

private val MeridianTypography = Typography(
    displayLarge = MeridianType.display,
    displayMedium = MeridianType.orbValue,
    headlineLarge = MeridianType.title,
    headlineMedium = MeridianType.title,
    titleLarge = MeridianType.title,
    titleMedium = MeridianType.section,
    titleSmall = MeridianType.emphasis,
    bodyLarge = MeridianType.body,
    bodyMedium = MeridianType.body,
    bodySmall = MeridianType.caption,
    labelLarge = MeridianType.emphasis,
    labelMedium = MeridianType.label,
    labelSmall = MeridianType.tab
)

private val MeridianShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(Dimens.inner),
    large = RoundedCornerShape(Dimens.card),
    extraLarge = RoundedCornerShape(Dimens.pill)
)

@Composable
fun MeridianTheme(content: @Composable () -> Unit) {
    val colors = MeridianColors()
    val scheme = darkColorScheme(
        primary = colors.accent,
        onPrimary = Color.White,
        primaryContainer = colors.accentDeep.copy(alpha = 0.35f),
        onPrimaryContainer = colors.text1,
        secondary = colors.accentBright,
        onSecondary = Color.White,
        secondaryContainer = colors.glassTint,
        onSecondaryContainer = colors.text1,
        background = colors.bg0,
        onBackground = colors.text1,
        surface = colors.bg1,
        onSurface = colors.text1,
        surfaceVariant = colors.bg2,
        onSurfaceVariant = colors.text2,
        outline = colors.glassRimStart,
        outlineVariant = colors.glassRimEnd,
        error = colors.danger,
        onError = Color.White
    )
    CompositionLocalProvider(LocalMeridianColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = MeridianTypography,
            shapes = MeridianShapes,
            content = content
        )
    }
}

fun categoryColor(category: Category): Color = when (category) {
    Category.Work -> Color(0xFF5B9BFF)
    Category.Personal -> Color(0xFFFF8AA1)
    Category.Health -> Color(0xFF3ECF8E)
    Category.Travel -> Color(0xFF3FD6C1)
    Category.Other -> Color(0xFF9AA8C7)
}
