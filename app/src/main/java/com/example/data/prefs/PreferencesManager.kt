package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.media.CameraSoundStyle
import com.example.data.media.PrintSoundStyle
import com.example.data.model.AspectRatioOption
import com.example.data.model.AutoCleanupScope
import com.example.data.model.CameraBodyStyle
import com.example.data.model.CameraMegapixelOption
import com.example.data.model.ExportFormat
import com.example.data.model.ExportQuality
import com.example.data.model.ExportResolutionPreset
import com.example.data.model.FlashModeOption
import com.example.data.model.FocusModeOption
import com.example.data.model.FrameStyle
import com.example.data.model.GrainTextureStyle
import com.example.data.model.GridMode
import com.example.data.model.PrinterEffectStyle
import com.example.data.model.SavedSettingsProfile
import com.example.data.model.ShootOrientation
import com.example.data.model.TimerOption
import com.example.data.model.VideoStabilizationMode
import com.example.data.model.aspectRatioDisplayLabel
import com.example.data.model.resolveAspectRatio
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.MemoriesssThemeId
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt
import kotlin.math.sqrt

private val Context.dataStore by preferencesDataStore(name = "memoriesss_prefs")

data class UserPreferences(
    val themeId: MemoriesssThemeId = MemoriesssThemeId.SKYLIGHT,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val appFontStyle: AppFontStyle = AppFontStyle.THEME_DEFAULT,
    val cameraBodyStyle: CameraBodyStyle = CameraBodyStyle.KODAK_VINTAGE,
    val silentShutter: Boolean = false,
    val cameraSoundStyle: CameraSoundStyle = CameraSoundStyle.INSTANT_SNAP,
    val printSoundEnabled: Boolean = true,
    val printSoundStyle: PrintSoundStyle = PrintSoundStyle.MOTOR_WHIR,
    val printerEffectStyle: PrinterEffectStyle = PrinterEffectStyle.INSTANT_ROLLER,
    val gridMode: GridMode = GridMode.THIRDS,
    val defaultAspectRatio: AspectRatioOption = AspectRatioOption.RATIO_3_4,
    val customAspectW: Int = 4,
    val customAspectH: Int = 5,
    val cameraMegapixel: CameraMegapixelOption = CameraMegapixelOption.AUTO_MAX,
    val customCameraMp: Float = 12f,
    val defaultTimer: TimerOption = TimerOption.OFF,
    val defaultFlash: FlashModeOption = FlashModeOption.AUTO,
    val defaultFocusMode: FocusModeOption = FocusModeOption.AUTO,
    val defaultFrameStyle: FrameStyle = FrameStyle.CLASSIC_POLAROID,
    val cameraSharpness: Float = 0f,
    val cameraGrain: Float = 0f,
    val cameraGrainStyle: GrainTextureStyle = GrainTextureStyle.FINE_SILVER,
    val cameraGrainSize: Float = 1f,
    val exportQuality: ExportQuality = ExportQuality.HIGH,
    val exportFormat: ExportFormat = ExportFormat.JPEG,
    val exportResolution: ExportResolutionPreset = ExportResolutionPreset.QHD_2K,
    val customExportMaxDim: Int = 2400,
    val backupOriginal: Boolean = true,
    val autoSaveToGallery: Boolean = true,
    val defaultDateStamp: Boolean = true,
    val enableLocationTag: Boolean = false,
    val watermarkEnabled: Boolean = false,
    val watermarkText: String = "MEMORIESSS",
    val hapticsEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val showZoomOverlay: Boolean = true,
    val navBarHidden: Boolean = false,
    val autoCleanupEnabled: Boolean = false,
    val autoCleanupTriggerAtMs: Long = 0L,
    val autoCleanupScope: AutoCleanupScope = AutoCleanupScope.PHOTOS_AND_VIDEOS,
    val autoCleanupKeepFavorites: Boolean = true,
    val lastAutoCleanupAtMs: Long = 0L,
    val lastAutoCleanupCount: Int = 0,
    val shootOrientation: ShootOrientation = ShootOrientation.AUTO,
    val unlock60fps: Boolean = true,
    val videoStabilizationMode: VideoStabilizationMode = VideoStabilizationMode.STANDARD_EIS,
    val savedProfilesJson: String = SavedSettingsProfile.defaultStarterJson()
) {
    val effectiveMaxExportDim: Int
        get() = if (exportResolution == ExportResolutionPreset.CUSTOM) customExportMaxDim.coerceIn(720, 6144)
        else exportResolution.maxDim

    val effectiveAspectRatio: Float
        get() = resolveAspectRatio(defaultAspectRatio, customAspectW, customAspectH)

    val effectiveAspectRatioLabel: String
        get() = aspectRatioDisplayLabel(defaultAspectRatio, customAspectW, customAspectH)

    val effectiveTargetMp: Float
        get() = when (cameraMegapixel) {
            CameraMegapixelOption.AUTO_MAX -> 0f
            CameraMegapixelOption.CUSTOM -> customCameraMp.coerceIn(2f, 64f)
            else -> cameraMegapixel.megapixels
        }

    val savedProfiles: List<SavedSettingsProfile>
        get() = SavedSettingsProfile.listFromJson(savedProfilesJson)

    fun estimateExportPixelSize(ratio: Float = effectiveAspectRatio): Pair<Int, Int> {
        val r = ratio.coerceIn(0.42f, 2.35f)
        val maxD = effectiveMaxExportDim
        return if (r >= 1f) {
            maxD to (maxD / r).roundToInt().coerceAtLeast(1)
        } else {
            (maxD * r).roundToInt().coerceAtLeast(1) to maxD
        }
    }

    fun estimateCameraMpSize(ratio: Float = effectiveAspectRatio): Pair<Int, Int> {
        val mp = effectiveTargetMp
        if (mp <= 0f) return 4032 to (4032 / ratio.coerceIn(0.42f, 2.35f)).roundToInt()
        val area = mp * 1_000_000f
        val r = ratio.coerceIn(0.42f, 2.35f)
        val w = sqrt(area * r).roundToInt().coerceAtLeast(320)
        val h = (w / r).roundToInt().coerceAtLeast(320)
        return w to h
    }
}

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_FONT_STYLE = stringPreferencesKey("app_font_style")
        val CAMERA_BODY_STYLE = stringPreferencesKey("camera_body_style")
        val SILENT_SHUTTER = booleanPreferencesKey("silent_shutter")
        val SOUND_STYLE = stringPreferencesKey("sound_style")
        val PRINT_SOUND = booleanPreferencesKey("print_sound")
        val PRINT_SOUND_STYLE = stringPreferencesKey("print_sound_style")
        val PRINTER_EFFECT_STYLE = stringPreferencesKey("printer_effect_style")
        val GRID_MODE = stringPreferencesKey("grid_mode")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val CUSTOM_ASPECT_W = intPreferencesKey("custom_aspect_w")
        val CUSTOM_ASPECT_H = intPreferencesKey("custom_aspect_h")
        val CAMERA_MP = stringPreferencesKey("camera_mp")
        val CUSTOM_CAMERA_MP = floatPreferencesKey("custom_camera_mp")
        val TIMER_SEC = intPreferencesKey("timer_sec")
        val FLASH_MODE = stringPreferencesKey("flash_mode")
        val FOCUS_MODE = stringPreferencesKey("focus_mode")
        val FRAME_STYLE = stringPreferencesKey("frame_style")
        val CAMERA_SHARPNESS = floatPreferencesKey("camera_sharpness")
        val CAMERA_GRAIN = floatPreferencesKey("camera_grain")
        val CAMERA_GRAIN_STYLE = stringPreferencesKey("camera_grain_style")
        val CAMERA_GRAIN_SIZE = floatPreferencesKey("camera_grain_size")
        val EXPORT_QUALITY = stringPreferencesKey("export_quality")
        val EXPORT_FORMAT = stringPreferencesKey("export_format")
        val EXPORT_RES = stringPreferencesKey("export_res")
        val CUSTOM_RES = intPreferencesKey("custom_res")
        val BACKUP_ORIGINAL = booleanPreferencesKey("backup_original")
        val AUTO_SAVE_GALLERY = booleanPreferencesKey("auto_save_gallery")
        val DATE_STAMP = booleanPreferencesKey("date_stamp")
        val LOCATION_TAG = booleanPreferencesKey("location_tag")
        val WATERMARK_ENABLED = booleanPreferencesKey("watermark_enabled")
        val WATERMARK_TEXT = stringPreferencesKey("watermark_text")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SHOW_ZOOM_OVERLAY = booleanPreferencesKey("show_zoom_overlay")
        val NAV_BAR_HIDDEN = booleanPreferencesKey("nav_bar_hidden")
        val AUTO_CLEANUP_ENABLED = booleanPreferencesKey("auto_cleanup_enabled")
        val AUTO_CLEANUP_TRIGGER_MS = longPreferencesKey("auto_cleanup_trigger_ms")
        val AUTO_CLEANUP_SCOPE = stringPreferencesKey("auto_cleanup_scope")
        val AUTO_CLEANUP_KEEP_FAVORITES = booleanPreferencesKey("auto_cleanup_keep_favorites")
        val LAST_AUTO_CLEANUP_MS = longPreferencesKey("last_auto_cleanup_ms")
        val LAST_AUTO_CLEANUP_COUNT = intPreferencesKey("last_auto_cleanup_count")
        val SHOOT_ORIENTATION = stringPreferencesKey("shoot_orientation")
        val UNLOCK_60FPS = booleanPreferencesKey("unlock_60fps")
        val VIDEO_STAB_MODE = stringPreferencesKey("video_stab_mode")
        val SAVED_PROFILES = stringPreferencesKey("saved_profiles_json")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { p ->
        UserPreferences(
            themeId = runCatching {
                MemoriesssThemeId.valueOf(p[Keys.THEME_ID] ?: MemoriesssThemeId.SKYLIGHT.name)
            }.getOrDefault(MemoriesssThemeId.SKYLIGHT),
            themeMode = runCatching {
                ThemeMode.valueOf(p[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name)
            }.getOrDefault(ThemeMode.LIGHT),
            appFontStyle = runCatching {
                AppFontStyle.valueOf(p[Keys.APP_FONT_STYLE] ?: AppFontStyle.THEME_DEFAULT.name)
            }.getOrDefault(AppFontStyle.THEME_DEFAULT),
            cameraBodyStyle = CameraBodyStyle.fromId(p[Keys.CAMERA_BODY_STYLE]),
            silentShutter = p[Keys.SILENT_SHUTTER] ?: false,
            cameraSoundStyle = runCatching {
                CameraSoundStyle.valueOf(p[Keys.SOUND_STYLE] ?: CameraSoundStyle.INSTANT_SNAP.name)
            }.getOrDefault(CameraSoundStyle.INSTANT_SNAP),
            printSoundEnabled = p[Keys.PRINT_SOUND] ?: true,
            printSoundStyle = runCatching {
                PrintSoundStyle.valueOf(p[Keys.PRINT_SOUND_STYLE] ?: PrintSoundStyle.MOTOR_WHIR.name)
            }.getOrDefault(PrintSoundStyle.MOTOR_WHIR),
            printerEffectStyle = PrinterEffectStyle.fromId(p[Keys.PRINTER_EFFECT_STYLE]),
            gridMode = runCatching {
                GridMode.valueOf(p[Keys.GRID_MODE] ?: GridMode.THIRDS.name)
            }.getOrDefault(GridMode.THIRDS),
            defaultAspectRatio = AspectRatioOption.fromLabel(p[Keys.ASPECT_RATIO] ?: "3:4"),
            customAspectW = (p[Keys.CUSTOM_ASPECT_W] ?: 4).coerceIn(1, 32),
            customAspectH = (p[Keys.CUSTOM_ASPECT_H] ?: 5).coerceIn(1, 32),
            cameraMegapixel = CameraMegapixelOption.fromName(p[Keys.CAMERA_MP]),
            customCameraMp = (p[Keys.CUSTOM_CAMERA_MP] ?: 12f).coerceIn(2f, 64f),
            defaultTimer = TimerOption.entries.find { it.seconds == (p[Keys.TIMER_SEC] ?: 0) } ?: TimerOption.OFF,
            defaultFlash = runCatching {
                FlashModeOption.valueOf(p[Keys.FLASH_MODE] ?: FlashModeOption.AUTO.name)
            }.getOrDefault(FlashModeOption.AUTO),
            defaultFocusMode = runCatching {
                FocusModeOption.valueOf(p[Keys.FOCUS_MODE] ?: FocusModeOption.AUTO.name)
            }.getOrDefault(FocusModeOption.AUTO),
            defaultFrameStyle = FrameStyle.fromId(p[Keys.FRAME_STYLE] ?: FrameStyle.CLASSIC_POLAROID.id),
            cameraSharpness = (p[Keys.CAMERA_SHARPNESS] ?: 0f).coerceIn(0f, 1f),
            cameraGrain = (p[Keys.CAMERA_GRAIN] ?: 0f).coerceIn(0f, 1f),
            cameraGrainStyle = GrainTextureStyle.fromId(p[Keys.CAMERA_GRAIN_STYLE]),
            cameraGrainSize = (p[Keys.CAMERA_GRAIN_SIZE] ?: 1f).coerceIn(0.5f, 2.2f),
            exportQuality = runCatching {
                ExportQuality.valueOf(p[Keys.EXPORT_QUALITY] ?: ExportQuality.HIGH.name)
            }.getOrDefault(ExportQuality.HIGH),
            exportFormat = runCatching {
                ExportFormat.valueOf(p[Keys.EXPORT_FORMAT] ?: ExportFormat.JPEG.name)
            }.getOrDefault(ExportFormat.JPEG),
            exportResolution = runCatching {
                ExportResolutionPreset.valueOf(p[Keys.EXPORT_RES] ?: ExportResolutionPreset.QHD_2K.name)
            }.getOrDefault(ExportResolutionPreset.QHD_2K),
            customExportMaxDim = (p[Keys.CUSTOM_RES] ?: 2400).coerceIn(720, 6144),
            backupOriginal = p[Keys.BACKUP_ORIGINAL] ?: true,
            autoSaveToGallery = p[Keys.AUTO_SAVE_GALLERY] ?: true,
            defaultDateStamp = p[Keys.DATE_STAMP] ?: true,
            enableLocationTag = p[Keys.LOCATION_TAG] ?: false,
            watermarkEnabled = p[Keys.WATERMARK_ENABLED] ?: false,
            watermarkText = p[Keys.WATERMARK_TEXT] ?: "MEMORIESSS",
            hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: true,
            notificationsEnabled = p[Keys.NOTIFICATIONS_ENABLED] ?: true,
            showZoomOverlay = p[Keys.SHOW_ZOOM_OVERLAY] ?: true,
            navBarHidden = p[Keys.NAV_BAR_HIDDEN] ?: false,
            autoCleanupEnabled = p[Keys.AUTO_CLEANUP_ENABLED] ?: false,
            autoCleanupTriggerAtMs = p[Keys.AUTO_CLEANUP_TRIGGER_MS] ?: 0L,
            autoCleanupScope = AutoCleanupScope.fromId(p[Keys.AUTO_CLEANUP_SCOPE]),
            autoCleanupKeepFavorites = p[Keys.AUTO_CLEANUP_KEEP_FAVORITES] ?: true,
            lastAutoCleanupAtMs = p[Keys.LAST_AUTO_CLEANUP_MS] ?: 0L,
            lastAutoCleanupCount = p[Keys.LAST_AUTO_CLEANUP_COUNT] ?: 0,
            shootOrientation = ShootOrientation.fromId(p[Keys.SHOOT_ORIENTATION]),
            unlock60fps = p[Keys.UNLOCK_60FPS] ?: true,
            videoStabilizationMode = VideoStabilizationMode.fromId(p[Keys.VIDEO_STAB_MODE]),
            savedProfilesJson = p[Keys.SAVED_PROFILES] ?: SavedSettingsProfile.defaultStarterJson()
        )
    }

    suspend fun setTheme(id: MemoriesssThemeId) { context.dataStore.edit { it[Keys.THEME_ID] = id.name } }
    suspend fun setThemeMode(mode: ThemeMode) { context.dataStore.edit { it[Keys.THEME_MODE] = mode.name } }
    suspend fun setAppFontStyle(style: AppFontStyle) { context.dataStore.edit { it[Keys.APP_FONT_STYLE] = style.name } }
    suspend fun setCameraBodyStyle(style: CameraBodyStyle) { context.dataStore.edit { it[Keys.CAMERA_BODY_STYLE] = style.id } }
    suspend fun setSilentShutter(enabled: Boolean) { context.dataStore.edit { it[Keys.SILENT_SHUTTER] = enabled } }
    suspend fun setCameraSoundStyle(style: CameraSoundStyle) { context.dataStore.edit { it[Keys.SOUND_STYLE] = style.name } }
    suspend fun setPrintSoundEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.PRINT_SOUND] = enabled } }
    suspend fun setPrintSoundStyle(style: PrintSoundStyle) { context.dataStore.edit { it[Keys.PRINT_SOUND_STYLE] = style.name } }
    suspend fun setPrinterEffectStyle(style: PrinterEffectStyle) { context.dataStore.edit { it[Keys.PRINTER_EFFECT_STYLE] = style.id } }
    suspend fun setGridMode(mode: GridMode) { context.dataStore.edit { it[Keys.GRID_MODE] = mode.name } }
    suspend fun setDefaultAspectRatio(option: AspectRatioOption) { context.dataStore.edit { it[Keys.ASPECT_RATIO] = option.label } }
    suspend fun setCustomAspectDimensions(w: Int, h: Int) {
        context.dataStore.edit {
            it[Keys.ASPECT_RATIO] = AspectRatioOption.CUSTOM.label
            it[Keys.CUSTOM_ASPECT_W] = w.coerceIn(1, 32)
            it[Keys.CUSTOM_ASPECT_H] = h.coerceIn(1, 32)
        }
    }
    suspend fun setCameraMegapixel(opt: CameraMegapixelOption) { context.dataStore.edit { it[Keys.CAMERA_MP] = opt.name } }
    suspend fun setCustomCameraMp(mp: Float) {
        context.dataStore.edit {
            it[Keys.CAMERA_MP] = CameraMegapixelOption.CUSTOM.name
            it[Keys.CUSTOM_CAMERA_MP] = mp.coerceIn(2f, 64f)
        }
    }
    suspend fun setDefaultTimer(timer: TimerOption) { context.dataStore.edit { it[Keys.TIMER_SEC] = timer.seconds } }
    suspend fun setDefaultFlash(flash: FlashModeOption) { context.dataStore.edit { it[Keys.FLASH_MODE] = flash.name } }
    suspend fun setDefaultFocusMode(focus: FocusModeOption) { context.dataStore.edit { it[Keys.FOCUS_MODE] = focus.name } }
    suspend fun setDefaultFrameStyle(frame: FrameStyle) { context.dataStore.edit { it[Keys.FRAME_STYLE] = frame.id } }
    suspend fun setCameraSharpness(value: Float) { context.dataStore.edit { it[Keys.CAMERA_SHARPNESS] = value.coerceIn(0f, 1f) } }
    suspend fun setCameraGrain(value: Float) { context.dataStore.edit { it[Keys.CAMERA_GRAIN] = value.coerceIn(0f, 1f) } }
    suspend fun setCameraGrainStyle(style: GrainTextureStyle) { context.dataStore.edit { it[Keys.CAMERA_GRAIN_STYLE] = style.id } }
    suspend fun setCameraGrainSize(size: Float) { context.dataStore.edit { it[Keys.CAMERA_GRAIN_SIZE] = size.coerceIn(0.5f, 2.2f) } }
    suspend fun setExportQuality(quality: ExportQuality) { context.dataStore.edit { it[Keys.EXPORT_QUALITY] = quality.name } }
    suspend fun setExportFormat(format: ExportFormat) { context.dataStore.edit { it[Keys.EXPORT_FORMAT] = format.name } }
    suspend fun setExportResolution(preset: ExportResolutionPreset) { context.dataStore.edit { it[Keys.EXPORT_RES] = preset.name } }
    suspend fun setCustomExportMaxDim(dim: Int) { context.dataStore.edit { it[Keys.CUSTOM_RES] = dim.coerceIn(720, 6144) } }
    suspend fun setBackupOriginal(enabled: Boolean) { context.dataStore.edit { it[Keys.BACKUP_ORIGINAL] = enabled } }
    suspend fun setAutoSaveToGallery(enabled: Boolean) { context.dataStore.edit { it[Keys.AUTO_SAVE_GALLERY] = enabled } }
    suspend fun setDateStamp(enabled: Boolean) { context.dataStore.edit { it[Keys.DATE_STAMP] = enabled } }
    suspend fun setLocationTag(enabled: Boolean) { context.dataStore.edit { it[Keys.LOCATION_TAG] = enabled } }
    suspend fun setWatermark(enabled: Boolean, text: String) {
        context.dataStore.edit {
            it[Keys.WATERMARK_ENABLED] = enabled
            it[Keys.WATERMARK_TEXT] = text.ifBlank { "MEMORIESSS" }.take(28)
        }
    }
    suspend fun setHapticsEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled } }
    suspend fun setNotificationsEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled } }
    suspend fun setShowZoomOverlay(enabled: Boolean) { context.dataStore.edit { it[Keys.SHOW_ZOOM_OVERLAY] = enabled } }
    suspend fun setNavBarHidden(hidden: Boolean) { context.dataStore.edit { it[Keys.NAV_BAR_HIDDEN] = hidden } }
    suspend fun setAutoCleanupSchedule(
        enabled: Boolean,
        triggerAtMs: Long,
        scope: AutoCleanupScope,
        keepFavorites: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.AUTO_CLEANUP_ENABLED] = enabled
            it[Keys.AUTO_CLEANUP_TRIGGER_MS] = triggerAtMs
            it[Keys.AUTO_CLEANUP_SCOPE] = scope.id
            it[Keys.AUTO_CLEANUP_KEEP_FAVORITES] = keepFavorites
        }
    }
    suspend fun recordAutoCleanupExecuted(deletedCount: Int, completedAtMs: Long = System.currentTimeMillis()) {
        context.dataStore.edit {
            it[Keys.AUTO_CLEANUP_ENABLED] = false
            it[Keys.AUTO_CLEANUP_TRIGGER_MS] = 0L
            it[Keys.LAST_AUTO_CLEANUP_MS] = completedAtMs
            it[Keys.LAST_AUTO_CLEANUP_COUNT] = deletedCount
        }
    }
    suspend fun setShootOrientation(orientation: ShootOrientation) { context.dataStore.edit { it[Keys.SHOOT_ORIENTATION] = orientation.id } }
    suspend fun setUnlock60Fps(enabled: Boolean) { context.dataStore.edit { it[Keys.UNLOCK_60FPS] = enabled } }
    suspend fun setVideoStabilizationMode(mode: VideoStabilizationMode) { context.dataStore.edit { it[Keys.VIDEO_STAB_MODE] = mode.id } }
    suspend fun setSavedProfilesJson(json: String) { context.dataStore.edit { it[Keys.SAVED_PROFILES] = json } }

    suspend fun applyProfile(profile: SavedSettingsProfile) {
        context.dataStore.edit { p ->
            p[Keys.ASPECT_RATIO] = profile.aspectRatioLabel
            p[Keys.CUSTOM_ASPECT_W] = profile.customAspectW.coerceIn(1, 32)
            p[Keys.CUSTOM_ASPECT_H] = profile.customAspectH.coerceIn(1, 32)
            p[Keys.CAMERA_MP] = profile.megapixelName
            p[Keys.CUSTOM_CAMERA_MP] = profile.customCameraMp.coerceIn(2f, 64f)
            p[Keys.EXPORT_FORMAT] = profile.exportFormatName
            p[Keys.EXPORT_QUALITY] = profile.exportQualityName
            p[Keys.EXPORT_RES] = profile.exportResolutionName
            p[Keys.CUSTOM_RES] = profile.customExportMaxDim.coerceIn(720, 6144)
            p[Keys.CAMERA_SHARPNESS] = profile.sharpness.coerceIn(0f, 1f)
            p[Keys.CAMERA_GRAIN] = profile.grain.coerceIn(0f, 1f)
            p[Keys.CAMERA_GRAIN_STYLE] = profile.grainStyleId
            p[Keys.CAMERA_GRAIN_SIZE] = profile.grainSize.coerceIn(0.5f, 2.2f)
            p[Keys.FRAME_STYLE] = profile.frameStyleId
            p[Keys.TIMER_SEC] = profile.timerSeconds
            p[Keys.GRID_MODE] = profile.gridName
            p[Keys.FLASH_MODE] = profile.flashName
            p[Keys.FOCUS_MODE] = profile.focusName
        }
    }
}
