package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppTab
import com.example.ui.theme.CameraUiParadigm
import com.example.ui.theme.MemoriesssMotion
import com.example.ui.theme.MemoriesssThemeSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/**
 * Cached parametric outline helper: builds a closed polar path once per Size change so
 * repeated Compose layout/draw passes never reallocate trig Paths on every frame.
 */
private class CachedOutlineHolder {
    private var lastWidth = -1f
    private var lastHeight = -1f
    private var cachedOutline: Outline? = null

    inline fun getOrBuild(size: Size, builder: () -> Path): Outline {
        val prev = cachedOutline
        if (prev != null && lastWidth == size.width && lastHeight == size.height) {
            return prev
        }
        lastWidth = size.width
        lastHeight = size.height
        val built = Outline.Generic(builder())
        cachedOutline = built
        return built
    }
}

/**
 * Iconic Material 3 Expressive scalloped cookie shape (used for Camera badge, shutter halo, stickers).
 */
data class ExpressiveScallopShape(
    val lobes: Int = 10,
    val waveDepth: Float = 0.095f
) : Shape {
    private val cache = CachedOutlineHolder()

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        cache.getOrBuild(size) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = min(cx, cy) * (1f - waveDepth)
            val amp = min(cx, cy) * waveDepth
            val path = Path()
            val steps = 56
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * 2f * PI.toFloat()
                val r = baseR + amp * cos(lobes * theta)
                val x = cx + r * cos(theta)
                val y = cy + r * sin(theta)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            path
        }
}

/**
 * Official Material 3 Expressive 4-leaf soft clover shape.
 */
data class ExpressiveCloverShape(
    val lobes: Int = 4,
    val waveDepth: Float = 0.135f
) : Shape {
    private val cache = CachedOutlineHolder()

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        cache.getOrBuild(size) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = min(cx, cy) * (1f - waveDepth * 0.85f)
            val amp = min(cx, cy) * waveDepth
            val path = Path()
            val steps = 52
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * 2f * PI.toFloat()
                val r = baseR + amp * cos(lobes * theta + PI.toFloat() / 4f)
                val x = cx + r * cos(theta)
                val y = cy + r * sin(theta)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            path
        }
}

/**
 * Material 3 Expressive soft starburst shape (great for Presets / creative accents).
 */
data class ExpressiveBurstShape(
    val points: Int = 8,
    val waveDepth: Float = 0.14f
) : Shape {
    private val cache = CachedOutlineHolder()

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        cache.getOrBuild(size) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = min(cx, cy)
            val path = Path()
            val steps = 56
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * 2f * PI.toFloat()
                val wave = cos(points * theta)
                val sharpened = sign(wave) * abs(wave).pow(0.75f)
                val r = maxR * (1f - waveDepth * 0.9f) + maxR * waveDepth * sharpened
                val x = cx + r * cos(theta)
                val y = cy + r * sin(theta)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            path
        }
}

/**
 * Smooth organic superellipse squircle (signature M3 Expressive rounded container).
 */
data class ExpressiveSquircleShape(
    val power: Float = 3.2f
) : Shape {
    private val cache = CachedOutlineHolder()

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        cache.getOrBuild(size) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = cx * 0.98f
            val ry = cy * 0.98f
            val path = Path()
            val steps = 48
            val exp = 2f / power
            for (i in 0..steps) {
                val t = (i.toFloat() / steps) * 2f * PI.toFloat()
                val ct = cos(t)
                val st = sin(t)
                val x = cx + rx * sign(ct) * abs(ct).pow(exp)
                val y = cy + ry * sign(st) * abs(st).pow(exp)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            path
        }
}

/**
 * Rounded soft polygon (hexagon by default) for M3 Expressive Settings/utility badges.
 */
data class ExpressivePolygonShape(
    val sides: Int = 6,
    val roundness: Float = 0.08f
) : Shape {
    private val cache = CachedOutlineHolder()

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        cache.getOrBuild(size) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = min(cx, cy) * (1f - roundness * 0.5f)
            val path = Path()
            val steps = 48
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * 2f * PI.toFloat() - PI.toFloat() / 2f
                val r = maxR * (1f - roundness * 0.5f + roundness * 0.5f * cos(sides * theta))
                val x = cx + r * cos(theta)
                val y = cy + r * sin(theta)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            path
        }
}

