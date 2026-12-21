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
    onUpdateConfig: ((VideoRecordingConfig) -> VideoRecordingConfig) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val view = LocalView.current
    val styleSpec = MemoriesssThemeSpec

    Surface(
        shape = RoundedCornerShape(styleSpec.cardCorner.coerceIn(4.dp, 22.dp)),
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
                        text = "CINEMA · ${config.resolution.label} · ${config.fps}fps · ${config.bitrateMbps.roundToInt()}Mbps",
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

                    // Frame Rate (ONLY hardware-supported FPS for selected resolution)
                    SpecLabel("Frame Rate (Sensor AE Supported)")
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
                                label = "${fps} fps",
                                hapticsEnabled = hapticsEnabled
                            )
                        }
                    }

                    // Codec (H.264 / HEVC hardware only)
                    if (capabilities.supportedCodecs.size > 1) {
                        SpecLabel("Video Codec")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(capabilities.supportedCodecs) { codec ->
                                ExpressiveMorphChip(
                                    selected = config.codec == codec,
                                    onClick = { onUpdateConfig { it.copy(codec = codec) } },
                                    label = codec.label,
                                    hapticsEnabled = hapticsEnabled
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
                    val (outW, outH) = config.resolvedVideoSize(capabilities)
                    Text(
                        text = "Output: ${outW}×${outH} px · ${config.codec.label} · ${config.fps}fps · ${config.bitrateMbps.roundToInt()}Mbps",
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
            color = Color.Black.copy(alpha = 0.68f),
            border = BorderStroke(1.dp, if (isPaused) colors.tertiary else Color(0xFFFF3B30).copy(alpha = 0.85f))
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
                    color = Color.White
                )
                if (audioEnabled) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until 8) {
                            val threshold = (i + 1) / 8f
                            val lit = audioPeak >= threshold * 0.78f && !isPaused
                            val barColor = when {
                                !lit -> Color.White.copy(alpha = 0.22f)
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
            color = Color.Black.copy(alpha = 0.68f),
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
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isPaused) "Resume" else "Pause",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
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
    modifier: Modifier = Modifier
) {
    if (paradigm == CameraUiParadigm.EXPRESSIVE || paradigm == CameraUiParadigm.NEUMORPHIC_SOFT) return

    val colors = MaterialTheme.colorScheme
    when (paradigm) {
        CameraUiParadigm.PRO_SYSTEM -> {
            // Anodized Fuji/Kodak/Canon/Sony top & bottom optical telemetry strips
            Box(modifier = modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isVideoMode) "${videoConfig.resolution.label} ${videoConfig.fps}P · ${videoConfig.bitrateMbps.roundToInt()}M"
                        else "ISO ${if (proIso == 0) "AUTO" else proIso}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF2B705) // Kodak gold
                    )
                    Text(
                        text = "${proKelvin}K  EV ${String.format(Locale.US, "%+.1f", exposureBias * 2f)}",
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
                        color = Color(0xFF14A673) // Fuji emerald
                    )
                }
                // Bottom EV exposure scale ticks
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .background(Color.Black.copy(alpha = 0.42f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("-2", fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = Color.White.copy(0.75f))
                    for (i in -4..4) {
                        val active = (exposureBias * 4f).roundToInt() == i
                        Box(
                            modifier = Modifier
                                .width(if (active) 2.5.dp else 1.dp)
                                .height(if (i == 0 || active) 9.dp else 5.dp)
                                .background(
                                    when {
                                        active -> Color(0xFFFF6B00) // Sony orange needle
                                        i == 0 -> Color.White
                                        else -> Color.White.copy(0.45f)
                                    }
                                )
                        )
                    }
                    Text("+2", fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = Color.White.copy(0.75f))
                }
            }
        }

        CameraUiParadigm.CLASSIC_VINTAGE -> {
            // Rangefinder frame counter + corner optical reticles
            Box(modifier = modifier.fillMaxSize()) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFF1D1712).copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, colors.tertiary),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "EXP %03d", (memoryCount % 999) + 1),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.tertiary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                // Classic bright-line corner brackets
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxSize(0.84f)
                        .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(2.dp))
                )
            }
        }

        CameraUiParadigm.RETRO_PIXEL -> {
            // Authentic 90s VHS / CRT camcorder OSD overlay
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
            Box(modifier = modifier.fillMaxSize().padding(10.dp)) {
                Text(
                    text = if (isRecording) "● REC" else "▷ STBY",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isRecording) Color(0xFFFF5A1F) else Color(0xFFF5B700),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Text(
                    text = "SP  BAT ▮▮▮",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF5B700),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Text(
                    text = String.format(Locale.US, "TC 00:%02d:%02d:%02d", min, sec, ff),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Text(
                    text = "MEMORIE98",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2ED3C2),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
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
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val styleSpec = MemoriesssThemeSpec
    val paradigm = styleSpec.uiParadigm
    val isDark = styleSpec.themeId.isDarkSwatch || colors.background.red < 0.25f
    val recRed = Color(0xFFE52521)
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
        .size(84.dp)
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
            // Anodized square-ringed pro cinema shutter
            Box(gestureMod, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(RoundedCornerShape(if (isVideoMode) 18.dp else 10.dp))
                        .border(2.5.dp, Color(0xFFF2B705), RoundedCornerShape(if (isVideoMode) 18.dp else 10.dp))
                        .background(colors.surfaceContainerLowest),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isRecordingVideo) 30.dp else 52.dp)
                            .clip(RoundedCornerShape(if (isRecordingVideo) 6.dp else 50.dp))
                            .background(coreColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRecordingVideo) {
                            Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(20.dp))
                        } else if (isCountingDown) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cancel timer", tint = colors.onTertiary, modifier = Modifier.size(20.dp))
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
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFC99A3A).copy(alpha = 0.25f))
                        .border(2.5.dp, Color(0xFFC99A3A), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, Color(0xFF1D1712), CircleShape)
                            .background(Color(0xFFE6DCC8)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isRecordingVideo) 26.dp else 44.dp)
                                .clip(if (isRecordingVideo) RoundedCornerShape(6.dp) else CircleShape)
                                .background(coreColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isRecordingVideo) {
                                Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(18.dp))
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
                        .size(78.dp)
                        .neumorphicSurface(pressed = pressed || isBursting, corner = 39.dp, baseColor = base, isDark = isDark),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isRecordingVideo) 32.dp else 50.dp)
                            .neumorphicSurface(pressed = true, corner = if (isRecordingVideo) 10.dp else 25.dp, baseColor = coreColor, isDark = isDark),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRecordingVideo) {
                            Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(20.dp))
                        } else if (isCountingDown) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cancel timer", tint = colors.onTertiary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        CameraUiParadigm.RETRO_PIXEL -> {
            // Chunky 90s VHS deck button with zero-blur hard drop shadow
            val shadow = if (isDark) Color.Black else colors.onBackground
            val push = if (pressed || isBursting) 3.dp else 0.dp
            Box(gestureMod, contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .offset(x = push, y = push)
                        .retroOffsetShadow(pressed = pressed || isBursting, corner = 6.dp, shadowColor = shadow, offsetDp = 4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.tertiary)
                        .border(2.5.dp, shadow, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isRecordingVideo) 28.dp else 46.dp)
                            .clip(RoundedCornerShape(if (isRecordingVideo) 4.dp else 23.dp))
                            .background(coreColor)
                            .border(2.dp, shadow, RoundedCornerShape(if (isRecordingVideo) 4.dp else 23.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRecordingVideo) {
                            Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(18.dp))
                        } else if (isVideoMode) {
                            Text("REC", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White)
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
                        .size(82.dp)
                        .graphicsLayer { rotationZ = haloRotation }
                        .clip(scallopShape)
                        .background(
                            when {
                                isRecordingVideo -> recRed.copy(alpha = 0.28f)
                                isCountingDown -> colors.tertiary
                                else -> colors.primaryContainer
                            }
                        )
                )
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, if (isVideoMode) recRed else colors.primary, CircleShape)
                        .background(colors.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isRecordingVideo) 28.dp else 52.dp)
                            .clip(if (isRecordingVideo || isCountingDown) RoundedCornerShape(10.dp) else CircleShape)
                            .background(coreColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRecordingVideo) {
                            Icon(Icons.Outlined.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(20.dp))
                        } else if (isCountingDown) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cancel timer", tint = colors.onTertiary, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    }
}
