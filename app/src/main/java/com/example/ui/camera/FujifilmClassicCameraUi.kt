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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Exposure
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

private data class FujiCarouselEntry(
    val filterId: String,
    val brandTop: String,
    val stockLine: String,
    val isoLine: String,
    val captionLine1: String,
    val captionLine2: String
)

private val fujifilmCarouselEntries = listOf(
    FujiCarouselEntry("fujicolor_200", "FUJICOLOR", "GREEN", "200", "FUJICOLOR", "200"),
    FujiCarouselEntry("portra", "Kodak", "Portra", "400", "PORTRA", "400"),
    FujiCarouselEntry("kodak_gold", "Kodak", "Gold", "200", "GOLD", "200"),
    FujiCarouselEntry("ilford_hp5", "ILFORD", "HP5", "PLUS", "HP5", "B&W"),
    FujiCarouselEntry("fujicolor_400", "FUJI", "SUPERIA", "400", "SUPERIA", "400")
)

private val CoffeeCreamTop = Color(0xFFF1E8D8)
private val CoffeeCreamMid = Color(0xFFE7DAC4)
private val CoffeeCreamTray = Color(0xFFDFD1B7)
private val ChampagneTrim = Color(0xFFCBB898)
private val ForestGreen = Color(0xFF1F4E37)
private val ForestGreenSoft = Color(0xFF2B6044)
private val LeatherGreenTop = Color(0xFF2A4433)
private val LeatherGreenBottom = Color(0xFF1A2F22)
private val InkForest = Color(0xFF1D3326)

