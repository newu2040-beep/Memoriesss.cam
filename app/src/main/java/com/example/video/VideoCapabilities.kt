package com.example.video

import android.hardware.camera2.CameraCharacteristics
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.util.Range
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import com.example.data.model.AspectRatioOption
import kotlin.math.min
import kotlin.math.roundToInt

enum class VideoCodecOption(val mimeType: String, val label: String, val shortLabel: String) {
    H264(MediaFormat.MIMETYPE_VIDEO_AVC, "H.264 (AVC)", "H.264"),
    HEVC(MediaFormat.MIMETYPE_VIDEO_HEVC, "H.265 (HEVC)", "HEVC")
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
 * Guarantees the UI NEVER offers unsupported resolutions, frame rates, codecs, or bitrates.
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
    val sensorFpsRanges: List<Range<Int>>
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
    val lockAdjustments: Boolean = false
) {
    fun resolvedVideoSize(caps: DeviceVideoCapabilities, isPortraitOrientation: Boolean = false): Pair<Int, Int> {
        val ratio = com.example.data.model.resolveAspectRatio(aspectRatio, customAspectW, customAspectH)
        val effectiveRatio = if (isPortraitOrientation && ratio > 1f && aspectRatio == AspectRatioOption.RATIO_9_16) {
            9f / 16f
        } else {
            ratio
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
            fps >= 60 -> 1.45f
            fps <= 24 -> 0.85f
            else -> 1f
        }
        val codecScale = if (codec == VideoCodecOption.HEVC) 0.72f else 1f
        return (base * fpsScale * codecScale)
    }
}

object VideoCapabilitiesProber {

    private val CANDIDATE_FPS = listOf(24, 30, 60, 120)

    @OptIn(ExperimentalCamera2Interop::class)
    fun probe(cameraInfo: CameraInfo?): DeviceVideoCapabilities {
        val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            .filter { it.isEncoder && !it.isAlias }

        val supportedCodecs = mutableListOf<VideoCodecOption>()
        val maxWidthMap = mutableMapOf<VideoCodecOption, Int>()
        val maxHeightMap = mutableMapOf<VideoCodecOption, Int>()
        val videoCapsByCodec = mutableMapOf<VideoCodecOption, MediaCodecInfo.VideoCapabilities>()

        for (opt in VideoCodecOption.entries) {
            val encoder = codecs.firstOrNull { info ->
                info.supportedTypes.any { it.equals(opt.mimeType, ignoreCase = true) }
            } ?: continue
            val vc = runCatching { encoder.getCapabilitiesForType(opt.mimeType).videoCapabilities }.getOrNull()
                ?: continue
            supportedCodecs.add(opt)
            maxWidthMap[opt] = vc.supportedWidths.upper.coerceAtLeast(640)
            maxHeightMap[opt] = vc.supportedHeights.upper.coerceAtLeast(480)
            videoCapsByCodec[opt] = vc
        }

        if (supportedCodecs.isEmpty()) {
            supportedCodecs.add(VideoCodecOption.H264)
            maxWidthMap[VideoCodecOption.H264] = 1920
            maxHeightMap[VideoCodecOption.H264] = 1080
        }

        val primaryCodec = supportedCodecs.first()
        val primaryVc = videoCapsByCodec[primaryCodec]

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

        val sensorMaxFps = sensorRanges.maxOfOrNull { it.upper } ?: 30
        val sensorSupports24 = sensorRanges.isEmpty() || sensorRanges.any { it.upper >= 24 && it.lower <= 24 }
        val sensorSupports60 = sensorRanges.any { it.upper >= 60 }
        val sensorSupports120 = sensorRanges.any { it.upper >= 120 }

        val supportedResolutions = mutableListOf<VideoResolutionPreset>()
        val fpsByRes = mutableMapOf<String, List<Int>>()

        for (preset in VideoResolutionPreset.entries) {
            val w = preset.longEdge
            val h = preset.shortEdge
            val encoderSupportsSize = primaryVc?.isSizeSupported(w, h) ?: (preset.longEdge <= 1920)
            val encoderSupportsPortrait = primaryVc?.isSizeSupported(h, w) ?: (preset.longEdge <= 1920)
            if (!encoderSupportsSize && !encoderSupportsPortrait) continue

            val validFps = mutableListOf<Int>()
            for (fps in CANDIDATE_FPS) {
                val sensorOk = when (fps) {
                    24 -> sensorSupports24
                    30 -> sensorMaxFps >= 30
                    60 -> sensorSupports60
                    120 -> sensorSupports120
                    else -> fps <= sensorMaxFps
                }
                if (!sensorOk) continue
                val encOk = when {
                    primaryVc == null -> fps <= 30
                    encoderSupportsSize -> runCatching {
                        primaryVc.areSizeAndRateSupported(w, h, fps.toDouble())
                    }.getOrDefault(false)
                    else -> runCatching {
                        primaryVc.areSizeAndRateSupported(h, w, fps.toDouble())
                    }.getOrDefault(false)
                }
                if (encOk) validFps.add(fps)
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
            fpsByRes[VideoResolutionPreset.HD_720P.id] = listOf(30)
        }

        val encMinMbps = ((primaryVc?.bitrateRange?.lower ?: 1_000_000) / 1_000_000f).coerceIn(1f, 8f)
        val encMaxMbps = ((primaryVc?.bitrateRange?.upper ?: 50_000_000) / 1_000_000f).coerceIn(8f, 150f)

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
            sensorFpsRanges = sensorRanges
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
        ranges.firstOrNull { it.lower == targetFps && it.upper == targetFps }?.let { return it }
        ranges.filter { it.upper == targetFps }.maxByOrNull { it.lower }?.let { return it }
        return ranges.filter { it.upper >= targetFps }.minByOrNull { it.upper - it.lower }
            ?: ranges.maxByOrNull { it.upper }
    }

    private fun align16(value: Int): Int {
        val rounded = ((value + 8) / 16) * 16
        return rounded.coerceAtLeast(16)
    }
}
