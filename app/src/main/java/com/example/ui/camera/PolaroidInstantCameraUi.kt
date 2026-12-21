package com.example.ui.camera

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CameraCaptureMode
import com.example.data.model.FlashModeOption
import com.example.data.model.GridMode
import com.example.data.model.TimerOption
import com.example.data.model.aspectRatioDisplayLabel
import com.example.data.model.resolveAspectRatio
import com.example.processing.FilmFilters
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private data class PolaroidPresetEntry(
    val filterId: String,
    val line1: String,
    val line2: String
)

private val polaroidPresets = listOf(
    PolaroidPresetEntry("polaroid_classic", "Polaroid", "Classic"),
    PolaroidPresetEntry("polaroid_bw", "Polaroid", "B&W"),
    PolaroidPresetEntry("polaroid_retro", "Polaroid", "Retro"),
    PolaroidPresetEntry("polaroid_faded", "Polaroid", "Faded"),
    PolaroidPresetEntry("polaroid_dreamy", "Polaroid", "Dreamy")
)

private val RainbowStripes = listOf(
    Color(0xFFE53935),
    Color(0xFFFB8C00),
    Color(0xFFFDD835),
    Color(0xFF43A047),
    Color(0xFF1E88E5)
)

private val IvoryLight = Color(0xFFF6F1E6)
private val IvoryMid = Color(0xFFEBE3D3)
private val IvoryDark = Color(0xFFDDD3BF)
private val CharcoalBezel = Color(0xFF22201E)
private val CharcoalTile = Color(0xFF2B2825)
private val InkDark = Color(0xFF1F1D1B)

