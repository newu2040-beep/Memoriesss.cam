package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppTab
import com.example.ui.theme.CameraUiParadigm
import com.example.ui.theme.MemoriesssMotion
import com.example.ui.theme.MemoriesssThemeSpec
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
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
 * Adaptive navigation dock that morphs both visually AND structurally based on the active
 * [CameraUiParadigm]:
 *  - EXPRESSIVE: Floating pill toolbar + detached morphing companion FAB.
 *  - PRO_SYSTEM: Full-width machined optical rail with sharp 4.dp boxes & mono uppercase labels.
 *  - CLASSIC_VINTAGE: Brass-bordered rangefinder control strip with cognac active indicator dot.
 *  - NEUMORPHIC_SOFT: Borderless pillowed clay dock with dual soft light/dark shadows & inset tabs.
 *  - RETRO_PIXEL: Chunky 90s camcorder deck bar with hard zero-blur offset shadows & press drop.
 */
@Composable
fun ExpressiveFloatingNavBar(
    selectedTab: AppTab,
    isCameraMode: Boolean,
    hapticsEnabled: Boolean = true,
    companionIcon: ImageVector = Icons.Filled.CameraAlt,
    companionDescription: String = "Quick action",
    onCompanionClick: () -> Unit = {},
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val styleSpec = MemoriesssThemeSpec
    val paradigm = styleSpec.uiParadigm
    val isDark = styleSpec.themeId.isDarkSwatch || colors.background.red < 0.25f

    if (paradigm != CameraUiParadigm.EXPRESSIVE) {
        ParadigmAdaptedNavBar(
            paradigm = paradigm,
            selectedTab = selectedTab,
            isDark = isDark,
            hapticsEnabled = hapticsEnabled,
            onTabSelected = onTabSelected,
            modifier = modifier
        )
        return
    }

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
        targetValue = if (isCameraMode) colors.surfaceContainerHighest.copy(alpha = 0.96f) else colors.surfaceContainerHigh,
        animationSpec = MemoriesssMotion.effectsFast(),
        label = "dockBg"
    )
    val dockBorder by animateColorAsState(
        targetValue = colors.outlineVariant.copy(alpha = if (isCameraMode) 0.55f else 0.95f),
        animationSpec = MemoriesssMotion.effectsFast(),
        label = "dockBorder"
    )
    val dockCorner by animateDpAsState(
        targetValue = when (selectedTab) {
            AppTab.CAMERA -> 36.dp
            AppTab.MEMORIES -> 28.dp
            AppTab.STUDIO -> 24.dp
            AppTab.PRESETS -> 20.dp
            AppTab.SETTINGS -> 30.dp
        },
        animationSpec = MemoriesssMotion.SnappyDpSpring,
        label = "dockMorphCorner"
    )

    // Fixed-height Box so transient destination label NEVER shifts dock bounds or eats clicks
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = showDestinationPill,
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
                .padding(bottom = 76.dp)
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

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Detached Floating Toolbar Capsule (native HWUI rounded-rect shadow)
            Surface(
                color = dockContainer,
                shape = RoundedCornerShape(dockCorner),
                tonalElevation = 0.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(1.25.dp, dockBorder),
                modifier = Modifier.height(64.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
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
                            targetValue = if (selected) colors.primary else Color.Transparent,
                            animationSpec = MemoriesssMotion.effectsFast(),
                            label = "dockItemBg_${tab.route}"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                            animationSpec = MemoriesssMotion.effectsFast(),
                            label = "dockIconTint_${tab.route}"
                        )
                        val shape = when {
                            selected -> expressiveShapeForTab(tab)
                            pressed -> PressedMorphShape
                            else -> CircleShape
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .graphicsLayer {
                                    scaleX = itemScale
                                    scaleY = itemScale
                                    rotationZ = if (selected) spinPop else 0f
                                    translationY = if (selected) -1.5f * density else 0f
                                }
                                .clip(shape)
                                .background(activeBg)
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
                                tint = iconTint,
                                modifier = Modifier.size(if (selected) 23.dp else 21.dp)
                            )
                        }
                    }
                }
            }

            // Detached Companion Vibrant Morphing FAB (0dp shadowElevation on concave shape = HWUI fast!)
            val fabInteraction = remember { MutableInteractionSource() }
            val fabPressed by fabInteraction.collectIsPressedAsState()
            val fabScale by animateFloatAsState(
                targetValue = if (fabPressed) 0.88f else 1f,
                animationSpec = MemoriesssMotion.spatialBouncy(),
                label = "companionFabScale"
            )
            val fabShape = when {
                fabPressed -> RoundedCornerShape(16.dp)
                selectedTab == AppTab.CAMERA -> NavMemoriesShape
                selectedTab == AppTab.MEMORIES -> NavCameraShape
                selectedTab == AppTab.STUDIO -> NavPresetsShape
                selectedTab == AppTab.PRESETS -> NavStudioShape
                else -> CircleShape
            }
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
                shadowElevation = 0.dp,
                border = BorderStroke(1.5.dp, colors.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .size(58.dp)
                    .graphicsLayer {
                        scaleX = fabScale
                        scaleY = fabScale
                    }
                    .clip(fabShape)
                    .clickable(
                        interactionSource = fabInteraction,
                        indication = ripple(bounded = true, radius = 29.dp)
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
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.CAMERA -> if (selected) Icons.Filled.CameraAlt else Icons.Outlined.CameraAlt
    AppTab.MEMORIES -> if (selected) Icons.Filled.PhotoLibrary else Icons.Outlined.PhotoLibrary
    AppTab.STUDIO -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
    AppTab.PRESETS -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    AppTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}

@Composable
private fun ParadigmAdaptedNavBar(
    paradigm: CameraUiParadigm,
    selectedTab: AppTab,
    isDark: Boolean,
    hapticsEnabled: Boolean,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val styleSpec = MemoriesssThemeSpec

    when (paradigm) {
        CameraUiParadigm.PRO_SYSTEM -> {
            Surface(
                color = colors.surfaceContainerLowest,
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (selected) colors.primary.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable(interactionSource = interaction, indication = ripple()) {
                                    if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onTabSelected(tab)
                                }
                                .testTag("nav_${tab.route}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(if (selected) 22.dp else 0.dp)
                                        .height(2.dp)
                                        .background(colors.primary)
                                )
                                Icon(
                                    imageVector = tabIcon(tab, selected),
                                    contentDescription = tab.label,
                                    tint = if (selected) colors.primary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = tab.label.uppercase(),
                                    fontFamily = styleSpec.labelFont,
                                    fontSize = 9.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        CameraUiParadigm.CLASSIC_VINTAGE -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.5.dp, colors.tertiary.copy(alpha = 0.85f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) colors.secondaryContainer else Color.Transparent)
                                    .clickable {
                                        if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onTabSelected(tab)
                                    }
                                    .testTag("nav_${tab.route}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                        tint = if (selected) colors.primary else colors.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        if (selected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.primary)
                                            )
                                        }
                                        Text(
                                            text = tab.label,
                                            fontFamily = styleSpec.displayFont,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        CameraUiParadigm.NEUMORPHIC_SOFT -> {
            val base = colors.surface
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .neumorphicSurface(pressed = false, corner = 28.dp, baseColor = base, isDark = isDark)
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .neumorphicSurface(
                                    pressed = selected || pressed,
                                    corner = 18.dp,
                                    baseColor = base,
                                    isDark = isDark
                                )
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(interactionSource = interaction, indication = null) {
                                    if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onTabSelected(tab)
                                }
                                .testTag("nav_${tab.route}")
                        ) {
                            Icon(
                                imageVector = tabIcon(tab, selected),
                                contentDescription = tab.label,
                                tint = if (selected) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier.size(if (selected) 23.dp else 20.dp)
                            )
                        }
                    }
                }
            }
        }

        CameraUiParadigm.RETRO_PIXEL -> {
            val shadow = if (isDark) Color.Black else colors.onBackground
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .retroOffsetShadow(pressed = false, corner = 3.dp, shadowColor = shadow, offsetDp = 4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.surface)
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        val pushPx = if (pressed) 2.dp else 0.dp
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .padding(horizontal = 2.dp)
                                .offset(x = pushPx, y = pushPx)
                                .retroOffsetShadow(
                                    pressed = pressed || !selected,
                                    corner = 2.dp,
                                    shadowColor = shadow,
                                    offsetDp = 2.dp
                                )
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (selected) colors.primary else colors.surfaceContainerHigh)
                                .clickable(interactionSource = interaction, indication = null) {
                                    if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onTabSelected(tab)
                                }
                                .testTag("nav_${tab.route}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Icon(
                                    imageVector = tabIcon(tab, selected),
                                    contentDescription = tab.label,
                                    tint = if (selected) colors.onPrimary else colors.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tab.label.take(4).uppercase(),
                                    fontFamily = styleSpec.labelFont,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) colors.onPrimary else colors.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        CameraUiParadigm.EXPRESSIVE -> Unit
    }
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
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
        targetValue = if (enabled) containerColor else containerColor.copy(alpha = 0.42f),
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
            androidx.compose.material3.LocalContentColor provides contentColor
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
 * M3 Expressive rotating & breathing scalloped cookie loading indicator (only active while visible).
 */