/**
 * Sculpted Material 3 Expressive soft gem / diamond-petal shape (used for Presets).
 */
data class ExpressiveGemShape(
    val roundness: Float = 0.28f
) : Shape {
    private val cache = CachedOutlineHolder()

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        cache.getOrBuild(size) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = cx * 0.96f
            val ry = cy * 0.96f
            val path = Path()
            val steps = 56
            val exp = 1.15f + roundness * 1.1f
            for (i in 0..steps) {
                val t = (i.toFloat() / steps) * 2f * PI.toFloat()
                val ct = cos(t)
                val st = sin(t)
                val x = cx + rx * sign(ct) * abs(ct).pow(exp)
                val y = cy + ry * sign(st) * abs(st).pow(exp)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            path
        }
}

// Pre-allocated singleton shapes to guarantee zero per-recomposition object churn
private val NavCameraShape = ExpressiveScallopShape(lobes = 10, waveDepth = 0.095f)
private val NavMemoriesShape = ExpressiveCloverShape(lobes = 4, waveDepth = 0.12f)
private val NavStudioShape = ExpressiveSquircleShape(power = 3.0f)
private val NavPresetsShape = ExpressiveGemShape(roundness = 0.22f)
private val NavSettingsShape = ExpressivePolygonShape(sides = 6, roundness = 0.11f)
private val PressedMorphShape = RoundedCornerShape(14.dp)

fun expressiveShapeForTab(tab: AppTab): Shape = when (tab) {
    AppTab.CAMERA -> NavCameraShape
    AppTab.MEMORIES -> NavMemoriesShape
    AppTab.STUDIO -> NavStudioShape
    AppTab.PRESETS -> NavPresetsShape
    AppTab.SETTINGS -> NavSettingsShape
}

/**
 * Official Material 3 Expressive grouped card shape (large outer corners, tight inner corners).
 */
fun expressiveGroupShape(index: Int, count: Int, outer: Dp = 28.dp, inner: Dp = 10.dp): Shape =
    when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }

/**
 * Tactile Neumorphic clay surface modifier using dual soft opposing highlights & shadows.
 * When [pressed] is true, draws a recessed inner shadow groove instead of an extruded raise.
 */
fun Modifier.neumorphicSurface(
    pressed: Boolean,
    corner: Dp = 18.dp,
    baseColor: Color,
    isDark: Boolean = false
): Modifier = this
    .drawBehind {
        val r = CornerRadius(corner.toPx(), corner.toPx())
        val lightCol = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.85f)
        val darkCol = if (isDark) Color.Black.copy(alpha = 0.58f) else Color(0xFFA7B3C6).copy(alpha = 0.52f)
        if (!pressed) {
            val d1 = 4.dp.toPx()
            val d2 = 2.dp.toPx()
            drawRoundRect(color = darkCol, topLeft = Offset(d1, d1), size = size, cornerRadius = r)
            drawRoundRect(color = darkCol.copy(alpha = darkCol.alpha * 0.45f), topLeft = Offset(d2, d2), size = size, cornerRadius = r)
            drawRoundRect(color = lightCol, topLeft = Offset(-d1 * 0.8f, -d1 * 0.8f), size = size, cornerRadius = r)
        }
        drawRoundRect(color = baseColor, cornerRadius = r)
        if (pressed) {
            val strokePx = 2.2.dp.toPx()
            drawRoundRect(color = darkCol.copy(alpha = 0.55f), topLeft = Offset(strokePx * 0.35f, strokePx * 0.35f), size = size, cornerRadius = r, style = Stroke(strokePx))
            drawRoundRect(color = lightCol.copy(alpha = 0.55f), topLeft = Offset(-strokePx * 0.25f, -strokePx * 0.25f), size = size, cornerRadius = r, style = Stroke(strokePx * 0.7f))
        }
    }

/**
 * Crisp 90s Retro pixel-offset hard drop shadow (zero blur).
 * Buttons physically press down into their shadow by [offsetDp] when [pressed] is true.
 */
fun Modifier.retroOffsetShadow(
    pressed: Boolean,
    corner: Dp = 2.dp,
    shadowColor: Color,
    offsetDp: Dp = 3.dp
): Modifier = this.drawBehind {
    if (!pressed) {
        val off = offsetDp.toPx()
        drawRoundRect(
            color = shadowColor,
            topLeft = Offset(off, off),
            size = size,
            cornerRadius = CornerRadius(corner.toPx(), corner.toPx())
        )
    }
}

