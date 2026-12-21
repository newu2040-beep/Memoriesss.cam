package com.example.ui.camera

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.PhotoCamera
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.data.model.AspectRatioOption
import com.example.data.model.CameraCaptureMode
import com.example.data.model.FlashModeOption
import com.example.data.model.TimerOption
import com.example.data.model.aspectRatioDisplayLabel
import com.example.data.model.resolveAspectRatio
import com.example.processing.FilmFilters
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

private data class KodakCanisterEntry(
    val filterId: String,
    val brandTop: String,
    val stockLine: String,
    val isoLine: String
)

private val kodakStarterCanisters = listOf(
    KodakCanisterEntry("portra", "Kodak", "Portra", "400"),
    KodakCanisterEntry("kodak_gold", "Kodak", "Gold", "200"),
    KodakCanisterEntry("kodak_colorplus_200", "Kodak", "ColorPlus", "200"),
    KodakCanisterEntry("kodak_ultramax_400", "Kodak", "UltraMax", "400"),
    KodakCanisterEntry("kodak_ektar_100", "Kodak", "Ektar", "100")
)

private val CreamPlateLight = Color(0xFFF3E4C9)
private val CreamPlateDark = Color(0xFFE0C7A1)
private val EspressoBay = Color(0xFF26211C)
private val EspressoDeep = Color(0xFF1A1613)
private val KodakRed = Color(0xFFD6281E)
private val KodakYellow = Color(0xFFF2B629)
private val LeatherTop = Color(0xFFA02E21)
private val LeatherBottom = Color(0xFF721D14)
private val StitchGold = Color(0xFFD19A45)
private val InkEspresso = Color(0xFF261E18)

