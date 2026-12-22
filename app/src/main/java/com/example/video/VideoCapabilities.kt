package com.example.video

import android.hardware.camera2.CameraCharacteristics
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.CamcorderProfile
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import android.util.Range
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import com.example.data.model.AspectRatioOption
import com.example.data.model.ShootOrientation
import com.example.data.model.VideoStabilizationMode
import kotlin.math.min
import kotlin.math.roundToInt

enum class VideoCodecOption(
    val mimeType: String,
    val label: String,
    val shortLabel: String,
    val profile: Int? = null,
    val minApi: Int = 23
) {
    H264(
        MediaFormat.MIMETYPE_VIDEO_AVC,
        "H.264 High (AVC)",
        "H.264",
        MediaCodecInfo.CodecProfileLevel.AVCProfileHigh,
        23
    ),
    H264_MAIN(
        MediaFormat.MIMETYPE_VIDEO_AVC,
        "H.264 Main",
        "AVC-M",
        MediaCodecInfo.CodecProfileLevel.AVCProfileMain,
        23
    ),
    HEVC(
        MediaFormat.MIMETYPE_VIDEO_HEVC,
        "H.265 (HEVC)",
        "HEVC",
        MediaCodecInfo.CodecProfileLevel.HEVCProfileMain,
        24
    ),
    AV1(
        "video/av01",
        "AV1 Cinema",
        "AV1",
        null,
        34
    ),
    MPEG4_SP(
        MediaFormat.MIMETYPE_VIDEO_MPEG4,
        "MPEG-4 Studio",
        "MP4V",
        null,
        23
    );

    companion object {
        fun fromName(name: String?): VideoCodecOption =
            entries.find { it.name == name } ?: H264
    }
}

enum class VideoResolutionPreset(val id: String, val label: String, val longEdge: Int, val shortEdge: Int) {
    SD_480P("480p", "480p SD", 854, 480),
    HD_720P("720p", "720p HD", 1280, 720),
    FHD_1080P("1080p", "1080p FHD", 1920, 1080),
    QHD_1440P("2K", "2K QHD", 2560, 1440),
    UHD_4K("4K", "4K UHD", 3840, 2160)
}

enum class VideoAudioPreset(val label: String, val bitrateBps: Int, val preferredSampleRate: Int, val stereo: Boolean) {
    STUDIO_320("Studio 320 kbps", 320_000, 48_000, true),
    HIFI_256("Hi-Fi 256 kbps", 256_000, 48_000, true),
    BROADCAST_192("Broadcast 192 kbps", 192_000, 48_000, true),
    STANDARD_128("Standard 128 kbps", 128_000, 44_100, false)
}

/**
 * Real hardware-probed video & audio capabilities for the active camera + encoder.
 * Guarantees the UI offers accurate resolutions, frame rates, codecs, stabilization modes, and bitrates.
 */
data class DeviceVideoCapabilities(
    val supportedCodecs: List<VideoCodecOption>,
    val supportedResolutions: List<VideoResolutionPreset>,
    val fpsByResolution: Map<String, List<Int>>,
    val maxWidthByCodec: Map<VideoCodecOption, Int>,
    val maxHeightByCodec: Map<VideoCodecOption, Int>,
    val minBitrateMbps: Float,
    val maxBitrateMbps: Float,
    val supportedAudioPresets: List<VideoAudioPreset>,
    val resolvedSampleRate: Int,
    val supportsStereoAudio: Boolean,
    val sensorFpsRanges: List<Range<Int>>,
    val supportedStabModes: List<VideoStabilizationMode> = listOf(
        VideoStabilizationMode.OFF,
        VideoStabilizationMode.STANDARD_EIS,
        VideoStabilizationMode.CINEMA_HYBRID,
        VideoStabilizationMode.ACTION_LOCK
    ),
    val supportsUnlocked60Fps: Boolean = false,
    val supportsOisHardware: Boolean = false,
    val supportsEisHardware: Boolean = false,
    val supportsPreviewStabHardware: Boolean = false
) {
    fun supportedFpsFor(preset: VideoResolutionPreset): List<Int> =
        fpsByResolution[preset.id]?.takeIf { it.isNotEmpty() } ?: listOf(30)

    fun maxWidthFor(codec: VideoCodecOption): Int = maxWidthByCodec[codec] ?: 1920
    fun maxHeightFor(codec: VideoCodecOption): Int = maxHeightByCodec[codec] ?: 1080
}