/**
 * Unified Hideable & Smoothly Draggable (Horizontal + Vertical) Floating Pill Navigation Bar.
 * Preserves floating pill geometry + rounded corners across ALL 5 theme paradigms:
 * Classic/Expressive, Camera Pro, Master Rangefinder, Neumorphic, and Retro 90s.
 */
@Composable
fun ExpressiveFloatingNavBar(
    selectedTab: AppTab,
    isCameraMode: Boolean,
    hapticsEnabled: Boolean = true,
    isHidden: Boolean = false,
    onToggleHidden: (Boolean) -> Unit = {},
    companionIcon: ImageVector = Icons.Filled.CameraAlt,
    companionDescription: String = "Quick action",
    onCompanionClick: () -> Unit = {},
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val styleSpec = MemoriesssThemeSpec
    val paradigm = styleSpec.uiParadigm
    val isDark = styleSpec.themeId.isDarkSwatch || colors.background.red < 0.25f

    var showDestinationPill by remember { mutableStateOf(false) }
    var firstRender by remember { mutableStateOf(true) }
    LaunchedEffect(selectedTab) {
        if (firstRender) {
            firstRender = false
            return@LaunchedEffect
        }
        showDestinationPill = true
        delay(1000L)
        showDestinationPill = false
    }

    val dockContainer by animateColorAsState(
        targetValue = when (paradigm) {
            CameraUiParadigm.NEUMORPHIC_SOFT -> colors.surface
            CameraUiParadigm.PRO_SYSTEM -> colors.surfaceContainerLowest
            CameraUiParadigm.RETRO_PIXEL -> colors.surface
            else -> if (isCameraMode) colors.surfaceContainerHighest else colors.surfaceContainerHigh
        },
        animationSpec = MemoriesssMotion.effectsFast(),
        label = "dockBg"
    )
    val dockBorderColor by animateColorAsState(
        targetValue = when (paradigm) {
            CameraUiParadigm.CLASSIC_VINTAGE -> colors.tertiary
            CameraUiParadigm.RETRO_PIXEL -> colors.outline
            else -> colors.outlineVariant
        },
        animationSpec = MemoriesssMotion.effectsFast(),
        label = "dockBorder"
    )
    val dockCorner by animateDpAsState(
        targetValue = when (paradigm) {
            CameraUiParadigm.PRO_SYSTEM -> 26.dp
            CameraUiParadigm.CLASSIC_VINTAGE -> 28.dp
            CameraUiParadigm.NEUMORPHIC_SOFT -> 32.dp
            CameraUiParadigm.RETRO_PIXEL -> 24.dp
            CameraUiParadigm.EXPRESSIVE -> when (selectedTab) {
                AppTab.CAMERA, AppTab.MEMORIES, AppTab.SETTINGS -> 32.dp
                AppTab.STUDIO -> 28.dp
                AppTab.PRESETS -> 24.dp
            }
        },
        animationSpec = MemoriesssMotion.SnappyDpSpring,
        label = "dockMorphCorner"
    )

    // Smooth vertical + horizontal drag state clamped inside viewport bounds
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    var barWidthPx by remember { mutableFloatStateOf(0f) }
    var barHeightPx by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val maxAbsX = ((containerWidthPx - barWidthPx) * 0.5f).coerceAtLeast(16f)
        val minDragY = -(containerHeightPx - barHeightPx - with(density) { 42.dp.toPx() }).coerceAtLeast(0f)

        val dragGestureModifier = Modifier.pointerInput(maxAbsX, minDragY) {
            detectDragGestures(
                onDragEnd = {
                    val targetX = dragX.value.coerceIn(-maxAbsX, maxAbsX)
                    val targetY = dragY.value.coerceIn(minDragY, 0f)
                    scope.launch {
                        launch { dragX.animateTo(targetX, spring(dampingRatio = 0.78f, stiffness = 420f)) }
                        launch { dragY.animateTo(targetY, spring(dampingRatio = 0.78f, stiffness = 420f)) }
                    }
                },
                onDragCancel = {
                    val targetX = dragX.value.coerceIn(-maxAbsX, maxAbsX)
                    val targetY = dragY.value.coerceIn(minDragY, 0f)
                    scope.launch {
                        launch { dragX.animateTo(targetX, spring()) }
                        launch { dragY.animateTo(targetY, spring()) }
                    }
                }
            ) { change, dragAmount ->
                change.consume()
                scope.launch {
                    dragX.snapTo((dragX.value + dragAmount.x).coerceIn(-maxAbsX - 24f, maxAbsX + 24f))
                    dragY.snapTo((dragY.value + dragAmount.y).coerceIn(minDragY - 24f, 12f))
                }
            }
        }

        // Transient destination label above bar when switching tabs
        AnimatedVisibility(
            visible = showDestinationPill && !isHidden,
            enter = fadeIn(MemoriesssMotion.effectsFast()) + scaleIn(
                initialScale = 0.86f,
                animationSpec = MemoriesssMotion.spatialFast()
            ),
            exit = fadeOut(MemoriesssMotion.effectsFast()) + scaleOut(
                targetScale = 0.90f,
                animationSpec = MemoriesssMotion.effectsFast()
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset { IntOffset(dragX.value.roundToInt(), (dragY.value - with(density) { 74.dp.toPx() }).roundToInt()) }
        ) {
            Surface(
                shape = CircleShape,
                color = colors.inverseSurface,
                shadowElevation = 4.dp
            ) {
                Text(
                    text = selectedTab.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.inverseOnSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Full Draggable & Hideable Floating Pill Navigation Bar + Companion FAB
        AnimatedVisibility(
            visible = !isHidden,
            enter = fadeIn(MemoriesssMotion.effectsFast()) + scaleIn(
                initialScale = 0.90f,
                animationSpec = MemoriesssMotion.spatialFast()
            ),
            exit = fadeOut(MemoriesssMotion.effectsFast()) + scaleOut(
                targetScale = 0.88f,
                animationSpec = MemoriesssMotion.effectsFast()
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset { IntOffset(dragX.value.roundToInt(), dragY.value.roundToInt()) }
                .onSizeChanged {
                    barWidthPx = it.width.toFloat()
                    barHeightPx = it.height.toFloat()
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .then(dragGestureModifier),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val barBorder = when (paradigm) {
                    CameraUiParadigm.NEUMORPHIC_SOFT -> null
                    CameraUiParadigm.CLASSIC_VINTAGE -> BorderStroke(1.5.dp, dockBorderColor)
                    CameraUiParadigm.RETRO_PIXEL -> BorderStroke(1.8.dp, dockBorderColor)
                    else -> BorderStroke(1.25.dp, dockBorderColor)
                }

                // Floating Pill Navigation Capsule
                Surface(
                    color = dockContainer,
                    shape = RoundedCornerShape(dockCorner),
                    tonalElevation = 0.dp,
                    shadowElevation = if (paradigm == CameraUiParadigm.NEUMORPHIC_SOFT) 0.dp else 6.dp,
                    border = barBorder,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .let { mod ->
                            when (paradigm) {
                                CameraUiParadigm.NEUMORPHIC_SOFT -> mod.neumorphicSurface(
                                    pressed = false,
                                    corner = dockCorner,
                                    baseColor = dockContainer,
                                    isDark = isDark
                                )
                                CameraUiParadigm.RETRO_PIXEL -> mod.retroOffsetShadow(
                                    pressed = false,
                                    corner = dockCorner,
                                    shadowColor = if (isDark) Color.Black else colors.onBackground,
                                    offsetDp = 3.dp
                                )
                                else -> mod
                            }
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            val interaction = remember { MutableInteractionSource() }
                            val pressed by interaction.collectIsPressedAsState()

                            val itemScale by animateFloatAsState(
                                targetValue = when {
                                    pressed -> 0.86f
                                    selected -> 1.04f
                                    else -> 0.94f
                                },
                                animationSpec = MemoriesssMotion.spatialBouncy(),
                                label = "dockItemScale_${tab.route}"
                            )
                            val spinPop by animateFloatAsState(
                                targetValue = if (selected) 0f else -8f,
                                animationSpec = MemoriesssMotion.spatialBouncy(),
                                label = "dockItemSpin_${tab.route}"
                            )
                            val activeBg by animateColorAsState(
                                targetValue = when {
                                    !selected -> Color.Transparent
                                    paradigm == CameraUiParadigm.CLASSIC_VINTAGE -> colors.secondaryContainer
                                    else -> colors.primary
                                },
                                animationSpec = MemoriesssMotion.effectsFast(),
                                label = "dockItemBg_${tab.route}"
                            )
                            val iconTint by animateColorAsState(
                                targetValue = when {
                                    !selected -> colors.onSurfaceVariant
                                    paradigm == CameraUiParadigm.CLASSIC_VINTAGE -> colors.primary
                                    else -> colors.onPrimary
                                },
                                animationSpec = MemoriesssMotion.effectsFast(),
                                label = "dockIconTint_${tab.route}"
                            )
                            val itemShape = when {
                                !selected && pressed -> PressedMorphShape
                                !selected -> CircleShape
                                paradigm == CameraUiParadigm.EXPRESSIVE -> expressiveShapeForTab(tab)
                                paradigm == CameraUiParadigm.NEUMORPHIC_SOFT -> CircleShape
                                else -> RoundedCornerShape(16.dp)
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .graphicsLayer {
                                        scaleX = itemScale
                                        scaleY = itemScale
                                        rotationZ = if (selected && paradigm == CameraUiParadigm.EXPRESSIVE) spinPop else 0f
                                        translationY = if (selected) -1.5f * density.density else 0f
                                    }
                                    .let { mod ->
                                        if (paradigm == CameraUiParadigm.NEUMORPHIC_SOFT) {
                                            mod.neumorphicSurface(
                                                pressed = selected || pressed,
                                                corner = 24.dp,
                                                baseColor = if (selected) colors.primaryContainer else dockContainer,
                                                isDark = isDark
                                            )
                                        } else {
                                            mod.clip(itemShape).background(activeBg)
                                        }
                                    }
                                    .clip(itemShape)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = ripple(bounded = true, radius = 24.dp)
                                    ) {
                                        if (hapticsEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        onTabSelected(tab)
                                    }
                                    .testTag("nav_${tab.route}")
                            ) {
                                Icon(
                                    imageVector = tabIcon(tab, selected),
                                    contentDescription = tab.label,
                                    tint = if (paradigm == CameraUiParadigm.NEUMORPHIC_SOFT && selected) colors.onPrimaryContainer else iconTint,
                                    modifier = Modifier.size(if (selected) 22.dp else 20.dp)
                                )
                            }
                        }

                        // Hide Pill Bar Button (48.dp touch target)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (hapticsEnabled) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    onToggleHidden(true)
                                }
                                .testTag("nav_hide_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Hide floating navigation bar",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Detached Companion Morphing FAB
                val fabInteraction = remember { MutableInteractionSource() }
                val fabPressed by fabInteraction.collectIsPressedAsState()
                val fabScale by animateFloatAsState(
                    targetValue = if (fabPressed) 0.88f else 1f,
                    animationSpec = MemoriesssMotion.spatialBouncy(),
                    label = "companionFabScale"
                )
                val fabCorner by animateDpAsState(
                    targetValue = if (fabPressed) 16.dp else 24.dp,
                    animationSpec = MemoriesssMotion.SnappyDpSpring,
                    label = "companionFabCorner"
                )
                val fabShape = RoundedCornerShape(fabCorner)
                val fabBg by animateColorAsState(
                    targetValue = if (isCameraMode) colors.secondaryContainer else colors.primaryContainer,
                    animationSpec = MemoriesssMotion.effectsFast(),
                    label = "companionFabBg"
                )
                val fabInk by animateColorAsState(
                    targetValue = if (isCameraMode) colors.onSecondaryContainer else colors.onPrimaryContainer,
                    animationSpec = MemoriesssMotion.effectsFast(),
                    label = "companionFabInk"
                )

                Surface(
                    color = fabBg,
                    shape = fabShape,
                    tonalElevation = 0.dp,
                    shadowElevation = if (paradigm == CameraUiParadigm.NEUMORPHIC_SOFT) 0.dp else 6.dp,
                    border = barBorder,
                    modifier = Modifier
                        .size(62.dp)
                        .graphicsLayer {
                            scaleX = fabScale
                            scaleY = fabScale
                        }
                        .clip(fabShape)
                        .clickable(
                            interactionSource = fabInteraction,
                            indication = ripple(bounded = true, radius = 31.dp)
                        ) {
                            if (hapticsEnabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            }
                            onCompanionClick()
                        }
                        .testTag("nav_companion_fab")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedContent(
                            targetState = companionIcon,
                            transitionSpec = {
                                (fadeIn(MemoriesssMotion.effectsFast()) + scaleIn(
                                    initialScale = 0.78f,
                                    animationSpec = MemoriesssMotion.spatialFast()
                                )) togetherWith fadeOut(MemoriesssMotion.effectsFast())
                            },
                            label = "companionFabIcon"
                        ) { icon ->
                            Icon(
                                imageVector = icon,
                                contentDescription = companionDescription,
                                tint = fabInk,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }

        // Compact Draggable Restore Pill when Navigation Bar is Hidden
        AnimatedVisibility(
            visible = isHidden,
            enter = fadeIn(MemoriesssMotion.effectsFast()) + scaleIn(
                initialScale = 0.85f,
                animationSpec = MemoriesssMotion.spatialBouncy()
            ),
            exit = fadeOut(MemoriesssMotion.effectsFast()) + scaleOut(
                targetScale = 0.85f,
                animationSpec = MemoriesssMotion.effectsFast()
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset { IntOffset(dragX.value.roundToInt(), dragY.value.roundToInt()) }
                .onSizeChanged {
                    barWidthPx = it.width.toFloat()
                    barHeightPx = it.height.toFloat()
                }
        ) {
            Surface(
                onClick = {
                    if (hapticsEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    onToggleHidden(false)
                },
                shape = CircleShape,
                color = colors.primaryContainer,
                shadowElevation = 6.dp,
                border = BorderStroke(1.25.dp, dockBorderColor),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .then(dragGestureModifier)
                    .testTag("nav_show_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DragHandle,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = "Show navigation bar",
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = selectedTab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer
                    )
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.CAMERA -> if (selected) Icons.Filled.CameraAlt else Icons.Outlined.CameraAlt
    AppTab.MEMORIES -> if (selected) Icons.Filled.PhotoLibrary else Icons.Outlined.PhotoLibrary
    AppTab.STUDIO -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
    AppTab.PRESETS -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    AppTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}

/**
 * Material 3 Expressive Grouped Tonal Card — pairs generous outer corners with crisp inner corners.
 */
@Composable
fun ExpressiveGroupedCard(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = expressiveGroupShape(index, count),
        color = containerColor,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

/**
 * Official Material 3 Expressive Wavy Linear Progress Indicator.
 * Accepts a progress lambda so animated callers draw smoothly without triggering recomposition.
 */
@Composable
fun ExpressiveWavyProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    amplitudeDp: Dp = 4.dp,
    strokeWidthDp: Dp = 4.dp
) {
    ExpressiveWavyProgress(
        progressProvider = { progress },
        modifier = modifier,
        activeColor = activeColor,
        trackColor = trackColor,
        amplitudeDp = amplitudeDp,
        strokeWidthDp = strokeWidthDp
    )
}

@Composable
fun ExpressiveWavyProgress(
    progressProvider: () -> Float,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    amplitudeDp: Dp = 4.dp,
    strokeWidthDp: Dp = 4.dp
) {
    val infinite = rememberInfiniteTransition(label = "wavePhase")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveOffset"
    )
    val path = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(amplitudeDp * 2 + strokeWidthDp + 4.dp)
    ) {
        val clamped = progressProvider().coerceIn(0f, 1f)
        val midY = size.height / 2f
        val strokePx = strokeWidthDp.toPx()
        val ampPx = amplitudeDp.toPx() * (if (clamped in 0.01f..0.98f) 1f else 0.15f)
        val activeEndX = size.width * clamped

        if (activeEndX + strokePx * 1.8f < size.width) {
            drawLine(
                color = trackColor,
                start = androidx.compose.ui.geometry.Offset(activeEndX + strokePx * 1.8f, midY),
                end = androidx.compose.ui.geometry.Offset(size.width, midY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        if (activeEndX > 2f) {
            path.reset()
            val waveLen = 32.dp.toPx()
            val step = 5f
            var x = 0f
            while (x <= activeEndX) {
                val y = midY + sin((x / waveLen) * (2f * PI.toFloat()) - phase) * ampPx
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += step
            }
            drawPath(
                path = path,
                color = activeColor,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Tactile M3 Expressive press-morphing button (pill -> softly rounded square with spring bounce).
 */
@Composable
fun ExpressiveMorphButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    restCorner: Dp = 50.dp,
    pressedCorner: Dp = 14.dp,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) pressedCorner else restCorner,
        animationSpec = MemoriesssMotion.SnappyDpSpring,
        label = "morphBtnCorner"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = MemoriesssMotion.spatialFast(),
        label = "morphBtnScale"
    )
    val bg by animateColorAsState(
        targetValue = if (enabled) containerColor else colors.surfaceContainerHighest,
        animationSpec = MemoriesssMotion.effectsFast(),
        label = "morphBtnBg"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(corner))
            .background(bg)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = ripple()
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
            .padding(horizontal = 20.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides if (enabled) contentColor else colors.onSurfaceVariant
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                content()
            }
        }
    }
}

/**
 * True Material 3 Expressive Morphing Shape-Sequence Loading Indicator (https://m3.material.io/).
 * Smoothly morphs continuously across 5 polar geometric silhouettes (7-lobe cookie, 4-leaf clover,
 * soft pentagon, 8-point starburst, squircle) while rotating gracefully inside a tonal halo.
 */
@Composable
fun ExpressiveLoadingOrb(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    lobes: Int = 7
) {
    val infinite = rememberInfiniteTransition(label = "m3ExpressiveMorphLoader")
    val morphCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "morphCycle"
    )
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbRotate"
    )
    val morphPath = remember { Path() }

    fun shapeRadius(shapeIdx: Int, theta: Float, rBase: Float): Float = when (shapeIdx % 5) {
        0 -> rBase * (0.88f + 0.12f * cos(lobes * theta))                          // 7-lobe cookie
        1 -> rBase * (0.84f + 0.16f * cos(4f * theta + (PI / 4f).toFloat()))       // 4-leaf clover
        2 -> rBase * (0.91f + 0.09f * cos(5f * theta))                             // soft pentagon
        3 -> {                                                                     // 8-point starburst
            val w = cos(8f * theta)
            rBase * (0.85f + 0.15f * sign(w) * abs(w).pow(0.72f))
        }
        else -> rBase * (0.94f + 0.06f * cos(4f * theta))                          // squircle bloom
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation }
        ) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val maxR = min(cx, cy) * 0.96f

            drawCircle(
                color = containerColor,
                radius = maxR
            )

            val idxA = morphCycle.toInt() % 5
            val idxB = (idxA + 1) % 5
            val rawT = morphCycle - morphCycle.toInt()
            val t = rawT * rawT * (3f - 2f * rawT) // smoothstep easing

            morphPath.reset()
            val steps = 64
            val innerMaxR = maxR * 0.72f
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
                val rA = shapeRadius(idxA, theta, innerMaxR)
                val rB = shapeRadius(idxB, theta, innerMaxR)
                val r = rA + (rB - rA) * t
                val x = cx + r * cos(theta)
                val y = cy + r * sin(theta)
                if (i == 0) morphPath.moveTo(x, y) else morphPath.lineTo(x, y)
            }
            morphPath.close()
            drawPath(path = morphPath, color = accentColor)
        }
    }
}

/**
 * Material 3 Expressive Pull-to-Refresh indicator hosting the morphing 5-shape [ExpressiveLoadingOrb].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressivePullToRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier
) {
    val fraction = if (isRefreshing) 1f else state.distanceFraction.coerceIn(0f, 1.35f)
    if (fraction <= 0.02f && !isRefreshing) return

    val scale by animateFloatAsState(
        targetValue = if (isRefreshing) 1f else fraction.coerceIn(0.45f, 1.08f),
        animationSpec = MemoriesssMotion.spatialFast(),
        label = "pullRefreshScale"
    )
    val offsetY by animateDpAsState(
        targetValue = if (isRefreshing) 16.dp else (fraction.coerceAtMost(1.2f) * 52f - 28f).dp,
        animationSpec = MemoriesssMotion.SnappyDpSpring,
        label = "pullRefreshOffset"
    )

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 4.dp,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .offset(y = offsetY)
            .size(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (isRefreshing) 1f else (fraction * 1.4f).coerceIn(0f, 1f)
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            ExpressiveLoadingOrb(
                size = 40.dp,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                accentColor = MaterialTheme.colorScheme.primary
            )
            Image(
                painter = painterResource(R.drawable.ic_app_logo_circle),
                contentDescription = "Refreshing memories",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
            )
        }
    }
}

private val SplashBurstShape = ExpressiveBurstShape(points = 8, waveDepth = 0.12f)
private val SplashCloverShape = ExpressiveCloverShape(lobes = 4, waveDepth = 0.13f)
private val SplashHexShape = ExpressivePolygonShape(sides = 6, roundness = 0.12f)
private val SplashScallopShape = ExpressiveScallopShape(lobes = 10, waveDepth = 0.105f)
private val SplashSquircleShape = ExpressiveSquircleShape(power = 3.0f)

/**
 * Material 3 Expressive Launch Screen (V5.6) with morphing shape indicator,
 * cached expressive geometry, and wavy progress bar.
 */
@Composable
fun ExpressiveSplashScreen(
    progressProvider: () -> Float,
    statusLabel: String = "V8.9ULTRAELITE · 200 Filters & Studio"
) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 34.dp, y = (-20).dp)
                .size(190.dp)
                .graphicsLayer { rotationZ = 14f }
                .clip(SplashBurstShape)
                .background(colors.primaryContainer)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-30).dp, y = 26.dp)
                .size(215.dp)
                .graphicsLayer { rotationZ = -18f }
                .clip(SplashCloverShape)
                .background(colors.secondaryContainer)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 26.dp, y = (-120).dp)
                .size(54.dp)
                .graphicsLayer { rotationZ = 22f }
                .clip(SplashHexShape)
                .background(colors.tertiaryContainer)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .clip(SplashScallopShape)
                        .background(colors.primaryContainer)
                )
                ExpressiveLoadingOrb(
                    size = 114.dp,
                    containerColor = colors.primaryContainer,
                    accentColor = colors.secondaryContainer
                )
                Image(
                    painter = painterResource(R.drawable.ic_app_logo_circle),
                    contentDescription = "Memoriesss app icon",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                )
            }
            Spacer(Modifier.height(26.dp))
            Text(
                text = "Memoriesss",
                style = MaterialTheme.typography.displayMedium,
                color = colors.onBackground
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = CircleShape,
                color = colors.secondaryContainer
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            ExpressiveWavyProgress(
                progressProvider = progressProvider,
                activeColor = colors.primary,
                trackColor = colors.surfaceContainerHighest,
                modifier = Modifier.width(210.dp)
            )
        }
    }
}

