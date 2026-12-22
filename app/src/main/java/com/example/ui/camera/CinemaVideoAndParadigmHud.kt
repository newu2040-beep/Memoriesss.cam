package com.example.ui.camera

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AspectRatioOption
import com.example.data.model.ShootOrientation
import com.example.data.model.VideoStabilizationMode
import com.example.ui.components.ExpressiveMorphChip
import com.example.ui.components.ExpressiveScallopShape
import com.example.ui.components.neumorphicSurface
import com.example.ui.components.retroOffsetShadow
import com.example.ui.theme.CameraUiParadigm
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MemoriesssThemeSpec
import com.example.video.DeviceVideoCapabilities
import com.example.video.VideoRecordingConfig
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Hardware-probed Cinema & Video settings drawer.
 * Displays ONLY encoders, resolutions, FPS modes, bitrates, and audio rates verified supported
 * on the current Android device — never shows fake/unsupported specifications.
 */
@Composable
fun VideoSpecsDrawer(
    capabilities: DeviceVideoCapabilities?,
    config: VideoRecordingConfig,
    hasAudioPermission: Boolean,
    hapticsEnabled: Boolean,
    isPortraitOrientation: Boolean = true,
    onUpdateConfig: ((VideoRecordingConfig) -> VideoRecordingConfig) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onToggleUnlock60Fps: (Boolean) -> Unit = {},
    onSelectStabilizationMode: (VideoStabilizationMode) -> Unit = {},
    onSelectShootOrientation: (ShootOrientation) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val view = LocalView.current
    val styleSpec = MemoriesssThemeSpec

    Surface(
        shape = RoundedCornerShape(styleSpec.cardCorner.coerceIn(18.dp, 28.dp)),
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("video_specs_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Outlined.Videocam,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "CINEMA · ${config.resolution.label} · ${config.fps}fps · ${config.stabilizationMode.shortLabel} · ${config.codec.shortLabel}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    onClick = onClose,
                    shape = CircleShape,
                    color = colors.surfaceContainer,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Box(Modifier.padding(6.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Close cinema specs",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (capabilities == null) {
                    Text(
                        "Probing device hardware encoders & frame rates…",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    // Resolution (ONLY hardware-supported presets)
                    SpecLabel("Resolution (Device Supported)")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(capabilities.supportedResolutions) { res ->
                            ExpressiveMorphChip(
                                selected = config.resolution == res,
                                onClick = {
                                    val supportedFps = capabilities.supportedFpsFor(res)
                                    val safeFps = if (config.fps in supportedFps) config.fps else supportedFps.firstOrNull() ?: 30
                                    onUpdateConfig {
                                        it.copy(
                                            resolution = res,
                                            fps = safeFps,
                                            bitrateMbps = it.copy(resolution = res, fps = safeFps)
                                                .recommendedBitrateMbps()
                                                .coerceIn(capabilities.minBitrateMbps, capabilities.maxBitrateMbps)
                                        )
                                    }
                                },
                                label = res.label,
                                hapticsEnabled = hapticsEnabled
                            )
                        }
                    }

                    // Unlock 60fps Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            SpecLabel("Unlock 60fps Video")
                            Text(
                                text = if (capabilities.supportsUnlocked60Fps) "High-speed 60fps unlocked via encoder/sensor" else "Unlocks 60fps selector if hardware permits",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                fontSize = 10.5.sp
                            )
                        }
                        Switch(
                            checked = config.unlock60fps,
                            onCheckedChange = { enabled ->
                                if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onToggleUnlock60Fps(enabled)
                            },
                            modifier = Modifier.testTag("video_unlock_60fps_switch")
                        )
                    }

                    // Frame Rate (Hardware + Unlocked 60fps when enabled)
                    SpecLabel("Frame Rate (${if (config.unlock60fps) "60fps Unlocked" else "Sensor AE"})")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(capabilities.supportedFpsFor(config.resolution)) { fps ->
                            ExpressiveMorphChip(
                                selected = config.fps == fps,
                                onClick = {
                                    onUpdateConfig {
                                        it.copy(
                                            fps = fps,
                                            bitrateMbps = it.copy(fps = fps)
                                                .recommendedBitrateMbps()
                                                .coerceIn(capabilities.minBitrateMbps, capabilities.maxBitrateMbps)
                                        )
                                    }
                                },
                                label = if (fps == 60 && config.unlock60fps) "60 fps ★" else "$fps fps",
                                selectedContainerColor = if (fps >= 60) colors.tertiaryContainer else colors.primaryContainer,
                                selectedContentColor = if (fps >= 60) colors.onTertiaryContainer else colors.onPrimaryContainer,
                                hapticsEnabled = hapticsEnabled
                            )
                        }
                    }

                    // Video Stabilization Modes
                    SpecLabel("Video Stabilization Mode")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(VideoStabilizationMode.entries) { stab ->
                            ExpressiveMorphChip(
                                selected = config.stabilizationMode == stab,
                                onClick = {
                                    if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelectStabilizationMode(stab)
                                },
                                label = stab.label,
                                hapticsEnabled = hapticsEnabled,
                                modifier = Modifier.testTag("video_stab_${stab.name.lowercase()}")
                            )
                        }
                    }

                    // Video Orientation (Vertical / Horizontal / Auto)
                    SpecLabel("Shooting Orientation")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ShootOrientation.entries) { orient ->
                            ExpressiveMorphChip(
                                selected = config.shootOrientation == orient,
                                onClick = {
                                    if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelectShootOrientation(orient)
                                },
                                label = orient.label,
                                hapticsEnabled = hapticsEnabled
                            )
                        }
                    }

                    // Video Codec (H.264 / AVC-M / HEVC / AV1 / MP4V)
                    if (capabilities.supportedCodecs.isNotEmpty()) {
                        SpecLabel("Video Codec")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(capabilities.supportedCodecs) { codec ->
                                ExpressiveMorphChip(
                                    selected = config.codec == codec,
                                    onClick = { onUpdateConfig { it.copy(codec = codec) } },
                                    label = codec.label,
                                    hapticsEnabled = hapticsEnabled,
                                    modifier = Modifier.testTag("video_codec_${codec.name.lowercase()}")
                                )
                            }
                        }
                    }

                    // Custom Bitrate slider clamped to encoder's true hardware range
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpecLabel("Bitrate (${capabilities.minBitrateMbps.roundToInt()}–${capabilities.maxBitrateMbps.roundToInt()} Mbps)")
                        Text(
                            text = "${config.bitrateMbps.roundToInt()} Mbps",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = colors.primary
                        )
                    }
                    Slider(
                        value = config.bitrateMbps,
                        onValueChange = { mbps ->
                            onUpdateConfig { it.copy(bitrateMbps = mbps.roundToInt().toFloat()) }
                        },
                        valueRange = capabilities.minBitrateMbps..capabilities.maxBitrateMbps,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.primary,
                            activeTrackColor = colors.primary
                        )
                    )

                    // Cinema Aspect Ratios
                    SpecLabel("Cinema Aspect Ratio")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AspectRatioOption.cinemaPresets) { ar ->
                            ExpressiveMorphChip(
                                selected = config.aspectRatio == ar,
                                onClick = {
                                    if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onUpdateConfig { it.copy(aspectRatio = ar) }
                                },
                                label = ar.label,
                                hapticsEnabled = hapticsEnabled
                            )
                        }
                    }

                    // High-Quality Audio Recording
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpecLabel("Audio (${capabilities.resolvedSampleRate / 1000}kHz ${if (capabilities.supportsStereoAudio) "Stereo" else "Mono"})")
                        Surface(
                            onClick = {
                                if (!hasAudioPermission) {
                                    onRequestAudioPermission()
                                } else {
                                    onUpdateConfig { it.copy(recordAudio = !it.recordAudio) }
                                }
                            },
                            shape = CircleShape,
                            color = if (config.recordAudio && hasAudioPermission) colors.tertiaryContainer else colors.surfaceContainer,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    if (config.recordAudio && hasAudioPermission) Icons.Outlined.Mic else Icons.Outlined.MicOff,
                                    contentDescription = "Toggle audio recording",
                                    tint = if (config.recordAudio && hasAudioPermission) colors.onTertiaryContainer else colors.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (!hasAudioPermission) "Allow Mic" else if (config.recordAudio) "Mic ON" else "Muted",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (config.recordAudio && hasAudioPermission) colors.onTertiaryContainer else colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (config.recordAudio && hasAudioPermission) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(capabilities.supportedAudioPresets) { preset ->
                                ExpressiveMorphChip(
                                    selected = config.audioPreset == preset,
                                    onClick = { onUpdateConfig { it.copy(audioPreset = preset) } },
                                    label = preset.label,
                                    hapticsEnabled = hapticsEnabled
                                )
                            }
                        }
                    }

                    // Exact output pixel size readout
                    val (outW, outH) = config.resolvedVideoSize(capabilities, isPortraitOrientation)
                    Text(
                        text = "Output: ${outW}×${outH} px · ${config.codec.label} · ${config.fps}fps · ${config.stabilizationMode.shortLabel} · ${config.bitrateMbps.roundToInt()}Mbps",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.6.sp
    )
}

