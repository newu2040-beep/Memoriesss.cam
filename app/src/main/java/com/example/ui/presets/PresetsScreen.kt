package com.example.ui.presets

import android.graphics.ColorMatrix as AndroidColorMatrix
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.db.CustomPresetEntity
import com.example.data.model.FilmFilterSpec
import com.example.data.model.FilterCategory
import com.example.data.model.LightLeakStyle
import com.example.data.model.PhotoAdjustments
import com.example.processing.FilmFilters
import com.example.processing.ImageProcessor
import com.example.processing.LutAndBreakdownEngine
import com.example.processing.LutExportFormat
import com.example.ui.AppTab
import com.example.ui.MemoriesssViewModel
import com.example.ui.components.ExpressiveGemShape
import com.example.ui.components.ExpressiveMorphChip
import com.example.ui.components.ExpressivePullToRefreshIndicator
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MemoriesssThemeSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class SampleSubject(val label: String, val drawableRes: Int) {
    WOMAN("Woman", R.drawable.img_sample_woman),
    MAN("Man", R.drawable.img_sample_man),
    CHILD("Child", R.drawable.img_sample_child),
    OBJECT("Object", R.drawable.img_sample_object),
    PLACES("Places", R.drawable.img_sample_places),
    NATURE("Nature", R.drawable.img_sample_nature),
    FAMILY("Family", R.drawable.img_sample_family),
    ANIMALS("Animals", R.drawable.img_sample_animals),
    ARCHITECTURE("Buildings", R.drawable.img_sample_architecture),
    SHOPS("Shops", R.drawable.img_sample_shops)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetsScreen(
    viewModel: MemoriesssViewModel,
    bottomBarPadding: PaddingValues
) {
    val styleSpec = MemoriesssThemeSpec
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val activeCameraFilter by viewModel.cameraFilterId.collectAsStateWithLifecycle()
    val customPresets by viewModel.customPresets.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf(FilterCategory.ALL) }
    var presetSearchQuery by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf(SampleSubject.WOMAN) }
    var showMixerDialog by remember { mutableStateOf(false) }
    var mixerInitialA by remember { mutableStateOf("kodak_gold") }
    var inspectedFilter by remember { mutableStateOf<Pair<FilmFilterSpec, PhotoAdjustments?>?>(null) }
    var presetToRename by remember { mutableStateOf<CustomPresetEntity?>(null) }
    var pendingLutExport by remember { mutableStateOf<Triple<LutExportFormat, FilmFilterSpec, PhotoAdjustments?>?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    val lutImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importLutFromUri(uri)
    }

    val lutExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val pending = pendingLutExport
        if (uri != null && pending != null) {
            val (fmt, spec, adj) = pending
            viewModel.exportLutToUri(uri, fmt, spec.name, spec, adj)
        }
        pendingLutExport = null
    }

    val filters = remember(selectedCategory, presetSearchQuery) {
        val base = FilmFilters.byCategory(selectedCategory)
        val q = presetSearchQuery.trim()
        if (q.isEmpty()) base
        else base.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.stockLabel.contains(q, ignoreCase = true) ||
                it.category.label.contains(q, ignoreCase = true) ||
                it.id.contains(q, ignoreCase = true)
        }
    }
    val filteredCustomPresets = remember(customPresets, presetSearchQuery) {
        val q = presetSearchQuery.trim()
        if (q.isEmpty()) customPresets
        else customPresets.filter { it.name.contains(q, ignoreCase = true) || it.filterId.contains(q, ignoreCase = true) }
    }
    val samplePainter = painterResource(selectedSubject.drawableRes)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                val headerGemShape = remember { ExpressiveGemShape(roundness = 0.22f) }
                Surface(
                    shape = headerGemShape,
                    color = colors.tertiaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${FilmFilters.all.size}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onTertiaryContainer
                        )
                    }
                }
                Column {
                    Text("Presets", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "${FilmFilters.all.size} stocks · ${customPresets.size} custom",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(
                    onClick = { lutImportLauncher.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(styleSpec.chipCorner),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("presets_import_lut_button")
                ) {
                    Icon(Icons.Outlined.FileOpen, contentDescription = "Import LUT", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("LUT", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = {
                        mixerInitialA = if (FilmFilters.all.any { it.id == activeCameraFilter }) activeCameraFilter else "kodak_gold"
                        showMixerDialog = true
                    },
                    shape = RoundedCornerShape(styleSpec.chipCorner),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("presets_mixer_button")
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Mix", maxLines = 1, softWrap = false)
                }
            }
        }

        // Sample Subject Preview Switcher (Woman / Man / Child / Object)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Text(
                    text = "PREVIEW ON",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(end = 2.dp)
                )
            }
            items(SampleSubject.entries) { subj ->
                val selected = selectedSubject == subj
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val tinyReq = remember(subj.drawableRes) {
                    coil.request.ImageRequest.Builder(ctx).data(subj.drawableRes).size(72).crossfade(false).build()
                }
                ExpressiveMorphChip(
                    selected = selected,
                    onClick = { selectedSubject = subj },
                    label = subj.label,
                    leadingContent = {
                        Image(
                            painter = coil.compose.rememberAsyncImagePainter(tinyReq),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                        )
                    },
                    modifier = Modifier.testTag("preset_subject_${subj.name.lowercase()}")
                )
            }
        }

        // Preset & Filter Search Bar
        OutlinedTextField(
            value = presetSearchQuery,
            onValueChange = { presetSearchQuery = it },
            placeholder = { Text("Search Fuji, Y2K, Kodak, LUTs, stocks…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.onSurfaceVariant)
            },
            trailingIcon = {
                if (presetSearchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { presetSearchQuery = "" },
                        modifier = Modifier.testTag("presets_search_clear")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear preset search")
                    }
                }
            },
            shape = RoundedCornerShape(styleSpec.chipCorner),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .testTag("presets_search_input")
        )

        // Category Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(FilterCategory.entries) { cat ->
                ExpressiveMorphChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = cat.label
                )
            }
        }

        // Live Filtered Sample Grid with M3 Expressive Pull-to-Refresh
        val pullRefreshState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            state = pullRefreshState,
            onRefresh = {
                if (!isRefreshing) {
                    scope.launch {
                        isRefreshing = true
                        viewModel.reloadImportedLuts()
                        delay(680L)
                        isRefreshing = false
                    }
                }
            },
            indicator = {
                ExpressivePullToRefreshIndicator(
                    state = pullRefreshState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 158.dp),
            contentPadding = PaddingValues(
                start = 18.dp, end = 18.dp, top = 8.dp,
                bottom = bottomBarPadding.calculateBottomPadding() + 24.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (filteredCustomPresets.isEmpty() && filters.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 20.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "No presets match \"$presetSearchQuery\"",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        FilledTonalButton(
                            onClick = {
                                presetSearchQuery = ""
                                selectedCategory = FilterCategory.ALL
                            },
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Show all ${FilmFilters.all.size} presets")
                        }
                    }
                }
            }
            if (filteredCustomPresets.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "YOUR CUSTOM & MIXED PRESETS",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = colors.primary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                }
                items(filteredCustomPresets, key = { "custom_${it.id}" }) { preset ->
                    val adj = remember(preset.adjustmentsJson) { PhotoAdjustments.fromJson(preset.adjustmentsJson) }
                    val cm = remember(adj) {
                        ColorMatrix(ImageProcessor.buildCombinedColorMatrix(adj).array)
                    }
                    val isActive = preset.filterId == activeCameraFilter
                    Card(
                        onClick = { viewModel.applyPresetToStudio(preset) },
                        shape = RoundedCornerShape(styleSpec.cardCorner * 0.8f),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .border(
                                width = if (isActive) 2.dp else styleSpec.cardBorderWidth,
                                color = if (isActive) colors.primary else colors.outlineVariant,
                                shape = RoundedCornerShape(styleSpec.cardCorner * 0.8f)
                            )
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(112.dp)
                            ) {
                                Image(
                                    painter = samplePainter,
                                    contentDescription = preset.name,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = ColorFilter.colorMatrix(cm),
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = colors.primary,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = when {
                                            adj.lutFilePath.isNotBlank() -> "3D LUT"
                                            adj.effectStack.isNotEmpty() -> "STACK · ${adj.effectStack.size} FX"
                                            preset.filterId.startsWith("mix:") -> "MIX"
                                            else -> "CUSTOM"
                                        },
                                        color = colors.onPrimary,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    onClick = { viewModel.deleteCustomPreset(preset) },
                                    shape = CircleShape,
                                    color = colors.inverseSurface,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Delete preset",
                                            tint = colors.inverseOnSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(preset.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = buildString {
                                        if (adj.lutFilePath.isNotBlank()) append("Real-Time 3D LUT · ${(adj.lutIntensity * 100).toInt()}%")
                                        else append(FilmFilters.byId(preset.filterId).name)
                                        if (adj.effectStack.isNotEmpty()) append(" · ${adj.effectStack.size} FX")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { presetToRename = preset }
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Rename ${preset.name}", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.duplicateCustomPreset(preset) }
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate ${preset.name}", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            inspectedFilter = FilmFilters.byId(preset.filterId).copy(name = preset.name) to adj
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Info, contentDescription = "Details & LUT for ${preset.name}", modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.applyPresetToCamera(preset) }
                                    ) {
                                        Icon(Icons.Outlined.CameraAlt, contentDescription = "Shoot with ${preset.name}", modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "FILM LIBRARY (${filters.size})",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }
            }

            items(filters, key = { it.id }) { spec ->
                val isActive = spec.id == activeCameraFilter
                val liveMatrix = remember(spec.id) { ColorMatrix(spec.colorMatrix) }
                Card(
                    onClick = {
                        viewModel.setCameraFilter(spec.id)
                        viewModel.emitMessage("Camera loaded with ${spec.name}")
                    },
                    shape = RoundedCornerShape(styleSpec.cardCorner * 0.8f),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) colors.primaryContainer
                        else colors.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .border(
                            width = if (isActive) 2.dp else styleSpec.cardBorderWidth,
                            color = if (isActive) colors.primary else colors.outlineVariant,
                            shape = RoundedCornerShape(styleSpec.cardCorner * 0.8f)
                        )
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp)
                        ) {
                            Image(
                                painter = samplePainter,
                                contentDescription = "${spec.name} preview on ${selectedSubject.label}",
                                contentScale = ContentScale.Crop,
                                colorFilter = ColorFilter.colorMatrix(liveMatrix),
                                modifier = Modifier.fillMaxSize()
                            )
                            if (spec.vignette > 0.1f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.radialGradient(
                                                listOf(Color.Transparent, Color.Black.copy(alpha = spec.vignette * 0.42f))
                                            )
                                        )
                                )
                            }
                            Surface(
                                color = colors.inverseSurface,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = spec.stockLabel,
                                    color = colors.inverseOnSurface,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (isActive) {
                                Surface(
                                    color = colors.primary,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = "Active",
                                            tint = colors.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    spec.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isActive) colors.onPrimaryContainer else colors.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = buildString {
                                        if (spec.grain > 0.15f) append("Grain · ")
                                        if (spec.fade > 0.12f) append("Fade · ")
                                        if (spec.lightLeak > 0.08f) append("Leak · ")
                                        append(spec.category.label)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isActive) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { inspectedFilter = spec to null },
                                    modifier = Modifier.testTag("filter_info_${spec.id}")
                                ) {
                                    Icon(Icons.Outlined.Info, contentDescription = "Details & copy code for ${spec.name}", modifier = Modifier.size(17.dp))
                                }
                                IconButton(
                                    onClick = {
                                        mixerInitialA = spec.id
                                        showMixerDialog = true
                                    }
                                ) {
                                    Icon(Icons.Outlined.Tune, contentDescription = "Tweak or mix ${spec.name}", modifier = Modifier.size(17.dp))
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.setCameraFilter(spec.id)
                                        viewModel.selectTab(AppTab.CAMERA)
                                    }
                                ) {
                                    Icon(Icons.Outlined.CameraAlt, contentDescription = "Shoot with ${spec.name}", modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    presetToRename?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { presetToRename = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Rename Preset") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(32) },
                    label = { Text("Preset name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameCustomPreset(target, newName)
                        presetToRename = null
                    },
                    enabled = newName.isNotBlank(),
                    shape = CircleShape
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { presetToRename = null }) { Text("Cancel") }
            }
        )
    }

    if (showMixerDialog) {
        PresetMixerDialog(
            initialFilterAId = mixerInitialA,
            sampleSubject = selectedSubject,
            onChangeSubject = { selectedSubject = it },
            onDismiss = { showMixerDialog = false },
            onSaveAndUse = { name, aId, bId, mix, bright, cont, sat, temp, fade, grain, vig, leakId ->
                viewModel.saveMixedPreset(
                    name = name,
                    filterAId = aId,
                    filterBId = bId,
                    mixRatio = mix,
                    brightness = bright,
                    contrast = cont,
                    saturation = sat,
                    temperature = temp,
                    fade = fade,
                    grain = grain,
                    vignette = vig,
                    lightLeakStyleId = leakId,
                    useInCameraImmediately = true
                )
                showMixerDialog = false
                viewModel.selectTab(AppTab.CAMERA)
            }
        )
    }

    inspectedFilter?.let { (spec, customAdj) ->
        val ctx = LocalContext.current
        FilterDetailsAndLutDialog(
            spec = spec,
            customAdj = customAdj,
            sampleSubject = selectedSubject,
            onDismiss = { inspectedFilter = null },
            onLoadOnCamera = {
                viewModel.setCameraFilter(spec.id, customAdj?.filterIntensity ?: 1f)
                inspectedFilter = null
                viewModel.selectTab(AppTab.CAMERA)
            },
            onMixAndTweak = {
                mixerInitialA = spec.id
                inspectedFilter = null
                showMixerDialog = true
            },
            onCopyMessage = { msg -> viewModel.emitMessage(msg) },
            onExportLut = { format ->
                pendingLutExport = Triple(format, spec, customAdj)
                val safeName = spec.id.replace(Regex("[^a-zA-Z0-9_]"), "_")
                lutExportLauncher.launch("memoriesss_${safeName}.${format.extension}")
            },
            onExportBreakdown = {
                val sampleBmp = BitmapFactory.decodeResource(ctx.resources, selectedSubject.drawableRes)
                viewModel.exportEditingBreakdownCard(
                    title = spec.name,
                    spec = spec,
                    adj = customAdj ?: PhotoAdjustments(filterId = spec.id, filterIntensity = 1f),
                    previewBitmap = sampleBmp,
                    shareAfter = false
                )
            }
        )
    }
}