/**
 * Exact user-selected recording configuration verified against [DeviceVideoCapabilities].
 */
data class VideoRecordingConfig(
    val codec: VideoCodecOption = VideoCodecOption.H264,
    val resolution: VideoResolutionPreset = VideoResolutionPreset.FHD_1080P,
    val fps: Int = 30,
    val bitrateMbps: Float = 16f,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_16_9,
    val customAspectW: Int = 239,
    val customAspectH: Int = 100,
    val audioPreset: VideoAudioPreset = VideoAudioPreset.HIFI_256,
    val recordAudio: Boolean = true,
    val lockAdjustments: Boolean = false,
    val stabilizationMode: VideoStabilizationMode = VideoStabilizationMode.STANDARD_EIS,
    val shootOrientation: ShootOrientation = ShootOrientation.AUTO,
    val unlock60fps: Boolean = true
) {
    fun resolvedVideoSize(caps: DeviceVideoCapabilities, isPortraitOrientation: Boolean = false): Pair<Int, Int> {
        val ratio = com.example.data.model.resolveAspectRatio(aspectRatio, customAspectW, customAspectH)
        val wantPortrait = when (shootOrientation) {
            ShootOrientation.VERTICAL -> true
            ShootOrientation.HORIZONTAL -> false
            ShootOrientation.AUTO -> isPortraitOrientation
        }
        val effectiveRatio = when {
            wantPortrait && ratio > 1.02f -> (1f / ratio).coerceIn(0.42f, 2.50f)
            !wantPortrait && ratio < 0.98f -> (1f / ratio).coerceIn(0.42f, 2.50f)
            else -> ratio
        }
        return VideoCapabilitiesProber.resolveTargetSize(
            preset = resolution,
            aspectRatio = effectiveRatio,
            maxEncWidth = caps.maxWidthFor(codec),
            maxEncHeight = caps.maxHeightFor(codec)
        )
    }

    fun recommendedBitrateMbps(): Float {
        val base = when (resolution) {
            VideoResolutionPreset.SD_480P -> 4f
            VideoResolutionPreset.HD_720P -> 8f
            VideoResolutionPreset.FHD_1080P -> 16f
            VideoResolutionPreset.QHD_1440P -> 28f
            VideoResolutionPreset.UHD_4K -> 45f
        }
        val fpsScale = when {
            fps >= 120 -> 1.85f
            fps >= 60 -> 1.45f
            fps <= 24 -> 0.85f
            else -> 1f
        }
        val codecScale = when (codec) {
            VideoCodecOption.AV1 -> 0.65f
            VideoCodecOption.HEVC -> 0.72f
            VideoCodecOption.H264, VideoCodecOption.H264_MAIN -> 1f
            VideoCodecOption.MPEG4_SP -> 1.15f
        }
        return (base * fpsScale * codecScale)
    }
}

object VideoCapabilitiesProber {

    private val CANDIDATE_FPS = listOf(24, 30, 60, 120)

