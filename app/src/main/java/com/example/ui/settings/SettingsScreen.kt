package com.example.ui.settings

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoDelete
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.media.CameraSoundStyle
import com.example.data.media.MemoriesssSoundEngine
import com.example.data.media.PrintSoundStyle
import com.example.data.media.formatStorageSize
import com.example.data.model.AspectRatioOption
import com.example.data.model.AutoCleanupScope
import com.example.data.model.CameraMegapixelOption
import com.example.data.model.ExportFormat
import com.example.data.model.ExportQuality
import com.example.data.model.ExportResolutionPreset
import com.example.data.model.FocusModeOption
import com.example.data.model.FrameStyle
import com.example.data.model.GrainTextureStyle
import com.example.data.model.GridMode
import com.example.data.model.ShootOrientation
import com.example.data.model.TimerOption
import com.example.data.model.VideoStabilizationMode
import com.example.data.model.aspectRatioDisplayLabel
import com.example.ui.MemoriesssViewModel
import com.example.ui.components.ExpressiveBurstShape
import com.example.ui.components.ExpressiveCloverShape
import com.example.ui.components.ExpressiveGroupedCard
import com.example.ui.components.ExpressiveMorphButton
import com.example.ui.components.ExpressiveMorphChip
import com.example.ui.components.ExpressivePolygonShape
import com.example.ui.components.ExpressiveScallopShape
import com.example.ui.components.ExpressiveSectionHeader
import com.example.ui.components.ExpressiveSquircleShape
import com.example.ui.components.ExpressiveWavyProgress
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MemoriesssMotion
import com.example.ui.theme.MemoriesssThemeId
import com.example.ui.theme.MemoriesssThemeSpec
import com.example.ui.theme.ThemeMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

