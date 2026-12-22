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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import com.example.data.model.CameraCaptureMode
import com.example.data.model.CameraModeCategory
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
import com.example.data.model.ShootOrientation
import com.example.data.model.TimerOption
import com.example.data.model.VideoStabilizationMode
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
    val batteryIsCharging: Boolean = false,
    val livePreviewFps: Float = 0f,
    val recordingFps: Float = 0f,
    val doubleExposureReady: Boolean = false,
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
    val shootOrientation: ShootOrientation = ShootOrientation.AUTO,
    val effectiveIsPortrait: Boolean = true,
    val onCycleShootOrientation: () -> Unit = {},
    val onToggleUnlock60Fps: (Boolean) -> Unit = {},
    val onSelectStabilizationMode: (VideoStabilizationMode) -> Unit = {}
)

@Composable
fun rememberBatteryStatus(): Pair<Int, Boolean> {
    val context = LocalContext.current
    fun readFromIntent(intent: Intent?): Pair<Int, Boolean>? {
        if (intent == null) return null
        val rawLevel = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val rawScale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (rawLevel >= 0 && rawScale > 0) {
            ((rawLevel * 100f) / rawScale).roundToInt().coerceIn(1, 100)
        } else null
        return pct?.let { it to charging }
    }

    var state by remember {
        val sticky = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val parsed = readFromIntent(sticky)
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val initialPct = parsed?.first
            ?: bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 1..100 }
            ?: 100
        val initialCharging = parsed?.second ?: (bm?.isCharging == true)
        mutableStateOf(initialPct to initialCharging)
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                readFromIntent(intent)?.let { state = it }
            }
        }
        runCatching { context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
    return state
}

@Composable
fun rememberBatteryPercent(): Int = rememberBatteryStatus().first

/**
 * Shared real Android battery bars icon + real-time numeric percentage rendered cleanly on viewfinder HUDs.
 */
