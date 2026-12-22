package com.example.ui.memories

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.data.db.MemoryEntity
import com.example.data.model.PhotoAdjustments
import com.example.data.model.SocialPlatform
import com.example.ui.MemoriesssViewModel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MemoriesssThemeSpec
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.abs

@Composable
fun MemoryDetailOverlay(
    memory: MemoryEntity,
    viewModel: MemoriesssViewModel,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val styleSpec = MemoriesssThemeSpec
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val assignedAlbumIds by viewModel.repository.observeAlbumIdsForMemory(memory.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var caption by remember(memory.id) { mutableStateOf(memory.caption) }
    var note by remember(memory.id) { mutableStateOf(memory.note) }
    var location by remember(memory.id) { mutableStateOf(memory.locationLabel) }
    var showOriginal by remember { mutableStateOf(false) }
    var showExif by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showZoomLightbox by remember { mutableStateOf(false) }

    val parsedAdjustments = remember(memory.adjustmentsJson) { PhotoAdjustments.fromJson(memory.adjustmentsJson) }
    val motionFrames = remember(parsedAdjustments.motionFramePaths) {
        parsedAdjustments.motionFramePaths.filter { File(it).exists() }
    }
    var playMotion by remember(memory.id, motionFrames.size) { mutableStateOf(motionFrames.size >= 2) }
    var motionIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(playMotion, motionFrames.size) {
        if (playMotion && motionFrames.size >= 2) {
            var idx = 0
            while (true) {
                motionIdx = idx % motionFrames.size
                idx++
                delay(180L)
            }
        }
    }

    val isVideo = memory.mediaType == "video" && File(memory.originalPath).exists()
    val exif = remember(memory.originalPath) { viewModel.repository.readExif(memory.originalPath) }
    val basePath = if (showOriginal && File(memory.originalPath).exists()) memory.originalPath else memory.editedPath
    val displayPath = if (!showOriginal && playMotion && motionFrames.size >= 2) {
        motionFrames[motionIdx.coerceIn(0, motionFrames.lastIndex)]
    } else basePath

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("detail_close_button")) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close detail")
                }
                Text(
                    text = memory.dateLabel.ifBlank { "Memory" },
                    style = MaterialTheme.typography.titleMedium
                )
                Row {
                    IconButton(onClick = { viewModel.toggleFavorite(memory) }) {
                        Icon(
                            imageVector = if (memory.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (memory.isFavorite) Color(0xFFE05772) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { showExif = !showExif }) {
                        Icon(Icons.Outlined.Info, contentDescription = "EXIF info")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete memory")
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isVideo) {
                    CinemaVideoPlayerCard(
                        videoPath = memory.originalPath,
                        aspectSummary = memory.aspectRatio,
                        cardCorner = styleSpec.cardCorner
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.exportVideoMemoryToGallery(memory) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("detail_export_video_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save MP4 to Movies")
                        }
                        FilledTonalButton(
                            onClick = { viewModel.repository.mediaStorage.shareVideo(memory.originalPath, memory.caption) },
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp).testTag("detail_share_video_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share video")
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(styleSpec.cardCorner))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { showZoomLightbox = true }
                    ) {
                        Image(
                            painter = rememberAsyncImagePainter(File(displayPath)),
                            contentDescription = memory.caption.ifBlank { "Instant memory photo" },
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (motionFrames.size >= 2) {
                            Surface(
                                onClick = { playMotion = !playMotion },
                                shape = CircleShape,
                                color = Color(0xFF18191E),
                                border = BorderStroke(1.dp, if (playMotion) Color(0xFF60D394) else Color(0xFF5A5F6D)),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (playMotion) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                        contentDescription = "Toggle Motioncore playback",
                                        tint = if (playMotion) Color(0xFF60D394) else Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (playMotion) "MOTIONCORE" else "LIVE OFF",
                                        color = Color.White,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { showZoomLightbox = true },
                                shape = CircleShape,
                                color = Color(0xFF18191E),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Outlined.ZoomIn, contentDescription = "Pinch zoom", tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Zoom", color = Color.White, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                onClick = { showOriginal = !showOriginal },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.inverseSurface,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = if (showOriginal) "Original" else "Edited",
                                    color = MaterialTheme.colorScheme.inverseOnSurface,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // Quick actions (M3 Expressive filled pills)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onDismiss()
                                viewModel.loadMemoryIntoStudio(memory)
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit in Studio")
                        }
                        FilledTonalButton(
                            onClick = { viewModel.repository.mediaStorage.sharePhoto(displayPath, memory.caption) },
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share")
                        }
                        FilledTonalButton(
                            onClick = { viewModel.exportMemoryToGallery(memory, original = showOriginal, frameless = false) },
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = "Export to Gallery")
                        }
                    }
                    FilledTonalButton(
                        onClick = { viewModel.exportMemoryToGallery(memory, original = false, frameless = true) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("detail_export_frameless_button")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export Without Frame (Full Photo)")
                    }
                    if (motionFrames.size >= 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.exportMotionMemoryToGallery(memory, asVideoClip = false) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("detail_export_motion_live_button")
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save MotionCore (Live)", maxLines = 1, softWrap = false)
                            }
                            FilledTonalButton(
                                onClick = { viewModel.exportMotionMemoryToGallery(memory, asVideoClip = true) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(0.8f)
                                    .height(48.dp)
                                    .testTag("detail_export_motion_clip_button")
                            ) {
                                Text("Clip (MP4)", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                // Direct Social Share row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(SocialPlatform.entries, key = { it.name }) { platform ->
                        Surface(
                            onClick = {
                                val targetPath = if (isVideo) memory.originalPath else displayPath
                                viewModel.shareToSocial(targetPath, memory.caption, platform)
                            },
                            shape = CircleShape,
                            tonalElevation = 0.dp,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.minimumInteractiveComponentSize().height(44.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(platform.label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                if (showExif) {
                    Card(
                        shape = RoundedCornerShape(styleSpec.cardCorner * 0.75f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("EXIF METADATA", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            ExifRow("Camera", exif.cameraModel)
                            ExifRow("Lens / Aperture", "${exif.focalLength}  ·  ${exif.aperture}")
                            ExifRow("Exposure", "${exif.shutterSpeed}  ·  ${exif.iso}")
                            ExifRow("Resolution", exif.dimensions)
                            ExifRow("File Size", exif.fileSize)
                            ExifRow("Captured", exif.dateTaken)
                        }
                    }
                }

                // Caption, Note, Location editor
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(80) },
                    label = { Text("Caption") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(400) },
                    label = { Text("Memory note") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it.take(60) },
                    label = { Text("Location label") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { viewModel.updateMemoryMeta(memory, caption, note, location) },
                    shape = RoundedCornerShape(styleSpec.chipCorner),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Save Caption & Notes")
                }

                // Albums assignment
                if (albums.isNotEmpty()) {
                    Text("ALBUMS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    albums.forEach { awm ->
                        val checked = awm.album.id in assignedAlbumIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { viewModel.toggleMemoryInAlbum(memory.id, awm.album.id, checked) }
                            )
                            Text(awm.album.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Delete this memory?") },
            text = { Text("Both the edited print and original backup will be removed from this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteMemory(memory)
                    },
                    shape = CircleShape
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showZoomLightbox) {
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        Dialog(
            onDismissRequest = { showZoomLightbox = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF07080A))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Image(
                    painter = rememberAsyncImagePainter(File(displayPath)),
                    contentDescription = "Zoomable memory photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val next = (scale * zoom).coerceIn(1f, 6f)
                                scale = next
                                offset = if (next > 1.02f) offset + pan else Offset.Zero
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.6f
                                    }
                                }
                            )
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = CircleShape, color = Color(0xFF18191E)) {
                        Text(
                            text = String.format(Locale.US, "%.1f×", scale),
                            color = Color.White,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    IconButton(
                        onClick = { showZoomLightbox = false },
                        modifier = Modifier.clip(CircleShape).background(Color(0xFF18191E))
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close zoom", tint = Color.White)
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1f, 2f, 4f, 6f).forEach { z ->
                        val active = abs(scale - z) < 0.25f
                        Surface(
                            onClick = {
                                scale = z
                                if (z <= 1f) offset = Offset.Zero
                            },
                            shape = CircleShape,
                            color = if (active) Color(0xFFE6A24C) else Color(0xFF18191E),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = "${z.toInt()}×",
                                color = if (active) Color.Black else Color.White,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaVideoPlayerCard(
    videoPath: String,
    aspectSummary: String,
    cardCorner: androidx.compose.ui.unit.Dp
) {
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var isPlaying by remember(videoPath) { mutableStateOf(true) }
    var positionMs by remember(videoPath) { mutableLongStateOf(0L) }
    var durationMs by remember(videoPath) { mutableLongStateOf(0L) }

    LaunchedEffect(videoViewRef, isPlaying) {
        val vv = videoViewRef ?: return@LaunchedEffect
        while (true) {
            runCatching {
                positionMs = vv.currentPosition.toLong()
                if (vv.duration > 0) durationMs = vv.duration.toLong()
                if (!vv.isPlaying && isPlaying && durationMs > 0 && positionMs >= durationMs - 150) {
                    isPlaying = false
                }
            }
            delay(250L)
        }
    }

    DisposableEffect(videoPath) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(cardCorner))
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    videoViewRef = this
                    setVideoURI(Uri.fromFile(File(videoPath)))
                    setOnPreparedListener { mp ->
                        mp.isLooping = true
                        durationMs = mp.duration.toLong()
                        start()
                        isPlaying = true
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.Center)
                .clickable {
                    val vv = videoViewRef ?: return@clickable
                    if (vv.isPlaying) {
                        vv.pause()
                        isPlaying = false
                    } else {
                        vv.start()
                        isPlaying = true
                    }
                }
        )

        Surface(
            shape = CircleShape,
            color = Color(0xFF18191E),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Outlined.Videocam, contentDescription = null, tint = Color(0xFFFF5A4F), modifier = Modifier.size(14.dp))
                Text(
                    text = aspectSummary.ifBlank { "CINEMA MP4" },
                    color = Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0xFF121318))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = {
                        val vv = videoViewRef ?: return@Surface
                        if (vv.isPlaying) {
                            vv.pause()
                            isPlaying = false
                        } else {
                            vv.start()
                            isPlaying = true
                        }
                    },
                    shape = CircleShape,
                    color = Color(0xFF2B2D35),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Box(Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (isPlaying) "Pause video" else "Play video",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    onClick = {
                        val vv = videoViewRef ?: return@Surface
                        vv.seekTo(0)
                        vv.start()
                        isPlaying = true
                    },
                    shape = CircleShape,
                    color = Color(0xFF2B2D35),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Box(Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Replay,
                            contentDescription = "Replay video",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            val posSec = (positionMs / 1000L).coerceAtLeast(0L)
            val durSec = (durationMs / 1000L).coerceAtLeast(0L)
            Text(
                text = String.format(Locale.US, "%d:%02d / %d:%02d", posSec / 60L, posSec % 60L, durSec / 60L, durSec % 60L),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun ExifRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}