private val LightBurstShape = ExpressiveBurstShape(points = 10, waveDepth = 0.13f)
private val DarkCloverShape = ExpressiveCloverShape(lobes = 4, waveDepth = 0.14f)
private val SystemPolygonShape = ExpressivePolygonShape(sides = 6, roundness = 0.12f)
private val SelectedBadgeShape = ExpressiveScallopShape(lobes = 8, waveDepth = 0.10f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MemoriesssViewModel,
    bottomBarPadding: PaddingValues
) {
    val styleSpec = MemoriesssThemeSpec
    val colors = MaterialTheme.colorScheme
    val view = LocalView.current
    val uriHandler = LocalUriHandler.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val storageSnapshot by viewModel.storageSnapshot.collectAsStateWithLifecycle()
    val hardwareSnapshot by viewModel.hardwareSnapshot.collectAsStateWithLifecycle()
    var watermarkDraft by remember(prefs.watermarkText) { mutableStateOf(prefs.watermarkText) }
    var showSaveProfileDialog by remember { mutableStateOf(false) }
    var showCleanupDatePicker by remember { mutableStateOf(false) }
    var showCleanupTimePicker by remember { mutableStateOf(false) }
    var showCleanNowConfirm by remember { mutableStateOf(false) }
    var pickedDateUtcMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var cleanupScopeDraft by remember(prefs.autoCleanupScope) { mutableStateOf(prefs.autoCleanupScope) }
    var cleanupKeepFavsDraft by remember(prefs.autoCleanupKeepFavorites) { mutableStateOf(prefs.autoCleanupKeepFavorites) }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 18.dp, end = 18.dp, top = 12.dp,
            bottom = bottomBarPadding.calculateBottomPadding() + 30.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Settings", style = MaterialTheme.typography.displayMedium)
                    Text(
                        "Appearance studio, quick setups, MP & grain",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Surface(
                    shape = ExpressivePolygonShape(sides = 6, roundness = 0.12f),
                    color = colors.primaryContainer,
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "v8.9",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = colors.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // APPEARANCE STUDIO — Redesigned M3 Expressive Light / Dark / System Mode + Color Themes
        item {
            ExpressiveSectionHeader(
                title = "APPEARANCE STUDIO",
                badgeText = prefs.themeMode.label
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ExpressiveGroupedCard(index = 0, count = 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Display Tone & Surfaces", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tactile M3 Expressive daylight, obsidian dark & adaptive OS mode",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            ThemeModePreviewCard(
                                mode = mode,
                                themeId = prefs.themeId,
                                selected = prefs.themeMode == mode,
                                hapticsEnabled = prefs.hapticsEnabled,
                                onClick = { viewModel.setThemeMode(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }

                ExpressiveGroupedCard(index = 1, count = 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Color Themes (${MemoriesssThemeId.entries.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryContainer
                        ) {
                            Text(
                                prefs.themeId.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val swatchShapes = remember {
                        listOf(
                            ExpressiveCloverShape(lobes = 4, waveDepth = 0.12f),
                            ExpressiveScallopShape(lobes = 10, waveDepth = 0.09f),
                            ExpressiveBurstShape(points = 8, waveDepth = 0.12f),
                            ExpressiveSquircleShape(power = 3.0f)
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(MemoriesssThemeId.entries.size) { index ->
                            val id = MemoriesssThemeId.entries[index]
                            val selected = prefs.themeId == id
                            val swatchShape = swatchShapes[index % swatchShapes.size]
                            val cardCorner by animateDpAsState(
                                targetValue = if (selected) 28.dp else 18.dp,
                                animationSpec = MemoriesssMotion.SnappyDpSpring,
                                label = "themeCardCorner_${id.name}"
                            )
                            Surface(
                                onClick = { viewModel.setTheme(id) },
                                shape = RoundedCornerShape(cardCorner),
                                color = id.swatchSurface,
                                tonalElevation = 0.dp,
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                border = BorderStroke(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) id.swatchPrimary else colors.outlineVariant
                                ),
                                modifier = Modifier
                                    .width(152.dp)
                                    .testTag("theme_card_${id.name.lowercase()}")
                            ) {
                                val textInk = if (id.isDarkSwatch) Color.White else Color(0xFF1A1818)
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(Modifier.size(26.dp).clip(swatchShape).background(id.swatchPrimary))
                                            Box(Modifier.size(16.dp).clip(CircleShape).background(id.swatchSecondary))
                                        }
                                        if (selected) {
                                            Surface(
                                                shape = SelectedBadgeShape,
                                                color = id.swatchPrimary,
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(13.dp))
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    id.paradigmTag?.let { pTag ->
                                        Surface(
                                            shape = CircleShape,
                                            color = id.swatchPrimary,
                                            modifier = Modifier.padding(bottom = 4.dp)
                                        ) {
                                            Text(
                                                text = pTag,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 8.5.sp,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(id.title, color = textInk, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, maxLines = 1)
                                    Text(
                                        id.subtitle,
                                        color = if (id.isDarkSwatch) Color(0xFFD0D5DF) else Color(0xFF4B4742),
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // EXPRESSIVE TYPOGRAPHY
        item {
            ExpressiveSectionHeader(
                title = "EXPRESSIVE TYPOGRAPHY",
                badgeText = "${AppFontStyle.entries.size} · ${prefs.appFontStyle.label}"
            )
            Spacer(Modifier.height(10.dp))
            ExpressiveGroupedCard(index = 0, count = 1) {
                Text("Mix any font with any theme", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AppFontStyle.entries) { fontOption ->
                        val selected = prefs.appFontStyle == fontOption
                        val previewFamily = fontOption.displayOverride ?: MemoriesssThemeSpec.displayFont
                        val cardCorner by animateDpAsState(
                            targetValue = if (selected) 28.dp else 18.dp,
                            animationSpec = MemoriesssMotion.SnappyDpSpring,
                            label = "fontCorner_${fontOption.name}"
                        )
                        Surface(
                            onClick = { viewModel.setAppFontStyle(fontOption) },
                            shape = RoundedCornerShape(cardCorner),
                            tonalElevation = 0.dp,
                            shadowElevation = if (selected) 2.dp else 0.dp,
                            color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) colors.primary else colors.outlineVariant
                            ),
                            modifier = Modifier
                                .width(126.dp)
                                .testTag("font_card_${fontOption.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = fontOption.specimen,
                                        fontFamily = previewFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 28.sp,
                                        lineHeight = 30.sp,
                                        color = if (selected) colors.onPrimaryContainer else colors.primary
                                    )
                                    if (selected) {
                                        Surface(
                                            shape = DarkCloverShape,
                                            color = colors.primary,
                                            modifier = Modifier.size(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Outlined.Check,
                                                    contentDescription = "Selected font",
                                                    tint = colors.onPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = fontOption.label,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    color = if (selected) colors.onPrimaryContainer else colors.onSurface
                                )
                                Text(
                                    text = fontOption.tagline,
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.sp,
                                    maxLines = 2,
                                    color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // SAVED QUICK-ACCESS SETUPS (Save all camera/MP/ratio/format/sharpen/grain configs)
        item {
            ExpressiveSectionHeader(
                title = "SAVED SETUPS",
                badgeText = "${prefs.savedProfiles.size} saved"
            )
            Spacer(Modifier.height(10.dp))
            ExpressiveGroupedCard(index = 0, count = 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("One-Tap Camera & Export Setups", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Save ratio, MP, sharpen, grain, and export format for instant recall",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { showSaveProfileDialog = true },
                        shape = CircleShape,
                        modifier = Modifier.height(48.dp).testTag("settings_save_setup_button")
                    ) {
                        Icon(Icons.Outlined.BookmarkAdded, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Current", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (prefs.savedProfiles.isEmpty()) {
                    Text(
                        "No setups saved yet. Tap Save Current to store your favorite settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(prefs.savedProfiles, key = { it.id }) { profile ->
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = colors.surfaceContainerHigh,
                                tonalElevation = 0.dp,
                                border = BorderStroke(1.dp, colors.outlineVariant),
                                modifier = Modifier.width(214.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = profile.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { viewModel.deleteSettingsProfile(profile.id) },
                                            modifier = Modifier.testTag("delete_setup_${profile.id}")
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete ${profile.name}",
                                                tint = colors.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = profile.summaryLine(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                    ExpressiveMorphButton(
                                        onClick = { viewModel.applySettingsProfile(profile) },
                                        containerColor = colors.primaryContainer,
                                        contentColor = colors.onPrimaryContainer,
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text("Apply Setup", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // CAMERA RATIOS, MEGAPIXELS, SHARPEN & GRAIN
        item {
            val (camW, camH) = prefs.estimateCameraMpSize()
            ExpressiveSectionHeader(
                title = "CAMERA & SENSOR QUALITY",
                badgeText = "${prefs.effectiveAspectRatioLabel} · ~${camW}×${camH}"
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ExpressiveGroupedCard(index = 0, count = 2) {
                    Text("Custom & Classic Aspect Ratios", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        items(AspectRatioOption.entries) { opt ->
                            val lbl = if (opt == AspectRatioOption.CUSTOM) {
                                "Custom (${prefs.customAspectW}:${prefs.customAspectH})"
                            } else opt.label
                            ExpressiveMorphChip(
                                selected = prefs.defaultAspectRatio == opt,
                                onClick = { viewModel.setDefaultAspectRatio(opt) },
                                label = lbl,
                                hapticsEnabled = prefs.hapticsEnabled
                            )
                        }
                    }
                    AnimatedVisibility(visible = prefs.defaultAspectRatio == AspectRatioOption.CUSTOM) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surfaceContainerHigh)
                                .padding(12.dp)
                        ) {
                            Text(
                                "CUSTOM RATIO BUILDER (${prefs.customAspectW}:${prefs.customAspectH})",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RatioStepper(
                                    label = "Width",
                                    value = prefs.customAspectW,
                                    onChange = { viewModel.setCustomAspectDimensions(it, prefs.customAspectH) },
                                    modifier = Modifier.weight(1f)
                                )
                                RatioStepper(
                                    label = "Height",
                                    value = prefs.customAspectH,
                                    onChange = { viewModel.setCustomAspectDimensions(prefs.customAspectW, it) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Camera Capture Megapixels", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (prefs.effectiveTargetMp <= 0f) "Native Sensor"
                            else "${prefs.effectiveTargetMp.toInt()} MP (~${camW}×${camH})",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.5.sp,
                            color = colors.primary
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        items(CameraMegapixelOption.entries) { mpOpt ->
                            val lbl = if (mpOpt == CameraMegapixelOption.CUSTOM) {
                                "${prefs.customCameraMp.toInt()} MP Custom"
                            } else mpOpt.label
                            ExpressiveMorphChip(
                                selected = prefs.cameraMegapixel == mpOpt,
                                onClick = { viewModel.setCameraMegapixel(mpOpt) },
                                label = lbl,
                                hapticsEnabled = prefs.hapticsEnabled
                            )
                        }
                    }
                    AnimatedVisibility(visible = prefs.cameraMegapixel == CameraMegapixelOption.CUSTOM) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                        ) {
                            Text(
                                "${prefs.customCameraMp.roundToInt()} MP",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                modifier = Modifier.width(62.dp)
                            )
                            Slider(
                                value = prefs.customCameraMp,
                                onValueChange = { viewModel.setCustomCameraMp(it.roundToInt().toFloat()) },
                                valueRange = 2f..64f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Default Focus Mode", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        items(FocusModeOption.entries) { fm ->
                            ExpressiveMorphChip(
                                selected = prefs.defaultFocusMode == fm,
                                onClick = { viewModel.setDefaultFocusMode(fm) },
                                label = "${fm.shortLabel} · ${fm.label}",
                                hapticsEnabled = prefs.hapticsEnabled
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Default Grid", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        items(GridMode.entries) { mode ->
                            ExpressiveMorphChip(
                                selected = prefs.gridMode == mode,
                                onClick = { viewModel.setGridMode(mode) },
                                label = mode.label,
                                hapticsEnabled = prefs.hapticsEnabled
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Default Timer", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        items(TimerOption.entries) { t ->
                            ExpressiveMorphChip(
                                selected = prefs.defaultTimer == t,
                                onClick = { viewModel.setDefaultTimer(t) },
                                label = t.label,
                                hapticsEnabled = prefs.hapticsEnabled
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Shooting Orientation", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        items(ShootOrientation.entries) { orient ->
                            ExpressiveMorphChip(
                                selected = prefs.shootOrientation == orient,
                                onClick = { viewModel.setShootOrientation(orient) },
                                label = orient.label,
                                hapticsEnabled = prefs.hapticsEnabled,
                                modifier = Modifier.testTag("settings_orientation_${orient.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(
                        title = "Unlock 60fps Video",
                        subtitle = "Enable high-speed 60fps cinema mode across supported sensors & encoders",
                        checked = prefs.unlock60fps,
                        onCheckedChange = { viewModel.setUnlock60Fps(it) }
                    )
                    Text("Default Video Stabilization", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        items(VideoStabilizationMode.entries) { stab ->
                            ExpressiveMorphChip(
                                selected = prefs.videoStabilizationMode == stab,
                                onClick = { viewModel.setVideoStabilizationMode(stab) },
                                label = stab.label,
                                hapticsEnabled = prefs.hapticsEnabled,
                                modifier = Modifier.testTag("settings_stab_${stab.name.lowercase()}")
                            )
                        }
                    }
                }

                // Sharpen, Noise Grain Texture, Sound & Haptics
                ExpressiveGroupedCard(index = 1, count = 2) {
                    Text("Default Sharpen & Film Grain Texture", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Automatically crisp details & tactile analog film noise on captures",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    LabeledSliderRow(
                        label = "Sharpen",
                        valueText = "${(prefs.cameraSharpness * 100).roundToInt()}%",
                        value = prefs.cameraSharpness,
                        range = 0f..1f
                    ) { viewModel.setCameraSharpness(it) }
                    LabeledSliderRow(
                        label = "Noise Grain",
                        valueText = "${(prefs.cameraGrain * 100).roundToInt()}%",
                        value = prefs.cameraGrain,
                        range = 0f..1f
                    ) { viewModel.setCameraGrain(it) }
                    Text("Grain Texture Style", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                        items(GrainTextureStyle.entries) { gStyle ->
                            ExpressiveMorphChip(
                                selected = prefs.cameraGrainStyle == gStyle,
                                onClick = { viewModel.setCameraGrainStyle(gStyle) },
                                label = gStyle.label,
                                hapticsEnabled = prefs.hapticsEnabled
                            )
                        }
                    }
                    LabeledSliderRow(
                        label = "Grain Size",
                        valueText = String.format(java.util.Locale.US, "%.1f×", prefs.cameraGrainSize),
                        value = prefs.cameraGrainSize,
                        range = 0.5f..2.2f
                    ) { viewModel.setCameraGrainSize(it) }

                    Spacer(Modifier.height(8.dp))
                    SwitchRow("Silent shutter", "Mute shutter sound feedback", prefs.silentShutter) {
                        viewModel.setSilentShutter(it)
                    }
                    Text("Shutter Sound Style", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        items(CameraSoundStyle.entries) { style ->
                            ExpressiveMorphChip(
                                selected = prefs.cameraSoundStyle == style,
                                onClick = {
                                    viewModel.setCameraSoundStyle(style)
                                    MemoriesssSoundEngine.playShutter(style, silentOverride = false)
                                },
                                label = style.label,
                                hapticsEnabled = prefs.hapticsEnabled
                            )
                        }
                    }
                    SwitchRow("Print motor & ready sounds", "Authentic ejection & chime sounds when developing", prefs.printSoundEnabled) {
                        viewModel.setPrintSoundEnabled(it)
                        if (it) MemoriesssSoundEngine.playPrintEjectWhir(true, prefs.printSoundStyle)
                    }
                    if (prefs.printSoundEnabled) {
                        Text("Print Eject Sound Style", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                            items(PrintSoundStyle.entries) { pStyle ->
                                ExpressiveMorphChip(
                                    selected = prefs.printSoundStyle == pStyle,
                                    onClick = {
                                        viewModel.setPrintSoundStyle(pStyle)
                                        MemoriesssSoundEngine.playPrintEjectWhir(true, pStyle)
                                    },
                                    label = pStyle.label,
                                    hapticsEnabled = prefs.hapticsEnabled
                                )
                            }
                        }
                    }
                    Text("Print Ejection Light & Chemistry Effect", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        items(com.example.data.model.PrinterEffectStyle.entries) { pEffect ->
                            ExpressiveMorphChip(
                                selected = prefs.printerEffectStyle == pEffect,
                                onClick = { viewModel.setPrinterEffectStyle(pEffect) },
                                label = pEffect.label,
                                hapticsEnabled = prefs.hapticsEnabled
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                MemoriesssSoundEngine.playShutter(prefs.cameraSoundStyle, silentOverride = false)
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shutter")
                        }
                        FilledTonalButton(
                            onClick = {
                                MemoriesssSoundEngine.playPrintEjectWhir(true, prefs.printSoundStyle)
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Print SFX")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    SwitchRow("Show camera zoom slider", "Display clean zoom slider below camera viewfinder", prefs.showZoomOverlay) {
                        viewModel.setShowZoomOverlay(it)
                    }
                    SwitchRow("Hide floating navigation bar", "Collapse bottom pill bar into a tiny draggable restore button", prefs.navBarHidden) {
                        viewModel.setNavBarHidden(it)
                    }
                    SwitchRow("Haptic feedback", "Crisp spring & shutter vibration cues across UI", prefs.hapticsEnabled) {
                        viewModel.setHapticsEnabled(it)
                    }
                    SwitchRow("Default date stamp", "Stamp capture date on instant prints", prefs.defaultDateStamp) {
                        viewModel.setDateStamp(it)
                    }
                    SwitchRow("Optional location tag", "Only requests coarse location when enabled", prefs.enableLocationTag) {
                        viewModel.setLocationTag(it)
                    }
                }
            }
        }

        // Default Border & Watermark
        item {
            ExpressiveSectionHeader(title = "FILM FRAME & WATERMARK")
            Spacer(Modifier.height(10.dp))
            ExpressiveGroupedCard(index = 0, count = 1) {
                Text("Default Instant Border", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    items(FrameStyle.entries) { frame ->
                        ExpressiveMorphChip(
                            selected = prefs.defaultFrameStyle == frame,
                            onClick = { viewModel.setDefaultFrameStyle(frame) },
                            label = frame.label,
                            hapticsEnabled = prefs.hapticsEnabled
                        )
                    }
                }
                SwitchRow("Custom camera watermark", "Stamp subtle brand text in print corner", prefs.watermarkEnabled) {
                    viewModel.setWatermark(it, watermarkDraft)
                }
                if (prefs.watermarkEnabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        OutlinedTextField(
                            value = watermarkDraft,
                            onValueChange = { watermarkDraft = it.take(28) },
                            label = { Text("Watermark text") },
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        ExpressiveMorphChip(
                            selected = true,
                            onClick = { viewModel.setWatermark(true, watermarkDraft) },
                            label = "Apply",
                            hapticsEnabled = prefs.hapticsEnabled
                        )
                    }
                }
            }
        }

        // Export & Backup (up to 5K/6144px + 5 high quality photo formats)
        item {
            val (outW, outH) = prefs.estimateExportPixelSize()
            ExpressiveSectionHeader(
                title = "EXPORT & STORAGE",
                badgeText = "${outW}×${outH} px"
            )
            Spacer(Modifier.height(10.dp))
            ExpressiveGroupedCard(index = 0, count = 1) {
                Text("Photo Export Format (${ExportFormat.entries.size} HQ formats)", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    items(ExportFormat.entries) { fmt ->
                        ExpressiveMorphChip(
                            selected = prefs.exportFormat == fmt,
                            onClick = { viewModel.setExportFormat(fmt) },
                            label = "${fmt.label} (.${fmt.ext})",
                            hapticsEnabled = prefs.hapticsEnabled
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Custom & 5K Export Resolution", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    items(ExportResolutionPreset.entries) { res ->
                        ExpressiveMorphChip(
                            selected = prefs.exportResolution == res,
                            onClick = { viewModel.setExportResolution(res) },
                            label = res.label,
                            hapticsEnabled = prefs.hapticsEnabled
                        )
                    }
                }
                if (prefs.exportResolution == ExportResolutionPreset.CUSTOM) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${prefs.customExportMaxDim} px",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            modifier = Modifier.width(68.dp)
                        )
                        Slider(
                            value = prefs.customExportMaxDim.toFloat(),
                            onValueChange = { viewModel.setCustomExportMaxDim((it / 64f).toInt() * 64) },
                            valueRange = 720f..6144f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Compression Quality", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    items(ExportQuality.entries) { q ->
                        ExpressiveMorphChip(
                            selected = prefs.exportQuality == q,
                            onClick = { viewModel.setExportQuality(q) },
                            label = q.label,
                            hapticsEnabled = prefs.hapticsEnabled
                        )
                    }
                }
                SwitchRow("Keep original backup", "Preserves raw unedited image separately", prefs.backupOriginal) {
                    viewModel.setBackupOriginal(it)
                }
                SwitchRow("Auto-save to Gallery", "Automatically saves every captured photo to Pictures/Memoriesss", prefs.autoSaveToGallery) {
                    viewModel.setAutoSaveToGallery(it)
                }
            }
        }

        // Device Local Storage Backend & Custom Auto Clean-Up
        item {
            val dateTimeFormatter = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }
            val scheduledLabel = remember(prefs.autoCleanupEnabled, prefs.autoCleanupTriggerAtMs) {
                if (prefs.autoCleanupEnabled && prefs.autoCleanupTriggerAtMs > 0L) {
                    dateTimeFormatter.format(Date(prefs.autoCleanupTriggerAtMs))
                } else {
                    "Not scheduled"
                }
            }
            ExpressiveSectionHeader(
                title = "LOCAL STORAGE & AUTO CLEAN-UP",
                badgeText = "${formatStorageSize(storageSnapshot.deviceAvailableBytes)} free"
            )
            Spacer(Modifier.height(10.dp))
            ExpressiveGroupedCard(index = 0, count = 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = ExpressiveSquircleShape(power = 3.0f),
                            color = colors.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Storage, contentDescription = null, tint = colors.onPrimaryContainer)
                            }
                        }
                        Column {
                            Text("Device Storage (Real-Time)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${formatStorageSize(storageSnapshot.deviceUsedBytes)} used of ${formatStorageSize(storageSnapshot.deviceTotalBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "${(storageSnapshot.deviceUsedFraction * 100f).roundToInt()}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = colors.primary
                    )
                }
                Spacer(Modifier.height(10.dp))
                ExpressiveWavyProgress(
                    progress = storageSnapshot.deviceUsedFraction,
                    activeColor = if (storageSnapshot.deviceUsedFraction > 0.88f) colors.error else colors.primary,
                    trackColor = colors.surfaceContainerHighest
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(styleSpec.cardCorner * 0.72f),
                    color = colors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Memoriesss Local Vault", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = formatStorageSize(storageSnapshot.appTotalBytes),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = colors.primary
                            )
                        }
                        Text(
                            text = "Photos: ${storageSnapshot.photoCount} (${formatStorageSize(storageSnapshot.appPhotosBytes)}) · Videos: ${storageSnapshot.videoCount} (${formatStorageSize(storageSnapshot.appVideosBytes)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = "Exports & Stickers Cache: ${formatStorageSize(storageSnapshot.appExtrasBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledTonalButton(
                        onClick = { viewModel.refreshStorageSnapshot(notify = true) },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("storage_refresh_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Refresh", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { showCleanNowConfirm = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                        border = BorderStroke(1.2.dp, colors.error.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("storage_clean_now_button")
                    ) {
                        Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clean Up", maxLines = 1, softWrap = false)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.AutoDelete, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    Text("Scheduled Auto Clean-Up", style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    text = "Automatically delete local app photos/videos on your chosen date & time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    items(AutoCleanupScope.entries) { scopeOpt ->
                        ExpressiveMorphChip(
                            selected = cleanupScopeDraft == scopeOpt,
                            onClick = { cleanupScopeDraft = scopeOpt },
                            label = scopeOpt.label,
                            hapticsEnabled = prefs.hapticsEnabled,
                            modifier = Modifier.testTag("cleanup_scope_${scopeOpt.name.lowercase()}")
                        )
                    }
                }
                SwitchRow(
                    title = "Keep favorites safe",
                    subtitle = "Skip items marked with a heart during auto clean-up",
                    checked = cleanupKeepFavsDraft,
                    onCheckedChange = { cleanupKeepFavsDraft = it }
                )
                Surface(
                    shape = RoundedCornerShape(styleSpec.chipCorner),
                    color = if (prefs.autoCleanupEnabled) colors.primaryContainer else colors.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        if (prefs.autoCleanupEnabled) colors.primary else colors.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (prefs.autoCleanupEnabled) "Next clean-up: $scheduledLabel" else "Auto clean-up is off",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (prefs.autoCleanupEnabled) colors.onPrimaryContainer else colors.onSurface
                            )
                            if (prefs.lastAutoCleanupAtMs > 0L) {
                                val lastStamp = remember(prefs.lastAutoCleanupAtMs) {
                                    dateTimeFormatter.format(Date(prefs.lastAutoCleanupAtMs))
                                }
                                Text(
                                    text = "Last run: $lastStamp (${prefs.lastAutoCleanupCount} removed)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (prefs.autoCleanupEnabled) colors.onPrimaryContainer else colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { showCleanupDatePicker = true },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("auto_cleanup_pick_datetime_button")
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (prefs.autoCleanupEnabled) "Change Date & Time" else "Pick Date & Time",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (prefs.autoCleanupEnabled) {
                        FilledTonalButton(
                            onClick = { viewModel.cancelAutoCleanup() },
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("auto_cleanup_cancel_button")
                        ) {
                            Text("Cancel", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // REAL-TIME DEVICE HARDWARE INFO (EliteYou Telemetry)
        item {
            ExpressiveSectionHeader(
                title = "REAL-TIME DEVICE HARDWARE INFO",
                badgeText = if (hardwareSnapshot.supports60Fps) "60fps READY" else "${hardwareSnapshot.displayRefreshHz}Hz"
            )
            Spacer(Modifier.height(10.dp))
            ExpressiveGroupedCard(index = 0, count = 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = ExpressiveSquircleShape(power = 3.0f),
                            color = colors.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Memory, contentDescription = null, tint = colors.onPrimaryContainer)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = hardwareSnapshot.deviceBrandModel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = hardwareSnapshot.androidVersionLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = { viewModel.refreshHardwareSnapshot(notify = true) },
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hardware_refresh_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh hardware info", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Live", maxLines = 1, softWrap = false)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Memory (RAM)", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${formatStorageSize(hardwareSnapshot.usedRamBytes)} / ${formatStorageSize(hardwareSnapshot.totalRamBytes)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
                Spacer(Modifier.height(6.dp))
                ExpressiveWavyProgress(
                    progress = hardwareSnapshot.ramUsedFraction,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                val battFrac = if (hardwareSnapshot.batteryPercent >= 0) {
                    (hardwareSnapshot.batteryPercent / 100f).coerceIn(0f, 1f)
                } else 0f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Battery Telemetry", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${if (hardwareSnapshot.batteryPercent >= 0) "${hardwareSnapshot.batteryPercent}%" else "—"} · ${hardwareSnapshot.batteryStatus} · ${String.format(Locale.US, "%.1f", hardwareSnapshot.batteryTempC)}°C",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hardwareSnapshot.batteryPercent in 0..15) colors.error else colors.tertiary
                    )
                }
                Spacer(Modifier.height(6.dp))
                ExpressiveWavyProgress(
                    progress = battFrac,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "${hardwareSnapshot.batteryVoltageMv} mV · Health: ${hardwareSnapshot.batteryHealth}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(styleSpec.chipCorner),
                    color = colors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        val cpuFreqText = if (hardwareSnapshot.cpuMaxMhz > 0) {
                            "${hardwareSnapshot.cpuCurrentMhz}/${hardwareSnapshot.cpuMaxMhz} MHz"
                        } else "${hardwareSnapshot.cpuCores} cores"
                        HardwareTelemetryRow(
                            "SoC & CPU",
                            "${hardwareSnapshot.socLabel} · ${hardwareSnapshot.cpuCores}C · ${hardwareSnapshot.cpuAbi} · $cpuFreqText"
                        )
                        HardwareTelemetryRow(
                            "Display",
                            "${hardwareSnapshot.displayResolution} · ${hardwareSnapshot.displayRefreshHz} Hz · ${hardwareSnapshot.displayDpi} DPI"
                        )
                        HardwareTelemetryRow(
                            "Camera Sensor",
                            "${hardwareSnapshot.cameraSensorMp} · ${hardwareSnapshot.cameraLensSummary}"
                        )
                        HardwareTelemetryRow(
                            "Optics & Exposure",
                            "${hardwareSnapshot.cameraIsoRange} · ${hardwareSnapshot.cameraShutterRange} · Max ${String.format(Locale.US, "%.1f", hardwareSnapshot.cameraMaxZoom)}× · ${hardwareSnapshot.cameraHardwareLevel}"
                        )
                        val stabFlags = buildList {
                            if (hardwareSnapshot.hasOis) add("OIS")
                            if (hardwareSnapshot.hasEis) add("EIS")
                            if (hardwareSnapshot.hasPreviewStab) add("Preview Lock")
                        }.ifEmpty { listOf("Digital") }.joinToString(" / ")
                        HardwareTelemetryRow("Stabilization", stabFlags)
                        HardwareTelemetryRow(
                            "Video Encoders",
                            "${hardwareSnapshot.supportedVideoCodecsSummary} · 60fps ${if (hardwareSnapshot.supports60Fps) "Unlocked" else "Sensor"} · ${hardwareSnapshot.maxVideoEncoderSummary}"
                        )
                        HardwareTelemetryRow(
                            "OS & Security",
                            "${hardwareSnapshot.androidVersionLabel} · Patch ${hardwareSnapshot.securityPatch}"
                        )
                    }
                }
            }
        }

        // Push Notifications Hub
        item {
            ExpressiveSectionHeader(title = "NOTIFICATIONS")
            Spacer(Modifier.height(10.dp))
            NotificationsControlCard(
                enabled = prefs.notificationsEnabled,
                onToggle = { viewModel.setNotificationsEnabled(it) },
                onSendTest = { viewModel.sendTestNotification() }
            )
        }

        // Permissions & Access Hub
        item {
            ExpressiveSectionHeader(title = "PERMISSIONS & ACCESS")
            Spacer(Modifier.height(10.dp))
            PermissionsStatusCard(hapticsEnabled = prefs.hapticsEnabled)
        }

        // Hardware Extensibility
        item {
            ExpressiveSectionHeader(title = "HARDWARE EXTENSIBILITY")
            Spacer(Modifier.height(10.dp))
            ExpressiveGroupedCard(index = 0, count = 1) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = ExpressiveSquircleShape(power = 3.0f),
                        color = colors.surfaceContainerHigh,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Print, contentDescription = null, tint = colors.primary)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Digital Instant Mode", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = viewModel.printerService.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Developer Credit Card
        item {
            val creditCorner = styleSpec.cardCorner.coerceAtLeast(28.dp)
            Card(
                onClick = {
                    if (prefs.hapticsEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    runCatching { uriHandler.openUri("https://www.facebook.com/ra.h.ul.417215") }
                },
                shape = RoundedCornerShape(creditCorner),
                colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.2.dp, colors.outline, RoundedCornerShape(creditCorner))
                    .testTag("developer_credit_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Favorite,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Made with love by Rahul Shah",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer
                        )
                        Text(
                            text = "Memoriesss V8.9ULTRAELITE",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.5.sp,
                            color = colors.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = "Open Rahul Shah's Facebook profile",
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showSaveProfileDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveProfileDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Save Current Setup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Stores ratio (${prefs.effectiveAspectRatioLabel}), megapixels (${prefs.cameraMegapixel.label}), sharpen, grain, and ${prefs.exportFormat.label} export.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(28) },
                        label = { Text("Setup name") },
                        placeholder = { Text("Crisp Daylight 4:5") },
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCurrentSettingsProfile(name)
                        showSaveProfileDialog = false
                    },
                    shape = CircleShape,
                    enabled = name.isNotBlank()
                ) { Text("Save Setup") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveProfileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCleanupDatePicker) {
        val todayUtcMidnight = remember {
            val nowLocal = Calendar.getInstance()
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    nowLocal.get(Calendar.YEAR),
                    nowLocal.get(Calendar.MONTH),
                    nowLocal.get(Calendar.DAY_OF_MONTH)
                )
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = if (prefs.autoCleanupTriggerAtMs > System.currentTimeMillis()) {
                prefs.autoCleanupTriggerAtMs
            } else {
                todayUtcMidnight
            },
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= todayUtcMidnight
            }
        )
        DatePickerDialog(
            onDismissRequest = { showCleanupDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickedDateUtcMs = datePickerState.selectedDateMillis ?: todayUtcMidnight
                        showCleanupDatePicker = false
                        showCleanupTimePicker = true
                    }
                ) { Text("Next: Time") }
            },
            dismissButton = {
                TextButton(onClick = { showCleanupDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showCleanupTimePicker) {
        val initialLocal = remember(prefs.autoCleanupTriggerAtMs) {
            Calendar.getInstance().apply {
                if (prefs.autoCleanupTriggerAtMs > System.currentTimeMillis()) {
                    timeInMillis = prefs.autoCleanupTriggerAtMs
                } else {
                    add(Calendar.MINUTE, 10)
                }
            }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = initialLocal.get(Calendar.HOUR_OF_DAY),
            initialMinute = initialLocal.get(Calendar.MINUTE)
        )
        AlertDialog(
            onDismissRequest = { showCleanupTimePicker = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Pick Clean-Up Time") },
            text = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = pickedDateUtcMs
                        }
                        val targetLocal = Calendar.getInstance().apply {
                            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        viewModel.scheduleAutoCleanup(
                            triggerAtMs = targetLocal.timeInMillis,
                            scope = cleanupScopeDraft,
                            keepFavorites = cleanupKeepFavsDraft
                        )
                        showCleanupTimePicker = false
                    },
                    shape = CircleShape
                ) { Text("Schedule Clean-Up") }
            },
            dismissButton = {
                TextButton(onClick = { showCleanupTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showCleanNowConfirm) {
        AlertDialog(
            onDismissRequest = { showCleanNowConfirm = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Clean Up Local Media?") },
            text = {
                Text(
                    "Deletes local ${cleanupScopeDraft.label.lowercase()} stored in Memoriesss" +
                        if (cleanupKeepFavsDraft) " while keeping your favorites safe." else " including favorites."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCleanNowConfirm = false
                        viewModel.runAutoCleanupNow(cleanupScopeDraft, cleanupKeepFavsDraft)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    ),
                    shape = CircleShape
                ) { Text("Clean Up Now") }
            },
            dismissButton = {
                TextButton(onClick = { showCleanNowConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

/**
 * Tactile M3 Expressive Light / Dark / System mode preview card with live miniature UI surface,
 * expressive icon glyph (burst sun / clover moon / hex split), and spring-animated corner morph.
 */
@Composable
private fun ThemeModePreviewCard(
    mode: ThemeMode,
    themeId: MemoriesssThemeId,
    selected: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val corner by animateDpAsState(
        targetValue = when {
            pressed -> 14.dp
            selected -> 26.dp
            else -> 18.dp
        },
        animationSpec = MemoriesssMotion.SnappyDpSpring,
        label = "modeCardCorner_${mode.name}"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = MemoriesssMotion.spatialFast(),
        label = "modeCardScale_${mode.name}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.outlineVariant,
        animationSpec = MemoriesssMotion.effectsFast(),
        label = "modeCardBorder_${mode.name}"
    )
    val cardBg by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        animationSpec = MemoriesssMotion.effectsFast(),
        label = "modeCardBg_${mode.name}"
    )

    val lightBg = themeId.swatchSurface
    val darkBg = Color(0xFF141820)
    val accent = themeId.swatchPrimary
    val accentSecondary = themeId.swatchSecondary

    Surface(
        shape = RoundedCornerShape(corner),
        color = cardBg,
        tonalElevation = 0.dp,
        border = BorderStroke(if (selected) 2.2.dp else 1.dp, borderColor),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(corner))
            .clickable(
                interactionSource = interaction,
                indication = ripple()
            ) {
                if (hapticsEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                onClick()
            }
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Miniature authentic UI preview stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(14.dp))
            ) {
                when (mode) {
                    ThemeMode.LIGHT -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(lightBg)
                                .padding(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .size(22.dp)
                                    .clip(LightBurstShape)
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.LightMode, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                            ) {
                                Box(Modifier.fillMaxWidth(0.75f).height(6.dp).clip(CircleShape).background(accent))
                                Box(Modifier.fillMaxWidth(0.45f).height(5.dp).clip(CircleShape).background(accentSecondary))
                            }
                        }
                    }
                    ThemeMode.DARK -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(darkBg)
                                .padding(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .size(22.dp)
                                    .clip(DarkCloverShape)
                                    .background(accentSecondary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = darkBg, modifier = Modifier.size(12.dp))
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                            ) {
                                Box(Modifier.fillMaxWidth(0.75f).height(6.dp).clip(CircleShape).background(accentSecondary))
                                Box(Modifier.fillMaxWidth(0.45f).height(5.dp).clip(CircleShape).background(Color(0xFF495264)))
                            }
                        }
                    }
                    ThemeMode.SYSTEM -> {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f).fillMaxHeight().background(lightBg))
                            Box(Modifier.weight(1f).fillMaxHeight().background(darkBg))
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(26.dp)
                                .clip(SystemPolygonShape)
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Contrast, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                if (selected) {
                    Surface(
                        shape = SelectedBadgeShape,
                        color = colors.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = colors.onPrimary, modifier = Modifier.size(11.dp))
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                    maxLines = 1
                )
                Text(
                    text = when (mode) {
                        ThemeMode.LIGHT -> "Bright"
                        ThemeMode.DARK -> "Obsidian"
                        ThemeMode.SYSTEM -> "Auto OS"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RatioStepper(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .clip(CircleShape)
            .background(colors.surfaceContainer)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        IconButton(
            onClick = { onChange((value - 1).coerceIn(1, 21)) },
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(16.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 9.sp, color = colors.onSurfaceVariant)
            Text(
                "$value",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = colors.onSurface
            )
        }
        IconButton(
            onClick = { onChange((value + 1).coerceIn(1, 21)) },
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Increase $label", modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(86.dp))
        Slider(value = value, onValueChange = onChange, valueRange = range, modifier = Modifier.weight(1f))
        Text(
            text = valueText,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(44.dp)
        )
    }
}

@Composable
private fun NotificationsControlCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onSendTest: () -> Unit
) {
    val context = LocalContext.current
    var notifGranted by remember {
        mutableStateOf(com.example.data.media.NotificationsHelper.hasPermission(context))
    }
    val notifLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
        if (granted) {
            onToggle(true)
            onSendTest()
        }
    }

    ExpressiveGroupedCard(index = 0, count = 1) {
        SwitchRow(
            title = "Push notifications",
            subtitle = "Print completion alerts & gallery save confirmations",
            checked = enabled,
            onCheckedChange = { wantOn ->
                if (wantOn && !notifGranted && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onToggle(wantOn)
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    if (!notifGranted && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onSendTest()
                    }
                },
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(48.dp).testTag("send_test_notification_button")
            ) {
                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (notifGranted) "Test Alert" else "Allow & Test")
            }
            OutlinedButton(
                onClick = { com.example.data.media.NotificationsHelper.openNotificationSettings(context) },
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(48.dp).testTag("open_notification_settings_button")
            ) {
                Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("System")
            }
        }
    }
}

@Composable
private fun PermissionsStatusCard(hapticsEnabled: Boolean) {
    val context = LocalContext.current
    var cameraGranted by remember {
        mutableStateOf(
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.CAMERA
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    var notifGranted by remember {
        mutableStateOf(com.example.data.media.NotificationsHelper.hasPermission(context))
    }
    var locationGranted by remember {
        mutableStateOf(
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    val camLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { cameraGranted = it }
    val notifLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { notifGranted = it }
    val locLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { locationGranted = it }

    ExpressiveGroupedCard(index = 0, count = 1) {
        PermissionRow(
            title = "Camera",
            subtitle = "Live viewfinder & instant capture",
            granted = cameraGranted,
            hapticsEnabled = hapticsEnabled,
            onRequest = { camLauncher.launch(android.Manifest.permission.CAMERA) }
        )
        PermissionRow(
            title = "Notifications",
            subtitle = "Print & gallery export confirmations",
            granted = notifGranted,
            hapticsEnabled = hapticsEnabled,
            onRequest = {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        )
        PermissionRow(
            title = "Location (Optional)",
            subtitle = "City label on Polaroid print footer",
            granted = locationGranted,
            hapticsEnabled = hapticsEnabled,
            onRequest = { locLauncher.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION) }
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Gallery & Files", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Uses private Android Photo Picker & Scoped MediaStore — no risky full-disk access required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    "Active",
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    hapticsEnabled: Boolean,
    onRequest: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (granted) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    "Allowed",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else {
            ExpressiveMorphChip(
                selected = false,
                onClick = onRequest,
                label = "Allow",
                hapticsEnabled = hapticsEnabled
            )
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .padding(vertical = 4.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun HardwareTelemetryRow(
    label: String,
    value: String
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(end = 10.dp)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

