package com.example.ui.memories

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.data.db.MemoryEntity
import com.example.data.model.OverlaySticker
import com.example.data.model.PhotoAdjustments
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

val hookStickerPalette = listOf(
    "✨", "🌸", "☕", "🤍", "🎀", "🌙", "🍃", "📷", "💌", "☀️",
    "🫶", "⭐", "🌷", "🍓", "🦋", "🎞️", "💫", "🧸"
)

/**
 * Horizontal clothesline strip of floating instant photos hanging from a curved twine wire
 * with wooden/brass clothespin hooks, gentle breeze sway, and direct rename/sticker actions.
 */
@Composable
fun FloatingHooksStrip(
    memories: List<MemoryEntity>,
    onOpenMemory: (MemoryEntity) -> Unit,
    onRenameMemory: (MemoryEntity, String) -> Unit,
    onUpdateStickers: (MemoryEntity, List<OverlaySticker>) -> Unit,
    modifier: Modifier = Modifier
) {
    if (memories.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    var renamingMemory by remember { mutableStateOf<MemoryEntity?>(null) }
    var stickerMemory by remember { mutableStateOf<MemoryEntity?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "HANGING HOOK WALL",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = colors.primary
            )
            Text(
                text = "Drag to swing · tap icons to rename or sticker",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(colors.surfaceContainerHigh, colors.surfaceContainerLow)
                    )
                )
        ) {
            // Curved twine cord across the top of the hanging wall
            TwineWireLine(
                color = colors.outline,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(memories.take(12), key = { _, m -> "hook_${m.id}" }) { index, mem ->
                    HangingHookPhotoCard(
                        memory = mem,
                        phaseIndex = index,
                        cardWidth = 144.dp,
                        onOpen = { onOpenMemory(mem) },
                        onRenameClick = { renamingMemory = mem },
                        onStickerClick = { stickerMemory = mem }
                    )
                }
            }
        }
    }

    renamingMemory?.let { mem ->
        RenameHookPhotoDialog(
            memory = mem,
            onDismiss = { renamingMemory = null },
            onSave = { newName ->
                onRenameMemory(mem, newName)
                renamingMemory = null
            }
        )
    }

    stickerMemory?.let { mem ->
        HookStickerPickerDialog(
            memory = mem,
            onDismiss = { stickerMemory = null },
            onSave = { updated ->
                onUpdateStickers(mem, updated)
                stickerMemory = null
            }
        )
    }
}

/**
 * Full-page Hanging Hook Photo Wall layout displaying every memory suspended along
 * staggered twine rows with breeze physics, inline Rename pills, and Sticker customization.
 */
@Composable
fun FloatingHooksWall(
    memories: List<MemoryEntity>,
    bottomBarPadding: PaddingValues,
    onOpenMemory: (MemoryEntity) -> Unit,
    onRenameMemory: (MemoryEntity, String) -> Unit,
    onUpdateStickers: (MemoryEntity, List<OverlaySticker>) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var renamingMemory by remember { mutableStateOf<MemoryEntity?>(null) }
    var stickerMemory by remember { mutableStateOf<MemoryEntity?>(null) }
    val rows = remember(memories) { memories.chunked(2) }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 4.dp,
            bottom = bottomBarPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(rows, key = { idx, row -> "hook_row_${idx}_${row.first().id}" }) { rowIndex, rowItems ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(colors.surfaceContainerHigh, colors.surfaceContainerLow)
                        )
                    )
                    .padding(bottom = 16.dp)
            ) {
                TwineWireLine(
                    color = colors.outline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top
                ) {
                    rowItems.forEachIndexed { colIndex, mem ->
                        HangingHookPhotoCard(
                            memory = mem,
                            phaseIndex = rowIndex * 2 + colIndex,
                            cardWidth = 156.dp,
                            onOpen = { onOpenMemory(mem) },
                            onRenameClick = { renamingMemory = mem },
                            onStickerClick = { stickerMemory = mem }
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(Modifier.width(156.dp))
                    }
                }
            }
        }
    }

    renamingMemory?.let { mem ->
        RenameHookPhotoDialog(
            memory = mem,
            onDismiss = { renamingMemory = null },
            onSave = { newName ->
                onRenameMemory(mem, newName)
                renamingMemory = null
            }
        )
    }

    stickerMemory?.let { mem ->
        HookStickerPickerDialog(
            memory = mem,
            onDismiss = { stickerMemory = null },
            onSave = { updated ->
                onUpdateStickers(mem, updated)
                stickerMemory = null
            }
        )
    }
}

@Composable
private fun TwineWireLine(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val path = Path().apply {
            moveTo(0f, 12f)
            quadraticTo(w * 0.5f, 34f, w, 12f)
        }
        drawPath(
            path = path,
            color = color.copy(alpha = 0.72f),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
        // Small wall tack dots at both ends
        drawCircle(color = color, radius = 6f, center = Offset(8f, 12f))
        drawCircle(color = color, radius = 6f, center = Offset(w - 8f, 12f))
    }
}