/**
 * Live recording badge with pulsing red REC tally, elapsed timecode, live stereo Audio VU meter,
 * and Pause/Resume pill.
 */
@Composable
fun LiveVideoRecordingOverlay(
    isRecording: Boolean,
    isPaused: Boolean,
    durationMs: Long,
    audioPeak: Float,
    audioEnabled: Boolean,
    actualFps: Float = 0f,
    targetFps: Int = 30,
    onTogglePause: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isRecording) return
    val colors = MaterialTheme.colorScheme
    val inf = rememberInfiniteTransition(label = "recPulse")
    val dotAlpha by inf.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "recDotAlpha"
    )
    val totalSecs = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSecs / 60L
    val secs = totalSecs % 60L
    val hh = totalSecs / 3600L
    val timeText = if (hh > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hh, mins % 60L, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = colors.inverseSurface,
            border = BorderStroke(1.dp, if (isPaused) colors.tertiary else Color(0xFFFF3B30))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .graphicsLayer { alpha = if (isPaused) 1f else dotAlpha }
                        .clip(CircleShape)
                        .background(if (isPaused) colors.tertiary else Color(0xFFFF3B30))
                )
                Text(
                    text = if (isPaused) "PAUSED $timeText" else "REC $timeText",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = colors.inverseOnSurface
                )
                if (actualFps > 0.5f && !isPaused) {
                    val fpsColor = when {
                        actualFps >= targetFps * 0.85f -> Color(0xFF34C759)
                        actualFps >= targetFps * 0.55f -> Color(0xFFFFCC00)
                        else -> Color(0xFFFF3B30)
                    }
                    Text(
                        text = String.format(Locale.US, "%.0f/%dfps", actualFps, targetFps),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = fpsColor
                    )
                }
                if (audioEnabled) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until 8) {
                            val threshold = (i + 1) / 8f
                            val lit = audioPeak >= threshold * 0.78f && !isPaused
                            val barColor = when {
                                !lit -> colors.outline
                                i >= 6 -> Color(0xFFFF3B30)
                                i >= 4 -> Color(0xFFFFCC00)
                                else -> Color(0xFF34C759)
                            }
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height((5 + i).dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }

        Surface(
            onClick = onTogglePause,
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("video_pause_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    if (isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                    contentDescription = if (isPaused) "Resume recording" else "Pause recording",
                    tint = colors.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isPaused) "Resume" else "Pause",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
        }
    }
}

