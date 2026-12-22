package com.example.ui.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.CropRotate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FilterFrames
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Rotate90DegreesCw
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.data.model.AspectRatioOption
import com.example.data.model.CaptionFontOption
import com.example.data.model.DustStyle
import com.example.data.model.ExportFormat
import com.example.data.model.ExportQuality
import com.example.data.model.ExportResolutionPreset
import com.example.data.model.FilterCategory
import com.example.data.model.FrameStyle
import com.example.data.model.GrainTextureStyle
import com.example.data.model.LightLeakStyle
import com.example.data.model.OverlaySticker
import com.example.data.model.PhotoAdjustments
import com.example.data.model.SocialPlatform
import com.example.data.model.TextOverlayItem
import com.example.data.model.VignetteStyle
import com.example.data.model.resolveAspectRatio
import com.example.ui.camera.ManualCropEditorDialog
import com.example.data.prefs.UserPreferences
import com.example.processing.FilmFilters
import com.example.processing.ImageProcessor
import com.example.ui.MemoriesssViewModel
import com.example.ui.studio.effects.EffectsStudioPanel
import com.example.ui.components.ExpressiveLoadingOrb
import com.example.ui.components.ExpressiveMorphButton
import com.example.ui.components.ExpressiveMorphChip
import com.example.ui.components.ExpressiveScallopShape
import com.example.ui.components.ExpressiveSquircleShape
import com.example.ui.components.ExpressiveWavyProgress
import com.example.ui.theme.BricolageGrotesqueFontFamily
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MemoriesssThemeSpec
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SyneFontFamily
import com.example.ui.theme.UnboundedFontFamily
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private enum class StudioTool(val label: String) {
    FILTERS("Filters"),
    EFFECTS("Effects"),
    ADJUST("Adjust"),
    HSL("HSL"),
    CURVES("Curves"),
    CROP("Crop"),
    LEAKS("Leaks"),
    FRAME("Frame"),
    TEXT("Text"),
    OVERLAYS("Stickers"),
    EXPORT("Export")
}

private val stickerPalette = listOf("✨", "🌸", "☕", "🎞️", "🌙", "🤍", "🍃", "📷", "💌", "☀️", "🫶", "⭐", "🌷", "🦋")
private val colorSwatches = listOf(
    0xFFFFFFFFL,
    0xFF18181BL,
    0xFF2F2620L,
    0xFFFFD166L,
    0xFFFF6B6BL,
    0xFFC95C78L,
    0xFF38BDF8L,
    0xFF3D614BL,
    0xFFA78BFAL
)

private fun resolveCaptionFontFamily(font: CaptionFontOption): FontFamily = when (font) {
    CaptionFontOption.HANDWRITTEN -> CaveatFontFamily
    CaptionFontOption.SERIF -> InstrumentSerifFontFamily
    CaptionFontOption.MONO -> JetBrainsMonoFontFamily
    CaptionFontOption.SANS -> PlusJakartaSansFontFamily
    CaptionFontOption.FRAUNCES -> FrauncesFontFamily
    CaptionFontOption.PLAYFAIR -> PlayfairDisplayFontFamily
    CaptionFontOption.BRICOLAGE -> BricolageGrotesqueFontFamily
    CaptionFontOption.FREDOKA -> FredokaFontFamily
    CaptionFontOption.SYNE -> SyneFontFamily
    CaptionFontOption.OUTFIT -> OutfitFontFamily
    CaptionFontOption.SPACE_GROTESK -> SpaceGroteskFontFamily
    CaptionFontOption.UNBOUNDED -> UnboundedFontFamily
    CaptionFontOption.OSWALD -> com.example.ui.theme.OswaldFontFamily
    CaptionFontOption.BEBAS_NEUE -> com.example.ui.theme.BebasNeueFontFamily
    CaptionFontOption.CINZEL -> com.example.ui.theme.CinzelFontFamily
    CaptionFontOption.BODONI_MODA -> com.example.ui.theme.BodoniModaFontFamily
    CaptionFontOption.RIGHTEOUS -> com.example.ui.theme.RighteousFontFamily
    CaptionFontOption.PERMANENT_MARKER -> com.example.ui.theme.PermanentMarkerFontFamily
    CaptionFontOption.VT323 -> com.example.ui.theme.Vt323FontFamily
    CaptionFontOption.SILKSCREEN -> com.example.ui.theme.SilkscreenFontFamily
}