@Composable
private fun HangingHookPhotoCard(
    memory: MemoryEntity,
    phaseIndex: Int,
    cardWidth: Dp,
    onOpen: () -> Unit,
    onRenameClick: () -> Unit,
    onStickerClick: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val adj = remember(memory.adjustmentsJson) { PhotoAdjustments.fromJson(memory.adjustmentsJson) }

    // Crisp staggered hanging tilt (0% idle GPU/CPU) + interactive horizontal drag swing!
    val baseTilt = remember(phaseIndex) {
        when (phaseIndex % 4) {
            0 -> -2.8f
            1 -> 2.4f
            2 -> -1.5f
            else -> 3.0f
        }
    }
    val pushAngle = remember { Animatable(0f) }

    Box(
        modifier = Modifier
            .width(cardWidth)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0.04f)
                rotationZ = baseTilt + pushAngle.value
            }
            .pointerInput(memory.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            pushAngle.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.38f, stiffness = 140f)
                            )
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val next = (pushAngle.value - dragAmount * 0.14f).coerceIn(-18f, 18f)
                        scope.launch { pushAngle.snapTo(next) }
                    }
                )
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Wooden/brass clothespin hook grabbing the twine
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFE3B982), Color(0xFFB8834B))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 12.dp, height = 3.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF6B4C2A))
                )
            }

            // Hanging Polaroid card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceContainerLowest,
                shadowElevation = 2.dp,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .fillMaxWidth()
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onOpen()
                    }
            ) {
                Column(modifier = Modifier.padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 9.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.95f)
                            .clip(RoundedCornerShape(9.dp))
                    ) {
                        val thumbReq = remember(memory.editedPath) {
                            ImageRequest.Builder(context)
                                .data(File(memory.editedPath))
                                .size(360)
                                .crossfade(false)
                                .build()
                        }
                        Image(
                            painter = rememberAsyncImagePainter(thumbReq),
                            contentDescription = memory.caption.ifBlank { "Hanging memory" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Render saved stickers right on top of the hanging Polaroid
                        adj.stickers.take(6).forEachIndexed { idx, st ->
                            Text(
                                text = st.content,
                                fontSize = 18.sp,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset(
                                        x = ((st.xFraction.coerceIn(0.05f, 0.82f)) * 112).dp,
                                        y = ((st.yFraction.coerceIn(0.05f, 0.78f)) * 108).dp
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = memory.caption.ifBlank { memory.dateLabel },
                        fontFamily = CaveatFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(5.dp))
                    // Quick inline action pills: Rename + Stickers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onRenameClick()
                            },
                            shape = CircleShape,
                            tonalElevation = 0.dp,
                            color = colors.primaryContainer,
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = "Rename photo",
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    "Name",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onPrimaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onStickerClick()
                            },
                            shape = CircleShape,
                            tonalElevation = 0.dp,
                            color = colors.secondaryContainer,
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.AddReaction,
                                    contentDescription = "Add sticker",
                                    tint = colors.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    if (adj.stickers.isNotEmpty()) "${adj.stickers.size}" else "Stick",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSecondaryContainer,
                                    maxLines = 1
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
private fun RenameHookPhotoDialog(
    memory: MemoryEntity,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember { mutableStateOf(memory.caption) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Rename Hanging Photo") },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(48) },
                label = { Text("Memory name / caption") },
                placeholder = { Text("Golden afternoon walk") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft.trim()) },
                shape = CircleShape
            ) { Text("Save Name") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun HookStickerPickerDialog(
    memory: MemoryEntity,
    onDismiss: () -> Unit,
    onSave: (List<OverlaySticker>) -> Unit
) {
    val view = LocalView.current
    val initialStickers = remember(memory.adjustmentsJson) {
        PhotoAdjustments.fromJson(memory.adjustmentsJson).stickers
    }
    var stickers by remember { mutableStateOf(initialStickers) }
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Add Stickers") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Tap stickers to decorate this hanging print (${stickers.size}/6).",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                if (stickers.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(stickers, key = { _, s -> s.id }) { idx, st ->
                            Surface(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    stickers = stickers.filterIndexed { i, _ -> i != idx }
                                },
                                shape = CircleShape,
                                color = colors.primaryContainer,
                                border = BorderStroke(1.dp, colors.primary)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(st.content, fontSize = 18.sp)
                                    Spacer(Modifier.width(4.dp))
                                    Text("×", color = colors.onPrimaryContainer, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                val chunked = remember { hookStickerPalette.chunked(6) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chunked.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            row.forEach { emoji ->
                                Surface(
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        val idx = stickers.size
                                        val nx = 0.08f + ((idx * 0.24f) % 0.68f)
                                        val ny = 0.08f + ((idx * 0.22f) % 0.62f)
                                        val next = OverlaySticker(
                                            id = UUID.randomUUID().toString(),
                                            content = emoji,
                                            xFraction = nx,
                                            yFraction = ny
                                        )
                                        stickers = (stickers + next).takeLast(6)
                                    },
                                    shape = CircleShape,
                                    color = colors.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, colors.outlineVariant),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(emoji, fontSize = 20.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(stickers) },
                shape = CircleShape
            ) { Text("Save Stickers") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
