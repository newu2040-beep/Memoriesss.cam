package com.example.ui.camera

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StayCurrentLandscape
import androidx.compose.material.icons.outlined.StayCurrentPortrait
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.data.model.AspectRatioOption
import com.example.data.model.CameraCaptureMode
import com.example.data.model.FlashModeOption
import com.example.data.model.GridMode
import com.example.data.model.ShootOrientation
import com.example.data.model.TimerOption
import com.example.data.model.aspectRatioDisplayLabel
import com.example.data.model.resolveAspectRatio
import com.example.processing.FilmFilters
import com.example.ui.components.ExpressiveMorphChip
import com.example.ui.components.ExpressiveSquircleShape
import com.example.ui.components.neumorphicSurface
import com.example.ui.components.retroOffsetShadow
import com.example.ui.theme.CameraUiParadigm
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MemoriesssMotion
import com.example.ui.theme.MemoriesssThemeSpec
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private val expressiveQuickFilterIds = listOf(
    "original",
    "portra",
    "fujicolor_200",
    "fuji_classic_chrome",
    "y2k_ccd_flash",
    "polaroid_classic",
    "ilford_hp5"
)

private val expressivePrimaryModes = listOf(
    CameraCaptureMode.INSTANT to "Photo",
    CameraCaptureMode.PRO to "Pro",
    CameraCaptureMode.VIDEO to "Cinema",
    CameraCaptureMode.BOOTH to "Booth",
    CameraCaptureMode.PANORAMA to "Pano"
)

private val ThumbnailSquircleShape = ExpressiveSquircleShape(power = 3.0f)

private fun liveFpsValue(ctrl: CameraShellController): Float {
    return if (ctrl.recordingFps > 0.5f) ctrl.recordingFps else ctrl.livePreviewFps
}

private fun fpsStatusColor(actualFps: Float, targetFps: Int, fallback: Color): Color {
    if (actualFps <= 0.5f) return fallback
    return when {
        actualFps >= targetFps * 0.85f -> Color(0xFF22A94F)
        actualFps >= targetFps * 0.55f -> Color(0xFFD99000)
        else -> Color(0xFFD93025)
    }
}

/**
 * Unified Material 3 Expressive Camera UI (V8.9ULTRAELITE).
 * - Adapts seamlessly between Portrait vertical layout and Landscape side-by-side layout.
 * - Uses crisp, fully opaque M3 tonal surfaces with rounded geometry across all 26 themes.
 * - Displays real-time measured Video FPS in Cinema specs pill and viewfinder badge.
 */