/**
 * Theme-paradigm-specific viewfinder HUD overlay so Pro Master, Rangefinder Classic,
 * Neumorphic Soft, and Retro 90s Camcorder look and behave like completely different cameras!
 */
@Composable
fun ParadigmViewfinderOverlay(
    paradigm: CameraUiParadigm,
    isVideoMode: Boolean,
    isRecording: Boolean,
    proIso: Int,
    proKelvin: Int,
    exposureBias: Float,
    memoryCount: Int,
    videoConfig: VideoRecordingConfig,
    batteryPercent: Int = 100,
    batteryIsCharging: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (paradigm == CameraUiParadigm.EXPRESSIVE || paradigm == CameraUiParadigm.NEUMORPHIC_SOFT) return

    val colors = MaterialTheme.colorScheme
    when (paradigm) {
        CameraUiParadigm.PRO_SYSTEM -> {
            // Anodized optical telemetry strip positioned cleanly below the top utility row
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF14161A),
                    border = BorderStroke(1.dp, Color(0xFF2E333D)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 26.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isVideoMode) "${videoConfig.resolution.label} ${videoConfig.fps}P"
                            else "ISO ${if (proIso == 0) "AUTO" else proIso}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF2B705)
                        )
                        Text(
                            text = "${proKelvin}K · EV ${String.format(Locale.US, "%+.1f", exposureBias * 2f)}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (isVideoMode) videoConfig.codec.label else "RAW+LUT",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF14A673)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF14161A),
                    border = BorderStroke(1.dp, Color(0xFF2E333D)),
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("-2", fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = Color(0xFFD0D5DF))
                        for (i in -4..4) {
                            val active = (exposureBias * 4f).roundToInt() == i
                            Box(
                                modifier = Modifier
                                    .width(if (active) 2.5.dp else 1.dp)
                                    .height(if (i == 0 || active) 9.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            active -> Color(0xFFFF6B00)
                                            i == 0 -> Color.White
                                            else -> Color(0xFF6B7280)
                                        }
                                    )
                            )
                        }
                        Text("+2", fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = Color(0xFFD0D5DF))
                    }
                }
            }
        }

        CameraUiParadigm.CLASSIC_VINTAGE -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxSize(0.84f)
                        .border(1.dp, Color(0xFFD6CEC2), RoundedCornerShape(16.dp))
                )
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1D1712),
                    border = BorderStroke(1.dp, colors.tertiary),
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Text(
                        text = String.format(Locale.US, "EXP %03d", (memoryCount % 999) + 1),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.tertiary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        CameraUiParadigm.RETRO_PIXEL -> {
            var frameTick by remember { mutableLongStateOf(0L) }
            LaunchedEffect(isRecording) {
                while (true) {
                    delay(100L)
                    frameTick += 1L
                }
            }
            val sec = (frameTick / 10L) % 60L
            val min = (frameTick / 600L) % 60L
            val ff = (frameTick % 10L) * 3L
            val batLabel = if (batteryIsCharging) "SP · BAT ${batteryPercent}%+" else "SP · BAT ${batteryPercent}%"
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(start = 10.dp, end = 10.dp, top = 46.dp, bottom = 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF14161A),
                    border = BorderStroke(1.dp, Color(0xFF3E3A2F)),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = if (isRecording) "● REC" else "▷ STBY",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isRecording) Color(0xFFFF5A1F) else Color(0xFFF5B700),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF14161A),
                    border = BorderStroke(1.dp, Color(0xFF3E3A2F)),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = batLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF5B700),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF14161A),
                    border = BorderStroke(1.dp, Color(0xFF3E3A2F)),
                    modifier = Modifier.align(Alignment.BottomStart)
                ) {
                    Text(
                        text = String.format(Locale.US, "TC 00:%02d:%02d:%02d", min, sec, ff),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF14161A),
                    border = BorderStroke(1.dp, Color(0xFF3E3A2F)),
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Text(
                        text = "MEMORIE98",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2ED3C2),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        else -> Unit
    }
}

