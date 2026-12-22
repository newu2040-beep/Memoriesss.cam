package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.MemoriesssViewModel
import com.example.ui.camera.CameraScreen
import com.example.ui.camera.DevelopingFilmOverlay
import com.example.ui.camera.PhotoBoothOverlay
import com.example.ui.components.ExpressiveFloatingNavBar
import com.example.ui.components.ExpressiveSplashScreen
import com.example.ui.memories.MemoriesScreen
import com.example.ui.memories.MemoryDetailOverlay
import com.example.ui.presets.PresetsScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.studio.StudioScreen
import com.example.ui.theme.MemoriesssMotion
import com.example.ui.theme.MemoriesssTheme
import com.example.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        com.example.data.media.NotificationsHelper.ensureChannel(this)
        setContent {
            val vm: MemoriesssViewModel = viewModel()
            val prefs by vm.preferences.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDark = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            var showSplash by remember { mutableStateOf(true) }
            val splashProgress = remember { Animatable(0f) }

            // Politely request notification permission on Android 13+ only AFTER splash finishes
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                val notifLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
                ) { /* status reflects automatically in Settings -> Permissions */ }
                LaunchedEffect(showSplash) {
                    if (!showSplash && !com.example.data.media.NotificationsHelper.hasPermission(this@MainActivity)) {
                        kotlinx.coroutines.delay(250L)
                        runCatching { notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
                    }
                }
            }

            MemoriesssTheme(
                themeId = prefs.themeId,
                fontStyle = prefs.appFontStyle,
                darkTheme = useDark
            ) {
                LaunchedEffect(Unit) {
                    splashProgress.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
                    kotlinx.coroutines.delay(60L)
                    showSplash = false
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    MemoriesssRoot(viewModel = vm)
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(tween(80)),
                        exit = fadeOut(tween(180))
                    ) {
                        ExpressiveSplashScreen(progressProvider = { splashProgress.value })
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoriesssRoot(viewModel: MemoriesssViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val developingState by viewModel.developingState.collectAsStateWithLifecycle()
    val photoBoothState by viewModel.photoBoothState.collectAsStateWithLifecycle()
    val detailMemoryId by viewModel.detailMemoryId.collectAsStateWithLifecycle()
    val allMemories by viewModel.allMemories.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back gesture from secondary tabs returns to Camera home tab
    if (selectedTab != AppTab.CAMERA && developingState == null && photoBoothState == null && detailMemoryId == null) {
        BackHandler { viewModel.selectTab(AppTab.CAMERA) }
    }

    val isCameraTab = selectedTab == AppTab.CAMERA
    val navInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val animatedBarSpace by animateDpAsState(
        targetValue = if (prefs.navBarHidden) 56.dp + navInsetBottom else 86.dp + navInsetBottom,
        animationSpec = MemoriesssMotion.SnappyDpSpring,
        label = "floatingBarSpace"
    )
    val floatingBarPadding = PaddingValues(bottom = animatedBarSpace)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .let {
                if (isCameraTab) it.padding(0.dp) else it
            }
    ) {
        val useRail = maxWidth >= 720.dp || maxWidth > maxHeight + 40.dp
        val isCompactHeight = maxHeight < 500.dp

        if (useRail) {
            val railInsets = WindowInsets.statusBars.union(WindowInsets.navigationBars)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    windowInsets = WindowInsets.displayCutout.union(railInsets),
                    modifier = Modifier.fillMaxHeight()
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = { TabIcon(tab, selected) },
                            label = if (isCompactHeight) null else {
                                { Text(tab.label, style = MaterialTheme.typography.labelMedium) }
                            },
                            alwaysShowLabel = !isCompactHeight,
                            colors = androidx.compose.material3.NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_${tab.route}")
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background)
                        .windowInsetsPadding(
                            WindowInsets.displayCutout.only(WindowInsetsSides.End)
                                .union(WindowInsets.navigationBars.only(WindowInsetsSides.End))
                        )
                ) {
                    TabContent(selectedTab, viewModel, PaddingValues(0.dp))

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                            .widthIn(max = 420.dp)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = MaterialTheme.shapes.extraLarge,
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface
                        )
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                TabContent(selectedTab, viewModel, floatingBarPadding)

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = (if (prefs.navBarHidden) 66.dp else 92.dp) + navInsetBottom,
                            start = 20.dp,
                            end = 20.dp
                        )
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = MaterialTheme.shapes.extraLarge,
                        containerColor = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface
                    )
                }

                // True M3 Expressive Hideable & Draggable Floating Pill Bar + Companion FAB
                val (fabIcon, fabDesc, fabAction) = when (selectedTab) {
                    AppTab.CAMERA -> Triple(Icons.Filled.PhotoLibrary, "Open Memories") { viewModel.selectTab(AppTab.MEMORIES) }
                    AppTab.MEMORIES -> Triple(Icons.Filled.CameraAlt, "Take Photo") { viewModel.selectTab(AppTab.CAMERA) }
                    AppTab.STUDIO -> Triple(Icons.Filled.AutoAwesome, "Browse Presets") { viewModel.selectTab(AppTab.PRESETS) }
                    AppTab.PRESETS -> Triple(Icons.Filled.Tune, "Open Studio") { viewModel.selectTab(AppTab.STUDIO) }
                    AppTab.SETTINGS -> Triple(Icons.Filled.CameraAlt, "Back to Camera") { viewModel.selectTab(AppTab.CAMERA) }
                }
                ExpressiveFloatingNavBar(
                    selectedTab = selectedTab,
                    isCameraMode = isCameraTab,
                    hapticsEnabled = prefs.hapticsEnabled,
                    isHidden = prefs.navBarHidden,
                    onToggleHidden = { viewModel.setNavBarHidden(it) },
                    companionIcon = fabIcon,
                    companionDescription = fabDesc,
                    onCompanionClick = fabAction,
                    onTabSelected = { viewModel.selectTab(it) },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // True Mechanical Instant Film Developing Ejection Overlay
        AnimatedVisibility(
            visible = developingState != null,
            enter = fadeIn(MemoriesssMotion.effectsFast()) + scaleIn(
                initialScale = 0.94f,
                animationSpec = MemoriesssMotion.spatialDefault()
            ),
            exit = slideOutVertically(
                targetOffsetY = { it / 3 },
                animationSpec = MemoriesssMotion.SlideSpring
            ) + fadeOut(MemoriesssMotion.effectsFast())
        ) {
            developingState?.let { state ->
                DevelopingFilmOverlay(
                    state = state,
                    onUpdateAdjustments = { transform -> viewModel.updateDevelopingAdjustments(transform) },
                    onUpdateLocation = { loc -> viewModel.updateDevelopingLocation(loc) },
                    onSave = { export, share, studio, social, frameless ->
                        viewModel.saveDevelopingMemory(
                            alsoExportToGallery = export,
                            shareAfter = share,
                            openInStudioAfter = studio,
                            socialPlatform = social,
                            exportWithoutFrame = frameless
                        )
                    },
                    printSoundEnabled = prefs.printSoundEnabled,
                    printSoundStyle = prefs.printSoundStyle,
                    printerEffectStyle = prefs.printerEffectStyle,
                    onSelectPrinterEffect = { viewModel.setPrinterEffectStyle(it) },
                    onDiscard = { viewModel.dismissDeveloping(deleteOriginal = true) }
                )
            }
        }

        // Photo Booth Multi-Shot Strip Studio Overlay
        AnimatedVisibility(
            visible = photoBoothState != null,
            enter = fadeIn(MemoriesssMotion.effectsFast()) + scaleIn(
                initialScale = 0.94f,
                animationSpec = MemoriesssMotion.spatialDefault()
            ),
            exit = slideOutVertically(
                targetOffsetY = { it / 3 },
                animationSpec = MemoriesssMotion.SlideSpring
            ) + fadeOut(MemoriesssMotion.effectsFast())
        ) {
            photoBoothState?.let { state ->
                PhotoBoothOverlay(
                    state = state,
                    printSoundEnabled = prefs.printSoundEnabled,
                    printSoundStyle = prefs.printSoundStyle,
                    printerEffectStyle = prefs.printerEffectStyle,
                    onSelectPrinterEffect = { viewModel.setPrinterEffectStyle(it) },
                    onUpdateOptions = { transform -> viewModel.updatePhotoBoothOptions(transform) },
                    onSave = { export, social ->
                        viewModel.savePhotoBoothStrip(alsoExportToGallery = export, socialPlatform = social)
                    },
                    onDiscard = { viewModel.dismissPhotoBooth(deleteOriginals = true) }
                )
            }
        }

        // Full-Screen Expressive Scale-Reveal Memory Detail Overlay
        val detailMemory = remember(detailMemoryId, allMemories) {
            allMemories.find { it.id == detailMemoryId }
        }
        AnimatedVisibility(
            visible = detailMemory != null,
            enter = fadeIn(MemoriesssMotion.effectsFast()) + scaleIn(
                initialScale = 0.92f,
                animationSpec = MemoriesssMotion.spatialDefault()
            ),
            exit = fadeOut(MemoriesssMotion.effectsFast()) + scaleOut(
                targetScale = 0.94f,
                animationSpec = MemoriesssMotion.spatialFast()
            )
        ) {
            detailMemory?.let { mem ->
                MemoryDetailOverlay(
                    memory = mem,
                    viewModel = viewModel,
                    onDismiss = { viewModel.openMemoryDetail(null) }
                )
            }
        }
    }
}