@Composable
private fun FilterDetailsAndLutDialog(
    spec: FilmFilterSpec,
    customAdj: PhotoAdjustments?,
    sampleSubject: SampleSubject,
    onDismiss: () -> Unit,
    onLoadOnCamera: () -> Unit,
    onMixAndTweak: () -> Unit,
    onCopyMessage: (String) -> Unit,
    onExportLut: (LutExportFormat) -> Unit,
    onExportBreakdown: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var showOriginal by remember { mutableStateOf(false) }

    val activeMatrix = remember(spec.id, customAdj) {
        if (customAdj != null) ColorMatrix(ImageProcessor.buildCombinedColorMatrix(customAdj).array)
        else ColorMatrix(spec.colorMatrix)
    }
    val recipeCode = remember(spec.id, customAdj) {
        LutAndBreakdownEngine.buildCopyableFilterCode(spec, customAdj, spec.name)
    }
    val matrixSummary = remember(activeMatrix) {
        (0 until 15).step(5).joinToString("\n") { row ->
            (0..4).joinToString("  ") { col ->
                String.format(java.util.Locale.US, "%6.2f", activeMatrix.values[row + col])
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 20.dp)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spec.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${spec.stockLabel} · ${spec.category.label}${if (spec.skinSafe) " · Skin-Safe" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close details")
                    }
                }

                // Live Before/After Preview Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(sampleSubject.drawableRes),
                        contentDescription = spec.name,
                        contentScale = ContentScale.Crop,
                        colorFilter = if (showOriginal) null else ColorFilter.colorMatrix(activeMatrix),
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        onClick = { showOriginal = !showOriginal },
                        shape = CircleShape,
                        color = colors.inverseSurface,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = if (showOriginal) "Showing Original" else "Tap to Compare",
                            color = colors.inverseOnSurface,
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Detailed Technical Parameter Breakdown
                Text("EMULSION & OPTICAL DETAILS", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = colors.onSurfaceVariant)
                val stats = listOf(
                    "Fade" to "${(spec.fade * 100).roundToInt()}%",
                    "Grain" to "${(spec.grain * 100).roundToInt()}%",
                    "Vignette" to "${(spec.vignette * 100).roundToInt()}%",
                    "Soft Glow" to "${(spec.softGlow * 100).roundToInt()}%",
                    "Light Leak" to "${(spec.lightLeak * 100).roundToInt()}%",
                    "Clarity" to "${(spec.clarityBoost * 100).roundToInt()}%",
                    "Vibrance" to "${(spec.vibranceBoost * 100).roundToInt()}%",
                    "Warm Split" to "${(spec.splitWarmthBoost * 100).roundToInt()}%",
                    "Cool Split" to "${(spec.splitCoolBoost * 100).roundToInt()}%",
                    "Crush Blk" to "${(spec.crushedBlacks * 100).roundToInt()}%"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(stats) { (label, valStr) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceContainerHigh,
                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(label, fontSize = 9.5.sp, color = colors.onSurfaceVariant, maxLines = 1)
                                Text(valStr, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = colors.primary)
                            }
                        }
                    }
                }

                // Color Matrix Code Box + Copy Full Recipe Code
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("4×5 COLOR MATRIX & CODE", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, color = colors.primary, fontWeight = FontWeight.Bold)
                            Surface(
                                onClick = {
                                    clipboard.setText(AnnotatedString(recipeCode))
                                    onCopyMessage("Copied full ${spec.name} filter code & recipe!")
                                },
                                shape = CircleShape,
                                color = colors.primary
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy Code", color = colors.onPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text(
                            text = matrixSummary,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = colors.onSurface,
                            lineHeight = 14.sp
                        )
                    }
                }

                // Multi-Format LUT Export Chips
                Text("EXPORT LUT FORMAT", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = colors.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LutExportFormat.entries) { fmt ->
                        FilledTonalButton(
                            onClick = { onExportLut(fmt) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(fmt.label, fontSize = 11.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }

                // Editing Breakdown Photo Export
                OutlinedButton(
                    onClick = onExportBreakdown,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export Detailed Breakdown Card Photo", fontWeight = FontWeight.SemiBold)
                }

                // Primary Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onMixAndTweak,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mix")
                    }
                    Button(
                        onClick = onLoadOnCamera,
                        shape = CircleShape,
                        modifier = Modifier.weight(1.4f).height(48.dp)
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Use on Camera")
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetMixerDialog(
    initialFilterAId: String,
    sampleSubject: SampleSubject,
    onChangeSubject: (SampleSubject) -> Unit,
    onDismiss: () -> Unit,
    onSaveAndUse: (
        name: String,
        filterAId: String,
        filterBId: String,
        mixRatio: Float,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        temperature: Float,
        fade: Float,
        grain: Float,
        vignette: Float,
        lightLeakStyleId: String
    ) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var presetName by remember { mutableStateOf("") }
    var filterAId by remember { mutableStateOf(initialFilterAId) }
    var filterBId by remember { mutableStateOf("portra") }
    var mixRatio by remember { mutableFloatStateOf(0.5f) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(0f) }
    var temperature by remember { mutableFloatStateOf(0f) }
    var fade by remember { mutableFloatStateOf(0f) }
    var grain by remember { mutableFloatStateOf(0.1f) }
    var vignette by remember { mutableFloatStateOf(0.1f) }
    var lightLeakId by remember { mutableStateOf(LightLeakStyle.NONE.id) }

    val mixFilterId = remember(filterAId, filterBId, mixRatio) {
        if (mixRatio <= 0.01f) filterAId
        else if (mixRatio >= 0.99f) filterBId
        else FilmFilters.makeMixId(filterAId, filterBId, mixRatio)
    }
    val previewAdj = remember(mixFilterId, brightness, contrast, saturation, temperature, fade, grain, vignette, lightLeakId) {
        PhotoAdjustments(
            filterId = mixFilterId,
            filterIntensity = 1f,
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            temperature = temperature,
            fade = fade,
            grain = grain,
            vignette = vignette,
            lightLeakStyleId = lightLeakId
        )
    }
    val previewColorFilter = remember(previewAdj) {
        val mat: AndroidColorMatrix = ImageProcessor.buildCombinedColorMatrix(previewAdj)
        ColorFilter.colorMatrix(ColorMatrix(mat.array))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 20.dp)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Filter Mixer & Studio", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Blend two films & tune manually",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close mixer")
                    }
                }

                // Live Preview Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(sampleSubject.drawableRes),
                        contentDescription = "Mixed preset preview",
                        contentScale = ContentScale.Crop,
                        colorFilter = previewColorFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (vignette > 0.05f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = vignette * 0.55f))
                                    )
                                )
                        )
                    }
                    if (lightLeakId != LightLeakStyle.NONE.id) {
                        val leakColor = Color(LightLeakStyle.fromId(lightLeakId).previewHex)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            leakColor.copy(alpha = 0.34f),
                                            leakColor.copy(alpha = 0.12f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                    // Subject switch pill row inside bottom of preview
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(8.dp)
                    ) {
                        SampleSubject.entries.forEach { subj ->
                            val sel = subj == sampleSubject
                            Surface(
                                onClick = { onChangeSubject(subj) },
                                shape = CircleShape,
                                color = if (sel) colors.primary else colors.inverseSurface,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = subj.label,
                                    color = if (sel) colors.onPrimary else colors.inverseOnSurface,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Filter A picker
                Text("FILTER A · ${FilmFilters.byId(filterAId).name}", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FilmFilters.all, key = { "a_${it.id}" }) { f ->
                        FilterChip(
                            selected = filterAId == f.id,
                            onClick = { filterAId = f.id },
                            shape = CircleShape,
                            label = { Text(f.name, fontSize = 11.sp) }
                        )
                    }
                }

                // Filter B picker
                Text("FILTER B · ${FilmFilters.byId(filterBId).name}", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FilmFilters.all, key = { "b_${it.id}" }) { f ->
                        FilterChip(
                            selected = filterBId == f.id,
                            onClick = { filterBId = f.id },
                            shape = CircleShape,
                            label = { Text(f.name, fontSize = 11.sp) }
                        )
                    }
                }

                MixerSliderRow("Blend A↔B", "${(mixRatio * 100).roundToInt()}%", mixRatio, 0f..1f) { mixRatio = it }
                MixerSliderRow("Brightness", "${(brightness * 100).roundToInt()}", brightness, -0.6f..0.6f) { brightness = it }
                MixerSliderRow("Contrast", "${(contrast * 100).roundToInt()}", contrast, -0.6f..0.6f) { contrast = it }
                MixerSliderRow("Saturation", "${(saturation * 100).roundToInt()}", saturation, -1f..0.8f) { saturation = it }
                MixerSliderRow("Warmth", "${(temperature * 100).roundToInt()}", temperature, -1f..1f) { temperature = it }
                MixerSliderRow("Fade", "${(fade * 100).roundToInt()}%", fade, 0f..0.6f) { fade = it }
                MixerSliderRow("Grain", "${(grain * 100).roundToInt()}%", grain, 0f..0.8f) { grain = it }
                MixerSliderRow("Vignette", "${(vignette * 100).roundToInt()}%", vignette, 0f..0.8f) { vignette = it }

                Text("LIGHT LEAK OVERLAY (${LightLeakStyle.entries.size - 1})", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LightLeakStyle.entries) { leak ->
                        FilterChip(
                            selected = lightLeakId == leak.id,
                            onClick = { lightLeakId = leak.id },
                            shape = CircleShape,
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(if (leak == LightLeakStyle.NONE) Color.Transparent else Color(leak.previewHex))
                                        .border(1.dp, colors.outline, CircleShape)
                                )
                            },
                            label = { Text(leak.label, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it.take(28) },
                    label = { Text("Custom preset name") },
                    placeholder = { Text("${FilmFilters.byId(filterAId).name} Mix") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSaveAndUse(
                                presetName.ifBlank { "${FilmFilters.byId(filterAId).name} × ${FilmFilters.byId(filterBId).name}".take(26) },
                                filterAId, filterBId, mixRatio,
                                brightness, contrast, saturation, temperature, fade, grain, vignette, lightLeakId
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1.7f).height(50.dp).testTag("mixer_save_use_button")
                    ) { Text("Save & Use in Camera", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun MixerSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(80.dp))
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