private val HeaderAccentShape = ExpressiveCloverShape(lobes = 4, waveDepth = 0.14f)

/**
 * Material 3 Expressive section label with geometric clover accent and optional tonal badge.
 */
@Composable
fun ExpressiveSectionHeader(
    title: String,
    badgeText: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(HeaderAccentShape)
                    .background(colors.primary)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!badgeText.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = colors.secondaryContainer
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSecondaryContainer,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Official Material 3 Expressive shape-morphing chip:
 * Pill (50.dp corners) at rest -> Soft Squircle (14.dp corners) when selected, with bouncy spring pop
 * and guaranteed 48.dp interactive touch target.
 */
@Composable
fun ExpressiveMorphChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurface,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val corner by animateDpAsState(
        targetValue = when {
            pressed -> 12.dp
            selected -> 14.dp
            else -> 50.dp
        },
        animationSpec = MemoriesssMotion.SnappyDpSpring,
        label = "morphChipCorner"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = MemoriesssMotion.spatialFast(),
        label = "morphChipScale"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) selectedContainerColor else unselectedContainerColor,
        animationSpec = MemoriesssMotion.effectsFast(),
        label = "morphChipBg"
    )
    val ink by animateColorAsState(
        targetValue = if (selected) selectedContentColor else unselectedContentColor,
        animationSpec = MemoriesssMotion.effectsFast(),
        label = "morphChipInk"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.outlineVariant,
        animationSpec = MemoriesssMotion.effectsFast(),
        label = "morphChipBorder"
    )

    Surface(
        shape = RoundedCornerShape(corner),
        color = bg,
        tonalElevation = 0.dp,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(corner))
            .clickable(
                interactionSource = interaction,
                indication = ripple()
            ) {
                if (hapticsEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                onClick()
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            if (leadingContent != null) {
                CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides ink) {
                    leadingContent()
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = ink,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

