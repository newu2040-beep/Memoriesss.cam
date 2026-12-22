package com.example.ui.memories

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.R
import com.example.data.db.AlbumWithMemories
import com.example.data.db.MemoryEntity
import com.example.data.media.formatStorageSize
import com.example.data.model.GalleryLayoutMode
import com.example.data.model.MemorySortOption
import com.example.processing.CollageTemplate
import com.example.ui.AppTab
import com.example.ui.MemoriesssViewModel
import com.example.ui.components.ExpressiveCloverShape
import com.example.ui.components.ExpressiveLoadingOrb
import com.example.ui.components.ExpressivePullToRefreshIndicator
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MemoriesssMotion
import com.example.ui.theme.MemoriesssThemeSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

private enum class GallerySection(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    RECENT("Recent"),
    ALBUMS("Albums")
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MemoriesScreen(
    viewModel: MemoriesssViewModel,
    bottomBarPadding: PaddingValues
) {
    val styleSpec = MemoriesssThemeSpec
    val scope = rememberCoroutineScope()
    val allMemories by viewModel.allMemories.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val challengeLogs by viewModel.challengeLogs.collectAsStateWithLifecycle()
    val storageSnapshot by viewModel.storageSnapshot.collectAsStateWithLifecycle()

    var section by remember { mutableStateOf(GallerySection.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(MemorySortOption.NEWEST) }
    var showSortMenu by remember { mutableStateOf(false) }
    var layoutMode by remember { mutableStateOf(GalleryLayoutMode.GRID) }
    var selectedAlbumId by remember { mutableStateOf<Long?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    // Multi-select mode
    var multiSelectIds by remember { mutableStateOf(setOf<Long>()) }
    val isMultiSelecting = multiSelectIds.isNotEmpty()

    // Dialogs
    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var showCollageDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.importPhotoFromUri(it) }
    }

    val filteredMemories = remember(allMemories, section, searchQuery, sortOption, selectedAlbumId, albums) {
        val base = when {
            selectedAlbumId != null -> albums.find { it.album.id == selectedAlbumId }?.memories.orEmpty()
            section == GallerySection.FAVORITES -> allMemories.filter { it.isFavorite }
            section == GallerySection.RECENT -> allMemories.take(16)
            else -> allMemories
        }
        val searched = if (searchQuery.isBlank()) base else base.filter {
            it.caption.contains(searchQuery, ignoreCase = true) ||
                it.note.contains(searchQuery, ignoreCase = true) ||
                it.locationLabel.contains(searchQuery, ignoreCase = true) ||
                it.filterId.contains(searchQuery, ignoreCase = true) ||
                it.dateLabel.contains(searchQuery, ignoreCase = true)
        }
        when (sortOption) {
            MemorySortOption.NEWEST -> searched.sortedByDescending { it.timestamp }
            MemorySortOption.OLDEST -> searched.sortedBy { it.timestamp }
            MemorySortOption.CAPTION_AZ -> searched.sortedBy { it.caption.ifBlank { "zzz" }.lowercase() }
            MemorySortOption.FAVORITES_FIRST -> searched.sortedWith(compareByDescending<MemoryEntity> { it.isFavorite }.thenByDescending { it.timestamp })
        }
    }

    val memoryOfTheDay = remember(allMemories) {
        if (allMemories.isEmpty()) null
        else {
            val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            allMemories[day % allMemories.size]
        }
    }

    val challengeCompletedToday = remember(challengeLogs) {
        challengeLogs.any { it.dayKey == viewModel.todayChallenge.dayKey }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Contextual Top Bar or Multi-select Bar
        if (isMultiSelecting) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { multiSelectIds = emptySet() }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cancel selection")
                        }
                        Text(
                            text = "${multiSelectIds.size} selected",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showCollageDialog = true },
                            enabled = multiSelectIds.size >= 2
                        ) {
                            Icon(Icons.Outlined.AutoAwesomeMosaic, contentDescription = "Make collage or contact sheet")
                        }
                        IconButton(
                            onClick = {
                                val paths = allMemories.filter { it.id in multiSelectIds }.map { it.editedPath }
                                viewModel.repository.mediaStorage.shareMultiplePhotos(paths)
                            }
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share selected")
                        }
                        IconButton(
                            onClick = {
                                val toDelete = allMemories.filter { it.id in multiSelectIds }
                                viewModel.deleteMemories(toDelete)
                                multiSelectIds = emptySet()
                            }
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete selected")
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = ExpressiveCloverShape(lobes = 4, waveDepth = 0.12f),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${allMemories.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (selectedAlbumId != null) {
                                albums.find { it.album.id == selectedAlbumId }?.album?.name ?: "Album"
                            } else "Memories",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${allMemories.size} local · ${formatStorageSize(storageSnapshot.appTotalBytes)} used · ${formatStorageSize(storageSnapshot.deviceAvailableBytes)} free",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedAlbumId != null) {
                        IconButton(onClick = { selectedAlbumId = null }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close album")
                        }
                    }
                    IconButton(onClick = { showSearch = !showSearch }, modifier = Modifier.testTag("memories_search_toggle")) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search memories")
                    }
                    Box {
                        IconButton(onClick = { showSortMenu = true }, modifier = Modifier.testTag("memories_sort_button")) {
                            Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sort memories")
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            MemorySortOption.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt.label) },
                                    onClick = {
                                        sortOption = opt
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            layoutMode = when (layoutMode) {
                                GalleryLayoutMode.GRID -> GalleryLayoutMode.HOOKS
                                GalleryLayoutMode.HOOKS -> GalleryLayoutMode.TIMELINE
                                GalleryLayoutMode.TIMELINE -> GalleryLayoutMode.GRID
                            }
                        },
                        modifier = Modifier.testTag("memories_layout_toggle")
                    ) {
                        Icon(
                            when (layoutMode) {
                                GalleryLayoutMode.GRID -> Icons.Outlined.PushPin
                                GalleryLayoutMode.HOOKS -> Icons.Outlined.ViewAgenda
                                GalleryLayoutMode.TIMELINE -> Icons.Outlined.GridView
                            },
                            contentDescription = "Cycle grid, hanging hooks, or timeline"
                        )
                    }
                }
            }
        }

        // Expandable search bar
        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search captions, notes, places, film…") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                shape = RoundedCornerShape(styleSpec.chipCorner),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        // Filter chips bar
        if (selectedAlbumId == null) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(GallerySection.entries) { sec ->
                    FilterChip(
                        selected = section == sec,
                        shape = CircleShape,
                        onClick = { section = sec },
                        label = { Text(sec.label) },
                        modifier = Modifier.testTag("memories_tab_${sec.name.lowercase()}")
                    )
                }
                item {
                    FilterChip(
                        selected = layoutMode == GalleryLayoutMode.HOOKS,
                        shape = CircleShape,
                        onClick = {
                            layoutMode = if (layoutMode == GalleryLayoutMode.HOOKS) GalleryLayoutMode.GRID else GalleryLayoutMode.HOOKS
                        },
                        label = { Text("Hooks") },
                        leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("memories_hooks_chip")
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        shape = CircleShape,
                        onClick = { showCreateAlbumDialog = true },
                        label = { Text("New Album") },
                        leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                if (allMemories.size >= 2) {
                    item {
                        FilterChip(
                            selected = false,
                            shape = CircleShape,
                            onClick = {
                                if (multiSelectIds.size < 2) {
                                    multiSelectIds = allMemories.take(4).map { it.id }.toSet()
                                }
                                showCollageDialog = true
                            },
                            label = { Text("Collage") },
                            leadingIcon = { Icon(Icons.Outlined.AutoAwesomeMosaic, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }

        // Pull-to-refresh wrapping all gallery content with M3 Expressive morphing indicator
        val pullRefreshState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            state = pullRefreshState,
            onRefresh = {
                if (!isRefreshing) {
                    scope.launch {
                        isRefreshing = true
                        viewModel.refreshStorageSnapshot(notify = false)
                        delay(760L)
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
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
        if (isRefreshing && filteredMemories.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveLoadingOrb(size = 64.dp)
                    Text(
                        text = "Refreshing local vault…",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (section == GallerySection.ALBUMS && selectedAlbumId == null) {
            if (albums.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomBarPadding.calculateBottomPadding(), start = 28.dp, end = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("Create your first collection", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Group trips, film rolls, café mornings, or seasons into custom albums.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { showCreateAlbumDialog = true },
                            shape = RoundedCornerShape(styleSpec.chipCorner)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create Album")
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    contentPadding = PaddingValues(
                        start = 20.dp, end = 20.dp, top = 8.dp,
                        bottom = bottomBarPadding.calculateBottomPadding() + 24.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(albums, key = { it.album.id }) { awm ->
                        AlbumCard(
                            albumWithMemories = awm,
                            onClick = { selectedAlbumId = awm.album.id },
                            onDelete = { viewModel.deleteAlbum(awm.album) }
                        )
                    }
                }
            }
        } else if (filteredMemories.isEmpty()) {
            // Inviting empty state with generated gouache illustration
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 24.dp, end = 24.dp, top = 8.dp,
                    bottom = bottomBarPadding.calculateBottomPadding() + 28.dp
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    DailyChallengeBanner(
                        title = viewModel.todayChallenge.title,
                        description = viewModel.todayChallenge.description,
                        tag = viewModel.todayChallenge.tag,
                        completed = challengeCompletedToday,
                        onStart = { viewModel.startChallengeCapture() }
                    )
                    Spacer(Modifier.height(22.dp))
                    Image(
                        painter = painterResource(R.drawable.img_empty_memories),
                        contentDescription = "Blank instant prints on linen desk",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(styleSpec.cardCorner + 4.dp))
                    )
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) "No matching memories" else stringResource(R.string.memories_empty_title),
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) "Try a different keyword or clear the search." else stringResource(R.string.memories_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { viewModel.selectTab(AppTab.CAMERA) },
                            shape = RoundedCornerShape(styleSpec.chipCorner),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Camera")
                        }
                        FilledTonalButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(styleSpec.chipCorner),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Import")
                        }
                    }
                }
            }
        } else if (layoutMode == GalleryLayoutMode.HOOKS) {
            FloatingHooksWall(
                memories = filteredMemories,
                bottomBarPadding = bottomBarPadding,
                onOpenMemory = { viewModel.openMemoryDetail(it.id) },
                onRenameMemory = { mem, name -> viewModel.renameMemory(mem, name) },
                onUpdateStickers = { mem, stickers -> viewModel.updateMemoryStickers(mem, stickers) }
            )
        } else if (layoutMode == GalleryLayoutMode.GRID) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, top = 6.dp,
                    bottom = bottomBarPadding.calculateBottomPadding() + 24.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (section == GallerySection.ALL && selectedAlbumId == null && searchQuery.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DailyChallengeBanner(
                                title = viewModel.todayChallenge.title,
                                description = viewModel.todayChallenge.description,
                                tag = viewModel.todayChallenge.tag,
                                completed = challengeCompletedToday,
                                onStart = { viewModel.startChallengeCapture() }
                            )
                            FloatingHooksStrip(
                                memories = allMemories,
                                onOpenMemory = { viewModel.openMemoryDetail(it.id) },
                                onRenameMemory = { mem, name -> viewModel.renameMemory(mem, name) },
                                onUpdateStickers = { mem, stickers -> viewModel.updateMemoryStickers(mem, stickers) }
                            )
                            memoryOfTheDay?.let { motd ->
                                MemoryOfTheDayCard(
                                    memory = motd,
                                    onClick = { viewModel.openMemoryDetail(motd.id) }
                                )
                            }
                        }
                    }
                }

                items(filteredMemories, key = { it.id }) { mem ->
                    val selected = mem.id in multiSelectIds
                    MemoryGridCard(
                        memory = mem,
                        isSelected = selected,
                        onClick = {
                            if (isMultiSelecting) {
                                multiSelectIds = if (selected) multiSelectIds - mem.id else multiSelectIds + mem.id
                            } else {
                                viewModel.openMemoryDetail(mem.id)
                            }
                        },
                        onLongClick = {
                            multiSelectIds = if (selected) multiSelectIds - mem.id else multiSelectIds + mem.id
                        },
                        onToggleFavorite = { viewModel.toggleFavorite(mem) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = MemoriesssMotion.effectsDefault(),
                            placementSpec = MemoriesssMotion.SlideSpring,
                            fadeOutSpec = MemoriesssMotion.effectsFast()
                        )
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 18.dp, end = 18.dp, top = 6.dp,
                    bottom = bottomBarPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredMemories, key = { it.id }) { mem ->
                    val selected = mem.id in multiSelectIds
                    MemoryTimelineCard(
                        memory = mem,
                        isSelected = selected,
                        onClick = {
                            if (isMultiSelecting) {
                                multiSelectIds = if (selected) multiSelectIds - mem.id else multiSelectIds + mem.id
                            } else {
                                viewModel.openMemoryDetail(mem.id)
                            }
                        },
                        onLongClick = {
                            multiSelectIds = if (selected) multiSelectIds - mem.id else multiSelectIds + mem.id
                        },
                        onToggleFavorite = { viewModel.toggleFavorite(mem) }
                    )
                }
            }
        }
        } // end PullToRefreshBox
    }

    if (showCreateAlbumDialog) {
        CreateAlbumDialog(
            onDismiss = { showCreateAlbumDialog = false },
            onCreate = { name, desc ->
                viewModel.createAlbum(name, desc)
                showCreateAlbumDialog = false
                section = GallerySection.ALBUMS
            }
        )
    }

    if (showCollageDialog) {
        CollagePickerDialog(
            selectedCount = multiSelectIds.size,
            onDismiss = { showCollageDialog = false },
            onGenerate = { template, title ->
                val chosen = allMemories.filter { it.id in multiSelectIds }
                viewModel.createCollage(chosen, template, title)
                showCollageDialog = false
                multiSelectIds = emptySet()
            }
        )
    }
}

