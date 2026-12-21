package com.example.ui.camera

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.data.db.MemoryEntity
import com.example.data.media.CameraSoundStyle
import com.example.data.model.AspectRatioOption
import com.example.data.model.CameraBodyStyle
import com.example.data.model.CameraCaptureMode
import com.example.data.model.CameraMegapixelOption
import com.example.data.model.EffectCategory
import com.example.data.model.EffectStackItem
import com.example.data.model.EffectType
import com.example.data.model.FilmFilterSpec
import com.example.data.model.FilterCategory
import com.example.data.model.FlashModeOption
import com.example.data.model.FocusModeOption
import com.example.data.model.FrameStyle
import com.example.data.model.GridMode
import com.example.data.model.TimerOption
import com.example.data.model.aspectRatioDisplayLabel
import com.example.data.prefs.UserPreferences
import com.example.processing.FilmFilters
import com.example.processing.ImportedLutEntry
import com.example.processing.RealTimeLut3D
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.video.DeviceVideoCapabilities
import com.example.video.VideoRecordingConfig
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Hardware capabilities probed directly from the bound Android CameraX + Camera2 sensor.
 * Unsupported controls are disabled gracefully in UI instead of showing nonfunctional toggles.
 */
data class CameraHardwareCaps(
    val hasFlash: Boolean = false,
    val hasFrontCamera: Boolean = true,
    val hasBackCamera: Boolean = true,
    val isEvSupported: Boolean = true,
    val evMin: Int = -6,
    val evMax: Int = 6,
    val evStep: Float = 0.33f,
    val minZoom: Float = 1f,
    val maxZoom: Float = 4f,
    val supportsManualSensor: Boolean = false,
    val isoMin: Int = 100,
    val isoMax: Int = 3200,
    val shutterMinNs: Long = 100_000L,
    val shutterMaxNs: Long = 250_000_000L,
    val supportsManualFocus: Boolean = false,
    val minFocusDistance: Float = 0f,
    val supportsStabilization: Boolean = false,
    val lensSpecLabel: String = "35mm · f/1.8"
) {
    val canSwitchCamera: Boolean get() = hasFrontCamera && hasBackCamera
}

data class CameraShellController(
    val prefs: UserPreferences,
    val caps: CameraHardwareCaps,
    val latestMemory: MemoryEntity?,
    val memoriesCount: Int,
    val activeFilterId: String,
    val activeFilterIntensity: Float,
    val activeLutEntry: ImportedLutEntry?,
    val activeLut3D: RealTimeLut3D?,
    val activeLutIntensity: Float,
    val importedLuts: List<ImportedLutEntry>,
    val lutSplitCompare: Boolean,
    val flashMode: FlashModeOption,
    val aspectRatio: AspectRatioOption,
    val timerOption: TimerOption,
    val gridMode: GridMode,
    val focusMode: FocusModeOption,
    val manualFocusNorm: Float,
    val useFrontCamera: Boolean,
    val captureMode: CameraCaptureMode,
    val zoomRatio: Float,
    val exposureBias: Float,
    val proIso: Int,
    val proShutterNs: Long,
    val proKelvin: Int,
    val ultraSteady: Boolean,
    val ultraFocus: Boolean,
    val isUltraFocusLocked: Boolean,
    val focusTapOffset: Offset?,
    val focusScale: Float,
    val isCountingDown: Boolean,
    val countdownRemaining: Int,
    val isCapturing: Boolean,
    val isBursting: Boolean,
    val burstCount: Int,
    val nightStackProgress: Int,
    val flashPulseAlpha: Float,
    val shutterScale: Float,
    val panoramaFrames: List<String>,
    val boothTargetShots: Int,
    val isBoothRunning: Boolean,
    val boothCapturedCount: Int,
    val boothCapturedFiles: List<File>,
    val wayshots: List<EffectStackItem>,
    val gradeContrast: Float,
    val gradeSaturation: Float,
    val gradeVibrance: Float,
    val gradeTint: Float,
    val gradeHighlights: Float,
    val gradeShadows: Float,
    val gradeVignette: Float,
    val gradeGlow: Float,
    val gradeGrainLive: Float,
    val adjustmentsLocked: Boolean,
    val challengeActive: Boolean,
    val challengeTitle: String,
    val videoCapabilities: DeviceVideoCapabilities?,
    val videoConfig: VideoRecordingConfig,
    val isRecordingVideo: Boolean,
    val isVideoPaused: Boolean,
    val videoDurationMs: Long,
    val videoAudioPeak: Float,
    val hasAudioPermission: Boolean,
    val batteryPercent: Int,
    val livePreviewContent: @Composable (Modifier) -> Unit,
    val onCycleFlash: () -> Unit,
    val onSelectAspectRatio: (AspectRatioOption) -> Unit,
    val onCycleAspectRatio: () -> Unit,
    val onCycleTimer: () -> Unit,
    val onCycleGrid: () -> Unit,
    val onSwitchCamera: () -> Unit,
    val onSelectCaptureMode: (CameraCaptureMode) -> Unit,
    val onSelectFilter: (String) -> Unit,
    val onFilterIntensityChange: (Float) -> Unit,
    val onZoomChange: (Float) -> Unit,
    val onTapToFocus: (Offset) -> Unit,
    val onLongPressLockFocus: (Offset) -> Unit,
    val onClearFocusLock: () -> Unit,
    val onShutterTap: () -> Unit,
    val onBurstStart: () -> Unit,
    val onBurstEnd: () -> Unit,
    val onTogglePauseVideo: () -> Unit,
    val onOpenLatestMemory: () -> Unit,
    val onImportPhoto: () -> Unit,
    val onImportLut: () -> Unit,
    val onSelectLut: (ImportedLutEntry) -> Unit,
    val onClearLut: () -> Unit,
    val onLutIntensityChange: (Float) -> Unit,
    val onToggleSplitCompare: () -> Unit,
    val onDeleteLut: (ImportedLutEntry) -> Unit,
    val onToggleWayshot: (EffectType) -> Unit,
    val onUpdateWayshotIntensity: (String, Float) -> Unit,
    val onClearWayshots: () -> Unit,
    val onSelectBoothCount: (Int) -> Unit,
    val onFinishBooth: () -> Unit,
    val onFinishPanorama: () -> Unit,
    val onCancelPanorama: () -> Unit,
    val onCancelChallenge: () -> Unit,
    val onOpenFilmStylesSheet: () -> Unit,
    val onOpenSettingsSheet: () -> Unit,
    val onOpenModeSheet: () -> Unit,
    val onOpenManualExposureSheet: () -> Unit,
    val onOpenVideoSpecsSheet: () -> Unit,
    val cameraError: String? = null,
    val isSafePreviewActive: Boolean = false,
    val onRetryCamera: () -> Unit = {},
    val onSwitchToDefaultCamera: () -> Unit = {}
)