@Composable
private fun TabContent(
    selectedTab: AppTab,
    viewModel: MemoriesssViewModel,
    innerPadding: PaddingValues
) {
    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
            (fadeIn(MemoriesssMotion.effectsFast()) + scaleIn(
                initialScale = 0.965f,
                animationSpec = MemoriesssMotion.spatialFast()
            )) togetherWith (fadeOut(tween(100)) + scaleOut(
                targetScale = 0.985f,
                animationSpec = tween(100)
            ))
        },
        label = "expressiveTabTransition"
    ) { tab ->
        when (tab) {
            AppTab.CAMERA -> CameraScreen(viewModel = viewModel, bottomBarPadding = innerPadding)
            AppTab.MEMORIES -> MemoriesScreen(viewModel = viewModel, bottomBarPadding = innerPadding)
            AppTab.STUDIO -> StudioScreen(viewModel = viewModel, bottomBarPadding = innerPadding)
            AppTab.PRESETS -> PresetsScreen(viewModel = viewModel, bottomBarPadding = innerPadding)
            AppTab.SETTINGS -> SettingsScreen(viewModel = viewModel, bottomBarPadding = innerPadding)
        }
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean) {
    val icon = when (tab) {
        AppTab.CAMERA -> if (selected) Icons.Filled.CameraAlt else Icons.Outlined.CameraAlt
        AppTab.MEMORIES -> if (selected) Icons.Filled.PhotoLibrary else Icons.Outlined.PhotoLibrary
        AppTab.STUDIO -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
        AppTab.PRESETS -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
        AppTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
    }
    Icon(imageVector = icon, contentDescription = tab.label)
}