@Composable
private fun DailyChallengeBanner(
    title: String,
    description: String,
    tag: String,
    completed: Boolean,
    onStart: () -> Unit
) {
    val styleSpec = MemoriesssThemeSpec
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp)
            .clip(RoundedCornerShape(styleSpec.cardCorner))
            .clickable { onStart() }
            .testTag("daily_challenge_banner")
    ) {
        Image(
            painter = painterResource(R.drawable.img_challenge_banner),
            contentDescription = "Daily photo challenge banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF231D18).copy(alpha = 0.80f),
                            Color(0xFF231D18).copy(alpha = 0.42f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (completed) "DAILY CHALLENGE · COMPLETED" else "DAILY CHALLENGE · $tag",
                color = Color(0xFFF6C683),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                letterSpacing = 0.9.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(0.76f)
            )
        }
    }
}

@Composable
private fun MemoryOfTheDayCard(memory: MemoryEntity, onClick: () -> Unit) {
    val context = LocalContext.current
    val styleSpec = MemoriesssThemeSpec
    val thumbReq = remember(memory.editedPath) {
        ImageRequest.Builder(context).data(File(memory.editedPath)).size(240).crossfade(false).build()
    }
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(styleSpec.cardCorner),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = rememberAsyncImagePainter(thumbReq),
                contentDescription = "Memory of the day",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(styleSpec.cardCorner * 0.55f))
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MEMORY OF THE DAY",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.8.sp
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = memory.caption.ifBlank { "Captured moment" },
                    fontFamily = CaveatFontFamily,
                    fontSize = 22.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(memory.dateLabel, memory.locationLabel).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MemoryGridCard(
    memory: MemoryEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val styleSpec = MemoriesssThemeSpec
    val thumbReq = remember(memory.editedPath) {
        ImageRequest.Builder(context).data(File(memory.editedPath)).size(420).crossfade(false).build()
    }
    Card(
        shape = RoundedCornerShape(styleSpec.cardCorner * 0.72f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.5.dp else styleSpec.cardBorderWidth,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(styleSpec.cardCorner * 0.72f)
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("memory_card_${memory.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.86f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Image(
                    painter = rememberAsyncImagePainter(thumbReq),
                    contentDescription = memory.caption.ifBlank { "Instant memory" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(24.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape)
                    )
                }
                if (memory.mediaType == "video") {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.inverseSurface,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.PlayArrow,
                                contentDescription = "Video clip",
                                tint = Color(0xFFFF5A4F),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = memory.aspectRatio.ifBlank { "VIDEO" },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = if (memory.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (memory.isFavorite) Color(0xFFE05772) else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = memory.caption.ifBlank { memory.dateLabel.ifBlank { "Untitled print" } },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = memory.filterId.replace("_", " ").uppercase(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MemoryTimelineCard(
    memory: MemoryEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val styleSpec = MemoriesssThemeSpec
    val thumbReq = remember(memory.editedPath) {
        ImageRequest.Builder(context).data(File(memory.editedPath)).size(720).crossfade(false).build()
    }
    Card(
        shape = RoundedCornerShape(styleSpec.cardCorner),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.5.dp else styleSpec.cardBorderWidth,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(styleSpec.cardCorner)
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            ) {
                Image(
                    painter = rememberAsyncImagePainter(thumbReq),
                    contentDescription = memory.caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (memory.mediaType == "video") {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.inverseSurface,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Videocam,
                                contentDescription = "Video clip",
                                tint = Color(0xFFFF5A4F),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "CINEMA · ${memory.aspectRatio.ifBlank { "MP4" }}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = if (memory.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (memory.isFavorite) Color(0xFFE05772) else Color.White
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = memory.caption.ifBlank { "Instant print" },
                        fontFamily = CaveatFontFamily,
                        fontSize = 23.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOf(memory.dateLabel, memory.locationLabel).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = memory.exifSummary.ifBlank { memory.filterId.replace("_", " ").uppercase() },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun AlbumCard(
    albumWithMemories: AlbumWithMemories,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val styleSpec = MemoriesssThemeSpec
    val cover = albumWithMemories.memories.firstOrNull()?.editedPath
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(styleSpec.cardCorner * 0.8f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .border(styleSpec.cardBorderWidth, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(styleSpec.cardCorner * 0.8f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (cover != null && File(cover).exists()) {
                    val coverReq = remember(cover) {
                        ImageRequest.Builder(context).data(File(cover)).size(400).crossfade(false).build()
                    }
                    Image(
                        painter = rememberAsyncImagePainter(coverReq),
                        contentDescription = albumWithMemories.album.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.align(Alignment.TopEnd)) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete album", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(albumWithMemories.album.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(
                    "${albumWithMemories.memories.size} photo${if (albumWithMemories.memories.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CreateAlbumDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("New Collection") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Album name") },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (optional)") },
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, desc) },
                shape = CircleShape,
                enabled = name.isNotBlank()
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CollagePickerDialog(
    selectedCount: Int,
    onDismiss: () -> Unit,
    onGenerate: (CollageTemplate, String) -> Unit
) {
    var chosen by remember { mutableStateOf(CollageTemplate.SCRAPBOOK) }
    var title by remember { mutableStateOf("Weekend Roll") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Create Collage ($selectedCount photos)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                CollageTemplate.entries.forEach { tpl ->
                    val selected = tpl == chosen
                    Surface(
                        onClick = { chosen = tpl },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = androidx.compose.foundation.BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(tpl.label, style = MaterialTheme.typography.titleSmall)
                            Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onGenerate(chosen, title) },
                shape = CircleShape
            ) { Text("Generate") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