@Composable
fun StudioScreen(
    viewModel: MemoriesssViewModel,
    bottomBarPadding: PaddingValues
) {
    val styleSpec = MemoriesssThemeSpec
    val studio by viewModel.studioState.collectAsStateWithLifecycle()
    val memories by viewModel.allMemories.collectAsStateWithLifecycle()
    val copied by viewModel.copiedAdjustments.collectAsStateWithLifecycle()
    val copiedSticker by viewModel.copiedSticker.collectAsStateWithLifecycle()
    val copiedTextLayer by viewModel.copiedTextLayer.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var activeTool by remember { mutableStateOf(StudioTool.FILTERS) }
    var compareBefore by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var showStudioMenu by remember { mutableStateOf(false) }
    var exportWithoutFrame by remember { mutableStateOf(false) }
    var selectedStickerId by remember { mutableStateOf<String?>(null) }
    var selectedTextId by remember { mutableStateOf<String?>(null) }
    var previewScale by remember(studio.originalPath) { mutableFloatStateOf(1f) }
    var previewOffsetX by remember(studio.originalPath) { mutableFloatStateOf(0f) }
    var previewOffsetY by remember(studio.originalPath) { mutableFloatStateOf(0f) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { viewModel.loadUriIntoStudio(it) } }

    val stickerPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            viewModel.importStickerIntoStudio(it) { newId ->
                selectedStickerId = newId
                selectedTextId = null
                activeTool = StudioTool.OVERLAYS
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = bottomBarPadding.calculateBottomPadding())
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).padding(start = 4.dp)
            ) {
                Surface(
                    shape = ExpressiveSquircleShape(power = 3.0f),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = "Studio",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (studio.sourceBitmap != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.studioUndo() }, enabled = studio.undoStack.isNotEmpty()) {
                        Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = { viewModel.studioRedo() }, enabled = studio.redoStack.isNotEmpty()) {
                        Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo")
                    }
                    IconButton(onClick = { viewModel.saveStudioEdits(saveAsCopy = false, exportToGallery = false) }) {
                        Icon(Icons.Outlined.Save, contentDescription = "Save edits")
                    }
                    Box {
                        IconButton(onClick = { showStudioMenu = true }, modifier = Modifier.testTag("studio_more_menu")) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "More studio actions")
                        }
                        DropdownMenu(
                            expanded = showStudioMenu,
                            onDismissRequest = { showStudioMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Save as Preset") },
                                leadingIcon = { Icon(Icons.Outlined.BookmarkAdd, contentDescription = null) },
                                onClick = {
                                    showStudioMenu = false
                                    showSavePresetDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Save Copy & Export") },
                                leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
                                onClick = {
                                    showStudioMenu = false
                                    viewModel.saveStudioEdits(
                                        saveAsCopy = true,
                                        exportToGallery = true,
                                        exportWithoutFrame = exportWithoutFrame
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Copy Edits") },
                                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                                onClick = {
                                    showStudioMenu = false
                                    viewModel.copyStudioEdits()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Paste Edits") },
                                enabled = copied != null,
                                leadingIcon = { Icon(Icons.Outlined.ContentPaste, contentDescription = null) },
                                onClick = {
                                    showStudioMenu = false
                                    viewModel.pasteStudioEdits()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Reset All Edits") },
                                leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                                onClick = {
                                    showStudioMenu = false
                                    selectedStickerId = null
                                    selectedTextId = null
                                    previewScale = 1f
                                    previewOffsetX = 0f
                                    previewOffsetY = 0f
                                    viewModel.resetStudioEdits()
                                }
                            )
                        }
                    }
                }
            } else {
                TextButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import")
                }
            }
        }

        if (studio.sourceBitmap == null) {
            // Pick a photo or recent memory to open in Studio
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = ExpressiveScallopShape(lobes = 10, waveDepth = 0.095f),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(92.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Film Editing Studio", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Fine-tune exposure, curves, HSL, grain, light leaks, borders, captions, and stickers on any photo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(styleSpec.chipCorner),
                    modifier = Modifier.height(50.dp).testTag("studio_import_button")
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open from Photo Picker")
                }
                if (memories.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    Text("OR PICK A RECENT MEMORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    val context = LocalContext.current
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(memories.take(10), key = { it.id }) { mem ->
                            val req = remember(mem.editedPath) {
                                ImageRequest.Builder(context).data(File(mem.editedPath)).size(240).crossfade(false).build()
                            }
                            Image(
                                painter = rememberAsyncImagePainter(req),
                                contentDescription = mem.caption,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewModel.loadMemoryIntoStudio(mem) }
                            )
                        }
                    }
                }
            }
        } else {
            // Live Photo Preview Canvas framed inside selected Polaroid border
            val adj = studio.adjustments
            val frame = if (exportWithoutFrame) FrameStyle.BORDERLESS else FrameStyle.fromId(adj.frameStyleId)
            val displayBmp = if (compareBefore) studio.sourceBitmap else (studio.previewBitmap ?: studio.sourceBitmap)
            val activeTextLayers = remember(adj.textLayers, adj.overlayText, adj.overlayTextY, adj.overlayTextColorHex, adj.captionFontId) {
                adj.effectiveTextLayers()
            }

            // Spacious full-aspect-ratio preview canvas with floating Compare / Reset / Zoom pills
            val naturalRatio = remember(displayBmp?.width, displayBmp?.height) {
                displayBmp?.let {
                    (it.width.toFloat() / it.height.coerceAtLeast(1).toFloat()).coerceIn(0.40f, 2.5f)
                } ?: 0.75f
            }
            val resolvedPreviewRatio = if (adj.cropAspectRatio > 0.25f) {
                adj.cropAspectRatio.coerceIn(0.40f, 2.5f)
            } else {
                naturalRatio
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                selectedStickerId = null
                                selectedTextId = null
                            },
                            onDoubleTap = {
                                if (previewScale > 1.05f) {
                                    previewScale = 1f
                                    previewOffsetX = 0f
                                    previewOffsetY = 0f
                                } else {
                                    previewScale = 2.2f
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (previewScale * zoom).coerceIn(1f, 4f)
                            previewScale = newScale
                            if (newScale > 1.02f) {
                                val maxOffset = (newScale - 1f) * 420f
                                previewOffsetX = (previewOffsetX + pan.x).coerceIn(-maxOffset, maxOffset)
                                previewOffsetY = (previewOffsetY + pan.y).coerceIn(-maxOffset, maxOffset)
                            } else {
                                previewOffsetX = 0f
                                previewOffsetY = 0f
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val borderFactor = adj.borderThickness.coerceIn(0.4f, 1.8f)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            rotationZ = adj.photoTiltDeg
                            scaleX = previewScale
                            scaleY = previewScale
                            translationX = previewOffsetX
                            translationY = previewOffsetY
                        }
                        .shadow((adj.shadowStrength * 14f).dp, RoundedCornerShape(adj.cornerRadiusDp.dp))
                        .clip(RoundedCornerShape(adj.cornerRadiusDp.dp))
                        .background(if (frame.isBorderless) Color.Transparent else Color(frame.borderHex))
                        .padding(
                            start = if (frame.isBorderless) 0.dp else (9f * borderFactor).dp,
                            end = if (frame.isBorderless) 0.dp else (9f * borderFactor).dp,
                            top = if (frame.isBorderless) 0.dp else (9f * borderFactor).dp,
                            bottom = if (frame.isBorderless) 0.dp else (12f * borderFactor).dp
                        )
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .aspectRatio(resolvedPreviewRatio)
                                .clip(RoundedCornerShape((adj.cornerRadiusDp * 0.5f).dp))
                        ) {
                            val density = LocalDensity.current
                            val canvasW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                            val canvasH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                            val widthDp = maxWidth

                            displayBmp?.let {
                                Image(
                                    bitmap = it.asImageBitmap(),
                                    contentDescription = "Edited preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (!compareBefore) {
                                // Interactive Stickers (Emoji & Custom Imported PNG)
                                adj.stickers.forEach { st ->
                                    val isSelected = selectedStickerId == st.id
                                    var itemSize by remember(st.id) { mutableStateOf(IntSize.Zero) }
                                    val centerOffset = IntOffset(
                                        (st.xFraction * canvasW - itemSize.width / 2f).roundToInt(),
                                        (st.yFraction * canvasH - itemSize.height / 2f).roundToInt()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .offset { centerOffset }
                                            .onSizeChanged { itemSize = it }
                                            .graphicsLayer { rotationZ = st.rotationDeg }
                                            .then(
                                                if (isSelected) {
                                                    Modifier
                                                        .border(
                                                            1.8.dp,
                                                            MaterialTheme.colorScheme.primary,
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .background(
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .padding(3.dp)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .pointerInput(st.id) {
                                                detectTapGestures {
                                                    selectedStickerId = st.id
                                                    selectedTextId = null
                                                    activeTool = StudioTool.OVERLAYS
                                                }
                                            }
                                            .pointerInput(st.id, canvasW, canvasH) {
                                                detectDragGestures(
                                                    onDragStart = {
                                                        selectedStickerId = st.id
                                                        selectedTextId = null
                                                        activeTool = StudioTool.OVERLAYS
                                                    }
                                                ) { change, dragAmount ->
                                                    change.consume()
                                                    val dx = dragAmount.x / canvasW
                                                    val dy = dragAmount.y / canvasH
                                                    viewModel.updateStudioAdjustment(pushUndo = false) { cur ->
                                                        cur.copy(
                                                            stickers = cur.stickers.map { item ->
                                                                if (item.id == st.id) {
                                                                    item.copy(
                                                                        xFraction = (item.xFraction + dx).coerceIn(0.05f, 0.95f),
                                                                        yFraction = (item.yFraction + dy).coerceIn(0.05f, 0.95f)
                                                                    )
                                                                } else item
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                    ) {
                                        if (!st.imagePath.isNullOrBlank() && File(st.imagePath).exists()) {
                                            val stickerDp = (widthDp * 0.24f * st.scale).coerceIn(22.dp, widthDp * 0.85f)
                                            Image(
                                                painter = rememberAsyncImagePainter(File(st.imagePath)),
                                                contentDescription = st.content,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(stickerDp)
                                            )
                                        } else {
                                            val emojiSp = (widthDp.value * 0.105f * st.scale).coerceIn(14f, 96f).sp
                                            Text(
                                                text = st.content,
                                                fontSize = emojiSp
                                            )
                                        }
                                    }
                                }

                                // Interactive Multi-Layer Overlay Texts (move anywhere, font, color, scale, rotate)
                                activeTextLayers.forEach { item ->
                                    if (item.text.isNotBlank()) {
                                        val isSelected = selectedTextId == item.id
                                        var textBoxSize by remember(item.id) { mutableStateOf(IntSize.Zero) }
                                        val centerOffset = IntOffset(
                                            (item.xFraction * canvasW - textBoxSize.width / 2f).roundToInt(),
                                            (item.yFraction * canvasH - textBoxSize.height / 2f).roundToInt()
                                        )
                                        val fontFamily = resolveCaptionFontFamily(CaptionFontOption.fromId(item.fontId))
                                        val textSizeSp = (widthDp.value * 0.064f * item.scale).coerceIn(11f, 72f).sp
                                        val hasBg = item.bgColorHex != 0L

                                        Box(
                                            modifier = Modifier
                                                .offset { centerOffset }
                                                .onSizeChanged { textBoxSize = it }
                                                .graphicsLayer { rotationZ = item.rotationDeg }
                                                .then(
                                                    if (hasBg) {
                                                        Modifier
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(Color(item.bgColorHex))
                                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                                    } else Modifier
                                                )
                                                .then(
                                                    if (isSelected) {
                                                        Modifier
                                                            .border(
                                                                1.8.dp,
                                                                MaterialTheme.colorScheme.primary,
                                                                RoundedCornerShape(10.dp)
                                                            )
                                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                                    } else Modifier
                                                )
                                                .pointerInput(item.id) {
                                                    detectTapGestures {
                                                        selectedTextId = item.id
                                                        selectedStickerId = null
                                                        activeTool = StudioTool.TEXT
                                                    }
                                                }
                                                .pointerInput(item.id, canvasW, canvasH) {
                                                    detectDragGestures(
                                                        onDragStart = {
                                                            selectedTextId = item.id
                                                            selectedStickerId = null
                                                            activeTool = StudioTool.TEXT
                                                        }
                                                    ) { change, dragAmount ->
                                                        change.consume()
                                                        val dx = dragAmount.x / canvasW
                                                        val dy = dragAmount.y / canvasH
                                                        viewModel.updateStudioAdjustment(pushUndo = false) { cur ->
                                                            val promoted = cur.effectiveTextLayers().map { tl ->
                                                                if (tl.id == item.id) {
                                                                    tl.copy(
                                                                        xFraction = (tl.xFraction + dx).coerceIn(0.05f, 0.95f),
                                                                        yFraction = (tl.yFraction + dy).coerceIn(0.05f, 0.95f)
                                                                    )
                                                                } else tl
                                                            }
                                                            cur.copy(textLayers = promoted, overlayText = "")
                                                        }
                                                    }
                                                }
                                        ) {
                                            Text(
                                                text = item.text,
                                                color = Color(item.colorHex),
                                                fontFamily = fontFamily,
                                                fontWeight = if (item.isBold) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = textSizeSp,
                                                textAlign = TextAlign.Center,
                                                style = if (!hasBg) {
                                                    MaterialTheme.typography.titleLarge.copy(
                                                        shadow = androidx.compose.ui.graphics.Shadow(
                                                            color = Color.Black.copy(alpha = 0.55f),
                                                            offset = Offset(0f, 2f),
                                                            blurRadius = 6f
                                                        )
                                                    )
                                                } else MaterialTheme.typography.titleLarge
                                            )
                                        }
                                    }
                                }
                            }

                            if (studio.isProcessing) {
                                ExpressiveLoadingOrb(
                                    size = 38.dp,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                        if (!frame.isBorderless && adj.caption.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = adj.caption,
                                color = Color(adj.captionColorHex),
                                fontFamily = resolveCaptionFontFamily(CaptionFontOption.fromId(adj.captionFontId)),
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Floating sleek zoom indicator + Compare / Reset pills overlaid on preview edges
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 6.dp, top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (previewScale > 1.05f) {
                        Surface(
                            onClick = {
                                previewScale = 1f
                                previewOffsetX = 0f
                                previewOffsetY = 0f
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f×", previewScale),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.inverseSurface,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        compareBefore = true
                                        tryAwaitRelease()
                                        compareBefore = false
                                    }
                                )
                            }
                            .testTag("studio_compare_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Compare,
                                contentDescription = "Compare before and after",
                                tint = MaterialTheme.colorScheme.inverseOnSurface,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (compareBefore) "Original" else "Compare",
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Tool Control Deck
            val chipColors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                labelColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 0.dp,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Tool Category Tabs — crisp pill-shaped M3 Expressive chips
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(StudioTool.entries) { tool ->
                            val icon = when (tool) {
                                StudioTool.FILTERS -> Icons.Outlined.AutoAwesome
                                StudioTool.EFFECTS -> Icons.Outlined.Layers
                                StudioTool.ADJUST -> Icons.Outlined.Tune
                                StudioTool.HSL -> Icons.Outlined.Palette
                                StudioTool.CURVES -> Icons.Outlined.ShowChart
                                StudioTool.CROP -> Icons.Outlined.CropRotate
                                StudioTool.LEAKS -> Icons.Outlined.WbSunny
                                StudioTool.FRAME -> Icons.Outlined.FilterFrames
                                StudioTool.TEXT -> Icons.Outlined.TextFields
                                StudioTool.OVERLAYS -> Icons.Outlined.SentimentSatisfied
                                StudioTool.EXPORT -> Icons.Outlined.Share
                            }
                            FilterChip(
                                selected = activeTool == tool,
                                onClick = { activeTool = tool },
                                shape = CircleShape,
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = activeTool == tool,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                ),
                                label = { Text(tool.label, fontWeight = if (activeTool == tool) FontWeight.Bold else FontWeight.Medium) },
                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("studio_tool_${tool.name.lowercase()}")
                            )
                        }
                    }

                    // Active Tool Panel with smooth M3 Expressive transition
                    val panelHeight by animateDpAsState(
                        targetValue = if (activeTool == StudioTool.EFFECTS) 264.dp else 206.dp,
                        animationSpec = tween(220),
                        label = "studio_panel_height"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(panelHeight)
                            .padding(horizontal = 14.dp)
                    ) {
                        AnimatedContent(
                            targetState = activeTool,
                            transitionSpec = {
                                (fadeIn(tween(160)) + scaleIn(initialScale = 0.975f, animationSpec = tween(160))) togetherWith fadeOut(tween(110))
                            },
                            label = "studio_tool_panel"
                        ) { tool ->
                            when (tool) {
                                StudioTool.FILTERS -> FiltersToolPanel(adj, viewModel)
                                StudioTool.EFFECTS -> EffectsStudioPanel(
                                    adj = adj,
                                    sourceBitmap = studio.sourceBitmap,
                                    vm = viewModel,
                                    onSaveStackAsPreset = { showSavePresetDialog = true }
                                )
                                StudioTool.ADJUST -> AdjustToolPanel(adj, prefs, viewModel)
                                StudioTool.HSL -> HslToolPanel(adj, viewModel)
                                StudioTool.CURVES -> CurvesToolPanel(adj, viewModel)
                                StudioTool.CROP -> CropToolPanel(adj, prefs, viewModel)
                                StudioTool.LEAKS -> LeaksToolPanel(adj, viewModel)
                                StudioTool.FRAME -> FrameToolPanel(adj, exportWithoutFrame, { exportWithoutFrame = it }, viewModel)
                                StudioTool.TEXT -> TextToolPanel(
                                    adj = adj,
                                    vm = viewModel,
                                    selectedTextId = selectedTextId,
                                    copiedTextLayer = copiedTextLayer,
                                    onSelectTextId = {
                                        selectedTextId = it
                                        selectedStickerId = null
                                    }
                                )
                                StudioTool.OVERLAYS -> OverlaysToolPanel(
                                    adj = adj,
                                    vm = viewModel,
                                    selectedStickerId = selectedStickerId,
                                    copiedSticker = copiedSticker,
                                    onSelectStickerId = {
                                        selectedStickerId = it
                                        selectedTextId = null
                                    },
                                    onImportCustomSticker = {
                                        stickerPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onOpenLeaks = { activeTool = StudioTool.LEAKS }
                                )
                                StudioTool.EXPORT -> ExportToolPanel(
                                    adj = adj,
                                    prefs = prefs,
                                    exportWithoutFrame = exportWithoutFrame,
                                    onToggleFrameless = { exportWithoutFrame = it },
                                    vm = viewModel
                                )
                            }
                        }
                    }

                    // Active rendering M3 Expressive wavy indicator
                    if (studio.isProcessing || studio.isSaving) {
                        ExpressiveWavyProgress(
                            progress = if (studio.isSaving) 0.72f else 0.5f,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                        )
                    }

                    // Primary Save row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExpressiveMorphButton(
                            onClick = {
                                viewModel.saveStudioEdits(
                                    saveAsCopy = true,
                                    exportToGallery = false,
                                    exportWithoutFrame = exportWithoutFrame
                                )
                            },
                            enabled = !studio.isSaving,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Duplicate", fontWeight = FontWeight.Bold)
                        }
                        ExpressiveMorphButton(
                            onClick = {
                                viewModel.saveStudioEdits(
                                    saveAsCopy = false,
                                    exportToGallery = true,
                                    exportWithoutFrame = exportWithoutFrame
                                )
                            },
                            enabled = !studio.isSaving,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.weight(1.5f).height(48.dp).testTag("studio_save_export_button")
                        ) {
                            Text(
                                when {
                                    studio.isSaving -> "Rendering…"
                                    exportWithoutFrame -> "Export Clean"
                                    else -> "Save & Export"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSavePresetDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Save Custom Preset") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(28) },
                    label = { Text("Preset name") },
                    placeholder = { Text("Sunday Cream") },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCustomPreset(name, fromStudio = true)
                        showSavePresetDialog = false
                    },
                    shape = CircleShape,
                    enabled = name.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSavePresetDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FiltersToolPanel(adj: PhotoAdjustments, vm: MemoriesssViewModel) {
    var selectedCategory by remember { mutableStateOf(FilterCategory.ALL) }
    val filteredList = remember(selectedCategory) { FilmFilters.byCategory(selectedCategory) }
    Column {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 2.dp)
        ) {
            items(FilterCategory.entries, key = { it.name }) { cat ->
                ExpressiveMorphChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = cat.label
                )
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(filteredList, key = { it.id }) { spec ->
                val selected = spec.id == adj.filterId
                Surface(
                    onClick = { vm.updateStudioAdjustment { it.copy(filterId = spec.id) } },
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 0.dp,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(spec.previewColor)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            spec.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        StudioSlider("Filter Intensity", adj.filterIntensity, 0f..1f, format = { "${(it * 100).roundToInt()}%" }) { v ->
            vm.updateStudioAdjustment(pushUndo = false) { it.copy(filterIntensity = v) }
        }
    }
}

@Composable
private fun AdjustToolPanel(adj: PhotoAdjustments, prefs: UserPreferences, vm: MemoriesssViewModel) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                item {
                    PillPresetChip("Auto Enhance") {
                        vm.updateStudioAdjustment {
                            it.copy(
                                exposure = 0.08f,
                                contrast = 0.14f,
                                highlights = -0.18f,
                                shadows = 0.24f,
                                clarity = 0.16f,
                                vibrance = 0.22f,
                                dehaze = 0.12f,
                                sharpness = 0.22f
                            )
                        }
                    }
                }
                item {
                    PillPresetChip("Crisp Sharpen") {
                        vm.updateStudioAdjustment {
                            it.copy(sharpness = 0.48f, clarity = 0.18f, dehaze = 0.08f)
                        }
                    }
                }
                item {
                    PillPresetChip("Film Pop") {
                        vm.updateStudioAdjustment {
                            it.copy(
                                contrast = 0.20f,
                                vibrance = 0.28f,
                                clarity = 0.12f,
                                fade = 0.14f,
                                halation = 0.34f,
                                grain = 0.26f,
                                grainStyleId = GrainTextureStyle.MEDIUM_400.id,
                                vignette = 0.22f
                            )
                        }
                    }
                }
                item {
                    PillPresetChip("Reset Tonal") {
                        vm.updateStudioAdjustment {
                            it.copy(
                                brightness = 0f, contrast = 0f, saturation = 0f, exposure = 0f,
                                temperature = 0f, tint = 0f, highlights = 0f, shadows = 0f,
                                clarity = 0f, vibrance = 0f, dehaze = 0f, halation = 0f,
                                sharpness = 0f, fade = 0f, vignette = 0f, grain = 0f, grainSize = 1f, blur = 0f
                            )
                        }
                    }
                }
            }
        }
        item { StudioSlider("Sharpness", adj.sharpness, 0f..1f, format = { "${(it * 100).roundToInt()}%" }) { v -> vm.updateStudioAdjustment(false) { it.copy(sharpness = v) } } }
        item { StudioSlider("Exposure", adj.exposure, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(exposure = v) } } }
        item { StudioSlider("Brightness", adj.brightness, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(brightness = v) } } }
        item { StudioSlider("Contrast", adj.contrast, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(contrast = v) } } }
        item { StudioSlider("Saturation", adj.saturation, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(saturation = v) } } }
        item { StudioSlider("Vibrance", adj.vibrance, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(vibrance = v) } } }
        item { StudioSlider("Clarity", adj.clarity, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(clarity = v) } } }
        item { StudioSlider("Dehaze", adj.dehaze, 0f..1f, format = { "${(it * 100).roundToInt()}%" }) { v -> vm.updateStudioAdjustment(false) { it.copy(dehaze = v) } } }
        item { StudioSlider("Halation", adj.halation, 0f..1f, format = { "${(it * 100).roundToInt()}%" }) { v -> vm.updateStudioAdjustment(false) { it.copy(halation = v) } } }
        item { StudioSlider("Temperature", adj.temperature, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(temperature = v) } } }
        item { StudioSlider("Tint", adj.tint, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(tint = v) } } }
        item { StudioSlider("Highlights", adj.highlights, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(highlights = v) } } }
        item { StudioSlider("Shadows", adj.shadows, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(shadows = v) } } }
        item { StudioSlider("Fade", adj.fade, 0f..1f, format = { "${(it * 100).roundToInt()}%" }) { v -> vm.updateStudioAdjustment(false) { it.copy(fade = v) } } }
        item { StudioSlider("Vignette", adj.vignette, 0f..1f, format = { "${(it * 100).roundToInt()}%" }) { v -> vm.updateStudioAdjustment(false) { it.copy(vignette = v) } } }
        item {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    "VIGNETTE STYLE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(VignetteStyle.entries) { vStyle ->
                        ExpressiveMorphChip(
                            selected = adj.vignetteStyleId == vStyle.id,
                            onClick = {
                                vm.updateStudioAdjustment {
                                    it.copy(
                                        vignetteStyleId = vStyle.id,
                                        vignette = if (it.vignette < 0.25f) 0.48f else it.vignette
                                    )
                                }
                            },
                            label = vStyle.label,
                            hapticsEnabled = prefs.hapticsEnabled
                        )
                    }
                }
            }
        }
        item { StudioSlider("Film Grain", adj.grain, 0f..1f, format = { "${(it * 100).roundToInt()}%" }) { v -> vm.updateStudioAdjustment(false) { it.copy(grain = v) } } }
        item {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    "GRAIN TEXTURE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GrainTextureStyle.entries) { style ->
                        ExpressiveMorphChip(
                            selected = adj.grainStyleId == style.id,
                            onClick = { vm.updateStudioAdjustment { it.copy(grainStyleId = style.id) } },
                            label = style.label,
                            hapticsEnabled = prefs.hapticsEnabled
                        )
                    }
                }
            }
        }
        item {
            StudioSlider(
                "Grain Size",
                adj.grainSize,
                0.5f..2.2f,
                format = { String.format(Locale.US, "%.1f×", it) }
            ) { v -> vm.updateStudioAdjustment(false) { it.copy(grainSize = v) } }
        }
        item { StudioSlider("Blur", adj.blur, 0f..1f, format = { "${(it * 100).roundToInt()}%" }) { v -> vm.updateStudioAdjustment(false) { it.copy(blur = v) } } }
    }
}