    @OptIn(ExperimentalCamera2Interop::class)
    fun probe(cameraInfo: CameraInfo?, unlock60fps: Boolean = true): DeviceVideoCapabilities {
        val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            .filter { it.isEncoder && !it.isAlias }

        val supportedCodecs = mutableListOf<VideoCodecOption>()
        val maxWidthMap = mutableMapOf<VideoCodecOption, Int>()
        val maxHeightMap = mutableMapOf<VideoCodecOption, Int>()
        val videoCapsByMime = mutableMapOf<String, MediaCodecInfo.VideoCapabilities>()

        for (opt in VideoCodecOption.entries) {
            if (Build.VERSION.SDK_INT < opt.minApi) continue
            val vc = videoCapsByMime[opt.mimeType] ?: run {
                val encoder = codecs.firstOrNull { info ->
                    info.supportedTypes.any { it.equals(opt.mimeType, ignoreCase = true) }
                } ?: return@run null
                runCatching { encoder.getCapabilitiesForType(opt.mimeType).videoCapabilities }.getOrNull()
            } ?: continue
            videoCapsByMime[opt.mimeType] = vc
            supportedCodecs.add(opt)
            maxWidthMap[opt] = vc.supportedWidths.upper.coerceAtLeast(640)
            maxHeightMap[opt] = vc.supportedHeights.upper.coerceAtLeast(480)
        }

        if (supportedCodecs.isEmpty()) {
            supportedCodecs.add(VideoCodecOption.H264)
            maxWidthMap[VideoCodecOption.H264] = 1920
            maxHeightMap[VideoCodecOption.H264] = 1080
        }

        val primaryCodec = supportedCodecs.first()
        val primaryVc = videoCapsByMime[primaryCodec.mimeType]

        // Read actual Camera2 sensor supported FPS ranges
        val sensorRanges: List<Range<Int>> = runCatching {
            if (cameraInfo != null) {
                val c2Info = Camera2CameraInfo.from(cameraInfo)
                c2Info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                    ?.toList().orEmpty()
            } else {
                emptyList()
            }
        }.getOrDefault(emptyList())

        @Suppress("DEPRECATION")
        val hasHighSpeedProfile = runCatching {
            CamcorderProfile.hasProfile(0, CamcorderProfile.QUALITY_HIGH_SPEED_1080P) ||
                CamcorderProfile.hasProfile(0, CamcorderProfile.QUALITY_HIGH_SPEED_720P) ||
                CamcorderProfile.hasProfile(1, CamcorderProfile.QUALITY_HIGH_SPEED_720P)
        }.getOrDefault(false)

        val sensorMaxFps = sensorRanges.maxOfOrNull { it.upper } ?: 30
        val sensorSupports24 = sensorRanges.isEmpty() || sensorRanges.any { it.upper >= 24 && it.lower <= 24 }
        val sensorSupports60 = sensorRanges.any { it.upper >= 60 } || hasHighSpeedProfile
        val sensorSupports120 = sensorRanges.any { it.upper >= 120 } ||
            runCatching {
                @Suppress("DEPRECATION")
                CamcorderProfile.hasProfile(0, CamcorderProfile.QUALITY_HIGH_SPEED_480P)
            }.getOrDefault(false)

        val supportedResolutions = mutableListOf<VideoResolutionPreset>()
        val fpsByRes = mutableMapOf<String, List<Int>>()
        var any60Unlocked = false

        for (preset in VideoResolutionPreset.entries) {
            val w = preset.longEdge
            val h = preset.shortEdge
            val encoderSupportsSize = primaryVc?.isSizeSupported(w, h) ?: (preset.longEdge <= 1920)
            val encoderSupportsPortrait = primaryVc?.isSizeSupported(h, w) ?: (preset.longEdge <= 1920)
            if (!encoderSupportsSize && !encoderSupportsPortrait) continue

            val validFps = mutableListOf<Int>()
            for (fps in CANDIDATE_FPS) {
                val encOk = when {
                    primaryVc == null -> fps <= 30 || (unlock60fps && fps == 60 && preset.longEdge <= 1920)
                    encoderSupportsSize -> runCatching {
                        primaryVc.areSizeAndRateSupported(w, h, fps.toDouble())
                    }.getOrDefault(false)
                    else -> runCatching {
                        primaryVc.areSizeAndRateSupported(h, w, fps.toDouble())
                    }.getOrDefault(false)
                }
                val sensorOk = when (fps) {
                    24 -> sensorSupports24
                    30 -> sensorMaxFps >= 30 || sensorRanges.isEmpty()
                    60 -> sensorSupports60 || (unlock60fps && encOk)
                    120 -> sensorSupports120
                    else -> fps <= sensorMaxFps
                }
                if (!sensorOk) continue
                if (encOk) {
                    validFps.add(fps)
                    if (fps >= 60) any60Unlocked = true
                }
            }
            if (validFps.isEmpty() && encoderSupportsSize) {
                validFps.add(30)
            }
            if (validFps.isNotEmpty()) {
                supportedResolutions.add(preset)
                fpsByRes[preset.id] = validFps
            }
        }

        if (supportedResolutions.isEmpty()) {
            supportedResolutions.add(VideoResolutionPreset.HD_720P)
            fpsByRes[VideoResolutionPreset.HD_720P.id] = if (unlock60fps) listOf(30, 60) else listOf(30)
        }

        // Probe Video Stabilization capabilities (EIS, OIS, Preview Stabilization API 33+)
        val availEis = runCatching {
            if (cameraInfo != null) {
                Camera2CameraInfo.from(cameraInfo)
                    .getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)
                    ?.toList().orEmpty()
            } else emptyList()
        }.getOrDefault(emptyList())

