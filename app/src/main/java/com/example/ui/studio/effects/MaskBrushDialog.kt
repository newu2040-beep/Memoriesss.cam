package com.example.ui.studio.effects

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoFixOff
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.MaskStroke
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Interactive brush/eraser masking dialog used by Background Blur (keep subject sharp)
 * and Double Exposure (erase second photo areas).
 */
@Composable
fun MaskBrushDialog(
    sourceBitmap: Bitmap,
    title: String,
    subtitle: String,
    paintLabel: String,
    initialStrokes: List<MaskStroke>,
    onDismiss: () -> Unit,
    onApply: (List<MaskStroke>) -> Unit
) {
    val strokes = remember { mutableStateListOf<MaskStroke>().apply { addAll(initialStrokes) } }
    var activePoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var isEraseMode by remember { mutableStateOf(false) }
    var brushRadius by remember { mutableFloatStateOf(0.08f) }
    val aspect = remember(sourceBitmap) {
        (sourceBitmap.width.toFloat() / sourceBitmap.height.coerceAtLeast(1)).coerceIn(0.45f, 2.2f)
    }
    val overlayColor = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close mask editor")
                    }
                }

                // Touch Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .aspectRatio(aspect)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black)
                            .pointerInput(isEraseMode, brushRadius) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        activePoints = listOf(nx to ny)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        activePoints = activePoints + (nx to ny)
                                    },
                                    onDragEnd = {
                                        if (activePoints.isNotEmpty()) {
                                            strokes.add(
                                                MaskStroke(
                                                    points = activePoints,
                                                    radius = brushRadius,
                                                    isErase = isEraseMode
                                                )
                                            )
                                        }
                                        activePoints = emptyList()
                                    },
                                    onDragCancel = { activePoints = emptyList() }
                                )
                            }
                    ) {
                        Image(
                            bitmap = sourceBitmap.asImageBitmap(),
                            contentDescription = "Mask painting canvas",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val ref = min(size.width, size.height)
                            fun drawOne(points: List<Pair<Float, Float>>, radius: Float, erase: Boolean) {
                                if (points.isEmpty()) return
                                val col = if (erase) Color(0x88EF4444) else overlayColor.copy(alpha = 0.45f)
                                val strokePx = (radius * ref * 2f).coerceAtLeast(10f)
                                if (points.size == 1) {
                                    drawCircle(
                                        color = col,
                                        radius = strokePx * 0.5f,
                                        center = Offset(points[0].first * size.width, points[0].second * size.height)
                                    )
                                } else {
                                    val p = Path().apply {
                                        moveTo(points[0].first * size.width, points[0].second * size.height)
                                        for (i in 1 until points.size) {
                                            lineTo(points[i].first * size.width, points[i].second * size.height)
                                        }
                                    }
                                    drawPath(
                                        path = p,
                                        color = col,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                            }
                            strokes.forEach { drawOne(it.points, it.radius, it.isErase) }
                            if (activePoints.isNotEmpty()) {
                                drawOne(activePoints, brushRadius, isEraseMode)
                            }
                        }
                    }
                }

                // Controls
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = !isEraseMode,
                                onClick = { isEraseMode = false },
                                label = { Text(paintLabel, fontWeight = FontWeight.SemiBold) },
                                leadingIcon = { Icon(Icons.Outlined.Brush, null, Modifier.size(16.dp)) },
                                shape = CircleShape
                            )
                            FilterChip(
                                selected = isEraseMode,
                                onClick = { isEraseMode = true },
                                label = { Text("Eraser", fontWeight = FontWeight.SemiBold) },
                                leadingIcon = { Icon(Icons.Outlined.AutoFixOff, null, Modifier.size(16.dp)) },
                                shape = CircleShape
                            )
                            Spacer(Modifier.weight(1f))
                            IconButton(
                                onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                                enabled = strokes.isNotEmpty()
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo stroke")
                            }
                            IconButton(
                                onClick = { strokes.clear() },
                                enabled = strokes.isNotEmpty()
                            ) {
                                Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear mask")
                            }
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Brush Size", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    "${(brushRadius * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = brushRadius,
                                onValueChange = { brushRadius = it },
                                valueRange = 0.02f..0.22f
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onApply(strokes.toList()) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("mask_apply_button")
                            ) {
                                Text("Apply Mask", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
