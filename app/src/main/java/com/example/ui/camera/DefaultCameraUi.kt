package com.example.ui.camera

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.data.model.CameraCaptureMode
import com.example.data.model.FlashModeOption
import com.example.data.model.GridMode
import com.example.data.model.TimerOption
import com.example.data.model.aspectRatioDisplayLabel
import com.example.data.model.resolveAspectRatio
import com.example.processing.FilmFilters
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale

private val defaultQuickFilterIds = listOf(
    "original",
    "portra",
    "kodak_gold",
    "fujicolor_200",
    "fuji_classic_chrome",
    "y2k_ccd_flash",
    "polaroid_classic",
    "ilford_hp5"
)

/**
 * Clean native Android CameraX camera experience designed for universal device reliability,
 * zero OpenGL surface overhead, and instant access to all capture tools, film presets, and
 * shell switching. Placed after the 3 tactile analog shells as a dependable everyday camera
 * and safe fallback option.
 */
@Composable
fun DefaultCameraUi(
    ctrl: CameraShellController,
    bottomBarPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val activeFilter = remember(ctrl.activeFilterId) { FilmFilters.byId(ctrl.activeFilterId) }
    val activeRatio = if (ctrl.captureMode == CameraCaptureMode.VIDEO) ctrl.videoConfig.aspectRatio else ctrl.aspectRatio

    val camBg = Color(0xFF0E1013)
    val deckBg = Color(0xFF16191F)
    val chipBg = Color(0xFF232730)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(camBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = bottomBarPadding.calculateBottomPadding())
    ) {
        // 1. CLEAN TOP UTILITY BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = ctrl.onOpenSettingsSheet,
                shape = CircleShape,
                color = chipBg,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("default_camera_shell_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Default",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "SAFE",
                        color = Color(0xFF81E6A6),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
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
                    Icon(
                        imageVector = flashIcon,
                        contentDescription = "Flash ${ctrl.flashMode.label}",
                        tint = when {
                            !ctrl.caps.hasFlash || ctrl.useFrontCamera -> Color.White.copy(alpha = 0.30f)
                            ctrl.flashMode == FlashModeOption.OFF -> Color.White
                            else -> Color(0xFFF3B221)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            ctrl.onCycleAspectRatio()
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("camera_ratio_button")
                ) {
                    Box(
                        modifier = Modifier
                            .border(1.4.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = aspectRatioDisplayLabel(activeRatio, ctrl.prefs.customAspectW, ctrl.prefs.customAspectH),
                            color = Color.White,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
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
                            tint = if (ctrl.timerOption == TimerOption.OFF) Color.White else Color(0xFFF3B221),
                            modifier = Modifier.size(20.dp)
                        )
                        if (ctrl.timerOption != TimerOption.OFF) {
                            Text(
                                text = "${ctrl.timerOption.seconds}",
                                color = Color(0xFFF3B221),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .background(camBg, CircleShape)
                                    .padding(horizontal = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = ctrl.onCycleGrid,
                    modifier = Modifier.testTag("camera_grid_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GridOn,
                        contentDescription = "Toggle grid",
                        tint = if (ctrl.gridMode == GridMode.NONE) Color.White.copy(alpha = 0.72f) else Color(0xFFF3B221),
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = ctrl.onOpenSettingsSheet,
                    modifier = Modifier.testTag("camera_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Camera settings",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2. FULL-RESPONSE VIEWFINDER STAGE
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val targetRatio = resolveAspectRatio(activeRatio, ctrl.prefs.customAspectW, ctrl.prefs.customAspectH).coerceIn(0.42f, 2.45f)
            val availRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else targetRatio
            val fitW = if (availRatio > targetRatio) maxHeight * targetRatio else maxWidth
            val fitH = if (availRatio > targetRatio) maxHeight else maxWidth / targetRatio

            LiveViewfinderStage(
                ctrl = ctrl,
                cornerRadius = 18.dp,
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (ctrl.isRecordingVideo) Color(0xFFE53935) else Color(0xFF81E6A6))
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (ctrl.isRecordingVideo) "REC" else "${ctrl.captureMode.badge} · ${activeFilter.stockLabel}",
                                color = Color.White,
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
                    ViewfinderBatteryBars(percent = ctrl.batteryPercent, tint = Color.White)
                }
            )

            // Quick zoom selector pills hovering cleanly at the bottom of the viewfinder
            val zoomStops = remember(ctrl.caps.minZoom, ctrl.caps.maxZoom) {
                buildList {
                    if (ctrl.caps.minZoom <= 0.7f) add(0.6f)
                    add(1f)
                    if (ctrl.caps.maxZoom >= 2f) add(2f)
                    if (ctrl.caps.maxZoom >= 3f) add(3f)
                }
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    zoomStops.forEach { stop ->
                        val active = kotlin.math.abs(ctrl.zoomRatio - stop) < 0.2f
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) Color(0xFFF3B221) else Color.Transparent)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    ctrl.onZoomChange(stop.coerceIn(ctrl.caps.minZoom, ctrl.caps.maxZoom))
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (stop == 1f) "1×" else String.format(Locale.US, "%.1f×", stop).replace(".0", ""),
                                color = if (active) Color.Black else Color.White,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 3. BOTTOM CONTROL DECK (Presets Strip + Mode Bar + Shutter Row)
        Surface(
            color = deckBg,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Quick Film Presets Strip
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    item(key = "all_films") {
                        Surface(
                            onClick = ctrl.onOpenFilmStylesSheet,
                            shape = CircleShape,
                            color = chipBg,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color(0xFFF3B221), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Films (${FilmFilters.all.size})", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    items(defaultQuickFilterIds, key = { it }) { filterId ->
                        val spec = remember(filterId) { FilmFilters.byId(filterId) }
                        val selected = ctrl.activeLutEntry == null && ctrl.activeFilterId == filterId
                        Surface(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                ctrl.onSelectFilter(filterId)
                            },
                            shape = CircleShape,
                            color = if (selected) colors.primaryContainer else chipBg,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) colors.primary else Color.White.copy(alpha = 0.10f)
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(spec.previewColor)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = spec.name,
                                    color = if (selected) colors.onPrimaryContainer else Color.White.copy(alpha = 0.9f),
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Primary Capture Mode Selector
                val quickModes = remember {
                    listOf(
                        CameraCaptureMode.INSTANT to "PHOTO",
                        CameraCaptureMode.PORTRAIT to "PORTRAIT",
                        CameraCaptureMode.PANORAMA to "PANO",
                        CameraCaptureMode.BOOTH to "BOOTH",
                        CameraCaptureMode.PRO to "PRO"
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    quickModes.forEach { (mode, label) ->
                        val selected = ctrl.captureMode == mode
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    ctrl.onSelectCaptureMode(mode)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color(0xFFF3B221) else Color.White.copy(alpha = 0.68f),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                    IconButton(
                        onClick = ctrl.onOpenModeSheet,
                        modifier = Modifier.testTag("camera_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreHoriz,
                            contentDescription = "All capture modes",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Main Shutter Deck: Gallery | Flip | Shutter | Manual/EV | Import
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val latest = ctrl.latestMemory
                    val thumbExists = remember(latest?.editedPath) {
                        latest != null && File(latest.editedPath).exists()
                    }
                    Surface(
                        onClick = ctrl.onOpenLatestMemory,
                        shape = CircleShape,
                        color = chipBg,
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("camera_recent_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (thumbExists && latest != null) {
                                val req = remember(latest.editedPath) {
                                    ImageRequest.Builder(context).data(File(latest.editedPath)).size(140).crossfade(false).build()
                                }
                                Image(
                                    painter = rememberAsyncImagePainter(req),
                                    contentDescription = "Latest memory",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Memories", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            ctrl.onSwitchCamera()
                        },
                        enabled = ctrl.caps.canSwitchCamera,
                        modifier = Modifier
                            .alpha(if (ctrl.caps.canSwitchCamera) 1f else 0.35f)
                            .testTag("camera_flip_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = chipBg,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Cameraswitch, contentDescription = "Switch camera", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    // Crisp M3 Native Shutter Ring
                    val canBurst = ctrl.captureMode != CameraCaptureMode.VIDEO &&
                        ctrl.captureMode != CameraCaptureMode.BOOTH &&
                        ctrl.captureMode != CameraCaptureMode.PANORAMA
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(76.dp)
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
                            drawCircle(
                                color = Color.White,
                                radius = r - 3.dp.toPx(),
                                style = Stroke(width = 3.5.dp.toPx())
                            )
                            drawCircle(
                                color = if (ctrl.isRecordingVideo) Color(0xFF281214) else Color.White,
                                radius = r - 8.5.dp.toPx()
                            )
                        }
                        if (ctrl.isRecordingVideo) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFFE53935)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        } else if (ctrl.isCountingDown) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cancel countdown", tint = Color.Black, modifier = Modifier.size(22.dp))
                        }
                    }

                    IconButton(
                        onClick = ctrl.onOpenManualExposureSheet,
                        modifier = Modifier.testTag("default_exposure_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = chipBg,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Tune, contentDescription = "Exposure and manual controls", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    IconButton(
                        onClick = ctrl.onImportPhoto,
                        modifier = Modifier.testTag("camera_import_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = chipBg,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "Import photo", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