@Composable
fun FujifilmClassicCameraUi(
    ctrl: CameraShellController,
    bottomBarPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val trayScroll = rememberLazyListState()
    val activeFilter = remember(ctrl.activeFilterId) { FilmFilters.byId(ctrl.activeFilterId) }
    val activeLabel = (ctrl.activeLutEntry?.name ?: activeFilter.name).uppercase()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CoffeeCreamTop, CoffeeCreamMid, CoffeeCreamTop)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = bottomBarPadding.calculateBottomPadding())
    ) {
        // 1. FUJIFILM COFFEE-CREAM TOP BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "FUJIFILM",
                    color = ForestGreen,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    letterSpacing = 0.4.sp
                )
                Spacer(Modifier.width(12.dp))
                Box(Modifier.width(1.dp).height(18.dp).background(Color(0xFFB5A488)))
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
                            !ctrl.caps.hasFlash || ctrl.useFrontCamera -> InkForest.copy(alpha = 0.28f)
                            ctrl.flashMode == FlashModeOption.OFF -> InkForest
                            else -> Color(0xFFB85B1C)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Boxed Aspect Ratio badge [4:3]
                val activeRatio = if (ctrl.captureMode == CameraCaptureMode.VIDEO) ctrl.videoConfig.aspectRatio else ctrl.aspectRatio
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
                            .border(1.5.dp, InkForest, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = aspectRatioDisplayLabel(activeRatio, ctrl.prefs.customAspectW, ctrl.prefs.customAspectH),
                            color = InkForest,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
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
                            tint = if (ctrl.timerOption == TimerOption.OFF) InkForest else ForestGreenSoft,
                            modifier = Modifier.size(20.dp)
                        )
                        if (ctrl.timerOption != TimerOption.OFF) {
                            Text(
                                text = "${ctrl.timerOption.seconds}",
                                color = ForestGreen,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .background(CoffeeCreamTop, CircleShape)
                                    .padding(horizontal = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = ctrl.onOpenSettingsSheet,
                    modifier = Modifier.testTag("camera_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Camera settings",
                        tint = InkForest,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2. TALL CHAMPAGNE-BEVELED LIVE VIEWFINDER
        Surface(
            color = Color(0xFFD8C9AE),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, ChampagneTrim),
            shadowElevation = 3.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF1A1C1A))
                    .padding(3.dp),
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
                    modifier = Modifier.size(fitW, fitH),
                    topLeftSlot = {
                        // Floating dark forest-green film pill ("FUJICOLOR 200 ▼")
                        Surface(
                            onClick = ctrl.onOpenFilmStylesSheet,
                            shape = CircleShape,
                            color = ForestGreen.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, Color(0xFF6B947C).copy(alpha = 0.65f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("fuji_film_dropdown_pill")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                FilmCanisterGraphic(
                                    filterId = ctrl.activeFilterId,
                                    brandTop = "",
                                    stockTitle = "",
                                    isoLabel = "",
                                    modifier = Modifier.size(width = 14.dp, height = 18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = activeLabel,
                                    color = CoffeeCreamTop,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(104.dp)
                                )
                                Icon(
                                    Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = "Select film stock",
                                    tint = CoffeeCreamTop,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    },
                    topRightSlot = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = ctrl.onCycleGrid,
                                modifier = Modifier.testTag("camera_grid_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GridOn,
                                    contentDescription = "Composition grid",
                                    tint = if (ctrl.gridMode == GridMode.NONE) Color.White.copy(alpha = 0.72f) else Color(0xFF8BE2AA),
                                    modifier = Modifier.size(19.dp)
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

        // 3. RECESSED IVORY FILM-ROLL CAROUSEL TRAY
        Surface(
            color = CoffeeCreamTray,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ChampagneTrim),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp, horizontal = 2.dp)
            ) {
                IconButton(
                    onClick = {
                        scope.launch {
                            val target = (trayScroll.firstVisibleItemIndex - 1).coerceAtLeast(0)
                            trayScroll.animateScrollToItem(target)
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = "Previous film",
                        tint = InkForest,
                        modifier = Modifier.size(20.dp)
                    )
                }

                LazyRow(
                    state = trayScroll,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(fujifilmCarouselEntries) { _, entry ->
                        val selected = ctrl.activeLutEntry == null && ctrl.activeFilterId == entry.filterId
                        Surface(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                ctrl.onSelectFilter(entry.filterId)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) Color(0xFFDAE4DA) else Color.Transparent,
                            border = if (selected) BorderStroke(1.5.dp, ForestGreen) else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .width(58.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                FilmCanisterGraphic(
                                    filterId = entry.filterId,
                                    brandTop = entry.brandTop,
                                    stockTitle = entry.stockLine,
                                    isoLabel = entry.isoLine,
                                    modifier = Modifier.size(width = 44.dp, height = 52.dp)
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = entry.captionLine1,
                                    color = InkForest,
                                    fontSize = 8.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    lineHeight = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.captionLine2,
                                    color = InkForest.copy(alpha = 0.8f),
                                    fontSize = 8.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    lineHeight = 9.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = {
                        scope.launch {
                            val target = (trayScroll.firstVisibleItemIndex + 1).coerceAtMost(fujifilmCarouselEntries.lastIndex)
                            trayScroll.animateScrollToItem(target)
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Next film",
                        tint = InkForest,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 4. SEGMENTED MODE SELECTOR: PHOTO | PORTRAIT | VIDEO | PANORAMA (+ overflow)
        val primaryModes = remember {
            listOf(
                CameraCaptureMode.INSTANT to "PHOTO",
                CameraCaptureMode.PORTRAIT to "PORTRAIT",
                CameraCaptureMode.VIDEO to "VIDEO",
                CameraCaptureMode.PANORAMA to "PANORAMA"
            )
        }
        val activeSecondary = ctrl.captureMode !in primaryModes.map { it.first }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            primaryModes.forEachIndexed { idx, (mode, label) ->
                val selected = ctrl.captureMode == mode
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            ctrl.onSelectCaptureMode(mode)
                        }
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) ForestGreen else Color.Transparent)
                            .padding(horizontal = 11.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) CoffeeCreamTop else InkForest,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (selected) ForestGreen else Color.Transparent)
                    )
                }
                if (idx < primaryModes.lastIndex) {
                    Box(Modifier.width(1.dp).height(14.dp).background(Color(0xFFC2B296)))
                }
            }

            IconButton(
                onClick = ctrl.onOpenModeSheet,
                modifier = Modifier.testTag("camera_mode_button")
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (activeSecondary) ForestGreen else Color.Transparent
                ) {
                    Icon(
                        Icons.Outlined.MoreHoriz,
                        contentDescription = "All shooting modes",
                        tint = if (activeSecondary) CoffeeCreamTop else InkForest,
                        modifier = Modifier
                            .padding(3.dp)
                            .size(16.dp)
                    )
                }
            }
        }

        // 5. FUJIFILM LOWER CONTROL DECK: [Thumb] [Switch] [Metallic Shutter] [± EV] [Color Wheel]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Circular champagne-ringed Gallery Thumbnail (tap = open Memories, long-press = import photo)
            val latest = ctrl.latestMemory
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF282622))
                    .border(2.5.dp, Color(0xFFD5C4A2), CircleShape)
                    .pointerInput(ctrl.latestMemory) {
                        detectTapGestures(
                            onTap = { ctrl.onOpenLatestMemory() },
                            onLongPress = { ctrl.onImportPhoto() }
                        )
                    }
                    .testTag("camera_recent_button")
            ) {
                val thumbExists = remember(latest?.editedPath) {
                    latest != null && File(latest.editedPath).exists()
                }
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
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Memories", tint = CoffeeCreamTop, modifier = Modifier.size(20.dp))
                }
            }

            // Camera Flip button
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
                Icon(
                    imageVector = Icons.Outlined.Cameraswitch,
                    contentDescription = "Switch camera",
                    tint = InkForest,
                    modifier = Modifier.size(24.dp)
                )
            }

            // LARGE CHAMPAGNE-METAL + FOREST GREEN CONCENTRIC SHUTTER BUTTON
            val canBurst = ctrl.captureMode != CameraCaptureMode.VIDEO &&
                ctrl.captureMode != CameraCaptureMode.BOOTH &&
                ctrl.captureMode != CameraCaptureMode.PANORAMA
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(74.dp)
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
                    // Deep forest green outer collar
                    drawCircle(color = ForestGreen, radius = r)
                    // Thin ivory inner pin-stripe
                    drawCircle(
                        color = CoffeeCreamTop,
                        radius = r - 4.5.dp.toPx(),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    // Dark forest separator ring
                    drawCircle(
                        color = ForestGreen,
                        radius = r - 7.5.dp.toPx(),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    // Brushed warm champagne dome
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color(0xFFD5C5A7),
                                Color(0xFFF6EFE1),
                                Color(0xFFC3B08E),
                                Color(0xFFEBE1CC),
                                Color(0xFFD5C5A7)
                            )
                        ),
                        radius = r - 9.5.dp.toPx()
                    )
                }
                if (ctrl.isRecordingVideo) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFD6281E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                } else if (ctrl.isCountingDown) {
                    Icon(Icons.Outlined.Close, contentDescription = "Cancel timer", tint = InkForest, modifier = Modifier.size(22.dp))
                }
            }

            // Exposure / Manual (±) button
            IconButton(
                onClick = ctrl.onOpenManualExposureSheet,
                modifier = Modifier.testTag("fujifilm_exposure_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .border(1.6.dp, InkForest, RoundedCornerShape(4.dp))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Exposure,
                        contentDescription = "Exposure and manual controls",
                        tint = if (ctrl.exposureBias != 0f || ctrl.proIso > 0) ForestGreen else InkForest,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Triple-Circle Color Wheel Filter button
            Surface(
                onClick = ctrl.onOpenFilmStylesSheet,
                shape = CircleShape,
                color = CoffeeCreamTray,
                border = BorderStroke(1.dp, ChampagneTrim),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .testTag("fujifilm_filter_wheel_button")
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(11.dp)) {
                    val cr = size.minDimension * 0.25f
                    val stroke = Stroke(width = 1.6.dp.toPx())
                    drawCircle(
                        color = InkForest,
                        radius = cr,
                        center = Offset(size.width * 0.50f, size.height * 0.34f),
                        style = stroke
                    )
                    drawCircle(
                        color = InkForest,
                        radius = cr,
                        center = Offset(size.width * 0.34f, size.height * 0.64f),
                        style = stroke
                    )
                    drawCircle(
                        color = InkForest,
                        radius = cr,
                        center = Offset(size.width * 0.66f, size.height * 0.64f),
                        style = stroke
                    )
                }
            }
        }

        // 6. TEXTURED FOREST-GREEN LEATHERETTE BASE PLATE
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(LeatherGreenTop, LeatherGreenBottom)))
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(Color(0xFFA6A08C).copy(alpha = 0.65f))
            )
            Text(
                text = "FUJIFILM",
                color = CoffeeCreamTop,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                letterSpacing = 1.2.sp
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(Color(0xFFA6A08C).copy(alpha = 0.65f))
            )
        }
    }
}
