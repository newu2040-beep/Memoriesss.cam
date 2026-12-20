package com.example.ui.camera

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.media.MemoriesssSoundEngine
import com.example.data.model.AspectRatioOption
import com.example.data.model.CaptionFontOption
import com.example.data.model.LightLeakStyle
import com.example.data.model.SocialPlatform
import com.example.processing.BoothPaperTheme
import com.example.processing.FilmFilters
import com.example.processing.PhotoBoothLayout
import com.example.processing.PhotoBoothOptions
import com.example.ui.PhotoBoothCaptureState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.media.PrintSoundStyle
import com.example.data.model.PrinterEffectStyle
import com.example.ui.components.ExpressiveMorphButton
import com.example.ui.components.ExpressiveWavyProgress
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@Composable
fun PhotoBoothOverlay(
    state: PhotoBoothCaptureState,
    printSoundEnabled: Boolean,
    printSoundStyle: PrintSoundStyle = PrintSoundStyle.MOTOR_WHIR,
    printerEffectStyle: PrinterEffectStyle = PrinterEffectStyle.INSTANT_ROLLER,
    onSelectPrinterEffect: (PrinterEffectStyle) -> Unit = {},
    onUpdateOptions: ((PhotoBoothOptions) -> PhotoBoothOptions) -> Unit,
    onSave: (alsoExportToGallery: Boolean, socialPlatform: SocialPlatform?) -> Unit,
    onDiscard: () -> Unit
) {
    BackHandler { onDiscard() }
    val colors = MaterialTheme.colorScheme
    var alsoExportToGallery by remember { mutableStateOf(true) }
    var replaySeed by remember { mutableIntStateOf(0) }
    val ejectProgress = remember { Animatable(0.15f) }
    val developProgress = remember { Animatable(0.32f) }
    val printerAccent = Color(printerEffectStyle.accentHex)

    LaunchedEffect(state.originalPaths, replaySeed) {
        val isReplay = replaySeed > 0
        ejectProgress.snapTo(if (isReplay) 0f else 0.16f)
        developProgress.snapTo(if (isReplay) 0f else 0.32f)
        MemoriesssSoundEngine.playPrintEjectWhir(printSoundEnabled, printSoundStyle)
        ejectProgress.animateTo(1f, tween(durationMillis = if (isReplay) 1350 else 860, easing = FastOutSlowInEasing))
        developProgress.animateTo(1f, tween(durationMillis = if (isReplay) 2200 else 1050, easing = LinearOutSlowInEasing))
        MemoriesssSoundEngine.playPrintReadyChime(printSoundEnabled, printSoundStyle)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDiscard, modifier = Modifier.testTag("booth_discard_button")) {
                    Icon(Icons.Outlined.Close, contentDescription = "Discard strip")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("Photo Booth Printer", style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${state.bitmaps.size} shots · ${printerEffectStyle.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { replaySeed++ }, modifier = Modifier.testTag("booth_replay_print")) {
                    Icon(Icons.Outlined.Replay, contentDescription = "Replay print effect")
                }
            }

            ExpressiveWavyProgress(
                progress = if (state.isRendering) 0.5f else (ejectProgress.value * 0.4f + developProgress.value * 0.6f).coerceIn(0f, 1f),
                activeColor = printerAccent,
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .padding(vertical = 6.dp)
            )

            // Mechanical Printer Exit Slot (shared across all camera modes)
            Surface(
                color = Color(0xFF1D1D1F),
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth(0.92f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (ejectProgress.value < 0.98f) "MOTOR FEED" else if (developProgress.value < 0.98f) "EXPOSING" else "READY",
                            color = Color.White.copy(alpha = 0.8f),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = printerEffectStyle.label.uppercase(),
                            color = printerAccent,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(Color(0xFF060607))
                            .border(0.8.dp, printerAccent.copy(alpha = 0.4f), RoundedCornerShape(50.dp))
                    )
                }
            }

            // Live Rendered Photo Booth Strip Preview ejecting smoothly from printer chute
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 440.dp)
                    .clipToBounds()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                val bmp = state.previewStrip
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Photo booth strip preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .graphicsLayer {
                                translationY = -(1f - ejectProgress.value) * 320f
                                alpha = (0.35f + 0.65f * developProgress.value).coerceIn(0f, 1f)
                            }
                            .shadow(12.dp, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    CircularProgressIndicator(color = colors.primary, modifier = Modifier.padding(top = 60.dp))
                }
            }

            // Printer Effect Style selector (same 8 effects available in Instant/Pro/Micro/Pano/Night/Motioncore)
            BoothSectionLabel("PRINTER EFFECT")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(PrinterEffectStyle.entries) { eff ->
                    FilterChip(
                        selected = printerEffectStyle == eff,
                        onClick = {
                            onSelectPrinterEffect(eff)
                            replaySeed++
                        },
                        leadingIcon = { Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        label = { Text(eff.label) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // 1. Layout selector
            BoothSectionLabel("LAYOUT")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(PhotoBoothLayout.entries) { layout ->
                    FilterChip(
                        selected = state.options.layout == layout,
                        onClick = { onUpdateOptions { it.copy(layout = layout) } },
                        label = { Text(layout.label) }
                    )
                }
            }

            // 2. Exact Slot Aspect Ratio selector (any ratio works cleanly!)
            BoothSectionLabel("PHOTO RATIO")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(AspectRatioOption.entries) { ratio ->
                    FilterChip(
                        selected = state.options.slotAspectRatio == ratio,
                        onClick = { onUpdateOptions { it.copy(slotAspectRatio = ratio) } },
                        label = { Text(ratio.label) }
                    )
                }
            }

            // 3. Paper Theme selector
            BoothSectionLabel("STRIP THEME")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(BoothPaperTheme.entries) { theme ->
                    val selected = state.options.paperTheme == theme
                    Surface(
                        onClick = { onUpdateOptions { it.copy(paperTheme = theme) } },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) colors.primary else colors.outlineVariant
                        ),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(theme.bgHex))
                                    .border(1.dp, colors.outline, CircleShape)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                theme.label,
                                color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // 4. Filter selector (all 38 built-in stocks + active mix!)
            BoothSectionLabel("FILM FILTER · ${FilmFilters.byId(state.options.filterId).name}")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(FilmFilters.all, key = { it.id }) { spec ->
                    val selected = spec.id == state.options.filterId
                    Surface(
                        onClick = { onUpdateOptions { it.copy(filterId = spec.id) } },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (selected) colors.primary else colors.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (selected) colors.primary else colors.outlineVariant
                        ),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(spec.previewColor)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                spec.name,
                                color = if (selected) colors.onPrimary else colors.onSurface,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Filter Intensity + Spacing + Corner Roundness sliders
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    BoothSliderRow(
                        label = "Filter Mix",
                        valueText = "${(state.options.filterIntensity * 100).roundToInt()}%",
                        value = state.options.filterIntensity,
                        range = 0f..1f
                    ) { v -> onUpdateOptions { it.copy(filterIntensity = v) } }
                    BoothSliderRow(
                        label = "Spacing",
                        valueText = "${(state.options.spacingScale * 100).roundToInt()}%",
                        value = state.options.spacingScale,
                        range = 0.6f..1.45f
                    ) { v -> onUpdateOptions { it.copy(spacingScale = v) } }
                    BoothSliderRow(
                        label = "Corners",
                        valueText = "${(state.options.cornerRadiusRatio * 1000).roundToInt()}",
                        value = state.options.cornerRadiusRatio,
                        range = 0f..0.075f
                    ) { v -> onUpdateOptions { it.copy(cornerRadiusRatio = v) } }
                }
            }

            // 5. Light leak & stamps
            BoothSectionLabel("LIGHT LEAK & STAMPS")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(LightLeakStyle.entries) { leak ->
                    FilterChip(
                        selected = state.options.lightLeakStyleId == leak.id,
                        onClick = { onUpdateOptions { it.copy(lightLeakStyleId = leak.id) } },
                        leadingIcon = if (leak != LightLeakStyle.NONE) {
                            { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp)) }
                        } else null,
                        label = { Text(leak.label) }
                    )
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = state.options.showDate,
                        onClick = { onUpdateOptions { it.copy(showDate = !it.showDate) } },
                        leadingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("Date Stamp") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.options.showNumbers,
                        onClick = { onUpdateOptions { it.copy(showNumbers = !it.showNumbers) } },
                        leadingIcon = { Icon(Icons.Outlined.FormatListNumbered, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("Shot #") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.options.showDust,
                        onClick = { onUpdateOptions { it.copy(showDust = !it.showDust) } },
                        leadingIcon = { Icon(Icons.Outlined.Grain, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("Film Dust") }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // 6. Custom Title & Font
            OutlinedTextField(
                value = state.options.title,
                onValueChange = { txt -> onUpdateOptions { it.copy(title = txt.take(36)) } },
                label = { Text("Strip title / caption") },
                placeholder = { Text("memoriesss") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("booth_title_input")
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(CaptionFontOption.entries) { font ->
                    FilterChip(
                        selected = state.options.captionFontId == font.id,
                        onClick = { onUpdateOptions { it.copy(captionFontId = font.id) } },
                        label = { Text(font.label) }
                    )
                }
            }

            // Export switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Save to device Gallery", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Exports strip to Pictures/Memoriesss",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Switch(checked = alsoExportToGallery, onCheckedChange = { alsoExportToGallery = it })
            }

            Spacer(Modifier.height(8.dp))

            // Quick Social Share Row
            BoothSectionLabel("QUICK SHARE")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(SocialPlatform.entries, key = { it.name }) { platform ->
                    Surface(
                        onClick = { if (!state.isSaving) onSave(alsoExportToGallery, platform) },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = colors.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.minimumInteractiveComponentSize().height(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.primary)
                            Spacer(Modifier.width(6.dp))
                            Text(platform.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Save & Share Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExpressiveMorphButton(
                    onClick = { onSave(alsoExportToGallery, SocialPlatform.SYSTEM) },
                    enabled = !state.isSaving,
                    containerColor = colors.secondaryContainer,
                    contentColor = colors.onSecondaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share", fontWeight = FontWeight.Bold)
                }

                ExpressiveMorphButton(
                    onClick = { onSave(alsoExportToGallery, null) },
                    enabled = !state.isSaving,
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    modifier = Modifier
                        .weight(1.6f)
                        .height(54.dp)
                        .testTag("booth_save_button")
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.onPrimary
                        )
                    } else {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.isSaving) "Saving…" else "Save Strip", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun BoothSectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.5.sp,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    )
}

@Composable
private fun BoothSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(68.dp))
        Slider(value = value, onValueChange = onChange, valueRange = range, modifier = Modifier.weight(1f))
        Text(
            valueText,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(38.dp)
        )
    }
}
