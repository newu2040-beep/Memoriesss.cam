package com.example.ui.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.location.Geocoder
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.OrientationEventListener
import android.view.Surface
import android.view.ViewGroup
import android.util.Range
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.media.MemoriesssSoundEngine
import com.example.data.model.AspectRatioOption
import com.example.data.model.CameraCaptureMode
import com.example.data.model.FlashModeOption
import com.example.data.model.FocusModeOption
import com.example.data.model.PhotoAdjustments
import com.example.data.model.ShootOrientation
import com.example.data.model.TimerOption
import com.example.data.model.VideoStabilizationMode
import com.example.data.model.resolveAspectRatio
import com.example.processing.CameraModeProcessor
import com.example.processing.FilmFilters
import com.example.processing.RealTimeLut3D
import com.example.ui.AppTab
import com.example.ui.MemoriesssViewModel
import com.example.ui.components.ExpressiveScallopShape
import com.example.ui.theme.MemoriesssThemeSpec
import com.example.video.GlLutVideoRecorder
import com.example.video.VideoCapabilitiesProber
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

private suspend fun Context.awaitCameraProvider(): ProcessCameraProvider =
    suspendCancellableCoroutine { cont ->
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener(
            {
                try {
                    if (cont.isActive) cont.resume(future.get())
                } catch (t: Throwable) {
                    if (cont.isActive) cont.resumeWithException(t)
                }
            },
            ContextCompat.getMainExecutor(this)
        )
    }

@androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
@Composable
fun CameraScreen(
    viewModel: MemoriesssViewModel,
    bottomBarPadding: PaddingValues
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val styleSpec = MemoriesssThemeSpec
    val colors = MaterialTheme.colorScheme

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val memories by viewModel.allMemories.collectAsStateWithLifecycle()
    val activeFilterId by viewModel.cameraFilterId.collectAsStateWithLifecycle()
    val activeFilterIntensity by viewModel.cameraFilterIntensity.collectAsStateWithLifecycle()
    val exposureBias by viewModel.cameraExposureBias.collectAsStateWithLifecycle()
    val brightnessBias by viewModel.cameraBrightnessBias.collectAsStateWithLifecycle()
    val challengeActive by viewModel.cameraChallengeActive.collectAsStateWithLifecycle()
    val captureMode by viewModel.cameraCaptureMode.collectAsStateWithLifecycle()
    val ultraSteady by viewModel.ultraSteadyEnabled.collectAsStateWithLifecycle()
    val ultraFocus by viewModel.ultraFocusEnabled.collectAsStateWithLifecycle()
    val proIso by viewModel.proIso.collectAsStateWithLifecycle()
    val proShutterNs by viewModel.proShutterNs.collectAsStateWithLifecycle()
    val proKelvin by viewModel.proKelvin.collectAsStateWithLifecycle()
    val panoramaFrames by viewModel.panoramaFrames.collectAsStateWithLifecycle()
    val cameraWayshots by viewModel.cameraEffectStack.collectAsStateWithLifecycle()
    val importedLuts by viewModel.importedLuts.collectAsStateWithLifecycle()
    val activeLutEntry by viewModel.activeLutEntry.collectAsStateWithLifecycle()
    val activeLut3D by viewModel.activeLut3D.collectAsStateWithLifecycle()
    val activeLutIntensity by viewModel.activeLutIntensity.collectAsStateWithLifecycle()

    val gradeContrast by viewModel.cameraContrast.collectAsStateWithLifecycle()
    val gradeSaturation by viewModel.cameraSaturation.collectAsStateWithLifecycle()
    val gradeVibrance by viewModel.cameraVibrance.collectAsStateWithLifecycle()
    val gradeTint by viewModel.cameraTint.collectAsStateWithLifecycle()
    val gradeHighlights by viewModel.cameraHighlights.collectAsStateWithLifecycle()
    val gradeShadows by viewModel.cameraShadows.collectAsStateWithLifecycle()
    val gradeVignette by viewModel.cameraVignette.collectAsStateWithLifecycle()
    val gradeGlow by viewModel.cameraGlow.collectAsStateWithLifecycle()
    val gradeGrainLive by viewModel.cameraGrainLive.collectAsStateWithLifecycle()
    val adjustmentsLocked by viewModel.cameraAdjustmentsLocked.collectAsStateWithLifecycle()

    val videoCapabilities by viewModel.videoCapabilities.collectAsStateWithLifecycle()
    val videoConfig by viewModel.videoConfig.collectAsStateWithLifecycle()
    val isRecordingVideo by viewModel.isRecordingVideo.collectAsStateWithLifecycle()
    val isVideoPaused by viewModel.isVideoPaused.collectAsStateWithLifecycle()
    val videoDurationMs by viewModel.videoDurationMs.collectAsStateWithLifecycle()
    val videoAudioPeak by viewModel.videoAudioPeak.collectAsStateWithLifecycle()
    val livePreviewFps by viewModel.livePreviewFps.collectAsStateWithLifecycle()
    val recordingFps by viewModel.recordingFps.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (!granted) {
            viewModel.emitMessage("Mic denied — video will record silently")
        }
    }

    var cameraError by remember { mutableStateOf<String?>(null) }
    var hardwareCaps by remember { mutableStateOf(CameraHardwareCaps()) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashMode by remember(prefs.defaultFlash) { mutableStateOf(prefs.defaultFlash) }
    var aspectRatio by remember(prefs.defaultAspectRatio) { mutableStateOf(prefs.defaultAspectRatio) }
    var gridMode by remember(prefs.gridMode) { mutableStateOf(prefs.gridMode) }
    var timerOption by remember(prefs.defaultTimer) { mutableStateOf(prefs.defaultTimer) }
    var focusMode by remember(prefs.defaultFocusMode) { mutableStateOf(prefs.defaultFocusMode) }
    var manualFocusNorm by remember { mutableFloatStateOf(0.5f) }

    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var lutSplitCompare by remember { mutableStateOf(false) }
    var activeRecorder by remember { mutableStateOf<GlLutVideoRecorder?>(null) }

    // Physical device tilt listener for vertical / horizontal shooting
    var sensorRotation by remember { mutableIntStateOf(Surface.ROTATION_0) }
    DisposableEffect(context) {
        val listener = object : OrientationEventListener(context, SensorManager.SENSOR_DELAY_UI) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return
                val nextRot = when {
                    orientation >= 315 || orientation < 45 -> Surface.ROTATION_0
                    orientation in 45..134 -> Surface.ROTATION_270
                    orientation in 135..224 -> Surface.ROTATION_180
                    else -> Surface.ROTATION_90
                }
                if (nextRot != sensorRotation) sensorRotation = nextRot
            }
        }
        if (listener.canDetectOrientation()) listener.enable()
        onDispose { listener.disable() }
    }
    val effectiveIsPortrait = when (prefs.shootOrientation) {
        ShootOrientation.VERTICAL -> true
        ShootOrientation.HORIZONTAL -> false
        ShootOrientation.AUTO -> sensorRotation == Surface.ROTATION_0 || sensorRotation == Surface.ROTATION_180
    }
    val targetCaptureRotation = when (prefs.shootOrientation) {
        ShootOrientation.VERTICAL -> Surface.ROTATION_0
        ShootOrientation.HORIZONTAL -> if (sensorRotation == Surface.ROTATION_270) Surface.ROTATION_270 else Surface.ROTATION_90
        ShootOrientation.AUTO -> sensorRotation
    }

    // Modal bottom sheets shared cleanly by all three camera bodies
    var showFilmSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var settingsSheetInitialTab by remember { mutableIntStateOf(0) }
    var showModeSheet by remember { mutableStateOf(false) }

    var isCountingDown by remember { mutableStateOf(false) }
    var countdownRemaining by remember { mutableIntStateOf(0) }
    var isCapturing by remember { mutableStateOf(false) }
    var isBursting by remember { mutableStateOf(false) }
    var burstCount by remember { mutableIntStateOf(0) }
    var nightStackProgress by remember { mutableIntStateOf(0) }
    var flashPulseAlpha by remember { mutableFloatStateOf(0f) }

    val isVideoMode = captureMode == CameraCaptureMode.VIDEO
    val isBoothMode = captureMode == CameraCaptureMode.BOOTH
    var boothTargetShots by remember { mutableIntStateOf(4) }
    var isBoothRunning by remember { mutableStateOf(false) }
    val boothCapturedFiles = remember { mutableStateListOf<File>() }
    var boothLocationLabel by remember { mutableStateOf("") }
    var doubleExpFirstFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(captureMode) {
        if (captureMode != CameraCaptureMode.DOUBLE_EXPOSURE) {
            val stale = doubleExpFirstFile
            if (stale != null) {
                doubleExpFirstFile = null
                withContext(Dispatchers.IO) { runCatching { stale.delete() } }
            }
        }
    }

    var focusTapOffset by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    var isUltraFocusLocked by remember { mutableStateOf(false) }
    val focusScale = remember { Animatable(1.4f) }
    val shutterScale = remember { Animatable(1f) }

    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var forceSafePreview by remember { mutableStateOf(false) }
    var glFirstFrameRendered by remember { mutableStateOf(false) }
    var previewBindNonce by remember { mutableIntStateOf(0) }
    val preferSafePreview = forceSafePreview

    val persistentGlView = remember(context) {
        LutCameraGLView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            autoReleaseOnDetach = false
            onGlError = { reason ->
                if (!forceSafePreview) {
                    forceSafePreview = true
                    viewModel.emitMessage("Switched to Safe Preview ($reason)")
                }
            }
            onFirstFrameRendered = {
                glFirstFrameRendered = true
            }
            onSurfaceRecreated = {
                glFirstFrameRendered = false
                previewBindNonce++
            }
            onMeasuredFps = { fps ->
                viewModel.updateLivePreviewFps(fps)
            }
        }
    }
    val persistentPreviewView = remember(context) {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val activeGlView: LutCameraGLView? = if (!preferSafePreview) persistentGlView else null

    DisposableEffect(Unit) {
        onDispose {
            persistentGlView.releaseResources()
        }
    }

    DisposableEffect(preferSafePreview, lifecycleOwner) {
        if (!preferSafePreview && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            persistentGlView.onResume()
            persistentGlView.requestRender()
        }
        val observer = LifecycleEventObserver { _, event ->
            if (!preferSafePreview) {
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        persistentGlView.onResume()
                        persistentGlView.requestRender()
                    }
                    Lifecycle.Event.ON_PAUSE -> persistentGlView.onPause()
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (!preferSafePreview) {
                persistentGlView.onPause()
            }
        }
    }

    // Watchdog: if GL texture receives zero frames within 2.6s after binding, auto-switch to Safe PreviewView
    LaunchedEffect(hasCameraPermission, useFrontCamera, preferSafePreview, cameraError, previewBindNonce) {
        if (!hasCameraPermission || preferSafePreview || cameraError != null) return@LaunchedEffect
        if (glFirstFrameRendered) return@LaunchedEffect
        delay(2600L)
        if (!glFirstFrameRendered && cameraError == null && cameraRef != null) {
            forceSafePreview = true
            viewModel.emitMessage("Switched viewfinder to Safe Preview mode")
        }
    }

    val extraDigitalZoom = remember(zoomRatio, hardwareCaps.maxZoom) {
        (zoomRatio / hardwareCaps.maxZoom.coerceAtLeast(1f)).coerceAtLeast(1f)
    }
    val actionLockMargin = if (
        captureMode == CameraCaptureMode.VIDEO &&
        videoConfig.stabilizationMode == VideoStabilizationMode.ACTION_LOCK &&
        zoomRatio <= 1.02f
    ) 1.06f else 1f
    val smoothedZoomScale by animateFloatAsState(
        targetValue = (extraDigitalZoom * actionLockMargin).coerceAtLeast(1f),
        animationSpec = if ((ultraSteady && zoomRatio >= 5f) || actionLockMargin > 1f) {
            spring(dampingRatio = 0.88f, stiffness = 220f)
        } else {
            tween(durationMillis = 120)
        },
        label = "smoothedZoomScale"
    )

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) cameraError = null
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.importPhotoFromUri(it) }
    }

    val lutPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importRealTimeLutFromUri(it, applyToCamera = true) }
    }

    // Upload genuine 3D LUT cube straight onto OpenGL ES 3.0 sampler3D texture
    LaunchedEffect(activeLut3D, activeFilterId, activeFilterIntensity, activeGlView) {
        val glv = activeGlView ?: return@LaunchedEffect
        val cube = activeLut3D ?: withContext(Dispatchers.Default) {
            RealTimeLut3D.fromFilmFilter(
                FilmFilters.byId(activeFilterId),
                PhotoAdjustments(filterId = activeFilterId, filterIntensity = activeFilterIntensity),
                size = 17
            )
        }
        glv.setLut3D(cube)
    }

    // Update live GPU shader uniforms (LUT + color grade + grain + film halation glow + split compare)
    LaunchedEffect(
        activeLut3D, activeLutIntensity, exposureBias, brightnessBias,
        captureMode, proKelvin, lutSplitCompare, activeGlView,
        activeFilterId, activeFilterIntensity,
        gradeContrast, gradeSaturation, gradeVibrance, gradeTint,
        gradeHighlights, gradeShadows, gradeVignette, gradeGlow, gradeGrainLive, prefs.cameraGrain
    ) {
        val glv = activeGlView ?: return@LaunchedEffect
        val spec = FilmFilters.byId(activeFilterId)
        val liveTempDelta = if (proKelvin != 5500) {
            ((proKelvin - 5500) / 2500f).coerceIn(-0.8f, 0.8f)
        } else 0f
        val nightLift = if (captureMode == CameraCaptureMode.NIGHT) 0.14f else 0f
        val halationGlow = (gradeGlow + spec.halation * activeFilterIntensity * 0.45f).coerceIn(0f, 1f)
        glv.setShaderParams(
            lutIntensity = if (activeLut3D != null) activeLutIntensity else 1f,
            exposureBias = exposureBias * 0.4f + nightLift,
            brightnessBias = brightnessBias * 0.4f,
            tempDelta = liveTempDelta,
            splitCompare = if (lutSplitCompare) 0.5f else 0f,
            contrast = gradeContrast,
            saturation = gradeSaturation,
            vibrance = gradeVibrance,
            tintDelta = gradeTint,
            highlights = gradeHighlights,
            shadows = gradeShadows,
            vignette = gradeVignette,
            grain = maxOf(prefs.cameraGrain, gradeGrainLive),
            glow = halationGlow,
            modeFx = captureMode.glModeId
        )
    }

    LaunchedEffect(aspectRatio, videoConfig.aspectRatio, activeGlView) {
        activeGlView?.requestRender()
    }

    // Apply optical / ultra-wide hardware zoom ratio
    LaunchedEffect(zoomRatio, hardwareCaps.minZoom, hardwareCaps.maxZoom, cameraRef) {
        cameraRef?.cameraControl?.setZoomRatio(zoomRatio.coerceIn(hardwareCaps.minZoom, hardwareCaps.maxZoom))
    }

    var didOverrideCamera2 by remember { mutableStateOf(false) }

    // Camera2 interop: focus mode, manual ISO/shutter, video FPS, stabilization modes & AE/AWB lock
    LaunchedEffect(
        focusMode, manualFocusNorm, captureMode, proIso, proShutterNs, ultraSteady, zoomRatio,
        adjustmentsLocked, videoConfig.fps, videoConfig.stabilizationMode, cameraRef, preferSafePreview
    ) {
        val cam = cameraRef ?: return@LaunchedEffect
        val c2Control = runCatching { Camera2CameraControl.from(cam.cameraControl) }.getOrNull()
        val c2Info = runCatching { Camera2CameraInfo.from(cam.cameraInfo) }.getOrNull()

        val effectiveFocus = if (captureMode == CameraCaptureMode.MICRO) FocusModeOption.MACRO else focusMode
        val needManualAe = captureMode == CameraCaptureMode.PRO && hardwareCaps.supportsManualSensor && (proIso > 0 || proShutterNs > 0L)
        val stabMode = if (captureMode == CameraCaptureMode.VIDEO) {
            videoConfig.stabilizationMode
        } else if (ultraSteady || zoomRatio >= 5f) {
            VideoStabilizationMode.CINEMA_HYBRID
        } else {
            VideoStabilizationMode.OFF
        }
        val needSteady = hardwareCaps.supportsStabilization && (captureMode == CameraCaptureMode.VIDEO || stabMode != VideoStabilizationMode.OFF)
        val needManualAf = effectiveFocus == FocusModeOption.MANUAL && hardwareCaps.supportsManualFocus
        val needVideoFps = captureMode == CameraCaptureMode.VIDEO
        val needAeAwbLock = adjustmentsLocked

        if (!needManualAe && !needSteady && !needManualAf && !needVideoFps && !needAeAwbLock) {
            if (didOverrideCamera2) {
                didOverrideCamera2 = false
                runCatching { c2Control?.clearCaptureRequestOptions() }
            }
        } else if (c2Control != null) {
            didOverrideCamera2 = true
            runCatching {
                val builder = CaptureRequestOptions.Builder()
                if (needManualAf) {
                    val minDist = hardwareCaps.minFocusDistance
                    if (minDist > 0f) {
                        val focusDist = (1f - manualFocusNorm.coerceIn(0f, 1f)) * minDist
                        builder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                        builder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, focusDist)
                    }
                }
                if (needManualAe) {
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
                    if (proIso > 0) {
                        builder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, proIso.coerceIn(hardwareCaps.isoMin, hardwareCaps.isoMax))
                    }
                    if (proShutterNs > 0L) {
                        builder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, proShutterNs.coerceIn(hardwareCaps.shutterMinNs, hardwareCaps.shutterMaxNs))
                    }
                }
                if (needAeAwbLock) {
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, true)
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_LOCK, true)
                }
                if (needVideoFps) {
                    val ranges = c2Info?.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                    val best = ranges?.toList()?.let { VideoCapabilitiesProber.pickBestFpsRange(it, videoConfig.fps) }
                    if (best != null) {
                        builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, best)
                    }
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_CAPTURE_INTENT, CaptureRequest.CONTROL_CAPTURE_INTENT_VIDEO_RECORD)
                }
                if (needSteady) {
                    val vCaps = videoCapabilities
                    val eisOk = vCaps?.supportsEisHardware ?: true
                    val oisOk = vCaps?.supportsOisHardware ?: false
                    val previewStabOk = (vCaps?.supportsPreviewStabHardware ?: false) && Build.VERSION.SDK_INT >= 33
                    when (stabMode) {
                        VideoStabilizationMode.OFF -> {
                            builder.setCaptureRequestOption(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE, CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF)
                            if (oisOk) builder.setCaptureRequestOption(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE, CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_OFF)
                        }
                        VideoStabilizationMode.STANDARD_EIS -> {
                            if (eisOk) builder.setCaptureRequestOption(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE, CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON)
                        }
                        VideoStabilizationMode.OPTICAL_OIS -> {
                            builder.setCaptureRequestOption(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE, CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF)
                            if (oisOk) builder.setCaptureRequestOption(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE, CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON)
                        }
                        VideoStabilizationMode.CINEMA_HYBRID -> {
                            if (eisOk) builder.setCaptureRequestOption(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE, CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON)
                            if (oisOk) builder.setCaptureRequestOption(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE, CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON)
                        }
                        VideoStabilizationMode.PREVIEW_STABILIZED,
                        VideoStabilizationMode.ACTION_LOCK -> {
                            val eisMode = when {
                                previewStabOk -> 2
                                eisOk -> CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON
                                else -> CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF
                            }
                            builder.setCaptureRequestOption(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE, eisMode)
                            if (oisOk) builder.setCaptureRequestOption(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE, CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON)
                        }
                    }
                }
                c2Control.setCaptureRequestOptions(builder.build())
            }
        }

        if (effectiveFocus == FocusModeOption.MACRO) {
            runCatching {
                val centerPoint = if (preferSafePreview) {
                    val w = persistentPreviewView.width.coerceAtLeast(1) / 2f
                    val h = persistentPreviewView.height.coerceAtLeast(1) / 2f
                    persistentPreviewView.meteringPointFactory.createPoint(w, h)
                } else {
                    val w = persistentGlView.width.coerceAtLeast(1) / 2f
                    val h = persistentGlView.height.coerceAtLeast(1) / 2f
                    persistentGlView.getMeteringPointFactory().createPoint(w, h)
                }
                val action = FocusMeteringAction.Builder(centerPoint, FocusMeteringAction.FLAG_AF)
                    .disableAutoCancel()
                    .build()
                cam.cameraControl.startFocusAndMetering(action)
            }
        }
    }

    LaunchedEffect(exposureBias, captureMode, cameraRef) {
        val cam = cameraRef ?: return@LaunchedEffect
        val range = cam.cameraInfo.exposureState.exposureCompensationRange
        if (cam.cameraInfo.exposureState.isExposureCompensationSupported) {
            val nightBoost = if (captureMode == CameraCaptureMode.NIGHT) 0.55f else 0f
            val totalBias = (exposureBias + nightBoost).coerceIn(-1f, 1f)
            val target = if (totalBias >= 0f) {
                (totalBias * range.upper).roundToInt()
            } else {
                (-totalBias * range.lower).roundToInt()
            }.coerceIn(range.lower, range.upper)
            cam.cameraControl.setExposureCompensationIndex(target)
        }
    }

    LaunchedEffect(flashMode, imageCaptureRef) {
        val ic = imageCaptureRef ?: return@LaunchedEffect
        ic.flashMode = when (flashMode) {
            FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
            FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
        }
    }

    LaunchedEffect(targetCaptureRotation, imageCaptureRef) {
        imageCaptureRef?.targetRotation = targetCaptureRotation
    }

    // Bind real CameraX preview + ImageCapture + probe genuine hardware capabilities with fallback ladder
    // Rebind cleanly when switching between photo & high-speed video FPS so HAL opens the right FPS session.
    val desiredPreviewFps = if (isVideoMode) videoConfig.fps else 30
    LaunchedEffect(hasCameraPermission, useFrontCamera, preferSafePreview, previewBindNonce, isVideoMode, desiredPreviewFps) {
        if (!hasCameraPermission) return@LaunchedEffect
        if (isRecordingVideo) return@LaunchedEffect
        persistentGlView.resetFpsCounter()
        val activeSurfaceProvider = if (preferSafePreview) {
            persistentPreviewView.surfaceProvider
        } else {
            glFirstFrameRendered = false
            persistentGlView.surfaceProvider
        }
        try {
            val provider = context.awaitCameraProvider()
            val previewBuilder = Preview.Builder()
            val cachedRanges = videoCapabilities?.sensorFpsRanges.orEmpty()
            val targetRange = if (isVideoMode) {
                VideoCapabilitiesProber.pickBestFpsRange(cachedRanges, desiredPreviewFps)
                    ?: Range(desiredPreviewFps.coerceAtMost(30), desiredPreviewFps)
            } else {
                VideoCapabilitiesProber.pickBestFpsRange(cachedRanges, 30)
            }
            if (isVideoMode) {
                targetRange?.let { previewBuilder.setTargetFrameRate(it) }
                runCatching {
                    Camera2Interop.Extender(previewBuilder).apply {
                        setCaptureRequestOption(CaptureRequest.CONTROL_CAPTURE_INTENT, CaptureRequest.CONTROL_CAPTURE_INTENT_VIDEO_RECORD)
                        targetRange?.let { setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, it) }
                    }
                }
            } else if (targetRange != null) {
                runCatching { previewBuilder.setTargetFrameRate(targetRange) }
            }
            val preview = previewBuilder.build().also {
                it.surfaceProvider = activeSurfaceProvider
            }
            val cxFlash = when (flashMode) {
                FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
                FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
                FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
            }

            val hasBack = runCatching { provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(true)
            val hasFront = runCatching { provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false)
            val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            val finalSelector = when {
                runCatching { provider.hasCamera(selector) }.getOrDefault(false) -> selector
                hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                else -> {
                    cameraError = "No camera hardware detected on this device."
                    return@LaunchedEffect
                }
            }

            runCatching { provider.unbindAll() }

            // In VIDEO mode, skip heavy MAXIMIZE_QUALITY ImageCapture binding so Camera2 HAL sustains real 60fps!
            var boundCapture: ImageCapture? = if (isVideoMode) null else {
                ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setFlashMode(cxFlash)
                    .build()
            }

            val camera = runCatching {
                if (boundCapture != null) {
                    provider.bindToLifecycle(lifecycleOwner, finalSelector, preview, boundCapture)
                } else {
                    provider.bindToLifecycle(lifecycleOwner, finalSelector, preview)
                }
            }.recoverCatching {
                runCatching { provider.unbindAll() }
                val fallbackPreview = Preview.Builder().build().also { it.surfaceProvider = activeSurfaceProvider }
                if (!isVideoMode) {
                    boundCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .setFlashMode(cxFlash)
                        .build()
                    provider.bindToLifecycle(lifecycleOwner, finalSelector, fallbackPreview, boundCapture)
                } else {
                    boundCapture = null
                    provider.bindToLifecycle(lifecycleOwner, finalSelector, fallbackPreview)
                }
            }.recoverCatching {
                runCatching { provider.unbindAll() }
                boundCapture = null
                provider.bindToLifecycle(lifecycleOwner, finalSelector, Preview.Builder().build().also { it.surfaceProvider = activeSurfaceProvider })
            }.getOrElse { throw it }

            cameraRef = camera
            imageCaptureRef = boundCapture
            runCatching { viewModel.probeVideoCapabilities(camera.cameraInfo) }

            val zState = runCatching { camera.cameraInfo.zoomState.value }.getOrNull()
            val minZ = zState?.minZoomRatio?.coerceIn(0.45f, 1f) ?: 1f
            val maxZ = zState?.maxZoomRatio?.coerceIn(1f, 20f) ?: 4f
            zoomRatio = zoomRatio.coerceIn(minZ, maxZ.coerceAtLeast(minZ))

            val evState = runCatching { camera.cameraInfo.exposureState }.getOrNull()
            val c2 = runCatching { Camera2CameraInfo.from(camera.cameraInfo) }.getOrNull()
            val capsList = runCatching {
                c2?.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.toList()
            }.getOrNull().orEmpty()
            val manualCap = CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR in capsList
            val isoRange = runCatching { c2?.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE) }.getOrNull()
            val expRange = runCatching { c2?.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE) }.getOrNull()
            val minFocus = runCatching { c2?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) }.getOrNull() ?: 0f
            val videoStabModes = runCatching { c2?.getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES) }.getOrNull()
            val oisModes = runCatching { c2?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION) }.getOrNull()
            val hasStab = (videoStabModes?.any { it != CameraCharacteristics.CONTROL_VIDEO_STABILIZATION_MODE_OFF } == true) ||
                (oisModes?.any { it != CameraCharacteristics.LENS_OPTICAL_STABILIZATION_MODE_OFF } == true)
            val focal = runCatching { c2?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull() }.getOrNull()
            val aperture = runCatching { c2?.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)?.firstOrNull() }.getOrNull()
            val lensDesc = buildString {
                if (focal != null) append("${focal.roundToInt()}mm") else append(if (useFrontCamera) "Front" else "Wide")
                if (aperture != null) append(" · f/${String.format(Locale.US, "%.1f", aperture)}")
            }

            hardwareCaps = CameraHardwareCaps(
                hasFlash = runCatching { camera.cameraInfo.hasFlashUnit() }.getOrDefault(false),
                hasFrontCamera = hasFront,
                hasBackCamera = hasBack,
                isEvSupported = evState?.isExposureCompensationSupported ?: false,
                evMin = evState?.exposureCompensationRange?.lower ?: -6,
                evMax = evState?.exposureCompensationRange?.upper ?: 6,
                evStep = evState?.exposureCompensationStep?.toFloat() ?: 0.33f,
                minZoom = minZ,
                maxZoom = maxZ,
                supportsManualSensor = manualCap,
                isoMin = isoRange?.lower ?: 100,
                isoMax = isoRange?.upper ?: 3200,
                shutterMinNs = expRange?.lower ?: 100_000L,
                shutterMaxNs = expRange?.upper ?: 250_000_000L,
                supportsManualFocus = minFocus > 0f,
                minFocusDistance = minFocus,
                supportsStabilization = hasStab,
                lensSpecLabel = lensDesc
            )
            cameraError = null
        } catch (t: Throwable) {
            cameraRef = null
            imageCaptureRef = null
            if (!preferSafePreview) {
                forceSafePreview = true
                viewModel.emitMessage("Switched viewfinder to Safe Preview")
            } else {
                val detail = t.message?.take(80)?.takeIf { it.isNotBlank() } ?: t::class.java.simpleName
                cameraError = "Camera preview unavailable ($detail)."
            }
        }
    }

    suspend fun captureRawAwait(capture: ImageCapture, prefix: String = "orig"): File? {
        val outputFile = viewModel.repository.createCaptureFile(prefix)
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        val ok = suspendCancellableCoroutine<Boolean> { cont ->
            capture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        if (cont.isActive) cont.resume(true)
                    }
                    override fun onError(exception: ImageCaptureException) {
                        if (cont.isActive) cont.resume(false)
                    }
                }
            )
        }
        return if (ok) outputFile else null
    }

    suspend fun captureSingleFileAwait(capture: ImageCapture): File? {
        MemoriesssSoundEngine.playShutter(prefs.cameraSoundStyle, prefs.silentShutter)
        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        scope.launch {
            shutterScale.animateTo(0.84f, spring(dampingRatio = 0.58f, stiffness = 600f))
            flashPulseAlpha = 0.9f
            shutterScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 420f))
            delay(130)
            flashPulseAlpha = 0f
        }
        val outputFile = captureRawAwait(capture, if (isBoothMode) "booth_raw" else "orig") ?: return null
        if (extraDigitalZoom > 1.03f || (ultraSteady && extraDigitalZoom > 1.01f)) {
            viewModel.repository.mediaStorage.cropForDigitalZoom(outputFile.absolutePath, extraDigitalZoom, ultraSteady)
        }
        val rawExactRatio = resolveAspectRatio(aspectRatio, prefs.customAspectW, prefs.customAspectH)
        val exactRatio = when {
            effectiveIsPortrait && rawExactRatio > 1.02f -> (1f / rawExactRatio).coerceIn(0.42f, 2.45f)
            !effectiveIsPortrait && rawExactRatio < 0.98f -> (1f / rawExactRatio).coerceIn(0.42f, 2.45f)
            else -> rawExactRatio
        }
        viewModel.repository.mediaStorage.cropToAspectRatio(outputFile.absolutePath, exactRatio)
        if (prefs.effectiveTargetMp > 0.5f) {
            viewModel.repository.mediaStorage.applyTargetMegapixels(outputFile.absolutePath, prefs.effectiveTargetMp)
        }
        return outputFile
    }

    fun finishBoothSequence() {
        val captured = boothCapturedFiles.toList()
        if (captured.isEmpty()) return
        val loc = boothLocationLabel
        boothCapturedFiles.clear()
        isBoothRunning = false
        isCountingDown = false
        countdownRemaining = 0
        viewModel.startPhotoBoothReview(
            files = captured,
            aspectRatio = aspectRatio,
            shotCount = if (captured.size == 2) 2 else if (captured.size == 3) 3 else boothTargetShots,
            locationLabel = loc
        )
    }

    fun runBoothSequence() {
        val capture = imageCaptureRef ?: run {
            viewModel.emitMessage("Camera unavailable — import photos instead.")
            return
        }
        if (isBoothRunning) {
            isBoothRunning = false
            isCountingDown = false
            countdownRemaining = 0
            if (boothCapturedFiles.size >= 2) finishBoothSequence()
            return
        }
        boothCapturedFiles.clear()
        isBoothRunning = true
        scope.launch {
            boothLocationLabel = if (prefs.enableLocationTag) fetchCoarseCityLabel(context) else ""
            val delaySec = if (timerOption == TimerOption.OFF) 3 else timerOption.seconds
            for (shot in 1..boothTargetShots) {
                if (!isBoothRunning) break
                isCountingDown = true
                for (sec in delaySec downTo 1) {
                    if (!isBoothRunning) break
                    countdownRemaining = sec
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    delay(850L)
                }
                isCountingDown = false
                countdownRemaining = 0
                if (!isBoothRunning) break
                isCapturing = true
                val file = captureSingleFileAwait(capture)
                isCapturing = false
                if (file != null) {
                    boothCapturedFiles.add(file)
                } else {
                    viewModel.emitMessage("Shot $shot failed — continuing booth")
                }
                if (shot < boothTargetShots && isBoothRunning) delay(360L)
            }
            if (isBoothRunning && boothCapturedFiles.isNotEmpty()) {
                finishBoothSequence()
            } else {
                isBoothRunning = false
                isCountingDown = false
                countdownRemaining = 0
            }
        }
    }

    fun performCapture() {
        val capture = imageCaptureRef ?: run {
            viewModel.emitMessage("Camera unavailable — import a photo instead.")
            return
        }
        if (isCapturing) return
        isCapturing = true
        scope.launch {
            MemoriesssSoundEngine.playShutter(prefs.cameraSoundStyle, prefs.silentShutter)
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            shutterScale.animateTo(0.84f, spring(dampingRatio = 0.58f, stiffness = 600f))
            flashPulseAlpha = 0.9f
            shutterScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 420f))

            val locationLabel = if (prefs.enableLocationTag) fetchCoarseCityLabel(context) else ""

            if (captureMode.isPanoramaFamily) {
                val maxPanoFrames = if (captureMode == CameraCaptureMode.PANO_360) 6 else 4
                val panoFrame = captureRawAwait(capture, "pano_seg")
                isCapturing = false
                flashPulseAlpha = 0f
                if (panoFrame != null) {
                    viewModel.addPanoramaFrame(panoFrame)
                    if (panoramaFrames.size + 1 >= maxPanoFrames) {
                        viewModel.finishPanoramaStitch(locationLabel)
                    } else {
                        viewModel.emitMessage("${captureMode.label} frame ${panoramaFrames.size + 1}/$maxPanoFrames captured — pan right")
                    }
                } else {
                    viewModel.emitMessage("Panorama capture failed")
                }
                return@launch
            }

            val heroFile = captureRawAwait(capture, "orig")
            if (heroFile == null) {
                isCapturing = false
                flashPulseAlpha = 0f
                viewModel.emitMessage("Capture failed")
                return@launch
            }

            if (captureMode == CameraCaptureMode.DOUBLE_EXPOSURE) {
                val first = doubleExpFirstFile
                if (first == null || !first.exists()) {
                    doubleExpFirstFile = heroFile
                    isCapturing = false
                    flashPulseAlpha = 0f
                    viewModel.emitMessage("Double Exposure 1/2 captured — tap shutter for 2nd frame")
                    return@launch
                } else {
                    doubleExpFirstFile = null
                    val blendedOk = withContext(Dispatchers.IO) {
                        val b1 = runCatching { BitmapFactory.decodeFile(first.absolutePath) }.getOrNull()
                        val b2 = runCatching { BitmapFactory.decodeFile(heroFile.absolutePath) }.getOrNull()
                        if (b1 != null && b2 != null) {
                            val blended = CameraModeProcessor.blendDoubleExposure(b1, b2, mix = 0.5f)
                            runCatching {
                                heroFile.outputStream().use { out ->
                                    blended.compress(Bitmap.CompressFormat.JPEG, 94, out)
                                }
                            }
                            blended.recycle()
                            b1.recycle()
                            b2.recycle()
                            runCatching { first.delete() }
                            true
                        } else {
                            b1?.recycle()
                            b2?.recycle()
                            runCatching { first.delete() }
                            false
                        }
                    }
                    if (!blendedOk) {
                        viewModel.emitMessage("Double Exposure blend fallback to 2nd frame")
                    }
                }
            }

            val burstPaths = mutableListOf<String>()
            if (captureMode == CameraCaptureMode.MOTIONCORE) {
                burstPaths.add(heroFile.absolutePath)
                repeat(4) {
                    delay(90L)
                    val burst = captureRawAwait(capture, "motion")
                    if (burst != null) burstPaths.add(burst.absolutePath)
                }
            }

            val nightPaths = mutableListOf<String>()
            if (captureMode == CameraCaptureMode.NIGHT) {
                nightStackProgress = 1
                nightPaths.add(heroFile.absolutePath)
                repeat(2) { stepIdx ->
                    delay(120L)
                    nightStackProgress = stepIdx + 2
                    val extra = captureRawAwait(capture, "night_${stepIdx + 2}")
                    if (extra != null) nightPaths.add(extra.absolutePath)
                }
                nightStackProgress = 0
            }

            isCapturing = false
            flashPulseAlpha = 0f
            viewModel.onPhotoCapturedOrImported(
                file = heroFile,
                aspectRatio = aspectRatio,
                locationLabel = locationLabel,
                fromCamera = true,
                extraDigitalZoom = extraDigitalZoom,
                captureMode = captureMode,
                ultraSteady = ultraSteady || zoomRatio >= 5f,
                proKelvin = proKelvin,
                motionBurstPaths = burstPaths,
                nightBurstPaths = nightPaths
            )
        }
    }

    fun startBurstCapture() {
        val capture = imageCaptureRef ?: return
        if (isBoothMode || captureMode.isPanoramaFamily || isBursting || isCapturing) return
        isBursting = true
        burstCount = 0
        scope.launch {
            val captured = mutableListOf<File>()
            val loc = if (prefs.enableLocationTag) fetchCoarseCityLabel(context) else ""
            while (isBursting && captured.size < 10) {
                MemoriesssSoundEngine.playShutter(prefs.cameraSoundStyle, prefs.silentShutter)
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                flashPulseAlpha = 0.45f
                val f = captureRawAwait(capture, "burst")
                flashPulseAlpha = 0f
                if (f != null) {
                    captured.add(f)
                    burstCount = captured.size
                }
                delay(150L)
            }
            isBursting = false
            val total = captured.size
            burstCount = 0
            if (total > 0) {
                viewModel.saveBurstSequence(captured, aspectRatio, loc)
            }
        }
    }

    fun startVideoRecording() {
        val glv = activeGlView ?: run {
            viewModel.emitMessage("GPU LUT recorder unavailable while Safe Preview is active")
            return
        }
        val caps = videoCapabilities ?: run {
            viewModel.emitMessage("Probing device video hardware…")
            return
        }
        if (activeRecorder != null) return
        val cfg = videoConfig
        val (outW, outH) = cfg.resolvedVideoSize(caps, effectiveIsPortrait)
        val outFile = viewModel.repository.mediaStorage.createVideoOutputFile("cinema")
        val wantAudio = cfg.recordAudio && hasAudioPermission
        val recorder = GlLutVideoRecorder(
            outputFile = outFile,
            width = outW,
            height = outH,
            fps = cfg.fps,
            bitrateBps = (cfg.bitrateMbps * 1_000_000f).roundToInt(),
            codecOption = cfg.codec,
            audioEnabled = wantAudio,
            audioSampleRate = cfg.audioPreset.preferredSampleRate.coerceAtMost(caps.resolvedSampleRate),
            audioStereo = cfg.audioPreset.stereo && caps.supportsStereoAudio,
            audioBitrateBps = cfg.audioPreset.bitrateBps,
            onAudioPeak = { peak -> viewModel.updateVideoAudioPeak(peak) },
            onDurationMs = { ms -> viewModel.updateVideoDurationMs(ms) },
            onVideoFps = { fps -> viewModel.updateRecordingFps(fps) }
        )
        scope.launch {
            val ok = withContext(Dispatchers.IO) { recorder.prepare() }
            if (!ok) {
                viewModel.emitMessage("Could not start ${cfg.resolution.label} ${cfg.fps}fps encoder")
                return@launch
            }
            activeRecorder = recorder
            MemoriesssSoundEngine.playVideoTone(start = true, silentOverride = prefs.silentShutter)
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            glv.attachVideoRecorder(recorder)
            viewModel.setVideoRecordingUi(recording = true, paused = false)
        }
    }

    fun stopVideoRecording() {
        val recorder = activeRecorder ?: return
        activeRecorder = null
        val glv = activeGlView
        val cfg = videoConfig
        val elapsed = videoDurationMs
        val outFile = recorder.outputFile
        glv?.detachVideoRecorder()
        MemoriesssSoundEngine.playVideoTone(start = false, silentOverride = prefs.silentShutter)
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        viewModel.setVideoRecordingUi(recording = false, paused = false)
        scope.launch {
            val finalizedOk = withContext(Dispatchers.IO) { recorder.stopAndFinalize() }
            val loc = if (prefs.enableLocationTag) fetchCoarseCityLabel(context) else ""
            if (finalizedOk && outFile.exists() && outFile.length() > 0L) {
                viewModel.onVideoRecordingFinished(outFile, elapsed, cfg, loc)
            } else {
                viewModel.emitMessage("Recording cancelled or failed to finalize")
            }
        }
    }

    fun togglePauseVideoRecording() {
        val recorder = activeRecorder ?: return
        val nextPaused = !isVideoPaused
        recorder.setPaused(nextPaused)
        viewModel.setVideoRecordingUi(recording = true, paused = nextPaused)
    }

    DisposableEffect(Unit) {
        onDispose {
            activeRecorder?.let { rec ->
                persistentGlView.detachVideoRecorder()
                kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch { rec.stopAndFinalize() }
                activeRecorder = null
                viewModel.setVideoRecordingUi(false, false)
            }
        }
    }

    fun triggerShutter() {
        if (isVideoMode) {
            if (isRecordingVideo) stopVideoRecording() else startVideoRecording()
            return
        }
        if (isBoothMode) {
            runBoothSequence()
            return
        }
        if (isCountingDown) {
            isCountingDown = false
            countdownRemaining = 0
            return
        }
        if (timerOption == TimerOption.OFF || captureMode.isPanoramaFamily) {
            performCapture()
        } else {
            scope.launch {
                isCountingDown = true
                for (sec in timerOption.seconds downTo 1) {
                    if (!isCountingDown) return@launch
                    countdownRemaining = sec
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    delay(1000L)
                }
                isCountingDown = false
                countdownRemaining = 0
                performCapture()
            }
        }
    }

    // Camera permission gate (runtime camera errors now render inside LiveViewfinderStage with recovery controls)
    if (!hasCameraPermission) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 24.dp)
                .padding(bottom = bottomBarPadding.calculateBottomPadding()),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(styleSpec.cardCorner + 4.dp),
                color = colors.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(styleSpec.cardCorner + 4.dp))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(28.dp)
                ) {
                    Surface(
                        shape = ExpressiveScallopShape(lobes = 10, waveDepth = 0.08f),
                        color = colors.primaryContainer,
                        modifier = Modifier.size(84.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(36.dp))
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = stringResource(R.string.camera_permission_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.camera_permission_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("grant_camera_button"),
                        shape = CircleShape
                    ) {
                        Text(stringResource(R.string.camera_permission_grant), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("camera_import_fallback_button"),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.camera_import_photo), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        return
    }

    val (batteryPercent, batteryIsCharging) = rememberBatteryStatus()
    val controller = CameraShellController(
        prefs = prefs,
        caps = hardwareCaps,
        latestMemory = memories.firstOrNull(),
        memoriesCount = memories.size,
        activeFilterId = activeFilterId,
        activeFilterIntensity = activeFilterIntensity,
        activeLutEntry = activeLutEntry,
        activeLut3D = activeLut3D,
        activeLutIntensity = activeLutIntensity,
        importedLuts = importedLuts,
        lutSplitCompare = lutSplitCompare,
        flashMode = flashMode,
        aspectRatio = aspectRatio,
        timerOption = timerOption,
        gridMode = gridMode,
        focusMode = focusMode,
        manualFocusNorm = manualFocusNorm,
        useFrontCamera = useFrontCamera,
        captureMode = captureMode,
        zoomRatio = zoomRatio,
        exposureBias = exposureBias,
        proIso = proIso,
        proShutterNs = proShutterNs,
        proKelvin = proKelvin,
        ultraSteady = ultraSteady,
        ultraFocus = ultraFocus,
        isUltraFocusLocked = isUltraFocusLocked,
        focusTapOffset = focusTapOffset,
        focusScale = focusScale.value,
        isCountingDown = isCountingDown,
        countdownRemaining = countdownRemaining,
        isCapturing = isCapturing,
        isBursting = isBursting,
        burstCount = burstCount,
        nightStackProgress = nightStackProgress,
        flashPulseAlpha = flashPulseAlpha,
        shutterScale = shutterScale.value,
        panoramaFrames = panoramaFrames,
        boothTargetShots = boothTargetShots,
        isBoothRunning = isBoothRunning,
        boothCapturedCount = boothCapturedFiles.size,
        boothCapturedFiles = boothCapturedFiles.toList(),
        wayshots = cameraWayshots,
        gradeContrast = gradeContrast,
        gradeSaturation = gradeSaturation,
        gradeVibrance = gradeVibrance,
        gradeTint = gradeTint,
        gradeHighlights = gradeHighlights,
        gradeShadows = gradeShadows,
        gradeVignette = gradeVignette,
        gradeGlow = gradeGlow,
        gradeGrainLive = gradeGrainLive,
        adjustmentsLocked = adjustmentsLocked,
        challengeActive = challengeActive,
        challengeTitle = viewModel.todayChallenge.title,
        videoCapabilities = videoCapabilities,
        videoConfig = videoConfig,
        isRecordingVideo = isRecordingVideo,
        isVideoPaused = isVideoPaused,
        videoDurationMs = videoDurationMs,
        videoAudioPeak = videoAudioPeak,
        hasAudioPermission = hasAudioPermission,
        batteryPercent = batteryPercent,
        batteryIsCharging = batteryIsCharging,
        livePreviewFps = livePreviewFps,
        recordingFps = recordingFps,
        doubleExposureReady = doubleExpFirstFile != null,
        livePreviewContent = { previewModifier ->
            if (preferSafePreview) {
                AndroidView(
                    factory = {
                        (persistentPreviewView.parent as? ViewGroup)?.removeView(persistentPreviewView)
                        persistentPreviewView
                    },
                    modifier = previewModifier.graphicsLayer {
                        scaleX = smoothedZoomScale
                        scaleY = smoothedZoomScale
                    }
                )
            } else {
                AndroidView(
                    factory = {
                        (persistentGlView.parent as? ViewGroup)?.removeView(persistentGlView)
                        persistentGlView
                    },
                    modifier = previewModifier.graphicsLayer {
                        scaleX = smoothedZoomScale
                        scaleY = smoothedZoomScale
                    }
                )
            }
        },
        onCycleFlash = {
            if (hardwareCaps.hasFlash && !useFrontCamera) {
                val opts = FlashModeOption.entries
                flashMode = opts[(opts.indexOf(flashMode) + 1) % opts.size]
            } else {
                viewModel.emitMessage("Flash not available on this lens")
            }
        },
        onSelectAspectRatio = { opt ->
            aspectRatio = opt
            if (isVideoMode) {
                viewModel.updateVideoConfig { it.copy(aspectRatio = opt) }
            }
        },
        onCycleAspectRatio = {
            val quick = listOf(AspectRatioOption.RATIO_4_3, AspectRatioOption.RATIO_1_1, AspectRatioOption.RATIO_16_9)
            val next = quick[(quick.indexOf(aspectRatio) + 1) % quick.size]
            aspectRatio = next
            if (isVideoMode) viewModel.updateVideoConfig { it.copy(aspectRatio = next) }
        },
        onCycleTimer = {
            val timers = TimerOption.entries
            timerOption = timers[(timers.indexOf(timerOption) + 1) % timers.size]
        },
        onCycleGrid = {
            val modes = com.example.data.model.GridMode.entries
            val next = modes[(modes.indexOf(gridMode) + 1) % modes.size]
            gridMode = next
            viewModel.setGridMode(next)
        },
        onSwitchCamera = {
            if (hardwareCaps.canSwitchCamera) {
                useFrontCamera = !useFrontCamera
            }
        },
        onSelectCaptureMode = { mode ->
            viewModel.setCameraCaptureMode(mode)
            if (mode == CameraCaptureMode.VIDEO && !hasAudioPermission && videoConfig.recordAudio) {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onSelectFilter = { filterId -> viewModel.setCameraFilter(filterId) },
        onFilterIntensityChange = { viewModel.setCameraFilterIntensity(it) },
        onZoomChange = { next ->
            zoomRatio = next.coerceIn(hardwareCaps.minZoom.coerceAtMost(0.5f), 100f)
        },
        onTapToFocus = { offset ->
            isUltraFocusLocked = false
            focusTapOffset = offset
            scope.launch {
                focusScale.snapTo(1.45f)
                focusScale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 420f))
                delay(950)
                if (!isUltraFocusLocked) focusTapOffset = null
            }
            val factory = if (preferSafePreview) persistentPreviewView.meteringPointFactory else persistentGlView.getMeteringPointFactory()
            val pt = factory.createPoint(offset.x, offset.y)
            val action = FocusMeteringAction.Builder(
                pt,
                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
            ).build()
            cameraRef?.cameraControl?.startFocusAndMetering(action)
        },
        onLongPressLockFocus = { offset ->
            isUltraFocusLocked = true
            focusTapOffset = offset
            scope.launch {
                focusScale.snapTo(1.55f)
                focusScale.animateTo(0.95f, spring(dampingRatio = 0.55f, stiffness = 360f))
            }
            val factory = if (preferSafePreview) persistentPreviewView.meteringPointFactory else persistentGlView.getMeteringPointFactory()
            val pt = factory.createPoint(offset.x, offset.y)
            val action = FocusMeteringAction.Builder(
                pt,
                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
            ).disableAutoCancel().build()
            cameraRef?.cameraControl?.startFocusAndMetering(action)
            viewModel.emitMessage("AE/AF Focus locked on subject")
        },
        onClearFocusLock = {
            isUltraFocusLocked = false
            focusTapOffset = null
            cameraRef?.cameraControl?.cancelFocusAndMetering()
        },
        onShutterTap = { triggerShutter() },
        onBurstStart = { startBurstCapture() },
        onBurstEnd = { isBursting = false },
        onTogglePauseVideo = { togglePauseVideoRecording() },
        onOpenLatestMemory = {
            val latest = memories.firstOrNull()
            if (latest != null) viewModel.openMemoryDetail(latest.id)
            else viewModel.selectTab(AppTab.MEMORIES)
        },
        onImportPhoto = {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onImportLut = {
            lutPickerLauncher.launch(arrayOf("*/*"))
        },
        onSelectLut = { entry -> viewModel.selectRealTimeLut(entry) },
        onClearLut = { viewModel.clearRealTimeLut() },
        onLutIntensityChange = { viewModel.setActiveLutIntensity(it) },
        onToggleSplitCompare = { lutSplitCompare = !lutSplitCompare },
        onDeleteLut = { entry -> viewModel.deleteImportedLut(entry) },
        onToggleWayshot = { type -> viewModel.toggleCameraWayshot(type) },
        onUpdateWayshotIntensity = { uid, intensity -> viewModel.updateCameraWayshotIntensity(uid, intensity) },
        onClearWayshots = { viewModel.clearCameraWayshots() },
        onSelectBoothCount = { cnt -> boothTargetShots = cnt },
        onFinishBooth = { finishBoothSequence() },
        onFinishPanorama = {
            scope.launch {
                val loc = if (prefs.enableLocationTag) fetchCoarseCityLabel(context) else ""
                viewModel.finishPanoramaStitch(loc)
            }
        },
        onCancelPanorama = { viewModel.cancelPanorama() },
        onCancelChallenge = { viewModel.cancelChallengeCapture() },
        onOpenFilmStylesSheet = { showFilmSheet = true },
        onOpenSettingsSheet = {
            settingsSheetInitialTab = if (isVideoMode) 2 else 0
            showSettingsSheet = true
        },
        onOpenModeSheet = { showModeSheet = true },
        onOpenManualExposureSheet = {
            settingsSheetInitialTab = 1
            showSettingsSheet = true
        },
        onOpenVideoSpecsSheet = {
            settingsSheetInitialTab = 2
            showSettingsSheet = true
        },
        cameraError = cameraError,
        isSafePreviewActive = preferSafePreview,
        onRetryCamera = {
            cameraError = null
            forceSafePreview = false
            glFirstFrameRendered = false
            previewBindNonce++
        },
        shootOrientation = prefs.shootOrientation,
        effectiveIsPortrait = effectiveIsPortrait,
        onCycleShootOrientation = {
            val opts = ShootOrientation.entries
            val next = opts[(opts.indexOf(prefs.shootOrientation) + 1) % opts.size]
            viewModel.setShootOrientation(next)
            viewModel.emitMessage("Orientation: ${next.label}")
        },
        onToggleUnlock60Fps = { enabled ->
            viewModel.setUnlock60Fps(enabled)
        },
        onSelectStabilizationMode = { mode ->
            viewModel.setVideoStabilizationMode(mode)
        }
    )

    ExpressiveCameraUi(
        ctrl = controller,
        bottomBarPadding = bottomBarPadding
    )

    CameraSharedModals(
        ctrl = controller,
        showFilmSheet = showFilmSheet,
        onDismissFilmSheet = { showFilmSheet = false },
        showSettingsSheet = showSettingsSheet,
        onDismissSettingsSheet = { showSettingsSheet = false },
        showModeSheet = showModeSheet,
        onDismissModeSheet = { showModeSheet = false },
        initialSettingsSection = settingsSheetInitialTab,
        onSetGridMode = { gm ->
            gridMode = gm
            viewModel.setGridMode(gm)
        },
        onSetFocusMode = { fm -> focusMode = fm },
        onManualFocusNormChange = { manualFocusNorm = it },
        onExposureBiasChange = { viewModel.setCameraExposureBias(it) },
        onProIsoChange = { viewModel.setProIso(it) },
        onProShutterChange = { viewModel.setProShutterNs(it) },
        onProKelvinChange = { viewModel.setProKelvin(it) },
        onContrastChange = { viewModel.setCameraContrast(it) },
        onSaturationChange = { viewModel.setCameraSaturation(it) },
        onVibranceChange = { viewModel.setCameraVibrance(it) },
        onTintChange = { viewModel.setCameraTint(it) },
        onHighlightsChange = { viewModel.setCameraHighlights(it) },
        onShadowsChange = { viewModel.setCameraShadows(it) },
        onVignetteChange = { viewModel.setCameraVignette(it) },
        onGlowChange = { viewModel.setCameraGlow(it) },
        onGrainLiveChange = { viewModel.setCameraGrainLive(it) },
        onToggleLockAdjustments = { viewModel.toggleCameraAdjustmentsLock() },
        onResetGrade = { viewModel.resetCameraColorGrade() },
        onSetUltraSteady = { viewModel.setUltraSteadyEnabled(it) },
        onSetUltraFocus = { viewModel.setUltraFocusEnabled(it) },
        onSetMegapixel = { viewModel.setCameraMegapixel(it) },
        onSetSilentShutter = { viewModel.setSilentShutter(it) },
        onSetSoundStyle = { viewModel.setCameraSoundStyle(it) },
        onSetDefaultFrame = { viewModel.setDefaultFrameStyle(it) },
        onUpdateVideoConfig = { viewModel.updateVideoConfig(it) },
        onRequestAudioPermission = { audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
        onSaveCustomRecipe = { name -> viewModel.saveCustomPreset(name, fromStudio = false) },
        onSaveQuickSetup = { name ->
            viewModel.saveCurrentSettingsProfile(
                name = name,
                overrideRatio = aspectRatio,
                overrideTimer = timerOption,
                overrideFlash = flashMode,
                overrideFocus = focusMode
            )
        },
        onApplyQuickSetup = { profile ->
            viewModel.applySettingsProfile(profile)
            showSettingsSheet = false
        },
        onToggleUnlock60Fps = { viewModel.setUnlock60Fps(it) },
        onSelectStabilizationMode = { viewModel.setVideoStabilizationMode(it) },
        onSelectShootOrientation = { viewModel.setShootOrientation(it) }
    )
}

@SuppressLint("MissingPermission")
private suspend fun fetchCoarseCityLabel(context: Context): String {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        != PackageManager.PERMISSION_GRANTED
    ) return ""
    return suspendCancellableCoroutine { cont ->
        runCatching {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.lastLocation
                .addOnSuccessListener { loc ->
                    if (loc == null) {
                        cont.resume("")
                        return@addOnSuccessListener
                    }
                    val city = runCatching {
                        @Suppress("DEPRECATION")
                        Geocoder(context, Locale.getDefault())
                            .getFromLocation(loc.latitude, loc.longitude, 1)
                            ?.firstOrNull()
                            ?.let { it.locality ?: it.subAdminArea ?: it.countryName }
                    }.getOrNull()
                    cont.resume(city ?: "")
                }
                .addOnFailureListener { cont.resume("") }
        }.onFailure { cont.resume("") }
    }
}
