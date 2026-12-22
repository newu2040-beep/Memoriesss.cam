package com.example.data.hardware

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import com.example.video.DeviceVideoCapabilities
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Real-time snapshot of the physical device hardware capabilities and telemetry.
 * Requires zero extra manifest permissions.
 */
data class DeviceHardwareSnapshot(
    val deviceBrandModel: String = "Android Device",
    val socLabel: String = "Unknown SoC",
    val cpuAbi: String = "arm64-v8a",
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val cpuCurrentMhz: Int = 0,
    val cpuMaxMhz: Int = 0,
    val totalRamBytes: Long = 0L,
    val availableRamBytes: Long = 0L,
    val lowRamDevice: Boolean = false,
    val batteryPercent: Int = -1,
    val batteryStatus: String = "Unknown",
    val batteryTempC: Float = 0f,
    val batteryVoltageMv: Int = 0,
    val batteryHealth: String = "Good",
    val displayResolution: String = "—",
    val displayRefreshHz: Int = 60,
    val displayDpi: Int = 420,
    val cameraSensorMp: String = "—",
    val cameraLensSummary: String = "—",
    val cameraIsoRange: String = "—",
    val cameraShutterRange: String = "—",
    val cameraMaxZoom: Float = 1f,
    val cameraHardwareLevel: String = "—",
    val hasOis: Boolean = false,
    val hasEis: Boolean = false,
    val hasPreviewStab: Boolean = false,
    val supports60Fps: Boolean = false,
    val supportedVideoCodecsSummary: String = "H.264",
    val maxVideoEncoderSummary: String = "1080p",
    val androidVersionLabel: String = "Android",
    val securityPatch: String = "—",
    val measuredAtMs: Long = System.currentTimeMillis()
) {
    val usedRamBytes: Long
        get() = (totalRamBytes - availableRamBytes).coerceAtLeast(0L)

    val ramUsedFraction: Float
        get() = if (totalRamBytes > 0L) (usedRamBytes.toFloat() / totalRamBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

object DeviceHardwareMonitor {

    fun collect(
        context: Context,
        videoCapabilities: DeviceVideoCapabilities? = null,
        isFrontCamera: Boolean = false
    ): DeviceHardwareSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { am?.getMemoryInfo(memInfo) }

        val totalRam = memInfo.totalMem.takeIf { it > 0L } ?: readMemTotalFallbackBytes()
        val availRam = memInfo.availMem.coerceAtLeast(0L)

        // CPU telemetry
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val curFreqKhz = readSysInt("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq")
        val maxFreqKhz = readSysInt("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
        val socName = buildSocLabel()
        val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "arm64-v8a" }

        // Battery telemetry
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        val pct = if (level >= 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else -1
        val statusInt = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val statusText = when (statusInt) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Idle"
            else -> "Standby"
        }
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10f
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val healthInt = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
            ?: BatteryManager.BATTERY_HEALTH_GOOD
        val healthText = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Optimal"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Warm"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            else -> "Nominal"
        }

        // Display telemetry
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        @Suppress("DEPRECATION")
        runCatching { wm?.defaultDisplay?.getRealMetrics(dm) }
        val refreshHz = runCatching {
            @Suppress("DEPRECATION")
            wm?.defaultDisplay?.refreshRate?.roundToInt()?.coerceIn(30, 240) ?: 60
        }.getOrDefault(60)
        val dispRes = if (dm.widthPixels > 0 && dm.heightPixels > 0) {
            "${dm.widthPixels} × ${dm.heightPixels} px"
        } else "1080 × 2400 px"

        // Camera2 Characteristics
        var sensorMp = "—"
        var lensSummary = "—"
        var isoRangeStr = "—"
        var shutterStr = "—"
        var maxZoom = 1f
        var hwLevel = "Full"
        var hasOis = videoCapabilities?.supportsOisHardware == true
        var hasEis = videoCapabilities?.supportsEisHardware == true

        runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            val targetFacing = if (isFrontCamera) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
            val camId = cm?.cameraIdList?.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == targetFacing
            } ?: cm?.cameraIdList?.firstOrNull()
            if (cm != null && camId != null) {
                val chars = cm.getCameraCharacteristics(camId)
                val pixelSize = chars.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
                if (pixelSize != null && pixelSize.width > 0 && pixelSize.height > 0) {
                    val mp = (pixelSize.width.toLong() * pixelSize.height.toLong()) / 1_000_000.0
                    sensorMp = String.format(Locale.US, "%.1f MP (%d×%d)", mp, pixelSize.width, pixelSize.height)
                }
                val focal = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull()
                val aperture = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)?.firstOrNull()
                val physSize = chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
                lensSummary = buildString {
                    if (focal != null) append(String.format(Locale.US, "%.2fmm", focal))
                    if (aperture != null) {
                        if (isNotEmpty()) append(" · ")
                        append(String.format(Locale.US, "f/%.1f", aperture))
                    }
                    if (physSize != null) {
                        if (isNotEmpty()) append(" · ")
                        append(String.format(Locale.US, "%.1f×%.1fmm", physSize.width, physSize.height))
                    }
                }.ifBlank { "Multi-Element Lens" }

                val isoRange = chars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
                if (isoRange != null) {
                    isoRangeStr = "ISO ${isoRange.lower}–${isoRange.upper}"
                }
                val expRange = chars.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
                if (expRange != null) {
                    shutterStr = "${formatExposureNs(expRange.lower)} – ${formatExposureNs(expRange.upper)}"
                }
                maxZoom = chars.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f
                hwLevel = when (chars.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL 3 (RAW+YUV+Pro)"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL (Pro Control)"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "EXTERNAL"
                    else -> "LEGACY"
                }
                val oisAvail = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
                if (oisAvail != null && oisAvail.contains(1)) hasOis = true
                val eisAvail = chars.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)
                if (eisAvail != null && eisAvail.contains(1)) hasEis = true
            }
        }

        val codecsSummary = videoCapabilities?.supportedCodecs
            ?.joinToString(" · ") { it.shortLabel }
            ?: "H.264 · HEVC"
        val maxRes = videoCapabilities?.supportedResolutions?.lastOrNull()?.label ?: "1080p FHD"
        val maxBitrate = videoCapabilities?.maxBitrateMbps?.roundToInt() ?: 50
        val supports60 = videoCapabilities?.supportsUnlocked60Fps == true ||
            (videoCapabilities?.fpsByResolution?.values?.any { list -> list.any { it >= 60 } } == true)

        val brandModel = listOf(Build.MANUFACTURER, Build.MODEL)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .replaceFirstChar { it.titlecase(Locale.US) }

        return DeviceHardwareSnapshot(
            deviceBrandModel = brandModel.ifBlank { "Android Flagship" },
            socLabel = socName,
            cpuAbi = primaryAbi,
            cpuCores = cores,
            cpuCurrentMhz = curFreqKhz / 1000,
            cpuMaxMhz = maxFreqKhz / 1000,
            totalRamBytes = totalRam,
            availableRamBytes = availRam,
            lowRamDevice = am?.isLowRamDevice == true,
            batteryPercent = pct,
            batteryStatus = statusText,
            batteryTempC = tempC,
            batteryVoltageMv = voltageMv,
            batteryHealth = healthText,
            displayResolution = dispRes,
            displayRefreshHz = refreshHz,
            displayDpi = dm.densityDpi,
            cameraSensorMp = sensorMp,
            cameraLensSummary = lensSummary,
            cameraIsoRange = isoRangeStr,
            cameraShutterRange = shutterStr,
            cameraMaxZoom = maxZoom,
            cameraHardwareLevel = hwLevel,
            hasOis = hasOis,
            hasEis = hasEis,
            hasPreviewStab = videoCapabilities?.supportsPreviewStabHardware == true,
            supports60Fps = supports60,
            supportedVideoCodecsSummary = codecsSummary,
            maxVideoEncoderSummary = "$maxRes · Up to $maxBitrate Mbps",
            androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Build.VERSION.SECURITY_PATCH.ifBlank { "—" }
            } else "—"
        )
    }

    private fun buildSocLabel(): String {
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Build.SOC_MANUFACTURER, Build.SOC_MODEL)
                .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                .joinToString(" ")
        } else ""
        return soc.ifBlank {
            listOf(Build.HARDWARE, Build.BOARD)
                .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                .distinct()
                .joinToString(" · ")
        }.ifBlank { "ARM64 Multi-Core SoC" }
    }

    private fun readSysInt(path: String): Int = runCatching {
        File(path).takeIf { it.exists() && it.canRead() }
            ?.readText()?.trim()?.toIntOrNull() ?: 0
    }.getOrDefault(0)

    private fun readMemTotalFallbackBytes(): Long = runCatching {
        val line = File("/proc/meminfo").useLines { lines ->
            lines.firstOrNull { it.startsWith("MemTotal:") }
        } ?: return@runCatching 0L
        val kb = line.replace(Regex("[^0-9]"), "").toLongOrNull() ?: 0L
        kb * 1024L
    }.getOrDefault(0L)

    private fun formatExposureNs(ns: Long): String {
        if (ns <= 0L) return "—"
        val sec = ns / 1_000_000_000.0
        return if (sec >= 0.45) {
            String.format(Locale.US, "%.2fs", sec)
        } else {
            val denom = (1.0 / sec).roundToInt().coerceAtLeast(1)
            "1/${denom}s"
        }
    }
}
