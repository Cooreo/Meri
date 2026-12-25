package app.meridian.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.meridian.ui.glass.GlassLevel
import app.meridian.ui.glass.GlassSurface
import app.meridian.ui.system.motionAllowed
import app.meridian.ui.theme.Dimens
import app.meridian.ui.theme.LocalMeridianColors
import app.meridian.ui.theme.MeridianType
import kotlin.math.roundToInt

enum class NavTab(val label: String) {
    HOME("Home"),
    MONTH("Month"),
    SEARCH("Search"),
    SETTINGS("Settings")
}

@Composable
fun FloatingNavBar(
    current: NavTab,
    onSelect: (NavTab) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalMeridianColors.current
    val animate = motionAllowed()
    val pillShape = RoundedCornerShape(Dimens.pill)
    val density = LocalDensity.current

    var barBounds by remember { mutableStateOf(Rect.Zero) }
    val tabBounds = remember { mutableStateMapOf<NavTab, Rect>() }

    val targetRect = tabBounds[current]
    val targetLeft = if (barBounds != Rect.Zero && targetRect != null) targetRect.left - barBounds.left else 0f
    val targetWidth = targetRect?.width ?: 0f

    val lensX = remember { Animatable(0f) }
    val lensW = remember { Animatable(0f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(current, targetLeft, targetWidth) {
        if (targetWidth <= 0f) return@LaunchedEffect
        if (!initialized || !animate) {
            lensX.snapTo(targetLeft)
            lensW.snapTo(targetWidth)
            initialized = true
        } else {
            lensX.animateTo(targetLeft, spring(dampingRatio = 0.68f, stiffness = 420f))
        }
    }
    LaunchedEffect(targetWidth) {
        if (targetWidth > 0f && initialized && animate) {
            lensW.animateTo(targetWidth, spring(dampingRatio = 0.72f, stiffness = 420f))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Glass pill container
        GlassSurface(
            shape = pillShape,
            level = GlassLevel.PANEL,
            tint = Color(0xEC0C172B),
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .onGloballyPositioned { barBounds = it.boundsInRoot() }
        ) {
            // Sliding liquid lens indicator behind active tab
            if (initialized && lensW.value > 0f) {
                val widthDp = with(density) { lensW.value.toDp() }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(lensX.value.roundToInt(), 0) }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .width(widthDp - 4.dp)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .background(
                            Brush.verticalGradient(
                                0f to c.accent.copy(alpha = 0.28f),
                                1f to c.accentDeep.copy(alpha = 0.14f)
                            ),
                            pillShape
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.28f),
                                    c.accentBright.copy(alpha = 0.18f)
                                )
                            ),
                            shape = pillShape
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavBarItem(
                    tab = NavTab.HOME,
                    current = current,
                    onSelect = onSelect,
                    onBounds = { tabBounds[NavTab.HOME] = it }
                )
                NavBarItem(
                    tab = NavTab.MONTH,
                    current = current,
                    onSelect = onSelect,
                    onBounds = { tabBounds[NavTab.MONTH] = it }
                )
                // Reserve space for the raised center + button
                Box(Modifier.width(64.dp))
                NavBarItem(
                    tab = NavTab.SEARCH,
                    current = current,
                    onSelect = onSelect,
                    onBounds = { tabBounds[NavTab.SEARCH] = it }
                )
                NavBarItem(
                    tab = NavTab.SETTINGS,
                    current = current,
                    onSelect = onSelect,
                    onBounds = { tabBounds[NavTab.SETTINGS] = it }
                )
            }
        }

        // Raised round + button centered above the pill bar
        AddOrbButton(
            onClick = onAdd,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-8).dp)
        )
    }
}

@Composable
private fun RowScope.NavBarItem(
    tab: NavTab,
    current: NavTab,
    onSelect: (NavTab) -> Unit,
    onBounds: (Rect) -> Unit
) {
    val c = LocalMeridianColors.current
    val isSelected = tab == current
    val tint = if (isSelected) c.accentBright else c.text2
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else if (isSelected) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "navItemScale"
    )

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .onGloballyPositioned { onBounds(it.boundsInRoot()) }
            .clip(RoundedCornerShape(Dimens.pill))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = { onSelect(tab) }
            )
            .semantics {
                contentDescription = tab.label
                selected = isSelected
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        MeridianGlyph(
            kind = when (tab) {
                NavTab.HOME -> MeridianGlyphKind.HOME
                NavTab.MONTH -> MeridianGlyphKind.MONTH
                NavTab.SEARCH -> MeridianGlyphKind.SEARCH
                NavTab.SETTINGS -> MeridianGlyphKind.SETTINGS
            },
            tint = tint,
            size = 21.dp
        )
        Text(
            text = tab.label,
            style = MeridianType.tab,
            color = if (isSelected) c.accentBright else c.text2.copy(alpha = 0.85f),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}

@Composable
private fun AddOrbButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalMeridianColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val animate = motionAllowed()
    val squash by animateFloatAsState(
        targetValue = if (pressed && animate) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.35f, stiffness = 750f),
        label = "addSquash"
    )
    val ripple = remember { Animatable(0f) }
    LaunchedEffect(pressed) {
        if (pressed && animate) {
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(380))
        }
    }

    Box(
        modifier = modifier
            .size(62.dp)
            .graphicsLayer {
                scaleX = 1f + (1f - squash) * 0.7f
                scaleY = squash
            }
            .shadow(
                elevation = 16.dp,
                shape = CircleShape,
                ambientColor = c.accent.copy(alpha = 0.65f),
                spotColor = c.accent.copy(alpha = 0.55f)
            )
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    0f to c.accentBright,
                    1f to c.accentDeep
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.14f))
                ),
                shape = CircleShape
            )
            .drawBehind {
                val p = ripple.value.coerceIn(0f, 1f)
                if (p > 0f && p < 1f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.34f * (1f - p)),
                        radius = size.minDimension * 0.65f * p,
                        center = center
                    )
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = "Add event" },
        contentAlignment = Alignment.Center
    ) {
        MeridianGlyph(
            kind = MeridianGlyphKind.PLUS,
            tint = Color.White,
            size = 26.dp,
            strokeWidth = 2.6.dp
        )
    }
}
