package com.example.ui.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropRotate
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Rotate90DegreesCw
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.media.MemoriesssSoundEngine
import com.example.data.media.PrintSoundStyle
import com.example.data.model.CameraCaptureMode
import com.example.data.model.DustStyle
import com.example.data.model.FrameStyle
import com.example.data.model.LightLeakStyle
import com.example.data.model.PhotoAdjustments
import com.example.data.model.PrinterEffectStyle
import com.example.data.model.SocialPlatform
import com.example.data.model.VignetteStyle
import com.example.processing.FilmFilters
import com.example.ui.DevelopingCaptureState
import com.example.ui.components.ExpressiveMorphButton
import com.example.ui.components.ExpressiveWavyProgress
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MemoriesssMotion
import com.example.ui.theme.MemoriesssThemeSpec
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

@Composable
fun DevelopingFilmOverlay(
    state: DevelopingCaptureState,
    onUpdateAdjustments: ((PhotoAdjustments) -> PhotoAdjustments) -> Unit,
    onUpdateLocation: (String) -> Unit,
    onSave: (exportToGallery: Boolean, shareAfter: Boolean, openInStudio: Boolean, socialPlatform: SocialPlatform?, exportWithoutFrame: Boolean) -> Unit,
    printSoundEnabled: Boolean = true,
    printSoundStyle: PrintSoundStyle = PrintSoundStyle.MOTOR_WHIR,
    printerEffectStyle: PrinterEffectStyle = PrinterEffectStyle.INSTANT_ROLLER,
    onSelectPrinterEffect: (PrinterEffectStyle) -> Unit = {},
    onDiscard: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val styleSpec = MemoriesssThemeSpec

    BackHandler { onDiscard() }

    // True mechanical photo-print animation choreography
    var replaySeed by remember { mutableIntStateOf(0) }
    val ejectProgress = remember { Animatable(0f) }       // 0 = inside camera slot, 1 = fully out
    val settleDrop = remember { Animatable(0f) }          // 0 = attached to rollers, 1 = released gently below
    val swayAngle = remember { Animatable(0f) }           // subtle pendulum sway after tear-off
    val developProgress = remember { Animatable(0f) }     // 0 = unexposed dark chemistry, 1 = crisp developed photo
    var cardHeightPx by remember { mutableFloatStateOf(1100f) }

    // Interactive 3D tilt (drag / shake to develop faster!)
    val tiltX = remember { Animatable(0f) }
    val tiltY = remember { Animatable(0f) }
    var alsoExportToGallery by remember { mutableStateOf(true) }
    var exportWithoutFrame by remember { mutableStateOf(false) }
    var showEffectsDrawer by remember { mutableStateOf(false) }
    var effectsDrawerTab by remember { mutableIntStateOf(0) } // 0=Leaks, 1=Vignette, 2=Dust, 3=Printer
    var showZoomInspector by remember { mutableStateOf(false) }
    var showManualCropDialog by remember { mutableStateOf(false) }
    var playMotionLive by remember(state.originalPath) {
        mutableStateOf(state.motionFramePaths.size >= 2)
    }
    var motionBitmaps by remember(state.motionFramePaths) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var motionFrameIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.motionFramePaths) {
        if (state.motionFramePaths.size >= 2) {
            motionBitmaps = withContext(Dispatchers.IO) {
                state.motionFramePaths.mapNotNull { path ->
                    runCatching {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeFile(path, opts)
                    }.getOrNull()
                }
            }
        } else {
            motionBitmaps = emptyList()
        }
    }

    LaunchedEffect(playMotionLive, motionBitmaps.size) {
        if (playMotionLive && motionBitmaps.size >= 2) {
            var idx = 0
            while (true) {
                motionFrameIndex = idx % motionBitmaps.size
                idx++
                delay(180L)
            }
        }
    }

    val isEjecting = ejectProgress.value < 0.99f
    val isDeveloping = developProgress.value < 0.97f
    val ledPulse = if (isEjecting || isDeveloping) {
        val infiniteTransition = rememberInfiniteTransition(label = "printerLed")
        val anim by infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(360, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ledPulse"
        )
        anim
    } else 1f
    val rollerSweep = if (isEjecting) {
        val infiniteTransition = rememberInfiniteTransition(label = "printerRoller")
        val anim by infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 2f,
            animationSpec = infiniteRepeatable(
                animation = tween(1050, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rollerSweep"
        )
        anim
    } else 0f

    LaunchedEffect(state.originalPath, replaySeed) {
        val isReplay = replaySeed > 0
        ejectProgress.snapTo(if (isReplay) 0f else 0.18f)
        settleDrop.snapTo(0f)
        swayAngle.snapTo(0f)
        developProgress.snapTo(if (isReplay) 0f else 0.34f)
        tiltX.snapTo(0f)
        tiltY.snapTo(0f)

        // Phase 1: Mechanical roller feed with rhythmic haptics + audio
        MemoriesssSoundEngine.playPrintEjectWhir(printSoundEnabled, printSoundStyle)
        val motorHaptics = launch {
            repeat(if (isReplay) 9 else 4) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                delay(if (isReplay) 245L else 190L)
            }
        }

        if (isReplay) {
            ejectProgress.animateTo(0.28f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
            ejectProgress.animateTo(0.72f, tween(durationMillis = 880, easing = LinearEasing))
            ejectProgress.animateTo(1.0f, tween(durationMillis = 740, easing = LinearOutSlowInEasing))
        } else {
            // Snappy ejection so the user sees their captured photo right away
            ejectProgress.animateTo(1.0f, tween(durationMillis = 820, easing = FastOutSlowInEasing))
        }
        motorHaptics.cancel()
        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)

        // Phase 2: Cushioned tear-off drop & silky damped pendulum sway
        launch {
            settleDrop.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 175f))
        }
        launch {
            swayAngle.animateTo(if (isReplay) 2.8f else 1.8f, spring(dampingRatio = 0.72f, stiffness = 155f))
            swayAngle.animateTo(if (isReplay) -1.5f else -0.9f, spring(dampingRatio = 0.74f, stiffness = 145f))
            swayAngle.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 150f))
        }

        // Phase 3: Crisp chemical reveal (fast on capture so photo is clear immediately; dramatic on Replay)
        developProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = if (isReplay) 4200 else 1250, easing = LinearOutSlowInEasing)
        )
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        MemoriesssSoundEngine.playPrintReadyChime(printSoundEnabled, printSoundStyle)
    }

    // Begin faint latent image reveal mid-ejection for authentic instant-film feel
    LaunchedEffect(ejectProgress.value > 0.42f, replaySeed) {
        if (ejectProgress.value > 0.42f && developProgress.value < 0.35f) {
            developProgress.animateTo(
                targetValue = 0.42f,
                animationSpec = tween(durationMillis = 520, easing = LinearOutSlowInEasing)
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun resolveCityAndAttach() {
        runCatching {
            LocationServices.getFusedLocationProviderClient(context).lastLocation
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        val city = runCatching {
                            @Suppress("DEPRECATION")
                            Geocoder(context, Locale.getDefault())
                                .getFromLocation(loc.latitude, loc.longitude, 1)
                                ?.firstOrNull()
                                ?.let { it.locality ?: it.subAdminArea ?: it.countryName }
                        }.getOrNull()
                        if (!city.isNullOrBlank()) onUpdateLocation(city)
                    }
                }
        }
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) resolveCityAndAttach()
    }

    val frame = FrameStyle.fromId(state.adjustments.frameStyleId)
    val frameColor = Color(frame.borderHex)
    val textColor = Color(frame.textHex)
    val previewBmp = state.processedPreview ?: state.sourceBitmap
    val activeDisplayBmp = if (playMotionLive && !isDeveloping && motionBitmaps.size >= 2) {
        motionBitmaps[motionFrameIndex.coerceIn(0, motionBitmaps.lastIndex)]
    } else {
        previewBmp
    }
    val printerAccent = Color(printerEffectStyle.accentHex)
    val statusLedColor by animateColorAsState(
        targetValue = when {
            isEjecting -> printerAccent
            isDeveloping -> printerAccent.copy(alpha = 0.85f)
            else -> Color(0xFF39C679)
        },
        animationSpec = MemoriesssMotion.effectsFast(),
        label = "ledColor"
    )
    val phaseLabel = when {
        isEjecting -> "Ejecting · ${printerEffectStyle.label}…"
        developProgress.value < 0.4f -> "Exposing emulsion…"
        developProgress.value < 0.85f -> "Colors emerging…"
        isDeveloping -> "Finalizing tone…"
        else -> "${state.captureMode.badge} Ready!"
    }
    val overallProgress = (ejectProgress.value * 0.35f + developProgress.value * 0.65f).coerceIn(0f, 1f)

    // Live chemical color matrix driven smoothly by developProgress (0 -> 1)
    val liveDevMatrix = remember(developProgress.value) {
        val d = developProgress.value.coerceIn(0f, 1f)
        val sat = 0.08f + 0.92f * d
        val contrast = 0.56f + 0.44f * d
        val lift = (1f - d) * 42f
        ColorMatrix().apply {
            setToSaturation(sat)
            val cMat = ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, (-0.5f * contrast + 0.5f) * 255f * (1f - d) + lift * 0.7f,
                    0f, contrast, 0f, 0f, (-0.5f * contrast + 0.5f) * 255f * (1f - d) + lift * 0.9f,
                    0f, 0f, contrast, 0f, (-0.5f * contrast + 0.5f) * 255f * (1f - d) + lift * 1.1f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            timesAssign(cMat)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top expressive header (weight(1f) guarantees zero crowding/overlap on narrow phones)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDiscard, modifier = Modifier.testTag("develop_discard_button")) {
                    Icon(Icons.Outlined.Close, contentDescription = "Discard photo")
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isDeveloping) "Tap print to reveal or zoom" else "Tap photo to zoom · edit later",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showZoomInspector = true },
                        modifier = Modifier.testTag("develop_zoom_button")
                    ) {
                        Icon(Icons.Outlined.ZoomIn, contentDescription = "Inspect & Zoom photo")
                    }
                    IconButton(
                        onClick = { replaySeed++ },
                        modifier = Modifier.testTag("develop_replay_button")
                    ) {
                        Icon(Icons.Outlined.Replay, contentDescription = "Replay print ejection")
                    }
                }
            }

            // M3 Expressive Wavy Progress bar
            ExpressiveWavyProgress(
                progress = overallProgress,
                activeColor = statusLedColor,
                trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(vertical = 6.dp)
            )

            Spacer(Modifier.height(6.dp))

            // REALISTIC CAMERA PRINTER HEAD / EJECTION CHUTE
            Surface(
                color = Color(0xFF1D1D1F),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(statusLedColor.copy(alpha = if (isEjecting || isDeveloping) ledPulse else 1f))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isEjecting -> "MOTOR FEED"
                                    isDeveloping -> "EXPOSING"
                                    else -> "READY"
                                },
                                color = Color.White.copy(alpha = 0.78f),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                letterSpacing = 1.2.sp
                            )
                        }
                        Text(
                            text = "${printerEffectStyle.label.uppercase()} · ${FilmFilters.byId(state.adjustments.filterId).stockLabel}",
                            color = printerAccent,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.7.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    // Dark mechanical exit slit with printer-effect colored roller sweep during feed
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(Color(0xFF060607))
                            .border(0.9.dp, printerAccent.copy(alpha = 0.35f), RoundedCornerShape(50.dp))
                    ) {
                        if (isEjecting || isDeveloping) {
                            val beamBrush = when (printerEffectStyle) {
                                PrinterEffectStyle.PRISM_LAB -> Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        (rollerSweep - 0.32f).coerceIn(0f, 1f) to Color.Transparent,
                                        (rollerSweep - 0.12f).coerceIn(0f, 1f) to Color(0xFF38BDF8).copy(alpha = 0.50f),
                                        rollerSweep.coerceIn(0f, 1f) to Color(0xFF7B61FF).copy(alpha = 0.72f),
                                        (rollerSweep + 0.14f).coerceIn(0f, 1f) to Color(0xFFFF6B9D).copy(alpha = 0.50f),
                                        (rollerSweep + 0.32f).coerceIn(0f, 1f) to Color.Transparent
                                    )
                                )
                                PrinterEffectStyle.HOLO_FOIL -> Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        (rollerSweep - 0.35f).coerceIn(0f, 1f) to Color.Transparent,
                                        (rollerSweep - 0.14f).coerceIn(0f, 1f) to Color(0xFF2EE6D6).copy(alpha = 0.65f),
                                        rollerSweep.coerceIn(0f, 1f) to Color(0xFFFDF07D).copy(alpha = 0.80f),
                                        (rollerSweep + 0.16f).coerceIn(0f, 1f) to Color(0xFFFF7AD9).copy(alpha = 0.60f),
                                        (rollerSweep + 0.35f).coerceIn(0f, 1f) to Color.Transparent
                                    )
                                )
                                PrinterEffectStyle.CYBER_LASER -> Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        (rollerSweep - 0.24f).coerceIn(0f, 1f) to Color.Transparent,
                                        (rollerSweep - 0.06f).coerceIn(0f, 1f) to Color(0xFF00F0FF).copy(alpha = 0.75f),
                                        rollerSweep.coerceIn(0f, 1f) to Color(0xFFFF3D9A).copy(alpha = 0.90f),
                                        (rollerSweep + 0.24f).coerceIn(0f, 1f) to Color.Transparent
                                    )
                                )
                                PrinterEffectStyle.VAPOR_GLOW -> Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        (rollerSweep - 0.34f).coerceIn(0f, 1f) to Color.Transparent,
                                        (rollerSweep - 0.10f).coerceIn(0f, 1f) to Color(0xFFA78BFA).copy(alpha = 0.70f),
                                        (rollerSweep + 0.10f).coerceIn(0f, 1f) to Color(0xFF38F9D7).copy(alpha = 0.60f),
                                        (rollerSweep + 0.34f).coerceIn(0f, 1f) to Color.Transparent
                                    )
                                )
                                else -> Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        (rollerSweep - 0.25f).coerceIn(0f, 1f) to Color.Transparent,
                                        rollerSweep.coerceIn(0f, 1f) to printerAccent.copy(alpha = 0.62f),
                                        (rollerSweep + 0.25f).coerceIn(0f, 1f) to Color.Transparent
                                    )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(beamBrush)
                            )
                        }
                    }
                }
            }

            // Top-clipped print chute: photo emerges out of the slot WITHOUT clipping left/right shadows!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        clipRect(
                            left = -300f,
                            top = 0f,
                            right = size.width + 300f,
                            bottom = size.height + 300f
                        ) {
                            this@drawWithContent.drawContent()
                        }
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                // Soft inner slot cast shadow right under the exit lip
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(14.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent)
                            )
                        )
                )

                val dropOffsetPx = with(density) { 16.dp.toPx() * settleDrop.value }
                val feedTranslationY = -(1f - ejectProgress.value) * (cardHeightPx + 40f) + dropOffsetPx

                // Ejecting Polaroid Card with interactive 3D tilt + glossy sheen (single smooth shadow!)
                Box(
                    modifier = Modifier
                        .padding(top = 0.dp, bottom = 24.dp)
                        .fillMaxWidth(0.84f)
                        .onSizeChanged { if (it.height > 200) cardHeightPx = it.height.toFloat() }
                        .graphicsLayer {
                            translationY = feedTranslationY
                            rotationZ = swayAngle.value + (1f - ejectProgress.value) * -0.8f
                            rotationX = tiltX.value
                            rotationY = tiltY.value
                            cameraDistance = 12f * density.density
                            shape = RoundedCornerShape(14.dp)
                            clip = true
                            shadowElevation = with(density) { (10.dp + 10.dp * settleDrop.value).toPx() }
                        }
                        .background(frameColor)
                        .then(
                            when (frame) {
                                FrameStyle.GOLDEN_FOIL -> Modifier.border(
                                    width = 3.dp,
                                    brush = Brush.linearGradient(
                                        listOf(Color(0xFFB8892E), Color(0xFFF5DF98), Color(0xFFC7983E))
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                FrameStyle.POSTAGE_STAMP -> Modifier.border(
                                    width = 2.dp,
                                    color = Color(0xFF8E8272),
                                    shape = RoundedCornerShape(4.dp)
                                )
                                else -> Modifier
                            }
                        )
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    scope.launch { tiltX.animateTo(0f, MemoriesssMotion.spatialDefault()) }
                                    scope.launch { tiltY.animateTo(0f, MemoriesssMotion.spatialDefault()) }
                                },
                                onDragCancel = {
                                    scope.launch { tiltX.animateTo(0f, MemoriesssMotion.spatialDefault()) }
                                    scope.launch { tiltY.animateTo(0f, MemoriesssMotion.spatialDefault()) }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val speed = abs(dragAmount.x) + abs(dragAmount.y)
                                    scope.launch {
                                        tiltY.snapTo((tiltY.value + dragAmount.x * 0.14f).coerceIn(-16f, 16f))
                                        tiltX.snapTo((tiltX.value - dragAmount.y * 0.14f).coerceIn(-16f, 16f))
                                        // "Wave/shake to develop faster" physics!
                                        if (speed > 10f && developProgress.value < 0.99f) {
                                            developProgress.snapTo((developProgress.value + 0.025f).coerceAtMost(1f))
                                            if (developProgress.value >= 0.99f) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                            }
                                        }
                                    }
                                }
                            )
                        }
                        .clickable {
                            if (developProgress.value < 0.90f) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                scope.launch {
                                    developProgress.animateTo(
                                        1f,
                                        tween(280, easing = LinearOutSlowInEasing)
                                    )
                                }
                            } else {
                                showZoomInspector = true
                            }
                        }
                        .padding(
                            start = if (frame.isBorderless) 0.dp else 14.dp,
                            end = if (frame.isBorderless) 0.dp else 14.dp,
                            top = if (frame.isBorderless) 0.dp else 14.dp,
                            bottom = if (frame.isBorderless) 0.dp else 20.dp
                        )
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(
                                    when {
                                        frame.isWide -> 4f / 3f
                                        frame.isMini -> 3f / 4f
                                        frame.isBorderless -> state.aspectRatioValue.coerceIn(0.45f, 2.2f)
                                        else -> state.aspectRatioValue.coerceIn(0.65f, 1.55f)
                                    }
                                )
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF142124))
                        ) {
                            Image(
                                bitmap = activeDisplayBmp.asImageBitmap(),
                                contentDescription = "Developing instant photo",
                                contentScale = ContentScale.Crop,
                                colorFilter = ColorFilter.colorMatrix(liveDevMatrix),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(0.14f + 0.86f * developProgress.value)
                            )

                            // Motioncore live photo toggle pill when multi-frame burst was captured
                            if (state.motionFramePaths.size >= 2) {
                                Surface(
                                    onClick = { playMotionLive = !playMotionLive },
                                    shape = CircleShape,
                                    color = Color(0xFF18191E),
                                    border = BorderStroke(1.dp, if (playMotionLive) Color(0xFF60D394) else Color(0xFF5A5F6D)),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (playMotionLive) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                            contentDescription = "Toggle Motioncore playback",
                                            tint = if (playMotionLive) Color(0xFF60D394) else Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (playMotionLive) "MOTIONCORE" else "LIVE OFF",
                                            color = Color.White,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Organic radial developing chemistry cloud (tinted by selected PrinterEffectStyle!)
                            val fog = (1f - developProgress.value).coerceIn(0f, 1f)
                            if (fog > 0.01f) {
                                val chemistryTint = when (printerEffectStyle) {
                                    PrinterEffectStyle.INSTANT_ROLLER -> Color(0xFF28464B)
                                    PrinterEffectStyle.THERMAL_MATRIX -> Color(0xFF1B3A2E)
                                    PrinterEffectStyle.DARKROOM_BATH -> Color(0xFF4B181C)
                                    PrinterEffectStyle.PRISM_LAB -> Color(0xFF2D2352)
                                    PrinterEffectStyle.RETRO_PLOTTER -> Color(0xFF153048)
                                    PrinterEffectStyle.HOLO_FOIL -> Color(0xFF143D42)
                                    PrinterEffectStyle.CYBER_LASER -> Color(0xFF381034)
                                    PrinterEffectStyle.VAPOR_GLOW -> Color(0xFF261C47)
                                }
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val radius = size.maxDimension * (0.28f + 0.95f * developProgress.value)
                                    drawRect(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                chemistryTint.copy(alpha = fog * 0.62f),
                                                chemistryTint.copy(alpha = fog * 0.85f),
                                                Color(0xFF0E1B1E).copy(alpha = fog * 0.95f)
                                            ),
                                            center = Offset(size.width * 0.5f, size.height * 0.48f),
                                            radius = radius
                                        )
                                    )
                                    when (printerEffectStyle) {
                                        PrinterEffectStyle.HOLO_FOIL -> {
                                            drawRect(
                                                brush = Brush.linearGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        Color(0xFF2EE6D6).copy(alpha = fog * 0.30f),
                                                        Color(0xFFFDF07D).copy(alpha = fog * 0.28f),
                                                        Color(0xFFFF7AD9).copy(alpha = fog * 0.30f),
                                                        Color.Transparent
                                                    ),
                                                    start = Offset(size.width * (rollerSweep - 0.3f), 0f),
                                                    end = Offset(size.width * (rollerSweep + 0.45f), size.height)
                                                )
                                            )
                                        }
                                        PrinterEffectStyle.CYBER_LASER -> {
                                            val laserY = size.height * (1f - developProgress.value * 0.94f)
                                            val laserX = size.width * rollerSweep
                                            drawLine(
                                                color = Color(0xFFFF3D9A).copy(alpha = fog * 0.85f),
                                                start = Offset(0f, laserY),
                                                end = Offset(size.width, laserY),
                                                strokeWidth = 3.5f
                                            )
                                            drawLine(
                                                color = Color(0xFF00F0FF).copy(alpha = fog * 0.55f),
                                                start = Offset(laserX, 0f),
                                                end = Offset(laserX, size.height),
                                                strokeWidth = 2f
                                            )
                                            drawCircle(
                                                color = Color.White.copy(alpha = fog * 0.80f),
                                                radius = 6f,
                                                center = Offset(laserX, laserY)
                                            )
                                        }
                                        PrinterEffectStyle.VAPOR_GLOW -> {
                                            drawRect(
                                                brush = Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color(0xFFA78BFA).copy(alpha = fog * 0.35f),
                                                        Color(0xFF38F9D7).copy(alpha = fog * 0.22f),
                                                        Color(0xFFFF6B9D).copy(alpha = fog * 0.32f)
                                                    )
                                                )
                                            )
                                        }
                                        PrinterEffectStyle.RETRO_PLOTTER, PrinterEffectStyle.THERMAL_MATRIX -> {
                                            drawRect(
                                                brush = Brush.linearGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        printerAccent.copy(alpha = fog * 0.24f),
                                                        Color.Transparent
                                                    ),
                                                    start = Offset(0f, size.height * (1f - developProgress.value)),
                                                    end = Offset(size.width, size.height * (1f - developProgress.value + 0.35f))
                                                )
                                            )
                                            val scanY = size.height * (1f - developProgress.value * 0.9f)
                                            drawLine(
                                                color = printerAccent.copy(alpha = fog * 0.75f),
                                                start = Offset(0f, scanY),
                                                end = Offset(size.width, scanY),
                                                strokeWidth = 3f
                                            )
                                        }
                                        else -> {
                                            drawRect(
                                                brush = Brush.linearGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        printerAccent.copy(alpha = fog * 0.26f),
                                                        Color.Transparent
                                                    ),
                                                    start = Offset(0f, size.height * (1f - developProgress.value)),
                                                    end = Offset(size.width, size.height * (1f - developProgress.value + 0.35f))
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            // Subtle nostalgic film grain texture (normalized points cached once)
                            if (state.adjustments.grain > 0.05f || FilmFilters.byId(state.adjustments.filterId).grain > 0.1f) {
                                val grainFractions = remember {
                                    val rng = Random(17)
                                    List(110) { rng.nextFloat() to rng.nextFloat() }
                                }
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    grainFractions.forEach { (fx, fy) ->
                                        drawCircle(
                                            color = Color.White.copy(alpha = 0.08f),
                                            radius = 1.4f,
                                            center = Offset(fx * size.width, fy * size.height)
                                        )
                                    }
                                }
                            }

                            // Moving glossy photo sheen driven by interactive 3D tilt!
                            val sheenPos = 0.5f + (tiltY.value / 32f) - (tiltX.value / 40f)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colorStops = arrayOf(
                                                (sheenPos - 0.32f).coerceIn(0f, 1f) to Color.Transparent,
                                                sheenPos.coerceIn(0f, 1f) to Color.White.copy(alpha = 0.14f + abs(tiltY.value) * 0.01f),
                                                (sheenPos + 0.32f).coerceIn(0f, 1f) to Color.Transparent
                                            )
                                        )
                                    )
                            )

                            // Amber digital date stamp preview
                            if (state.adjustments.showDateStamp && state.adjustments.useAmberFilmDate) {
                                Text(
                                    text = "'${state.dateLabel.takeLast(8).replace("-", " ")}",
                                    color = Color(0xFFFF9E3D),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                )
                            }

                            // Instant Tap-to-Zoom pill right on captured photo
                            Surface(
                                onClick = { showZoomInspector = true },
                                shape = CircleShape,
                                color = Color(0xFF18191E),
                                border = BorderStroke(1.dp, Color(0xFF494D58)),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.ZoomIn,
                                        contentDescription = "Zoom captured photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Zoom",
                                        color = Color.White,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (!frame.isBorderless) {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = state.adjustments.caption.ifBlank { "Write a memory…" },
                                color = textColor.copy(alpha = if (state.adjustments.caption.isBlank()) 0.35f else 0.95f),
                                fontFamily = CaveatFontFamily,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                            Spacer(Modifier.height(4.dp))
                            val meta = buildList {
                                if (state.adjustments.showDateStamp && !state.adjustments.useAmberFilmDate) add(state.dateLabel)
                                if (state.locationLabel.isNotBlank()) add(state.locationLabel)
                            }.joinToString("  ·  ")
                            if (meta.isNotEmpty()) {
                                Text(
                                    text = meta,
                                    color = textColor.copy(alpha = 0.56f),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Handwritten Caption input
            OutlinedTextField(
                value = state.adjustments.caption,
                onValueChange = { txt -> onUpdateAdjustments { it.copy(caption = txt.take(64)) } },
                label = { Text("Handwritten caption") },
                placeholder = { Text("Sunday morning coffee…") },
                singleLine = true,
                shape = RoundedCornerShape(styleSpec.cardCorner * 0.72f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("develop_caption_input")
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "INSTANT BORDER",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(Modifier.height(8.dp))
            val orderedFrames = remember {
                listOf(FrameStyle.BORDERLESS) + FrameStyle.entries.filter { it != FrameStyle.BORDERLESS }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(orderedFrames, key = { it.id }) { style ->
                    val selected = style.id == state.adjustments.frameStyleId
                    Surface(
                        onClick = {
                            onUpdateAdjustments { it.copy(frameStyleId = style.id) }
                            exportWithoutFrame = style.isBorderless
                        },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (style.isBorderless) Color.Transparent else Color(style.borderHex))
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = if (style.isBorderless) "No Frame" else style.label,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            val chipColors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                labelColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
            val chipBorder = androidx.compose.material3.FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = false,
                borderColor = MaterialTheme.colorScheme.outlineVariant,
                selectedBorderColor = MaterialTheme.colorScheme.primary,
                borderWidth = 1.dp,
                selectedBorderWidth = 1.5.dp
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = false,
                        shape = CircleShape,
                        colors = chipColors,
                        border = chipBorder,
                        onClick = { showZoomInspector = true },
                        label = { Text("Inspect & Zoom") },
                        leadingIcon = { Icon(Icons.Outlined.ZoomIn, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                item {
                    FilterChip(
                        selected = state.adjustments.hasManualCrop || state.adjustments.rotationSteps != 0,
                        shape = CircleShape,
                        colors = chipColors,
                        border = androidx.compose.material3.FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.adjustments.hasManualCrop || state.adjustments.rotationSteps != 0,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        onClick = { showManualCropDialog = true },
                        label = { Text("Crop / Rotate") },
                        leadingIcon = { Icon(Icons.Outlined.CropRotate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("develop_manual_crop_chip")
                    )
                }
                item {
                    val activeLeak = LightLeakStyle.fromId(state.adjustments.lightLeakStyleId)
                    val activeVig = VignetteStyle.fromId(state.adjustments.vignetteStyleId)
                    val activeDust = DustStyle.fromId(state.adjustments.dustStyleId)
                    val hasFx = activeLeak != LightLeakStyle.NONE || state.adjustments.vignette > 0.05f || activeDust != DustStyle.NONE
                    FilterChip(
                        selected = showEffectsDrawer || hasFx,
                        shape = CircleShape,
                        colors = chipColors,
                        border = androidx.compose.material3.FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = showEffectsDrawer || hasFx,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        onClick = { showEffectsDrawer = !showEffectsDrawer },
                        label = { Text("FX · Leaks · Printer") },
                        leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                item {
                    FilterChip(
                        selected = state.adjustments.showDateStamp,
                        shape = CircleShape,
                        colors = chipColors,
                        border = androidx.compose.material3.FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.adjustments.showDateStamp,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        onClick = {
                            onUpdateAdjustments {
                                if (!it.showDateStamp) it.copy(showDateStamp = true, useAmberFilmDate = false)
                                else if (!it.useAmberFilmDate) it.copy(useAmberFilmDate = true)
                                else it.copy(showDateStamp = false, useAmberFilmDate = false)
                            }
                        },
                        label = {
                            Text(
                                when {
                                    !state.adjustments.showDateStamp -> "Date Off"
                                    state.adjustments.useAmberFilmDate -> "Amber Date"
                                    else -> "Date Label"
                                }
                            )
                        },
                        leadingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                item {
                    FilterChip(
                        selected = state.locationLabel.isNotBlank(),
                        shape = CircleShape,
                        colors = chipColors,
                        border = chipBorder,
                        onClick = {
                            if (state.locationLabel.isNotBlank()) {
                                onUpdateLocation("")
                            } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                                == PackageManager.PERMISSION_GRANTED
                            ) {
                                resolveCityAndAttach()
                            } else {
                                locationPermLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        },
                        label = { Text(state.locationLabel.ifBlank { "Add Location" }) },
                        leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            // Expandable Effects Drawer: Optical Light Leaks (14), Vignette (6), Dust (6), Printer Effects (5)
            AnimatedVisibility(visible = showEffectsDrawer) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val fxTabs = listOf(
                                "Leaks (${LightLeakStyle.entries.size - 1})",
                                "Vignette (${VignetteStyle.entries.size})",
                                "Dust (${DustStyle.entries.size})",
                                "Printer (${PrinterEffectStyle.entries.size})"
                            )
                            items(fxTabs.size) { idx ->
                                val active = effectsDrawerTab == idx
                                Surface(
                                    onClick = { effectsDrawerTab = idx },
                                    shape = CircleShape,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                        Text(
                                            fxTabs[idx],
                                            maxLines = 1,
                                            softWrap = false,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        when (effectsDrawerTab) {
                            0 -> {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(LightLeakStyle.entries, key = { it.id }) { leak ->
                                        val selected = state.adjustments.lightLeakStyleId == leak.id
                                        Surface(
                                            onClick = { onUpdateAdjustments { it.copy(lightLeakStyleId = leak.id) } },
                                            shape = CircleShape,
                                            tonalElevation = 0.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(leak.previewHex))
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    leak.label,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }
                                }
                                if (state.adjustments.lightLeakStyleId != LightLeakStyle.NONE.id) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Strength", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(62.dp))
                                        Slider(
                                            value = state.adjustments.lightLeakIntensity,
                                            onValueChange = { v -> onUpdateAdjustments { it.copy(lightLeakIntensity = v) } },
                                            valueRange = 0.1f..1f,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            "${(state.adjustments.lightLeakIntensity * 100).toInt()}%",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 11.sp,
                                            modifier = Modifier.width(38.dp),
                                            textAlign = TextAlign.End
                                        )
                                    }
                                }
                            }
                            1 -> {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(VignetteStyle.entries, key = { it.id }) { vStyle ->
                                        val selected = state.adjustments.vignetteStyleId == vStyle.id
                                        Surface(
                                            onClick = {
                                                onUpdateAdjustments {
                                                    val nextAmount = if (it.vignette < 0.25f) 0.48f else it.vignette
                                                    it.copy(vignetteStyleId = vStyle.id, vignette = nextAmount)
                                                }
                                            },
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                                Text(
                                                    vStyle.label,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Vignette", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(62.dp))
                                    Slider(
                                        value = state.adjustments.vignette,
                                        onValueChange = { v -> onUpdateAdjustments { it.copy(vignette = v) } },
                                        valueRange = 0f..1f,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${(state.adjustments.vignette * 100).toInt()}%",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        modifier = Modifier.width(38.dp),
                                        textAlign = TextAlign.End
                                    )
                                }
                            }
                            2 -> {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(DustStyle.entries, key = { it.id }) { dust ->
                                        val selected = state.adjustments.dustStyleId == dust.id
                                        Surface(
                                            onClick = {
                                                onUpdateAdjustments {
                                                    it.copy(
                                                        dustStyleId = dust.id,
                                                        showDustOverlay = dust != DustStyle.NONE
                                                    )
                                                }
                                            },
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                                Text(
                                                    dust.label,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(PrinterEffectStyle.entries, key = { it.id }) { pEffect ->
                                        val selected = printerEffectStyle == pEffect
                                        Surface(
                                            onClick = {
                                                onSelectPrinterEffect(pEffect)
                                                replaySeed++
                                            },
                                            shape = CircleShape,
                                            color = if (selected) Color(pEffect.accentHex) else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, Color(pEffect.accentHex)),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Print,
                                                    contentDescription = null,
                                                    tint = if (selected) Color.Black else Color(pEffect.accentHex),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    pEffect.label,
                                                    color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Also save to device Gallery", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (state.motionFramePaths.size >= 2) {
                                    "Saves genuine MotionCore Live Photo (JPEG+MP4) to Pictures/Memoriesss"
                                } else {
                                    "Saves a copy in Pictures/Memoriesss"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = alsoExportToGallery,
                            onCheckedChange = { alsoExportToGallery = it }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Export without frame", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Save clean full photo with no Polaroid border",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = exportWithoutFrame,
                            onCheckedChange = { exportWithoutFrame = it }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Direct Social Share quick row — pure filled M3 Expressive pills (zero double border!)
            Text(
                text = "QUICK SHARE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(SocialPlatform.entries, key = { it.name }) { platform ->
                    Surface(
                        onClick = { if (!state.isSaving) onSave(alsoExportToGallery, true, false, platform, exportWithoutFrame) },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("develop_share_${platform.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                platform.label,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Expressive Morphing View / Edit / Share / Save Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpressiveMorphButton(
                    onClick = { onSave(alsoExportToGallery, false, true, null, false) },
                    enabled = !state.isSaving,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("develop_open_studio_button")
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Edit", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                ExpressiveMorphButton(
                    onClick = { onSave(alsoExportToGallery, true, false, SocialPlatform.SYSTEM, exportWithoutFrame) },
                    enabled = !state.isSaving,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("develop_share_button")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Share", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                ExpressiveMorphButton(
                    onClick = { onSave(alsoExportToGallery, false, false, null, exportWithoutFrame) },
                    enabled = !state.isSaving,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .weight(1.45f)
                        .height(54.dp)
                        .testTag("develop_save_button")
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when {
                            state.isSaving -> "Saving…"
                            exportWithoutFrame -> "Save Clean"
                            state.motionFramePaths.size >= 2 -> "Save Live"
                            else -> "Save"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        if (showZoomInspector) {
            PostCaptureZoomDialog(
                editedBitmap = previewBmp,
                originalBitmap = state.sourceBitmap,
                motionBitmaps = motionBitmaps,
                onEditInStudio = {
                    showZoomInspector = false
                    onSave(alsoExportToGallery, false, true, null, false)
                },
                onDismiss = { showZoomInspector = false }
            )
        }

        if (showManualCropDialog) {
            ManualCropEditorDialog(
                sourceBitmap = state.sourceBitmap,
                initialAdjustments = state.adjustments,
                onApply = { l, t, r, b, rot ->
                    onUpdateAdjustments {
                        it.copy(
                            cropLeft = l,
                            cropTop = t,
                            cropRight = r,
                            cropBottom = b,
                            rotationSteps = rot,
                            cropAspectRatio = 0f
                        )
                    }
                    showManualCropDialog = false
                },
                onDismiss = { showManualCropDialog = false }
            )
        }
    }
}

@Composable
fun PostCaptureZoomDialog(
    editedBitmap: Bitmap,
    originalBitmap: Bitmap?,
    motionBitmaps: List<Bitmap> = emptyList(),
    onEditInStudio: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var showRawOriginal by remember { mutableStateOf(false) }
    var playLive by remember { mutableStateOf(motionBitmaps.size >= 2) }
    var frameIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(playLive, motionBitmaps.size) {
        if (playLive && motionBitmaps.size >= 2) {
            var idx = 0
            while (true) {
                frameIdx = idx % motionBitmaps.size
                idx++
                delay(180L)
            }
        }
    }

    val activeBmp = when {
        showRawOriginal && originalBitmap != null -> originalBitmap
        playLive && motionBitmaps.size >= 2 -> motionBitmaps[frameIdx % motionBitmaps.size]
        else -> editedBitmap
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF08090B))
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Image(
                bitmap = activeBmp.asImageBitmap(),
                contentDescription = "Pinch-to-zoom photo inspector",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 6f)
                            scale = newScale
                            offset = if (newScale > 1.02f) offset + pan else Offset.Zero
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.6f
                                }
                            }
                        )
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF18191E),
                    border = BorderStroke(1.dp, Color(0xFF494D58))
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f× INSPECT", scale),
                        color = Color.White,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (originalBitmap != null) {
                        Surface(
                            onClick = { showRawOriginal = !showRawOriginal },
                            shape = CircleShape,
                            color = Color(0xFF18191E),
                            border = BorderStroke(1.dp, Color(0xFF494D58)),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = if (showRawOriginal) "Original" else "Edited",
                                color = Color.White,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF18191E))
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close zoom view", tint = Color.White)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (motionBitmaps.size >= 2) {
                    Surface(
                        onClick = { playLive = !playLive },
                        shape = CircleShape,
                        color = if (playLive) Color(0xFF60D394) else Color(0xFF18191E),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = if (playLive) "LIVE" else "STILL",
                            color = if (playLive) Color.Black else Color.White,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
                listOf(1f, 2f, 4f, 6f).forEach { z ->
                    val active = abs(scale - z) < 0.25f
                    Surface(
                        onClick = {
                            scale = z
                            if (z <= 1f) offset = Offset.Zero
                        },
                        shape = CircleShape,
                        color = if (active) Color(0xFFE6A24C) else Color(0xFF18191E),
                        border = BorderStroke(1.dp, Color(0xFF494D58)),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = "${z.toInt()}×",
                            color = if (active) Color.Black else Color.White,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                        )
                    }
                }
                if (onEditInStudio != null) {
                    Surface(
                        onClick = onEditInStudio,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "Edit in Studio",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Edit",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ManualCropEditorDialog(
    sourceBitmap: Bitmap,
    initialAdjustments: PhotoAdjustments,
    onApply: (left: Float, top: Float, right: Float, bottom: Float, rotationSteps: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var left by remember { mutableFloatStateOf(initialAdjustments.cropLeft) }
    var top by remember { mutableFloatStateOf(initialAdjustments.cropTop) }
    var right by remember { mutableFloatStateOf(initialAdjustments.cropRight) }
    var bottom by remember { mutableFloatStateOf(initialAdjustments.cropBottom) }
    var rotationSteps by remember { mutableIntStateOf(initialAdjustments.rotationSteps) }

    val bmpRatio = remember(sourceBitmap, rotationSteps) {
        val w = sourceBitmap.width.coerceAtLeast(1).toFloat()
        val h = sourceBitmap.height.coerceAtLeast(1).toFloat()
        if (rotationSteps % 2 == 1) (h / w).coerceIn(0.45f, 2.2f) else (w / h).coerceIn(0.45f, 2.2f)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF0E1013),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Cancel crop", tint = Color.White)
                    }
                    Text(
                        text = "Manual Crop & Frame",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = {
                            left = 0f; top = 0f; right = 1f; bottom = 1f; rotationSteps = 0
                        }
                    ) {
                        Text("Reset", color = Color(0xFFE6A24C))
                    }
                }

                // Interactive crop canvas with draggable edge/corner handles
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .aspectRatio(bmpRatio)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Image(
                            bitmap = sourceBitmap.asImageBitmap(),
                            contentDescription = "Manual crop preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = (rotationSteps % 4) * 90f }
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    var activeDragMode = 0 // 0=move, 1=TL, 2=TR, 3=BL, 4=BR, 5=L, 6=R, 7=T, 8=B
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val nx = (start.x / size.width).coerceIn(0f, 1f)
                                            val ny = (start.y / size.height).coerceIn(0f, 1f)
                                            val th = 0.08f
                                            activeDragMode = when {
                                                abs(nx - left) < th && abs(ny - top) < th -> 1
                                                abs(nx - right) < th && abs(ny - top) < th -> 2
                                                abs(nx - left) < th && abs(ny - bottom) < th -> 3
                                                abs(nx - right) < th && abs(ny - bottom) < th -> 4
                                                abs(nx - left) < th -> 5
                                                abs(nx - right) < th -> 6
                                                abs(ny - top) < th -> 7
                                                abs(ny - bottom) < th -> 8
                                                else -> 0
                                            }
                                        },
                                        onDrag = { change, drag ->
                                            change.consume()
                                            val dx = drag.x / size.width
                                            val dy = drag.y / size.height
                                            val minSpan = 0.16f
                                            when (activeDragMode) {
                                                1 -> {
                                                    left = (left + dx).coerceIn(0f, right - minSpan)
                                                    top = (top + dy).coerceIn(0f, bottom - minSpan)
                                                }
                                                2 -> {
                                                    right = (right + dx).coerceIn(left + minSpan, 1f)
                                                    top = (top + dy).coerceIn(0f, bottom - minSpan)
                                                }
                                                3 -> {
                                                    left = (left + dx).coerceIn(0f, right - minSpan)
                                                    bottom = (bottom + dy).coerceIn(top + minSpan, 1f)
                                                }
                                                4 -> {
                                                    right = (right + dx).coerceIn(left + minSpan, 1f)
                                                    bottom = (bottom + dy).coerceIn(top + minSpan, 1f)
                                                }
                                                5 -> left = (left + dx).coerceIn(0f, right - minSpan)
                                                6 -> right = (right + dx).coerceIn(left + minSpan, 1f)
                                                7 -> top = (top + dy).coerceIn(0f, bottom - minSpan)
                                                8 -> bottom = (bottom + dy).coerceIn(top + minSpan, 1f)
                                                else -> {
                                                    val w = right - left
                                                    val h = bottom - top
                                                    val nl = (left + dx).coerceIn(0f, 1f - w)
                                                    val nt = (top + dy).coerceIn(0f, 1f - h)
                                                    left = nl
                                                    right = nl + w
                                                    top = nt
                                                    bottom = nt + h
                                                }
                                            }
                                        }
                                    )
                                }
                        ) {
                            val cl = left * size.width
                            val ct = top * size.height
                            val cr = right * size.width
                            val cb = bottom * size.height
                            val mask = Color.Black.copy(alpha = 0.56f)
                            drawRect(mask, Offset.Zero, Size(size.width, ct))
                            drawRect(mask, Offset(0f, cb), Size(size.width, size.height - cb))
                            drawRect(mask, Offset(0f, ct), Size(cl, cb - ct))
                            drawRect(mask, Offset(cr, ct), Size(size.width - cr, cb - ct))

                            // Crop frame + rule-of-thirds grid
                            drawRect(
                                color = Color.White,
                                topLeft = Offset(cl, ct),
                                size = Size(cr - cl, cb - ct),
                                style = Stroke(width = 3.dp.toPx())
                            )
                            val w = cr - cl
                            val h = cb - ct
                            for (i in 1..2) {
                                drawLine(Color.White.copy(alpha = 0.35f), Offset(cl + w * i / 3f, ct), Offset(cl + w * i / 3f, cb), 1.dp.toPx())
                                drawLine(Color.White.copy(alpha = 0.35f), Offset(cl, ct + h * i / 3f), Offset(cr, ct + h * i / 3f), 1.dp.toPx())
                            }
                            listOf(
                                Offset(cl, ct), Offset(cr, ct),
                                Offset(cl, cb), Offset(cr, cb)
                            ).forEach { corner ->
                                drawCircle(Color(0xFFE6A24C), radius = 9.dp.toPx(), center = corner)
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val presets = listOf(
                            "Full" to { left = 0f; top = 0f; right = 1f; bottom = 1f },
                            "1:1 Square" to {
                                val targetH = (bmpRatio).coerceIn(0.45f, 1f)
                                val targetW = (1f / bmpRatio).coerceIn(0.45f, 1f)
                                left = (1f - targetW) / 2f; right = 1f - left
                                top = (1f - targetH) / 2f; bottom = 1f - top
                            },
                            "4:5 Portrait" to {
                                left = 0.1f; right = 0.9f; top = 0.05f; bottom = 0.95f
                            },
                            "16:9 Cinema" to {
                                left = 0.02f; right = 0.98f; top = 0.22f; bottom = 0.78f
                            }
                        )
                        items(presets.size) { idx ->
                            Surface(
                                onClick = presets[idx].second,
                                shape = CircleShape,
                                color = Color(0xFF2B2D35),
                                modifier = Modifier.minimumInteractiveComponentSize().height(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(presets[idx].first, color = Color.White, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { rotationSteps = (rotationSteps + 1) % 4 },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color(0xFF5A5F6D)),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Rotate90DegreesCw, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Rotate 90°", color = Color.White)
                        }
                        Button(
                            onClick = { onApply(left, top, right, bottom, rotationSteps) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1.3f).height(48.dp)
                        ) {
                            Text("Apply Crop", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