@Composable
fun ExpressiveLoadingOrb(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    lobes: Int = 10
) {
    val infinite = rememberInfiniteTransition(label = "loadingOrb")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbRotate"
    )
    val breathe by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbBreathe"
    )
    val orbShape = remember(lobes) { ExpressiveScallopShape(lobes = lobes, waveDepth = 0.11f) }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                rotationZ = rotation
                scaleX = breathe
                scaleY = breathe
            }
            .clip(orbShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.42f)
                .clip(CircleShape)
                .background(accentColor)
        )
    }
}

private val SplashBurstShape = ExpressiveBurstShape(points = 8, waveDepth = 0.12f)
private val SplashCloverShape = ExpressiveCloverShape(lobes = 4, waveDepth = 0.13f)
private val SplashHexShape = ExpressivePolygonShape(sides = 6, roundness = 0.12f)
private val SplashScallopShape = ExpressiveScallopShape(lobes = 10, waveDepth = 0.105f)
private val SplashSquircleShape = ExpressiveSquircleShape(power = 3.0f)

/**
 * Fast, lightweight Material 3 Expressive Skylight launch screen with cached geometric shapes
 * and draw-phase progress bar (zero per-frame recompositions).
 */
@Composable
fun ExpressiveSplashScreen(
    progressProvider: () -> Float,
    statusLabel: String = "V4.1 OPENEYES · Photo & Cinema Studio"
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
                .background(colors.primaryContainer.copy(alpha = 0.85f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-30).dp, y = 26.dp)
                .size(215.dp)
                .graphicsLayer { rotationZ = -18f }
                .clip(SplashCloverShape)
                .background(colors.secondaryContainer.copy(alpha = 0.80f))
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
                        .size(130.dp)
                        .clip(SplashScallopShape)
                        .background(colors.primaryContainer)
                )
                Surface(
                    shape = SplashSquircleShape,
                    color = colors.primary,
                    tonalElevation = 0.dp,
                    modifier = Modifier.size(76.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Memoriesss logo",
                            tint = colors.onPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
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