@Composable
fun rememberBatteryPercent(): Int {
    val context = LocalContext.current
    var level by remember {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val initial = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 1..100 } ?: 85
        mutableIntStateOf(initial)
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                val rawLevel = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val rawScale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                if (rawLevel >= 0 && rawScale > 0) {
                    level = ((rawLevel * 100f) / rawScale).roundToInt().coerceIn(1, 100)
                }
            }
        }
        runCatching { context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
    return level
}

/**
 * Shared real Android battery bars icon rendered cleanly on viewfinder HUDs.
 */
@Composable
fun ViewfinderBatteryBars(
    percent: Int,
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    val filledBars = ((percent + 18) / 25).coerceIn(1, 4)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(1.8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .border(1.2.dp, tint.copy(alpha = 0.9f), RoundedCornerShape(3.dp))
                .padding(horizontal = 2.5.dp, vertical = 2.dp)
        ) {
            for (i in 1..4) {
                Box(
                    modifier = Modifier
                        .size(width = 3.dp, height = 7.dp)
                        .background(
                            if (i <= filledBars) tint else tint.copy(alpha = 0.22f),
                            RoundedCornerShape(0.8.dp)
                        )
                )
            }
        }
        Box(
            modifier = Modifier
                .size(width = 2.dp, height = 5.dp)
                .background(tint.copy(alpha = 0.85f), RoundedCornerShape(topEnd = 1.dp, bottomEnd = 1.dp))
        )
    }
}

/**
 * Procedural 3D-shaded 35mm film canister drawn with Canvas + crisp stock label typography.
 */
@Composable
fun FilmCanisterGraphic(
    filterId: String,
    brandTop: String,
    stockTitle: String,
    isoLabel: String,
    modifier: Modifier = Modifier
) {
    val spec = remember(filterId) { FilmFilters.byId(filterId) }
    val (bodyBase, bandTop, bandBottom, inkColor, accentStripe) = remember(filterId, spec) {
        when (filterId) {
            "portra" -> listOf(
                Color(0xFFF6B72B), Color(0xFFDD8E14), Color(0xFFC4790C), Color(0xFF1A1510), Color(0xFFD92E20)
            )
            "kodak_gold" -> listOf(
                Color(0xFFF3B221), Color(0xFFD68D12), Color(0xFFB77209), Color(0xFF1E170F), Color(0xFFC8281D)
            )
            "kodak_colorplus_200" -> listOf(
                Color(0xFFCE2A1F), Color(0xFFF3B422), Color(0xFF9F1D14), Color(0xFFFFF8E8), Color(0xFFF5C438)
            )
            "kodak_ultramax_400" -> listOf(
                Color(0xFF2374B8), Color(0xFFF3B626), Color(0xFF185186), Color(0xFFFFFCF2), Color(0xFFF3B626)
            )
            "kodak_ektar_100" -> listOf(
                Color(0xFF222120), Color(0xFF3A3530), Color(0xFF11100F), Color(0xFFF5AF28), Color(0xFFD83622)
            )
            "fujicolor_200" -> listOf(
                Color(0xFF2D6644), Color(0xFF42845B), Color(0xFF1C462E), Color(0xFFFFFCF4), Color(0xFFDAD5C4)
            )
            "fujicolor_400" -> listOf(
                Color(0xFFE7DFCF), Color(0xFF347350), Color(0xFFC4BBA9), Color(0xFF1C1C1B), Color(0xFF1F4E37)
            )
            "ilford_hp5" -> listOf(
                Color(0xFFE8E4DC), Color(0xFF242423), Color(0xFFC8C3B9), Color(0xFF181817), Color(0xFF234B36)
            )
            else -> listOf(
                spec.previewColor,
                spec.previewColor.copy(alpha = 0.85f),
                Color(0xFF232120),
                if (spec.previewColor.red * 0.3f + spec.previewColor.green * 0.59f + spec.previewColor.blue * 0.11f > 0.55f)
                    Color(0xFF181614) else Color(0xFFFFFAF0),
                Color(0xFFD8A03A)
            )
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val spoolW = w * 0.28f
            val spoolH = h * 0.10f
            val capH = h * 0.10f
            val bodyTop = spoolH + capH * 0.7f
            val bodyH = h - bodyTop - capH * 0.65f
            val cylLeft = w * 0.10f
            val cylW = w * 0.80f

            // Protruding top film spool hub
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF181818), Color(0xFF565656), Color(0xFF121212)),
                    startX = (w - spoolW) * 0.5f,
                    endX = (w + spoolW) * 0.5f
                ),
                topLeft = Offset((w - spoolW) * 0.5f, 0f),
                size = Size(spoolW, spoolH + 4f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Top crimp lid
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF151515), Color(0xFF4E4E4E), Color(0xFF161616)),
                    startX = cylLeft - 3f,
                    endX = cylLeft + cylW + 3f
                ),
                topLeft = Offset(cylLeft - 3f, spoolH * 0.75f),
                size = Size(cylW + 6f, capH),
                cornerRadius = CornerRadius(5f, 5f)
            )
            // Main cylindrical canister wrap with 3D specular highlight
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to bodyBase.copy(alpha = 0.75f),
                        0.22f to bodyBase,
                        0.38f to Color.White.copy(alpha = 0.35f),
                        0.55f to bodyBase,
                        1.0f to bandBottom
                    ),
                    startX = cylLeft,
                    endX = cylLeft + cylW
                ),
                topLeft = Offset(cylLeft, bodyTop),
                size = Size(cylW, bodyH),
                cornerRadius = CornerRadius(3f, 3f)
            )
            // Darkened shading gradient over base so wrap looks genuinely cylindrical
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Black.copy(alpha = 0.28f),
                        0.25f to Color.Transparent,
                        0.36f to Color.White.copy(alpha = 0.22f),
                        0.52f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.34f)
                    ),
                    startX = cylLeft,
                    endX = cylLeft + cylW
                ),
                topLeft = Offset(cylLeft, bodyTop),
                size = Size(cylW, bodyH)
            )
            // Top & bottom brand accent band
            drawRect(
                color = bandTop,
                topLeft = Offset(cylLeft, bodyTop),
                size = Size(cylW, bodyH * 0.24f)
            )
            drawRect(
                color = accentStripe,
                topLeft = Offset(cylLeft, bodyTop + bodyH * 0.24f),
                size = Size(cylW, 2.5f)
            )
            // Bottom metal cap
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF151515), Color(0xFF4B4B4B), Color(0xFF121212)),
                    startX = cylLeft - 3f,
                    endX = cylLeft + cylW + 3f
                ),
                topLeft = Offset(cylLeft - 3f, bodyTop + bodyH - 2f),
                size = Size(cylW + 6f, capH),
                cornerRadius = CornerRadius(5f, 5f)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Spacer(Modifier.weight(0.24f))
            Text(
                text = brandTop,
                color = if (filterId == "kodak_colorplus_200" || filterId == "kodak_ultramax_400") Color(0xFFCA2218) else inkColor,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.2.sp,
                maxLines = 1
            )
            Text(
                text = stockTitle,
                color = inkColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 9.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
            Text(
                text = isoLabel,
                color = inkColor.copy(alpha = 0.9f),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Spacer(Modifier.weight(0.14f))
        }
    }
}

