package com.example.ui.studio.effects

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EffectBlendMode
import com.example.data.model.EffectCategory
import com.example.data.model.EffectParamKind
import com.example.data.model.EffectParamSpec
import com.example.data.model.EffectStackItem
import com.example.data.model.EffectType
import com.example.data.model.PhotoAdjustments
import com.example.processing.effects.EffectsEngine
import com.example.ui.MemoriesssViewModel
import com.example.ui.components.ExpressiveMorphChip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

private val effectColorPalette = listOf(
    0xFFFFFFFFL,
    0xFFFFE5B8L,
    0xFFFFB74DL,
    0xFFFF5E1AL,
    0xFFFF4D6DL,
    0xFFFF9ECBL,
    0xFFC77DFFL,
    0xFF74C0FCL,
    0xFF72EFDDL,
    0xFF8FB996L,
    0xFF283C59L,
    0xFF1A1410L
)

/**
 * Full Memoriesss v3.0 Aestheticplay Creative Effects Engine panel integrated inside StudioScreen.
 * Features a non-destructive Effect Stack bar, 7 category tabs with live-processed photo thumbnails,
 * and a dynamic Effect Control Panel showing only relevant controls for each effect.
 */
@Composable
fun EffectsStudioPanel(
    adj: PhotoAdjustments,
    sourceBitmap: Bitmap?,
    vm: MemoriesssViewModel,
    onSaveStackAsPreset: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(EffectCategory.DREAMY) }
    var editingUid by remember { mutableStateOf<String?>(null) }
    var cancelSnapshot by remember { mutableStateOf<EffectStackItem?>(null) }
    var showMaskDialogForUid by remember { mutableStateOf<String?>(null) }

    val activeItem = remember(adj.effectStack, editingUid) {
        adj.effectStack.firstOrNull { it.uid == editingUid }
    }
    LaunchedEffect(adj.effectStack.size) {
        if (editingUid != null && adj.effectStack.none { it.uid == editingUid }) {
            editingUid = null
            cancelSnapshot = null
        }
    }

    // Tiny sample bitmap for genuinely live effect preview thumbnails (cached per photo)
    val thumbSample = remember(sourceBitmap) {
        if (sourceBitmap == null || sourceBitmap.isRecycled) null
        else {
            val maxDim = max(sourceBitmap.width, sourceBitmap.height).coerceAtLeast(1)
            val scale = (96f / maxDim).coerceAtMost(1f)
            val tw = max(16, (sourceBitmap.width * scale).roundToInt())
            val th = max(16, (sourceBitmap.height * scale).roundToInt())
            Bitmap.createScaledBitmap(sourceBitmap, tw, th, true)
        }
    }
    val thumbCache = remember(thumbSample) { mutableStateMapOf<String, Bitmap>() }
    val categoryEffects = remember(selectedCategory) { EffectType.byCategory(selectedCategory) }

    val doubleExposurePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val uid = activeItem?.uid ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            vm.importDoubleExposureImage(uri, uid)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // ─── Active Non-Destructive Effect Stack Strip ─────────────────────────
        EffectStackStrip(
            stack = adj.effectStack,
            selectedUid = editingUid,
            onSelect = { item ->
                editingUid = item.uid
                cancelSnapshot = item
            },
            onToggleEnabled = { vm.toggleEffectEnabled(it) },
            onResetStack = {
                editingUid = null
                cancelSnapshot = null
                vm.resetEffectStack()
            },
            onSavePreset = onSaveStackAsPreset
        )

        if (activeItem != null && activeItem.type != null) {
            val type = activeItem.type!!
            EffectControlPanel(
                item = activeItem,
                type = type,
                indexInStack = adj.effectStack.indexOfFirst { it.uid == activeItem.uid },
                stackSize = adj.effectStack.size,
                onBack = {
                    editingUid = null
                    cancelSnapshot = null
                },
                onCancel = {
                    val snap = cancelSnapshot
                    if (snap != null) {
                        vm.updateEffectInStack(activeItem.uid, pushUndo = true) { snap }
                    }
                    editingUid = null
                    cancelSnapshot = null
                },
                onApply = {
                    editingUid = null
                    cancelSnapshot = null
                },
                onResetDefaults = {
                    val fresh = EffectStackItem.fromType(type).copy(
                        uid = activeItem.uid,
                        secondaryImagePath = activeItem.secondaryImagePath
                    )
                    vm.updateEffectInStack(activeItem.uid, pushUndo = true) { fresh }
                },
                onToggleEnabled = { vm.toggleEffectEnabled(activeItem.uid) },
                onMove = { delta -> vm.moveEffectInStack(activeItem.uid, delta) },
                onDuplicate = {
                    vm.duplicateEffectInStack(activeItem.uid) { newUid ->
                        editingUid = newUid
                        cancelSnapshot = null
                    }
                },
                onRemove = {
                    vm.removeEffectFromStack(activeItem.uid)
                    editingUid = null
                    cancelSnapshot = null
                },
                onUpdate = { transform ->
                    vm.updateEffectInStack(activeItem.uid, pushUndo = false, transform = transform)
                },
                onPickSecondImage = {
                    doubleExposurePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onOpenMaskEditor = { showMaskDialogForUid = activeItem.uid }
            )
        } else {
            // ─── 7 Category Selector Tabs ──────────────────────────────────────
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(EffectCategory.entries, key = { it.id }) { cat ->
                    ExpressiveMorphChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = cat.shortLabel,
                        modifier = Modifier.testTag("effect_category_${cat.id}")
                    )
                }
            }

            // ─── Live Effect Thumbnail Browser ─────────────────────────────────
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categoryEffects, key = { it.id }) { type ->
                    LaunchedEffect(thumbSample, type.id) {
                        if (thumbSample != null && !thumbCache.containsKey(type.id)) {
                            val rendered = withContext(Dispatchers.Default) {
                                EffectsEngine.renderThumbnail(thumbSample, type)
                            }
                            thumbCache[type.id] = rendered
                        }
                    }
                    val countInStack = adj.effectStack.count { it.typeId == type.id }
                    EffectBrowserCard(
                        type = type,
                        thumbnail = thumbCache[type.id] ?: thumbSample,
                        countInStack = countInStack,
                        onClick = {
                            vm.addEffectToStack(type) { newUid ->
                                editingUid = newUid
                                cancelSnapshot = EffectStackItem.fromType(type).copy(uid = newUid)
                            }
                        }
                    )
                }
            }

            Text(
                text = "Tap any effect to add it to your stack. ${selectedCategory.label} (${categoryEffects.size}) render live on your photo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }

    val maskUid = showMaskDialogForUid
    val maskItem = maskUid?.let { id -> adj.effectStack.firstOrNull { it.uid == id } }
    if (maskItem != null && sourceBitmap != null) {
        val isDoubleExp = maskItem.type == EffectType.DOUBLE_EXPOSURE
        MaskBrushDialog(
            sourceBitmap = sourceBitmap,
            title = if (isDoubleExp) "Double Exposure Mask" else "Background Blur Mask",
            subtitle = if (isDoubleExp) {
                "Paint areas where the second image should be erased."
            } else {
                "Paint over your subject to keep it sharp while blurring the rest."
            },
            paintLabel = if (isDoubleExp) "Erase 2nd" else "Keep Sharp",
            initialStrokes = maskItem.maskStrokes,
            onDismiss = { showMaskDialogForUid = null },
            onApply = { strokes ->
                vm.updateEffectInStack(maskItem.uid, pushUndo = true) { item ->
                    val updated = item.copy(maskStrokes = strokes)
                    if (!isDoubleExp && strokes.isNotEmpty()) updated.withParam("mode", 1f) else updated
                }
                showMaskDialogForUid = null
            }
        )
    }
}