@Composable
fun ExpressiveCameraUi(
    ctrl: CameraShellController,
    bottomBarPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val isVideoMode = ctrl.captureMode == CameraCaptureMode.VIDEO
    val activeRatio = if (isVideoMode) ctrl.videoConfig.aspectRatio else ctrl.aspectRatio

    val inf = rememberInfiniteTransition(label = "expressiveShutterHalo")
    val continuousHaloDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "haloSpin"
    )
    val haloRotation = if (ctrl.isRecordingVideo || ctrl.isCapturing || ctrl.isBursting) {
        continuousHaloDeg
    } else {
        continuousHaloDeg * 0.25f
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(
                WindowInsets.statusBars
                    .union(WindowInsets.displayCutout.only(WindowInsetsSides.End))
                    .union(WindowInsets.navigationBars.only(WindowInsetsSides.End))
            )
            .padding(bottom = bottomBarPadding.calculateBottomPadding())
    ) {
        val isLandscape = maxWidth > maxHeight + 24.dp || maxHeight < 500.dp

        if (isLandscape) {
            val rightPanelWidth = (maxWidth * 0.44f).coerceIn(272.dp, 344.dp)
            val compactDeck = rightPanelWidth < 312.dp
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .padding(start = 8.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left stage: Spacious full-height live viewfinder + sleek inline zoom bar
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CameraViewfinderStageBox(
                        ctrl = ctrl,
                        activeRatio = activeRatio,
                        isVideoMode = isVideoMode,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    CameraZoomSliderBar(
                        ctrl = ctrl,
                        view = view,
                        compact = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Right control column: Top tools, optional Cinema/Challenge pill, and shutter deck
                Column(
                    modifier = Modifier
                        .width(rightPanelWidth)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CameraOrientationPill(ctrl = ctrl, view = view, compact = true)
                        CameraQuickControlsCapsule(
                            ctrl = ctrl,
                            view = view,
                            activeRatio = activeRatio,
                            compact = true
                        )
                    }

                    AnimatedVisibility(
                        visible = ctrl.challengeActive || isVideoMode,
                        enter = fadeIn(MemoriesssMotion.effectsFast()) + expandVertically(MemoriesssMotion.spatialFast()),
                        exit = fadeOut(MemoriesssMotion.effectsFast()) + shrinkVertically(MemoriesssMotion.spatialFast())
                    ) {
                        CameraStatusBannerRow(
                            ctrl = ctrl,
                            isVideoMode = isVideoMode,
                            compact = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        CameraControlDeck(
                            ctrl = ctrl,
                            view = view,
                            isVideoMode = isVideoMode,
                            haloRotation = haloRotation,
                            compact = compactDeck,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. M3 EXPRESSIVE TOP UTILITY BAR (Fully Opaque Tonal Surfaces)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CameraOrientationPill(ctrl = ctrl, view = view, compact = false)
                    CameraQuickControlsCapsule(
                        ctrl = ctrl,
                        view = view,
                        activeRatio = activeRatio,
                        compact = false
                    )
                }

                // Optional Challenge or Cinema Specs banner row (below top bar, never overlapping viewfinder)
                AnimatedVisibility(
                    visible = ctrl.challengeActive || isVideoMode,
                    enter = fadeIn(MemoriesssMotion.effectsFast()) + expandVertically(MemoriesssMotion.spatialFast()),
                    exit = fadeOut(MemoriesssMotion.effectsFast()) + shrinkVertically(MemoriesssMotion.spatialFast())
                ) {
                    CameraStatusBannerRow(
                        ctrl = ctrl,
                        isVideoMode = isVideoMode,
                        compact = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    )
                }

                // 2. CLEAN M3 EXPRESSIVE LIVE VIEWFINDER STAGE (Zero Zoom Overlay)
                CameraViewfinderStageBox(
                    ctrl = ctrl,
                    activeRatio = activeRatio,
                    isVideoMode = isVideoMode,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                )

                // 3. INLINE ZOOM SLIDER (Clean bar below viewfinder — zero floating overlay)
                CameraZoomSliderBar(
                    ctrl = ctrl,
                    view = view,
                    compact = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                )

                // 4. M3 EXPRESSIVE BOTTOM CONTROL DECK
                CameraControlDeck(
                    ctrl = ctrl,
                    view = view,
                    isVideoMode = isVideoMode,
                    haloRotation = haloRotation,
                    compact = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun CameraOrientationPill(
    ctrl: CameraShellController,
    view: android.view.View,
    compact: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val orientIcon = when (ctrl.shootOrientation) {
        ShootOrientation.VERTICAL -> Icons.Outlined.StayCurrentPortrait
        ShootOrientation.HORIZONTAL -> Icons.Outlined.StayCurrentLandscape
        ShootOrientation.AUTO -> Icons.Outlined.ScreenRotation
    }
    Surface(
        onClick = {
            if (ctrl.prefs.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            ctrl.onCycleShootOrientation()
        },
        shape = CircleShape,
        color = if (ctrl.shootOrientation == ShootOrientation.AUTO) colors.surfaceContainerHigh else colors.primaryContainer,
        border = BorderStroke(
            1.dp,
            if (ctrl.shootOrientation == ShootOrientation.AUTO) colors.outlineVariant else colors.primary
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("camera_orientation_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
            modifier = Modifier.padding(horizontal = if (compact) 9.dp else 11.dp, vertical = if (compact) 6.dp else 7.dp)
        ) {
            Icon(
                imageVector = orientIcon,
                contentDescription = "Shooting orientation: ${ctrl.shootOrientation.label}",
                tint = if (ctrl.shootOrientation == ShootOrientation.AUTO) colors.onSurface else colors.onPrimaryContainer,
                modifier = Modifier.size(if (compact) 15.dp else 16.dp)
            )
            Text(
                text = ctrl.shootOrientation.shortLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = if (compact) 9.5.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (ctrl.shootOrientation == ShootOrientation.AUTO) colors.onSurface else colors.onPrimaryContainer,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CameraQuickControlsCapsule(
    ctrl: CameraShellController,
    view: android.view.View,
    activeRatio: AspectRatioOption,
    compact: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val iconSize = if (compact) 18.dp else 20.dp
    Surface(
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 2.dp),
            modifier = Modifier.padding(horizontal = 2.dp)
        ) {
            IconButton(
                onClick = {
                    if (ctrl.prefs.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    ctrl.onCycleFlash()
                },
                enabled = ctrl.caps.hasFlash && !ctrl.useFrontCamera,
                modifier = Modifier.testTag("camera_flash_button")
            ) {
                val flashIcon = when (ctrl.flashMode) {
                    FlashModeOption.ON -> Icons.Outlined.FlashOn
                    FlashModeOption.AUTO -> Icons.Outlined.FlashAuto
                    FlashModeOption.OFF -> Icons.Outlined.FlashOff
                }
                val flashTint = when {
                    !ctrl.caps.hasFlash || ctrl.useFrontCamera -> colors.outline
                    ctrl.flashMode == FlashModeOption.OFF -> colors.onSurfaceVariant
                    else -> colors.primary
                }
                Icon(
                    imageVector = flashIcon,
                    contentDescription = "Flash ${ctrl.flashMode.label}",
                    tint = flashTint,
                    modifier = Modifier.size(iconSize)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable {
                        if (ctrl.prefs.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        ctrl.onCycleAspectRatio()
                    }
                    .padding(horizontal = if (compact) 4.dp else 8.dp, vertical = 6.dp)
                    .testTag("camera_ratio_button")
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.secondaryContainer
                ) {
                    Text(
                        text = aspectRatioDisplayLabel(activeRatio, ctrl.prefs.customAspectW, ctrl.prefs.customAspectH),
                        color = colors.onSecondaryContainer,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = if (compact) 9.5.sp else 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 3.dp)
                    )
                }
            }

            IconButton(
                onClick = {
                    if (ctrl.prefs.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    ctrl.onCycleTimer()
                },
                modifier = Modifier.testTag("camera_timer_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = "Timer ${ctrl.timerOption.label}",
                        tint = if (ctrl.timerOption == TimerOption.OFF) colors.onSurfaceVariant else colors.primary,
                        modifier = Modifier.size(iconSize)
                    )
                    if (ctrl.timerOption != TimerOption.OFF) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primary,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        ) {
                            Text(
                                text = "${ctrl.timerOption.seconds}",
                                color = colors.onPrimary,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 3.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = {
                    if (ctrl.prefs.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    ctrl.onCycleGrid()
                },
                modifier = Modifier.testTag("camera_grid_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.GridOn,
                    contentDescription = "Composition grid",
                    tint = if (ctrl.gridMode == GridMode.NONE) colors.onSurfaceVariant else colors.primary,
                    modifier = Modifier.size(iconSize)
                )
            }

            IconButton(
                onClick = ctrl.onOpenSettingsSheet,
                modifier = Modifier.testTag("camera_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Camera settings",
                    tint = colors.onSurface,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

@Composable
private fun CameraStatusBannerRow(
    ctrl: CameraShellController,
    isVideoMode: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val actualFps = liveFpsValue(ctrl)
    val targetFps = ctrl.videoConfig.fps
    val fpsTint = fpsStatusColor(actualFps, targetFps, colors.onTertiaryContainer)

    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isVideoMode) {
            Surface(
                onClick = ctrl.onOpenVideoSpecsSheet,
                shape = CircleShape,
                color = colors.tertiaryContainer,
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("camera_video_specs_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = if (compact) 10.dp else 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Outlined.Videocam,
                        contentDescription = null,
                        tint = colors.onTertiaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${ctrl.videoConfig.resolution.label} · ${targetFps}fps · ${ctrl.videoConfig.stabilizationMode.shortLabel} · ${ctrl.videoConfig.codec.shortLabel}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = if (compact) 9.5.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onTertiaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (actualFps > 0.5f) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceContainerLowest
                        ) {
                            Text(
                                text = String.format(Locale.US, "LIVE %.0f", actualFps),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = fpsTint,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        if (ctrl.challengeActive) {
            Surface(
                shape = CircleShape,
                color = colors.secondaryContainer,
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    Text(
                        text = "Challenge: ${ctrl.challengeTitle}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = ctrl.onCancelChallenge,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Cancel challenge",
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraViewfinderStageBox(
    ctrl: CameraShellController,
    activeRatio: AspectRatioOption,
    isVideoMode: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val styleSpec = MemoriesssThemeSpec
    val actualFps = liveFpsValue(ctrl)
    val targetFps = ctrl.videoConfig.fps

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val rawTargetRatio = resolveAspectRatio(activeRatio, ctrl.prefs.customAspectW, ctrl.prefs.customAspectH)
            .coerceIn(0.42f, 2.45f)
        val targetRatio = when {
            ctrl.effectiveIsPortrait && rawTargetRatio > 1.02f -> (1f / rawTargetRatio).coerceIn(0.42f, 2.45f)
            !ctrl.effectiveIsPortrait && rawTargetRatio < 0.98f -> (1f / rawTargetRatio).coerceIn(0.42f, 2.45f)
            else -> rawTargetRatio
        }
        val availRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else targetRatio
        val fitW = if (availRatio > targetRatio) maxHeight * targetRatio else maxWidth
        val fitH = if (availRatio > targetRatio) maxHeight else maxWidth / targetRatio
        val frameRadius = styleSpec.cardCorner.coerceIn(18.dp, 28.dp)
        val frameBorderColor = when (styleSpec.uiParadigm) {
            CameraUiParadigm.CLASSIC_VINTAGE -> colors.tertiary
            CameraUiParadigm.RETRO_PIXEL -> colors.outline
            else -> colors.outlineVariant
        }

        LiveViewfinderStage(
            ctrl = ctrl,
            cornerRadius = frameRadius,
            modifier = Modifier
                .size(fitW.coerceAtLeast(120.dp), fitH.coerceAtLeast(120.dp))
                .border(styleSpec.cardBorderWidth.coerceAtLeast(1.2.dp), frameBorderColor, RoundedCornerShape(frameRadius)),
            topLeftSlot = {
                Surface(
                    onClick = ctrl.onOpenModeSheet,
                    shape = CircleShape,
                    color = colors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (ctrl.isRecordingVideo) colors.error else colors.primary)
                        )
                        val badgeLabel = if (isVideoMode && actualFps > 0.5f) {
                            String.format(Locale.US, "%s · %.0f/%dfps", ctrl.captureMode.badge, actualFps, targetFps)
                        } else {
                            "${ctrl.captureMode.badge} · ${ctrl.caps.lensSpecLabel}"
                        }
                        Text(
                            text = badgeLabel,
                            color = if (isVideoMode && actualFps > 0.5f) {
                                fpsStatusColor(actualFps, targetFps, colors.onSurface)
                            } else {
                                colors.onSurface
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            topRightSlot = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ctrl.adjustmentsLocked) {
                        Surface(
                            shape = CircleShape,
                            color = colors.tertiaryContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Lock,
                                    contentDescription = "Grade locked",
                                    tint = colors.onTertiaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "LOCKED",
                                    color = colors.onTertiaryContainer,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceContainerHigh,
                        border = BorderStroke(1.dp, colors.outlineVariant)
                    ) {
                        ViewfinderBatteryBars(
                            percent = ctrl.batteryPercent,
                            tint = colors.onSurface,
                            isCharging = ctrl.batteryIsCharging,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun CameraZoomSliderBar(
    ctrl: CameraShellController,
    view: android.view.View,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val maxZoom = ctrl.caps.maxZoom.coerceAtLeast(4f)
    val minZoom = ctrl.caps.minZoom.coerceAtMost(maxZoom - 0.1f)
    AnimatedVisibility(
        visible = ctrl.prefs.showZoomOverlay && maxZoom > minZoom,
        enter = fadeIn(MemoriesssMotion.effectsFast()) + expandVertically(MemoriesssMotion.spatialFast()),
        exit = fadeOut(MemoriesssMotion.effectsFast()) + shrinkVertically(MemoriesssMotion.spatialFast())
    ) {
        Surface(
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = modifier.testTag("camera_zoom_slider_row")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = if (compact) 0.dp else 2.dp)
            ) {
                Surface(
                    onClick = {
                        if (ctrl.prefs.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        ctrl.onZoomChange(1f.coerceIn(minZoom, maxZoom))
                    },
                    shape = CircleShape,
                    color = colors.secondaryContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("camera_zoom_reset_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ZoomIn,
                            contentDescription = "Reset zoom to 1x",
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f×", ctrl.zoomRatio),
                            color = colors.onSecondaryContainer,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Slider(
                    value = ctrl.zoomRatio.coerceIn(minZoom, maxZoom),
                    onValueChange = ctrl.onZoomChange,
                    valueRange = minZoom..maxZoom,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primary,
                        activeTrackColor = colors.primary,
                        inactiveTrackColor = colors.surfaceContainerHighest
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(if (compact) 36.dp else 44.dp)
                        .testTag("camera_zoom_slider")
                )

                Text(
                    text = "${maxZoom.roundToInt()}×",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CameraControlDeck(
    ctrl: CameraShellController,
    view: android.view.View,
    isVideoMode: Boolean,
    haloRotation: Float,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val styleSpec = MemoriesssThemeSpec
    val deckCorner = styleSpec.cardCorner.coerceIn(22.dp, 30.dp)
    val isDarkDeck = styleSpec.themeId.isDarkSwatch || colors.background.red < 0.25f
    val deckColor = when (styleSpec.uiParadigm) {
        CameraUiParadigm.NEUMORPHIC_SOFT -> colors.surface
        else -> colors.surfaceContainerLow
    }
    val deckBorder = when (styleSpec.uiParadigm) {
        CameraUiParadigm.CLASSIC_VINTAGE -> BorderStroke(1.4.dp, colors.tertiary)
        CameraUiParadigm.RETRO_PIXEL -> BorderStroke(1.6.dp, colors.outline)
        CameraUiParadigm.NEUMORPHIC_SOFT -> null
        else -> BorderStroke(1.dp, colors.outlineVariant)
    }

    Surface(
        color = deckColor,
        shape = RoundedCornerShape(deckCorner),
        border = deckBorder,
        modifier = modifier.let { mod ->
            when (styleSpec.uiParadigm) {
                CameraUiParadigm.NEUMORPHIC_SOFT -> mod.neumorphicSurface(
                    pressed = false,
                    corner = deckCorner,
                    baseColor = deckColor,
                    isDark = isDarkDeck
                )
                CameraUiParadigm.RETRO_PIXEL -> mod.retroOffsetShadow(
                    pressed = false,
                    corner = deckCorner,
                    shadowColor = if (isDarkDeck) Color.Black else colors.onBackground,
                    offsetDp = 3.dp
                )
                else -> mod
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (compact) 8.dp else 12.dp, bottom = if (compact) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
        ) {
            // Quick Film Presets Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = if (compact) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
            ) {
                item(key = "all_films") {
                    ExpressiveMorphChip(
                        selected = false,
                        onClick = ctrl.onOpenFilmStylesSheet,
                        label = "Films (${FilmFilters.all.size})",
                        hapticsEnabled = ctrl.prefs.hapticsEnabled,
                        unselectedContainerColor = colors.secondaryContainer,
                        unselectedContentColor = colors.onSecondaryContainer,
                        leadingContent = {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("camera_films_button")
                    )
                }

                items(expressiveQuickFilterIds, key = { it }) { filterId ->
                    val spec = remember(filterId) { FilmFilters.byId(filterId) }
                    val selected = ctrl.activeLutEntry == null && ctrl.activeFilterId == filterId
                    ExpressiveMorphChip(
                        selected = selected,
                        onClick = { ctrl.onSelectFilter(filterId) },
                        label = spec.name,
                        hapticsEnabled = ctrl.prefs.hapticsEnabled,
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(spec.previewColor)
                                    .border(1.dp, colors.outline, CircleShape)
                            )
                        },
                        modifier = Modifier.testTag("quick_filter_$filterId")
                    )
                }
            }

            // Capture Mode Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = if (compact) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(expressivePrimaryModes, key = { it.first.name }) { (mode, label) ->
                    ExpressiveMorphChip(
                        selected = ctrl.captureMode == mode,
                        onClick = { ctrl.onSelectCaptureMode(mode) },
                        label = label,
                        hapticsEnabled = ctrl.prefs.hapticsEnabled,
                        selectedContainerColor = if (mode == CameraCaptureMode.VIDEO) colors.tertiaryContainer else colors.primaryContainer,
                        selectedContentColor = if (mode == CameraCaptureMode.VIDEO) colors.onTertiaryContainer else colors.onPrimaryContainer,
                        modifier = Modifier.testTag("mode_chip_${mode.name.lowercase()}")
                    )
                }
                item(key = "more_modes") {
                    ExpressiveMorphChip(
                        selected = ctrl.captureMode !in expressivePrimaryModes.map { it.first },
                        onClick = ctrl.onOpenModeSheet,
                        label = "More",
                        hapticsEnabled = ctrl.prefs.hapticsEnabled,
                        leadingContent = {
                            Icon(Icons.Outlined.MoreHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("camera_mode_button")
                    )
                }
            }

            // Main Shutter Deck: Recent Memory | Flip | Expressive Scalloped Shutter | Manual/Grade | Import
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compact) 8.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val latest = ctrl.latestMemory
                val thumbExists = remember(latest?.editedPath) {
                    latest != null && File(latest.editedPath).exists()
                }
                Surface(
                    onClick = ctrl.onOpenLatestMemory,
                    shape = ThumbnailSquircleShape,
                    color = colors.surfaceContainerHigh,
                    border = BorderStroke(1.5.dp, colors.outlineVariant),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(if (compact) 48.dp else 48.dp)
                        .testTag("camera_recent_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (thumbExists && latest != null) {
                            val req = remember(latest.editedPath) {
                                ImageRequest.Builder(context)
                                    .data(File(latest.editedPath))
                                    .size(140)
                                    .crossfade(false)
                                    .build()
                            }
                            Image(
                                painter = rememberAsyncImagePainter(req),
                                contentDescription = "Latest memory",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                Icons.Outlined.PhotoLibrary,
                                contentDescription = "Memories",
                                tint = colors.onSurface,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = {
                        if (ctrl.prefs.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        ctrl.onSwitchCamera()
                    },
                    enabled = ctrl.caps.canSwitchCamera,
                    shape = CircleShape,
                    color = if (ctrl.caps.canSwitchCamera) colors.surfaceContainerHigh else colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .testTag("camera_flip_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Cameraswitch,
                            contentDescription = "Switch camera",
                            tint = if (ctrl.caps.canSwitchCamera) colors.onSurface else colors.outline,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                val canBurst = !isVideoMode &&
                    ctrl.captureMode != CameraCaptureMode.BOOTH &&
                    ctrl.captureMode != CameraCaptureMode.PANORAMA

                ParadigmShutterButton(
                    isVideoMode = isVideoMode,
                    isRecordingVideo = ctrl.isRecordingVideo,
                    isCountingDown = ctrl.isCountingDown,
                    isBursting = ctrl.isBursting,
                    shutterScale = ctrl.shutterScale,
                    haloRotation = haloRotation,
                    canBurst = canBurst,
                    onTap = ctrl.onShutterTap,
                    onStartBurst = ctrl.onBurstStart,
                    onEndBurst = ctrl.onBurstEnd,
                    compact = compact
                )

                val manualBg by animateColorAsState(
                    targetValue = if (ctrl.adjustmentsLocked) colors.tertiaryContainer else colors.surfaceContainerHigh,
                    animationSpec = MemoriesssMotion.effectsFast(),
                    label = "manualBtnBg"
                )
                Surface(
                    onClick = ctrl.onOpenManualExposureSheet,
                    shape = CircleShape,
                    color = manualBg,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .testTag("camera_exposure_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Tune,
                            contentDescription = "Manual exposure and color controls",
                            tint = if (ctrl.adjustmentsLocked) colors.onTertiaryContainer else colors.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Surface(
                    onClick = ctrl.onImportPhoto,
                    shape = CircleShape,
                    color = colors.secondaryContainer,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .testTag("camera_import_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.AddPhotoAlternate,
                            contentDescription = "Import photo",
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}