/**
 * Mini Polaroid instant-film swatch card. Uses the latest real Memory photo graded live through
 * the filter's ColorMatrix, or a procedural Canvas emulsion spectrum if no photo exists yet.
 */
@Composable
fun PolaroidMiniPresetCard(
    spec: FilmFilterSpec,
    titleLine1: String,
    titleLine2: String,
    selected: Boolean,
    latestMemory: MemoryEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cMat = remember(spec.id) { ColorFilter.colorMatrix(ColorMatrix(spec.colorMatrix)) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFFFAF6EE),
        shadowElevation = if (selected) 5.dp else 1.5.dp,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) Color(0xFFF3B422) else Color(0xFFCBBFA9)
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(62.dp)
            .height(78.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF282624))
            ) {
                val latestExists = remember(latestMemory?.editedPath) {
                    latestMemory != null && File(latestMemory.editedPath).exists()
                }
                if (latestExists && latestMemory != null) {
                    val req = remember(latestMemory.editedPath) {
                        ImageRequest.Builder(context)
                            .data(File(latestMemory.editedPath))
                            .size(120)
                            .crossfade(false)
                            .build()
                    }
                    Image(
                        painter = rememberAsyncImagePainter(req),
                        contentDescription = spec.name,
                        contentScale = ContentScale.Crop,
                        colorFilter = cMat,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Procedural film emulsion gradient preview (zero hardcoded bitmaps)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val skyTop = when (spec.id) {
                            "polaroid_bw" -> Color(0xFFD6D6D6)
                            "polaroid_retro" -> Color(0xFFE78E5D)
                            "polaroid_faded" -> Color(0xFFAFC4BC)
                            "polaroid_dreamy" -> Color(0xFFA9C3EC)
                            else -> Color(0xFF6DAFE6)
                        }
                        val horizon = when (spec.id) {
                            "polaroid_bw" -> Color(0xFF8C8C8C)
                            "polaroid_retro" -> Color(0xFFF3C677)
                            "polaroid_faded" -> Color(0xFFDFD2B8)
                            "polaroid_dreamy" -> Color(0xFFF6C6D8)
                            else -> Color(0xFFEBD9AD)
                        }
                        val ground = when (spec.id) {
                            "polaroid_bw" -> Color(0xFF343434)
                            "polaroid_retro" -> Color(0xFF644335)
                            "polaroid_faded" -> Color(0xFF727B65)
                            "polaroid_dreamy" -> Color(0xFF6A846F)
                            else -> Color(0xFF4F7A46)
                        }
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to skyTop,
                                0.62f to horizon,
                                1f to ground
                            )
                        )
                        drawCircle(
                            color = if (spec.id == "polaroid_bw") Color.White.copy(alpha = 0.7f)
                            else Color(0xFFFFE59D).copy(alpha = 0.75f),
                            radius = size.minDimension * 0.16f,
                            center = Offset(size.width * 0.68f, size.height * 0.30f)
                        )
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = titleLine1,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                color = Color(0xFF28231E),
                lineHeight = 8.sp,
                maxLines = 1
            )
            Text(
                text = titleLine2,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Serif,
                color = Color(0xFF443C33),
                lineHeight = 8.sp,
                maxLines = 1
            )
        }
    }
}

/**
 * Shared live CameraX / LutCameraGLView stage used inside every camera body so tap-to-focus,
 * pinch-to-zoom, aspect crop, grid lines, countdowns, video tally, and flash pulse work identically
 * everywhere while allowing each camera body to supply its own outer bezel and chrome.
 */