@Composable
private fun HslToolPanel(adj: PhotoAdjustments, vm: MemoriesssViewModel) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                item {
                    PillPresetChip("Neutral") {
                        vm.updateStudioAdjustment {
                            it.copy(hslHueShift = 0f, hslSaturationBoost = 0f, hslWarmSat = 0f, hslCoolSat = 0f, hslLuminance = 0f)
                        }
                    }
                }
                item {
                    PillPresetChip("Warm Sunset") {
                        vm.updateStudioAdjustment {
                            it.copy(hslHueShift = 0.08f, hslSaturationBoost = 0.12f, hslWarmSat = 0.35f, hslCoolSat = -0.15f, hslLuminance = 0.04f)
                        }
                    }
                }
                item {
                    PillPresetChip("Cool Film") {
                        vm.updateStudioAdjustment {
                            it.copy(hslHueShift = -0.06f, hslSaturationBoost = -0.05f, hslWarmSat = -0.18f, hslCoolSat = 0.3f, hslLuminance = -0.03f)
                        }
                    }
                }
                item {
                    PillPresetChip("Pastel Matte") {
                        vm.updateStudioAdjustment {
                            it.copy(hslHueShift = 0.03f, hslSaturationBoost = -0.22f, hslWarmSat = 0.1f, hslCoolSat = 0.08f, hslLuminance = 0.16f)
                        }
                    }
                }
            }
        }
        item { StudioSlider("Hue Shift", adj.hslHueShift, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(hslHueShift = v) } } }
        item { StudioSlider("Global Sat", adj.hslSaturationBoost, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(hslSaturationBoost = v) } } }
        item { StudioSlider("Warm Sat", adj.hslWarmSat, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(hslWarmSat = v) } } }
        item { StudioSlider("Cool Sat", adj.hslCoolSat, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(hslCoolSat = v) } } }
        item { StudioSlider("Luminance", adj.hslLuminance, -1f..1f) { v -> vm.updateStudioAdjustment(false) { it.copy(hslLuminance = v) } } }
        item { StudioSlider("Split Warm", adj.splitWarmth, 0f..1f, format = { "${(it * 100).roundToInt()}%" }) { v -> vm.updateStudioAdjustment(false) { it.copy(splitWarmth = v) } } }
        item { StudioSlider("Split Cool", adj.splitCool, 0f..1f, format = { "${(it * 100).roundToInt()}%" }) { v -> vm.updateStudioAdjustment(false) { it.copy(splitCool = v) } } }
    }
}

