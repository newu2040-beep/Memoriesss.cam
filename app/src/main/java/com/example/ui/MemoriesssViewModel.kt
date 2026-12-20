package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MemoriesssApp
import com.example.data.challenge.DailyChallengeCatalog
import com.example.data.challenge.DailyChallengePrompt
import com.example.data.db.AlbumEntity
import com.example.data.db.AlbumWithMemories
import com.example.data.db.ChallengeLogEntity
import com.example.data.db.CustomPresetEntity
import com.example.data.db.MemoryEntity
import com.example.data.media.CameraSoundStyle
import com.example.data.model.AspectRatioOption
import com.example.data.model.CameraCaptureMode
import com.example.data.model.CameraMegapixelOption
import com.example.data.model.ExportFormat
import com.example.data.model.ExportQuality
import com.example.data.model.ExportResolutionPreset
import com.example.data.model.FlashModeOption
import com.example.data.model.FocusModeOption
import com.example.data.model.FrameStyle
import com.example.data.model.GrainTextureStyle
import com.example.data.model.GridMode
import com.example.data.model.OverlaySticker
import com.example.data.model.PhotoAdjustments
import com.example.data.model.PrinterEffectStyle
import com.example.data.model.SavedSettingsProfile
import com.example.data.model.SocialPlatform
import com.example.data.model.EffectStackItem
import com.example.data.model.EffectType
import com.example.data.model.TextOverlayItem
import com.example.data.model.TimerOption
import com.example.data.model.aspectRatioDisplayLabel
import com.example.data.model.resolveAspectRatio
import com.example.data.prefs.UserPreferences
import android.graphics.BitmapFactory
import android.provider.OpenableColumns
import com.example.data.model.FilmFilterSpec
import com.example.processing.CollageRenderer
import com.example.processing.CollageTemplate
import com.example.processing.FilmFilters
import com.example.processing.ImageProcessor
import com.example.processing.LutAndBreakdownEngine
import com.example.processing.LutExportFormat
import com.example.processing.PhotoBoothLayout
import com.example.processing.PhotoBoothOptions
import com.example.processing.PhotoBoothRenderer
import com.example.ui.theme.MemoriesssThemeId
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class AppTab(val route: String, val label: String) {
    CAMERA("camera", "Camera"),
    MEMORIES("memories", "Memories"),
    STUDIO("studio", "Studio"),
    PRESETS("presets", "Presets"),
    SETTINGS("settings", "Settings")
}

data class DevelopingCaptureState(
    val originalPath: String,
    val sourceBitmap: Bitmap,
    val processedPreview: Bitmap?,
    val adjustments: PhotoAdjustments,
    val dateLabel: String,
    val locationLabel: String,
    val aspectRatio: AspectRatioOption,
    val aspectRatioValue: Float = aspectRatio.ratio,
    val aspectRatioDisplay: String = aspectRatio.label,
    val captureMode: CameraCaptureMode = CameraCaptureMode.INSTANT,
    val motionFramePaths: List<String> = emptyList(),
    val isChallengeEntry: Boolean = false,
    val isSaving: Boolean = false
)

data class StudioEditorState(
    val sourceMemoryId: Long? = null,
    val originalPath: String? = null,
    val sourceBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val adjustments: PhotoAdjustments = PhotoAdjustments(),
    val dateLabel: String = "",
    val locationLabel: String = "",
    val undoStack: List<PhotoAdjustments> = emptyList(),
    val redoStack: List<PhotoAdjustments> = emptyList(),
    val isProcessing: Boolean = false,
    val isSaving: Boolean = false
)

data class PhotoBoothCaptureState(
    val originalPaths: List<String>,
    val bitmaps: List<Bitmap>,
    val options: PhotoBoothOptions,
    val previewStrip: Bitmap? = null,
    val dateLabel: String,
    val isRendering: Boolean = false,
    val isSaving: Boolean = false
)

class MemoriesssViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MemoriesssApp
    val repository = app.repository
    val printerService = app.printerService

    val preferences: StateFlow<UserPreferences> = repository.userPreferences.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserPreferences()
    )

    val allMemories: StateFlow<List<MemoryEntity>> = repository.allMemories.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val albums: StateFlow<List<AlbumWithMemories>> = repository.albumsWithMemories.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val customPresets: StateFlow<List<CustomPresetEntity>> = repository.customPresets.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val challengeLogs: StateFlow<List<ChallengeLogEntity>> = repository.challengeLogs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val todayChallenge: DailyChallengePrompt = DailyChallengeCatalog.todayChallenge()

    private val _selectedTab = MutableStateFlow(AppTab.CAMERA)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    // Active camera live preset
    private val _cameraFilterId = MutableStateFlow("kodak_gold")
    val cameraFilterId: StateFlow<String> = _cameraFilterId.asStateFlow()

    private val _cameraFilterIntensity = MutableStateFlow(0.85f)
    val cameraFilterIntensity: StateFlow<Float> = _cameraFilterIntensity.asStateFlow()

    private val _cameraExposureBias = MutableStateFlow(0f) // -1..1
    val cameraExposureBias: StateFlow<Float> = _cameraExposureBias.asStateFlow()

    private val _cameraBrightnessBias = MutableStateFlow(0f) // -1..1
    val cameraBrightnessBias: StateFlow<Float> = _cameraBrightnessBias.asStateFlow()

    private val _cameraChallengeActive = MutableStateFlow(false)
    val cameraChallengeActive: StateFlow<Boolean> = _cameraChallengeActive.asStateFlow()

    // v3.0 Camera Wayshots — live stackable effects applied automatically on shutter capture
    private val _cameraEffectStack = MutableStateFlow<List<EffectStackItem>>(emptyList())
    val cameraEffectStack: StateFlow<List<EffectStackItem>> = _cameraEffectStack.asStateFlow()

    // v2.0 Camera Modes & Pro / Optical controls
    private val _cameraCaptureMode = MutableStateFlow(CameraCaptureMode.INSTANT)
    val cameraCaptureMode: StateFlow<CameraCaptureMode> = _cameraCaptureMode.asStateFlow()

    private val _ultraSteadyEnabled = MutableStateFlow(false)
    val ultraSteadyEnabled: StateFlow<Boolean> = _ultraSteadyEnabled.asStateFlow()

    private val _ultraFocusEnabled = MutableStateFlow(true)
    val ultraFocusEnabled: StateFlow<Boolean> = _ultraFocusEnabled.asStateFlow()

    private val _proIso = MutableStateFlow(0) // 0 = Auto, else 100..3200
    val proIso: StateFlow<Int> = _proIso.asStateFlow()

    private val _proShutterNs = MutableStateFlow(0L) // 0L = Auto
    val proShutterNs: StateFlow<Long> = _proShutterNs.asStateFlow()

    private val _proKelvin = MutableStateFlow(5500) // 2500..8000K
    val proKelvin: StateFlow<Int> = _proKelvin.asStateFlow()

    private val _panoramaFrames = MutableStateFlow<List<String>>(emptyList())
    val panoramaFrames: StateFlow<List<String>> = _panoramaFrames.asStateFlow()

    // Instant developing reveal sheet
    private val _developingState = MutableStateFlow<DevelopingCaptureState?>(null)
    val developingState: StateFlow<DevelopingCaptureState?> = _developingState.asStateFlow()

    // Photo Booth strip customization overlay
    private val _photoBoothState = MutableStateFlow<PhotoBoothCaptureState?>(null)
    val photoBoothState: StateFlow<PhotoBoothCaptureState?> = _photoBoothState.asStateFlow()

    // Editing Studio state
    private val _studioState = MutableStateFlow(StudioEditorState())
    val studioState: StateFlow<StudioEditorState> = _studioState.asStateFlow()

    // Copied edits, sticker & text clipboards across Studio edits
    private val _copiedAdjustments = MutableStateFlow<PhotoAdjustments?>(null)
    val copiedAdjustments: StateFlow<PhotoAdjustments?> = _copiedAdjustments.asStateFlow()

    private val _copiedSticker = MutableStateFlow<OverlaySticker?>(null)
    val copiedSticker: StateFlow<OverlaySticker?> = _copiedSticker.asStateFlow()

    private val _copiedTextLayer = MutableStateFlow<TextOverlayItem?>(null)
    val copiedTextLayer: StateFlow<TextOverlayItem?> = _copiedTextLayer.asStateFlow()

    private var studioPreviewJob: Job? = null

    // Selected memory for detail modal
    private val _detailMemoryId = MutableStateFlow<Long?>(null)
    val detailMemoryId: StateFlow<Long?> = _detailMemoryId.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun setCameraFilter(filterId: String, intensity: Float = _cameraFilterIntensity.value) {
        _cameraFilterId.value = filterId
        _cameraFilterIntensity.value = intensity.coerceIn(0f, 1f)
    }

    fun setCameraFilterIntensity(intensity: Float) {
        _cameraFilterIntensity.value = intensity.coerceIn(0f, 1f)
    }

    fun setCameraExposureBias(bias: Float) {
        _cameraExposureBias.value = bias.coerceIn(-1f, 1f)
    }

    fun setCameraBrightnessBias(bias: Float) {
        _cameraBrightnessBias.value = bias.coerceIn(-1f, 1f)
    }

    fun toggleCameraWayshot(type: EffectType) {
        val current = _cameraEffectStack.value
        val existing = current.firstOrNull { it.typeId == type.id }
        _cameraEffectStack.value = if (existing != null) {
            current.filterNot { it.uid == existing.uid }
        } else {
            current + EffectStackItem.fromType(type)
        }
    }

    fun updateCameraWayshotIntensity(uid: String, intensity: Float) {
        _cameraEffectStack.value = _cameraEffectStack.value.map { item ->
            if (item.uid == uid) item.copy(intensity = intensity.coerceIn(0f, 1f)) else item
        }
    }

    fun setCameraWayshotEnabled(uid: String, enabled: Boolean) {
        _cameraEffectStack.value = _cameraEffectStack.value.map { item ->
            if (item.uid == uid) item.copy(enabled = enabled) else item
        }
    }

    fun removeCameraWayshot(uid: String) {
        _cameraEffectStack.value = _cameraEffectStack.value.filterNot { it.uid == uid }
    }

    fun clearCameraWayshots() {
        _cameraEffectStack.value = emptyList()
    }

    fun setCameraCaptureMode(mode: CameraCaptureMode) {
        _cameraCaptureMode.value = mode
    }

    fun setUltraSteadyEnabled(enabled: Boolean) {
        _ultraSteadyEnabled.value = enabled
    }

    fun setUltraFocusEnabled(enabled: Boolean) {
        _ultraFocusEnabled.value = enabled
    }

    fun setProIso(iso: Int) {
        _proIso.value = iso.coerceIn(0, 6400)
    }

    fun setProShutterNs(ns: Long) {
        _proShutterNs.value = ns.coerceAtLeast(0L)
    }

    fun setProKelvin(kelvin: Int) {
        _proKelvin.value = kelvin.coerceIn(2500, 8000)
    }

    fun resetProControls() {
        _proIso.value = 0
        _proShutterNs.value = 0L
        _proKelvin.value = 5500
        _cameraExposureBias.value = 0f
    }

    fun addPanoramaFrame(file: File) {
        _panoramaFrames.value = (_panoramaFrames.value + file.absolutePath).take(6)
    }

    fun cancelPanorama() {
        val stale = _panoramaFrames.value
        _panoramaFrames.value = emptyList()
        if (stale.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.mediaStorage.deletePrivateFiles(stale)
            }
        }
    }

    fun finishPanoramaStitch(locationLabel: String = "") {
        val frames = _panoramaFrames.value
        if (frames.size < 2) {
            emitMessage("Capture at least 2 overlapping frames for Panorama")
            return
        }
        _panoramaFrames.value = emptyList()
        viewModelScope.launch {
            val stitched = repository.mediaStorage.stitchPanorama(frames)
            withContext(Dispatchers.IO) {
                repository.mediaStorage.deletePrivateFiles(frames)
            }
            if (stitched == null) {
                emitMessage("Could not stitch panorama frames.")
                return@launch
            }
            onPhotoCapturedOrImported(
                file = stitched,
                aspectRatio = AspectRatioOption.RATIO_16_9,
                locationLabel = locationLabel,
                fromCamera = true,
                captureMode = CameraCaptureMode.PANORAMA
            )
        }
    }

    fun startChallengeCapture() {
        _cameraChallengeActive.value = true
        _cameraFilterId.value = todayChallenge.suggestedFilterId
        _selectedTab.value = AppTab.CAMERA
        emitMessage("Challenge mode: ${todayChallenge.title}")
    }

    fun cancelChallengeCapture() {
        _cameraChallengeActive.value = false
    }

    fun openMemoryDetail(id: Long?) {
        _detailMemoryId.value = id
    }

    /**
     * Triggered after real CameraX capture completes or user imports from Photo Picker.
     */
    fun onPhotoCapturedOrImported(
        file: File,
        aspectRatio: AspectRatioOption,
        locationLabel: String = "",
        fromCamera: Boolean = true,
        extraDigitalZoom: Float = 1f,
        captureMode: CameraCaptureMode = _cameraCaptureMode.value,
        ultraSteady: Boolean = _ultraSteadyEnabled.value,
        proKelvin: Int = _proKelvin.value,
        motionBurstPaths: List<String> = emptyList(),
        nightBurstPaths: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            val prefs = preferences.value
            val isPano = captureMode == CameraCaptureMode.PANORAMA
            val ratioValue = resolveAspectRatio(aspectRatio, prefs.customAspectW, prefs.customAspectH)
            val ratioDisplay = if (isPano) "PANO" else aspectRatioDisplayLabel(aspectRatio, prefs.customAspectW, prefs.customAspectH)
            if (fromCamera) {
                if (captureMode == CameraCaptureMode.NIGHT) {
                    if (nightBurstPaths.size >= 2) {
                        repository.mediaStorage.enhanceNightModeStack(nightBurstPaths, file.absolutePath)
                        val extras = nightBurstPaths.filter { it != file.absolutePath }
                        if (extras.isNotEmpty()) {
                            withContext(Dispatchers.IO) { repository.mediaStorage.deletePrivateFiles(extras) }
                        }
                    } else {
                        repository.mediaStorage.applyNightEnhancement(file.absolutePath)
                    }
                }
                if (extraDigitalZoom > 1.03f || (ultraSteady && extraDigitalZoom > 1.01f)) {
                    repository.mediaStorage.cropForDigitalZoom(file.absolutePath, extraDigitalZoom, ultraSteady)
                }
                if (!isPano) {
                    repository.mediaStorage.cropToAspectRatio(file.absolutePath, ratioValue)
                    if (prefs.effectiveTargetMp > 0.5f) {
                        repository.mediaStorage.applyTargetMegapixels(file.absolutePath, prefs.effectiveTargetMp)
                    }
                }
            }
            val bitmap = repository.mediaStorage.loadBitmap(file.absolutePath, maxDimension = if (isPano) 2600 else 2048)
            if (bitmap == null) {
                emitMessage("Could not decode photograph.")
                return@launch
            }
            val dateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val proTempDelta = if (captureMode == CameraCaptureMode.PRO && proKelvin != 5500) {
                ((proKelvin - 5500) / 2500f).coerceIn(-0.6f, 0.6f)
            } else 0f
            val baseSharpness = if (fromCamera) {
                when (captureMode) {
                    CameraCaptureMode.MICRO -> (prefs.cameraSharpness + 0.25f).coerceIn(0f, 1f)
                    else -> prefs.cameraSharpness
                }
            } else 0f

            val initialAdj = PhotoAdjustments(
                filterId = if (fromCamera) _cameraFilterId.value else "original",
                filterIntensity = if (fromCamera) _cameraFilterIntensity.value else 0.85f,
                exposure = if (fromCamera) _cameraExposureBias.value * 0.4f else 0f,
                brightness = if (fromCamera) _cameraBrightnessBias.value * 0.4f else 0f,
                temperature = proTempDelta,
                sharpness = baseSharpness,
                grain = if (fromCamera) prefs.cameraGrain else 0f,
                grainStyleId = prefs.cameraGrainStyle.id,
                grainSize = prefs.cameraGrainSize,
                frameStyleId = prefs.defaultFrameStyle.id,
                showDateStamp = prefs.defaultDateStamp,
                showWatermark = prefs.watermarkEnabled,
                watermarkText = prefs.watermarkText,
                motionFramePaths = motionBurstPaths,
                effectStack = if (fromCamera) _cameraEffectStack.value else emptyList()
            )
            val preview = ImageProcessor.processPhoto(bitmap, initialAdj, maxDimension = 1000)
            val resolvedAspect = if (isPano) bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f) else ratioValue
            _developingState.value = DevelopingCaptureState(
                originalPath = file.absolutePath,
                sourceBitmap = bitmap,
                processedPreview = preview,
                adjustments = initialAdj,
                dateLabel = dateLabel,
                locationLabel = locationLabel,
                aspectRatio = aspectRatio,
                aspectRatioValue = resolvedAspect,
                aspectRatioDisplay = ratioDisplay,
                captureMode = captureMode,
                motionFramePaths = motionBurstPaths,
                isChallengeEntry = _cameraChallengeActive.value
            )
            _cameraChallengeActive.value = false
        }
    }

    fun importPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val file = repository.mediaStorage.copyUriToPrivateStorage(uri, prefix = "import")
            if (file != null) {
                onPhotoCapturedOrImported(
                    file = file,
                    aspectRatio = preferences.value.defaultAspectRatio,
                    fromCamera = false
                )
            } else {
                emitMessage("Couldn't import selected image.")
            }
        }
    }

    fun updateDevelopingAdjustments(transform: (PhotoAdjustments) -> PhotoAdjustments) {
        val current = _developingState.value ?: return
        val next = transform(current.adjustments)
        val a = current.adjustments
        val visualChanged = next.filterId != a.filterId ||
            next.filterIntensity != a.filterIntensity ||
            next.sharpness != a.sharpness ||
            next.vignette != a.vignette ||
            next.vignetteStyleId != a.vignetteStyleId ||
            next.grain != a.grain ||
            next.grainStyleId != a.grainStyleId ||
            next.grainSize != a.grainSize ||
            next.lightLeakStyleId != a.lightLeakStyleId ||
            next.lightLeakIntensity != a.lightLeakIntensity ||
            next.showDustOverlay != a.showDustOverlay ||
            next.dustStyleId != a.dustStyleId ||
            next.cropLeft != a.cropLeft ||
            next.cropTop != a.cropTop ||
            next.cropRight != a.cropRight ||
            next.cropBottom != a.cropBottom ||
            next.cropAspectRatio != a.cropAspectRatio ||
            next.rotationSteps != a.rotationSteps ||
            next.straightenAngle != a.straightenAngle ||
            next.flipHorizontal != a.flipHorizontal ||
            next.flipVertical != a.flipVertical ||
            next.effectStack != a.effectStack
        _developingState.value = current.copy(adjustments = next)
        if (visualChanged) {
            viewModelScope.launch {
                val updated = ImageProcessor.processPhoto(current.sourceBitmap, next, maxDimension = 960)
                _developingState.value = _developingState.value?.copy(processedPreview = updated)
            }
        }
    }

    fun updateDevelopingLocation(label: String) {
        _developingState.value = _developingState.value?.copy(locationLabel = label)
    }

    fun dismissDeveloping(deleteOriginal: Boolean = false) {
        val current = _developingState.value
        _developingState.value = null
        if (deleteOriginal && current != null) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.mediaStorage.deletePrivateFiles(listOf(current.originalPath))
            }
        }
    }

    fun saveDevelopingMemory(
        alsoExportToGallery: Boolean = false,
        shareAfter: Boolean = false,
        openInStudioAfter: Boolean = false,
        socialPlatform: SocialPlatform? = null,
        exportWithoutFrame: Boolean = false
    ) {
        val current = _developingState.value ?: return
        if (current.isSaving) return
        _developingState.value = current.copy(isSaving = true)

        viewModelScope.launch {
            val prefs = preferences.value
            val targetMaxDim = prefs.effectiveMaxExportDim
            val targetFormat = prefs.exportFormat
            val effectiveAdj = if (exportWithoutFrame) {
                current.adjustments.copy(frameStyleId = FrameStyle.BORDERLESS.id)
            } else current.adjustments
            val fullSource = repository.mediaStorage.loadBitmapSafeForExport(current.originalPath, targetMaxDim)
                ?: current.sourceBitmap
            val processed = ImageProcessor.processPhoto(
                fullSource,
                effectiveAdj,
                maxDimension = targetMaxDim
            )
            if (fullSource !== current.sourceBitmap && fullSource !== processed && !fullSource.isRecycled) {
                fullSource.recycle()
            }
            val framed = ImageProcessor.renderFramedMemory(
                getApplication(),
                processed,
                effectiveAdj,
                current.dateLabel,
                current.locationLabel
            )
            val editedFile = repository.mediaStorage.saveBitmapPrivate(
                framed,
                quality = prefs.exportQuality,
                prefix = if (exportWithoutFrame) "memory_frameless" else "memory",
                format = targetFormat
            )
            val exif = repository.readExif(current.originalPath)
            val memory = MemoryEntity(
                originalPath = current.originalPath,
                editedPath = editedFile.absolutePath,
                filterId = effectiveAdj.filterId,
                filterIntensity = effectiveAdj.filterIntensity,
                frameStyleId = effectiveAdj.frameStyleId,
                caption = effectiveAdj.caption,
                dateLabel = current.dateLabel,
                locationLabel = current.locationLabel,
                aspectRatio = current.aspectRatioDisplay,
                isFavorite = false,
                adjustmentsJson = effectiveAdj.toJson(),
                exifSummary = "${exif.focalLength} · ${exif.aperture} · ${exif.iso}",
                isChallengeEntry = current.isChallengeEntry
            )
            val id = repository.saveMemory(memory)
            if (current.isChallengeEntry) {
                repository.logDailyChallenge(todayChallenge.dayKey, todayChallenge.title, id)
            }
            var exportedToGallery = false
            if (alsoExportToGallery || prefs.autoSaveToGallery) {
                val exported = repository.exportToGallery(
                    editedFile.absolutePath,
                    if (exportWithoutFrame) "mem_clean_$id" else "mem_$id",
                    prefs.exportQuality,
                    targetFormat,
                    targetMaxDim
                )
                if (exported != null) {
                    exportedToGallery = true
                    if (prefs.notificationsEnabled) {
                        com.example.data.media.NotificationsHelper.notifyMemorySaved(
                            getApplication(),
                            if (exportWithoutFrame) "Frameless Photo Saved" else "Memory Saved to Gallery",
                            effectiveAdj.caption.ifBlank { "Saved in Pictures/Memoriesss (${targetFormat.label})." }
                        )
                    }
                }
            }
            if (socialPlatform != null) {
                val opened = repository.mediaStorage.shareToSocial(editedFile.absolutePath, effectiveAdj.caption, socialPlatform)
                if (!opened && socialPlatform != SocialPlatform.SYSTEM) {
                    emitMessage("${socialPlatform.label} not found — opened share sheet")
                }
            } else if (shareAfter) {
                repository.mediaStorage.sharePhoto(editedFile.absolutePath, effectiveAdj.caption)
            }
            processed.recycle()
            framed.recycle()

            _developingState.value = null
            val kb = editedFile.length() / 1024f
            val sizeLabel = if (kb >= 1024f) String.format(Locale.US, "%.1f MB", kb / 1024f) else "${kb.toInt()} KB"
            emitMessage(
                if (exportedToGallery) {
                    val tag = if (exportWithoutFrame) "No Frame · " else ""
                    "Saved ($tag${targetFormat.label} · ${framedWidthLabel(editedFile.absolutePath)} · $sizeLabel)"
                } else "Memory developed & saved ($sizeLabel)"
            )
            if (openInStudioAfter) {
                loadMemoryIntoStudio(memory.copy(id = id))
                _selectedTab.value = AppTab.STUDIO
            }
        }
    }

    // PHOTO BOOTH SEQUENCE & CUSTOM STRIP
    fun startPhotoBoothReview(
        files: List<File>,
        aspectRatio: AspectRatioOption,
        shotCount: Int,
        locationLabel: String = ""
    ) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            val bitmaps = withContext(Dispatchers.IO) {
                files.mapNotNull {
                    repository.mediaStorage.loadBitmap(it.absolutePath, maxDimension = 1400)
                }
            }
            if (bitmaps.isEmpty()) {
                emitMessage("Could not decode Photo Booth shots.")
                return@launch
            }
            val layout = when (shotCount) {
                2 -> PhotoBoothLayout.DUO_2
                3 -> PhotoBoothLayout.STRIP_3
                else -> PhotoBoothLayout.STRIP_4
            }
            val opts = PhotoBoothOptions(
                layout = layout,
                slotAspectRatio = aspectRatio,
                filterId = _cameraFilterId.value,
                filterIntensity = _cameraFilterIntensity.value,
                exposure = _cameraExposureBias.value * 0.4f,
                brightness = _cameraBrightnessBias.value * 0.4f,
                locationLabel = locationLabel,
                showDate = preferences.value.defaultDateStamp
            )
            val dateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            _photoBoothState.value = PhotoBoothCaptureState(
                originalPaths = files.map { it.absolutePath },
                bitmaps = bitmaps,
                options = opts,
                dateLabel = dateLabel,
                isRendering = true
            )
            val preview = PhotoBoothRenderer.renderStrip(
                getApplication(),
                bitmaps,
                opts,
                dateLabel,
                targetWidthPx = 960
            )
            _photoBoothState.value = _photoBoothState.value?.copy(previewStrip = preview, isRendering = false)
        }
    }

    fun updatePhotoBoothOptions(transform: (PhotoBoothOptions) -> PhotoBoothOptions) {
        val current = _photoBoothState.value ?: return
        val next = transform(current.options)
        if (next == current.options) return
        _photoBoothState.value = current.copy(options = next, isRendering = true)
        viewModelScope.launch {
            val preview = PhotoBoothRenderer.renderStrip(
                getApplication(),
                current.bitmaps,
                next,
                current.dateLabel,
                targetWidthPx = 960
            )
            _photoBoothState.value = _photoBoothState.value?.copy(previewStrip = preview, isRendering = false)
        }
    }

    fun savePhotoBoothStrip(
        alsoExportToGallery: Boolean = true,
        socialPlatform: SocialPlatform? = null
    ) {
        val current = _photoBoothState.value ?: return
        if (current.isSaving) return
        _photoBoothState.value = current.copy(isSaving = true)

        viewModelScope.launch {
            val prefs = preferences.value
            val targetMaxDim = prefs.effectiveMaxExportDim.coerceAtMost(2800)
            val targetFormat = prefs.exportFormat
            val rendered = PhotoBoothRenderer.renderStrip(
                getApplication(),
                current.bitmaps,
                current.options,
                current.dateLabel,
                targetWidthPx = targetMaxDim.coerceAtLeast(1080)
            )
            val file = repository.mediaStorage.saveBitmapPrivate(
                rendered,
                quality = prefs.exportQuality,
                prefix = "booth",
                format = targetFormat
            )
            val memory = MemoryEntity(
                originalPath = current.originalPaths.firstOrNull() ?: file.absolutePath,
                editedPath = file.absolutePath,
                filterId = current.options.filterId,
                filterIntensity = current.options.filterIntensity,
                frameStyleId = current.options.paperTheme.name.lowercase(),
                caption = current.options.title.ifBlank { "Photo Booth" },
                dateLabel = current.dateLabel,
                locationLabel = current.options.locationLabel,
                aspectRatio = current.options.slotAspectRatio.label,
                mediaType = "photobooth"
            )
            val id = repository.saveMemory(memory)
            var exported = false
            if (alsoExportToGallery || prefs.autoSaveToGallery) {
                val uri = repository.exportToGallery(
                    file.absolutePath,
                    "booth_$id",
                    prefs.exportQuality,
                    targetFormat,
                    prefs.effectiveMaxExportDim
                )
                exported = uri != null
                if (exported && prefs.notificationsEnabled) {
                    com.example.data.media.NotificationsHelper.notifyMemorySaved(
                        getApplication(),
                        "Photo Booth Strip Saved",
                        "Saved in Pictures/Memoriesss (${targetFormat.label})."
                    )
                }
            }
            if (socialPlatform != null) {
                val ok = repository.mediaStorage.shareToSocial(file.absolutePath, memory.caption, socialPlatform)
                if (!ok && socialPlatform != SocialPlatform.SYSTEM) {
                    emitMessage("${socialPlatform.label} not found — opened share sheet")
                }
            }
            rendered.recycle()
            _photoBoothState.value = null
            emitMessage(if (exported) "Photo Booth strip saved to Gallery!" else "Photo Booth strip saved!")
        }
    }

    fun dismissPhotoBooth(deleteOriginals: Boolean = true) {
        val current = _photoBoothState.value
        _photoBoothState.value = null
        if (deleteOriginals && current != null) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.mediaStorage.deletePrivateFiles(current.originalPaths)
            }
        }
    }

    // STUDIO EDITOR
    fun loadMemoryIntoStudio(memory: MemoryEntity) {
        viewModelScope.launch {
            val bmp = repository.mediaStorage.loadBitmap(memory.originalPath, maxDimension = 1500)
                ?: repository.mediaStorage.loadBitmap(memory.editedPath, maxDimension = 1500)
                ?: run {
                    emitMessage("Could not load photo into Studio.")
                    return@launch
                }
            val adj = PhotoAdjustments.fromJson(memory.adjustmentsJson).let {
                if (it.caption.isEmpty() && memory.caption.isNotEmpty()) it.copy(caption = memory.caption) else it
            }
            _studioState.value = StudioEditorState(
                sourceMemoryId = memory.id,
                originalPath = memory.originalPath,
                sourceBitmap = bmp,
                previewBitmap = null,
                adjustments = adj,
                dateLabel = memory.dateLabel,
                locationLabel = memory.locationLabel,
                isProcessing = true
            )
            _selectedTab.value = AppTab.STUDIO
            refreshStudioPreview()
        }
    }

    fun loadUriIntoStudio(uri: Uri) {
        viewModelScope.launch {
            val file = repository.mediaStorage.copyUriToPrivateStorage(uri, prefix = "studio")
            if (file == null) {
                emitMessage("Could not import image.")
                return@launch
            }
            val bmp = repository.mediaStorage.loadBitmap(file.absolutePath, maxDimension = 1500)
            if (bmp == null) {
                emitMessage("Could not decode image.")
                return@launch
            }
            val prefs = preferences.value
            val dateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            _studioState.value = StudioEditorState(
                sourceMemoryId = null,
                originalPath = file.absolutePath,
                sourceBitmap = bmp,
                previewBitmap = null,
                adjustments = PhotoAdjustments(
                    frameStyleId = prefs.defaultFrameStyle.id,
                    showDateStamp = prefs.defaultDateStamp,
                    showWatermark = prefs.watermarkEnabled,
                    watermarkText = prefs.watermarkText
                ),
                dateLabel = dateLabel,
                locationLabel = "",
                isProcessing = true
            )
            _selectedTab.value = AppTab.STUDIO
            refreshStudioPreview()
        }
    }

    fun updateStudioAdjustment(pushUndo: Boolean = true, transform: (PhotoAdjustments) -> PhotoAdjustments) {
        val current = _studioState.value
        val prev = current.adjustments
        val next = transform(prev)
        if (next == prev) return
        val newUndo = if (pushUndo) (current.undoStack + prev).takeLast(30) else current.undoStack
        _studioState.value = current.copy(
            adjustments = next,
            undoStack = newUndo,
            redoStack = if (pushUndo) emptyList() else current.redoStack
        )
        val onlyOverlayOrFrameChanged = current.previewBitmap != null &&
            prev.copy(
                stickers = next.stickers,
                textLayers = next.textLayers,
                overlayText = next.overlayText,
                overlayTextY = next.overlayTextY,
                overlayTextColorHex = next.overlayTextColorHex,
                caption = next.caption,
                captionFontId = next.captionFontId,
                captionColorHex = next.captionColorHex,
                frameStyleId = next.frameStyleId,
                cornerRadiusDp = next.cornerRadiusDp,
                shadowStrength = next.shadowStrength,
                borderThickness = next.borderThickness,
                photoTiltDeg = next.photoTiltDeg,
                showDateStamp = next.showDateStamp,
                useAmberFilmDate = next.useAmberFilmDate,
                showWatermark = next.showWatermark,
                watermarkText = next.watermarkText
            ) == next
        if (!onlyOverlayOrFrameChanged) {
            refreshStudioPreview()
        }
    }

    fun importStickerIntoStudio(uri: Uri, onImported: (String) -> Unit = {}) {
        viewModelScope.launch {
            val file = repository.mediaStorage.importCustomStickerFromUri(uri)
            if (file == null) {
                emitMessage("Could not import custom sticker")
                return@launch
            }
            val newId = "custom_${UUID.randomUUID().toString().take(8)}"
            updateStudioAdjustment(pushUndo = true) { adj ->
                adj.copy(
                    stickers = adj.stickers + OverlaySticker(
                        id = newId,
                        content = "Sticker",
                        xFraction = 0.5f,
                        yFraction = 0.48f,
                        scale = 1.0f,
                        rotationDeg = 0f,
                        imagePath = file.absolutePath
                    )
                )
            }
            onImported(newId)
            emitMessage("Custom sticker imported")
        }
    }

    fun copySticker(sticker: OverlaySticker) {
        _copiedSticker.value = sticker
        emitMessage("Sticker copied")
    }

    fun pasteSticker(onPasted: (String) -> Unit = {}) {
        val clip = _copiedSticker.value ?: run {
            emitMessage("No copied sticker yet")
            return
        }
        val newId = "s_${UUID.randomUUID().toString().take(8)}"
        val pasted = clip.copy(
            id = newId,
            xFraction = (clip.xFraction + 0.06f).coerceIn(0.08f, 0.92f),
            yFraction = (clip.yFraction + 0.06f).coerceIn(0.08f, 0.92f)
        )
        updateStudioAdjustment(pushUndo = true) { it.copy(stickers = it.stickers + pasted) }
        onPasted(newId)
        emitMessage("Sticker pasted")
    }

    fun deleteSticker(id: String) {
        updateStudioAdjustment(pushUndo = true) { adj ->
            adj.copy(stickers = adj.stickers.filterNot { it.id == id })
        }
    }

    fun copyTextLayer(item: TextOverlayItem) {
        _copiedTextLayer.value = item
        emitMessage("Text style & layer copied")
    }

    fun pasteTextLayer(onPasted: (String) -> Unit = {}) {
        val clip = _copiedTextLayer.value ?: run {
            emitMessage("No copied text yet")
            return
        }
        val newId = "txt_${UUID.randomUUID().toString().take(8)}"
        val pasted = clip.copy(
            id = newId,
            xFraction = (clip.xFraction + 0.05f).coerceIn(0.08f, 0.92f),
            yFraction = (clip.yFraction + 0.05f).coerceIn(0.08f, 0.92f)
        )
        updateStudioAdjustment(pushUndo = true) { adj ->
            val base = adj.effectiveTextLayers()
            adj.copy(textLayers = base + pasted, overlayText = "")
        }
        onPasted(newId)
        emitMessage("Text pasted")
    }

    fun deleteTextLayer(id: String) {
        updateStudioAdjustment(pushUndo = true) { adj ->
            val base = adj.effectiveTextLayers().filterNot { it.id == id }
            adj.copy(textLayers = base, overlayText = "")
        }
    }

    fun studioUndo() {
        val current = _studioState.value
        val prev = current.undoStack.lastOrNull() ?: return
        _studioState.value = current.copy(
            adjustments = prev,
            undoStack = current.undoStack.dropLast(1),
            redoStack = (current.redoStack + current.adjustments).takeLast(30)
        )
        refreshStudioPreview()
    }

    fun studioRedo() {
        val current = _studioState.value
        val next = current.redoStack.lastOrNull() ?: return
        _studioState.value = current.copy(
            adjustments = next,
            undoStack = (current.undoStack + current.adjustments).takeLast(30),
            redoStack = current.redoStack.dropLast(1)
        )
        refreshStudioPreview()
    }

    fun copyStudioEdits() {
        _copiedAdjustments.value = _studioState.value.adjustments
        emitMessage("Edits copied — paste on any photo")
    }

    fun pasteStudioEdits() {
        val copied = _copiedAdjustments.value ?: run {
            emitMessage("No copied edits yet")
            return
        }
        updateStudioAdjustment(pushUndo = true) { current ->
            copied.copy(
                caption = current.caption,
                stickers = current.stickers,
                textLayers = current.textLayers,
                overlayText = current.overlayText
            )
        }
        emitMessage("Edits pasted")
    }

    fun resetStudioEdits() {
        updateStudioAdjustment(pushUndo = true) { PhotoAdjustments() }
        emitMessage("Edits reset")
    }

    private fun refreshStudioPreview() {
        val snap = _studioState.value
        val src = snap.sourceBitmap ?: return
        val hasHeavyEffects = snap.adjustments.effectStack.any { it.enabled && it.intensity > 0.005f }
        studioPreviewJob?.cancel()
        studioPreviewJob = viewModelScope.launch {
            val previewDim = if (hasHeavyEffects) 720 else 900
            val processed = ImageProcessor.processPhoto(src, snap.adjustments, maxDimension = previewDim)
            _studioState.value = _studioState.value.copy(previewBitmap = processed, isProcessing = false)
        }
    }

    // ─── v3.0 Aestheticplay Non-Destructive Effect Stack Actions ──────────────

    fun addEffectToStack(type: EffectType, onAdded: (String) -> Unit = {}) {
        val item = EffectStackItem.fromType(type)
        updateStudioAdjustment(pushUndo = true) { adj ->
            adj.copy(effectStack = adj.effectStack + item)
        }
        onAdded(item.uid)
        emitMessage("Added ${type.label}")
    }

    fun updateEffectInStack(
        uid: String,
        pushUndo: Boolean = false,
        transform: (EffectStackItem) -> EffectStackItem
    ) {
        updateStudioAdjustment(pushUndo = pushUndo) { adj ->
            adj.copy(
                effectStack = adj.effectStack.map { if (it.uid == uid) transform(it) else it }
            )
        }
    }

    fun toggleEffectEnabled(uid: String) {
        updateEffectInStack(uid, pushUndo = true) { it.copy(enabled = !it.enabled) }
    }

    fun moveEffectInStack(uid: String, delta: Int) {
        updateStudioAdjustment(pushUndo = true) { adj ->
            val list = adj.effectStack.toMutableList()
            val idx = list.indexOfFirst { it.uid == uid }
            val target = idx + delta
            if (idx !in list.indices || target !in list.indices) return@updateStudioAdjustment adj
            val moved = list.removeAt(idx)
            list.add(target, moved)
            adj.copy(effectStack = list)
        }
    }

    fun duplicateEffectInStack(uid: String, onDuplicated: (String) -> Unit = {}) {
        val current = _studioState.value.adjustments.effectStack
        val idx = current.indexOfFirst { it.uid == uid }
        if (idx < 0) return
        val copy = current[idx].duplicate()
        updateStudioAdjustment(pushUndo = true) { adj ->
            val list = adj.effectStack.toMutableList()
            val insertAt = (list.indexOfFirst { it.uid == uid } + 1).coerceIn(0, list.size)
            list.add(insertAt, copy)
            adj.copy(effectStack = list)
        }
        onDuplicated(copy.uid)
        emitMessage("Duplicated ${copy.type?.label ?: "effect"}")
    }

    fun removeEffectFromStack(uid: String) {
        updateStudioAdjustment(pushUndo = true) { adj ->
            adj.copy(effectStack = adj.effectStack.filterNot { it.uid == uid })
        }
    }

    fun resetEffectStack() {
        updateStudioAdjustment(pushUndo = true) { adj ->
            adj.copy(effectStack = emptyList())
        }
        emitMessage("Cleared effect stack")
    }

    fun importDoubleExposureImage(uri: Uri, itemUid: String) {
        viewModelScope.launch {
            val file = repository.mediaStorage.copyUriToPrivateStorage(uri, prefix = "double_exp")
            if (file == null) {
                emitMessage("Could not load second image")
                return@launch
            }
            updateEffectInStack(itemUid, pushUndo = true) {
                it.copy(secondaryImagePath = file.absolutePath)
            }
            emitMessage("Second image loaded for Double Exposure")
        }
    }

    fun saveStudioEdits(
        saveAsCopy: Boolean = false,
        exportToGallery: Boolean = false,
        exportWithoutFrame: Boolean = false,
        socialPlatform: SocialPlatform? = null
    ) {
        val current = _studioState.value
        val src = current.sourceBitmap ?: return
        val origPath = current.originalPath ?: return
        if (current.isSaving) return
        _studioState.value = current.copy(isSaving = true)

        viewModelScope.launch {
            val prefs = preferences.value
            val targetMaxDim = prefs.effectiveMaxExportDim
            val targetFormat = prefs.exportFormat
            val fullSource = repository.mediaStorage.loadBitmapSafeForExport(origPath, targetMaxDim) ?: src
            val processed = ImageProcessor.processPhoto(fullSource, current.adjustments, maxDimension = targetMaxDim)
            if (fullSource !== src && fullSource !== processed && !fullSource.isRecycled) {
                fullSource.recycle()
            }
            val renderAdj = if (exportWithoutFrame) {
                current.adjustments.copy(frameStyleId = FrameStyle.BORDERLESS.id)
            } else current.adjustments
            val framed = ImageProcessor.renderFramedMemory(
                getApplication(),
                processed,
                renderAdj,
                current.dateLabel,
                current.locationLabel
            )
            val savedFile = repository.mediaStorage.saveBitmapPrivate(
                framed,
                prefs.exportQuality,
                prefix = if (exportWithoutFrame) "studio_clean" else "studio",
                format = targetFormat
            )
            val exif = repository.readExif(origPath)

            val savedId = if (!saveAsCopy && !exportWithoutFrame && current.sourceMemoryId != null) {
                val existing = repository.getMemory(current.sourceMemoryId)
                if (existing != null) {
                    repository.updateMemory(
                        existing.copy(
                            editedPath = savedFile.absolutePath,
                            filterId = current.adjustments.filterId,
                            filterIntensity = current.adjustments.filterIntensity,
                            frameStyleId = current.adjustments.frameStyleId,
                            caption = current.adjustments.caption,
                            adjustmentsJson = current.adjustments.toJson()
                        )
                    )
                    existing.id
                } else {
                    repository.saveMemory(
                        MemoryEntity(
                            originalPath = origPath,
                            editedPath = savedFile.absolutePath,
                            filterId = renderAdj.filterId,
                            filterIntensity = renderAdj.filterIntensity,
                            frameStyleId = renderAdj.frameStyleId,
                            caption = renderAdj.caption,
                            dateLabel = current.dateLabel,
                            locationLabel = current.locationLabel,
                            adjustmentsJson = renderAdj.toJson(),
                            exifSummary = "${exif.focalLength} · ${exif.aperture} · ${exif.iso}"
                        )
                    )
                }
            } else {
                repository.saveMemory(
                    MemoryEntity(
                        originalPath = origPath,
                        editedPath = savedFile.absolutePath,
                        filterId = renderAdj.filterId,
                        filterIntensity = renderAdj.filterIntensity,
                        frameStyleId = renderAdj.frameStyleId,
                        caption = renderAdj.caption,
                        dateLabel = current.dateLabel,
                        locationLabel = current.locationLabel,
                        adjustmentsJson = renderAdj.toJson(),
                        exifSummary = "${exif.focalLength} · ${exif.aperture} · ${exif.iso}"
                    )
                )
            }

            val exportedUri = if (exportToGallery) {
                repository.exportToGallery(
                    savedFile.absolutePath,
                    if (exportWithoutFrame) "studio_clean_$savedId" else "studio_$savedId",
                    prefs.exportQuality,
                    prefs.exportFormat,
                    prefs.effectiveMaxExportDim
                )
            } else null
            if (socialPlatform != null) {
                val opened = repository.mediaStorage.shareToSocial(savedFile.absolutePath, renderAdj.caption, socialPlatform)
                if (!opened && socialPlatform != SocialPlatform.SYSTEM) {
                    emitMessage("${socialPlatform.label} not found — opened share sheet")
                }
            }
            processed.recycle()
            framed.recycle()

            val kb = savedFile.length() / 1024f
            val sizeLabel = if (kb >= 1024f) String.format(Locale.US, "%.1f MB", kb / 1024f) else "${kb.toInt()} KB"
            val dimsLabel = framedWidthLabel(savedFile.absolutePath)
            _studioState.value = _studioState.value.copy(sourceMemoryId = savedId, isSaving = false)
            emitMessage(
                when {
                    exportToGallery && exportedUri == null -> "Export failed — try a lower resolution"
                    exportToGallery && exportWithoutFrame -> "Exported frameless (${prefs.exportFormat.label} · $dimsLabel · $sizeLabel)"
                    exportToGallery -> "Exported (${prefs.exportFormat.label} · $dimsLabel · $sizeLabel)"
                    saveAsCopy -> "Saved as duplicate memory ($sizeLabel)"
                    else -> "Studio edits saved ($sizeLabel)"
                }
            )
        }
    }

    fun applyPresetToStudio(preset: CustomPresetEntity) {
        val adj = PhotoAdjustments.fromJson(preset.adjustmentsJson)
        if (_studioState.value.sourceBitmap != null) {
            updateStudioAdjustment(pushUndo = true) { cur ->
                adj.copy(caption = cur.caption, stickers = cur.stickers)
            }
            _selectedTab.value = AppTab.STUDIO
            emitMessage("Applied preset \"${preset.name}\"")
        } else {
            _cameraFilterId.value = preset.filterId
            _cameraFilterIntensity.value = preset.filterIntensity
            _selectedTab.value = AppTab.CAMERA
            emitMessage("Loaded \"${preset.name}\" on camera")
        }
    }

    fun saveCustomPreset(name: String, fromStudio: Boolean = true) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val adj = if (fromStudio) _studioState.value.adjustments
        else PhotoAdjustments(filterId = _cameraFilterId.value, filterIntensity = _cameraFilterIntensity.value)
        viewModelScope.launch {
            repository.saveCustomPreset(
                CustomPresetEntity(
                    name = trimmed,
                    filterId = adj.filterId,
                    filterIntensity = adj.filterIntensity,
                    frameStyleId = adj.frameStyleId,
                    adjustmentsJson = adj.toJson()
                )
            )
            emitMessage("Saved preset \"$trimmed\"")
        }
    }

    fun saveMixedPreset(
        name: String,
        filterAId: String,
        filterBId: String,
        mixRatio: Float,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        temperature: Float,
        fade: Float,
        grain: Float,
        vignette: Float,
        lightLeakStyleId: String,
        useInCameraImmediately: Boolean = true
    ) {
        val trimmed = name.trim().ifBlank { "Custom Mix" }
        val mixFilterId = if (mixRatio <= 0.01f) filterAId
        else if (mixRatio >= 0.99f) filterBId
        else FilmFilters.makeMixId(filterAId, filterBId, mixRatio)
        val adj = PhotoAdjustments(
            filterId = mixFilterId,
            filterIntensity = 1f,
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            temperature = temperature,
            fade = fade,
            grain = grain,
            vignette = vignette,
            lightLeakStyleId = lightLeakStyleId,
            frameStyleId = preferences.value.defaultFrameStyle.id
        )
        viewModelScope.launch {
            repository.saveCustomPreset(
                CustomPresetEntity(
                    name = trimmed,
                    filterId = mixFilterId,
                    filterIntensity = 1f,
                    frameStyleId = adj.frameStyleId,
                    adjustmentsJson = adj.toJson()
                )
            )
            if (useInCameraImmediately) {
                _cameraFilterId.value = mixFilterId
                _cameraFilterIntensity.value = 1f
                emitMessage("Saved \"$trimmed\" & loaded on Camera")
            } else {
                emitMessage("Saved custom preset \"$trimmed\"")
            }
        }
    }

    fun deleteCustomPreset(preset: CustomPresetEntity) {
        viewModelScope.launch {
            repository.deleteCustomPreset(preset)
            emitMessage("Deleted preset")
        }
    }

    fun renameCustomPreset(preset: CustomPresetEntity, newName: String) {
        val trimmed = newName.trim().take(32)
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateCustomPreset(preset.copy(name = trimmed))
            emitMessage("Renamed preset to \"$trimmed\"")
        }
    }

    fun duplicateCustomPreset(preset: CustomPresetEntity) {
        viewModelScope.launch {
            val copyName = "${preset.name.take(24)} Copy"
            repository.saveCustomPreset(
                preset.copy(id = 0, name = copyName, createdAt = System.currentTimeMillis())
            )
            emitMessage("Duplicated \"$copyName\"")
        }
    }

    fun shareToSocial(path: String, caption: String, platform: SocialPlatform) {
        val ok = repository.mediaStorage.shareToSocial(path, caption, platform)
        if (!ok && platform != SocialPlatform.SYSTEM) {
            emitMessage("${platform.label} not found — opened share sheet")
        }
    }

    private fun framedWidthLabel(path: String): String {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        return if (bounds.outWidth > 0 && bounds.outHeight > 0) "${bounds.outWidth}×${bounds.outHeight}" else "HQ"
    }

    /**
     * Saves a press-and-hold burst capture sequence: stores all frames in Memories/Gallery
     * and opens the hero shot in the mechanical instant-print overlay.
     */
    fun saveBurstSequence(
        files: List<File>,
        aspectRatio: AspectRatioOption,
        locationLabel: String = ""
    ) {
        if (files.isEmpty()) return
        if (files.size == 1) {
            onPhotoCapturedOrImported(
                file = files.first(),
                aspectRatio = aspectRatio,
                locationLabel = locationLabel,
                fromCamera = true
            )
            return
        }
        viewModelScope.launch {
            val prefs = preferences.value
            val ratioValue = resolveAspectRatio(aspectRatio, prefs.customAspectW, prefs.customAspectH)
            val ratioDisplay = aspectRatioDisplayLabel(aspectRatio, prefs.customAspectW, prefs.customAspectH)
            val dateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val filterId = _cameraFilterId.value
            val filterIntensity = _cameraFilterIntensity.value
            var savedCount = 0

            withContext(Dispatchers.IO) {
                files.drop(1).forEachIndexed { idx, file ->
                    repository.mediaStorage.cropToAspectRatio(file.absolutePath, ratioValue)
                    val adj = PhotoAdjustments(
                        filterId = filterId,
                        filterIntensity = filterIntensity,
                        exposure = _cameraExposureBias.value * 0.4f,
                        brightness = _cameraBrightnessBias.value * 0.4f,
                        sharpness = prefs.cameraSharpness,
                        grain = prefs.cameraGrain,
                        frameStyleId = prefs.defaultFrameStyle.id,
                        showDateStamp = prefs.defaultDateStamp
                    )
                    val src = repository.mediaStorage.loadBitmap(file.absolutePath, maxDimension = 1800) ?: return@forEachIndexed
                    val processed = ImageProcessor.processPhoto(src, adj, maxDimension = 1800)
                    val framed = ImageProcessor.renderFramedMemory(getApplication(), processed, adj, dateLabel, locationLabel)
                    val outFile = repository.mediaStorage.saveBitmapPrivate(framed, prefs.exportQuality, prefix = "burst_${idx + 2}", format = prefs.exportFormat)
                    repository.saveMemory(
                        MemoryEntity(
                            originalPath = file.absolutePath,
                            editedPath = outFile.absolutePath,
                            filterId = filterId,
                            filterIntensity = filterIntensity,
                            frameStyleId = adj.frameStyleId,
                            caption = "Burst #${idx + 2}",
                            dateLabel = dateLabel,
                            locationLabel = locationLabel,
                            aspectRatio = ratioDisplay,
                            adjustmentsJson = adj.toJson(),
                            mediaType = "burst"
                        )
                    )
                    if (prefs.autoSaveToGallery) {
                        repository.exportToGallery(outFile.absolutePath, "burst_${idx + 2}", prefs.exportQuality, prefs.exportFormat, prefs.effectiveMaxExportDim)
                    }
                    src.recycle(); processed.recycle(); framed.recycle()
                    savedCount++
                }
            }

            emitMessage("Burst captured ${files.size} frames ($savedCount saved) — printing hero shot")
            onPhotoCapturedOrImported(
                file = files.first(),
                aspectRatio = aspectRatio,
                locationLabel = locationLabel,
                fromCamera = true
            )
        }
    }

    /**
     * Imports a user LUT file (.cube, .3dl, .json recipe, or Hald CLUT .png) into custom presets.
     */
    fun importLutFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val resolver = getApplication<Application>().contentResolver
                val fileName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Imported_LUT.cube"
                val lower = fileName.lowercase(Locale.US)
                if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp")) {
                    val bmp = resolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
                        ?: return@withContext null
                    LutAndBreakdownEngine.parseHaldClutBitmap(fileName, bmp).also { bmp.recycle() }
                } else {
                    val text = resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: return@withContext null
                    LutAndBreakdownEngine.parseTextLut(fileName, text)
                }
            }
            if (result == null) {
                emitMessage("Could not parse LUT. Supports .cube, .3dl, .json & Hald CLUT .png")
                return@launch
            }
            val entity = CustomPresetEntity(
                name = result.name,
                filterId = result.adjustments.filterId,
                filterIntensity = result.adjustments.filterIntensity,
                frameStyleId = result.adjustments.frameStyleId,
                adjustmentsJson = result.adjustments.toJson()
            )
            repository.saveCustomPreset(entity)
            if (_studioState.value.sourceBitmap != null) {
                updateStudioAdjustment(pushUndo = true) { cur ->
                    result.adjustments.copy(caption = cur.caption, stickers = cur.stickers)
                }
            } else {
                _cameraFilterId.value = result.adjustments.filterId
                _cameraFilterIntensity.value = result.adjustments.filterIntensity
            }
            emitMessage("Imported ${result.formatLabel}: \"${result.name}\"")
        }
    }

    /**
     * Exports a LUT (.cube, .3dl, Hald CLUT .png, or .json recipe) to a SAF Document Uri.
     */
    fun exportLutToUri(
        uri: Uri,
        format: LutExportFormat,
        title: String,
        spec: FilmFilterSpec,
        adj: PhotoAdjustments? = null
    ) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = LutAndBreakdownEngine.exportLutBytes(format, title, spec, adj)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    } != null
                }.getOrDefault(false)
            }
            emitMessage(
                if (ok) "Exported ${format.label} for \"$title\""
                else "Could not export ${format.label}"
            )
        }
    }

    /**
     * Renders and exports a detailed editorial Editing Breakdown Card image to Pictures/Memoriesss.
     */
    fun exportEditingBreakdownCard(
        title: String,
        spec: FilmFilterSpec,
        adj: PhotoAdjustments,
        previewBitmap: Bitmap? = null,
        sourcePath: String? = null,
        exifSummary: String = "",
        shareAfter: Boolean = false
    ) {
        viewModelScope.launch {
            val cardBmp = withContext(Dispatchers.Default) {
                val baseSrc = when {
                    sourcePath != null -> repository.mediaStorage.loadBitmap(sourcePath, maxDimension = 1400)
                    previewBitmap != null -> previewBitmap.copy(Bitmap.Config.ARGB_8888, false)
                    else -> null
                } ?: return@withContext null
                val processed = ImageProcessor.processPhoto(baseSrc, adj, maxDimension = 1400)
                val card = LutAndBreakdownEngine.renderEditingBreakdownCard(
                    heroBitmap = processed,
                    title = title,
                    spec = spec,
                    adj = adj,
                    exifSummary = exifSummary
                )
                if (baseSrc !== processed && !baseSrc.isRecycled) baseSrc.recycle()
                if (!processed.isRecycled) processed.recycle()
                card
            }
            if (cardBmp == null) {
                emitMessage("No image available for breakdown card")
                return@launch
            }
            val uri = repository.mediaStorage.exportBitmapToGallery(
                bitmap = cardBmp,
                displayName = "breakdown_${spec.id}",
                format = ExportFormat.PNG,
                quality = ExportQuality.LOSSLESS
            )
            if (shareAfter) {
                val privFile = repository.mediaStorage.saveBitmapPrivate(
                    cardBmp,
                    ExportQuality.HIGH,
                    prefix = "breakdown",
                    format = ExportFormat.JPEG
                )
                repository.mediaStorage.sharePhoto(privFile.absolutePath, "$title · ${spec.stockLabel} Editing Breakdown")
            }
            cardBmp.recycle()
            emitMessage(
                if (uri != null) "Saved Editing Breakdown Card to Pictures/Memoriesss"
                else "Could not save breakdown card"
            )
        }
    }

    // GALLERY ACTIONS
    fun toggleFavorite(memory: MemoryEntity) {
        viewModelScope.launch { repository.toggleFavorite(memory) }
    }

    fun updateMemoryMeta(memory: MemoryEntity, caption: String, note: String, location: String) {
        viewModelScope.launch {
            val adj = PhotoAdjustments.fromJson(memory.adjustmentsJson).copy(caption = caption)
            repository.updateMemory(
                memory.copy(caption = caption, note = note, locationLabel = location, adjustmentsJson = adj.toJson())
            )
            emitMessage("Memory details updated")
        }
    }

    fun renameMemory(memory: MemoryEntity, newCaption: String) {
        viewModelScope.launch {
            val adj = PhotoAdjustments.fromJson(memory.adjustmentsJson).copy(caption = newCaption)
            repository.updateMemory(memory.copy(caption = newCaption, adjustmentsJson = adj.toJson()))
            emitMessage(if (newCaption.isNotBlank()) "Renamed to \"$newCaption\"" else "Name cleared")
        }
    }

    fun updateMemoryStickers(memory: MemoryEntity, stickers: List<OverlaySticker>) {
        viewModelScope.launch {
            val adj = PhotoAdjustments.fromJson(memory.adjustmentsJson).copy(stickers = stickers)
            repository.updateMemory(memory.copy(adjustmentsJson = adj.toJson()))
            emitMessage(if (stickers.isEmpty()) "Stickers cleared" else "Updated ${stickers.size} sticker${if (stickers.size == 1) "" else "s"}")
        }
    }

    fun deleteMemory(memory: MemoryEntity) {
        viewModelScope.launch {
            repository.deleteMemory(memory)
            if (_detailMemoryId.value == memory.id) _detailMemoryId.value = null
            emitMessage("Memory deleted")
        }
    }

    fun deleteMemories(memories: List<MemoryEntity>) {
        viewModelScope.launch {
            repository.deleteMemories(memories)
            emitMessage("Deleted ${memories.size} memories")
        }
    }

    fun exportMemoryToGallery(memory: MemoryEntity, original: Boolean = false, frameless: Boolean = false) {
        viewModelScope.launch {
            val prefs = preferences.value
            val targetMaxDim = prefs.effectiveMaxExportDim
            val uri = if (frameless && !original) {
                val src = withContext(Dispatchers.IO) {
                    repository.mediaStorage.loadBitmap(memory.originalPath, maxDimension = targetMaxDim)
                        ?: repository.mediaStorage.loadBitmap(memory.editedPath, maxDimension = targetMaxDim)
                }
                if (src == null) {
                    emitMessage("Could not load photo")
                    return@launch
                }
                val cleanAdj = PhotoAdjustments.fromJson(memory.adjustmentsJson)
                    .copy(frameStyleId = FrameStyle.BORDERLESS.id)
                val processed = ImageProcessor.processPhoto(src, cleanAdj, maxDimension = targetMaxDim)
                val cleanFile = repository.mediaStorage.saveBitmapPrivate(
                    processed, prefs.exportQuality, prefix = "clean_export", format = prefs.exportFormat
                )
                src.recycle()
                processed.recycle()
                repository.exportToGallery(
                    cleanFile.absolutePath, "mem_clean_${memory.id}",
                    prefs.exportQuality, prefs.exportFormat, targetMaxDim
                )
            } else {
                val path = if (original) memory.originalPath else memory.editedPath
                repository.exportToGallery(
                    path, "mem_${memory.id}",
                    prefs.exportQuality, prefs.exportFormat, targetMaxDim
                )
            }
            val label = if (frameless) "No Frame · " else ""
            emitMessage(
                if (uri != null) "Saved to Pictures/Memoriesss ($label${prefs.exportFormat.label} · ${targetMaxDim}px)"
                else "Export failed"
            )
        }
    }

    fun createAlbum(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createAlbum(name, description)
            emitMessage("Created album \"${name.trim()}\"")
        }
    }

    fun deleteAlbum(album: AlbumEntity) {
        viewModelScope.launch {
            repository.deleteAlbum(album)
            emitMessage("Album removed")
        }
    }

    fun toggleMemoryInAlbum(memoryId: Long, albumId: Long, currentlyIn: Boolean) {
        viewModelScope.launch {
            if (currentlyIn) repository.removeMemoryFromAlbum(memoryId, albumId)
            else repository.addMemoryToAlbum(memoryId, albumId)
        }
    }

    fun createCollage(memories: List<MemoryEntity>, template: CollageTemplate, title: String) {
        if (memories.size < 2) {
            emitMessage("Select at least 2 photos")
            return
        }
        viewModelScope.launch {
            val bitmaps = withContext(Dispatchers.IO) {
                memories.mapNotNull {
                    repository.mediaStorage.loadBitmap(it.editedPath, maxDimension = 1000)
                        ?: repository.mediaStorage.loadBitmap(it.originalPath, maxDimension = 1000)
                }
            }
            if (bitmaps.size < 2) {
                emitMessage("Could not load selected photos")
                return@launch
            }
            val result = CollageRenderer.renderCollage(getApplication(), bitmaps, template, title.ifBlank { "Memories" })
            val file = repository.mediaStorage.saveBitmapPrivate(result, preferences.value.exportQuality, prefix = "collage")
            bitmaps.forEach { it.recycle() }
            result.recycle()

            val dateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            repository.saveMemory(
                MemoryEntity(
                    originalPath = file.absolutePath,
                    editedPath = file.absolutePath,
                    filterId = "original",
                    frameStyleId = FrameStyle.BORDERLESS.id,
                    caption = title.ifBlank { template.label },
                    dateLabel = dateLabel,
                    aspectRatio = "3:4",
                    mediaType = template.name.lowercase()
                )
            )
            emitMessage("${template.label} saved to Memories!")
        }
    }

    // PREFERENCES UPDATES
    fun setTheme(id: MemoriesssThemeId) = viewModelScope.launch { repository.preferences.setTheme(id) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.preferences.setThemeMode(mode) }
    fun setAppFontStyle(style: com.example.ui.theme.AppFontStyle) = viewModelScope.launch { repository.preferences.setAppFontStyle(style) }
    fun setSilentShutter(enabled: Boolean) = viewModelScope.launch { repository.preferences.setSilentShutter(enabled) }
    fun setCameraSoundStyle(style: CameraSoundStyle) = viewModelScope.launch { repository.preferences.setCameraSoundStyle(style) }
    fun setPrintSoundEnabled(enabled: Boolean) = viewModelScope.launch { repository.preferences.setPrintSoundEnabled(enabled) }
    fun setPrintSoundStyle(style: com.example.data.media.PrintSoundStyle) = viewModelScope.launch { repository.preferences.setPrintSoundStyle(style) }
    fun setPrinterEffectStyle(style: PrinterEffectStyle) = viewModelScope.launch { repository.preferences.setPrinterEffectStyle(style) }
    fun setGridMode(mode: GridMode) = viewModelScope.launch { repository.preferences.setGridMode(mode) }
    fun setDefaultAspectRatio(opt: AspectRatioOption) = viewModelScope.launch { repository.preferences.setDefaultAspectRatio(opt) }
    fun setCustomAspectDimensions(w: Int, h: Int) = viewModelScope.launch { repository.preferences.setCustomAspectDimensions(w, h) }
    fun setCameraMegapixel(opt: CameraMegapixelOption) = viewModelScope.launch { repository.preferences.setCameraMegapixel(opt) }
    fun setCustomCameraMp(mp: Float) = viewModelScope.launch { repository.preferences.setCustomCameraMp(mp) }
    fun setDefaultTimer(timer: TimerOption) = viewModelScope.launch { repository.preferences.setDefaultTimer(timer) }
    fun setDefaultFlash(flash: FlashModeOption) = viewModelScope.launch { repository.preferences.setDefaultFlash(flash) }
    fun setDefaultFocusMode(focus: FocusModeOption) = viewModelScope.launch { repository.preferences.setDefaultFocusMode(focus) }
    fun setDefaultFrameStyle(frame: FrameStyle) = viewModelScope.launch { repository.preferences.setDefaultFrameStyle(frame) }
    fun setCameraSharpness(v: Float) = viewModelScope.launch { repository.preferences.setCameraSharpness(v) }
    fun setCameraGrain(v: Float) = viewModelScope.launch { repository.preferences.setCameraGrain(v) }
    fun setCameraGrainStyle(style: GrainTextureStyle) = viewModelScope.launch { repository.preferences.setCameraGrainStyle(style) }
    fun setCameraGrainSize(size: Float) = viewModelScope.launch { repository.preferences.setCameraGrainSize(size) }
    fun setExportQuality(quality: ExportQuality) = viewModelScope.launch { repository.preferences.setExportQuality(quality) }
    fun setExportFormat(format: ExportFormat) = viewModelScope.launch { repository.preferences.setExportFormat(format) }
    fun setExportResolution(preset: ExportResolutionPreset) = viewModelScope.launch { repository.preferences.setExportResolution(preset) }
    fun setCustomExportMaxDim(dim: Int) = viewModelScope.launch { repository.preferences.setCustomExportMaxDim(dim) }
    fun setBackupOriginal(enabled: Boolean) = viewModelScope.launch { repository.preferences.setBackupOriginal(enabled) }
    fun setAutoSaveToGallery(enabled: Boolean) = viewModelScope.launch { repository.preferences.setAutoSaveToGallery(enabled) }
    fun setDateStamp(enabled: Boolean) = viewModelScope.launch { repository.preferences.setDateStamp(enabled) }
    fun setLocationTag(enabled: Boolean) = viewModelScope.launch { repository.preferences.setLocationTag(enabled) }
    fun setWatermark(enabled: Boolean, text: String) = viewModelScope.launch { repository.preferences.setWatermark(enabled, text) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { repository.preferences.setHapticsEnabled(enabled) }
    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { repository.preferences.setNotificationsEnabled(enabled) }
    fun setShowZoomOverlay(enabled: Boolean) = viewModelScope.launch { repository.preferences.setShowZoomOverlay(enabled) }

    fun saveCurrentSettingsProfile(
        name: String,
        overrideRatio: AspectRatioOption? = null,
        overrideTimer: TimerOption? = null,
        overrideFlash: FlashModeOption? = null,
        overrideFocus: FocusModeOption? = null
    ) {
        val trimmed = name.trim().ifBlank { "My Setup" }.take(28)
        val prefs = preferences.value
        val newProfile = SavedSettingsProfile(
            id = "profile_${System.currentTimeMillis()}",
            name = trimmed,
            aspectRatioLabel = (overrideRatio ?: prefs.defaultAspectRatio).label,
            customAspectW = prefs.customAspectW,
            customAspectH = prefs.customAspectH,
            megapixelName = prefs.cameraMegapixel.name,
            customCameraMp = prefs.customCameraMp,
            exportFormatName = prefs.exportFormat.name,
            exportQualityName = prefs.exportQuality.name,
            exportResolutionName = prefs.exportResolution.name,
            customExportMaxDim = prefs.customExportMaxDim,
            filterId = _cameraFilterId.value,
            filterIntensity = _cameraFilterIntensity.value,
            sharpness = prefs.cameraSharpness,
            grain = prefs.cameraGrain,
            grainStyleId = prefs.cameraGrainStyle.id,
            grainSize = prefs.cameraGrainSize,
            frameStyleId = prefs.defaultFrameStyle.id,
            timerSeconds = (overrideTimer ?: prefs.defaultTimer).seconds,
            gridName = prefs.gridMode.name,
            flashName = (overrideFlash ?: prefs.defaultFlash).name,
            focusName = (overrideFocus ?: prefs.defaultFocusMode).name
        )
        viewModelScope.launch {
            val updated = listOf(newProfile) + prefs.savedProfiles.filterNot { it.name.equals(trimmed, ignoreCase = true) }
            repository.preferences.setSavedProfilesJson(SavedSettingsProfile.listToJson(updated.take(12)))
            emitMessage("Saved setup \"$trimmed\"")
        }
    }

    fun applySettingsProfile(profile: SavedSettingsProfile) {
        viewModelScope.launch {
            repository.preferences.applyProfile(profile)
            _cameraFilterId.value = profile.filterId
            _cameraFilterIntensity.value = profile.filterIntensity
            emitMessage("Applied setup \"${profile.name}\"")
        }
    }

    fun deleteSettingsProfile(profileId: String) {
        viewModelScope.launch {
            val updated = preferences.value.savedProfiles.filterNot { it.id == profileId }
            repository.preferences.setSavedProfilesJson(SavedSettingsProfile.listToJson(updated))
            emitMessage("Setup removed")
        }
    }

    fun sendTestNotification() {
        com.example.data.media.NotificationsHelper.sendTestNotification(getApplication())
        emitMessage("Test notification sent")
    }
}
