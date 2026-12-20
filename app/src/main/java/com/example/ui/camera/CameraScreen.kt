package com.example.ui.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.hardware.camera2.CaptureRequest
import android.location.Geocoder
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.GridOff
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MotionPhotosOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.PanoramaHorizontal
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ShutterSpeed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.data.media.MemoriesssSoundEngine
import com.example.data.model.AspectRatioOption
import com.example.data.model.CameraCaptureMode
import com.example.data.model.CameraMegapixelOption
import com.example.data.model.EffectCategory
import com.example.data.model.EffectType
import com.example.data.model.FilterCategory
import com.example.data.model.FlashModeOption
import com.example.data.model.FocusModeOption
import com.example.data.model.GrainTextureStyle
import com.example.data.model.GridMode
import com.example.data.model.PhotoAdjustments
import com.example.data.model.TimerOption
import com.example.data.model.aspectRatioDisplayLabel
import com.example.data.model.resolveAspectRatio
import com.example.processing.FilmFilters
import com.example.processing.ImageProcessor
import com.example.ui.AppTab
import com.example.ui.MemoriesssViewModel
import com.example.ui.components.ExpressiveMorphChip
import com.example.ui.components.ExpressiveScallopShape
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MemoriesssMotion
import com.example.ui.theme.MemoriesssThemeSpec
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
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

private const val MIN_TOTAL_ZOOM = 0.5f
private const val MAX_TOTAL_ZOOM = 100f

private fun zoomToSlider(zoom: Float): Float =
    (log10((zoom.coerceIn(MIN_TOTAL_ZOOM, MAX_TOTAL_ZOOM) / MIN_TOTAL_ZOOM)) / log10(MAX_TOTAL_ZOOM / MIN_TOTAL_ZOOM)).coerceIn(0f, 1f)