@Composable
fun KodakVintageCameraUi(
    ctrl: CameraShellController,
    bottomBarPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val canisterScroll = rememberLazyListState()
    val activeFilter = remember(ctrl.activeFilterId) { FilmFilters.byId(ctrl.activeFilterId) }
    val activeStockName = ctrl.activeLutEntry?.name ?: activeFilter.name

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(CreamPlateLight, CreamPlateDark, CreamPlateLight, LeatherBottom)
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = bottomBarPadding.calculateBottomPadding())
    ) {
        // 1. KODAK TOP MACHINED CREAM BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(CreamPlateLight, CreamPlateDark)))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Kodak + Capture Life emblem
            Column(modifier = Modifier.padding(start = 4.dp)) {
                Text(
                    text = "Kodak",
                    color = KodakRed,
                    fontWeight = FontWeight.Black,
                    fontSize = 19.sp,
                    letterSpacing = (-0.5).sp,
                    lineHeight = 19.sp
                )
                Text(
                    text = "Capture Life",
                    color = InkEspresso.copy(alpha = 0.85f),
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 10.5.sp,
                    lineHeight = 11.sp
                )
            }

            // Center Segmented Aspect Ratio Selector: 4:3 ▼ | 1:1 | 16:9
            val quickRatios = remember {
                listOf(AspectRatioOption.RATIO_4_3, AspectRatioOption.RATIO_1_1, AspectRatioOption.RATIO_16_9)
            }
            val currentRatio = if (ctrl.captureMode == CameraCaptureMode.VIDEO) ctrl.videoConfig.aspectRatio else ctrl.aspectRatio
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFE7D3B1),
                border = BorderStroke(1.dp, Color(0xFFB79E78))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    quickRatios.forEachIndexed { idx, opt ->
                        val selected = currentRatio == opt ||
                            (idx == 0 && currentRatio !in quickRatios)
                        val label = if (idx == 0 && currentRatio !in quickRatios) {
                            aspectRatioDisplayLabel(currentRatio, ctrl.prefs.customAspectW, ctrl.prefs.customAspectH)
                        } else opt.label
                        val chipBg by animateColorAsState(
                            if (selected) Color(0xFFF0C24D) else Color.Transparent,
                            label = "kodakRatioBg"
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .background(chipBg)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    if (idx == 0 && selected) {
                                        ctrl.onCycleAspectRatio()
                                    } else {
                                        ctrl.onSelectAspectRatio(opt)
                                    }
                                }
                                .padding(horizontal = 9.dp, vertical = 7.dp)
                                .then(if (idx == 0) Modifier.testTag("camera_ratio_button") else Modifier)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = label,
                                    color = InkEspresso,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.5.sp
                                )
                                if (idx == 0) {
                                    Icon(
                                        Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = "More ratios",
                                        tint = InkEspresso,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        if (idx < quickRatios.lastIndex) {
                            Box(Modifier.width(1.dp).height(20.dp).background(Color(0xFFC2A883)))
                        }
                    }
                }
            }

            // Right Flash, Timer, Settings icons (with real 48dp touch targets)
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                            !ctrl.caps.hasFlash || ctrl.useFrontCamera -> InkEspresso.copy(alpha = 0.28f)
                            ctrl.flashMode == FlashModeOption.OFF -> InkEspresso
                            else -> KodakRed
                        },
                        modifier = Modifier.size(21.dp)
                    )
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
                            tint = if (ctrl.timerOption == TimerOption.OFF) InkEspresso else KodakRed,
                            modifier = Modifier.size(21.dp)
                        )
                        if (ctrl.timerOption != TimerOption.OFF) {
                            Text(
                                text = "${ctrl.timerOption.seconds}",
                                color = KodakRed,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .background(CreamPlateLight, CircleShape)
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
                        tint = InkEspresso,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        // Thin crimson leather bevel stripe above viewfinder
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(LeatherTop)
        )

        // 2. 35MM FILM GATE VIEWFINDER WITH SIDE FILM RAILS
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(EspressoBay)
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left 35mm Film Rail
                Column(
                    modifier = Modifier
                        .width(22.dp)
                        .fillMaxHeight()
                        .clickable { ctrl.onOpenFilmStylesSheet() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("▲", color = StitchGold, fontSize = 8.sp)
                    VerticalStampText(
                        text = activeFilter.stockLabel.take(10),
                        color = StitchGold
                    )
                    Text("▼", color = StitchGold, fontSize = 8.sp)
                }

                // Aspect-Ratio-Fitted Live Viewfinder Centerpiece
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(EspressoDeep, RoundedCornerShape(10.dp))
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
                        cornerRadius = 8.dp,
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
                                            .background(if (ctrl.isRecordingVideo || ctrl.captureMode == CameraCaptureMode.VIDEO) KodakRed else KodakYellow)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (ctrl.isRecordingVideo) "REC" else ctrl.captureMode.badge,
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
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = ctrl.onCycleGrid,
                                    modifier = Modifier.testTag("camera_grid_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.GridOn,
                                        contentDescription = "Toggle grid",
                                        tint = if (ctrl.gridMode == com.example.data.model.GridMode.NONE) Color.White.copy(alpha = 0.65f) else KodakYellow,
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

                // Right 35mm Film Rail
                Column(
                    modifier = Modifier
                        .width(22.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Box(Modifier.size(width = 6.dp, height = 10.dp).background(StitchGold.copy(alpha = 0.7f), RoundedCornerShape(1.dp)))
                    VerticalStampText(
                        text = "FILM 35mm",
                        color = StitchGold
                    )
                    Box(Modifier.size(width = 6.dp, height = 10.dp).background(StitchGold.copy(alpha = 0.7f), RoundedCornerShape(1.dp)))
                }
            }
        }

        // 3. RECESSED HORIZONTAL KODAK FILM CANISTER BAY
        Surface(
            color = Color(0xFF28221D),
            border = BorderStroke(1.5.dp, Color(0xFF443A31)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp)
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
                            val target = (canisterScroll.firstVisibleItemIndex - 1).coerceAtLeast(0)
                            canisterScroll.animateScrollToItem(target)
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = "Previous canisters",
                        tint = StitchGold,
                        modifier = Modifier.size(20.dp)
                    )
                }

                LazyRow(
                    state = canisterScroll,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(kodakStarterCanisters) { _, entry ->
                        val selected = ctrl.activeLutEntry == null && ctrl.activeFilterId == entry.filterId
                        Surface(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                ctrl.onSelectFilter(entry.filterId)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) Color(0xFF3E3122) else Color.Transparent,
                            border = if (selected) BorderStroke(2.dp, KodakYellow) else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .width(56.dp)
                                .height(68.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp)
                            ) {
                                FilmCanisterGraphic(
                                    filterId = entry.filterId,
                                    brandTop = entry.brandTop,
                                    stockTitle = entry.stockLine,
                                    isoLabel = entry.isoLine,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = {
                        scope.launch {
                            val target = (canisterScroll.firstVisibleItemIndex + 1).coerceAtMost(kodakStarterCanisters.lastIndex)
                            canisterScroll.animateScrollToItem(target)
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Next canisters",
                        tint = StitchGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 4. BRUSHED CREAM TACTILE DECK: Gallery | Mode | Stainless Metallic Shutter | Import | Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(CreamPlateLight, CreamPlateDark)))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Gallery Inset Frame
            val latest = ctrl.latestMemory
            Surface(
                onClick = ctrl.onOpenLatestMemory,
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFD5C19E),
                border = BorderStroke(1.5.dp, Color(0xFFB59A73)),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(50.dp)
                    .testTag("camera_recent_button")
            ) {
                Box(Modifier.padding(3.dp).clip(RoundedCornerShape(7.dp)).background(EspressoDeep), contentAlignment = Alignment.Center) {
                    val thumbExists = remember(latest?.editedPath) {
                        latest != null && File(latest.editedPath).exists()
                    }
                    if (thumbExists && latest != null) {
                        val req = remember(latest.editedPath) {
                            ImageRequest.Builder(context).data(File(latest.editedPath)).size(140).crossfade(false).build()
                        }
                        Image(
                            painter = rememberAsyncImagePainter(req),
                            contentDescription = "Open latest memory",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Memories", tint = CreamPlateLight, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // MODE circular metal badge
            KodakRoundControlButton(
                icon = Icons.Outlined.PhotoCamera,
                label = if (ctrl.captureMode == CameraCaptureMode.INSTANT) "MODE" else ctrl.captureMode.label.uppercase().take(6),
                onClick = ctrl.onOpenModeSheet,
                testTag = "camera_mode_button"
            )

            // LARGE BRUSHED STAINLESS STEEL SHUTTER BUTTON WITH KODAK RED RING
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
                    // Dark espresso recess
                    drawCircle(color = EspressoDeep, radius = r)
                    // Kodak Red collar ring
                    drawCircle(
                        color = if (ctrl.isRecordingVideo) Color(0xFFFF2A1F) else KodakRed,
                        radius = r - 4.dp.toPx(),
                        style = Stroke(width = 4.dp.toPx())
                    )
                    // Brushed stainless metallic face
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color(0xFFB5ABA0),
                                Color(0xFFF4EDE1),
                                Color(0xFF9C9184),
                                Color(0xFFE8DFD1),
                                Color(0xFFB5ABA0)
                            )
                        ),
                        radius = r - 7.5.dp.toPx()
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.35f), Color.Transparent, Color.Black.copy(alpha = 0.25f))
                        ),
                        radius = r - 7.5.dp.toPx()
                    )
                }
                if (ctrl.isRecordingVideo) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(KodakRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                } else if (ctrl.isCountingDown) {
                    Icon(Icons.Outlined.Close, contentDescription = "Cancel countdown", tint = InkEspresso, modifier = Modifier.size(22.dp))
                }
            }

            // GALLERY import button
            KodakRoundControlButton(
                icon = Icons.Outlined.AddPhotoAlternate,
                label = "GALLERY",
                onClick = ctrl.onImportPhoto,
                testTag = "camera_import_button"
            )

            // SWITCH front/rear camera button (disabled gracefully if single camera)
            KodakRoundControlButton(
                icon = Icons.Outlined.Cameraswitch,
                label = "SWITCH",
                enabled = ctrl.caps.canSwitchCamera,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    ctrl.onSwitchCamera()
                },
                testTag = "camera_flip_button"
            )
        }

        // 5. CURVED CARAMEL-RED STITCHED LEATHERETTE FOOT + FILM STYLE DROPDOWN
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(LeatherTop, LeatherBottom)))
                .drawBehind {
                    // Gold double stitch line across leatherette shoulder
                    val stitchPath = Path().apply {
                        moveTo(0f, 8.dp.toPx())
                        cubicTo(
                            size.width * 0.25f, 8.dp.toPx(),
                            size.width * 0.36f, 22.dp.toPx(),
                            size.width * 0.50f, 22.dp.toPx()
                        )
                        cubicTo(
                            size.width * 0.64f, 22.dp.toPx(),
                            size.width * 0.75f, 8.dp.toPx(),
                            size.width, 8.dp.toPx()
                        )
                    }
                    drawPath(
                        path = stitchPath,
                        color = StitchGold.copy(alpha = 0.85f),
                        style = Stroke(
                            width = 1.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )
                }
                .padding(start = 16.dp, end = 12.dp, top = 18.dp, bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kodak",
                        color = CreamPlateLight,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 20.sp
                    )
                    Text(
                        text = "Film Camera",
                        color = CreamPlateLight.copy(alpha = 0.90f),
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 12.sp
                    )
                }

                // Recessed Dark Pill: Film Style <Name> ▼ (opens full 123-filter Lab / Search / LUT / Recipe sheet)
                Surface(
                    onClick = ctrl.onOpenFilmStylesSheet,
                    shape = RoundedCornerShape(12.dp),
                    color = EspressoDeep,
                    border = BorderStroke(1.2.dp, Color(0xFF47372E)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("kodak_film_style_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        FilmCanisterGraphic(
                            filterId = ctrl.activeFilterId,
                            brandTop = "",
                            stockTitle = activeFilter.stockLabel.take(4),
                            isoLabel = "",
                            modifier = Modifier.size(width = 18.dp, height = 24.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.width(106.dp)) {
                            Text(
                                text = "Film Style",
                                color = CreamPlateLight.copy(alpha = 0.72f),
                                fontSize = 9.5.sp,
                                maxLines = 1
                            )
                            Text(
                                text = activeStockName,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Choose film style",
                            tint = StitchGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KodakRoundControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.alpha(if (enabled) 1f else 0.4f)
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = CreamPlateLight,
            border = BorderStroke(1.5.dp, Color(0xFFB49B74)),
            shadowElevation = 2.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(44.dp)
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = InkEspresso, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = InkEspresso,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp,
            maxLines = 1
        )
    }
}

/**
 * Draws text rotated cleanly -90 degrees without colliding with sibling layout bounds.
 */
@Composable
private fun VerticalStampText(
    text: String,
    color: Color
) {
    Text(
        text = text.uppercase(),
        color = color,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 8.5.sp,
        letterSpacing = 1.sp,
        maxLines = 1,
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = constraints.maxHeight))
                layout(placeable.height, placeable.width) {
                    placeable.place(
                        x = -(placeable.width - placeable.height) / 2,
                        y = (placeable.width - placeable.height) / 2
                    )
                }
            }
            .rotate(-90f)
    )
}