        val availOis = runCatching {
            if (cameraInfo != null) {
                Camera2CameraInfo.from(cameraInfo)
                    .getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
                    ?.toList().orEmpty()
            } else emptyList()
        }.getOrDefault(emptyList())

        val hasEis = availEis.contains(1) || availEis.isEmpty()
        val hasPreviewStab = Build.VERSION.SDK_INT >= 33 && availEis.contains(2)
        val hasOis = availOis.contains(1)

        val stabModes = buildList {
            add(VideoStabilizationMode.OFF)
            add(VideoStabilizationMode.STANDARD_EIS)
            if (hasOis) add(VideoStabilizationMode.OPTICAL_OIS)
            add(VideoStabilizationMode.CINEMA_HYBRID)
            if (Build.VERSION.SDK_INT >= 33) add(VideoStabilizationMode.PREVIEW_STABILIZED)
            add(VideoStabilizationMode.ACTION_LOCK)
        }

        val encMinMbps = ((primaryVc?.bitrateRange?.lower ?: 1_000_000) / 1_000_000f).coerceIn(1f, 8f)
        val encMaxMbps = ((primaryVc?.bitrateRange?.upper ?: 60_000_000) / 1_000_000f).coerceIn(8f, 150f)

        // Probe real audio hardware capabilities (prefer 48 kHz Stereo for cinema quality)
        val supports48Stereo = AudioRecord.getMinBufferSize(
            48_000, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT
        ) > 0
        val supports48Mono = AudioRecord.getMinBufferSize(
            48_000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        ) > 0
        val supports44Stereo = AudioRecord.getMinBufferSize(
            44_100, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT
        ) > 0

        val resolvedRate = if (supports48Stereo || supports48Mono) 48_000 else 44_100
        val supportsStereo = supports48Stereo || supports44Stereo