/**
 * Structurally distinct Shutter / Video Record button for every CameraUiParadigm.
 * Supports tap for single shot / toggle video recording, and long-press burst in photo modes.
 */
@Composable
fun ParadigmShutterButton(
    isVideoMode: Boolean,
    isRecordingVideo: Boolean,
    isCountingDown: Boolean,
    isBursting: Boolean,
    shutterScale: Float,
    haloRotation: Float,
    canBurst: Boolean,
    onTap: () -> Unit,
    onStartBurst: () -> Unit,
    onEndBurst: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val styleSpec = MemoriesssThemeSpec
    val paradigm = styleSpec.uiParadigm
    val isDark = styleSpec.themeId.isDarkSwatch || colors.background.red < 0.25f
    val recRed = Color(0xFFE52521)
    val sz = if (compact) 0.82f else 1f
    val coreColor by animateColorAsState(
        targetValue = when {
            isRecordingVideo -> recRed
            isVideoMode -> recRed
            isCountingDown -> colors.tertiary
            else -> colors.primary
        },
        label = "shutterCoreColor"
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val gestureMod = modifier
        .size(84.dp * sz)
        .scale(if (isBursting) 0.90f else shutterScale)
        .pointerInput(isVideoMode, isCountingDown, canBurst) {
            detectTapGestures(
                onTap = { onTap() },
                onPress = {
                    if (!isVideoMode && canBurst && !isCountingDown) {
                        var started = false
                        try {
                            kotlinx.coroutines.withTimeoutOrNull(360L) {
                                awaitRelease()
                            } ?: run {
                                started = true
                                onStartBurst()
                                tryAwaitRelease()
                            }
                        } finally {
                            if (started) onEndBurst()
                        }
                    } else {
                        tryAwaitRelease()
                    }
                }
            )
        }
        .testTag("camera_shutter_button")

    when (paradigm) {
        CameraUiParadigm.PRO_SYSTEM -> {
            // Anodized rounded-square pro cinema shutter
            val proShape = RoundedCornerShape(22.dp * sz)
            Box(gestureMod, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(76.dp * sz)
                        .clip(proShape)
                        .border(2.5.dp, Color(0xFFF2B705), proShape)
                        .background(colors.surfaceContainerLowest),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size((if (isRecordingVideo) 30.dp else 52.dp) * sz)
                            .clip(RoundedCornerShape(if (isRecordingVideo) 10.dp else 50.dp))
                            .background(coreColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRecordingVideo) {
                            Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(20.dp * sz))
                        } else if (isCountingDown) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cancel timer", tint = colors.onTertiary, modifier = Modifier.size(20.dp * sz))
                        }
                    }
                }
            }
        }

        CameraUiParadigm.CLASSIC_VINTAGE -> {
            // Machined brass concentric rangefinder shutter button
            Box(gestureMod, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(78.dp * sz)
                        .clip(CircleShape)
                        .background(Color(0xFF3E3119))
                        .border(2.5.dp, Color(0xFFC99A3A), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp * sz)
                            .clip(CircleShape)
                            .border(1.5.dp, Color(0xFF1D1712), CircleShape)
                            .background(Color(0xFFE6DCC8)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size((if (isRecordingVideo) 26.dp else 44.dp) * sz)
                                .clip(if (isRecordingVideo) RoundedCornerShape(6.dp) else CircleShape)
                                .background(coreColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isRecordingVideo) {
                                Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(18.dp * sz))
                            }
                        }
                    }
                }
            }
        }

        CameraUiParadigm.NEUMORPHIC_SOFT -> {
            // Soft extruded clay crater with physically depressed core
            val base = colors.surface
            Box(gestureMod, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(78.dp * sz)
                        .neumorphicSurface(pressed = pressed || isBursting, corner = 39.dp * sz, baseColor = base, isDark = isDark),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size((if (isRecordingVideo) 32.dp else 50.dp) * sz)
                            .neumorphicSurface(pressed = true, corner = (if (isRecordingVideo) 10.dp else 25.dp) * sz, baseColor = coreColor, isDark = isDark),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRecordingVideo) {
                            Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(20.dp * sz))
                        } else if (isCountingDown) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cancel timer", tint = colors.onTertiary, modifier = Modifier.size(20.dp * sz))
                        }
                    }
                }
            }
        }

        CameraUiParadigm.RETRO_PIXEL -> {
            // Rounded 90s VHS deck button with zero-blur hard drop shadow
            val shadow = if (isDark) Color.Black else colors.onBackground
            val push = if (pressed || isBursting) 3.dp else 0.dp
            val retroOuter = 20.dp * sz
            Box(gestureMod, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(74.dp * sz)
                        .offset(x = push, y = push)
                        .retroOffsetShadow(pressed = pressed || isBursting, corner = retroOuter, shadowColor = shadow, offsetDp = 4.dp)
                        .clip(RoundedCornerShape(retroOuter))
                        .background(colors.tertiary)
                        .border(2.5.dp, shadow, RoundedCornerShape(retroOuter)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size((if (isRecordingVideo) 28.dp else 46.dp) * sz)
                            .clip(RoundedCornerShape((if (isRecordingVideo) 10.dp else 23.dp) * sz))
                            .background(coreColor)
                            .border(2.dp, shadow, RoundedCornerShape((if (isRecordingVideo) 10.dp else 23.dp) * sz)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRecordingVideo) {
                            Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(18.dp * sz))
                        } else if (isVideoMode) {
                            Text("REC", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = if (compact) 9.5.sp else 11.sp, color = Color.White)
                        }
                    }
                }
            }
        }

        CameraUiParadigm.EXPRESSIVE -> {
            // Classic Memoriesss scalloped cookie shutter button
            val scallopShape = remember { ExpressiveScallopShape(lobes = 12, waveDepth = 0.08f) }
            Box(gestureMod, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(82.dp * sz)
                        .graphicsLayer { rotationZ = haloRotation }
                        .clip(scallopShape)
                        .background(
                            when {
                                isRecordingVideo -> colors.errorContainer
                                isCountingDown -> colors.tertiary
                                else -> colors.primaryContainer
                            }
                        )
                )
                Box(
                    modifier = Modifier
                        .size(66.dp * sz)
                        .clip(CircleShape)
                        .border(2.5.dp, if (isVideoMode) recRed else colors.primary, CircleShape)
                        .background(colors.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size((if (isRecordingVideo) 28.dp else 52.dp) * sz)
                            .clip(if (isRecordingVideo || isCountingDown) RoundedCornerShape(10.dp) else CircleShape)
                            .background(coreColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRecordingVideo) {
                            Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(20.dp * sz))
                        } else if (isCountingDown) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cancel timer", tint = colors.onTertiary, modifier = Modifier.size(22.dp * sz))
                        }
                    }
                }
            }
        }
    }
}