@Composable
private fun PillPresetChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        tonalElevation = 0.dp,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.height(36.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun CurvesToolPanel(adj: PhotoAdjustments, vm: MemoriesssViewModel) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Row(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(182.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, gridColor, RoundedCornerShape(18.dp))
                .pointerInput(adj) {
                    detectDragGestures { change, _ ->
                        val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                        val ny = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                        vm.updateStudioAdjustment(false) { cur ->
                            when {
                                nx < 0.14f -> cur.copy(curveBlacks = ny)
                                nx < 0.38f -> cur.copy(curveShadows = ny)
                                nx < 0.62f -> cur.copy(curveMidtones = ny)
                                nx < 0.86f -> cur.copy(curveHighlights = ny)
                                else -> cur.copy(curveWhites = ny)
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                val w = size.width
                val h = size.height
                drawLine(gridColor, Offset(0f, h), Offset(w, 0f), 1.5f)
                drawLine(gridColor, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 1f)
                drawLine(gridColor, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1f)

                val pts = listOf(
                    Offset(0f, (1f - adj.curveBlacks) * h),
                    Offset(w * 0.25f, (1f - adj.curveShadows) * h),
                    Offset(w * 0.5f, (1f - adj.curveMidtones) * h),
                    Offset(w * 0.75f, (1f - adj.curveHighlights) * h),
                    Offset(w, (1f - adj.curveWhites) * h)
                )
                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) {
                        val prev = pts[i - 1]
                        val cur = pts[i]
                        val midX = (prev.x + cur.x) / 2f
                        cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                    }
                }
                drawPath(path, lineColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
                pts.forEach { drawCircle(lineColor, radius = 8f, center = it) }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            FilledTonalButton(
                onClick = {
                    vm.updateStudioAdjustment {
                        it.copy(curveBlacks = 0f, curveShadows = 0.25f, curveMidtones = 0.5f, curveHighlights = 0.75f, curveWhites = 1f)
                    }
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(40.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
            ) { Text("Reset Linear", fontSize = 12.sp) }
            FilledTonalButton(
                onClick = {
                    vm.updateStudioAdjustment {
                        it.copy(curveBlacks = 0.06f, curveShadows = 0.20f, curveMidtones = 0.52f, curveHighlights = 0.80f, curveWhites = 0.96f)
                    }
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(40.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
            ) { Text("Film S-Curve", fontSize = 12.sp) }
            FilledTonalButton(
                onClick = {
                    vm.updateStudioAdjustment {
                        it.copy(curveBlacks = 0.14f, curveShadows = 0.30f, curveMidtones = 0.52f, curveHighlights = 0.72f, curveWhites = 0.90f)
                    }
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(40.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
            ) { Text("Faded Matte", fontSize = 12.sp) }
            FilledTonalButton(
                onClick = {
                    vm.updateStudioAdjustment {
                        it.copy(curveBlacks = 0f, curveShadows = 0.15f, curveMidtones = 0.50f, curveHighlights = 0.86f, curveWhites = 1f)
                    }
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(40.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
            ) { Text("High Contrast", fontSize = 12.sp) }
        }
    }
}

@Composable
private fun CropToolPanel(adj: PhotoAdjustments, prefs: UserPreferences, vm: MemoriesssViewModel) {
    val studioState by vm.studioState.collectAsStateWithLifecycle()
    var showVisualCropPad by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { if (studioState.sourceBitmap != null) showVisualCropPad = true },
                    shape = CircleShape,
                    modifier = Modifier.weight(1.4f).height(46.dp).testTag("studio_open_manual_crop"),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Outlined.CropRotate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Manual Crop Box", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (adj.hasManualCrop) {
                    FilledTonalButton(
                        onClick = {
                            vm.updateStudioAdjustment {
                                it.copy(cropLeft = 0f, cropTop = 0f, cropRight = 1f, cropBottom = 1f)
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(0.9f).height(46.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("Reset Box", fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { vm.updateStudioAdjustment { it.copy(rotationSteps = (it.rotationSteps + 1) % 4) } },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(46.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Outlined.Rotate90DegreesCw, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rotate", fontSize = 12.sp)
                }
                FilledTonalButton(
                    onClick = { vm.updateStudioAdjustment { it.copy(flipHorizontal = !it.flipHorizontal) } },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(46.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Outlined.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Flip H", fontSize = 12.sp)
                }
                FilledTonalButton(
                    onClick = { vm.updateStudioAdjustment { it.copy(flipVertical = !it.flipVertical) } },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(46.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text("Flip V", fontSize = 12.sp)
                }
            }
        }
        item {
            Text(
                "ASPECT RATIO CROP",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    ExpressiveMorphChip(
                        selected = adj.cropAspectRatio <= 0.25f && !adj.hasManualCrop,
                        onClick = {
                            vm.updateStudioAdjustment {
                                it.copy(cropAspectRatio = 0f, cropLeft = 0f, cropTop = 0f, cropRight = 1f, cropBottom = 1f)
                            }
                        },
                        label = "Original",
                        hapticsEnabled = prefs.hapticsEnabled
                    )
                }
                items(AspectRatioOption.entries) { opt ->
                    val targetR = resolveAspectRatio(opt, prefs.customAspectW, prefs.customAspectH)
                    val selected = adj.cropAspectRatio > 0.25f && kotlin.math.abs(adj.cropAspectRatio - targetR) < 0.02f
                    val lbl = if (opt == AspectRatioOption.CUSTOM) {
                        "${prefs.customAspectW}:${prefs.customAspectH}"
                    } else opt.label
                    ExpressiveMorphChip(
                        selected = selected,
                        onClick = {
                            vm.updateStudioAdjustment {
                                it.copy(cropAspectRatio = targetR, cropLeft = 0f, cropTop = 0f, cropRight = 1f, cropBottom = 1f)
                            }
                        },
                        label = lbl,
                        hapticsEnabled = prefs.hapticsEnabled
                    )
                }
            }
        }
        item {
            StudioSlider("Left Edge", adj.cropLeft, 0f..(adj.cropRight - 0.16f).coerceAtLeast(0.05f), format = { "${(it * 100).roundToInt()}%" }) { v ->
                vm.updateStudioAdjustment(false) { it.copy(cropLeft = v, cropAspectRatio = 0f) }
            }
        }
        item {
            StudioSlider("Right Edge", adj.cropRight, (adj.cropLeft + 0.16f).coerceAtMost(0.95f)..1f, format = { "${(it * 100).roundToInt()}%" }) { v ->
                vm.updateStudioAdjustment(false) { it.copy(cropRight = v, cropAspectRatio = 0f) }
            }
        }
        item {
            StudioSlider("Top Edge", adj.cropTop, 0f..(adj.cropBottom - 0.16f).coerceAtLeast(0.05f), format = { "${(it * 100).roundToInt()}%" }) { v ->
                vm.updateStudioAdjustment(false) { it.copy(cropTop = v, cropAspectRatio = 0f) }
            }
        }
        item {
            StudioSlider("Bottom Edge", adj.cropBottom, (adj.cropTop + 0.16f).coerceAtMost(0.95f)..1f, format = { "${(it * 100).roundToInt()}%" }) { v ->
                vm.updateStudioAdjustment(false) { it.copy(cropBottom = v, cropAspectRatio = 0f) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("ZOOM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(1f, 1.25f, 1.5f, 1.8f, 2f).forEach { z ->
                    val active = kotlin.math.abs(adj.cropZoom - z) < 0.05f
                    Surface(
                        onClick = { vm.updateStudioAdjustment { it.copy(cropZoom = z) } },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(
                                if (z == 1f || z == 2f) "${z.toInt()}×" else "${z}×",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
        item {
            StudioSlider("Straighten", adj.straightenAngle, -25f..25f, format = { "${it.toInt()}°" }) { v ->
                vm.updateStudioAdjustment(false) { it.copy(straightenAngle = v) }
            }
        }
        item {
            StudioSlider("Crop Zoom", adj.cropZoom, 1f..2.2f, format = { String.format(Locale.US, "%.1f×", it) }) { v ->
                vm.updateStudioAdjustment(false) { it.copy(cropZoom = v) }
            }
        }
    }

    val srcBmp = studioState.sourceBitmap
    if (showVisualCropPad && srcBmp != null) {
        ManualCropEditorDialog(
            sourceBitmap = srcBmp,
            initialAdjustments = adj,
            onApply = { l, t, r, b, rot ->
                vm.updateStudioAdjustment {
                    it.copy(
                        cropLeft = l,
                        cropTop = t,
                        cropRight = r,
                        cropBottom = b,
                        rotationSteps = rot,
                        cropAspectRatio = 0f
                    )
                }
                showVisualCropPad = false
            },
            onDismiss = { showVisualCropPad = false }
        )
    }
}

@Composable
private fun LeaksToolPanel(adj: PhotoAdjustments, vm: MemoriesssViewModel) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            Text(
                "OPTICAL LIGHT LEAKS (${LightLeakStyle.entries.size - 1} STYLES)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LightLeakStyle.entries, key = { it.id }) { leak ->
                    val selected = adj.lightLeakStyleId == leak.id
                    Surface(
                        onClick = { vm.updateStudioAdjustment { it.copy(lightLeakStyleId = leak.id) } },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (leak == LightLeakStyle.NONE) Color.Transparent else Color(leak.previewHex))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                leak.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
        item {
            StudioSlider(
                label = "Intensity",
                value = adj.lightLeakIntensity,
                range = 0.1f..1f,
                format = { "${(it * 100).roundToInt()}%" }
            ) { v ->
                vm.updateStudioAdjustment(false) { it.copy(lightLeakIntensity = v) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "DUST & SCRATCHES STYLE (${DustStyle.entries.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DustStyle.entries, key = { it.id }) { dust ->
                        val selected = adj.dustStyleId == dust.id
                        Surface(
                            onClick = {
                                vm.updateStudioAdjustment {
                                    it.copy(dustStyleId = dust.id, showDustOverlay = dust != DustStyle.NONE)
                                }
                            },
                            shape = CircleShape,
                            tonalElevation = 0.dp,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    dust.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FrameToolPanel(
    adj: PhotoAdjustments,
    exportWithoutFrame: Boolean,
    onToggleFrameless: (Boolean) -> Unit,
    vm: MemoriesssViewModel
) {
    val orderedFrames = remember {
        listOf(FrameStyle.BORDERLESS) + FrameStyle.entries.filter { it != FrameStyle.BORDERLESS }
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(orderedFrames, key = { it.id }) { style ->
                    val selected = if (exportWithoutFrame) style.isBorderless else style.id == adj.frameStyleId
                    Surface(
                        onClick = {
                            onToggleFrameless(style.isBorderless)
                            vm.updateStudioAdjustment { it.copy(frameStyleId = style.id) }
                        },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(if (style.isBorderless) Color.Transparent else Color(style.borderHex))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (style.isBorderless) "No Frame" else style.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
        item { StudioSlider("Border Size", adj.borderThickness, 0.4f..1.8f, format = { "${(it * 100).roundToInt()}%" }) { v -> vm.updateStudioAdjustment(false) { it.copy(borderThickness = v) } } }
        item { StudioSlider("Card Tilt", adj.photoTiltDeg, -10f..10f, format = { String.format(Locale.US, "%+.0f°", it) }) { v -> vm.updateStudioAdjustment(false) { it.copy(photoTiltDeg = v) } } }
        item { StudioSlider("Corners", adj.cornerRadiusDp, 0f..26f, format = { "${it.toInt()}dp" }) { v -> vm.updateStudioAdjustment(false) { it.copy(cornerRadiusDp = v) } } }
        item { StudioSlider("Shadow", adj.shadowStrength, 0f..1f, format = { "${(it * 100).roundToInt()}%" }) { v -> vm.updateStudioAdjustment(false) { it.copy(shadowStrength = v) } } }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Amber film date stamp", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = adj.useAmberFilmDate, onCheckedChange = { on -> vm.updateStudioAdjustment { it.copy(useAmberFilmDate = on, showDateStamp = true) } })
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Watermark (${adj.watermarkText})", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = adj.showWatermark, onCheckedChange = { on -> vm.updateStudioAdjustment { it.copy(showWatermark = on) } })
            }
        }
    }
}

@Composable
private fun TextToolPanel(
    adj: PhotoAdjustments,
    vm: MemoriesssViewModel,
    selectedTextId: String?,
    copiedTextLayer: TextOverlayItem?,
    onSelectTextId: (String?) -> Unit
) {
    val layers = adj.effectiveTextLayers()
    val activeLayer = layers.find { it.id == selectedTextId } ?: layers.firstOrNull()
    var showCustomColorMixer by remember { mutableStateOf(false) }

    fun updateActiveLayer(pushUndo: Boolean = true, transform: (TextOverlayItem) -> TextOverlayItem) {
        val target = activeLayer ?: return
        vm.updateStudioAdjustment(pushUndo = pushUndo) { cur ->
            val updated = cur.effectiveTextLayers().map { if (it.id == target.id) transform(it) else it }
            cur.copy(textLayers = updated, overlayText = "")
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
        // Layer management bar: Add, Copy, Paste, Delete
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Surface(
                    onClick = {
                        val id = "txt_${UUID.randomUUID().toString().take(8)}"
                        val idx = layers.size
                        val newItem = TextOverlayItem(
                            id = id,
                            text = "New Memory",
                            xFraction = 0.5f,
                            yFraction = (0.30f + idx * 0.14f).coerceIn(0.15f, 0.86f),
                            scale = 1f,
                            rotationDeg = 0f,
                            colorHex = 0xFFFFFFFFL,
                            bgColorHex = 0L,
                            fontId = adj.captionFontId,
                            isBold = true
                        )
                        vm.updateStudioAdjustment { cur ->
                            cur.copy(textLayers = cur.effectiveTextLayers() + newItem, overlayText = "")
                        }
                        onSelectTextId(id)
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.minimumInteractiveComponentSize().height(38.dp).testTag("studio_add_text_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Text", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1, softWrap = false)
                    }
                }

                Surface(
                    onClick = { activeLayer?.let { vm.copyTextLayer(it) } },
                    enabled = activeLayer != null,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.minimumInteractiveComponentSize().height(38.dp).testTag("studio_copy_text_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 11.dp)) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy text", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    }
                }

                Surface(
                    onClick = {
                        vm.pasteTextLayer { newId -> onSelectTextId(newId) }
                    },
                    enabled = copiedTextLayer != null,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.minimumInteractiveComponentSize().height(38.dp).testTag("studio_paste_text_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 11.dp)) {
                        Icon(Icons.Outlined.ContentPaste, contentDescription = "Paste text", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paste", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    }
                }

                if (activeLayer != null) {
                    Surface(
                        onClick = {
                            val delId = activeLayer.id
                            vm.deleteTextLayer(delId)
                            onSelectTextId(layers.firstOrNull { it.id != delId }?.id)
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.minimumInteractiveComponentSize().height(38.dp).testTag("studio_delete_text_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 11.dp)) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete text", modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(Modifier.width(4.dp))
                            Text("Delete", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // Layer selector chips when multiple photo text items exist
        if (layers.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(layers, key = { it.id }) { layer ->
                        val isSel = activeLayer?.id == layer.id
                        ExpressiveMorphChip(
                            selected = isSel,
                            onClick = { onSelectTextId(layer.id) },
                            label = layer.text.ifBlank { "Empty text" }.take(14)
                        )
                    }
                }
            }
        }

        // Active Photo Text Layer Editor
        if (activeLayer != null) {
            item {
                OutlinedTextField(
                    value = activeLayer.text,
                    onValueChange = { txt ->
                        updateActiveLayer(pushUndo = false) { it.copy(text = txt.take(80)) }
                    },
                    label = { Text("Text on photo (drag on preview to move)") },
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("studio_active_text_input")
                )
            }

            // Built-in Font Picker (12 bundled fonts)
            item {
                Text("BUILT-IN FONTS (${CaptionFontOption.entries.size})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CaptionFontOption.entries, key = { it.id }) { font ->
                        val selected = activeLayer.fontId == font.id
                        Surface(
                            onClick = { updateActiveLayer { it.copy(fontId = font.id) } },
                            shape = CircleShape,
                            tonalElevation = 0.dp,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize().height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text(
                                    text = font.label,
                                    fontFamily = resolveCaptionFontFamily(font),
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Text Color Swatches + Custom Color Mixer + Backdrop & Bold
            item {
                ExpressiveColorSelectorRow(
                    title = "TEXT COLOR",
                    selectedColorHex = activeLayer.colorHex,
                    showMixer = showCustomColorMixer,
                    onToggleMixer = { showCustomColorMixer = !showCustomColorMixer },
                    onSelectColor = { hex -> updateActiveLayer { it.copy(colorHex = hex) } }
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    ExpressiveMorphChip(
                        selected = activeLayer.bgColorHex != 0L,
                        onClick = {
                            val nextBg = if (activeLayer.bgColorHex == 0L) 0x99000000L else 0L
                            updateActiveLayer { it.copy(bgColorHex = nextBg) }
                        },
                        label = if (activeLayer.bgColorHex != 0L) "Pill Bg ON" else "Pill Bg"
                    )
                    ExpressiveMorphChip(
                        selected = activeLayer.isBold,
                        onClick = { updateActiveLayer { it.copy(isBold = !it.isBold) } },
                        label = "Bold",
                        leadingContent = {
                            Icon(Icons.Outlined.FormatBold, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    )
                    ExpressiveMorphChip(
                        selected = false,
                        onClick = { updateActiveLayer { it.copy(xFraction = 0.5f, yFraction = 0.5f, rotationDeg = 0f) } },
                        label = "Center",
                        leadingContent = {
                            Icon(Icons.Outlined.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    )
                }
            }

            // Full manual sliders for Position, Size, Rotation
            item {
                StudioSlider("X Pos", activeLayer.xFraction, 0.05f..0.95f, { "${(it * 100).roundToInt()}%" }) { v ->
                    updateActiveLayer(pushUndo = false) { it.copy(xFraction = v) }
                }
                StudioSlider("Y Pos", activeLayer.yFraction, 0.05f..0.95f, { "${(it * 100).roundToInt()}%" }) { v ->
                    updateActiveLayer(pushUndo = false) { it.copy(yFraction = v) }
                }
                StudioSlider("Size", activeLayer.scale, 0.45f..2.8f, { String.format(Locale.US, "%.1f×", it) }) { v ->
                    updateActiveLayer(pushUndo = false) { it.copy(scale = v) }
                }
                StudioSlider("Rotate", activeLayer.rotationDeg, -180f..180f, { "${it.roundToInt()}°" }) { v ->
                    updateActiveLayer(pushUndo = false) { it.copy(rotationDeg = v) }
                }
            }
        }

        // Polaroid Frame Caption Editor (kept cleanly accessible in same panel)
        item {
            OutlinedTextField(
                value = adj.caption,
                onValueChange = { txt -> vm.updateStudioAdjustment(false) { it.copy(caption = txt.take(64)) } },
                label = { Text("Polaroid border caption") },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CaptionFontOption.entries, key = { "cap_${it.id}" }) { font ->
                    val selected = adj.captionFontId == font.id
                    Surface(
                        onClick = { vm.updateStudioAdjustment { it.copy(captionFontId = font.id) } },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.minimumInteractiveComponentSize().height(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                font.label,
                                fontFamily = resolveCaptionFontFamily(font),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(colorSwatches) { hex ->
                    val selected = adj.captionColorHex == hex
                    Surface(
                        onClick = { vm.updateStudioAdjustment { it.copy(captionColorHex = hex) } },
                        shape = CircleShape,
                        color = Color(hex),
                        border = BorderStroke(if (selected) 3.dp else 1.5.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)
                    ) {}
                }
            }
        }
    }
}

@Composable
private fun ExpressiveColorSelectorRow(
    title: String,
    selectedColorHex: Long,
    showMixer: Boolean,
    onToggleMixer: () -> Unit,
    onSelectColor: (Long) -> Unit
) {
    val activeColor = Color(selectedColorHex)
    val hsv = remember(selectedColorHex) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(selectedColorHex.toInt(), it) }
    }
    var hue by remember(selectedColorHex) { mutableFloatStateOf(hsv[0]) }
    var sat by remember(selectedColorHex) { mutableFloatStateOf(hsv[1]) }
    var value by remember(selectedColorHex) { mutableFloatStateOf(hsv[2]) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = String.format(Locale.US, "#%06X", (0xFFFFFF and selectedColorHex.toInt())),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            item {
                // Custom Color Spectrum Pill Button
                Surface(
                    onClick = onToggleMixer,
                    shape = CircleShape,
                    border = BorderStroke(if (showMixer) 2.5.dp else 1.5.dp, if (showMixer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.minimumInteractiveComponentSize().size(38.dp).testTag("studio_custom_color_button")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.sweepGradient(
                                    listOf(
                                        Color.Red,
                                        Color.Yellow,
                                        Color.Green,
                                        Color.Cyan,
                                        Color.Blue,
                                        Color.Magenta,
                                        Color.Red
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(activeColor)
                                .border(1.dp, Color.White, CircleShape)
                        )
                    }
                }
            }
            items(colorSwatches) { hex ->
                val selected = selectedColorHex == hex
                Surface(
                    onClick = { onSelectColor(hex) },
                    shape = CircleShape,
                    tonalElevation = 0.dp,
                    color = Color(hex),
                    border = BorderStroke(
                        width = if (selected) 3.dp else 1.5.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize().size(38.dp)
                ) {}
            }
        }

        AnimatedVisibility(visible = showMixer) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    StudioSlider("Hue", hue, 0f..360f, { "${it.roundToInt()}°" }) { h ->
                        hue = h
                        val argb = android.graphics.Color.HSVToColor(floatArrayOf(h, sat, value))
                        onSelectColor(argb.toLong() and 0xFFFFFFFFL or 0xFF000000L)
                    }
                    StudioSlider("Saturation", sat, 0f..1f, { "${(it * 100).roundToInt()}%" }) { s ->
                        sat = s
                        val argb = android.graphics.Color.HSVToColor(floatArrayOf(hue, s, value))
                        onSelectColor(argb.toLong() and 0xFFFFFFFFL or 0xFF000000L)
                    }
                    StudioSlider("Brightness", value, 0.05f..1f, { "${(it * 100).roundToInt()}%" }) { v ->
                        value = v
                        val argb = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, v))
                        onSelectColor(argb.toLong() and 0xFFFFFFFFL or 0xFF000000L)
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlaysToolPanel(
    adj: PhotoAdjustments,
    vm: MemoriesssViewModel,
    selectedStickerId: String?,
    copiedSticker: OverlaySticker?,
    onSelectStickerId: (String?) -> Unit,
    onImportCustomSticker: () -> Unit,
    onOpenLeaks: () -> Unit
) {
    val activeSticker = adj.stickers.find { it.id == selectedStickerId } ?: adj.stickers.lastOrNull()

    fun updateActiveSticker(pushUndo: Boolean = false, transform: (OverlaySticker) -> OverlaySticker) {
        val target = activeSticker ?: return
        vm.updateStudioAdjustment(pushUndo = pushUndo) { cur ->
            cur.copy(stickers = cur.stickers.map { if (it.id == target.id) transform(it) else it })
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        // Custom Sticker Actions Row: Import, Copy, Paste, Delete, Clear
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Surface(
                    onClick = onImportCustomSticker,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.minimumInteractiveComponentSize().height(40.dp).testTag("studio_import_sticker_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(5.dp))
                        Text("Import Sticker", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1, softWrap = false)
                    }
                }

                Surface(
                    onClick = { activeSticker?.let { vm.copySticker(it) } },
                    enabled = activeSticker != null,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.minimumInteractiveComponentSize().height(40.dp).testTag("studio_copy_sticker_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 11.dp)) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy sticker", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    }
                }

                Surface(
                    onClick = { vm.pasteSticker { newId -> onSelectStickerId(newId) } },
                    enabled = copiedSticker != null,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.minimumInteractiveComponentSize().height(40.dp).testTag("studio_paste_sticker_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 11.dp)) {
                        Icon(Icons.Outlined.ContentPaste, contentDescription = "Paste sticker", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paste", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    }
                }

                if (activeSticker != null) {
                    Surface(
                        onClick = {
                            val delId = activeSticker.id
                            vm.deleteSticker(delId)
                            onSelectStickerId(adj.stickers.firstOrNull { it.id != delId }?.id)
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.minimumInteractiveComponentSize().height(40.dp).testTag("studio_delete_sticker_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 11.dp)) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete sticker", modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(Modifier.width(4.dp))
                            Text("Delete", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer, maxLines = 1, softWrap = false)
                        }
                    }
                }

                if (adj.stickers.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            onSelectStickerId(null)
                            vm.updateStudioAdjustment { it.copy(stickers = emptyList()) }
                        }
                    ) {
                        Text("Clear (${adj.stickers.size})")
                    }
                }
            }
        }

        // Active stickers on canvas selector + manual adjust sliders
        if (adj.stickers.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(adj.stickers, key = { it.id }) { st ->
                        val isSel = activeSticker?.id == st.id
                        Surface(
                            onClick = { onSelectStickerId(st.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (!st.imagePath.isNullOrBlank() && File(st.imagePath).exists()) {
                                    Image(
                                        painter = rememberAsyncImagePainter(File(st.imagePath)),
                                        contentDescription = st.content,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Text(st.content, fontSize = 20.sp)
                                }
                            }
                        }
                    }
                }
            }
            if (activeSticker != null) {
                item {
                    StudioSlider("Size", activeSticker.scale, 0.35f..3.0f, { String.format(Locale.US, "%.1f×", it) }) { v ->
                        updateActiveSticker(false) { it.copy(scale = v) }
                    }
                    StudioSlider("Rotate", activeSticker.rotationDeg, -180f..180f, { "${it.roundToInt()}°" }) { v ->
                        updateActiveSticker(false) { it.copy(rotationDeg = v) }
                    }
                    StudioSlider("X Pos", activeSticker.xFraction, 0.05f..0.95f, { "${(it * 100).roundToInt()}%" }) { v ->
                        updateActiveSticker(false) { it.copy(xFraction = v) }
                    }
                    StudioSlider("Y Pos", activeSticker.yFraction, 0.05f..0.95f, { "${(it * 100).roundToInt()}%" }) { v ->
                        updateActiveSticker(false) { it.copy(yFraction = v) }
                    }
                }
            }
        }

        // Built-in Emoji Stickers Palette
        item {
            Text("BUILT-IN STICKERS (TAP TO ADD · DRAG TO MOVE)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(stickerPalette) { emoji ->
                    Surface(
                        onClick = {
                            val idx = adj.stickers.size
                            val nx = (0.28f + (idx * 0.16f) % 0.45f)
                            val ny = (0.26f + (idx * 0.15f) % 0.45f)
                            val id = UUID.randomUUID().toString()
                            val st = OverlaySticker(id, emoji, nx, ny)
                            vm.updateStudioAdjustment { it.copy(stickers = (it.stickers + st).takeLast(14)) }
                            onSelectStickerId(id)
                        },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(emoji, fontSize = 22.sp)
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("DUST & ARCHIVE SCRATCHES (${DustStyle.entries.size})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DustStyle.entries, key = { it.id }) { dust ->
                        val selected = adj.dustStyleId == dust.id
                        Surface(
                            onClick = {
                                vm.updateStudioAdjustment {
                                    it.copy(dustStyleId = dust.id, showDustOverlay = dust != DustStyle.NONE)
                                }
                            },
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.minimumInteractiveComponentSize().height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    dust.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            FilledTonalButton(
                onClick = onOpenLeaks,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Outlined.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                val activeLeak = LightLeakStyle.fromId(adj.lightLeakStyleId)
                Text("Optical Light Leaks · ${activeLeak.label}")
            }
        }
    }
}

@Composable
private fun ExportToolPanel(
    adj: PhotoAdjustments,
    prefs: UserPreferences,
    exportWithoutFrame: Boolean,
    onToggleFrameless: (Boolean) -> Unit,
    vm: MemoriesssViewModel
) {
    val activeRatio = if (adj.cropAspectRatio > 0.25f) adj.cropAspectRatio else prefs.effectiveAspectRatio
    val (estW, estH) = prefs.estimateExportPixelSize(activeRatio)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                tonalElevation = 0.dp,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Export without frame", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Full clean photo with no Polaroid border",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = exportWithoutFrame, onCheckedChange = onToggleFrameless)
                }
            }
        }
        item {
            Text("FORMAT & QUALITY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExportFormat.entries) { fmt ->
                    ExpressiveMorphChip(
                        selected = prefs.exportFormat == fmt,
                        onClick = { vm.setExportFormat(fmt) },
                        label = fmt.label,
                        hapticsEnabled = prefs.hapticsEnabled
                    )
                }
                items(ExportQuality.entries) { q ->
                    ExpressiveMorphChip(
                        selected = prefs.exportQuality == q,
                        onClick = { vm.setExportQuality(q) },
                        label = q.label,
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        hapticsEnabled = prefs.hapticsEnabled
                    )
                }
            }
        }
        item {
            Text("RESOLUTION (${prefs.effectiveMaxExportDim}px · ${estW}×${estH})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExportResolutionPreset.entries) { res ->
                    ExpressiveMorphChip(
                        selected = prefs.exportResolution == res,
                        onClick = { vm.setExportResolution(res) },
                        label = res.label,
                        hapticsEnabled = prefs.hapticsEnabled
                    )
                }
            }
            if (prefs.exportResolution == ExportResolutionPreset.CUSTOM) {
                StudioSlider(
                    label = "Max Size",
                    value = prefs.customExportMaxDim.toFloat(),
                    range = 720f..6144f,
                    format = { "${it.roundToInt()}px" }
                ) { v ->
                    vm.setCustomExportMaxDim((v / 64f).roundToInt() * 64)
                }
            }
        }
        item {
            val studioState by vm.studioState.collectAsStateWithLifecycle()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        vm.saveStudioEdits(
                            saveAsCopy = true,
                            exportToGallery = true,
                            exportWithoutFrame = exportWithoutFrame
                        )
                    },
                    enabled = !studioState.isSaving,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (studioState.isSaving) "Exporting…" else "Export HQ", maxLines = 1, softWrap = false)
                }
                FilledTonalButton(
                    onClick = {
                        val spec = FilmFilters.byId(adj.filterId)
                        vm.exportEditingBreakdownCard(
                            title = adj.caption.ifBlank { spec.name },
                            spec = spec,
                            adj = adj,
                            sourcePath = studioState.originalPath,
                            previewBitmap = studioState.sourceBitmap,
                            shareAfter = false
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Breakdown", maxLines = 1, softWrap = false)
                }
            }
        }
        item {
            var pendingFmt by remember { mutableStateOf<com.example.processing.LutExportFormat?>(null) }
            val studioState by vm.studioState.collectAsStateWithLifecycle()
            val lutLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.CreateDocument("*/*")
            ) { uri ->
                val fmt = pendingFmt
                if (uri != null && fmt != null) {
                    val spec = FilmFilters.byId(adj.filterId)
                    vm.exportLutToUri(uri, fmt, adj.caption.ifBlank { spec.name }, spec, adj)
                }
                pendingFmt = null
            }
            Text("EXPORT CUSTOM LUT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(com.example.processing.LutExportFormat.entries) { fmt ->
                    ExpressiveMorphChip(
                        selected = false,
                        onClick = {
                            pendingFmt = fmt
                            val spec = FilmFilters.byId(adj.filterId)
                            lutLauncher.launch("memoriesss_studio_${spec.id}.${fmt.extension}")
                        },
                        label = fmt.label,
                        hapticsEnabled = prefs.hapticsEnabled
                    )
                }
            }
        }
        item {
            Text("QUICK SOCIAL SHARE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SocialPlatform.entries) { platform ->
                    Surface(
                        onClick = {
                            vm.saveStudioEdits(
                                saveAsCopy = true,
                                exportToGallery = true,
                                exportWithoutFrame = exportWithoutFrame,
                                socialPlatform = platform
                            )
                        },
                        shape = CircleShape,
                        tonalElevation = 0.dp,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                platform.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String = { String.format(Locale.US, "%+.0f", it * 100f) },
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(86.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = format(value),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(42.dp)
        )
    }
}