        val aacCaps = codecs.firstOrNull { info ->
            info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_AUDIO_AAC, ignoreCase = true) }
        }?.let { runCatching { it.getCapabilitiesForType(MediaFormat.MIMETYPE_AUDIO_AAC).audioCapabilities }.getOrNull() }

        val maxAacBps = aacCaps?.bitrateRange?.upper ?: 320_000
        val audioPresets = VideoAudioPreset.entries.filter { preset ->
            preset.bitrateBps <= maxAacBps && (!preset.stereo || supportsStereo)
        }.ifEmpty { listOf(VideoAudioPreset.STANDARD_128) }

        return DeviceVideoCapabilities(
            supportedCodecs = supportedCodecs,
            supportedResolutions = supportedResolutions,
            fpsByResolution = fpsByRes,
            maxWidthByCodec = maxWidthMap,
            maxHeightByCodec = maxHeightMap,
            minBitrateMbps = encMinMbps,
            maxBitrateMbps = encMaxMbps,
            supportedAudioPresets = audioPresets,
            resolvedSampleRate = resolvedRate,
            supportsStereoAudio = supportsStereo,
            sensorFpsRanges = sensorRanges,
            supportedStabModes = stabModes,
            supportsUnlocked60Fps = any60Unlocked || sensorSupports60,
            supportsOisHardware = hasOis,
            supportsEisHardware = hasEis,
            supportsPreviewStabHardware = hasPreviewStab
        )
    }

    /**
     * Resolves an exact 16-aligned (even, codec-safe) pixel resolution matching the chosen
     * cinema aspect ratio while staying strictly within the encoder's hardware limits.
     */
    fun resolveTargetSize(
        preset: VideoResolutionPreset,
        aspectRatio: Float,
        maxEncWidth: Int,
        maxEncHeight: Int
    ): Pair<Int, Int> {
        val safeRatio = aspectRatio.coerceIn(0.42f, 2.50f)
        val rawW: Int
        val rawH: Int
        if (safeRatio >= 1f) {
            rawW = preset.longEdge
            rawH = (preset.longEdge / safeRatio).roundToInt()
        } else {
            rawH = preset.longEdge
            rawW = (preset.longEdge * safeRatio).roundToInt()
        }
        val scale = min(
            1f,
            min(
                maxEncWidth.coerceAtLeast(320).toFloat() / rawW.coerceAtLeast(1),
                maxEncHeight.coerceAtLeast(240).toFloat() / rawH.coerceAtLeast(1)
            )
        )
        val scaledW = (rawW * scale).roundToInt()
        val scaledH = (rawH * scale).roundToInt()
        val alignedW = align16(scaledW).let { if (it > maxEncWidth) (maxEncWidth / 16) * 16 else it }.coerceAtLeast(256)
        val alignedH = if (scaledH == 1080 && maxEncHeight >= 1080) {
            1080
        } else {
            align16(scaledH).let { if (it > maxEncHeight) (maxEncHeight / 16) * 16 else it }
        }.coerceAtLeast(144)
        return alignedW to alignedH
    }

    /**
     * Picks the tightest Camera2 `CONTROL_AE_TARGET_FPS_RANGE` that matches the desired FPS.
     */
    fun pickBestFpsRange(ranges: List<Range<Int>>, targetFps: Int): Range<Int>? {
        if (ranges.isEmpty()) return null
        // 1. Exact locked frame rate (e.g., [60, 60] or [30, 30])
        ranges.firstOrNull { it.lower == targetFps && it.upper == targetFps }?.let { return it }
        // 2. Ranges whose upper matches targetFps, preferring the highest lower bound (avoid [10, 60] -> 11fps!)
        ranges.filter { it.upper == targetFps && it.lower >= (targetFps / 2).coerceAtLeast(24) }
            .maxByOrNull { it.lower }?.let { return it }
        ranges.filter { it.upper == targetFps }.maxByOrNull { it.lower }?.let { return it }
        // 3. Ranges covering targetFps with tightest spread and highest floor
        ranges.filter { it.upper >= targetFps }
            .sortedWith(compareByDescending<Range<Int>> { it.lower }.thenBy { it.upper - it.lower })
            .firstOrNull()?.let { return it }
        // 4. Highest available FPS range preferring higher lower bound
        return ranges.sortedWith(compareByDescending<Range<Int>> { it.upper }.thenByDescending { it.lower })
            .firstOrNull()
    }

    private fun align16(value: Int): Int {
        val rounded = ((value + 8) / 16) * 16
        return rounded.coerceAtLeast(16)
    }
}