@Composable
fun PolaroidInstantCameraUi(
    ctrl: CameraShellController,
    bottomBarPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val shelfScroll = rememberLazyListState()

    val infinite = rememberInfiniteTransition(label = "polaroidSlotLed")
    val ledAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "slotLedPulse"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(IvoryLight, IvoryMid, IvoryDark)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = bottomBarPadding.calculateBottomPadding())
    ) {
        // 1. POLAROID HEADER: Rainbow 5-bar block + "Polaroid / Instant Camera" + 4 raised ivory pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PolaroidRainbowBlock(modifier = Modifier.size(width = 30.dp, height = 34.dp))
                Spacer(Modifier.width(9.dp))
                Column {
                    Text(
                        text = "Polaroid",
                        color = InkDark,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        letterSpacing = (-0.5).sp,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = "Instant Camera",
                        color = InkDark.copy(alpha = 0.72f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 11.sp
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Flash pill
                PolaroidTopPillButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        ctrl.onCycleFlash()
                    },
                    enabled = ctrl.caps.hasFlash && !ctrl.useFrontCamera,
                    modifier = Modifier.testTag("camera_flash_button")
                ) {
                    val icon = when (ctrl.flashMode) {
                        FlashModeOption.ON -> Icons.Outlined.FlashOn
                        FlashModeOption.AUTO -> Icons.Outlined.FlashAuto
                        FlashModeOption.OFF -> Icons.Outlined.FlashOff
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = "Flash ${ctrl.flashMode.label}",
                        tint = if (ctrl.flashMode != FlashModeOption.OFF && ctrl.caps.hasFlash && !ctrl.useFrontCamera) Color(0xFFE53935) else InkDark,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Aspect Ratio pill [4:3]
                val activeRatio = if (ctrl.captureMode == CameraCaptureMode.VIDEO) ctrl.videoConfig.aspectRatio else ctrl.aspectRatio
                PolaroidTopPillButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        ctrl.onCycleAspectRatio()
                    },
                    modifier = Modifier.testTag("camera_ratio_button")
                ) {
                    Box(
                        modifier = Modifier
                            .border(1.4.dp, InkDark, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = aspectRatioDisplayLabel(activeRatio, ctrl.prefs.customAspectW, ctrl.prefs.customAspectH),
                            color = InkDark,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Timer pill
                PolaroidTopPillButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        ctrl.onCycleTimer()
                    },
                    modifier = Modifier.testTag("camera_timer_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = "Timer ${ctrl.timerOption.label}",
                            tint = if (ctrl.timerOption == TimerOption.OFF) InkDark else Color(0xFFE53935),
                            modifier = Modifier.size(18.dp)
                        )
                        if (ctrl.timerOption != TimerOption.OFF) {
                            Text(
                                text = "${ctrl.timerOption.seconds}",
                                color = Color(0xFFE53935),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .background(IvoryLight, CircleShape)
                                    .padding(horizontal = 2.dp)
                            )
                        }
                    }
                }

                // Settings pill
                PolaroidTopPillButton(
                    onClick = ctrl.onOpenSettingsSheet,
                    modifier = Modifier.testTag("camera_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Camera settings",
                        tint = InkDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 2. DARK CHARCOAL MOLDED BEZEL + LIVE VIEWFINDER
        Surface(
            color = CharcoalBezel,
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 5.dp,
            border = BorderStroke(2.dp, Color(0xFF393632)),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                val activeRatioOpt = if (ctrl.captureMode == CameraCaptureMode.VIDEO) ctrl.videoConfig.aspectRatio else ctrl.aspectRatio
                val targetRatio = resolveAspectRatio(activeRatioOpt, ctrl.prefs.customAspectW, ctrl.prefs.customAspectH).coerceIn(0.42f, 2.45f)
                val availRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else targetRatio
                val fitW = if (availRatio > targetRatio) maxHeight * targetRatio else maxWidth
                val fitH = if (availRatio > targetRatio) maxHeight else maxWidth / targetRatio

                LiveViewfinderStage(
                    ctrl = ctrl,
                    cornerRadius = 10.dp,
                    showCornerBrackets = true,
                    warmLightLeakEdge = ctrl.activeFilterId == "polaroid_retro" || ctrl.activeFilterId == "polaroid_dreamy",
                    modifier = Modifier.size(fitW, fitH),
                    topLeftSlot = {
                        Surface(
                            onClick = ctrl.onOpenModeSheet,
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE53935))
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (ctrl.isRecordingVideo) "REC" else if (ctrl.captureMode == CameraCaptureMode.INSTANT) "REC · READY" else ctrl.captureMode.badge,
                                    color = Color.White,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    },
                    topRightSlot = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    ctrl.onSwitchCamera()
                                },
                                enabled = ctrl.caps.canSwitchCamera,
                                modifier = Modifier.testTag("camera_flip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Cameraswitch,
                                    contentDescription = "Switch camera",
                                    tint = if (ctrl.caps.canSwitchCamera) Color.White else Color.White.copy(alpha = 0.3f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = ctrl.onCycleGrid,
                                modifier = Modifier.testTag("camera_grid_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GridOn,
                                    contentDescription = "Toggle grid",
                                    tint = if (ctrl.gridMode == GridMode.NONE) Color.White.copy(alpha = 0.65f) else Color(0xFFFDD835),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            ViewfinderBatteryBars(
                                percent = ctrl.batteryPercent,
                                tint = Color.White
                            )
                        }
                    }
                )
            }
        }

        // 3. RECESSED INSTANT-FILM PRESET SHELF
        Surface(
            color = Color(0xFFDAD0BD),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, Color(0xFFBDB098)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 2.dp)
            ) {
                IconButton(
                    onClick = {
                        scope.launch {
                            val target = (shelfScroll.firstVisibleItemIndex - 1).coerceAtLeast(0)
                            shelfScroll.animateScrollToItem(target)
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = "Previous Polaroid film",
                        tint = InkDark,
                        modifier = Modifier.size(20.dp)
                    )
                }

                LazyRow(
                    state = shelfScroll,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(polaroidPresets) { _, item ->
                        val spec = remember(item.filterId) { FilmFilters.byId(item.filterId) }
                        val selected = ctrl.activeLutEntry == null && ctrl.activeFilterId == item.filterId
                        PolaroidMiniPresetCard(
                            spec = spec,
                            titleLine1 = item.line1,
                            titleLine2 = item.line2,
                            selected = selected,
                            latestMemory = ctrl.latestMemory,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                ctrl.onSelectFilter(item.filterId)
                            }
                        )
                    }
                }

                IconButton(
                    onClick = {
                        scope.launch {
                            val target = (shelfScroll.firstVisibleItemIndex + 1).coerceAtMost(polaroidPresets.lastIndex)
                            shelfScroll.animateScrollToItem(target)
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Next Polaroid film",
                        tint = InkDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 4. TACTILE CONTROL DECK: [Gallery] [Filters] | Rainbow-Ring Shutter | [Film] [Edit]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PolaroidSquircleButton(
                icon = Icons.Outlined.PhotoLibrary,
                label = "Gallery",
                onClick = ctrl.onOpenLatestMemory,
                testTag = "camera_recent_button"
            )
            PolaroidSquircleButton(
                icon = Icons.Outlined.Tune,
                label = "Filters",
                onClick = ctrl.onOpenFilmStylesSheet,
                testTag = "polaroid_filters_button"
            )

            // LARGE CONCENTRIC RAINBOW-RING SHUTTER BUTTON
            val canBurst = ctrl.captureMode != CameraCaptureMode.VIDEO &&
                ctrl.captureMode != CameraCaptureMode.BOOTH &&
                ctrl.captureMode != CameraCaptureMode.PANORAMA
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(80.dp)
                    .scale(if (ctrl.isBursting) 0.90f else ctrl.shutterScale)
                    .pointerInput(ctrl.captureMode, ctrl.isCountingDown) {
                        detectTapGestures(
                            onTap = { ctrl.onShutterTap() },
                            onPress = {
                                if (canBurst && !ctrl.isCountingDown) {
                                    var burstStarted = false
                                    try {
                                        withTimeoutOrNull(360L) { awaitRelease() } ?: run {
                                            burstStarted = true
                                            ctrl.onBurstStart()
                                            tryAwaitRelease()
                                        }
                                    } finally {
                                        if (burstStarted) ctrl.onBurstEnd()
                                    }
                                } else {
                                    tryAwaitRelease()
                                }
                            }
                        )
                    }
                    .testTag("camera_shutter_button")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    // Molded outer ring shadow
                    drawCircle(color = Color(0xFF282522), radius = r)
                    // 5-Color Polaroid Rainbow Ring
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color(0xFFE53935),
                                Color(0xFFFB8C00),
                                Color(0xFFFDD835),
                                Color(0xFF43A047),
                                Color(0xFF1E88E5),
                                Color(0xFFE53935)
                            )
                        ),
                        radius = r - 5.dp.toPx(),
                        style = Stroke(width = 7.dp.toPx())
                    )
                    // Inner dark separator line
                    drawCircle(
                        color = CharcoalBezel,
                        radius = r - 9.5.dp.toPx(),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    // Concentric brushed ivory shutter dome
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFAF6EE), Color(0xFFE9E0CF), Color(0xFFD2C7B4))
                        ),
                        radius = r - 11.dp.toPx()
                    )
                }
                if (ctrl.isRecordingVideo) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFE53935)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                } else if (ctrl.isCountingDown) {
                    Icon(Icons.Outlined.Close, contentDescription = "Cancel timer", tint = InkDark, modifier = Modifier.size(22.dp))
                }
            }

            PolaroidSquircleButton(
                icon = Icons.Outlined.MovieFilter,
                label = if (ctrl.captureMode == CameraCaptureMode.INSTANT) "Film" else ctrl.captureMode.label.take(6),
                onClick = ctrl.onOpenModeSheet,
                testTag = "polaroid_mode_button"
            )
            PolaroidSquircleButton(
                icon = Icons.Outlined.AutoFixHigh,
                label = "Edit",
                onClick = ctrl.onImportPhoto,
                testTag = "camera_import_button"
            )
        }

        // 5. POLAROID FOOT: Rainbow Stripe + "Polaroid / Capture the moment ♡" + Recessed Print Ejection Slot & Red LED
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PolaroidRainbowBlock(modifier = Modifier.size(width = 26.dp, height = 30.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Polaroid",
                        color = InkDark,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = "Capture the moment ♡",
                        color = InkDark.copy(alpha = 0.78f),
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 10.sp
                    )
                }
            }

            // Realistic recessed black film ejection chute + status LED
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CharcoalBezel,
                border = BorderStroke(1.5.dp, Color(0xFF47433E)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .width(156.dp)
                    .height(28.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A0908))
                            .border(0.7.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (ctrl.isCapturing || ctrl.isRecordingVideo) Color(0xFFFF2B20).copy(alpha = ledAlpha)
                                else Color(0xFFE53935)
                            )
                            .border(0.8.dp, Color.Black, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun PolaroidRainbowBlock(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .border(0.6.dp, Color.Black.copy(alpha = 0.12f), RoundedCornerShape(3.dp))
    ) {
        RainbowStripes.forEach { stripe ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(stripe)
            )
        }
    }
}

@Composable
private fun PolaroidTopPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = IvoryLight,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, Color(0xFFC8BEAA)),
        modifier = modifier
            .alpha(if (enabled) 1f else 0.35f)
            .minimumInteractiveComponentSize()
            .height(34.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun PolaroidSquircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = CharcoalTile,
        shadowElevation = 3.dp,
        border = BorderStroke(1.5.dp, Color(0xFF47433E)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(width = 56.dp, height = 56.dp)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = IvoryLight, modifier = Modifier.size(19.dp))
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                color = IvoryLight.copy(alpha = 0.92f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