@Composable
private fun EffectStackStrip(
    stack: List<EffectStackItem>,
    selectedUid: String?,
    onSelect: (EffectStackItem) -> Unit,
    onToggleEnabled: (String) -> Unit,
    onResetStack: () -> Unit,
    onSavePreset: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = CircleShape
        ) {
            Text(
                text = "STACK ${stack.size}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }

        if (stack.isEmpty()) {
            Text(
                text = "No effects layered yet",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(stack, key = { _, it -> it.uid }) { idx, item ->
                    val active = item.uid == selectedUid
                    Surface(
                        onClick = { onSelect(item) },
                        shape = CircleShape,
                        color = when {
                            active -> MaterialTheme.colorScheme.primaryContainer
                            item.enabled -> MaterialTheme.colorScheme.surfaceContainerHigh
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (item.enabled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                                    )
                                    .clickable { onToggleEnabled(item.uid) }
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "${idx + 1}. ${item.type?.label ?: item.typeId}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (item.enabled) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            IconButton(onClick = onSavePreset) {
                Icon(
                    Icons.Outlined.BookmarkAdd,
                    contentDescription = "Save effect stack as preset",
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onResetStack) {
                Icon(
                    Icons.Outlined.RestartAlt,
                    contentDescription = "Reset effect stack",
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun EffectBrowserCard(
    type: EffectType,
    thumbnail: Bitmap?,
    countInStack: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (countInStack > 0) 2.dp else 1.dp,
            color = if (countInStack > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .width(102.dp)
            .testTag("effect_card_${type.id}")
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                if (thumbnail != null && !thumbnail.isRecycled) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = type.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (countInStack > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "×$countInStack",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = type.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${type.paramSpecs.size + 1} ctrl",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EffectControlPanel(
    item: EffectStackItem,
    type: EffectType,
    indexInStack: Int,
    stackSize: Int,
    onBack: () -> Unit,
    onCancel: () -> Unit,
    onApply: () -> Unit,
    onResetDefaults: () -> Unit,
    onToggleEnabled: () -> Unit,
    onMove: (Int) -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit,
    onUpdate: ((EffectStackItem) -> EffectStackItem) -> Unit,
    onPickSecondImage: () -> Unit,
    onOpenMaskEditor: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Control Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to effects", modifier = Modifier.size(19.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = type.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = type.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
            IconButton(onClick = { onMove(-1) }, enabled = indexInStack > 0) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Move earlier in stack", modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = { onMove(1) }, enabled = indexInStack in 0 until stackSize - 1) {
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Move later in stack", modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = onToggleEnabled) {
                Icon(
                    if (item.enabled) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    contentDescription = "Toggle effect visibility",
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDuplicate) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate effect", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove effect", modifier = Modifier.size(18.dp))
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Scrollable controls — stacked label+value above every slider (zero overlap)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "intensity") {
                LabeledEffectSlider(
                    label = "Intensity",
                    value = item.intensity,
                    valueRange = 0f..1f,
                    unit = "%",
                    onChange = { v -> onUpdate { it.copy(intensity = v) } }
                )
            }

            // Optional special actions for Double Exposure & Background Blur masking
            if (type.needsSecondImage) {
                item(key = "double_exp_import") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onPickSecondImage,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, null, Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (item.secondaryImagePath.isNotBlank()) "Change 2nd Photo" else "Pick 2nd Photo",
                                maxLines = 1
                            )
                        }
                        if (type.supportsMask) {
                            OutlinedButton(
                                onClick = onOpenMaskEditor,
                                shape = CircleShape,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Brush, null, Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Mask")
                            }
                        }
                    }
                }
            } else if (type.supportsMask) {
                item(key = "bg_blur_mask") {
                    OutlinedButton(
                        onClick = onOpenMaskEditor,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Brush, null, Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (item.maskStrokes.isEmpty()) "Paint Subject Mask"
                            else "Edit Subject Mask (${item.maskStrokes.size} strokes)"
                        )
                    }
                }
            }

            if (type.supportsBlendMode) {
                item(key = "blend_mode") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "BLEND MODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(EffectBlendMode.entries, key = { it.id }) { mode ->
                                FilterChip(
                                    selected = item.blendMode == mode,
                                    onClick = { onUpdate { it.copy(blendMode = mode) } },
                                    label = { Text(mode.label, fontSize = 11.sp) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                }
            }

            items(type.paramSpecs, key = { it.key }) { spec ->
                EffectParamControlRow(
                    spec = spec,
                    item = item,
                    onUpdate = onUpdate
                )
            }

            item(key = "actions_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onResetDefaults) {
                        Icon(Icons.Outlined.Refresh, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onCancel) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onApply,
                        shape = CircleShape,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Apply", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectParamControlRow(
    spec: EffectParamSpec,
    item: EffectStackItem,
    onUpdate: ((EffectStackItem) -> EffectStackItem) -> Unit
) {
    when (spec.kind) {
        EffectParamKind.SLIDER -> {
            LabeledEffectSlider(
                label = spec.label,
                value = item.param(spec.key).coerceIn(spec.min, spec.max),
                valueRange = spec.min..spec.max,
                unit = spec.unit,
                onChange = { v -> onUpdate { it.withParam(spec.key, v) } }
            )
        }
        EffectParamKind.CHOICE -> {
            val selectedIdx = item.intParam(spec.key).coerceIn(0, (spec.choices.size - 1).coerceAtLeast(0))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    spec.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(spec.choices) { idx, label ->
                        FilterChip(
                            selected = selectedIdx == idx,
                            onClick = { onUpdate { it.withParam(spec.key, idx.toFloat()) } },
                            label = { Text(label, fontSize = 11.sp) },
                            shape = CircleShape
                        )
                    }
                }
            }
        }
        EffectParamKind.TOGGLE -> {
            val checked = item.boolParam(spec.key)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(spec.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                Switch(
                    checked = checked,
                    onCheckedChange = { on -> onUpdate { it.withParam(spec.key, if (on) 1f else 0f) } }
                )
            }
        }
        EffectParamKind.COLOR_PRIMARY -> {
            ColorSwatchRow(
                label = spec.label,
                selectedHex = item.colorHex,
                onSelect = { hex -> onUpdate { it.copy(colorHex = hex) } }
            )
        }
        EffectParamKind.COLOR_SECONDARY -> {
            ColorSwatchRow(
                label = spec.label,
                selectedHex = item.secondaryColorHex,
                onSelect = { hex -> onUpdate { it.copy(secondaryColorHex = hex) } }
            )
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(effectColorPalette) { hex ->
                val isSelected = selectedHex == hex
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}

@Composable
private fun LabeledEffectSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    unit: String,
    onChange: (Float) -> Unit
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val readout = when (unit) {
        "°" -> "${((norm - 0.5f) * 360f).roundToInt()}°"
        "" -> String.format("%.2f", value)
        else -> "${(norm * 100f).roundToInt()}%"
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Text(
                text = readout,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onChange,
            valueRange = valueRange
        )
    }
}