@Composable
fun LiveViewfinderStage(
    ctrl: CameraShellController,
    cornerRadius: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    showCornerBrackets: Boolean = false,
    warmLightLeakEdge: Boolean = false,
    topLeftSlot: (@Composable () -> Unit)? = null,
    topRightSlot: (@Composable () -> Unit)? = null
) {
    val view = LocalView.current
    val focusRingColor = Color(0xFFF3B422)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF121110))
            .pointerInput(ctrl.captureMode) {
                detectTapGestures(
                    onTap = { offset -> ctrl.onTapToFocus(offset) },
                    onLongPress = { offset ->
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        ctrl.onLongPressLockFocus(offset)
                    }
                )
            }
            .pointerInput(ctrl.caps.minZoom, ctrl.caps.maxZoom) {
                detectTransformGestures { _, _, zoomChange, _ ->
                    if (zoomChange != 1f) {
                        ctrl.onZoomChange((ctrl.zoomRatio * zoomChange).coerceIn(ctrl.caps.minZoom.coerceAtMost(0.5f), 100f))
                    }
                }
            }
    ) {
        // Real hardware GPU OpenGL CameraX or Safe PreviewView feed
        ctrl.livePreviewContent(Modifier.fillMaxSize())

        // In-viewfinder camera recovery overlay (never traps user outside camera shell)
        if (ctrl.cameraError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF141312).copy(alpha = 0.92f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        tint = Color(0xFFF3B422),
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = "Viewfinder Interrupted",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = ctrl.cameraError,
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    if (ctrl.prefs.cameraBodyStyle != CameraBodyStyle.DEFAULT_CAMERA) {
                        Button(
                            onClick = ctrl.onSwitchToDefaultCamera,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .testTag("switch_default_camera_button")
                        ) {
                            Text("Use Default Camera", fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = ctrl.onRetryCamera,
                            shape = CircleShape,
                            modifier = Modifier.testTag("retry_camera_button")
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Retry", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = ctrl.onImportPhoto,
                            shape = CircleShape,
                            modifier = Modifier.testTag("camera_import_fallback_button")
                        ) {
                            Text("Import Photo", color = Color.White)
                        }
                    }
                }
            }
        } else if (ctrl.isSafePreviewActive && ctrl.prefs.cameraBodyStyle != CameraBodyStyle.DEFAULT_CAMERA) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.52f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "SAFE PREVIEW",
                    color = Color(0xFF81E6A6),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        // Optional authentic Polaroid warm-edge optical leak glow when Retro/Dreamy preset is active
        if (warmLightLeakEdge) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color(0xFFFF7D3B).copy(alpha = 0.24f),
                        0.18f to Color(0xFFFFB27D).copy(alpha = 0.08f),
                        0.45f to Color.Transparent
                    )
                )
            }
        }

        // Composition Grid (3x3 or Golden)
        if (ctrl.gridMode != GridMode.NONE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val color = Color.White.copy(alpha = 0.45f)
                val stroke = 1.dp.toPx()
                val f1 = if (ctrl.gridMode == GridMode.GOLDEN) 0.382f else 1f / 3f
                val f2 = if (ctrl.gridMode == GridMode.GOLDEN) 0.618f else 2f / 3f
                drawLine(color, Offset(w * f1, 0f), Offset(w * f1, h), stroke)
                drawLine(color, Offset(w * f2, 0f), Offset(w * f2, h), stroke)
                drawLine(color, Offset(0f, h * f1), Offset(w, h * f1), stroke)
                drawLine(color, Offset(0f, h * f2), Offset(w, h * f2), stroke)
            }
        }

        // Bottom Polaroid / Wide viewfinder framing corner brackets
        if (showCornerBrackets) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 12.dp.toPx()
                val arm = 16.dp.toPx()
                val stroke = 2.dp.toPx()
                val c = Color.White.copy(alpha = 0.85f)
                drawLine(c, Offset(inset, size.height - inset), Offset(inset + arm, size.height - inset), stroke)
                drawLine(c, Offset(inset, size.height - inset), Offset(inset, size.height - inset - arm), stroke)
                drawLine(c, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - arm, size.height - inset), stroke)
                drawLine(c, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - arm), stroke)
            }
        }

        // Top HUD slots customized per camera body
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box { topLeftSlot?.invoke() }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (ctrl.isUltraFocusLocked) {
                    Surface(
                        onClick = ctrl.onClearFocusLock,
                        shape = CircleShape,
                        color = Color(0xFFF3B422),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = "Unlock AF", tint = Color.Black, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("AE/AF", color = Color.Black, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (ctrl.zoomRatio > 1.04f || ctrl.zoomRatio < 0.96f) {
                    Surface(
                        onClick = { ctrl.onZoomChange(1f) },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.56f)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f×", ctrl.zoomRatio),
                            color = Color.White,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                topRightSlot?.invoke()
            }
        }

        // Live Video Recording Tally + Audio VU meter
        LiveVideoRecordingOverlay(
            isRecording = ctrl.isRecordingVideo,
            isPaused = ctrl.isVideoPaused,
            durationMs = ctrl.videoDurationMs,
            audioPeak = ctrl.videoAudioPeak,
            audioEnabled = ctrl.videoConfig.recordAudio && ctrl.hasAudioPermission,
            onTogglePause = ctrl.onTogglePauseVideo,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Panorama frame progress & stitch pill
        if (ctrl.captureMode == CameraCaptureMode.PANORAMA && ctrl.panoramaFrames.isNotEmpty()) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        "PANO ${ctrl.panoramaFrames.size}/4",
                        color = Color.White,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (ctrl.panoramaFrames.size >= 2) {
                        Surface(onClick = ctrl.onFinishPanorama, shape = CircleShape, color = Color(0xFF42A868)) {
                            Text("Stitch", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                    Surface(onClick = ctrl.onCancelPanorama, shape = CircleShape, color = Color.White.copy(alpha = 0.16f)) {
                        Text("Clear", color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
        }

        // Photo Booth multi-cut progress pill
        if (ctrl.captureMode == CameraCaptureMode.BOOTH && !ctrl.isRecordingVideo) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (ctrl.isBoothRunning) "SHOT ${ctrl.boothCapturedCount + 1}/${ctrl.boothTargetShots}" else "STRIP",
                        color = Color.White,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    listOf(2, 3, 4).forEach { count ->
                        val active = ctrl.boothTargetShots == count
                        Surface(
                            onClick = { if (!ctrl.isBoothRunning) ctrl.onSelectBoothCount(count) },
                            shape = CircleShape,
                            color = if (active) Color(0xFFF3B422) else Color.White.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "$count",
                                color = if (active) Color.Black else Color.White,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Tap-to-focus reticle
        ctrl.focusTapOffset?.let { pt ->
            Box(
                modifier = Modifier
                    .offset { IntOffset((pt.x - 36).roundToInt(), (pt.y - 36).roundToInt()) }
                    .size(48.dp)
                    .graphicsLayer {
                        scaleX = ctrl.focusScale
                        scaleY = ctrl.focusScale
                    }
                    .border(
                        width = if (ctrl.isUltraFocusLocked) 2.2.dp else 1.6.dp,
                        color = if (ctrl.isUltraFocusLocked) Color(0xFFE53935) else focusRingColor,
                        shape = RoundedCornerShape(10.dp)
                    )
            )
        }

        // Timer countdown overlay
        AnimatedVisibility(
            visible = ctrl.isCountingDown && ctrl.countdownRemaining > 0,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.62f),
                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${ctrl.countdownRemaining}",
                        color = Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
            }
        }

        // Night stack or burst progress badge
        if (ctrl.nightStackProgress > 0 || ctrl.isBursting) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 64.dp)
            ) {
                Text(
                    text = if (ctrl.isBursting) "BURST ${ctrl.burstCount}/10" else "NIGHT STACK ${ctrl.nightStackProgress}/3",
                    color = Color(0xFFF3B422),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        // Shutter confirmation flash pulse
        if (ctrl.flashPulseAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = ctrl.flashPulseAlpha))
            )
        }
    }
}

/**
 * Shared modals triggered cleanly from all three camera interfaces:
 * - Film Style Browser + Search + Color Grade + Imported 3D LUTs + Wayshots + Save Custom Recipe
 * - Hardware Settings, Manual ISO/Shutter/EV/Kelvin, Video Specs, Body Switcher & Camera Setups
 * - Mode Picker
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraSharedModals(
    ctrl: CameraShellController,
    showFilmSheet: Boolean,
    onDismissFilmSheet: () -> Unit,
    showSettingsSheet: Boolean,
    onDismissSettingsSheet: () -> Unit,
    showModeSheet: Boolean,
    onDismissModeSheet: () -> Unit,
    initialSettingsSection: Int = 0, // 0=All/Settings, 1=Manual/Exposure, 2=Video Specs
    onSelectBodyStyle: (CameraBodyStyle) -> Unit,
    onSetGridMode: (GridMode) -> Unit,
    onSetFocusMode: (FocusModeOption) -> Unit,
    onManualFocusNormChange: (Float) -> Unit,
    onExposureBiasChange: (Float) -> Unit,
    onProIsoChange: (Int) -> Unit,
    onProShutterChange: (Long) -> Unit,
    onProKelvinChange: (Int) -> Unit,
    onContrastChange: (Float) -> Unit,
    onSaturationChange: (Float) -> Unit,
    onVibranceChange: (Float) -> Unit,
    onTintChange: (Float) -> Unit,
    onHighlightsChange: (Float) -> Unit,
    onShadowsChange: (Float) -> Unit,
    onVignetteChange: (Float) -> Unit,
    onGlowChange: (Float) -> Unit,
    onGrainLiveChange: (Float) -> Unit,
    onToggleLockAdjustments: () -> Unit,
    onResetGrade: () -> Unit,
    onSetUltraSteady: (Boolean) -> Unit,
    onSetUltraFocus: (Boolean) -> Unit,
    onSetMegapixel: (CameraMegapixelOption) -> Unit,
    onSetSilentShutter: (Boolean) -> Unit,
    onSetSoundStyle: (CameraSoundStyle) -> Unit,
    onSetDefaultFrame: (FrameStyle) -> Unit,
    onUpdateVideoConfig: ((VideoRecordingConfig) -> VideoRecordingConfig) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onSaveCustomRecipe: (String) -> Unit,
    onSaveQuickSetup: (String) -> Unit,
    onApplyQuickSetup: (com.example.data.model.SavedSettingsProfile) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val view = LocalView.current

    var showSaveRecipeDialog by remember { mutableStateOf(false) }
    var showSaveSetupDialog by remember { mutableStateOf(false) }

    // 1. FILM STYLE, SEARCH, GRADE, LUTs & WAYSHOTS SHEET
    if (showFilmSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var tabIdx by remember { mutableIntStateOf(0) } // 0=Films, 1=Grade, 2=3D LUTs, 3=Wayshots
        var query by remember { mutableStateOf("") }
        var selectedCat by remember { mutableStateOf(FilterCategory.ALL) }

        ModalBottomSheet(
            onDismissRequest = onDismissFilmSheet,
            sheetState = sheetState,
            containerColor = colors.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Film Styles & Lab", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = ctrl.activeLutEntry?.let { "Active 3D LUT: ${it.name}" }
                                ?: "Active: ${FilmFilters.byId(ctrl.activeFilterId).name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    FilledTonalBadgeButton(
                        icon = Icons.Outlined.BookmarkAdd,
                        label = "Save Recipe",
                        onClick = { showSaveRecipeDialog = true }
                    )
                }

                // Section tabs
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tabs = listOf(
                        "Films (${FilmFilters.all.size})",
                        "Color Grade",
                        "3D LUTs (${ctrl.importedLuts.size})",
                        "Wayshots (${ctrl.wayshots.count { it.enabled }})"
                    )
                    items(tabs.size) { idx ->
                        FilterChip(
                            selected = tabIdx == idx,
                            onClick = { tabIdx = idx },
                            label = { Text(tabs[idx], fontWeight = if (tabIdx == idx) FontWeight.Bold else FontWeight.Medium) }
                        )
                    }
                }

                when (tabIdx) {
                    0 -> {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (query.isNotBlank()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            placeholder = { Text("Search ${FilmFilters.all.size} films (Portra, Polaroid, Fuji, Y2K...)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(FilterCategory.entries) { cat ->
                                FilterChip(
                                    selected = selectedCat == cat,
                                    onClick = { selectedCat = cat },
                                    label = { Text(cat.label) }
                                )
                            }
                        }
                        val filtered = remember(query, selectedCat) {
                            val base = FilmFilters.byCategory(selectedCat)
                            val q = query.trim().lowercase(Locale.US)
                            if (q.isEmpty()) base else base.filter {
                                it.name.lowercase(Locale.US).contains(q) ||
                                    it.stockLabel.lowercase(Locale.US).contains(q) ||
                                    it.category.label.lowercase(Locale.US).contains(q)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(filtered, key = { it.id }) { spec ->
                                val selected = ctrl.activeLutEntry == null && ctrl.activeFilterId == spec.id
                                Surface(
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        ctrl.onSelectFilter(spec.id)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant),
                                    modifier = Modifier.width(96.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(spec.previewColor)
                                                .border(1.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = spec.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                            maxLines = 2,
                                            textAlign = TextAlign.Center,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = spec.stockLabel,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 8.5.sp,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Film Mix Strength", style = MaterialTheme.typography.labelMedium)
                            Text(
                                "${(ctrl.activeFilterIntensity * 100).roundToInt()}%",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = colors.primary
                            )
                        }
                        Slider(
                            value = ctrl.activeFilterIntensity,
                            onValueChange = ctrl.onFilterIntensityChange,
                            valueRange = 0f..1f
                        )
                    }

                    1 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = ctrl.adjustmentsLocked,
                                onClick = onToggleLockAdjustments,
                                leadingIcon = {
                                    Icon(
                                        if (ctrl.adjustmentsLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(if (ctrl.adjustmentsLocked) "Grade Locked" else "Lock Grade") }
                            )
                            TextButton(onClick = onResetGrade) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset Grade")
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GradeSliderRow("Temperature", "${ctrl.proKelvin}K", ctrl.proKelvin.toFloat(), 2500f..8000f) {
                                onProKelvinChange(it.roundToInt())
                            }
                            GradeSliderRow("Tint", formatSigned(ctrl.gradeTint), ctrl.gradeTint, -1f..1f, onTintChange)
                            GradeSliderRow("Exposure EV", formatSigned(ctrl.exposureBias), ctrl.exposureBias, -1f..1f, onExposureBiasChange)
                            GradeSliderRow("Contrast", formatSigned(ctrl.gradeContrast), ctrl.gradeContrast, -1f..1f, onContrastChange)
                            GradeSliderRow("Saturation", formatSigned(ctrl.gradeSaturation), ctrl.gradeSaturation, -1f..1f, onSaturationChange)
                            GradeSliderRow("Vibrance", formatSigned(ctrl.gradeVibrance), ctrl.gradeVibrance, -1f..1f, onVibranceChange)
                            GradeSliderRow("Highlights", formatSigned(ctrl.gradeHighlights), ctrl.gradeHighlights, -1f..1f, onHighlightsChange)
                            GradeSliderRow("Shadows", formatSigned(ctrl.gradeShadows), ctrl.gradeShadows, -1f..1f, onShadowsChange)
                            GradeSliderRow("Halation Glow", "${(ctrl.gradeGlow * 100).roundToInt()}%", ctrl.gradeGlow, 0f..1f, onGlowChange)
                            GradeSliderRow("Vignette", "${(ctrl.gradeVignette * 100).roundToInt()}%", ctrl.gradeVignette, 0f..1f, onVignetteChange)
                            GradeSliderRow("Live Grain", "${(ctrl.gradeGrainLive * 100).roundToInt()}%", ctrl.gradeGrainLive, 0f..1f, onGrainLiveChange)
                        }
                    }

                    2 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = ctrl.onImportLut,
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import .cube / .3dl / Hald")
                            }
                            FilterChip(
                                selected = ctrl.lutSplitCompare,
                                onClick = ctrl.onToggleSplitCompare,
                                leadingIcon = { Icon(Icons.Outlined.Compare, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Split") }
                            )
                        }
                        if (ctrl.importedLuts.isEmpty()) {
                            Text(
                                "No imported 3D LUTs yet. Import any .cube, .3dl, or Hald PNG cube to grade on OpenGL ES 3.0 GPU in real time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = ctrl.activeLutEntry == null,
                                        onClick = ctrl.onClearLut,
                                        label = { Text("Use Film Stock") }
                                    )
                                }
                                items(ctrl.importedLuts, key = { it.id }) { entry ->
                                    val active = ctrl.activeLutEntry?.id == entry.id
                                    Surface(
                                        onClick = { ctrl.onSelectLut(entry) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (active) colors.primaryContainer else colors.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, if (active) colors.primary else colors.outlineVariant)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                                        ) {
                                            Column {
                                                Text(entry.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                Text("${entry.cubeSize}³ GPU LUT", fontSize = 10.sp, fontFamily = JetBrainsMonoFontFamily, color = colors.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { ctrl.onDeleteLut(entry) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete LUT", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            if (ctrl.activeLutEntry != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("3D LUT Intensity", style = MaterialTheme.typography.labelMedium)
                                    Text("${(ctrl.activeLutIntensity * 100).roundToInt()}%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                }
                                Slider(value = ctrl.activeLutIntensity, onValueChange = ctrl.onLutIntensityChange, valueRange = 0f..1f)
                            }
                        }
                    }

                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Camera Wayshots (Auto on Shutter)", style = MaterialTheme.typography.labelLarge)
                            if (ctrl.wayshots.isNotEmpty()) {
                                TextButton(onClick = ctrl.onClearWayshots) { Text("Clear All") }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val quickEffects = EffectType.entries.take(24)
                            items(quickEffects, key = { it.id }) { type ->
                                val active = ctrl.wayshots.any { it.typeId == type.id && it.enabled }
                                FilterChip(
                                    selected = active,
                                    onClick = { ctrl.onToggleWayshot(type) },
                                    label = { Text(type.label) }
                                )
                            }
                        }
                        if (ctrl.wayshots.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                ctrl.wayshots.forEach { fx ->
                                    val meta = EffectType.entries.find { it.id == fx.typeId }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(meta?.label ?: fx.typeId, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(100.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Slider(
                                            value = fx.intensity,
                                            onValueChange = { ctrl.onUpdateWayshotIntensity(fx.uid, it) },
                                            valueRange = 0.05f..1f,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("${(fx.intensity * 100).roundToInt()}%", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 2. CAMERA BODY, HARDWARE SETTINGS, EXPOSURE/MANUAL CONTROLS & VIDEO SPECS SHEET
    if (showSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var settingsTab by remember(initialSettingsSection) { mutableIntStateOf(initialSettingsSection) } // 0=Camera, 1=Manual/EV, 2=Cinema Video

        ModalBottomSheet(
            onDismissRequest = onDismissSettingsSheet,
            sheetState = sheetState,
            containerColor = colors.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Camera Controls & Body", style = MaterialTheme.typography.titleLarge)
                        Text(ctrl.caps.lensSpecLabel, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = colors.onSurfaceVariant)
                    }
                    FilledTonalBadgeButton(
                        icon = Icons.Outlined.BookmarkAdd,
                        label = "Save Setup",
                        onClick = { showSaveSetupDialog = true }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = settingsTab == 0, onClick = { settingsTab = 0 }, label = { Text("Body & Optics") })
                    FilterChip(selected = settingsTab == 1, onClick = { settingsTab = 1 }, label = { Text("Manual / EV") })
                    FilterChip(selected = settingsTab == 2, onClick = { settingsTab = 2 }, label = { Text("Cinema Video") })
                }

                when (settingsTab) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("CAMERA BODY DESIGN", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CameraBodyStyle.entries.chunked(2).forEach { rowBodies ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowBodies.forEach { body ->
                                            val selected = ctrl.prefs.cameraBodyStyle == body
                                            Surface(
                                                onClick = {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    onSelectBodyStyle(body)
                                                },
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("modal_camera_body_${body.id}")
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                                ) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        val accentDots = when (body) {
                                                            CameraBodyStyle.KODAK_VINTAGE -> listOf(Color(0xFFEEDBBE), Color(0xFF9E2D20), Color(0xFFF3B221))
                                                            CameraBodyStyle.POLAROID_INSTANT -> listOf(Color(0xFFE53935), Color(0xFFFDD835), Color(0xFF1E88E5))
                                                            CameraBodyStyle.FUJIFILM_CLASSIC -> listOf(Color(0xFFEFE6D5), Color(0xFF1F4E37), Color(0xFFD6C6AC))
                                                            CameraBodyStyle.DEFAULT_CAMERA -> listOf(Color(0xFF16191F), Color(0xFF81E6A6), Color(0xFFFFFFFF))
                                                        }
                                                        accentDots.forEach { dot ->
                                                            Box(Modifier.size(10.dp).clip(CircleShape).background(dot).border(0.5.dp, Color.Black.copy(alpha = 0.25f), CircleShape))
                                                        }
                                                    }
                                                    Spacer(Modifier.height(6.dp))
                                                    Text(
                                                        body.title,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        body.subtitle,
                                                        fontSize = 9.5.sp,
                                                        color = colors.onSurfaceVariant,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        repeat(2 - rowBodies.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }

                            HorizontalDivider()
                            Text("ASPECT RATIO", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val ratios = listOf(
                                    AspectRatioOption.RATIO_4_3,
                                    AspectRatioOption.RATIO_1_1,
                                    AspectRatioOption.RATIO_16_9,
                                    AspectRatioOption.RATIO_3_4,
                                    AspectRatioOption.RATIO_4_5,
                                    AspectRatioOption.RATIO_2_3,
                                    AspectRatioOption.RATIO_9_16,
                                    AspectRatioOption.RATIO_2_39_1
                                )
                                items(ratios) { ratio ->
                                    FilterChip(
                                        selected = ctrl.aspectRatio == ratio,
                                        onClick = { ctrl.onSelectAspectRatio(ratio) },
                                        label = { Text(ratio.label) }
                                    )
                                }
                            }

                            Text("COMPOSITION GRID & STABILIZATION", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GridMode.entries.forEach { gm ->
                                    FilterChip(
                                        selected = ctrl.gridMode == gm,
                                        onClick = { onSetGridMode(gm) },
                                        label = { Text(gm.label) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Optical / Video Stabilization", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (ctrl.caps.supportsStabilization) "Reduces handshake blur on telephoto & video"
                                        else "Not supported on this camera sensor",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = ctrl.ultraSteady && ctrl.caps.supportsStabilization,
                                    enabled = ctrl.caps.supportsStabilization,
                                    onCheckedChange = onSetUltraSteady
                                )
                            }

                            Text("CAPTURE RESOLUTION", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(CameraMegapixelOption.entries.filter { it != CameraMegapixelOption.CUSTOM }) { mp ->
                                    FilterChip(
                                        selected = ctrl.prefs.cameraMegapixel == mp,
                                        onClick = { onSetMegapixel(mp) },
                                        label = { Text(mp.label) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (ctrl.prefs.silentShutter) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Shutter Sound", style = MaterialTheme.typography.titleSmall)
                                }
                                Switch(
                                    checked = !ctrl.prefs.silentShutter,
                                    onCheckedChange = { onSetSilentShutter(!it) }
                                )
                            }

                            Text("DEFAULT INSTANT PRINT FRAME", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(FrameStyle.entries.take(8), key = { it.id }) { frame ->
                                    FilterChip(
                                        selected = ctrl.prefs.defaultFrameStyle == frame,
                                        onClick = { onSetDefaultFrame(frame) },
                                        label = { Text(frame.label) }
                                    )
                                }
                            }

                            if (ctrl.prefs.savedProfiles.isNotEmpty()) {
                                Text("SAVED CAMERA SETUPS", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ctrl.prefs.savedProfiles, key = { it.id }) { profile ->
                                        OutlinedButton(onClick = { onApplyQuickSetup(profile) }, shape = CircleShape) {
                                            Text(profile.name)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Exposure Compensation
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Exposure Compensation (EV)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (!ctrl.caps.isEvSupported) "Unsupported"
                                    else String.format(Locale.US, "%+.1f EV", ctrl.exposureBias * 2f),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (ctrl.caps.isEvSupported) colors.primary else colors.onSurfaceVariant
                                )
                            }
                            Slider(
                                value = ctrl.exposureBias,
                                onValueChange = onExposureBiasChange,
                                enabled = ctrl.caps.isEvSupported,
                                valueRange = -1f..1f
                            )

                            // Zoom slider clamped to hardware min..max (+ digital macro/tele extension)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Lens Zoom (${String.format(Locale.US, "%.1f", ctrl.caps.minZoom)}×–${String.format(Locale.US, "%.1f", ctrl.caps.maxZoom)}× optical)", style = MaterialTheme.typography.titleSmall)
                                Text(String.format(Locale.US, "%.1f×", ctrl.zoomRatio), fontFamily = JetBrainsMonoFontFamily, color = colors.primary)
                            }
                            Slider(
                                value = ctrl.zoomRatio.coerceIn(ctrl.caps.minZoom, ctrl.caps.maxZoom.coerceAtLeast(4f)),
                                onValueChange = ctrl.onZoomChange,
                                valueRange = ctrl.caps.minZoom..ctrl.caps.maxZoom.coerceAtLeast(4f)
                            )

                            // Focus Mode
                            Text("Focus Mode", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FocusModeOption.entries.forEach { fm ->
                                    val enabled = fm != FocusModeOption.MANUAL || ctrl.caps.supportsManualFocus
                                    FilterChip(
                                        selected = ctrl.focusMode == fm,
                                        enabled = enabled,
                                        onClick = { onSetFocusMode(fm) },
                                        label = { Text(fm.label) }
                                    )
                                }
                            }
                            if (ctrl.focusMode == FocusModeOption.MANUAL && ctrl.caps.supportsManualFocus) {
                                GradeSliderRow(
                                    label = "Focus Distance",
                                    valueText = if (ctrl.manualFocusNorm > 0.85f) "∞" else "${(ctrl.manualFocusNorm * 100).roundToInt()}%",
                                    value = ctrl.manualFocusNorm,
                                    range = 0f..1f,
                                    onChange = onManualFocusNormChange
                                )
                            }

                            // Manual ISO & Shutter Speed (Pro Sensor gated cleanly)
                            Text(
                                text = if (ctrl.caps.supportsManualSensor) "Manual ISO & Shutter (Active in PRO Mode)"
                                else "Manual ISO/Shutter locked on this camera HAL",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                            val isoSteps = listOf(0, 100, 200, 400, 800, 1600, 3200)
                                .filter { it == 0 || it in ctrl.caps.isoMin..ctrl.caps.isoMax }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(isoSteps) { iso ->
                                    FilterChip(
                                        selected = ctrl.proIso == iso,
                                        enabled = ctrl.caps.supportsManualSensor,
                                        onClick = { onProIsoChange(iso) },
                                        label = { Text(if (iso == 0) "ISO Auto" else "ISO $iso") }
                                    )
                                }
                            }
                            val shutterSteps = listOf(
                                0L to "Auto",
                                1_000_000L to "1/1000s",
                                4_000_000L to "1/250s",
                                16_666_666L to "1/60s",
                                33_333_333L to "1/30s",
                                125_000_000L to "1/8s"
                            ).filter { (ns, _) -> ns == 0L || ns in ctrl.caps.shutterMinNs..ctrl.caps.shutterMaxNs }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(shutterSteps) { (ns, lbl) ->
                                    FilterChip(
                                        selected = ctrl.proShutterNs == ns,
                                        enabled = ctrl.caps.supportsManualSensor,
                                        onClick = { onProShutterChange(ns) },
                                        label = { Text(lbl) }
                                    )
                                }
                            }

                            // Kelvin WB
                            GradeSliderRow(
                                label = "White Balance",
                                valueText = if (ctrl.proKelvin == 5500) "Auto (5500K)" else "${ctrl.proKelvin}K",
                                value = ctrl.proKelvin.toFloat(),
                                range = 2500f..8000f
                            ) { onProKelvinChange(it.roundToInt()) }
                        }
                    }

                    else -> {
                        VideoSpecsDrawer(
                            capabilities = ctrl.videoCapabilities,
                            config = ctrl.videoConfig,
                            hasAudioPermission = ctrl.hasAudioPermission,
                            hapticsEnabled = ctrl.prefs.hapticsEnabled,
                            onUpdateConfig = onUpdateVideoConfig,
                            onRequestAudioPermission = onRequestAudioPermission,
                            onClose = onDismissSettingsSheet
                        )
                    }
                }
            }
        }
    }

    // 3. SHOOTING MODE PICKER SHEET
    if (showModeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissModeSheet,
            sheetState = sheetState,
            containerColor = colors.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select Camera Mode", style = MaterialTheme.typography.titleLarge)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CameraCaptureMode.entries.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { mode ->
                                val selected = ctrl.captureMode == mode
                                Surface(
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        ctrl.onSelectCaptureMode(mode)
                                        onDismissModeSheet()
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
                                    ) {
                                        Text(
                                            mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) colors.onPrimaryContainer else colors.onSurface
                                        )
                                        Text(
                                            mode.badge,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            color = if (selected) colors.primary else colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        onDismissModeSheet()
                        ctrl.onImportPhoto()
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Import Photo to Develop")
                }
            }
        }
    }

    if (showSaveRecipeDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveRecipeDialog = false },
            title = { Text("Save Custom Film Recipe") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(28) },
                    label = { Text("Recipe name") },
                    placeholder = { Text("Warm 400 Formula") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomRecipe(name)
                        showSaveRecipeDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveRecipeDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSaveSetupDialog) {
        var setupName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveSetupDialog = false },
            title = { Text("Save Camera Setup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Saves ${aspectRatioDisplayLabel(ctrl.aspectRatio, ctrl.prefs.customAspectW, ctrl.prefs.customAspectH)}, ${ctrl.prefs.cameraMegapixel.label}, sharpen, grain & ${ctrl.prefs.exportFormat.label}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = setupName,
                        onValueChange = { setupName = it.take(28) },
                        label = { Text("Setup name") },
                        placeholder = { Text("Street 35mm") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveQuickSetup(setupName)
                        showSaveSetupDialog = false
                    },
                    enabled = setupName.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveSetupDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FilledTonalBadgeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
private fun GradeSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary
            )
        )
    }
}

private fun formatSigned(v: Float): String =
    String.format(Locale.US, "%+d%%", (v * 100f).roundToInt())