private fun sliderToZoom(progress: Float): Float =
    (MIN_TOTAL_ZOOM * (MAX_TOTAL_ZOOM / MIN_TOTAL_ZOOM).pow(progress.coerceIn(0f, 1f))).coerceIn(MIN_TOTAL_ZOOM, MAX_TOTAL_ZOOM)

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

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashMode by remember(prefs.defaultFlash) { mutableStateOf(prefs.defaultFlash) }
    var aspectRatio by remember(prefs.defaultAspectRatio) { mutableStateOf(prefs.defaultAspectRatio) }
    var gridMode by remember(prefs.gridMode) { mutableStateOf(prefs.gridMode) }
    var timerOption by remember(prefs.defaultTimer) { mutableStateOf(prefs.defaultTimer) }
    var focusMode by remember(prefs.defaultFocusMode) { mutableStateOf(prefs.defaultFocusMode) }
    var manualFocusNorm by remember { mutableFloatStateOf(0.5f) } // 0 = near, 1 = infinity

    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var minHardwareZoom by remember { mutableFloatStateOf(1f) }
    var maxHardwareZoom by remember { mutableFloatStateOf(4f) }
    var showZoomSlider by remember { mutableStateOf(false) }
    var showAdjustPanel by remember { mutableStateOf(false) }
    var adjustPanelTab by remember { mutableIntStateOf(0) } // 0=Manual/Tone, 1=Tone/Detail, 2=Detail
    var showFilterStrip by remember { mutableStateOf(false) }
    var showWayshotsPanel by remember { mutableStateOf(false) }
    var showSetupsPanel by remember { mutableStateOf(false) }
    var showSaveQuickSetupDialog by remember { mutableStateOf(false) }

    fun toggleZoomPanel() {
        val next = !showZoomSlider
        showZoomSlider = next
        if (next) { showAdjustPanel = false; showFilterStrip = false; showWayshotsPanel = false; showSetupsPanel = false }
    }
    fun toggleAdjustPanel() {
        val next = !showAdjustPanel
        showAdjustPanel = next
        if (next) { showZoomSlider = false; showFilterStrip = false; showWayshotsPanel = false; showSetupsPanel = false }
    }
    fun toggleFilterPanel() {
        val next = !showFilterStrip
        showFilterStrip = next
        if (next) { showZoomSlider = false; showAdjustPanel = false; showWayshotsPanel = false; showSetupsPanel = false }
    }
    fun toggleWayshotsPanel() {
        val next = !showWayshotsPanel
        showWayshotsPanel = next
        if (next) { showZoomSlider = false; showAdjustPanel = false; showFilterStrip = false; showSetupsPanel = false }
    }
    fun toggleSetupsPanel() {
        val next = !showSetupsPanel
        showSetupsPanel = next
        if (next) { showZoomSlider = false; showAdjustPanel = false; showFilterStrip = false; showWayshotsPanel = false }
    }

    var isCountingDown by remember { mutableStateOf(false) }
    var countdownRemaining by remember { mutableIntStateOf(0) }
    var isCapturing by remember { mutableStateOf(false) }
    var isBursting by remember { mutableStateOf(false) }
    var burstCount by remember { mutableIntStateOf(0) }
    var nightStackProgress by remember { mutableIntStateOf(0) }
    var flashPulseAlpha by remember { mutableFloatStateOf(0f) }

    // Photo Booth mode state synced with captureMode
    val isBoothMode = captureMode == CameraCaptureMode.BOOTH
    var boothTargetShots by remember { mutableIntStateOf(4) }
    var isBoothRunning by remember { mutableStateOf(false) }
    val boothCapturedFiles = remember { mutableStateListOf<File>() }
    var boothLocationLabel by remember { mutableStateOf("") }

    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var isUltraFocusLocked by remember { mutableStateOf(false) }
    val focusScale = remember { Animatable(1.4f) }
    val shutterScale = remember { Animatable(1f) }

    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    val extraDigitalZoom = remember(zoomRatio, maxHardwareZoom) {
        (zoomRatio / maxHardwareZoom.coerceAtLeast(1f)).coerceAtLeast(1f)
    }
    val isDigitalZoom = extraDigitalZoom > 1.04f
    val isWideFallback = zoomRatio < 0.96f && minHardwareZoom >= 0.95f

    // Never shrink PreviewView below 1.0f (prevents ugly empty borders on devices without 0.5x ultra-wide hardware)
    val smoothedZoomScale by animateFloatAsState(
        targetValue = extraDigitalZoom.coerceAtLeast(1f),
        animationSpec = if (ultraSteady && zoomRatio >= 5f) {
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

    // Apply live ColorMatrix RenderEffect to PreviewView on API 31+ (including Pro Kelvin WB + Night lift)
    LaunchedEffect(
        activeFilterId, activeFilterIntensity, exposureBias, brightnessBias,
        captureMode, proKelvin, previewViewRef
    ) {
        val pv = previewViewRef ?: return@LaunchedEffect
        val proTempDelta = if (captureMode == CameraCaptureMode.PRO) {
            ((proKelvin - 5500) / 2500f).coerceIn(-0.6f, 0.6f)
        } else 0f
        val nightLift = if (captureMode == CameraCaptureMode.NIGHT) 0.14f else 0f
        val adj = PhotoAdjustments(
            filterId = activeFilterId,
            filterIntensity = activeFilterIntensity,
            exposure = exposureBias * 0.4f + nightLift,
            brightness = brightnessBias * 0.4f,
            temperature = proTempDelta
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val cm = ImageProcessor.buildCombinedColorMatrix(adj)
                pv.setRenderEffect(RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm)))
            }
        }
    }

    // Apply hardware zoom (supporting 0.5x Ultra-Wide if supported by sensor)
    LaunchedEffect(zoomRatio, minHardwareZoom, maxHardwareZoom, cameraRef) {
        cameraRef?.cameraControl?.setZoomRatio(zoomRatio.coerceIn(minHardwareZoom, maxHardwareZoom))
    }

    var didOverrideCamera2 by remember { mutableStateOf(false) }

    // Atomic Camera2 Interop: Focus Mode (AF/MACRO/MF), Micro mode lock, Pro ISO/Shutter, & Ultra Steady OIS/EIS
    LaunchedEffect(
        focusMode, manualFocusNorm, captureMode, proIso, proShutterNs, ultraSteady, zoomRatio,
        cameraRef, previewViewRef
    ) {
        val cam = cameraRef ?: return@LaunchedEffect
        val c2Control = runCatching { Camera2CameraControl.from(cam.cameraControl) }.getOrNull()
        val c2Info = runCatching { Camera2CameraInfo.from(cam.cameraInfo) }.getOrNull()

        val effectiveFocus = if (captureMode == CameraCaptureMode.MICRO) FocusModeOption.MACRO else focusMode
        val needManualAe = captureMode == CameraCaptureMode.PRO && (proIso > 0 || proShutterNs > 0L)
        val needSteady = ultraSteady || zoomRatio >= 5f
        val needManualAf = effectiveFocus == FocusModeOption.MANUAL

        if (!needManualAe && !needSteady && !needManualAf) {
            if (didOverrideCamera2) {
                didOverrideCamera2 = false
                runCatching { c2Control?.clearCaptureRequestOptions() }
            }
        } else if (c2Control != null) {
            didOverrideCamera2 = true
            runCatching {
                val builder = CaptureRequestOptions.Builder()
                if (needManualAf) {
                    val minDist = c2Info?.getCameraCharacteristic(
                        android.hardware.camera2.CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
                    ) ?: 0f
                    if (minDist > 0f) {
                        val focusDist = (1f - manualFocusNorm.coerceIn(0f, 1f)) * minDist
                        builder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                        builder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, focusDist)
                    }
                }
                if (needManualAe) {
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
                    if (proIso > 0) {
                        builder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, proIso)
                    }
                    if (proShutterNs > 0L) {
                        builder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, proShutterNs)
                    }
                }
                if (needSteady) {
                    builder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON
                    )
                    builder.setCaptureRequestOption(
                        CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                        CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON
                    )
                }
                c2Control.setCaptureRequestOptions(builder.build())
            }
        }

        if (effectiveFocus == FocusModeOption.MACRO) {
            runCatching {
                val pv = previewViewRef ?: return@runCatching
                val centerPoint = pv.meteringPointFactory.createPoint(pv.width / 2f, pv.height / 2f)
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

    // Update flash mode cleanly without tearing down or re-binding CameraX!
    LaunchedEffect(flashMode, imageCaptureRef) {
        val ic = imageCaptureRef ?: return@LaunchedEffect
        ic.flashMode = when (flashMode) {
            FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
            FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
        }
    }

    LaunchedEffect(hasCameraPermission, useFrontCamera, previewViewRef) {
        if (!hasCameraPermission) return@LaunchedEffect
        val pv = previewViewRef ?: return@LaunchedEffect
        try {
            val provider = context.awaitCameraProvider()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = pv.surfaceProvider
            }
            val cxFlash = when (flashMode) {
                FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
                FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
                FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
            }
            val imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .setFlashMode(cxFlash)
                .build()

            val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
            else CameraSelector.DEFAULT_BACK_CAMERA

            val finalSelector = when {
                provider.hasCamera(selector) -> selector
                provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                else -> {
                    cameraError = "No camera hardware detected on this device. Import any photo to develop it instantly!"
                    return@LaunchedEffect
                }
            }

            provider.unbindAll()
            val camera = provider.bindToLifecycle(lifecycleOwner, finalSelector, preview, imageCapture)
            cameraRef = camera
            imageCaptureRef = imageCapture
            val zState = camera.cameraInfo.zoomState.value
            minHardwareZoom = zState?.minZoomRatio?.coerceIn(0.45f, 1f) ?: 1f
            maxHardwareZoom = zState?.maxZoomRatio?.coerceIn(1f, 20f) ?: 4f
            zoomRatio = zoomRatio.coerceIn(MIN_TOTAL_ZOOM, MAX_TOTAL_ZOOM)
            cameraError = null
        } catch (_: Exception) {
            cameraError = "Camera preview unavailable. Import a photo to try the instant film studio."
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
        val exactRatio = resolveAspectRatio(aspectRatio, prefs.customAspectW, prefs.customAspectH)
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

            if (captureMode == CameraCaptureMode.PANORAMA) {
                val panoFrame = captureRawAwait(capture, "pano_seg")
                isCapturing = false
                flashPulseAlpha = 0f
                if (panoFrame != null) {
                    viewModel.addPanoramaFrame(panoFrame)
                    if (panoramaFrames.size + 1 >= 4) {
                        viewModel.finishPanoramaStitch(locationLabel)
                    } else {
                        viewModel.emitMessage("Panorama frame ${panoramaFrames.size + 1}/4 captured — pan right")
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

            // Motioncore Eliteliscs-style live photo burst
            val burstPaths = mutableListOf<String>()
            if (captureMode == CameraCaptureMode.MOTIONCORE) {
                burstPaths.add(heroFile.absolutePath)
                repeat(2) {
                    delay(140L)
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
        if (isBoothMode || captureMode == CameraCaptureMode.PANORAMA || isBursting || isCapturing) return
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

    fun triggerShutter() {
        if (isBoothMode) {
            runBoothSequence()
            return
        }
        if (isCountingDown) {
            isCountingDown = false
            countdownRemaining = 0
            return
        }
        if (timerOption == TimerOption.OFF || captureMode == CameraCaptureMode.PANORAMA) {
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

    if (!hasCameraPermission || cameraError != null) {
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
                            Icon(
                                imageVector = Icons.Outlined.CameraAlt,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = if (cameraError != null) "Camera Unavailable" else stringResource(R.string.camera_permission_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = cameraError ?: stringResource(R.string.camera_permission_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(24.dp))
                    if (cameraError == null) {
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
                    }
                    FilledTonalButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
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

    // FULL THEME-AWARE 3-ZONE VERTICAL LAYOUT — ZERO OVERLAP IN ANY ASPECT RATIO
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = bottomBarPadding.calculateBottomPadding())
    ) {
        // 1. FLOATING ROUNDED TOP BAR
        Surface(
            color = colors.surfaceContainer,
            shape = RoundedCornerShape(26.dp),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .zIndex(2f)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(26.dp))
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Flash
                    Surface(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            flashMode = when (flashMode) {
                                FlashModeOption.OFF -> FlashModeOption.AUTO
                                FlashModeOption.AUTO -> FlashModeOption.ON
                                FlashModeOption.ON -> FlashModeOption.OFF
                            }
                        },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (flashMode == FlashModeOption.OFF) colors.surfaceContainerHigh else colors.primaryContainer,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (flashMode == FlashModeOption.OFF) colors.outlineVariant else colors.primary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .testTag("camera_flash_button")
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            val icon = when (flashMode) {
                                FlashModeOption.OFF -> Icons.Outlined.FlashOff
                                FlashModeOption.ON -> Icons.Outlined.FlashOn
                                FlashModeOption.AUTO -> Icons.Outlined.FlashAuto
                            }
                            Icon(
                                icon,
                                contentDescription = "Flash ${flashMode.label}",
                                tint = if (flashMode == FlashModeOption.OFF) colors.onSurface else colors.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Aspect Ratio pill
                    Surface(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            val list = AspectRatioOption.entries
                            val next = list[(list.indexOf(aspectRatio) + 1) % list.size]
                            aspectRatio = next
                            viewModel.setDefaultAspectRatio(next)
                        },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (aspectRatio == AspectRatioOption.CUSTOM) colors.primaryContainer else colors.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (aspectRatio == AspectRatioOption.CUSTOM) colors.primary else colors.outlineVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(44.dp)
                            .testTag("camera_ratio_button")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text(
                                text = aspectRatioDisplayLabel(aspectRatio, prefs.customAspectW, prefs.customAspectH),
                                color = if (aspectRatio == AspectRatioOption.CUSTOM) colors.onPrimaryContainer else colors.onSurface,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Grid pill
                    Surface(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            val modes = GridMode.entries
                            gridMode = modes[(modes.indexOf(gridMode) + 1) % modes.size]
                            viewModel.setGridMode(gridMode)
                        },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (gridMode == GridMode.NONE) colors.surfaceContainerHigh else colors.primaryContainer,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (gridMode == GridMode.NONE) colors.outlineVariant else colors.primary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .testTag("camera_grid_button")
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (gridMode == GridMode.NONE) Icons.Outlined.GridOff else Icons.Outlined.GridOn,
                                contentDescription = "Grid ${gridMode.label}",
                                tint = if (gridMode == GridMode.NONE) colors.onSurface else colors.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Timer pill
                    Surface(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            val timers = TimerOption.entries
                            timerOption = timers[(timers.indexOf(timerOption) + 1) % timers.size]
                        },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (timerOption == TimerOption.OFF) colors.surfaceContainerHigh else colors.tertiaryContainer,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (timerOption == TimerOption.OFF) colors.outlineVariant else colors.tertiary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(44.dp)
                            .testTag("camera_timer_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 13.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Timer,
                                contentDescription = "Timer",
                                tint = if (timerOption == TimerOption.OFF) colors.onSurface else colors.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            if (timerOption != TimerOption.OFF) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    timerOption.label,
                                    color = colors.onTertiaryContainer,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Sound mute toggle
                    Surface(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.setSilentShutter(!prefs.silentShutter)
                        },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = colors.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .testTag("camera_silent_button")
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (prefs.silentShutter) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                                contentDescription = if (prefs.silentShutter) "Silent shutter on" else "Shutter sound on",
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = challengeActive) {
                    Surface(
                        color = colors.primary,
                        shape = CircleShape,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .align(Alignment.CenterHorizontally)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                        ) {
                            Text(
                                text = "Challenge: ${viewModel.todayChallenge.title}",
                                color = colors.onPrimary,
                                style = MaterialTheme.typography.labelMedium
                            )
                            IconButton(onClick = { viewModel.cancelChallengeCapture() }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Exit challenge", tint = colors.onPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Photo Booth shot-count & progress strip
                AnimatedVisibility(visible = isBoothMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isBoothRunning) "SHOT ${boothCapturedFiles.size + 1}/$boothTargetShots"
                                else "CUTS",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary
                            )
                            listOf(2, 3, 4).forEach { count ->
                                val selected = boothTargetShots == count
                                Surface(
                                    onClick = { if (!isBoothRunning) boothTargetShots = count },
                                    shape = CircleShape,
                                    color = if (selected) colors.primary else colors.surfaceContainerHigh,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = "$count",
                                        color = if (selected) colors.onPrimary else colors.onSurface,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Mini thumbnails of captured booth shots
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            for (i in 0 until boothTargetShots) {
                                val f = boothCapturedFiles.getOrNull(i)
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.surfaceContainerHigh)
                                        .border(
                                            1.dp,
                                            if (f != null) colors.primary else colors.outlineVariant,
                                            RoundedCornerShape(6.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (f != null) {
                                        Image(
                                            painter = rememberAsyncImagePainter(f),
                                            contentDescription = "Booth shot ${i + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            "${i + 1}",
                                            fontSize = 9.sp,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (boothCapturedFiles.size >= 2 && !isBoothRunning) {
                                Surface(
                                    onClick = { finishBoothSequence() },
                                    shape = CircleShape,
                                    color = colors.tertiary,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        "Done",
                                        color = colors.onTertiary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. ASPECT-FIT CLIPPED VIEWFINDER — MATHEMATICALLY GUARANTEED ZERO OVERLAP
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            val targetRatio = resolveAspectRatio(aspectRatio, prefs.customAspectW, prefs.customAspectH).coerceIn(0.42f, 2.35f)
            val availRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else targetRatio
            val fitW = if (availRatio > targetRatio) maxHeight * targetRatio else maxWidth
            val fitH = if (availRatio > targetRatio) maxHeight else maxWidth / targetRatio

            Box(
                modifier = Modifier
                    .size(width = fitW, height = fitH)
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceContainerHighest)
                    .border(1.5.dp, colors.outlineVariant, RoundedCornerShape(24.dp))
                    .pointerInput(cameraRef, ultraFocus) {
                        detectTapGestures(
                            onTap = { offset ->
                                isUltraFocusLocked = false
                                focusTapOffset = offset
                                scope.launch {
                                    focusScale.snapTo(1.45f)
                                    focusScale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 420f))
                                    delay(950)
                                    if (!isUltraFocusLocked) focusTapOffset = null
                                }
                                val pv = previewViewRef ?: return@detectTapGestures
                                val point = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                                val action = FocusMeteringAction.Builder(
                                    point,
                                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                ).build()
                                cameraRef?.cameraControl?.startFocusAndMetering(action)
                            },
                            onLongPress = { offset ->
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                isUltraFocusLocked = true
                                focusTapOffset = offset
                                scope.launch {
                                    focusScale.snapTo(1.55f)
                                    focusScale.animateTo(0.95f, spring(dampingRatio = 0.55f, stiffness = 360f))
                                }
                                val pv = previewViewRef ?: return@detectTapGestures
                                val point = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                                val action = FocusMeteringAction.Builder(
                                    point,
                                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
                                )
                                    .disableAutoCancel()
                                    .build()
                                cameraRef?.cameraControl?.startFocusAndMetering(action)
                                viewModel.emitMessage("Ultra Focus locked on subject")
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoomChange, _ ->
                            if (zoomChange != 1f) {
                                zoomRatio = (zoomRatio * zoomChange).coerceIn(MIN_TOTAL_ZOOM, MAX_TOTAL_ZOOM)
                            }
                        }
                    }
            ) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            previewViewRef = this
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = smoothedZoomScale
                            scaleY = smoothedZoomScale
                        }
                )

                if (gridMode != GridMode.NONE) {
                    CameraGridOverlay(gridMode = gridMode, modifier = Modifier.fillMaxSize())
                }

                // Subtle full-bleed wide-angle frame marks when 0.5x is selected on single-lens sensors
                androidx.compose.animation.AnimatedVisibility(
                    visible = isWideFallback,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(150)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val inset = 18.dp.toPx()
                        val arm = 20.dp.toPx()
                        val stroke = 2.dp.toPx()
                        val c = Color.White.copy(alpha = 0.65f)
                        // Top-left bracket
                        drawLine(c, Offset(inset, inset), Offset(inset + arm, inset), stroke)
                        drawLine(c, Offset(inset, inset), Offset(inset, inset + arm), stroke)
                        // Top-right bracket
                        drawLine(c, Offset(size.width - inset, inset), Offset(size.width - inset - arm, inset), stroke)
                        drawLine(c, Offset(size.width - inset, inset), Offset(size.width - inset, inset + arm), stroke)
                        // Bottom-left bracket
                        drawLine(c, Offset(inset, size.height - inset), Offset(inset + arm, size.height - inset), stroke)
                        drawLine(c, Offset(inset, size.height - inset), Offset(inset, size.height - inset - arm), stroke)
                        // Bottom-right bracket
                        drawLine(c, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - arm, size.height - inset), stroke)
                        drawLine(c, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - arm), stroke)
                    }
                }

                // Ultra Steady Telephoto Crosshair HUD (5x–100x)
                if ((ultraSteady || zoomRatio >= 5f) && zoomRatio >= 4.5f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(52.dp)
                            .border(1.2.dp, colors.tertiary.copy(alpha = 0.7f), CircleShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.tertiary)
                        )
                    }
                }

                // Top Viewfinder HUD row: prevents Film badge & Zoom/Lock pills from overlapping on narrow ratios
                val currentFilter = FilmFilters.byId(activeFilterId)
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(10.dp)
                ) {
                    Surface(
                        color = colors.inverseSurface.copy(alpha = 0.90f),
                        shape = CircleShape,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(currentFilter.previewColor)
                            )
                            Spacer(Modifier.width(6.dp))
                            val activeWayshotCount = cameraWayshots.count { it.enabled }
                            Text(
                                text = buildString {
                                    append("${currentFilter.stockLabel} · ${captureMode.label.uppercase()}")
                                    if (activeWayshotCount > 0) append(" · ${activeWayshotCount}WS")
                                },
                                color = colors.inverseOnSurface,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = 0.6.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    // Live Zoom + Wide + Ultra Steady badge (top-right)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isUltraFocusLocked) {
                            Surface(
                                onClick = {
                                    isUltraFocusLocked = false
                                    focusTapOffset = null
                                    cameraRef?.cameraControl?.cancelFocusAndMetering()
                                },
                                color = colors.primary,
                                shape = CircleShape
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Icon(Icons.Outlined.Lock, contentDescription = "Unlock Ultra Focus", tint = colors.onPrimary, modifier = Modifier.size(11.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "AF LOCK",
                                        color = colors.onPrimary,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        if (prefs.showZoomOverlay && (abs(zoomRatio - 1f) > 0.04f || ultraSteady)) {
                            Surface(
                                onClick = { toggleZoomPanel() },
                                color = if (isDigitalZoom) colors.tertiary else colors.inverseSurface.copy(alpha = 0.90f),
                                shape = CircleShape
                            ) {
                                val fmt = if (zoomRatio >= 10f) String.format(Locale.US, "%.0f×", zoomRatio)
                                else String.format(Locale.US, "%.1f×", zoomRatio)
                                val tag = when {
                                    isWideFallback -> "WIDE"
                                    zoomRatio < 0.95f -> "0.5W"
                                    ultraSteady && zoomRatio >= 5f -> "STEADY"
                                    isDigitalZoom -> "DIG"
                                    else -> "OPT"
                                }
                                Text(
                                    text = "$fmt $tag",
                                    color = if (isDigitalZoom) colors.onTertiary else colors.inverseOnSurface,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Guided Panorama Sweep Bar inside Viewfinder (positioned cleanly above lens strip)
                if (captureMode == CameraCaptureMode.PANORAMA) {
                    Surface(
                        color = colors.surfaceContainerHigh.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(18.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.primary),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 68.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.PanoramaHorizontal, contentDescription = null, tint = colors.primary, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (panoramaFrames.isEmpty()) "TAP SHUTTER & PAN RIGHT" else "PANO ${panoramaFrames.size}/4 FRAMES",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = colors.onSurface
                                    )
                                }
                                if (panoramaFrames.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                                        panoramaFrames.forEachIndexed { i, path ->
                                            Image(
                                                painter = rememberAsyncImagePainter(File(path)),
                                                contentDescription = "Panorama frame ${i + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(width = 34.dp, height = 24.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .border(1.dp, colors.primary, RoundedCornerShape(4.dp))
                                            )
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (panoramaFrames.isNotEmpty()) {
                                    Surface(
                                        onClick = { viewModel.cancelPanorama() },
                                        shape = CircleShape,
                                        color = colors.surfaceContainer,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("Reset", fontSize = 10.5.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                }
                                if (panoramaFrames.size >= 2) {
                                    Surface(
                                        onClick = { viewModel.finishPanoramaStitch() },
                                        shape = CircleShape,
                                        color = colors.primary,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("Stitch", color = colors.onPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Lens Strip right at bottom center of viewfinder (hideable via Settings or quick Eye toggle)
                androidx.compose.animation.AnimatedVisibility(
                    visible = prefs.showZoomOverlay,
                    enter = fadeIn(MemoriesssMotion.effectsFast()) + scaleIn(initialScale = 0.9f, animationSpec = MemoriesssMotion.spatialFast()),
                    exit = fadeOut(MemoriesssMotion.effectsFast()) + scaleOut(targetScale = 0.9f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Surface(
                        color = colors.inverseSurface.copy(alpha = 0.88f),
                        shape = CircleShape,
                        border = androidx.compose.foundation.BorderStroke(0.75.dp, colors.inverseOnSurface.copy(alpha = 0.16f)),
                        modifier = Modifier.heightIn(max = 52.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 4.dp)
                        ) {
                            listOf(0.5f, 1f, 2f, 5f, 20f, 100f).forEach { z ->
                                val active = abs(zoomRatio - z) < (z * 0.16f)
                                val label = if (z < 1f) "0.5×" else "${z.toInt()}×"
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            zoomRatio = z
                                            if (z >= 5f) viewModel.setUltraSteadyEnabled(true)
                                        }
                                        .padding(horizontal = 2.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (active) colors.primary else Color.Transparent)
                                            .padding(horizontal = 9.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (active) colors.onPrimary else colors.inverseOnSurface,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        viewModel.setShowZoomOverlay(false)
                                        viewModel.emitMessage("Zoom overlay hidden — tap zoom pill or Settings to restore")
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(colors.inverseOnSurface.copy(alpha = 0.14f))
                                ) {
                                    Icon(
                                        Icons.Outlined.VisibilityOff,
                                        contentDescription = "Hide zoom overlay",
                                        tint = colors.inverseOnSurface.copy(alpha = 0.9f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Tap-to-focus / Ultra Focus Hold-Lock reticle
                focusTapOffset?.let { pt ->
                    val density = LocalDensity.current
                    val ringDp = if (isUltraFocusLocked) 78.dp else 64.dp
                    val ringPx = with(density) { ringDp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pt.x - ringPx / 2f).roundToInt(),
                                    (pt.y - ringPx / 2f).roundToInt()
                                )
                            }
                            .size(ringDp)
                            .scale(focusScale.value)
                            .border(
                                width = if (isUltraFocusLocked) 2.4.dp else 2.dp,
                                color = if (isUltraFocusLocked) colors.tertiary else colors.primary,
                                shape = if (isUltraFocusLocked) CircleShape else RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isUltraFocusLocked) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(colors.tertiary)
                            )
                        }
                    }
                }

                // Live Burst / Night Stack status pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = isBursting || nightStackProgress > 0,
                    enter = scaleIn(MemoriesssMotion.spatialFast()) + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 46.dp)
                ) {
                    Surface(
                        color = if (isBursting) colors.errorContainer else colors.primaryContainer,
                        shape = CircleShape,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isBursting) colors.error else colors.primary
                        )
                    ) {
                        Text(
                            text = if (isBursting) "BURST · $burstCount/10" else "NIGHT $nightStackProgress/3 · HOLD STEADY",
                            color = if (isBursting) colors.onErrorContainer else colors.onPrimaryContainer,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // Countdown badge
                androidx.compose.animation.AnimatedVisibility(
                    visible = isCountingDown && countdownRemaining > 0,
                    enter = scaleIn(MemoriesssMotion.spatialFast()) + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Surface(
                        shape = ExpressiveScallopShape(lobes = 10, waveDepth = 0.08f),
                        color = colors.primaryContainer,
                        modifier = Modifier.size(116.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$countdownRemaining",
                                color = colors.onPrimaryContainer,
                                fontSize = 52.sp,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val animatedFlash by animateFloatAsState(
                    targetValue = flashPulseAlpha,
                    animationSpec = tween(durationMillis = 120),
                    label = "flashPulse"
                )
                if (animatedFlash > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = animatedFlash))
                    )
                }
            }
        }

        // 3. FLOATING ALL-ROUNDED BOTTOM CONTROL DECK (matches floating dock seamlessly)
        Surface(
            color = colors.surfaceContainer,
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .padding(bottom = 8.dp)
                .zIndex(2f)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Capture Mode Ribbon (Instant · Booth · Pro · Micro · Panorama · Motioncore · Night)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(CameraCaptureMode.entries, key = { it.name }) { mode ->
                        val active = captureMode == mode
                        ExpressiveMorphChip(
                            selected = active,
                            onClick = {
                                if (!isBoothRunning) {
                                    viewModel.setCameraCaptureMode(mode)
                                    if (mode != CameraCaptureMode.BOOTH) boothCapturedFiles.clear()
                                    if (mode == CameraCaptureMode.MICRO && zoomRatio < 1.8f) zoomRatio = 2.0f
                                    if (mode == CameraCaptureMode.PRO) {
                                        adjustPanelTab = 0
                                        showAdjustPanel = true
                                        showZoomSlider = false
                                        showFilterStrip = false
                                        showSetupsPanel = false
                                    } else if (showAdjustPanel && adjustPanelTab > 1) {
                                        adjustPanelTab = 0
                                    }
                                }
                            },
                            label = mode.label,
                            hapticsEnabled = prefs.hapticsEnabled,
                            leadingContent = {
                                val modeIcon = when (mode) {
                                    CameraCaptureMode.MOTIONCORE -> Icons.Outlined.MotionPhotosOn
                                    CameraCaptureMode.PANORAMA -> Icons.Outlined.PanoramaHorizontal
                                    CameraCaptureMode.NIGHT -> Icons.Outlined.NightsStay
                                    CameraCaptureMode.PRO -> Icons.Outlined.ShutterSpeed
                                    else -> null
                                }
                                if (modeIcon != null) {
                                    Icon(modeIcon, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Optical & Utility Controls Row (Zoom, Ultra Steady, Focus Mode, Pro/Adjust, Filters, Saved Setups)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp)
                ) {
                    // Zoom readout / 0.5x–100x slider toggle pill
                    Surface(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            toggleZoomPanel()
                        },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (showZoomSlider || abs(zoomRatio - 1f) > 0.05f) colors.primaryContainer else colors.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (showZoomSlider || abs(zoomRatio - 1f) > 0.05f) colors.primary else colors.outlineVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("camera_zoom_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            val fmt = if (zoomRatio >= 10f) String.format(Locale.US, "%.0f×", zoomRatio)
                            else String.format(Locale.US, "%.1f×", zoomRatio)
                            Text(
                                text = fmt,
                                color = if (showZoomSlider || abs(zoomRatio - 1f) > 0.05f) colors.onPrimaryContainer else colors.onSurface,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Ultra Steady OIS/Zoom Stabilization pill (5x–100x)
                    Surface(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            val next = !ultraSteady
                            viewModel.setUltraSteadyEnabled(next)
                            viewModel.emitMessage(if (next) "Ultra Steady ON (5×–100× stabilization)" else "Ultra Steady OFF")
                        },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (ultraSteady) colors.tertiaryContainer else colors.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (ultraSteady) colors.tertiary else colors.outlineVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("camera_ultra_steady_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp)
                        ) {
                            Text(
                                text = if (ultraSteady) "OIS ON" else "Steady",
                                color = if (ultraSteady) colors.onTertiaryContainer else colors.onSurface,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Focus Mode cycling pill (AF / MACRO / MF)
                    Surface(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            val all = FocusModeOption.entries
                            focusMode = all[(all.indexOf(focusMode) + 1) % all.size]
                            if (focusMode == FocusModeOption.MANUAL) {
                                showAdjustPanel = true
                                showZoomSlider = false
                                showFilterStrip = false
                                showSetupsPanel = false
                            }
                            viewModel.emitMessage("Focus: ${focusMode.label} · Hold viewfinder for Ultra Focus lock")
                        },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (focusMode == FocusModeOption.AUTO && !isUltraFocusLocked) colors.surfaceContainerHigh else colors.secondaryContainer,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (focusMode == FocusModeOption.AUTO && !isUltraFocusLocked) colors.outlineVariant else colors.secondary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("camera_focus_mode_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp)
                        ) {
                            Icon(
                                Icons.Outlined.CenterFocusStrong,
                                contentDescription = "Focus mode",
                                tint = if (focusMode == FocusModeOption.AUTO && !isUltraFocusLocked) colors.onSurface else colors.onSecondaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (isUltraFocusLocked) "LOCK" else focusMode.shortLabel,
                                color = if (focusMode == FocusModeOption.AUTO && !isUltraFocusLocked) colors.onSurface else colors.onSecondaryContainer,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Adjust / Pro Deck toggle pill
                    Surface(
                        onClick = { toggleAdjustPanel() },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (showAdjustPanel) colors.primaryContainer else colors.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (showAdjustPanel) colors.primary else colors.outlineVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("camera_adjust_toggle")
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Tune,
                                contentDescription = "Pro controls, exposure, sharpen, grain",
                                tint = if (showAdjustPanel) colors.onPrimaryContainer else colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Filter strip toggle pill
                    Surface(
                        onClick = { toggleFilterPanel() },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (showFilterStrip) colors.primaryContainer else colors.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (showFilterStrip) colors.primary else colors.outlineVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("camera_filter_strip_toggle")
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = "Toggle filter preview strip",
                                tint = if (showFilterStrip) colors.onPrimaryContainer else colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // WAYSHOTS creative effects drawer toggle pill
                    val activeWsCount = cameraWayshots.count { it.enabled }
                    Surface(
                        onClick = { toggleWayshotsPanel() },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = when {
                            showWayshotsPanel -> colors.primary
                            activeWsCount > 0 -> colors.secondaryContainer
                            else -> colors.surfaceContainerHigh
                        },
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            when {
                                showWayshotsPanel -> colors.primary
                                activeWsCount > 0 -> colors.secondary
                                else -> colors.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("camera_wayshots_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.AutoFixHigh,
                                contentDescription = "Toggle Wayshots effects",
                                tint = when {
                                    showWayshotsPanel -> colors.onPrimary
                                    activeWsCount > 0 -> colors.onSecondaryContainer
                                    else -> colors.primary
                                },
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (activeWsCount > 0) "WAYSHOTS · $activeWsCount" else "WAYSHOTS",
                                color = when {
                                    showWayshotsPanel -> colors.onPrimary
                                    activeWsCount > 0 -> colors.onSecondaryContainer
                                    else -> colors.onSurface
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Quick Saved Setups & MP badge toggle pill
                    val mpLabel = when (prefs.cameraMegapixel) {
                        CameraMegapixelOption.AUTO_MAX -> "MAX"
                        CameraMegapixelOption.CUSTOM -> "${prefs.customCameraMp.toInt()}MP"
                        else -> prefs.cameraMegapixel.label.replace(" ", "")
                    }
                    Surface(
                        onClick = { toggleSetupsPanel() },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (showSetupsPanel) colors.tertiaryContainer else colors.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (showSetupsPanel) colors.tertiary else colors.outlineVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("camera_setups_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Bookmarks,
                                contentDescription = "Quick setups and megapixels",
                                tint = if (showSetupsPanel) colors.onTertiaryContainer else colors.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = mpLabel,
                                color = if (showSetupsPanel) colors.onTertiaryContainer else colors.onSurface,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // 0.5× – 100× LOGARITHMIC ZOOM SLIDER DRAWER (with quick Show/Hide Zoom Overlay button)
                AnimatedVisibility(
                    visible = showZoomSlider,
                    enter = expandVertically(MemoriesssMotion.spatialFast()) + fadeIn(),
                    exit = shrinkVertically(MemoriesssMotion.spatialFast()) + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .border(1.dp, colors.outlineVariant, RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ZOOM ${String.format(Locale.US, "%.1f×", zoomRatio)} · ${
                                        when {
                                            isWideFallback -> "WIDE"
                                            zoomRatio < 0.95f -> "ULTRA-WIDE"
                                            isDigitalZoom -> "ULTRA"
                                            else -> "OPTICAL"
                                        }
                                    }",
                                    color = colors.primary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = { viewModel.setShowZoomOverlay(!prefs.showZoomOverlay) },
                                        shape = CircleShape,
                                        color = if (prefs.showZoomOverlay) colors.secondaryContainer else colors.surfaceContainer,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (prefs.showZoomOverlay) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                                contentDescription = "Toggle zoom overlay",
                                                tint = if (prefs.showZoomOverlay) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (prefs.showZoomOverlay) "Overlay ON" else "Hidden",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (prefs.showZoomOverlay) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { showZoomSlider = false },
                                        shape = CircleShape,
                                        color = colors.surfaceContainer,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                            Icon(
                                                Icons.Outlined.Close,
                                                contentDescription = "Close zoom drawer",
                                                tint = colors.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                listOf(0.5f, 1f, 2f, 5f, 25f, 100f).forEach { z ->
                                    val active = abs(zoomRatio - z) < (z * 0.16f)
                                    Surface(
                                        onClick = {
                                            zoomRatio = z
                                            if (z >= 5f) viewModel.setUltraSteadyEnabled(true)
                                        },
                                        shape = CircleShape,
                                        color = if (active) colors.primary else colors.surfaceContainer,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            text = if (z < 1f) "0.5×" else "${z.toInt()}×",
                                            color = if (active) colors.onPrimary else colors.onSurfaceVariant,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Slider(
                                value = zoomToSlider(zoomRatio),
                                onValueChange = { zoomRatio = sliderToZoom(it) },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.primary,
                                    activeTrackColor = colors.primary,
                                    inactiveTrackColor = colors.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .testTag("camera_zoom_slider")
                            )
                        }
                    }
                }

                // Quick Saved Setups, Camera Megapixels & Custom Aspect Ratio Drawer
                AnimatedVisibility(
                    visible = showSetupsPanel,
                    enter = expandVertically(MemoriesssMotion.spatialFast()) + fadeIn(),
                    exit = shrinkVertically(MemoriesssMotion.spatialFast()) + fadeOut()
                ) {
                    val (camW, camH) = prefs.estimateCameraMpSize(
                        resolveAspectRatio(aspectRatio, prefs.customAspectW, prefs.customAspectH)
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .border(1.dp, colors.outlineVariant, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "SAVED SETUPS & SENSOR",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primary
                                    )
                                    Text(
                                        "${aspectRatioDisplayLabel(aspectRatio, prefs.customAspectW, prefs.customAspectH)} · ~${camW}×${camH} · ${prefs.exportFormat.label}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    onClick = { showSaveQuickSetupDialog = true },
                                    shape = CircleShape,
                                    color = colors.primaryContainer,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.primary),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "Save",
                                            color = colors.onPrimaryContainer,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            if (prefs.savedProfiles.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(prefs.savedProfiles, key = { it.id }) { profile ->
                                        ExpressiveMorphChip(
                                            selected = false,
                                            onClick = {
                                                viewModel.applySettingsProfile(profile)
                                                aspectRatio = AspectRatioOption.fromLabel(profile.aspectRatioLabel)
                                                gridMode = runCatching { GridMode.valueOf(profile.gridName) }.getOrDefault(gridMode)
                                                flashMode = runCatching { FlashModeOption.valueOf(profile.flashName) }.getOrDefault(flashMode)
                                                focusMode = runCatching { FocusModeOption.valueOf(profile.focusName) }.getOrDefault(focusMode)
                                                timerOption = TimerOption.entries.find { it.seconds == profile.timerSeconds } ?: timerOption
                                            },
                                            label = profile.name,
                                            hapticsEnabled = prefs.hapticsEnabled
                                        )
                                    }
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(CameraMegapixelOption.entries) { mpOpt ->
                                    ExpressiveMorphChip(
                                        selected = prefs.cameraMegapixel == mpOpt,
                                        onClick = { viewModel.setCameraMegapixel(mpOpt) },
                                        label = mpOpt.label,
                                        hapticsEnabled = prefs.hapticsEnabled
                                    )
                                }
                            }

                            if (aspectRatio == AspectRatioOption.CUSTOM) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Ratio W:H",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = colors.primary
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.surfaceContainer,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            IconButton(onClick = { viewModel.setCustomAspectDimensions(prefs.customAspectW - 1, prefs.customAspectH) }) {
                                                Icon(Icons.Outlined.Remove, contentDescription = "Decrease width", modifier = Modifier.size(16.dp))
                                            }
                                            Text("W:${prefs.customAspectW}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                            IconButton(onClick = { viewModel.setCustomAspectDimensions(prefs.customAspectW + 1, prefs.customAspectH) }) {
                                                Icon(Icons.Outlined.Add, contentDescription = "Increase width", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.surfaceContainer,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            IconButton(onClick = { viewModel.setCustomAspectDimensions(prefs.customAspectW, prefs.customAspectH - 1) }) {
                                                Icon(Icons.Outlined.Remove, contentDescription = "Decrease height", modifier = Modifier.size(16.dp))
                                            }
                                            Text("H:${prefs.customAspectH}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                            IconButton(onClick = { viewModel.setCustomAspectDimensions(prefs.customAspectW, prefs.customAspectH + 1) }) {
                                                Icon(Icons.Outlined.Add, contentDescription = "Increase height", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Tabbed, Bounded & Zero-Overlap Pro Manual / Tone / Detail Deck (keeps viewfinder & shutter always visible!)
                AnimatedVisibility(
                    visible = showAdjustPanel,
                    enter = expandVertically(MemoriesssMotion.spatialFast()) + fadeIn(),
                    exit = shrinkVertically(MemoriesssMotion.spatialFast()) + fadeOut()
                ) {
                    val isPro = captureMode == CameraCaptureMode.PRO
                    val tabLabels = if (isPro) listOf("Manual", "Tone", "Detail") else listOf("Tone", "Detail")
                    val safeTab = adjustPanelTab.coerceIn(0, tabLabels.lastIndex)

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .border(1.dp, colors.outlineVariant, RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Header row with title, segmented tabs, Auto/Reset, and Close
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isPro) {
                                        "PRO · ${if (proIso == 0) "AUTO" else "ISO $proIso"} · ${proKelvin}K"
                                    } else {
                                        "CAMERA TUNE"
                                    },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = colors.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isPro) {
                                        Surface(
                                            onClick = { viewModel.resetProControls() },
                                            shape = CircleShape,
                                            color = colors.surfaceContainer
                                        ) {
                                            Text(
                                                "Auto",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { showAdjustPanel = false },
                                        shape = CircleShape,
                                        color = colors.surfaceContainer
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(5.dp)) {
                                            Icon(
                                                Icons.Outlined.Close,
                                                contentDescription = "Close controls",
                                                tint = colors.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Compact M3 Expressive Segmented Tabs
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                tabLabels.forEachIndexed { idx, lbl ->
                                    val selected = safeTab == idx
                                    Surface(
                                        onClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            adjustPanelTab = idx
                                        },
                                        shape = CircleShape,
                                        color = if (selected) colors.primary else colors.surfaceContainer,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = lbl,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            // Bounded scrollable drawer content — guarantees zero overlap with viewfinder/shutter
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 188.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 4.dp)
                            ) {
                                val showingManual = isPro && safeTab == 0
                                val showingTone = (isPro && safeTab == 1) || (!isPro && safeTab == 0)

                                if (showingManual) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(listOf(0, 100, 200, 400, 800, 1600, 3200)) { iso ->
                                            ExpressiveMorphChip(
                                                selected = proIso == iso,
                                                onClick = { viewModel.setProIso(iso) },
                                                label = if (iso == 0) "ISO Auto" else "ISO $iso",
                                                hapticsEnabled = prefs.hapticsEnabled
                                            )
                                        }
                                    }
                                    val shutters = listOf(
                                        0L to "S Auto",
                                        1_000_000_000L / 4000L to "1/4000",
                                        1_000_000_000L / 1000L to "1/1000",
                                        1_000_000_000L / 250L to "1/250",
                                        1_000_000_000L / 60L to "1/60",
                                        1_000_000_000L / 15L to "1/15",
                                        500_000_000L to "0.5s"
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(shutters) { (ns, lbl) ->
                                            ExpressiveMorphChip(
                                                selected = proShutterNs == ns,
                                                onClick = { viewModel.setProShutterNs(ns) },
                                                label = lbl,
                                                hapticsEnabled = prefs.hapticsEnabled
                                            )
                                        }
                                    }
                                    CameraSliderRow(
                                        label = "WB Kelvin",
                                        valueText = "${proKelvin}K",
                                        value = proKelvin.toFloat(),
                                        range = 2500f..8000f
                                    ) {
                                        viewModel.setProKelvin((it / 100f).roundToInt() * 100)
                                    }
                                    CameraSliderRow(
                                        label = "Focus Dist",
                                        valueText = "${(manualFocusNorm * 100).roundToInt()}%",
                                        value = manualFocusNorm,
                                        range = 0f..1f
                                    ) {
                                        focusMode = FocusModeOption.MANUAL
                                        manualFocusNorm = it
                                    }
                                } else if (showingTone) {
                                    CameraSliderRow(
                                        label = "Exposure",
                                        valueText = String.format(Locale.US, "%+.1f", exposureBias),
                                        value = exposureBias,
                                        range = -1f..1f
                                    ) { viewModel.setCameraExposureBias(it) }
                                    CameraSliderRow(
                                        label = "Brightness",
                                        valueText = "${(brightnessBias * 100).roundToInt()}",
                                        value = brightnessBias,
                                        range = -1f..1f
                                    ) { viewModel.setCameraBrightnessBias(it) }
                                    CameraSliderRow(
                                        label = "Filter Mix",
                                        valueText = "${(activeFilterIntensity * 100).roundToInt()}%",
                                        value = activeFilterIntensity,
                                        range = 0f..1f
                                    ) { viewModel.setCameraFilterIntensity(it) }
                                    if (focusMode == FocusModeOption.MANUAL && !isPro) {
                                        CameraSliderRow(
                                            label = "Focus Dist",
                                            valueText = "${(manualFocusNorm * 100).roundToInt()}%",
                                            value = manualFocusNorm,
                                            range = 0f..1f
                                        ) { manualFocusNorm = it }
                                    }
                                } else {
                                    CameraSliderRow(
                                        label = "Sharpen",
                                        valueText = "${(prefs.cameraSharpness * 100).roundToInt()}%",
                                        value = prefs.cameraSharpness,
                                        range = 0f..1f
                                    ) { viewModel.setCameraSharpness(it) }
                                    CameraSliderRow(
                                        label = "Film Grain",
                                        valueText = "${(prefs.cameraGrain * 100).roundToInt()}%",
                                        value = prefs.cameraGrain,
                                        range = 0f..1f
                                    ) { viewModel.setCameraGrain(it) }
                                    if (prefs.cameraGrain > 0.04f) {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(top = 2.dp)
                                        ) {
                                            items(GrainTextureStyle.entries) { gStyle ->
                                                ExpressiveMorphChip(
                                                    selected = prefs.cameraGrainStyle == gStyle,
                                                    onClick = { viewModel.setCameraGrainStyle(gStyle) },
                                                    label = gStyle.label,
                                                    hapticsEnabled = prefs.hapticsEnabled
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Filter Strip
                AnimatedVisibility(
                    visible = showFilterStrip,
                    enter = expandVertically(MemoriesssMotion.spatialFast()) + fadeIn(),
                    exit = shrinkVertically(MemoriesssMotion.spatialFast()) + fadeOut()
                ) {
                    var selectedFilterCat by remember { mutableStateOf(FilterCategory.ALL) }
                    val visibleFilters = remember(selectedFilterCat) { FilmFilters.byCategory(selectedFilterCat) }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(FilterCategory.entries, key = { it.name }) { cat ->
                                ExpressiveMorphChip(
                                    selected = selectedFilterCat == cat,
                                    onClick = { selectedFilterCat = cat },
                                    label = cat.label,
                                    hapticsEnabled = prefs.hapticsEnabled
                                )
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(visibleFilters, key = { it.id }) { spec ->
                                val selected = spec.id == activeFilterId
                                val chipBg by animateColorAsState(
                                    targetValue = if (selected) colors.primary else colors.surfaceContainerHigh,
                                    animationSpec = MemoriesssMotion.effectsFast(),
                                    label = "filterChipBg"
                                )
                                Surface(
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        viewModel.setCameraFilter(spec.id)
                                    },
                                    shape = CircleShape,
                                    tonalElevation = 0.dp,
                                    color = chipBg,
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = 1.dp,
                                        color = if (selected) colors.primary else colors.outlineVariant
                                    ),
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 13.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(spec.previewColor)
                                                .border(1.dp, colors.surface, CircleShape)
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = spec.name,
                                            color = if (selected) colors.onPrimary else colors.onSurface,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // WAYSHOTS Live Camera Effects Drawer (all 74 v3.0 Aestheticplay effects across 7 categories)
                AnimatedVisibility(
                    visible = showWayshotsPanel,
                    enter = expandVertically(MemoriesssMotion.spatialFast()) + fadeIn(),
                    exit = shrinkVertically(MemoriesssMotion.spatialFast()) + fadeOut()
                ) {
                    var selectedWsCategory by remember { mutableStateOf(EffectCategory.DREAMY) }
                    var focusedWsUid by remember { mutableStateOf<String?>(null) }
                    val categoryEffects = remember(selectedWsCategory) { EffectType.byCategory(selectedWsCategory) }
                    val focusedItem = remember(cameraWayshots, focusedWsUid) {
                        cameraWayshots.firstOrNull { it.uid == focusedWsUid } ?: cameraWayshots.lastOrNull()
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                            .testTag("camera_wayshots_drawer")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.AutoFixHigh,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "WAYSHOTS",
                                        color = colors.onSurface,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.8.sp
                                    )
                                    if (cameraWayshots.isNotEmpty()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.primaryContainer
                                        ) {
                                            Text(
                                                text = "${cameraWayshots.count { it.enabled }} active",
                                                color = colors.onPrimaryContainer,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (cameraWayshots.isNotEmpty()) {
                                        TextButton(
                                            onClick = {
                                                viewModel.clearCameraWayshots()
                                                focusedWsUid = null
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text("Clear", fontSize = 11.sp)
                                        }
                                    }
                                    IconButton(
                                        onClick = { showWayshotsPanel = false },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = "Close Wayshots drawer",
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            if (cameraWayshots.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(cameraWayshots, key = { it.uid }) { item ->
                                        val isFocused = focusedItem?.uid == item.uid
                                        Surface(
                                            onClick = { focusedWsUid = item.uid },
                                            shape = CircleShape,
                                            color = if (isFocused) colors.primaryContainer else colors.surfaceContainer,
                                            border = androidx.compose.foundation.BorderStroke(
                                                1.dp,
                                                if (isFocused) colors.primary else colors.outlineVariant
                                            ),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (item.enabled) colors.primary else colors.outline
                                                        )
                                                        .clickable {
                                                            viewModel.setCameraWayshotEnabled(item.uid, !item.enabled)
                                                        }
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = item.type?.label ?: item.typeId,
                                                    color = if (isFocused) colors.onPrimaryContainer else colors.onSurface,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    Icons.Outlined.Close,
                                                    contentDescription = "Remove Wayshot",
                                                    tint = colors.onSurfaceVariant,
                                                    modifier = Modifier
                                                        .size(15.dp)
                                                        .clickable {
                                                            viewModel.removeCameraWayshot(item.uid)
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }

                                focusedItem?.let { item ->
                                    CameraSliderRow(
                                        label = item.type?.label ?: "Intensity",
                                        valueText = "${(item.intensity * 100).roundToInt()}%",
                                        value = item.intensity,
                                        range = 0f..1f
                                    ) { v ->
                                        viewModel.updateCameraWayshotIntensity(item.uid, v)
                                    }
                                }
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(EffectCategory.entries, key = { it.id }) { cat ->
                                    ExpressiveMorphChip(
                                        selected = selectedWsCategory == cat,
                                        onClick = { selectedWsCategory = cat },
                                        label = cat.shortLabel,
                                        hapticsEnabled = prefs.hapticsEnabled
                                    )
                                }
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(categoryEffects, key = { it.id }) { effectType ->
                                    val isAdded = cameraWayshots.any { it.typeId == effectType.id }
                                    val chipBg by animateColorAsState(
                                        targetValue = if (isAdded) colors.primary else colors.surfaceContainer,
                                        animationSpec = MemoriesssMotion.effectsFast(),
                                        label = "wayshotChipBg"
                                    )
                                    Surface(
                                        onClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            viewModel.toggleCameraWayshot(effectType)
                                            if (!isAdded) {
                                                focusedWsUid = viewModel.cameraEffectStack.value.lastOrNull()?.uid
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        tonalElevation = 0.dp,
                                        color = chipBg,
                                        border = androidx.compose.foundation.BorderStroke(
                                            width = 1.dp,
                                            color = if (isAdded) colors.primary else colors.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .height(42.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isAdded) colors.onPrimary else Color(effectType.defaultColorHex)
                                                    )
                                            )
                                            Spacer(Modifier.width(7.dp))
                                            Text(
                                                text = effectType.label,
                                                color = if (isAdded) colors.onPrimary else colors.onSurface,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isAdded) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Shutter Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Recent Memory Thumbnail
                    val latest = memories.firstOrNull()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceContainerHigh)
                            .border(1.5.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                            .clickable {
                                if (latest != null) viewModel.openMemoryDetail(latest.id)
                                else viewModel.selectTab(AppTab.MEMORIES)
                            }
                            .testTag("camera_recent_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (latest != null && File(latest.editedPath).exists()) {
                            val thumbReq = remember(latest.editedPath) {
                                coil.request.ImageRequest.Builder(context)
                                    .data(File(latest.editedPath))
                                    .size(160)
                                    .crossfade(false)
                                    .build()
                            }
                            Image(
                                painter = rememberAsyncImagePainter(thumbReq),
                                contentDescription = "Latest memory",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Open memories", tint = colors.onSurface)
                        }
                    }

                    // Expressive Scalloped Shutter Button (tap = single shot, hold = rapid burst up to 10!)
                    val haloRotation by animateFloatAsState(
                        targetValue = when {
                            isBursting -> 90f
                            isCountingDown -> 45f
                            else -> 0f
                        },
                        animationSpec = MemoriesssMotion.spatialBouncy(),
                        label = "shutterHaloSpin"
                    )
                    val scallopShape = remember { ExpressiveScallopShape(lobes = 12, waveDepth = 0.08f) }
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .scale(if (isBursting) 0.90f else shutterScale.value)
                            .pointerInput(isBoothMode, captureMode, isCountingDown, timerOption) {
                                detectTapGestures(
                                    onTap = { triggerShutter() },
                                    onPress = {
                                        val releaseJob = scope.launch {
                                            delay(360L)
                                            if (!isBoothMode && captureMode != CameraCaptureMode.PANORAMA && !isCountingDown) {
                                                startBurstCapture()
                                            }
                                        }
                                        tryAwaitRelease()
                                        releaseJob.cancel()
                                        if (isBursting) {
                                            isBursting = false
                                        }
                                    }
                                )
                            }
                            .testTag("camera_shutter_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .graphicsLayer { rotationZ = haloRotation }
                                .clip(scallopShape)
                                .background(
                                    if (isCountingDown) colors.tertiary else colors.primaryContainer
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, colors.primary, CircleShape)
                                .background(colors.surfaceContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(if (isCountingDown) RoundedCornerShape(14.dp) else CircleShape)
                                    .background(
                                        if (isCountingDown) colors.tertiary else colors.primary
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCountingDown) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "Cancel timer",
                                        tint = colors.onTertiary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Import (distinct AddPhotoAlternate icon!) + Switch Camera
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = CircleShape,
                            tonalElevation = 0.dp,
                            color = colors.surfaceContainerHigh,
                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("camera_import_button")
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "Import photo", tint = colors.onSurface, modifier = Modifier.size(20.dp))
                            }
                        }
                        Surface(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                useFrontCamera = !useFrontCamera
                            },
                            shape = CircleShape,
                            tonalElevation = 0.dp,
                            color = colors.surfaceContainerHigh,
                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("camera_flip_button")
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Cameraswitch, contentDescription = "Switch camera", tint = colors.onSurface, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveQuickSetupDialog) {
        var setupName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveQuickSetupDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Save Camera Setup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Saves ${aspectRatioDisplayLabel(aspectRatio, prefs.customAspectW, prefs.customAspectH)}, ${prefs.cameraMegapixel.label}, sharpen, grain & ${prefs.exportFormat.label}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = setupName,
                        onValueChange = { setupName = it.take(28) },
                        label = { Text("Setup name") },
                        placeholder = { Text("Golden 24MP") },
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCurrentSettingsProfile(
                            name = setupName,
                            overrideRatio = aspectRatio,
                            overrideTimer = timerOption,
                            overrideFlash = flashMode,
                            overrideFocus = focusMode
                        )
                        showSaveQuickSetupDialog = false
                    },
                    shape = CircleShape,
                    enabled = setupName.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveQuickSetupDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CameraSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = colors.onSurface,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Surface(
                shape = CircleShape,
                color = colors.surfaceContainer
            ) {
                Text(
                    text = valueText,
                    color = colors.primary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
                inactiveTrackColor = colors.outlineVariant.copy(alpha = 0.65f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CameraGridOverlay(gridMode: GridMode, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val color = Color.White.copy(alpha = 0.45f)
        val stroke = 1.dp.toPx()
        val f1 = if (gridMode == GridMode.GOLDEN) 0.382f else 1f / 3f
        val f2 = if (gridMode == GridMode.GOLDEN) 0.618f else 2f / 3f
        drawLine(color, Offset(w * f1, 0f), Offset(w * f1, h), stroke)
        drawLine(color, Offset(w * f2, 0f), Offset(w * f2, h), stroke)
        drawLine(color, Offset(0f, h * f1), Offset(w, h * f1), stroke)
        drawLine(color, Offset(0f, h * f2), Offset(w, h * f2), stroke)
    }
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