@Composable
fun ViewfinderBatteryBars(
    percent: Int,
    tint: Color = Color.White,
    isCharging: Boolean = false,
    modifier: Modifier = Modifier
) {
    val filledBars = ((percent + 18) / 25).coerceIn(1, 4)
    val effectiveTint = when {
        isCharging -> Color(0xFF16A34A)
        percent <= 15 -> MaterialTheme.colorScheme.error
        else -> tint
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(1.6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .border(1.2.dp, effectiveTint, RoundedCornerShape(4.dp))
                    .padding(horizontal = 2.4.dp, vertical = 2.dp)
            ) {
                for (i in 1..4) {
                    Box(
                        modifier = Modifier
                            .size(width = 2.6.dp, height = 6.5.dp)
                            .background(
                                if (i <= filledBars) effectiveTint else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(1.dp)
                            )
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(width = 2.dp, height = 4.5.dp)
                    .background(effectiveTint, RoundedCornerShape(topEnd = 1.dp, bottomEnd = 1.dp))
            )
        }
        Text(
            text = if (isCharging) "${percent}%+" else "${percent}%",
            color = effectiveTint,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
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

        // In-viewfinder camera recovery screen (fully opaque M3 surface)
        if (ctrl.cameraError != null) {
            val colors = MaterialTheme.colorScheme
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surfaceContainerLow)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.primaryContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = "Viewfinder Interrupted",
                        color = colors.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = ctrl.cameraError,
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = ctrl.onRetryCamera,
                            shape = CircleShape,
                            modifier = Modifier.testTag("retry_camera_button")
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Retry")
                        }
                        OutlinedButton(
                            onClick = ctrl.onImportPhoto,
                            shape = CircleShape,
                            modifier = Modifier.testTag("camera_import_fallback_button")
                        ) {
                            Text("Import Photo")
                        }
                    }
                }
            }
        } else if (ctrl.isSafePreviewActive) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "SAFE PREVIEW",
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

        // Theme-paradigm HUD (Pro Master, Master Rangefinder, Retro 90s)
        ParadigmViewfinderOverlay(
            paradigm = com.example.ui.theme.MemoriesssThemeSpec.uiParadigm,
            isVideoMode = ctrl.captureMode == CameraCaptureMode.VIDEO,
            isRecording = ctrl.isRecordingVideo,
            proIso = ctrl.proIso,
            proKelvin = ctrl.proKelvin,
            exposureBias = ctrl.exposureBias,
            memoryCount = ctrl.memoriesCount,
            videoConfig = ctrl.videoConfig,
            batteryPercent = ctrl.batteryPercent,
            batteryIsCharging = ctrl.batteryIsCharging,
            modifier = Modifier.fillMaxSize()
        )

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
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = "Unlock AF", tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("AE/AF", color = MaterialTheme.colorScheme.onTertiaryContainer, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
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
            actualFps = if (ctrl.recordingFps > 0.5f) ctrl.recordingFps else ctrl.livePreviewFps,
            targetFps = ctrl.videoConfig.fps,
            onTogglePause = ctrl.onTogglePauseVideo,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Panorama & 360° frame progress & stitch pill (Opaque M3 surface)
        if (ctrl.captureMode.isPanoramaFamily && ctrl.panoramaFrames.isNotEmpty()) {
            val maxPanoFrames = if (ctrl.captureMode == CameraCaptureMode.PANO_360) 6 else 4
            val colors = MaterialTheme.colorScheme
            Surface(
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, colors.outlineVariant),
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
                        "${ctrl.captureMode.badge} ${ctrl.panoramaFrames.size}/$maxPanoFrames",
                        color = colors.onSurface,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (ctrl.panoramaFrames.size >= 2) {
                        Surface(onClick = ctrl.onFinishPanorama, shape = CircleShape, color = colors.primary) {
                            Text("Stitch", color = colors.onPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                    Surface(onClick = ctrl.onCancelPanorama, shape = CircleShape, color = colors.secondaryContainer) {
                        Text("Clear", color = colors.onSecondaryContainer, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
        }

        // Double Exposure 1/2 -> 2/2 blend badge
        if (ctrl.captureMode == CameraCaptureMode.DOUBLE_EXPOSURE && !ctrl.isRecordingVideo) {
            val colors = MaterialTheme.colorScheme
            Surface(
                color = if (ctrl.doubleExposureReady) colors.primaryContainer else colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, if (ctrl.doubleExposureReady) colors.primary else colors.outlineVariant),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                Text(
                    text = if (ctrl.doubleExposureReady) "DBL EXP 1/2 · Shoot 2nd Frame" else "DBL EXP · Shoot 1st Frame",
                    color = if (ctrl.doubleExposureReady) colors.onPrimaryContainer else colors.onSurface,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Photo Booth multi-cut progress pill (Opaque M3 surface)
        if (ctrl.captureMode == CameraCaptureMode.BOOTH && !ctrl.isRecordingVideo) {
            val colors = MaterialTheme.colorScheme
            Surface(
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, colors.outlineVariant),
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
                        color = colors.onSurface,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    listOf(2, 3, 4).forEach { count ->
                        val active = ctrl.boothTargetShots == count
                        Surface(
                            onClick = { if (!ctrl.isBoothRunning) ctrl.onSelectBoothCount(count) },
                            shape = CircleShape,
                            color = if (active) colors.primary else colors.surfaceContainerHighest
                        ) {
                            Text(
                                text = "$count",
                                color = if (active) colors.onPrimary else colors.onSurface,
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

        // Timer countdown badge (Opaque M3 surface)
        AnimatedVisibility(
            visible = ctrl.isCountingDown && ctrl.countdownRemaining > 0,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val colors = MaterialTheme.colorScheme
            Surface(
                shape = CircleShape,
                color = colors.primaryContainer,
                border = BorderStroke(2.dp, colors.primary),
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${ctrl.countdownRemaining}",
                        color = colors.onPrimaryContainer,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
            }
        }

        // Night stack or burst progress badge (Opaque M3 surface)
        if (ctrl.nightStackProgress > 0 || ctrl.isBursting) {
            val colors = MaterialTheme.colorScheme
            Surface(
                shape = CircleShape,
                color = colors.inverseSurface,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 64.dp)
            ) {
                Text(
                    text = if (ctrl.isBursting) "BURST ${ctrl.burstCount}/10" else "NIGHT STACK ${ctrl.nightStackProgress}/3",
                    color = colors.inversePrimary,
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
    onApplyQuickSetup: (com.example.data.model.SavedSettingsProfile) -> Unit,
    onToggleUnlock60Fps: (Boolean) -> Unit = {},
    onSelectStabilizationMode: (VideoStabilizationMode) -> Unit = {},
    onSelectShootOrientation: (ShootOrientation) -> Unit = {}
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
                                                .border(1.dp, colors.outline, CircleShape)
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
                        Text("Camera Controls & Lab", style = MaterialTheme.typography.titleLarge)
                        Text(ctrl.caps.lensSpecLabel, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = colors.onSurfaceVariant)
                    }
                    FilledTonalBadgeButton(
                        icon = Icons.Outlined.BookmarkAdd,
                        label = "Save Setup",
                        onClick = { showSaveSetupDialog = true }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = settingsTab == 0, onClick = { settingsTab = 0 }, label = { Text("Optics & Setup") })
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
                            isPortraitOrientation = ctrl.effectiveIsPortrait,
                            onUpdateConfig = onUpdateVideoConfig,
                            onRequestAudioPermission = onRequestAudioPermission,
                            onToggleUnlock60Fps = onToggleUnlock60Fps,
                            onSelectStabilizationMode = onSelectStabilizationMode,
                            onSelectShootOrientation = onSelectShootOrientation,
                            onClose = onDismissSettingsSheet
                        )
                    }
                }
            }
        }
    }

    // 3. CATEGORIZED 36-MODE CREATIVE PICKER SHEET (V8.9ULTRAELITE)
    if (showModeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var selectedCategory by remember { mutableStateOf(CameraModeCategory.ALL) }
        val filteredModes = remember(selectedCategory) {
            if (selectedCategory == CameraModeCategory.ALL) CameraCaptureMode.entries
            else CameraCaptureMode.entries.filter { it.category == selectedCategory }
        }
        ModalBottomSheet(
            onDismissRequest = onDismissModeSheet,
            sheetState = sheetState,
            containerColor = colors.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Camera Modes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "${filteredModes.size} of ${CameraCaptureMode.entries.size} unique creative modes",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Surface(shape = CircleShape, color = colors.primaryContainer) {
                        Text(
                            text = "V8.9",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(CameraModeCategory.entries) { cat ->
                        val active = selectedCategory == cat
                        Surface(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                selectedCategory = cat
                            },
                            shape = CircleShape,
                            color = if (active) colors.primary else colors.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (active) colors.primary else colors.outlineVariant),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mode_cat_${cat.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) colors.onPrimary else colors.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 142.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 380.dp)
                ) {
                    items(filteredModes, key = { it.name }) { mode ->
                        val selected = ctrl.captureMode == mode
                        Surface(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                ctrl.onSelectCaptureMode(mode)
                                onDismissModeSheet()
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 66.dp)
                                .animateItem()
                                .testTag("picker_mode_${mode.name.lowercase()}")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        mode.badge,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) colors.primary else colors.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    if (selected) {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = "Selected mode",
                                            tint = colors.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    mode.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 10.5.sp,
                                    color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.85f) else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDismissModeSheet()
                        ctrl.onImportPhoto()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("mode_sheet_import_button")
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
