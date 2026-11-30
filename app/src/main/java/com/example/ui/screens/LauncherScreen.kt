package com.example.ui.screens

import android.app.Activity
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.rememberAsyncImagePainter
import com.example.model.GridCellPosition
import com.example.model.HomeItem
import com.example.model.InstalledApp
import com.example.model.NewsStoryItem
import com.example.model.PlacedGridItem
import com.example.model.WallpaperMode
import com.example.model.WidgetType
import com.example.ui.components.AppContextMenuModal
import com.example.ui.components.AppLibraryPage
import com.example.ui.components.AppShortcutTile
import com.example.ui.components.EditHomePopoverMenu
import com.example.ui.components.FolderContextMenuModal
import com.example.ui.components.FolderOverlayModal
import com.example.ui.components.FolderTile
import com.example.ui.components.GroupPickerModal
import com.example.ui.components.HomeCustomizeBottomPanel
import com.example.ui.components.HomeWidgetCard
import com.example.ui.components.IconVisualConfig
import com.example.ui.components.LauncherSettingsScreen
import com.example.ui.components.LauncherSettingsSheet
import androidx.compose.foundation.layout.defaultMinSize
import com.example.ui.components.LiquidGlassBackdropState
import com.example.ui.components.LiquidGlassTweaks
import com.example.ui.components.LocalBackdropContentVersion
import com.example.ui.components.LocalHasBackdropWallpaper
import com.example.ui.components.LocalIconVisualConfig
import com.example.ui.components.LocalIsGlassBackdropMoving
import com.example.ui.components.LocalIsSystemWallpaper
import com.example.ui.components.LocalLiquidGlassBackdrop
import com.example.ui.components.LocalLiquidGlassTweaks
import com.example.ui.components.LocalQweaBackdropView
import com.example.ui.components.LocalQweaModalBackdropView
import com.example.ui.components.WidgetTapRegistry
import com.example.ui.components.LocalWallpaperDynamicPalette
import com.example.ui.components.QweaLiquidGlassBackground
import com.example.ui.components.GlassAlign
import com.example.ui.components.GlassAlignOverlay
import com.example.ui.components.QweaModalBackdropMirrorView
import com.example.ui.components.QweaWallpaperBackdropHost
import com.example.ui.components.RemoveAppPromptModal
import com.example.ui.components.RenameGroupModal
import com.example.ui.components.SpotlightSearchOverlay
import com.example.ui.components.SquircleAppIcon
import com.example.ui.components.TodayCalendarAndWeatherRow
import com.example.ui.components.TodayFeaturedPhotoCard
import com.example.ui.components.TodayTrendingNewsCard
import com.example.ui.components.UnifiedMorphingSearchPill
import com.example.ui.components.WallpaperDynamicPalette
import com.example.ui.components.WallpaperPickerSheet
import com.example.ui.components.WidgetGallerySheet
import com.example.ui.components.liquidGlassBackdropSource
import com.example.ui.components.rememberLiquidGlassBackdropState
import com.example.ui.components.rememberWallpaperDynamicPalette
import com.example.ui.theme.IslandCyan
import com.example.viewmodel.LauncherUiState
import com.example.viewmodel.LauncherViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

private fun setLaunchOrigin(rect: Rect?, view: android.view.View) {
    if (rect == null) return
    val loc = IntArray(2)
    view.getLocationOnScreen(loc)
    // grow out of the middle 90% of the icon (the cell also holds the label)
    val w = (rect.width * 0.8f).toInt().coerceAtLeast(1)
    val h = w
    val cx = rect.center.x.toInt()
    val cy = (rect.top + rect.height * 0.42f).toInt()
    com.example.data.LaunchOrigin.view = view
    com.example.data.LaunchOrigin.rect = android.graphics.Rect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)
}

private const val GRID_COLUMNS = 4
private const val GRID_ROWS = 6
private const val HYSTERESIS_THRESHOLD_PX = 10f
private const val WALLPAPER_JIGGLE_HOLD_MS = 480L
private const val CONTINUED_HOLD_JIGGLE_TOTAL_MS = 2600L
private const val EDGE_DWELL_PAGE_FLIP_MS = 600L
private const val DRAG_PICKUP_HOLD_DELAY_MS = 180L
private const val OCCUPIED_DISPLACE_DWELL_MS = 380L

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(
    state: LauncherUiState,
    viewModel: LauncherViewModel
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var homeResumeTrigger by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                homeResumeTrigger++
                viewModel.onHomeResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val searchOutput by viewModel.searchOutput.collectAsStateWithLifecycle()
    val searchAccessMissing by viewModel.searchAccessMissing.collectAsStateWithLifecycle()
    val searchPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.onSearchSourcesChanged() }

    var smsContinuation by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val next = smsContinuation
        smsContinuation = null
        next?.invoke(granted)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.saveCustomWallpaper(uri)
        }
    }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2500L)
            viewModel.clearToastMessage()
        }
    }

    // Free-form 4x6 Grid Pagination for Home Pages (preserves empty spaces anywhere on a page)
    val homePages = remember(state.homeItems, state.preferences.homeGridPositions) {
        packHomeItemsIntoStrictPages(
            items = state.homeItems,
            gridPositions = state.preferences.homeGridPositions
        )
    }
    // In edit mode one extra empty page is offered after the last one: drag an app or widget onto it to create a new page.
    // It disappears again on Done if nothing was dropped there (empty trailing pages are never saved).
    val hasTrailingEditPage = state.isJiggleMode && homePages.lastOrNull().orEmpty().isNotEmpty()
    val homePageCount = homePages.size.coerceAtLeast(1) + if (hasTrailingEditPage) 1 else 0
    val totalPages = 1 + homePageCount + 1
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPages })

    // "Search in" choice shared by the search pill (picker) and the results (filter); resets whenever Spotlight closes
    val searchScope = remember { com.example.ui.components.SearchScopeState() }
    LaunchedEffect(state.isSpotlightOpen) {
        if (!state.isSpotlightOpen) {
            searchScope.scope = com.example.ui.components.SearchScope.ALL
            searchScope.menuOpen = false
        }
    }

    // Leaving the launcher (home press, opening an app): glide back to the first home page so we always come back to it.
    // ON_STOP is the safety net if the glide did not finish before the window was hidden.
    DisposableEffect(lifecycleOwner, pagerState) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> if (pagerState.currentPage != 1) {
                    scope.launch { pagerState.animateScrollToPage(1, animationSpec = spring(dampingRatio = 1f, stiffness = 380f)) }
                }
                Lifecycle.Event.ON_STOP -> if (pagerState.currentPage != 1) {
                    scope.launch { pagerState.scrollToPage(1) }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val context = LocalContext.current
    val isHomePage = pagerState.currentPage in 1..homePageCount
    val isSystemWallpaper = state.preferences.wallpaperMode == WallpaperMode.SYSTEM

    // Continuous 0f..1f visibility for Dock & Search Pill as leftmost (Widgets) or rightmost (App Library) pages slide
    val continuousPage = pagerState.currentPage + pagerState.currentPageOffsetFraction
    val rawPageChromeVisibility = when {
        continuousPage < 1f -> continuousPage.coerceIn(0f, 1f)
        continuousPage > homePageCount.toFloat() -> (1f - (continuousPage - homePageCount.toFloat())).coerceIn(0f, 1f)
        else -> 1f
    }
    // The search pill belongs to the Home pages: it slides along with them (and off screen) instead of fading out and in
    val pillPageSlideFraction = when {
        continuousPage < 1f -> 1f - continuousPage
        continuousPage > homePageCount.toFloat() -> -(continuousPage - homePageCount.toFloat())
        else -> 0f
    }
    val customizeChromeFactor by animateFloatAsState(
        targetValue = if (state.isCustomizePanelOpen) 0f else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "customize_chrome_factor"
    )
    val homeChromeVisibility = (rawPageChromeVisibility * customizeChromeFactor).coerceIn(0f, 1f)

    // Live Dynamic Wallpaper Tinting Palette + Surface Blur Intensity
    val wallpaperDynamicPalette = rememberWallpaperDynamicPalette(
        wallpaperMode = state.preferences.wallpaperMode,
        activePreset = state.activeWallpaperPreset,
        customWallpaperPath = state.preferences.customWallpaperPath,
        surfaceBlurIntensity = state.preferences.surfaceBlurIntensity,
        resumeTrigger = homeResumeTrigger
    )

    // iOS Unlock / Screen-On Fly-In Animation (skip initial trigger on cold launch for instant frame 1)
    val unlockFlyInProgress = remember { Animatable(1f) }
    var lastHandledUnlockTrigger by remember { mutableIntStateOf(state.unlockAnimationTrigger) }
    LaunchedEffect(state.unlockAnimationTrigger) {
        if (state.unlockAnimationTrigger > lastHandledUnlockTrigger) {
            lastHandledUnlockTrigger = state.unlockAnimationTrigger
            unlockFlyInProgress.snapTo(0f)
            unlockFlyInProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    // Unified iOS Touch State Machine & Free-Form 4x6 Drag-and-Drop State
    var isTouchingGridItem by remember { mutableStateOf(false) }
    var pressedItemId by remember { mutableStateOf<String?>(null) }
    var draggedItem by remember { mutableStateOf<HomeItem?>(null) }
    var dragFingerRootPos by remember { mutableStateOf(Offset.Zero) }
    var dragGrabOffset by remember { mutableStateOf(Offset.Zero) }
    var hoveredFolderTargetId by remember { mutableStateOf<String?>(null) }
    var hoveredGridCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var lastReflowTimestamp by remember { mutableLongStateOf(0L) }
    var edgeDwellSide by remember { mutableIntStateOf(0) } // -1 = left edge, 0 = none, +1 = right edge
    val itemBoundsMap = remember { mutableStateMapOf<String, Rect>() }
    val pageGridBoundsMap = remember { mutableStateMapOf<Int, Rect>() }
    val dockItemBoundsMap = remember { mutableStateMapOf<String, Rect>() }
    var dockBarRectInRoot by remember { mutableStateOf<Rect?>(null) }
    var isHoveringDockBar by remember { mutableStateOf(false) }

    // Pickup scale animation (1.0f -> 1.16f when icon lifts on drag)
    val dragPickupScale by animateFloatAsState(
        targetValue = if (draggedItem != null) 1.16f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "drag_pickup_scale"
    )

    // Velocity Handoff Spring State when finger lifts after dragging
    var settlingDraggedItem by remember { mutableStateOf<HomeItem?>(null) }
    val settlingPosAnim = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val settlingScaleAnim = remember { Animatable(1f) }

    // 600ms Edge Dwell Page Flip While Dragging
    val latestHomePages by rememberUpdatedState(homePages)
    val latestHomePageCount by rememberUpdatedState(homePageCount)
    val latestTotalPages by rememberUpdatedState(totalPages)
    var isAppLibraryAtTop by remember { mutableStateOf(true) }
    val latestIsAppLibraryAtTop by rememberUpdatedState(isAppLibraryAtTop)
    var isAppLibrarySearchActive by remember { mutableStateOf(false) }
    // 0..1: how far the App Library "pull down to search" has progressed (finger-driven, then settles open or closed)
    val appLibraryPull = remember { Animatable(0f) }
    LaunchedEffect(isAppLibrarySearchActive) {
        appLibraryPull.animateTo(
            if (isAppLibrarySearchActive) 1f else 0f,
            tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
    }
    val pullHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val latestIsAppLibrarySearchActive by rememberUpdatedState(isAppLibrarySearchActive)
    LaunchedEffect(pagerState.currentPage, totalPages) {
        if (pagerState.currentPage != totalPages - 1 && isAppLibrarySearchActive) {
            isAppLibrarySearchActive = false
        }
    }
    var draggingOutFolderId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(draggedItem?.id, edgeDwellSide, draggingOutFolderId) {
        val currentDragged = draggedItem
        if (currentDragged != null && edgeDwellSide != 0) {
            while (true) {
                delay(EDGE_DWELL_PAGE_FLIP_MS)
                val activeHomeIdx = pagerState.currentPage - 1
                val targetHomeIdx = activeHomeIdx + edgeDwellSide
                if (targetHomeIdx in 0 until latestHomePageCount) {
                    if (draggingOutFolderId == null) {
                        val targetCol = hoveredGridCell?.first ?: if (edgeDwellSide > 0) 0 else 3
                        val targetRow = hoveredGridCell?.second ?: 2
                        viewModel.moveHomeItemToCoordinate(
                            draggedId = currentDragged.id,
                            targetPage = targetHomeIdx,
                            targetCol = targetCol,
                            targetRow = targetRow,
                            currentPages = latestHomePages
                        )
                    }
                    viewModel.performDragPickupTickHaptic()
                    pagerState.animateScrollToPage(targetHomeIdx + 1, animationSpec = spring(dampingRatio = 1f, stiffness = 1200f))
                } else {
                    break
                }
            }
        }
    }

    // Smooth Floaty Origin-to-Center Folder Morph State
    var activeAnimatedFolder by remember { mutableStateOf<HomeItem.AppFolder?>(null) }
    var activeFolderOriginRect by remember { mutableStateOf<Rect?>(null) }
    var pendingLibraryOriginRect by remember { mutableStateOf<Rect?>(null) }
    val folderAnimProgress = remember { Animatable(0f) }
    // App Library folders fade in and out (like iOS); Home folders keep the spring morph
    var animatedFolderFromLibrary by remember { mutableStateOf(false) }

    LaunchedEffect(state.openFolder, state.isOpenFolderFromLibrary) {
        val targetFolder = state.openFolder
        if (targetFolder != null) {
            animatedFolderFromLibrary = state.isOpenFolderFromLibrary
            activeAnimatedFolder = targetFolder
            activeFolderOriginRect = if (state.isOpenFolderFromLibrary) {
                pendingLibraryOriginRect
            } else {
                itemBoundsMap[targetFolder.id]
            }
            folderAnimProgress.animateTo(
                targetValue = 1f,
                animationSpec = if (state.isOpenFolderFromLibrary) {
                    tween(durationMillis = 240, easing = FastOutSlowInEasing)
                } else {
                    spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow)
                }
            )
        } else if (activeAnimatedFolder != null) {
            folderAnimProgress.animateTo(
                targetValue = 0f,
                animationSpec = if (animatedFolderFromLibrary) {
                    tween(durationMillis = 200, easing = FastOutSlowInEasing)
                } else {
                    spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                }
            )
            activeAnimatedFolder = null
            pendingLibraryOriginRect = null
        }
    }

    LaunchedEffect(state.appFolders, state.openFolder) {
        if (state.openFolder != null) {
            activeAnimatedFolder = state.openFolder
        }
    }

    // 1:1 Finger-Tracked Interactive Spotlight Search Progress (0f = Closed, 1f = Open)
    var searchRevealProgress by remember { mutableFloatStateOf(if (state.isSpotlightOpen) 1f else 0f) }
    var isFingerDraggingSearch by remember { mutableStateOf(false) }
    var searchSettleJob by remember { mutableStateOf<Job?>(null) }
    var homeSearchPillRect by remember { mutableStateOf<Rect?>(null) }
    val activeSearchProgress = searchRevealProgress.coerceIn(0f, 1f)

    fun settleSearchTo(open: Boolean, initialVelocityProgressPerSec: Float = 0f) {
        isFingerDraggingSearch = false
        viewModel.setSpotlightOpen(open)
        searchSettleJob?.cancel()
        val startVal = searchRevealProgress.coerceIn(0f, 1f)
        val targetVal = if (open) 1f else 0f
        searchSettleJob = scope.launch {
            animate(
                initialValue = startVal,
                targetValue = targetVal,
                initialVelocity = initialVelocityProgressPerSec,
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { value, _ ->
                searchRevealProgress = value.coerceIn(0f, 1f)
            }
        }
    }

    LaunchedEffect(state.isSpotlightOpen) {
        if (!isFingerDraggingSearch && searchSettleJob?.isActive != true) {
            val target = if (state.isSpotlightOpen) 1f else 0f
            if (abs(searchRevealProgress - target) > 0.005f) {
                animate(
                    initialValue = searchRevealProgress.coerceIn(0f, 1f),
                    targetValue = target,
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { value, _ ->
                    searchRevealProgress = value.coerceIn(0f, 1f)
                }
            }
        }
    }

    val isOtherModalActive = state.contextMenuApp != null ||
        state.contextMenuFolder != null ||
        state.removingAppPrompt != null ||
        state.groupPickerForApp != null ||
        state.renamingFolder != null

    val isAnyOverlayActive = isOtherModalActive ||
        state.isSpotlightOpen ||
        activeSearchProgress > 0.05f ||
        isAppLibrarySearchActive ||
        state.openFolder != null ||
        state.isHomeMenuOpen ||
        state.isCustomizePanelOpen

    val otherModalBlurDp by animateDpAsState(
        targetValue = if (isOtherModalActive) 22.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "other_modal_blur"
    )

    // Continuous background blur driven simultaneously by Folder morph, Spotlight finger pull, or Modals,
    // scaled by the user's Surface Blur slider in Customize
    val blurMultiplier = 0.35f + state.preferences.surfaceBlurIntensity.coerceIn(0f, 1f) * 0.95f
    val activeFolderBlurFactor = if (draggingOutFolderId == null) folderAnimProgress.value else 0f
    val effectiveBlurDp = (maxOf(
        otherModalBlurDp.value,
        activeFolderBlurFactor * 24f,
        activeSearchProgress * 24f
    ) * blurMultiplier).dp

    // App Library A–Z search is rendered inside AppLibraryPage inside the Pager, so blur only the wallpaper
    // backdrop layer behind it rather than blurring the search results and A–Z index bar themselves.
    val appLibraryWallpaperBlurDp = (22f * blurMultiplier * appLibraryPull.value).dp

    val wallpaperScale by animateFloatAsState(
        targetValue = if (isOtherModalActive || isAppLibrarySearchActive || (state.openFolder != null && draggingOutFolderId == null && !state.isOpenFolderFromLibrary) || activeSearchProgress > 0.3f) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "wallpaper_scale"
    )

    // The OS draws the system wallpaper itself and never zooms it, so the glass copy must not zoom either. Pin the OS crop to
    // the centre as well, so "center-crop of the bitmap" is exactly what is on screen behind us.
    val offsetsView = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(isSystemWallpaper) {
        if (isSystemWallpaper) {
            runCatching {
                val wm = android.app.WallpaperManager.getInstance(context)
                wm.setWallpaperOffsetSteps(1f, 1f)
                offsetsView.windowToken?.let { wm.setWallpaperOffsets(it, 0.5f, 0.5f) }
            }
        }
    }

    val windowSystemBlurDp = maxOf(effectiveBlurDp.value, appLibraryWallpaperBlurDp.value)
    LaunchedEffect(windowSystemBlurDp, isSystemWallpaper) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val activity = context as? Activity
            val blurPx = if (isSystemWallpaper) (windowSystemBlurDp * 2.2f).roundToInt() else 0
            runCatching {
                activity?.window?.setBackgroundBlurRadius(blurPx)
            }
        }
    }

    SideEffect { com.example.ui.components.WidgetActions.addNote = viewModel::addQuickNote }
    LaunchedEffect(Unit) { GlassAlign.load(context) }

    com.example.ui.components.WallpaperAccessPrompt(isSystemWallpaper = isSystemWallpaper, resumeTrigger = homeResumeTrigger)

    BackHandler(enabled = isAnyOverlayActive || state.isJiggleMode || pagerState.currentPage != 1) {
        when {
            state.removingAppPrompt != null -> viewModel.promptRemoveApp(null)
            state.renamingFolder != null -> viewModel.openRenameFolder(null)
            state.groupPickerForApp != null -> viewModel.openGroupPickerForApp(null)
            state.contextMenuFolder != null -> viewModel.showFolderContextMenu(null)
            state.contextMenuApp != null -> viewModel.showAppContextMenu(null)
            state.isCustomizePanelOpen -> viewModel.setCustomizePanelOpen(false)
            state.isHomeMenuOpen -> viewModel.setHomeMenuOpen(false)
            state.isSpotlightOpen || activeSearchProgress > 0.05f -> {
                settleSearchTo(open = false)
            }
            isAppLibrarySearchActive -> isAppLibrarySearchActive = false
            state.openFolder != null -> viewModel.openFolder(null)
            state.isJiggleMode -> viewModel.setJiggleMode(false)
            pagerState.currentPage != 1 -> scope.launch { pagerState.animateScrollToPage(1, animationSpec = spring(dampingRatio = 1f, stiffness = 1200f)) }
        }
    }

    // Search Pill <-> Bubble Page Dots 0.75-second (750ms) scroll fade state machine
    val isPagerScrolling = pagerState.isScrollInProgress
    var showPageDotsFromScroll by remember { mutableStateOf(false) }
    LaunchedEffect(isPagerScrolling, pagerState.currentPage) {
        if (isPagerScrolling) {
            showPageDotsFromScroll = true
        } else if (showPageDotsFromScroll) {
            delay(750L)
            showPageDotsFromScroll = false
        }
    }
    val showPageDots = showPageDotsFromScroll || state.isJiggleMode

    val iconVisualConfig = remember(
        state.preferences.iconAppearanceStyle,
        state.preferences.iconPackMode,
        state.preferences.customIconPackPackage,
        state.preferences.tintHue,
        state.preferences.nonMainTransparencyFilter,
        state.preferences.surfaceBlurIntensity,
        state.preferences.isLargeIcons,
        state.preferences.showNotificationBadges,
        state.preferences.iconCornerScale
    ) {
        IconVisualConfig(
            style = state.preferences.iconAppearanceStyle,
            iconPackMode = state.preferences.iconPackMode,
            customIconPackPackage = state.preferences.customIconPackPackage,
            tintHue = state.preferences.tintHue,
            nonMainTransparencyFilter = state.preferences.nonMainTransparencyFilter,
            surfaceBlurIntensity = state.preferences.surfaceBlurIntensity,
            isLargeIcons = state.preferences.isLargeIcons,
            showBadges = state.preferences.showNotificationBadges,
            iconCornerScale = state.preferences.iconCornerScale
        )
    }

    val liquidGlassTweaks = remember(
        state.preferences.glassDispersionScale,
        state.preferences.glassRefractionScale
    ) {
        LiquidGlassTweaks(
            dispersionScale = state.preferences.glassDispersionScale,
            refractionScale = state.preferences.glassRefractionScale
        )
    }

    val latestState by rememberUpdatedState(state)
    val liquidGlassBackdropState = rememberLiquidGlassBackdropState()
    var qweaBackdropView by remember { mutableStateOf<View?>(null) }
    var qweaHomeContentView by remember { mutableStateOf<View?>(null) }
    var qweaModalBackdropMirror by remember { mutableStateOf<QweaModalBackdropMirrorView?>(null) }
    var hasBackdropWallpaper by remember { mutableStateOf(false) }
    var backdropContentVersion by remember { mutableIntStateOf(0) }
    val effectiveBackdropVersion = backdropContentVersion

    val isSheetBackdropNeeded = !isSystemWallpaper && (
        state.isWallpaperSheetOpen ||
            state.isWidgetGalleryOpen ||
            state.isSettingsSheetOpen ||
            state.expandedLibraryCategory != null
        )

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val safeTopPadding = maxOf(statusTop, cutoutTop, 38.dp) + 8.dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val pullDistanceThresholdPx = with(density) { 250.dp.toPx() }
    val edgeZoneWidthPx = with(density) { 42.dp.toPx() }
    val iconHitInsetPx = with(density) { 7.dp.toPx() }
    val removeBadgeHitRadiusPx = with(density) { 26.dp.toPx() }
    val widgetSizeChipWidthPx = with(density) { 76.dp.toPx() }
    val widgetSizeChipHeightPx = with(density) { 36.dp.toPx() }
    val dockVerticalMagnetPx = with(density) { 28.dp.toPx() }

    var homeLayerTopLeftInRoot by remember { mutableStateOf(Offset.Zero) }
    var pagerWidthPx by remember { mutableStateOf(1080f) }
    var jiggleTopBarBottomInRoot by remember { mutableFloatStateOf(0f) }
    var isAppLibraryScrolling by remember { mutableStateOf(false) }
    var isTodayViewScrolling by remember { mutableStateOf(false) }

    // iOS-style horizontal layout-phase rubber-band overscroll (replaces Android StretchOverscroll RenderEffect)
    val edgeOverscrollAnim = remember { Animatable(0f) }
    val maxEdgeOverscrollPx = with(density) { 88.dp.toPx() }
    val edgeOverscrollConnection = remember(pagerState, totalPages, maxEdgeOverscrollPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || abs(available.x) < 0.01f) {
                    return Offset.Zero
                }
                val currentOffset = edgeOverscrollAnim.value
                if (currentOffset < -0.5f && available.x > 0f) {
                    val next = (currentOffset + available.x).coerceAtMost(0f)
                    val consumedX = next - currentOffset
                    scope.launch { edgeOverscrollAnim.snapTo(next) }
                    return Offset(consumedX, 0f)
                }
                if (currentOffset > 0.5f && available.x < 0f) {
                    val next = (currentOffset + available.x).coerceAtLeast(0f)
                    val consumedX = next - currentOffset
                    scope.launch { edgeOverscrollAnim.snapTo(next) }
                    return Offset(consumedX, 0f)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput || abs(available.x) < 0.01f) {
                    return Offset.Zero
                }
                val atLeftEdge = pagerState.currentPage == 0 && available.x > 0f
                val atRightEdge = pagerState.currentPage == totalPages - 1 && available.x < 0f
                if (!atLeftEdge && !atRightEdge) return Offset.Zero

                val currentOffset = edgeOverscrollAnim.value
                val delta = computeRubberBandOverscrollDelta(
                    currentOffsetPx = currentOffset,
                    availableDeltaPx = available.x,
                    maxOverscrollPx = maxEdgeOverscrollPx
                )
                if (abs(delta) > 0.001f) {
                    scope.launch {
                        edgeOverscrollAnim.snapTo(
                            (currentOffset + delta).coerceIn(-maxEdgeOverscrollPx, maxEdgeOverscrollPx)
                        )
                    }
                }
                return Offset(available.x, 0f)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (abs(edgeOverscrollAnim.value) > 0.5f) {
                    edgeOverscrollAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.72f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                return Velocity.Zero
            }
        }
    }
    LaunchedEffect(pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress && abs(edgeOverscrollAnim.value) > 0.5f) {
            edgeOverscrollAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val isGlassBackdropMoving = pagerState.isScrollInProgress ||
        abs(edgeOverscrollAnim.value) > 0.5f ||
        isAppLibraryScrolling ||
        isTodayViewScrolling ||
        state.isJiggleMode ||
        draggedItem != null ||
        settlingDraggedItem != null ||
        folderAnimProgress.isRunning ||
        appLibraryPull.isRunning ||
        (appLibraryPull.value > 0.001f && appLibraryPull.value < 0.999f) ||
        isFingerDraggingSearch ||
        unlockFlyInProgress.isRunning

    val hostView = androidx.compose.ui.platform.LocalView.current
    val homeLocalsSnapshot = HomeBackdropLocalsSnapshot(
        iconVisualConfig = iconVisualConfig,
        wallpaperDynamicPalette = wallpaperDynamicPalette,
        liquidGlassTweaks = liquidGlassTweaks,
        liquidGlassBackdropState = liquidGlassBackdropState,
        qweaBackdropView = qweaBackdropView,
        isSystemWallpaper = isSystemWallpaper,
        hasBackdropWallpaper = hasBackdropWallpaper,
        backdropContentVersion = effectiveBackdropVersion,
        isGlassBackdropMoving = isGlassBackdropMoving
    )

    val homeLayerContent: @Composable () -> Unit = {
        Box(modifier = Modifier.fillMaxSize()) {
            // Shared QWEA0 Wallpaper Backdrop Host + Dialog ModalBottomSheet blur fallback
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlassBackdropSource(
                        state = liquidGlassBackdropState,
                        blurRadiusDp = (14f + state.preferences.surfaceBlurIntensity.coerceIn(0f, 1f) * 20f).dp,
                        enabled = true,
                        showOnScreen = !isSystemWallpaper || GlassAlign.editing,
                        redrawKey = effectiveBackdropVersion
                    )
            ) {
                QweaWallpaperBackdropHost(
                    wallpaperMode = state.preferences.wallpaperMode,
                    activePreset = state.activeWallpaperPreset,
                    customWallpaperPath = state.preferences.customWallpaperPath,
                    wallpaperScale = if (state.preferences.wallpaperMode == WallpaperMode.SYSTEM) 1f else wallpaperScale,
                    isWallpaperDimmed = state.preferences.isWallpaperDimmed,
                    blurDp = appLibraryWallpaperBlurDp,
                    resumeTrigger = homeResumeTrigger,
                    onBackdropViewReady = { qweaBackdropView = it },
                    onHasBackdropBitmapChanged = { hasBackdropWallpaper = it },
                    onBackdropContentVersionChanged = { backdropContentVersion = it },
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .padding(top = safeTopPadding)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            val r = coords.boundsInRoot()
                            homeLayerTopLeftInRoot = r.topLeft
                            if (r.width > 0f) pagerWidthPx = r.width
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                val curState = latestState
                                val curPage = pagerState.currentPage
                                val curHomeCount = latestHomePageCount
                                val isAppLibraryPage = curPage == latestTotalPages - 1

                                // Only run the touch gesture state machine on Home pages or App Library
                                if ((!isAppLibraryPage && curPage !in 1..curHomeCount) ||
                                    curState.isSpotlightOpen ||
                                    curState.openFolder != null ||
                                    curState.isCustomizePanelOpen ||
                                    curState.isHomeMenuOpen ||
                                    curState.expandedLibraryCategory != null
                                ) {
                                    return@awaitEachGesture
                                }

                                val downRootPos = homeLayerTopLeftInRoot + down.position
                                val downTimeMs = SystemClock.uptimeMillis()

                                if (isAppLibraryPage) {
                                    if (!latestIsAppLibraryAtTop ||
                                        curState.isJiggleMode ||
                                        latestIsAppLibrarySearchActive
                                    ) {
                                        return@awaitEachGesture
                                    }
                                    var trackingAppLibraryPull = false
                                    val triggerPullPx = with(density) { 130.dp.toPx() }
                                    var pullTickBucket = 0
                                    val velocityTracker = VelocityTracker()
                                    velocityTracker.addPosition(down.uptimeMillis, downRootPos)

                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        val currentRootPos = homeLayerTopLeftInRoot + change.position
                                        val totalDelta = currentRootPos - downRootPos
                                        val moveDistPx = totalDelta.getDistance()
                                        velocityTracker.addPosition(change.uptimeMillis, currentRootPos)

                                        if (change.changedToUpIgnoreConsumed()) {
                                            if (trackingAppLibraryPull) {
                                                change.consume()
                                                val releaseVelY = velocityTracker.calculateVelocity().y
                                                if (totalDelta.y > triggerPullPx * 0.5f || releaseVelY > 420f) {
                                                    isAppLibrarySearchActive = true
                                                    pullHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                }
                                            }
                                            break
                                        }

                                        if (moveDistPx > HYSTERESIS_THRESHOLD_PX) {
                                            if (!trackingAppLibraryPull) {
                                                if (totalDelta.y > 0f &&
                                                    totalDelta.y > abs(totalDelta.x) * 1.05f &&
                                                    latestIsAppLibraryAtTop
                                                ) {
                                                    trackingAppLibraryPull = true
                                                } else {
                                                    break
                                                }
                                            }

                                            if (trackingAppLibraryPull) {
                                                change.consume()
                                                val pullP = (totalDelta.y / triggerPullPx).coerceIn(0f, 1f)
                                                scope.launch { appLibraryPull.snapTo(pullP) }
                                                val bucket = (pullP * 4f).toInt()
                                                if (bucket != pullTickBucket) {
                                                    pullTickBucket = bucket
                                                    pullHaptic.performHapticFeedback(
                                                        if (bucket >= 4) androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress
                                                        else androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                                                    )
                                                }
                                                if (totalDelta.y >= triggerPullPx) {
                                                    isAppLibrarySearchActive = true
                                                    break
                                                }
                                            }
                                        }
                                    }
                                    if (trackingAppLibraryPull && !isAppLibrarySearchActive) {
                                        scope.launch { appLibraryPull.animateTo(0f, tween(220, easing = FastOutSlowInEasing)) }
                                    }
                                    return@awaitEachGesture
                                }

                                val currentPlacedList = latestHomePages.getOrElse(curPage - 1) { emptyList() }

                                // Allow taps on the Jiggle Top Bar ("Edit" / "Done") or Search Pill to pass through directly
                                if (curState.isJiggleMode && downRootPos.y <= jiggleTopBarBottomInRoot) {
                                    return@awaitEachGesture
                                }
                                if (homeSearchPillRect?.contains(downRootPos) == true) {
                                    return@awaitEachGesture
                                }

                                // 0. If in Jiggle Mode, let taps on the top-left "-" Remove badge or Widget Size badge pass through
                                if (curState.isJiggleMode) {
                                    val hitGridJiggleBadge = currentPlacedList.any { placed ->
                                        val cellRect = itemBoundsMap[placed.item.id] ?: return@any false
                                        val removeBadgeCenter = Offset(
                                            cellRect.left + with(density) { 16.dp.toPx() },
                                            cellRect.top + with(density) { 14.dp.toPx() }
                                        )
                                        val hitRemove = (downRootPos - removeBadgeCenter).getDistance() <= removeBadgeHitRadiusPx
                                        val hitWidgetResize = placed.item is HomeItem.WidgetCard &&
                                            downRootPos.x in (cellRect.right - widgetSizeChipWidthPx)..cellRect.right &&
                                            downRootPos.y in cellRect.top..(cellRect.top + widgetSizeChipHeightPx)
                                        hitRemove || hitWidgetResize
                                    }
                                    val hitDockJiggleBadge = curState.dockApps.any { dockApp ->
                                        val dockTileRect = dockItemBoundsMap[dockApp.packageName] ?: return@any false
                                        val removeBadgeCenter = Offset(
                                            dockTileRect.left + with(density) { 10.dp.toPx() },
                                            dockTileRect.top + with(density) { 10.dp.toPx() }
                                        )
                                        (downRootPos - removeBadgeCenter).getDistance() <= removeBadgeHitRadiusPx
                                    }
                                    if (hitGridJiggleBadge || hitDockJiggleBadge) {
                                        return@awaitEachGesture
                                    }
                                }

                                // 1. Hit-test whether TOUCH DOWN (t=0) is on a Dock App, a Home Grid Item, or Wallpaper
                                val hitDockApp = curState.dockApps.firstOrNull { dockApp ->
                                    dockItemBoundsMap[dockApp.packageName]?.contains(downRootPos) == true
                                } ?: run {
                                    // Slot-based fallback hit-test inside dockBarRectInRoot (measured prior to graphicsLayer translation)
                                    val barRect = dockBarRectInRoot
                                    val dockList = curState.dockApps
                                    if (barRect != null && dockList.isNotEmpty() && barRect.contains(downRootPos)) {
                                        val relX = ((downRootPos.x - barRect.left) / barRect.width.coerceAtLeast(1f))
                                            .coerceIn(0f, 0.999f)
                                        val slotIdx = (relX * dockList.size).toInt().coerceIn(0, dockList.lastIndex)
                                        dockList[slotIdx]
                                    } else null
                                }

                                val hitPlaced = if (hitDockApp == null) {
                                    currentPlacedList.firstOrNull { placed ->
                                        val rawRect = itemBoundsMap[placed.item.id] ?: return@firstOrNull false
                                        val activeRect = if (placed.item is HomeItem.WidgetCard) {
                                            rawRect
                                        } else {
                                            Rect(
                                                left = rawRect.left + iconHitInsetPx,
                                                top = rawRect.top + iconHitInsetPx * 0.5f,
                                                right = rawRect.right - iconHitInsetPx,
                                                bottom = rawRect.bottom - iconHitInsetPx * 0.5f
                                            )
                                        }
                                        activeRect.contains(downRootPos)
                                    }
                                } else null

                                if (hitDockApp != null || hitPlaced != null) {
                                    // =========================================================================
                                    // BRANCH A: TOUCH ON DOCK APP OR HOME GRID ICON / FOLDER / WIDGET
                                    // - ~180ms pickup hold delay before locking HorizontalPager so swipes starting
                                    //   on an icon still scroll pages or pull down Search 1:1 effortlessly
                                    // - 10px hysteresis before committing to DRAG (after ~180ms hold)
                                    // - Timer 1 (~500ms tunable): Quick Actions menu + sharp click haptic
                                    // - Timer 2 (~2600ms total): Dismisses Quick Actions, enters Jiggle + dull thud haptic
                                    // - Supports dragging within Dock (no folders in Dock), Home -> Dock (swap at 4),
                                    //   and Dock -> Home Grid
                                    // =========================================================================
                                    val startedFromDock = hitDockApp != null
                                    val originGridPos = if (hitPlaced != null) {
                                        GridCellPosition(
                                            pageIndex = (curPage - 1).coerceAtLeast(0),
                                            col = hitPlaced.cellCol,
                                            row = hitPlaced.cellRow
                                        )
                                    } else null
                                    val item: HomeItem = hitDockApp?.let { HomeItem.AppShortcut(it) } ?: hitPlaced!!.item
                                    val initialCenter = if (hitDockApp != null) {
                                        dockItemBoundsMap[hitDockApp.packageName]?.center ?: downRootPos
                                    } else {
                                        itemBoundsMap[item.id]?.center ?: downRootPos
                                    }
                                    pressedItemId = item.id

                                    var dragPickupArmed = false
                                    var isDraggingThisItem = false
                                    var quickActionsShown = false
                                    var jiggleEnteredOnHold = false
                                    var trackingPullSearchFromIcon = false
                                    var occupiedHoverTargetId: String? = null
                                    var occupiedHoverStartMs = 0L
                                    val velocityTracker = VelocityTracker()
                                    velocityTracker.addPosition(down.uptimeMillis, downRootPos)

                                    val qaDelayMs = curState.preferences.hapticTouchSpeed.quickActionsDelayMs
                                    val pickupDelayMs = if (curState.isJiggleMode) 135L else DRAG_PICKUP_HOLD_DELAY_MS
                                    val holdTimersJob: Job = scope.launch {
                                        // Stage 0 (~180ms): Arm drag pickup & lock HorizontalPager only if still stationary
                                        delay(pickupDelayMs)
                                        if (!isDraggingThisItem && !trackingPullSearchFromIcon) {
                                            dragPickupArmed = true
                                            isTouchingGridItem = true
                                        }

                                        // Timer 1: Quick Actions (~500ms Default / ~350ms Fast / ~1100ms Slow)
                                        val remainingForQa = (qaDelayMs - pickupDelayMs).coerceAtLeast(60L)
                                        delay(remainingForQa)
                                        if (!isDraggingThisItem && !trackingPullSearchFromIcon) {
                                            quickActionsShown = true
                                            when (item) {
                                                is HomeItem.AppShortcut -> viewModel.showAppContextMenu(item.app)
                                                is HomeItem.AppFolder -> viewModel.showFolderContextMenu(item)
                                                is HomeItem.WidgetCard -> viewModel.setJiggleMode(true)
                                            }

                                            // Timer 2: Continued Hold (~2600ms total from t=0) -> Dismiss menu & enter Jiggle Mode
                                            val remainingForJiggle = (CONTINUED_HOLD_JIGGLE_TOTAL_MS - qaDelayMs).coerceAtLeast(1100L)
                                            delay(remainingForJiggle)
                                            if (!isDraggingThisItem && !trackingPullSearchFromIcon) {
                                                jiggleEnteredOnHold = true
                                                quickActionsShown = false
                                                viewModel.setJiggleMode(true)
                                            }
                                        }
                                    }

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            val currentRootPos = homeLayerTopLeftInRoot + change.position
                                            val totalDelta = currentRootPos - downRootPos
                                            velocityTracker.addPosition(change.uptimeMillis, currentRootPos)

                                            if (change.changedToUpIgnoreConsumed()) {
                                                holdTimersJob.cancel()
                                                pressedItemId = null
                                                isTouchingGridItem = false
                                                edgeDwellSide = 0

                                                if (trackingPullSearchFromIcon) {
                                                    change.consume()
                                                    val releaseVelY = velocityTracker.calculateVelocity().y
                                                    val releaseProgress = searchRevealProgress.coerceIn(0f, 1f)
                                                    val shouldOpen = releaseProgress > 0.20f ||
                                                        totalDelta.y > pullDistanceThresholdPx * 0.25f ||
                                                        releaseVelY > 520f
                                                    settleSearchTo(
                                                        open = shouldOpen,
                                                        initialVelocityProgressPerSec = releaseVelY / pullDistanceThresholdPx
                                                    )
                                                    break
                                                }

                                                change.consume()

                                                if (isDraggingThisItem) {
                                                    isHoveringDockBar = false
                                                    val activeHomeIdx = (pagerState.currentPage - 1).coerceAtLeast(0)
                                                    val releaseVelocity = velocityTracker.calculateVelocity()
                                                    val releaseCenter = currentRootPos - dragGrabOffset
                                                    val dockRect = dockBarRectInRoot
                                                    val isReleasedInDock = item is HomeItem.AppShortcut &&
                                                        dockRect != null &&
                                                        ((releaseCenter.x in (dockRect.left - dockVerticalMagnetPx)..(dockRect.right + dockVerticalMagnetPx) &&
                                                            releaseCenter.y in (dockRect.top - dockVerticalMagnetPx)..(dockRect.bottom + dockVerticalMagnetPx)) ||
                                                            (currentRootPos.x in (dockRect.left - dockVerticalMagnetPx)..(dockRect.right + dockVerticalMagnetPx) &&
                                                                currentRootPos.y in (dockRect.top - dockVerticalMagnetPx)..(dockRect.bottom + dockVerticalMagnetPx)))

                                                    if (isReleasedInDock && item is HomeItem.AppShortcut && dockRect != null) {
                                                        // Drop into Dock: reorder or insert/swap (max 4 in Dock, no folders in Dock)
                                                        val currentDockList = latestState.dockApps
                                                        val alreadyInDock = currentDockList.any { it.packageName == item.app.packageName }
                                                        val slotCount = if (alreadyInDock) {
                                                            currentDockList.size.coerceIn(1, 4)
                                                        } else {
                                                            (currentDockList.size + 1).coerceIn(1, 4)
                                                        }
                                                        val targetX = releaseCenter.x.coerceIn(dockRect.left, dockRect.right)
                                                        val relX = ((targetX - dockRect.left) / dockRect.width.coerceAtLeast(1f))
                                                            .coerceIn(0f, 0.999f)
                                                        val dropDockIdx = (relX * slotCount).toInt().coerceIn(0, slotCount - 1)

                                                        viewModel.moveOrSwapAppIntoDock(
                                                            draggedApp = item.app,
                                                            targetDockIndex = dropDockIdx,
                                                            originGridPos = originGridPos,
                                                            currentPages = latestHomePages
                                                        )

                                                        val slotWidth = dockRect.width / slotCount
                                                        val targetDockCenter = Offset(
                                                            x = dockRect.left + (dropDockIdx + 0.5f) * slotWidth,
                                                            y = dockRect.center.y
                                                        )

                                                        val itemToSettle = item
                                                        draggedItem = null
                                                        hoveredFolderTargetId = null
                                                        hoveredGridCell = null
                                                        viewModel.performDragDropTickHaptic()

                                                        settlingDraggedItem = itemToSettle
                                                        scope.launch {
                                                            settlingPosAnim.snapTo(releaseCenter)
                                                            settlingScaleAnim.snapTo(1.16f)
                                                            launch {
                                                                settlingScaleAnim.animateTo(
                                                                    targetValue = 1f,
                                                                    animationSpec = spring(
                                                                        dampingRatio = 0.80f,
                                                                        stiffness = Spring.StiffnessMedium
                                                                    )
                                                                )
                                                            }
                                                            settlingPosAnim.animateTo(
                                                                targetValue = targetDockCenter,
                                                                initialVelocity = Offset(releaseVelocity.x, releaseVelocity.y),
                                                                animationSpec = spring(
                                                                    dampingRatio = 0.78f,
                                                                    stiffness = Spring.StiffnessMedium
                                                                )
                                                            )
                                                            settlingDraggedItem = null
                                                        }
                                                    } else {
                                                        val folderTargetId = hoveredFolderTargetId
                                                        val activePageItems = latestHomePages.getOrElse(activeHomeIdx) { emptyList() }
                                                        if (folderTargetId != null && item is HomeItem.AppShortcut) {
                                                            if (startedFromDock) {
                                                                viewModel.pinOrUnpinDock(item.app)
                                                            }
                                                            val targetItem = activePageItems.firstOrNull { it.item.id == folderTargetId }?.item
                                                            when (targetItem) {
                                                                is HomeItem.AppShortcut -> viewModel.createGroupFromApps(item.app, targetItem.app)
                                                                is HomeItem.AppFolder -> viewModel.addAppToGroup(item.app, targetItem.id)
                                                                else -> Unit
                                                            }
                                                            viewModel.performDragDropTickHaptic()
                                                            draggedItem = null
                                                            hoveredFolderTargetId = null
                                                            hoveredGridCell = null
                                                        } else {
                                                            // Free-form 4x6 coordinate resolution on drop + Velocity handoff spring
                                                            val gridRect = pageGridBoundsMap[activeHomeIdx]

                                                            val targetCellCenter = if (gridRect != null && gridRect.width > 1f && gridRect.height > 1f) {
                                                                val cellW = gridRect.width / GRID_COLUMNS
                                                                val cellH = gridRect.height / GRID_ROWS
                                                                val spanW = item.colSpan.coerceIn(1, GRID_COLUMNS)
                                                                val spanH = item.rowSpan.coerceIn(1, GRID_ROWS)
                                                                val dropCol = ((((releaseCenter.x - gridRect.left) / cellW) - (spanW - 1) * 0.5f).toInt())
                                                                    .coerceIn(0, GRID_COLUMNS - spanW)
                                                                val dropRow = ((((releaseCenter.y - gridRect.top) / cellH) - (spanH - 1) * 0.5f).toInt())
                                                                    .coerceIn(0, GRID_ROWS - spanH)

                                                                if (startedFromDock && item is HomeItem.AppShortcut) {
                                                                    viewModel.moveDockAppToHomeGrid(
                                                                        dockApp = item.app,
                                                                        targetPage = activeHomeIdx,
                                                                        targetCol = dropCol,
                                                                        targetRow = dropRow,
                                                                        currentPages = latestHomePages
                                                                    )
                                                                } else {
                                                                    viewModel.moveHomeItemToCoordinate(
                                                                        draggedId = item.id,
                                                                        targetPage = activeHomeIdx,
                                                                        targetCol = dropCol,
                                                                        targetRow = dropRow,
                                                                        currentPages = latestHomePages
                                                                    )
                                                                }

                                                                Offset(
                                                                    x = gridRect.left + (dropCol + spanW / 2f) * cellW,
                                                                    y = gridRect.top + (dropRow + spanH / 2f) * cellH
                                                                )
                                                            } else {
                                                                itemBoundsMap[item.id]?.center ?: releaseCenter
                                                            }

                                                            val itemToSettle = item
                                                            draggedItem = null
                                                            hoveredFolderTargetId = null
                                                            hoveredGridCell = null
                                                            viewModel.performDragDropTickHaptic()

                                                            settlingDraggedItem = itemToSettle
                                                            scope.launch {
                                                                settlingPosAnim.snapTo(releaseCenter)
                                                                settlingScaleAnim.snapTo(1.16f)
                                                                launch {
                                                                    settlingScaleAnim.animateTo(
                                                                        targetValue = 1f,
                                                                        animationSpec = spring(
                                                                            dampingRatio = 0.80f,
                                                                            stiffness = Spring.StiffnessMedium
                                                                        )
                                                                    )
                                                                }
                                                                settlingPosAnim.animateTo(
                                                                    targetValue = targetCellCenter,
                                                                    initialVelocity = Offset(releaseVelocity.x, releaseVelocity.y),
                                                                    animationSpec = spring(
                                                                        dampingRatio = 0.78f,
                                                                        stiffness = Spring.StiffnessMedium
                                                                    )
                                                                )
                                                                settlingDraggedItem = null
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    // Finger lifted without exceeding 10px hysteresis
                                                    val heldMs = SystemClock.uptimeMillis() - downTimeMs
                                                    if (!quickActionsShown && !jiggleEnteredOnHold && heldMs < qaDelayMs) {
                                                        // TAP (< ~250ms / before Quick Actions timer)
                                                        when (item) {
                                                            is HomeItem.AppShortcut -> {
                                                                if (!latestState.isJiggleMode) {
                                                                    setLaunchOrigin(itemBoundsMap[item.id], hostView)
                                                                    viewModel.launchApp(item.app)
                                                                }
                                                            }
                                                            is HomeItem.AppFolder -> {
                                                                viewModel.openFolder(item)
                                                            }
                                                            is HomeItem.WidgetCard -> {
                                                                if (!latestState.isJiggleMode && !WidgetTapRegistry.dispatch(downRootPos)) {
                                                                    when (item.type) {
                                                                        WidgetType.CLOCK_CALENDAR -> viewModel.openCalendarApp()
                                                                        WidgetType.CALENDAR_MONTH -> viewModel.openCalendarApp()
                                                                        WidgetType.SOLAR_ARC -> viewModel.openWeatherAppOrForecast()
                                                                        WidgetType.WEATHER -> viewModel.openWeatherAppOrForecast()
                                                                        WidgetType.BATTERY_DEVICE -> viewModel.setWallpaperSheetOpen(true)
                                                                        WidgetType.QUICK_APPS -> {
                                                                            latestState.recentApps.firstOrNull()?.let(viewModel::launchApp)
                                                                        }
                                                                        WidgetType.NOTES -> viewModel.searchInKeepNotes("")
                                                                        WidgetType.WORLD_CLOCKS,
                                                                        WidgetType.STOPWATCH_TIMER,
                                                                        WidgetType.NOW_PLAYING,
                                                                        WidgetType.QUICK_CONTROLS -> Unit
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                break
                                            }

                                            // Check 10px hysteresis threshold
                                            val moveDistPx = totalDelta.getDistance()
                                            if (moveDistPx > HYSTERESIS_THRESHOLD_PX) {
                                                if (trackingPullSearchFromIcon) {
                                                    change.consume()
                                                    val next = ((totalDelta.y - HYSTERESIS_THRESHOLD_PX).coerceAtLeast(0f) / pullDistanceThresholdPx)
                                                        .coerceIn(0f, 1f)
                                                    searchRevealProgress = next
                                                    continue
                                                }

                                                // If finger moved > 10px BEFORE ~180ms pickup hold delay elapsed,
                                                // hand off to HorizontalPager (page swipe) or Spotlight Search (1:1 downward pull)!
                                                if (!dragPickupArmed && !quickActionsShown && !jiggleEnteredOnHold) {
                                                    holdTimersJob.cancel()
                                                    pressedItemId = null
                                                    isTouchingGridItem = false
                                                    if (!startedFromDock &&
                                                        totalDelta.y > 0f &&
                                                        totalDelta.y > abs(totalDelta.x) * 1.05f &&
                                                        !latestState.isJiggleMode
                                                    ) {
                                                        searchSettleJob?.cancel()
                                                        trackingPullSearchFromIcon = true
                                                        isFingerDraggingSearch = true
                                                        change.consume()
                                                        val next = ((totalDelta.y - HYSTERESIS_THRESHOLD_PX).coerceAtLeast(0f) / pullDistanceThresholdPx)
                                                            .coerceIn(0f, 1f)
                                                        searchRevealProgress = next
                                                        continue
                                                    } else {
                                                        // Break out so HorizontalPager smoothly scrolls pages
                                                        break
                                                    }
                                                }

                                                if (!isDraggingThisItem) {
                                                    // Cancel Quick Actions & Jiggle timers and transition to DRAG
                                                    holdTimersJob.cancel()
                                                    if (quickActionsShown) {
                                                        viewModel.showAppContextMenu(null)
                                                        viewModel.showFolderContextMenu(null)
                                                        quickActionsShown = false
                                                    }
                                                    isDraggingThisItem = true
                                                    isTouchingGridItem = true
                                                    pressedItemId = null
                                                    dragGrabOffset = downRootPos - initialCenter
                                                    dragFingerRootPos = currentRootPos
                                                    draggedItem = item
                                                    hoveredFolderTargetId = null
                                                    viewModel.performDragPickupTickHaptic()
                                                }

                                                change.consume()
                                                dragFingerRootPos = currentRootPos
                                                val draggedCenter = currentRootPos - dragGrabOffset
                                                val dockRect = dockBarRectInRoot
                                                val isHoveringDock = item is HomeItem.AppShortcut &&
                                                    dockRect != null &&
                                                    ((draggedCenter.x in (dockRect.left - dockVerticalMagnetPx)..(dockRect.right + dockVerticalMagnetPx) &&
                                                        draggedCenter.y in (dockRect.top - dockVerticalMagnetPx)..(dockRect.bottom + dockVerticalMagnetPx)) ||
                                                        (currentRootPos.x in (dockRect.left - dockVerticalMagnetPx)..(dockRect.right + dockVerticalMagnetPx) &&
                                                            currentRootPos.y in (dockRect.top - dockVerticalMagnetPx)..(dockRect.bottom + dockVerticalMagnetPx)))

                                                isHoveringDockBar = isHoveringDock

                                                if (isHoveringDock && item is HomeItem.AppShortcut && dockRect != null) {
                                                    // Inside Dock: never trigger folder behavior or page edge flip
                                                    edgeDwellSide = 0
                                                    occupiedHoverTargetId = null
                                                    hoveredFolderTargetId = null
                                                    hoveredGridCell = null

                                                    // Live reorder when moving an app that is currently in the Dock
                                                    val currentDockList = latestState.dockApps
                                                    if (currentDockList.any { it.packageName == item.app.packageName } && currentDockList.size > 1) {
                                                        val slotCount = currentDockList.size.coerceIn(1, 4)
                                                        val targetX = draggedCenter.x.coerceIn(dockRect.left, dockRect.right)
                                                        val relX = ((targetX - dockRect.left) / dockRect.width.coerceAtLeast(1f))
                                                            .coerceIn(0f, 0.999f)
                                                        val targetDockIdx = (relX * slotCount).toInt().coerceIn(0, slotCount - 1)
                                                        viewModel.reorderDockApp(item.app.packageName, targetDockIdx)
                                                    }
                                                } else {
                                                    // 600ms Edge Dwell detection for page flip while dragging on Home Grid
                                                    val activeHomeIdx = (pagerState.currentPage - 1).coerceAtLeast(0)
                                                    edgeDwellSide = when {
                                                        currentRootPos.x < edgeZoneWidthPx && activeHomeIdx > 0 -> -1
                                                        currentRootPos.x > (pagerWidthPx - edgeZoneWidthPx) &&
                                                            activeHomeIdx < latestHomePageCount - 1 -> 1
                                                        else -> 0
                                                    }

                                                    // Apple-style Dynamic Folder Grouping vs. Grid Displacement
                                                    val activePageItems = latestHomePages.getOrElse(activeHomeIdx) { emptyList() }
                                                    val gridRect = pageGridBoundsMap[activeHomeIdx]
                                                    val targetEntry = activePageItems.firstOrNull { placed ->
                                                        placed.item.id != item.id &&
                                                            itemBoundsMap[placed.item.id]?.contains(draggedCenter) == true
                                                    }

                                                    val now = SystemClock.uptimeMillis()
                                                    if (targetEntry != null) {
                                                        if (occupiedHoverTargetId != targetEntry.item.id) {
                                                            occupiedHoverTargetId = targetEntry.item.id
                                                            occupiedHoverStartMs = now
                                                        }
                                                        val targetRect = itemBoundsMap[targetEntry.item.id]
                                                        val isWithinFolderGroupZone = if (targetRect != null) {
                                                            val dx = abs(draggedCenter.x - targetRect.center.x)
                                                            val dy = abs(draggedCenter.y - targetRect.center.y)
                                                            dx < targetRect.width * 0.36f && dy < targetRect.height * 0.36f
                                                        } else false
                                                        val canGroupIntoFolder = item is HomeItem.AppShortcut &&
                                                            (targetEntry.item is HomeItem.AppShortcut || targetEntry.item is HomeItem.AppFolder)
                                                        val hoverElapsedMs = now - occupiedHoverStartMs

                                                        if (canGroupIntoFolder && (isWithinFolderGroupZone || hoverElapsedMs < OCCUPIED_DISPLACE_DWELL_MS)) {
                                                            // Keep target app stationary underneath finger & highlight folder creation cushion
                                                            hoveredFolderTargetId = targetEntry.item.id
                                                            hoveredGridCell = targetEntry.cellCol to targetEntry.cellRow
                                                        } else if (hoverElapsedMs >= OCCUPIED_DISPLACE_DWELL_MS || !canGroupIntoFolder) {
                                                            // Outer border dwell or widget drag -> push occupied item to nearest free slot
                                                            hoveredFolderTargetId = null
                                                            hoveredGridCell = targetEntry.cellCol to targetEntry.cellRow
                                                            if (!startedFromDock && now - lastReflowTimestamp > 160L) {
                                                                lastReflowTimestamp = now
                                                                viewModel.moveHomeItemToCoordinate(
                                                                    draggedId = item.id,
                                                                    targetPage = activeHomeIdx,
                                                                    targetCol = targetEntry.cellCol,
                                                                    targetRow = targetEntry.cellRow,
                                                                    currentPages = latestHomePages
                                                                )
                                                            }
                                                        }
                                                    } else {
                                                        occupiedHoverTargetId = null
                                                        hoveredFolderTargetId = null
                                                        if (gridRect != null && gridRect.width > 1f && gridRect.height > 1f) {
                                                            val cellW = gridRect.width / GRID_COLUMNS
                                                            val cellH = gridRect.height / GRID_ROWS
                                                            val spanW = item.colSpan.coerceIn(1, GRID_COLUMNS)
                                                            val spanH = item.rowSpan.coerceIn(1, GRID_ROWS)
                                                            val targetCol = ((((draggedCenter.x - gridRect.left) / cellW) - (spanW - 1) * 0.5f).toInt())
                                                                .coerceIn(0, GRID_COLUMNS - spanW)
                                                            val targetRow = ((((draggedCenter.y - gridRect.top) / cellH) - (spanH - 1) * 0.5f).toInt())
                                                                .coerceIn(0, GRID_ROWS - spanH)
                                                            hoveredGridCell = targetCol to targetRow
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } finally {
                                        holdTimersJob.cancel()
                                        pressedItemId = null
                                        isTouchingGridItem = false
                                        isHoveringDockBar = false
                                        hoveredGridCell = null
                                        edgeDwellSide = 0
                                    }
                                } else {
                                    // =========================================================================
                                    // BRANCH B: TOUCH ON WALLPAPER / EMPTY SPACE
                                    // - Stationary ~480ms hold enters Jiggle mode directly (dull thud haptic)
                                    // - Downward drag > 10px pulls down Spotlight Search 1:1 synchronously
                                    // - Horizontal drag > 10px scrolls HorizontalPager
                                    // - Tap < 480ms with movement <= 10px dismisses Jiggle mode / menus
                                    // =========================================================================
                                    var wallpaperJiggleFired = false
                                    var trackingPullSearch = false
                                    var handedOffToHorizontalPager = false
                                    val velocityTracker = VelocityTracker()
                                    velocityTracker.addPosition(down.uptimeMillis, downRootPos)

                                    val wallpaperHoldJob: Job = scope.launch {
                                        delay(WALLPAPER_JIGGLE_HOLD_MS)
                                        if (!trackingPullSearch &&
                                            !handedOffToHorizontalPager &&
                                            latestState.preferences.allowBackgroundLongPressEdit
                                        ) {
                                            wallpaperJiggleFired = true
                                            viewModel.setJiggleMode(true)
                                        }
                                    }

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            val currentRootPos = homeLayerTopLeftInRoot + change.position
                                            val totalDelta = currentRootPos - downRootPos
                                            val moveDistPx = totalDelta.getDistance()
                                            velocityTracker.addPosition(change.uptimeMillis, currentRootPos)

                                            if (change.changedToUpIgnoreConsumed()) {
                                                wallpaperHoldJob.cancel()
                                                if (trackingPullSearch) {
                                                    change.consume()
                                                    val releaseVelY = velocityTracker.calculateVelocity().y
                                                    val releaseProgress = searchRevealProgress.coerceIn(0f, 1f)
                                                    val shouldOpen = releaseProgress > 0.20f ||
                                                        totalDelta.y > pullDistanceThresholdPx * 0.25f ||
                                                        releaseVelY > 520f
                                                    settleSearchTo(
                                                        open = shouldOpen,
                                                        initialVelocityProgressPerSec = releaseVelY / pullDistanceThresholdPx
                                                    )
                                                } else if (!wallpaperJiggleFired &&
                                                    !handedOffToHorizontalPager &&
                                                    moveDistPx <= HYSTERESIS_THRESHOLD_PX
                                                ) {
                                                    // TAP on empty wallpaper
                                                    when {
                                                        latestState.isHomeMenuOpen -> viewModel.setHomeMenuOpen(false)
                                                        latestState.isCustomizePanelOpen -> viewModel.setCustomizePanelOpen(false)
                                                        latestState.isJiggleMode -> viewModel.setJiggleMode(false)
                                                    }
                                                }
                                                break
                                            }

                                            if (moveDistPx > HYSTERESIS_THRESHOLD_PX) {
                                                wallpaperHoldJob.cancel()
                                                if (!trackingPullSearch && !handedOffToHorizontalPager) {
                                                    if (totalDelta.y > 0f &&
                                                        totalDelta.y > abs(totalDelta.x) * 1.05f &&
                                                        !latestState.isJiggleMode
                                                    ) {
                                                        searchSettleJob?.cancel()
                                                        trackingPullSearch = true
                                                        isFingerDraggingSearch = true
                                                    } else if (abs(totalDelta.x) >= abs(totalDelta.y)) {
                                                        handedOffToHorizontalPager = true
                                                        break
                                                    }
                                                }

                                                if (trackingPullSearch) {
                                                    change.consume()
                                                    val next = ((totalDelta.y - HYSTERESIS_THRESHOLD_PX).coerceAtLeast(0f) / pullDistanceThresholdPx)
                                                        .coerceIn(0f, 1f)
                                                    searchRevealProgress = next
                                                }
                                            }
                                        }
                                    } finally {
                                        wallpaperHoldJob.cancel()
                                    }
                                }
                            }
                        }
                ) {
                    val isTransitioningToSidePage = rawPageChromeVisibility < 0.999f
                    val pagerLayerZ = if (isTransitioningToSidePage) 2f else 1f
                    val dockLayerZ = if (isTransitioningToSidePage) 0.5f else 2f

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(pagerLayerZ)
                            .nestedScroll(edgeOverscrollConnection)
                            .offset { IntOffset(edgeOverscrollAnim.value.roundToInt(), 0) }
                    ) {
                        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                        // Velocity-aware paging: a slow drag settles gently, a hard flick snaps fast, everything eases (critically
                        // damped springs, so it never feels boxy or bouncy) and starts from the finger's own speed.
                        val snapDistance = androidx.compose.foundation.pager.PagerSnapDistance.atMost(1)
                        val flingGentle = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                            state = pagerState, pagerSnapDistance = snapDistance,
                            snapAnimationSpec = spring(dampingRatio = 1f, stiffness = 380f), snapPositionalThreshold = 0.35f
                        )
                        val flingMedium = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                            state = pagerState, pagerSnapDistance = snapDistance,
                            snapAnimationSpec = spring(dampingRatio = 1f, stiffness = 800f), snapPositionalThreshold = 0.3f
                        )
                        val flingQuick = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                            state = pagerState, pagerSnapDistance = snapDistance,
                            snapAnimationSpec = spring(dampingRatio = 1f, stiffness = 1500f), snapPositionalThreshold = 0.25f
                        )
                        val flingFast = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                            state = pagerState, pagerSnapDistance = snapDistance,
                            snapAnimationSpec = spring(dampingRatio = 1f, stiffness = 2600f), snapPositionalThreshold = 0.2f
                        )
                        val adaptiveFling = remember(flingGentle, flingMedium, flingQuick, flingFast, density) {
                            object : androidx.compose.foundation.gestures.TargetedFlingBehavior {
                                override suspend fun androidx.compose.foundation.gestures.ScrollScope.performFling(
                                    initialVelocity: Float,
                                    onRemainingDistanceUpdated: (Float) -> Unit
                                ): Float {
                                    val dpPerSec = kotlin.math.abs(initialVelocity) / density.density
                                    val chosen = when {
                                        dpPerSec < 350f -> flingGentle
                                        dpPerSec < 1100f -> flingMedium
                                        dpPerSec < 2600f -> flingQuick
                                        else -> flingFast
                                    }
                                    return with(chosen) { performFling(initialVelocity, onRemainingDistanceUpdated) }
                                }
                            }
                        }
                        HorizontalPager(
                            state = pagerState,
                            // A page settle can always be caught mid-flight with a new swipe (even when a finger lands on an icon); only a real
                            // icon pickup / drag locks paging.
                            userScrollEnabled = (!isTouchingGridItem || pagerState.isScrollInProgress) && draggedItem == null && !isFingerDraggingSearch,
                            flingBehavior = adaptiveFling,
                            modifier = Modifier.fillMaxSize()
                        ) { pageIndex ->
                                when {
                                    pageIndex == 0 -> TodayViewPage(
                                        state = state,
                                        onLaunchApp = viewModel::launchApp,
                                        onPickFeaturedPhoto = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onOpenCalendar = viewModel::openCalendarApp,
                                        onOpenWeather = viewModel::openWeatherAppOrForecast,
                                        onOpenStory = viewModel::openNewsStory,
                                        onOpenWallpaper = { viewModel.setWallpaperSheetOpen(true) },
                                        onScrollStateChanged = { isTodayViewScrolling = it }
                                    )
                                    pageIndex == totalPages - 1 -> AppLibraryPage(
                                        allApps = state.allApps,
                                        recentApps = state.recentApps,
                                        categorizedApps = state.categorizedApps,
                                        isSearchActive = isAppLibrarySearchActive,
                                        onSetSearchActive = { isAppLibrarySearchActive = it },
                                        pullProgress = appLibraryPull.value,
                                        onLaunchApp = { app ->
                                            isAppLibrarySearchActive = false
                                            viewModel.launchApp(app)
                                        },
                                        onLongClickApp = viewModel::showAppContextMenu,
                                        onOpenCategoryFolder = { title, apps, originRect ->
                                            pendingLibraryOriginRect = originRect
                                            viewModel.openLibraryFolder(title, apps)
                                        },
                                        onAtTopChanged = { isAppLibraryAtTop = it },
                                        onScrollStateChanged = { isAppLibraryScrolling = it }
                                    )
                                    else -> {
                                        val homePageIdx = pageIndex - 1
                                        val placedItems = homePages.getOrElse(homePageIdx) { emptyList() }
                                        StrictHomeGridPage(
                                            placedItems = placedItems,
                                            state = state,
                                            unlockProgress = unlockFlyInProgress.value,
                                            pressedItemId = pressedItemId,
                                            draggedItem = draggedItem,
                                            settlingItem = settlingDraggedItem,
                                            hoveredFolderTargetId = hoveredFolderTargetId,
                                            hoveredGridCell = if (pagerState.currentPage - 1 == homePageIdx) hoveredGridCell else null,
                                            onUpdateGridBounds = { rect -> pageGridBoundsMap[homePageIdx] = rect },
                                            onUpdateBounds = { id, rect -> itemBoundsMap[id] = rect },
                                            onLaunchApp = viewModel::launchApp,
                                            onHideApp = viewModel::promptRemoveApp,
                                            onOpenFolder = viewModel::openFolder,
                                            onUngroupFolder = { folder -> viewModel.ungroupFolder(folder.id) },
                                            onOpenWallpaper = { viewModel.setWallpaperSheetOpen(true) },
                                            onRemoveWidget = viewModel::toggleWidget,
                                            onCycleWidgetSpan = viewModel::cycleWidgetSpanSize
                                        )
                                    }
                                }
                            }
                        }
                        }

                        // Dock stays aligned at bottom center inside the gesture Box, below Pager Z on side swipes
                    // Smoothly slides down/up based on how far leftmost (Widgets) or rightmost (App Library) pages are slid,
                    // staying behind the leftmost and rightmost pages while they transition in front.
                    if (homeChromeVisibility > 0.005f) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .zIndex(dockLayerZ)
                                .padding(bottom = navBottom + 10.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(HomeGridMetrics.pillGap)
                        ) {
                            // Stationary layout anchor that records the exact pixel coordinates for UnifiedMorphingSearchPill
                            Spacer(
                                modifier = Modifier
                                    .width(88.dp)
                                    .height(30.dp)
                                    .onGloballyPositioned { coords ->
                                        val rect = coords.boundsInRoot()
                                        if (rect.width > 0f && rect.height > 0f) {
                                            homeSearchPillRect = rect
                                        }
                                    }
                            )

                            // Clear Frosted Liquid Glass Dock (supports dragging apps in/out and reordering with no folders)
                            val dockFlyIn = unlockFlyInProgress.value
                            val dockEdgeSlideOffsetPx = with(density) { (1f - homeChromeVisibility) * 145.dp.toPx() }
                            val currentDockTranslationYPx = with(density) {
                                (1f - dockFlyIn) * 90.dp.toPx()
                            } + dockEdgeSlideOffsetPx

                            BoxWithConstraints(
                                modifier = Modifier
                                    .testTag("dock_bar")
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .onGloballyPositioned { coords ->
                                        val rect = coords.boundsInRoot()
                                        if (rect.width > 0f && rect.height > 0f) {
                                            dockBarRectInRoot = rect
                                        }
                                    }
                                    .offset { IntOffset(0, currentDockTranslationYPx.roundToInt()) }
                                    .graphicsLayer {
                                        alpha = (dockFlyIn * homeChromeVisibility * (1f - activeSearchProgress * 0.85f) * (1f - appLibraryPull.value))
                                            .coerceIn(0f, 1f)
                                        translationY = appLibraryPull.value * 120.dp.toPx()
                                    }
                            ) {
                                val dockPaneAlpha = (dockFlyIn * homeChromeVisibility * (1f - activeSearchProgress * 0.85f) * (1f - appLibraryPull.value)).coerceIn(0f, 1f)
                                CompositionLocalProvider() {
                                if (state.preferences.showDockBackground) {
                                    QweaLiquidGlassBackground(
                                        shape = RoundedCornerShape(34.dp),
                                        highContrast = false,
                                        borderWidth = if (isHoveringDockBar) 1.5.dp else 0.9.dp,
                                        highlightColor = if (isHoveringDockBar) IslandCyan else null
                                    )
                                }
                                // The dock sits 14dp in from the screen edge and the grid 16dp, so a 2dp inset makes the Row exactly as
                                // wide as the grid; every dock slot is then one grid column wide and the icons sit right under them.
                                val dockSlotWidth = (maxWidth - 4.dp) / GRID_COLUMNS
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    state.dockApps.forEachIndexed { idx, app ->
                                        key(app.packageName) {
                                            val dockItemId = "app:${app.appKey}"
                                            val isFloatingDockApp = draggedItem?.id == dockItemId || settlingDraggedItem?.id == dockItemId
                                            CompositionLocalProvider() {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .width(dockSlotWidth)
                                                    .onGloballyPositioned { coords ->
                                                        // Subtract parent Row's graphicsLayer translationY so recorded Dock item
                                                        // bounds always reflect the resting screen position after fly-in completes
                                                        val raw = coords.boundsInRoot()
                                                        dockItemBoundsMap[app.packageName] = raw.translate(
                                                            translateX = 0f,
                                                            translateY = -currentDockTranslationYPx
                                                        )
                                                    }
                                                    .graphicsLayer {
                                                        alpha = if (isFloatingDockApp) 0f else 1f
                                                    }
                                            ) {
                                                AppShortcutTile(
                                                    app = app,
                                                    index = idx,
                                                    isJiggleMode = state.isJiggleMode,
                                                    showLabel = false,
                                                    iconSize = HomeGridMetrics.iconSize,
                                                    isPressedOverride = pressedItemId == dockItemId,
                                                    enableBuiltinLongClick = false,
                                                    onClick = {
                                                        if (!state.isJiggleMode) {
                                                            setLaunchOrigin(dockItemBoundsMap[app.packageName], hostView)
                                                            viewModel.launchApp(app)
                                                        }
                                                    },
                                                    onLongClick = {},
                                                    onRemoveClick = { viewModel.pinOrUnpinDock(app) }
                                                )
                                            }
                                            }
                                        }
                                    }
                                }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val innerLocalsState = remember { mutableStateOf(homeLocalsSnapshot) }
    val innerContentState = remember { mutableStateOf(homeLayerContent) }
    SideEffect {
        innerLocalsState.value = homeLocalsSnapshot
        innerContentState.value = homeLayerContent
    }

    CompositionLocalProvider(
        LocalIconVisualConfig provides iconVisualConfig,
        LocalWallpaperDynamicPalette provides wallpaperDynamicPalette,
        LocalLiquidGlassTweaks provides liquidGlassTweaks,
        LocalLiquidGlassBackdrop provides liquidGlassBackdropState,
        LocalQweaBackdropView provides qweaBackdropView,
        LocalQweaModalBackdropView provides (qweaModalBackdropMirror ?: qweaHomeContentView),
        LocalIsSystemWallpaper provides isSystemWallpaper,
        LocalHasBackdropWallpaper provides hasBackdropWallpaper,
        LocalBackdropContentVersion provides effectiveBackdropVersion,
        LocalIsGlassBackdropMoving provides isGlassBackdropMoving
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isSystemWallpaper) Color.Transparent else Color(0xFF070912))
        ) {
            // Wallpaper + Main Home Layer: hosted inside FrameLayout so ModalBackdropMirrorView can draw sharp
            // wallpaper + Home icons/dock beneath Modals & Folders even when blurred on screen.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && effectiveBlurDp > 0.5.dp) {
                            Modifier.blur(effectiveBlurDp)
                        } else {
                            Modifier
                        }
                    )
            ) {
                if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
                    homeLayerContent()
                } else {
                    AndroidView(
                        factory = { ctx ->
                            val composeLayer = ComposeView(ctx).apply {
                                setViewCompositionStrategy(
                                    ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
                                )
                                setContent {
                                    val locals = innerLocalsState.value
                                    val content = innerContentState.value
                                    CompositionLocalProvider(
                                        LocalIconVisualConfig provides locals.iconVisualConfig,
                                        LocalWallpaperDynamicPalette provides locals.wallpaperDynamicPalette,
                                        LocalLiquidGlassTweaks provides locals.liquidGlassTweaks,
                                        LocalLiquidGlassBackdrop provides locals.liquidGlassBackdropState,
                                        LocalQweaBackdropView provides locals.qweaBackdropView,
                                        LocalIsSystemWallpaper provides locals.isSystemWallpaper,
                                        LocalHasBackdropWallpaper provides locals.hasBackdropWallpaper,
                                        LocalBackdropContentVersion provides locals.backdropContentVersion,
                                        LocalIsGlassBackdropMoving provides locals.isGlassBackdropMoving
                                    ) {
                                        content()
                                    }
                                }
                            }
                            FrameLayout(ctx).apply {
                                clipChildren = false
                                clipToPadding = false
                                addView(
                                    composeLayer,
                                    FrameLayout.LayoutParams(
                                        FrameLayout.LayoutParams.MATCH_PARENT,
                                        FrameLayout.LayoutParams.MATCH_PARENT
                                    )
                                )
                                qweaHomeContentView = this
                            }
                        },
                        update = { container ->
                            qweaHomeContentView = container
                        },
                        onRelease = {
                            qweaHomeContentView = null
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Floating Dragged Item OR Velocity-Handoff Settling Item (1:1 finger tracking + spring settle)
            val floatingItem = draggedItem ?: settlingDraggedItem
            if (floatingItem != null) {
                Box(modifier = Modifier.fillMaxSize().zIndex(4.2f)) {
                    val floatingCenter = if (draggedItem != null) {
                        dragFingerRootPos - dragGrabOffset
                    } else {
                        settlingPosAnim.value
                    }
                    val activeScale = if (draggedItem != null) {
                        dragPickupScale
                    } else {
                        settlingScaleAnim.value
                    }

                    when (floatingItem) {
                        is HomeItem.AppShortcut -> {
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (floatingCenter.x - 32.dp.toPx()).roundToInt(),
                                            (floatingCenter.y - 32.dp.toPx()).roundToInt()
                                        )
                                    }
                                    .graphicsLayer {
                                        scaleX = activeScale
                                        scaleY = activeScale
                                    }
                            ) {
                                SquircleAppIcon(
                                    fittedIcon = floatingItem.app.fittedIcon,
                                    foregroundGlyph = floatingItem.app.foregroundGlyph,
                                    drawable = floatingItem.app.icon,
                                    packageName = floatingItem.app.packageName,
                                    label = floatingItem.app.label,
                                    size = 64.dp,
                                    cornerRadius = 17.dp,
                                    isHighlighted = hoveredFolderTargetId != null
                                )
                            }
                        }
                        is HomeItem.AppFolder -> {
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (floatingCenter.x - 32.dp.toPx()).roundToInt(),
                                            (floatingCenter.y - 32.dp.toPx()).roundToInt()
                                        )
                                    }
                                    .graphicsLayer {
                                        scaleX = activeScale
                                        scaleY = activeScale
                                    }
                            ) {
                                FolderTile(
                                    folder = floatingItem,
                                    isJiggleMode = false,
                                    iconSize = HomeGridMetrics.iconSize,
                                    enableBuiltinLongClick = false,
                                    onClick = {},
                                    onLongClick = {}
                                )
                            }
                        }
                        is HomeItem.WidgetCard -> {
                            val wWidth = 164.dp
                            val wHeight = when (floatingItem.spanSize.rowSpan) {
                                1 -> 82.dp
                                2 -> 154.dp
                                else -> 228.dp
                            }
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (floatingCenter.x - (wWidth.toPx() / 2f)).roundToInt(),
                                            (floatingCenter.y - (wHeight.toPx() / 2f)).roundToInt()
                                        )
                                    }
                                    .width(wWidth)
                                    .height(wHeight)
                                    .graphicsLayer {
                                        scaleX = 1f + (activeScale - 1f) * 0.45f
                                        scaleY = 1f + (activeScale - 1f) * 0.45f
                                        alpha = 0.94f
                                    }
                            ) {
                                HomeWidgetCard(
                                    type = floatingItem.type,
                                    spanSize = floatingItem.spanSize,
                                    state = state,
                                    isJiggleMode = false,
                                    fillCellBounds = true,
                                    onLaunchApp = {},
                                    onOpenWallpaperPicker = {}
                                )
                            }
                        }
                    }
                }
            }


            if (GlassAlign.editing) {
                GlassAlignOverlay(onDone = { GlassAlign.save(context); GlassAlign.editing = false })
            }

            // Edit / Settings / Done bar. It lives OUTSIDE the home layer on purpose: its glass bends the Home UI behind it, and the
            // home layer is what that glass captures - inside it, the bar would capture itself and crash.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(3.5f)
                    .padding(top = safeTopPadding)
            ) {
                AnimatedVisibility(
                    visible = state.isJiggleMode,
                    enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
                    exit = fadeOut(tween(140)) + slideOutVertically { -it / 2 },
                    modifier = Modifier
                        .zIndex(3f)
                        .onGloballyPositioned { coords ->
                            jiggleTopBarBottomInRoot = coords.boundsInRoot().bottom
                        }
                ) {
                    JiggleTopActionBar(
                        onEditClick = {
                            viewModel.setHomeMenuOpen(!latestState.isHomeMenuOpen)
                        },
                        onSettingsClick = { viewModel.setLauncherSettingsScreenOpen(true) },
                        onDoneClick = { viewModel.setJiggleMode(false) }
                    )
                }

            }

            // Smooth Origin-to-Center Morphing Folder Overlay Modal (supports drag reorder & drag-out onto Home/Dock)
            val folderToRender = activeAnimatedFolder
            if (folderToRender != null && folderAnimProgress.value > 0.01f) {
                Box(modifier = Modifier.fillMaxSize().zIndex(4f)) {
                    FolderOverlayModal(
                        folder = folderToRender,
                        originRect = activeFolderOriginRect,
                        animProgress = folderAnimProgress.value,
                        isJiggleMode = state.isJiggleMode,
                        isReadOnly = state.isOpenFolderFromLibrary,
                        isEditingTitleInline = state.isEditingFolderTitleInline,
                        fallbackTitle = state.newFolderFallbackTitle,
                        onDismiss = { viewModel.openFolder(null) },
                        onLaunchApp = viewModel::launchApp,
                        onRemoveAppFromGroup = { app -> viewModel.removeAppFromGroup(app, folderToRender.id) },
                        onLongClickApp = { app -> viewModel.showAppContextMenu(app) },
                        onRequestRename = { viewModel.startInlineFolderRename(folderToRender) },
                        onCommitInlineTitle = { typedTitle, closeAfter ->
                            viewModel.commitInlineFolderTitle(folderToRender.id, typedTitle, closeAfter)
                        },
                        onUngroup = { viewModel.ungroupFolder(folderToRender.id) },
                        onReorderAppInFolder = { appKey, targetIndex ->
                            viewModel.reorderAppInFolder(folderToRender.id, appKey, targetIndex)
                        },
                        onDragPickupHaptic = { viewModel.performDragPickupTickHaptic() },
                        onDragDropHaptic = { viewModel.performDragDropTickHaptic() },
                        onDragOutStart = { app, fingerRootPos, grabOffset ->
                            draggingOutFolderId = folderToRender.id
                            dragGrabOffset = grabOffset
                            dragFingerRootPos = fingerRootPos
                            draggedItem = HomeItem.AppShortcut(app)
                            hoveredFolderTargetId = null
                            hoveredGridCell = null
                            isHoveringDockBar = false
                            edgeDwellSide = 0
                        },
                        onDragOutMove = { currentRootPos ->
                            dragFingerRootPos = currentRootPos
                            val draggedCenter = currentRootPos - dragGrabOffset
                            val dockRect = dockBarRectInRoot
                            val isHoveringDock = dockRect != null &&
                                ((draggedCenter.x in (dockRect.left - dockVerticalMagnetPx)..(dockRect.right + dockVerticalMagnetPx) &&
                                    draggedCenter.y in (dockRect.top - dockVerticalMagnetPx)..(dockRect.bottom + dockVerticalMagnetPx)) ||
                                    (currentRootPos.x in (dockRect.left - dockVerticalMagnetPx)..(dockRect.right + dockVerticalMagnetPx) &&
                                        currentRootPos.y in (dockRect.top - dockVerticalMagnetPx)..(dockRect.bottom + dockVerticalMagnetPx)))

                            isHoveringDockBar = isHoveringDock
                            if (isHoveringDock) {
                                edgeDwellSide = 0
                                hoveredFolderTargetId = null
                                hoveredGridCell = null
                            } else {
                                val activeHomeIdx = (pagerState.currentPage - 1).coerceAtLeast(0)
                                edgeDwellSide = when {
                                    currentRootPos.x < edgeZoneWidthPx && activeHomeIdx > 0 -> -1
                                    currentRootPos.x > (pagerWidthPx - edgeZoneWidthPx) &&
                                        activeHomeIdx < latestHomePageCount - 1 -> 1
                                    else -> 0
                                }

                                val activePageItems = latestHomePages.getOrElse(activeHomeIdx) { emptyList() }
                                val targetEntry = activePageItems.firstOrNull { placed ->
                                    placed.item.id != folderToRender.id &&
                                        (placed.item is HomeItem.AppShortcut || placed.item is HomeItem.AppFolder) &&
                                        itemBoundsMap[placed.item.id]?.contains(draggedCenter) == true
                                }
                                if (targetEntry != null) {
                                    hoveredFolderTargetId = targetEntry.item.id
                                    hoveredGridCell = targetEntry.cellCol to targetEntry.cellRow
                                } else {
                                    hoveredFolderTargetId = null
                                    val gridRect = pageGridBoundsMap[activeHomeIdx]
                                    if (gridRect != null && gridRect.width > 1f && gridRect.height > 1f) {
                                        val cellW = gridRect.width / GRID_COLUMNS
                                        val cellH = gridRect.height / GRID_ROWS
                                        val targetCol = ((draggedCenter.x - gridRect.left) / cellW).toInt()
                                            .coerceIn(0, GRID_COLUMNS - 1)
                                        val targetRow = ((draggedCenter.y - gridRect.top) / cellH).toInt()
                                            .coerceIn(0, GRID_ROWS - 1)
                                        hoveredGridCell = targetCol to targetRow
                                    }
                                }
                            }
                        },
                        onDragOutDrop = { app, releaseRootPos, grabOffset, releaseVelocity ->
                            val sourceGroupId = draggingOutFolderId ?: folderToRender.id
                            val releaseCenter = releaseRootPos - grabOffset
                            val activeHomeIdx = (pagerState.currentPage - 1).coerceAtLeast(0)
                            val dockRect = dockBarRectInRoot
                            val isReleasedInDock = dockRect != null &&
                                ((releaseCenter.x in (dockRect.left - dockVerticalMagnetPx)..(dockRect.right + dockVerticalMagnetPx) &&
                                    releaseCenter.y in (dockRect.top - dockVerticalMagnetPx)..(dockRect.bottom + dockVerticalMagnetPx)) ||
                                    (releaseRootPos.x in (dockRect.left - dockVerticalMagnetPx)..(dockRect.right + dockVerticalMagnetPx) &&
                                        releaseRootPos.y in (dockRect.top - dockVerticalMagnetPx)..(dockRect.bottom + dockVerticalMagnetPx)))

                            val folderOriginPos = latestHomePages.withIndex().firstNotNullOfOrNull { (pIdx, itemsOnPage) ->
                                itemsOnPage.firstOrNull { it.item.id == sourceGroupId }?.let { placed ->
                                    GridCellPosition(pageIndex = pIdx, col = placed.cellCol, row = placed.cellRow)
                                }
                            }

                            isHoveringDockBar = false
                            edgeDwellSide = 0
                            draggingOutFolderId = null

                            if (isReleasedInDock && dockRect != null) {
                                val currentDockList = latestState.dockApps
                                val slotCount = (currentDockList.size + 1).coerceIn(1, 4)
                                val targetX = releaseCenter.x.coerceIn(dockRect.left, dockRect.right)
                                val relX = ((targetX - dockRect.left) / dockRect.width.coerceAtLeast(1f)).coerceIn(0f, 0.999f)
                                val dropDockIdx = (relX * slotCount).toInt().coerceIn(0, slotCount - 1)

                                viewModel.detachAppFromFolderToDock(
                                    groupId = sourceGroupId,
                                    app = app,
                                    targetDockIndex = dropDockIdx,
                                    originGridPos = folderOriginPos,
                                    currentPages = latestHomePages
                                )

                                val slotWidth = dockRect.width / slotCount
                                val targetDockCenter = Offset(
                                    x = dockRect.left + (dropDockIdx + 0.5f) * slotWidth,
                                    y = dockRect.center.y
                                )
                                val settleItem = HomeItem.AppShortcut(app)
                                draggedItem = null
                                hoveredFolderTargetId = null
                                hoveredGridCell = null
                                viewModel.performDragDropTickHaptic()

                                settlingDraggedItem = settleItem
                                scope.launch {
                                    settlingPosAnim.snapTo(releaseCenter)
                                    settlingScaleAnim.snapTo(1.16f)
                                    launch {
                                        settlingScaleAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                    settlingPosAnim.animateTo(
                                        targetValue = targetDockCenter,
                                        initialVelocity = releaseVelocity,
                                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                                    )
                                    settlingDraggedItem = null
                                }
                            } else {
                                val targetFolderId = hoveredFolderTargetId
                                val activePageItems = latestHomePages.getOrElse(activeHomeIdx) { emptyList() }
                                val mergeTarget = targetFolderId?.let { tid ->
                                    activePageItems.firstOrNull { it.item.id == tid }?.item
                                }
                                if (mergeTarget != null) {
                                    viewModel.detachAppFromFolderToHomeTarget(sourceGroupId, app, mergeTarget)
                                    viewModel.performDragDropTickHaptic()
                                    draggedItem = null
                                    hoveredFolderTargetId = null
                                    hoveredGridCell = null
                                } else {
                                    val gridRect = pageGridBoundsMap[activeHomeIdx]
                                    val targetCellCenter = if (gridRect != null && gridRect.width > 1f && gridRect.height > 1f) {
                                        val cellW = gridRect.width / GRID_COLUMNS
                                        val cellH = gridRect.height / GRID_ROWS
                                        val dropCol = ((releaseCenter.x - gridRect.left) / cellW).toInt()
                                            .coerceIn(0, GRID_COLUMNS - 1)
                                        val dropRow = ((releaseCenter.y - gridRect.top) / cellH).toInt()
                                            .coerceIn(0, GRID_ROWS - 1)
                                        viewModel.detachAppFromFolderToGrid(
                                            groupId = sourceGroupId,
                                            app = app,
                                            targetPage = activeHomeIdx,
                                            targetCol = dropCol,
                                            targetRow = dropRow,
                                            currentPages = latestHomePages
                                        )
                                        Offset(
                                            x = gridRect.left + (dropCol + 0.5f) * cellW,
                                            y = gridRect.top + (dropRow + 0.5f) * cellH
                                        )
                                    } else {
                                        viewModel.detachAppFromFolderToGrid(
                                            groupId = sourceGroupId,
                                            app = app,
                                            targetPage = activeHomeIdx,
                                            targetCol = 0,
                                            targetRow = 0,
                                            currentPages = latestHomePages
                                        )
                                        releaseCenter
                                    }

                                    val settleItem = HomeItem.AppShortcut(app)
                                    draggedItem = null
                                    hoveredFolderTargetId = null
                                    hoveredGridCell = null
                                    viewModel.performDragDropTickHaptic()

                                    settlingDraggedItem = settleItem
                                    scope.launch {
                                        settlingPosAnim.snapTo(releaseCenter)
                                        settlingScaleAnim.snapTo(1.16f)
                                        launch {
                                            settlingScaleAnim.animateTo(
                                                targetValue = 1f,
                                                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium)
                                            )
                                        }
                                        settlingPosAnim.animateTo(
                                            targetValue = targetCellCenter,
                                            initialVelocity = releaseVelocity,
                                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                                        )
                                        settlingDraggedItem = null
                                    }
                                }
                            }
                        },
                        onDragOutCancel = {
                            draggingOutFolderId = null
                            draggedItem = null
                            hoveredFolderTargetId = null
                            hoveredGridCell = null
                            isHoveringDockBar = false
                            edgeDwellSide = 0
                        }
                    )
                }
            }

            // Top-Left Edit Popover Menu (ONLY shown when pressing the Edit button)
            AnimatedVisibility(
                visible = state.isHomeMenuOpen,
                enter = fadeIn(tween(160)) + scaleIn(
                    initialScale = 0.88f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                ),
                exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.90f),
                modifier = Modifier.zIndex(4.5f)
            ) {
                EditHomePopoverMenu(
                    onDismiss = { viewModel.setHomeMenuOpen(false) },
                    onAddWidget = { viewModel.setWidgetGalleryOpen(true) },
                    onCustomize = { viewModel.setCustomizePanelOpen(true) },
                    onEditWallpaper = { viewModel.setWallpaperSheetOpen(true) },
                    onEditPages = { viewModel.setSettingsSheetOpen(true) }
                )
            }

            // Bottom Customize Panel (Default / Dark / Glass / Tinted + Non-Main Transparency Filter)
            AnimatedVisibility(
                visible = state.isCustomizePanelOpen,
                enter = fadeIn(tween(180)) + slideInVertically(
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                ) { it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically { it / 2 },
                modifier = Modifier.zIndex(4.5f)
            ) {
                HomeCustomizeBottomPanel(
                    state = state,
                    onDismiss = { viewModel.setCustomizePanelOpen(false) },
                    onSelectAppearanceStyle = viewModel::setIconAppearanceStyle,
                    onToggleWallpaperDim = viewModel::toggleWallpaperDimmed,
                    onToggleLargeIcons = viewModel::toggleLargeIcons,
                    onTintHueChange = viewModel::setTintHue,
                    onNonMainTransparencyChange = viewModel::setNonMainTransparencyFilter,
                    onSurfaceBlurChange = viewModel::setSurfaceBlurIntensity,
                    onSelectIconPack = viewModel::setIconPackMode,
                    onSelectCustomIconPack = viewModel::setCustomIconPack
                )
            }

            // App Context Menu Overlay (Quick Actions)
            AnimatedVisibility(
                visible = state.contextMenuApp != null,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f),
                modifier = Modifier.zIndex(7f)
            ) {
                state.contextMenuApp?.let { app ->
                    val isPinned = state.dockApps.any { it.packageName == app.packageName }
                    AppContextMenuModal(
                        app = app,
                        isPinnedToDock = isPinned,
                        hasExistingGroups = state.appFolders.isNotEmpty(),
                        onDismiss = { viewModel.showAppContextMenu(null) },
                        onCreateNewGroup = { viewModel.createGroupWithSingleApp(app) },
                        onAddToGroup = { viewModel.openGroupPickerForApp(app) },
                        onToggleDockPin = { viewModel.pinOrUnpinDock(app) },
                        onOpenAppInfo = { viewModel.openAppInfo(app) },
                        onEnterJiggleMode = { viewModel.setJiggleMode(true) },
                        onHideFromHome = { viewModel.promptRemoveApp(app) }
                    )
                }
            }

            // Remove App Prompt Modal (Remove Shortcut vs Delete App)
            AnimatedVisibility(
                visible = state.removingAppPrompt != null,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f),
                modifier = Modifier.zIndex(7.5f)
            ) {
                state.removingAppPrompt?.let { app ->
                    RemoveAppPromptModal(
                        app = app,
                        onDismiss = { viewModel.promptRemoveApp(null) },
                        onRemoveShortcut = { viewModel.hideAppFromHome(app) },
                        onDeleteApp = { viewModel.deleteApp(app) }
                    )
                }
            }

            // Folder Context Menu Overlay (Quick Actions)
            AnimatedVisibility(
                visible = state.contextMenuFolder != null,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f),
                modifier = Modifier.zIndex(7f)
            ) {
                state.contextMenuFolder?.let { folder ->
                    FolderContextMenuModal(
                        folder = folder,
                        onDismiss = { viewModel.showFolderContextMenu(null) },
                        onRename = { viewModel.openRenameFolder(folder) },
                        onEnterJiggleMode = { viewModel.setJiggleMode(true) },
                        onUngroup = { viewModel.ungroupFolder(folder.id) }
                    )
                }
            }

            // Group Picker Modal
            AnimatedVisibility(
                visible = state.groupPickerForApp != null,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f),
                modifier = Modifier.zIndex(7.5f)
            ) {
                state.groupPickerForApp?.let { app ->
                    GroupPickerModal(
                        app = app,
                        folders = state.appFolders,
                        onDismiss = { viewModel.openGroupPickerForApp(null) },
                        onSelectGroup = { folder -> viewModel.addAppToGroup(app, folder.id) },
                        onCreateNewGroup = { viewModel.createGroupWithSingleApp(app) }
                    )
                }
            }

            // Rename Group Modal
            AnimatedVisibility(
                visible = state.renamingFolder != null,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f),
                modifier = Modifier.zIndex(7.5f)
            ) {
                state.renamingFolder?.let { folder ->
                    RenameGroupModal(
                        folder = folder,
                        onDismiss = { viewModel.openRenameFolder(null) },
                        onConfirmRename = { newTitle -> viewModel.renameGroup(folder.id, newTitle) }
                    )
                }
            }

            // Continuous Finger-Tracked Spotlight Search Overlay (Scrollable Results & Backdrop)
            val pullThresholdPx = with(density) { 250.dp.toPx() }
            if (activeSearchProgress > 0.005f || state.isSpotlightOpen) {
                Box(modifier = Modifier.fillMaxSize().zIndex(5f)) {
                    SpotlightSearchOverlay(
                        state = state,
                        revealProgress = activeSearchProgress,
                        onDismiss = {
                            settleSearchTo(open = false)
                        },
                        onDragDismissDelta = { dy ->
                            searchSettleJob?.cancel()
                            isFingerDraggingSearch = true
                            searchRevealProgress = (searchRevealProgress + dy / pullThresholdPx).coerceIn(0f, 1f)
                        },
                        onEndDragDismiss = {
                            val shouldKeepOpen = searchRevealProgress > 0.68f
                            settleSearchTo(open = shouldKeepOpen)
                        },
                        onLaunchApp = viewModel::launchApp,
                        onSearchWeb = viewModel::searchWebInDefaultBrowser,
                        onSearchKeepNotes = viewModel::searchInKeepNotes,
                        onCreateKeepNote = viewModel::createKeepNoteAndOpen,
                        onOpenFile = viewModel::openFileFromSpotlight,
                        onScanDocument = viewModel::openDocumentScanner,
                        searchResults = searchOutput.results,
                        searchResultsQuery = searchOutput.query,
                        onOpenSearchResult = viewModel::openSearchResult,
                        searchScope = searchScope,
                        showSearchAccessPrompt = searchAccessMissing,
                        onAllowSearchAccess = {
                            val needed = viewModel.searchPermissionsToRequest()
                            if (needed.isEmpty()) viewModel.onSearchSourcesChanged() else searchPermissionLauncher.launch(needed)
                        },
                        onQuickAction = viewModel::runQuickAction,
                        onSendSms = viewModel::sendQuickSms,
                        onRequestSmsPermission = { onResult ->
                            smsContinuation = onResult
                            smsPermissionLauncher.launch(android.Manifest.permission.SEND_SMS)
                        },
                        onSmsFallback = viewModel::openMessagesWithText
                    )
                }
            }

            // Single Unified Morphing Search Pill (expands & moves from exact Home Pill spot above Dock to Search Bar and back)
            val showRestingPillOrDots = state.preferences.showHomeSearchPill || showPageDots
            if ((customizeChromeFactor > 0.005f && showRestingPillOrDots && kotlin.math.abs(pillPageSlideFraction) < 1f) || activeSearchProgress > 0.005f || state.isSpotlightOpen) {
                val searchPillZ = when {
                    activeSearchProgress > 0.005f || state.isSpotlightOpen -> 6f
                    rawPageChromeVisibility < 0.999f -> 0f
                    else -> 3f
                }
                Box(modifier = Modifier.fillMaxSize().zIndex(searchPillZ)) {
                    UnifiedMorphingSearchPill(
                        state = state,
                        homePillRect = homeSearchPillRect,
                        morphProgress = activeSearchProgress,
                        unlockFlyInProgress = unlockFlyInProgress.value,
                        homeChromeVisibility = customizeChromeFactor,
                        pageSlideFraction = pillPageSlideFraction,
                        showPageDots = showPageDots,
                        homePageCount = homePageCount,
                        activeHomePageIndex = (pagerState.currentPage - 1).coerceIn(0, (homePageCount - 1).coerceAtLeast(0)),
                        onSearchPillClick = {
                            settleSearchTo(open = true)
                        },
                        onDotClick = { homeIdx ->
                            scope.launch { pagerState.animateScrollToPage(homeIdx + 1, animationSpec = spring(dampingRatio = 1f, stiffness = 1200f)) }
                        },
                        onQueryChange = viewModel::updateSpotlightQuery,
                        onLaunchApp = viewModel::launchApp,
                        onSearchWeb = viewModel::searchWebInDefaultBrowser,
                        onDragDismissDelta = { dy ->
                            searchSettleJob?.cancel()
                            isFingerDraggingSearch = true
                            searchRevealProgress = (searchRevealProgress + dy / pullThresholdPx).coerceIn(0f, 1f)
                        },
                        onEndDragDismiss = {
                            val shouldKeepOpen = searchRevealProgress > 0.68f
                            settleSearchTo(open = shouldKeepOpen)
                        },
                        topSearchResult = if (searchOutput.query.trim() == state.spotlightQuery.trim()) searchOutput.results.firstOrNull() else null,
                        onOpenSearchResult = viewModel::openSearchResult,
                        searchScope = searchScope
                    )
                }
            }

            // Bottom Sheets
            if (state.isWallpaperSheetOpen) {
                WallpaperPickerSheet(
                    state = state,
                    onDismiss = { viewModel.setWallpaperSheetOpen(false) },
                    onSelectSystemWallpaper = viewModel::setWallpaperUseSystem,
                    onSelectPreset = viewModel::selectWallpaperPreset,
                    onPickCustomPhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }

            if (state.isWidgetGalleryOpen) {
                WidgetGallerySheet(
                    enabledWidgets = state.preferences.enabledWidgets,
                    widgetSpanSizes = state.preferences.widgetSpanSizes,
                    onDismiss = { viewModel.setWidgetGalleryOpen(false) },
                    onToggleWidget = viewModel::toggleWidget,
                    onSelectWidgetSpan = viewModel::setWidgetSpanSize
                )
            }

            if (state.isSettingsSheetOpen) {
                LauncherSettingsSheet(
                    state = state,
                    onDismiss = { viewModel.setSettingsSheetOpen(false) },
                    onSelectIconPack = viewModel::setIconPackMode,
                    onSelectCustomIconPack = viewModel::setCustomIconPack,
                    onToggle24h = viewModel::setUse24HourClock,
                    onToggleHaptics = viewModel::setHapticsEnabled,
                    onSelectHapticTouchSpeed = viewModel::setHapticTouchSpeed,
                    onToggleBadges = viewModel::setShowNotificationBadges,
                    onCreateNewFolder = viewModel::createEmptyOrSuggestedGroup,
                    onRestoreHiddenApps = viewModel::restoreAllHiddenApps,
                    onOpenWallpaper = { viewModel.setWallpaperSheetOpen(true) },
                    onOpenFullSettings = { viewModel.setLauncherSettingsScreenOpen(true) }
                )
            }

            // Full iOS-Style Launcher Settings App Screen (internal to IslandOS launcher only)
            AnimatedVisibility(
                visible = state.isLauncherSettingsScreenOpen,
                enter = fadeIn(tween(200)) + slideInVertically { it / 14 },
                exit = fadeOut(tween(160)) + slideOutVertically { it / 14 },
                modifier = Modifier.zIndex(8.5f)
            ) {
                LauncherSettingsScreen(
                    state = state,
                    onDismiss = { viewModel.setLauncherSettingsScreenOpen(false) },
                    onOpenWallpaperPicker = { viewModel.setWallpaperSheetOpen(true) },
                    onOpenWidgetGallery = { viewModel.setWidgetGalleryOpen(true) },
                    onSelectAppearanceStyle = viewModel::setIconAppearanceStyle,
                    onTintHueChange = viewModel::setTintHue,
                    onNonMainTransparencyChange = viewModel::setNonMainTransparencyFilter,
                    onSurfaceBlurChange = viewModel::setSurfaceBlurIntensity,
                    onGlassDispersionChange = viewModel::setGlassDispersionScale,
                    onGlassRefractionChange = viewModel::setGlassRefractionScale,
                    onToggleWallpaperDim = { desired ->
                        if (state.preferences.isWallpaperDimmed != desired) {
                            viewModel.toggleWallpaperDimmed()
                        }
                    },
                    onSelectIconPack = viewModel::setIconPackMode,
                    onSelectCustomIconPack = viewModel::setCustomIconPack,
                    onToggleLargeIcons = { desired ->
                        if (state.preferences.isLargeIcons != desired) {
                            viewModel.toggleLargeIcons()
                        }
                    },
                    onIconCornerScaleChange = viewModel::setIconCornerScale,
                    onToggleShowDockBackground = viewModel::setShowDockBackground,
                    onToggleShowHomeSearchPill = viewModel::setShowHomeSearchPill,
                    onToggleBadges = viewModel::setShowNotificationBadges,
                    onCreateNewFolder = viewModel::createEmptyOrSuggestedGroup,
                    onRestoreHiddenApps = viewModel::restoreAllHiddenApps,
                    onToggle24h = viewModel::setUse24HourClock,
                    onToggleAutoFocusKeyboard = viewModel::setAutoFocusSpotlightKeyboard,
                    onToggleHaptics = viewModel::setHapticsEnabled,
                    onSelectHapticTouchSpeed = viewModel::setHapticTouchSpeed,
                    onToggleBgLongPressEdit = viewModel::setAllowBackgroundLongPressEdit,
                    onOpenDefaultHomeSettings = viewModel::openDefaultLauncherSystemSettings,
                    onRefreshApps = viewModel::refreshAppsAndClearCache,
                    onResetGridPositions = viewModel::resetHomeGridPositions
                )
            }

            // Floating Toast Feedback Pill
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(9f)
                    .navigationBarsPadding()
                    .padding(bottom = 134.dp)
            ) {
                Box(
                    modifier = Modifier.clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    QweaLiquidGlassBackground(
                        shape = CircleShape,
                        highContrast = true,
                        dynamicBackground = true
                    )
                    Text(
                        text = state.toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

internal fun computeRubberBandOverscrollDelta(
    currentOffsetPx: Float,
    availableDeltaPx: Float,
    maxOverscrollPx: Float
): Float {
    if (maxOverscrollPx <= 0f || availableDeltaPx == 0f) return 0f
    val absCur = abs(currentOffsetPx)
    val resistance = (1f - (absCur / maxOverscrollPx)).coerceIn(0.12f, 1f)
    val damped = availableDeltaPx * 0.48f * resistance
    val nextOffset = (currentOffsetPx + damped).coerceIn(-maxOverscrollPx, maxOverscrollPx)
    return nextOffset - currentOffsetPx
}

private data class HomeBackdropLocalsSnapshot(
    val iconVisualConfig: IconVisualConfig,
    val wallpaperDynamicPalette: WallpaperDynamicPalette,
    val liquidGlassTweaks: LiquidGlassTweaks,
    val liquidGlassBackdropState: LiquidGlassBackdropState,
    val qweaBackdropView: View?,
    val isSystemWallpaper: Boolean,
    val hasBackdropWallpaper: Boolean,
    val backdropContentVersion: Int,
    val isGlassBackdropMoving: Boolean
)

@Composable
private fun JiggleTopActionBar(
    onEditClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onDoneClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .testTag("jiggle_action_bar")
            .fillMaxWidth()
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            JiggleGlassCapsuleButton(label = "Edit", onClick = onEditClick)
            JiggleGlassCapsuleButton(label = "Settings", icon = Icons.Rounded.Settings, onClick = onSettingsClick)
        }
        JiggleGlassCapsuleButton(label = "Done", onClick = onDoneClick)
    }
}

@Composable
private fun JiggleGlassCapsuleButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .testTag("jiggle_${label.lowercase()}_button")
            .defaultMinSize(minWidth = if (icon != null) 48.dp else 76.dp, minHeight = 44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(36.dp)
                .widthIn(min = if (icon != null) 36.dp else 76.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Bends the Home UI (icons, widgets) behind the bar - not just the bare wallpaper
            QweaLiquidGlassBackground(
                shape = CircleShape,
                highContrast = false,
                useModalBackdrop = true,
                dynamicBackground = true
            )
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TodayViewPage(
    state: LauncherUiState,
    onLaunchApp: (InstalledApp) -> Unit,
    onPickFeaturedPhoto: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenStory: (NewsStoryItem) -> Unit,
    onOpenWallpaper: () -> Unit,
    onScrollStateChanged: (Boolean) -> Unit = {}
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listState = rememberLazyListState()
    LaunchedEffect(listState.isScrollInProgress) {
        onScrollStateChanged(listState.isScrollInProgress)
    }
    DisposableEffect(Unit) {
        onDispose { onScrollStateChanged(false) }
    }

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .testTag("today_view_page")
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = navBottom + 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                TodayFeaturedPhotoCard(
                    customPhotoPath = state.preferences.customWallpaperPath,
                    onPickPhoto = onPickFeaturedPhoto,
                    modifier = Modifier.widthIn(max = 560.dp)
                )
            }

            item {
                TodayCalendarAndWeatherRow(
                    timeMillis = state.currentTimeMillis,
                    onCalendarClick = onOpenCalendar,
                    onWeatherClick = onOpenWeather,
                    modifier = Modifier.widthIn(max = 560.dp)
                )
            }

            item {
                TodayTrendingNewsCard(
                    stories = state.newsStories,
                    onOpenStory = onOpenStory,
                    modifier = Modifier.widthIn(max = 560.dp)
                )
            }

            item {
                HomeWidgetCard(
                    type = WidgetType.BATTERY_DEVICE,
                    state = state,
                    onLaunchApp = onLaunchApp,
                    onOpenWallpaperPicker = onOpenWallpaper,
                    modifier = Modifier.widthIn(max = 560.dp)
                )
            }
        }
    }
}

/**
 * Geometry the home grid publishes for the dock, so dock icons are exactly as big as grid icons and sit under the four columns.
 */
private object HomeGridMetrics {
    var iconSize by mutableStateOf(62.dp)
    /** space between the Search pill and the dock; chosen by the grid so the pill sits centred between the last row and the dock */
    var pillGap by mutableStateOf(16.dp)
}

private fun homeIconSizeFor(cellW: androidx.compose.ui.unit.Dp, cellH: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp =
    (minOf(cellW, cellH * 0.72f) - 6.dp).coerceIn(52.dp, 62.dp)

@Composable
private fun StrictHomeGridPage(
    placedItems: List<PlacedGridItem>,
    state: LauncherUiState,
    unlockProgress: Float,
    pressedItemId: String?,
    draggedItem: HomeItem?,
    settlingItem: HomeItem?,
    hoveredFolderTargetId: String?,
    hoveredGridCell: Pair<Int, Int>? = null,
    onUpdateGridBounds: (Rect) -> Unit = {},
    onUpdateBounds: (String, Rect) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onHideApp: (InstalledApp) -> Unit,
    onOpenFolder: (HomeItem.AppFolder) -> Unit,
    onUngroupFolder: (HomeItem.AppFolder) -> Unit,
    onOpenWallpaper: () -> Unit,
    onRemoveWidget: (WidgetType) -> Unit,
    onCycleWidgetSpan: (WidgetType) -> Unit
) {
    if (state.isLoadingApps && state.allApps.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = IslandCyan)
        }
        return
    }

    val density = LocalDensity.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val palette = LocalWallpaperDynamicPalette.current

    // Edit mode: the whole page zooms out smoothly and a soft curved frame appears around the grid
    val editProgress by animateFloatAsState(
        targetValue = if (state.isJiggleMode) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        label = "edit_zoom"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val s = 1f - 0.10f * editProgress
                scaleX = s
                scaleY = s
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.42f)
            }
            .drawBehind {
                if (editProgress > 0.01f) {
                    val inset = 6.dp.toPx()
                    val top = 0f
                    val bottom = size.height - (navBottom + 10.dp + HomeGridMetrics.iconSize + 28.dp + 40.dp).toPx()
                    val corner = androidx.compose.ui.geometry.CornerRadius(34.dp.toPx())
                    val tl = Offset(inset, top)
                    val sz = androidx.compose.ui.geometry.Size(size.width - inset * 2f, (bottom - top).coerceAtLeast(0f))
                    drawRoundRect(color = Color.White.copy(alpha = 0.07f * editProgress), topLeft = tl, size = sz, cornerRadius = corner)
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.20f * editProgress),
                        topLeft = tl,
                        size = sz,
                        cornerRadius = corner,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
    ) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            // Even grid on every screen: square-ish cells (rows are 8% taller than columns, like iOS) so the six rows spread down
            // the screen. Spare height is shared above and below the grid; the dock reads the icon size computed here.
            .layout { measurable, constraints ->
                val side = 16.dp.roundToPx()
                // a little more air under the status bar than before
                val topBase = 16.dp.roundToPx()
                val availW = (constraints.maxWidth - side * 2).coerceAtLeast(0)
                val cell = availW / GRID_COLUMNS
                val cellWdp = cell.toDp()
                // Rows are slightly taller than columns (like iOS) so the six rows spread down the screen; 2x2 widgets stay
                // within a few percent of square.
                var icon = 62.dp
                var cellH = cell
                var availH = 0
                repeat(2) {
                    val dockH = icon + 28.dp
                    // space under the grid: dock + the Search pill (30dp) + the gaps around it
                    val bottomPad = (navBottom + 10.dp + dockH + 16.dp + 30.dp + 4.dp).roundToPx()
                    availH = (constraints.maxHeight - topBase - bottomPad).coerceAtLeast(0)
                    cellH = minOf((cell * 1.08f).toInt(), availH / GRID_ROWS)
                    icon = homeIconSizeFor(cellWdp, cellH.toDp())
                }
                val gridW = cell * GRID_COLUMNS
                val gridH = cellH * GRID_ROWS
                val spare = (availH - gridH).coerceAtLeast(0)
                val spareTop = (spare * 0.4f).toInt()
                val spareBottom = spare - spareTop
                // centre the pill between the last row's labels and the top of the dock
                val slack = ((cellH.toDp() - (icon + 7.dp + 14.dp)) / 2).coerceAtLeast(0.dp)
                val gap = ((slack + spareBottom.toDp() + 20.dp) / 2).coerceIn(14.dp, 40.dp)
                if (HomeGridMetrics.iconSize != icon) HomeGridMetrics.iconSize = icon
                if (HomeGridMetrics.pillGap != gap) HomeGridMetrics.pillGap = gap
                val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(gridW, gridH))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.place(side + (availW - gridW) / 2, topBase + spareTop)
                }
            }
            .onGloballyPositioned { coords ->
                onUpdateGridBounds(coords.boundsInRoot())
            }
    ) {
        val gridWidthPx = with(density) { maxWidth.toPx() }
        val gridHeightPx = with(density) { maxHeight.toPx() }
        val cellWidthDp = maxWidth / GRID_COLUMNS
        val cellHeightDp = maxHeight / GRID_ROWS
        val cellWidthPx = gridWidthPx / GRID_COLUMNS
        val cellHeightPx = gridHeightPx / GRID_ROWS

        val adaptiveIconSize = homeIconSizeFor(cellWidthDp, cellHeightDp)
        // Widgets line up with the icon edges: left/right with the outer icons, top with the icon tops, bottom with the icon
        // bottoms of their last row (icon tile = icon + 5dp gap + ~14dp label, centred in its cell).
        val tileExtraDp = 21.dp
        val widgetInsetH = ((cellWidthDp - adaptiveIconSize) / 2).coerceAtLeast(0.dp)
        val widgetInsetTop = ((cellHeightDp - adaptiveIconSize - tileExtraDp) / 2).coerceAtLeast(0.dp)
        val widgetInsetBottom = widgetInsetTop + tileExtraDp

        placedItems.forEachIndexed { index, placed ->
            key(placed.item.id) {
                val targetOffset = IntOffset(
                    x = (placed.cellCol * cellWidthPx).roundToInt(),
                    y = (placed.cellRow * cellHeightPx).roundToInt()
                )
                val animatedCellOffset by animateIntOffsetAsState(
                    targetValue = targetOffset,
                    animationSpec = spring(
                        dampingRatio = 0.80f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "grid_cell_offset_${placed.item.id}"
                )

                val itemWidthDp = cellWidthDp * placed.colSpan
                val itemHeightDp = cellHeightDp * placed.rowSpan
                val isFloatingElsewhere = draggedItem?.id == placed.item.id || settlingItem?.id == placed.item.id
                val isPressed = pressedItemId == placed.item.id

                // iOS Radial Unlock Fly-In Calculation
                val radialDx = (placed.cellCol + placed.colSpan / 2f - 2.0f) * 95f
                val radialDy = (placed.cellRow + placed.rowSpan / 2f - 3.0f) * 115f

                Box(
                    modifier = Modifier
                        .offset { animatedCellOffset }
                        .width(itemWidthDp)
                        .height(itemHeightDp)
                        .onGloballyPositioned { coords ->
                            onUpdateBounds(placed.item.id, coords.boundsInRoot())
                        }
                        .graphicsLayer {
                            alpha = if (isFloatingElsewhere) {
                                0f
                            } else {
                                unlockProgress.coerceIn(0f, 1f)
                            }
                            val flyScale = 0.52f + 0.48f * unlockProgress
                            scaleX = flyScale
                            scaleY = flyScale
                            translationX = radialDx * (1f - unlockProgress)
                            translationY = radialDy * (1f - unlockProgress)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider() {
                    when (val item = placed.item) {
                        is HomeItem.WidgetCard -> {
                            HomeWidgetCard(
                                type = item.type,
                                spanSize = item.spanSize,
                                state = state,
                                isJiggleMode = state.isJiggleMode,
                                fillCellBounds = true,
                                edgeInsetH = widgetInsetH,
                                edgeInsetTop = widgetInsetTop,
                                edgeInsetBottom = widgetInsetBottom,
                                onLaunchApp = onLaunchApp,
                                onOpenWallpaperPicker = onOpenWallpaper,
                                onRemoveWidget = { onRemoveWidget(item.type) },
                                onCycleSpanSize = { onCycleWidgetSpan(item.type) }
                            )
                        }
                        is HomeItem.AppShortcut -> {
                            AppShortcutTile(
                                app = item.app,
                                index = index,
                                isJiggleMode = state.isJiggleMode,
                                iconSize = adaptiveIconSize,
                                isDropTarget = hoveredFolderTargetId == item.id,
                                isPressedOverride = isPressed,
                                enableBuiltinLongClick = false,
                                onClick = {
                                    if (!state.isJiggleMode) onLaunchApp(item.app)
                                },
                                onLongClick = {},
                                onRemoveClick = { onHideApp(item.app) }
                            )
                        }
                        is HomeItem.AppFolder -> {
                            FolderTile(
                                folder = item,
                                index = index,
                                isJiggleMode = state.isJiggleMode,
                                isDropTarget = hoveredFolderTargetId == item.id,
                                isPressedOverride = isPressed,
                                iconSize = adaptiveIconSize,
                                enableBuiltinLongClick = false,
                                onClick = { onOpenFolder(item) },
                                onLongClick = {},
                                onRemoveClick = { onUngroupFolder(item) }
                            )
                        }
                    }
                    }
                }
            }
        }
    }
    }
}

/**
 * Places apps (1x1), folders (1x1), and widgets (1x2, 2x2, 2x3) onto 4x6 pages.
 * Items with an explicit [GridCellPosition] in [gridPositions] are placed at their exact
 * (pageIndex, col, row) coordinate first—preserving empty spaces anywhere on the page—while
 * unpositioned items fill the remaining open slots.
 */
fun packHomeItemsIntoStrictPages(
    items: List<HomeItem>,
    gridPositions: Map<String, GridCellPosition> = emptyMap()
): List<List<PlacedGridItem>> {
    if (items.isEmpty()) return listOf(emptyList())

    class PageOccupancy {
        val occupied = Array(GRID_ROWS) { BooleanArray(GRID_COLUMNS) }
        val placed = mutableListOf<PlacedGridItem>()

        fun tryPlaceAt(item: HomeItem, targetCol: Int, targetRow: Int): Boolean {
            val w = item.colSpan.coerceIn(1, GRID_COLUMNS)
            val h = item.rowSpan.coerceIn(1, GRID_ROWS)
            val c = targetCol.coerceIn(0, GRID_COLUMNS - w)
            val r = targetRow.coerceIn(0, GRID_ROWS - h)
            if (canFit(r, c, w, h)) {
                markOccupied(r, c, w, h)
                placed.add(
                    PlacedGridItem(
                        item = item,
                        cellCol = c,
                        cellRow = r,
                        colSpan = w,
                        rowSpan = h
                    )
                )
                return true
            }
            return false
        }

        fun tryPlaceFirstAvailable(item: HomeItem): Boolean {
            val w = item.colSpan.coerceIn(1, GRID_COLUMNS)
            val h = item.rowSpan.coerceIn(1, GRID_ROWS)
            for (r in 0..(GRID_ROWS - h)) {
                for (c in 0..(GRID_COLUMNS - w)) {
                    if (canFit(r, c, w, h)) {
                        markOccupied(r, c, w, h)
                        placed.add(
                            PlacedGridItem(
                                item = item,
                                cellCol = c,
                                cellRow = r,
                                colSpan = w,
                                rowSpan = h
                            )
                        )
                        return true
                    }
                }
            }
            return false
        }

        private fun canFit(startR: Int, startC: Int, w: Int, h: Int): Boolean {
            for (dr in 0 until h) {
                for (dc in 0 until w) {
                    if (occupied[startR + dr][startC + dc]) return false
                }
            }
            return true
        }

        private fun markOccupied(startR: Int, startC: Int, w: Int, h: Int) {
            for (dr in 0 until h) {
                for (dc in 0 until w) {
                    occupied[startR + dr][startC + dc] = true
                }
            }
        }
    }

    val pages = mutableListOf<PageOccupancy>()

    fun ensurePageCount(minPages: Int) {
        while (pages.size < minPages) {
            pages.add(PageOccupancy())
        }
    }

    // Pass 1: Place all items that have an explicit free-form GridCellPosition
    val unplacedItems = mutableListOf<HomeItem>()
    for (item in items) {
        val explicitPos = gridPositions[item.id]
        if (explicitPos != null) {
            val targetPage = explicitPos.pageIndex.coerceIn(0, 12)
            ensurePageCount(targetPage + 1)
            if (!pages[targetPage].tryPlaceAt(item, explicitPos.col, explicitPos.row)) {
                unplacedItems.add(item)
            }
        } else {
            unplacedItems.add(item)
        }
    }

    // Pass 2: Place any remaining or unpositioned items in the first available slot
    for (item in unplacedItems) {
        var placedOnExisting = false
        for (page in pages) {
            if (page.tryPlaceFirstAvailable(item)) {
                placedOnExisting = true
                break
            }
        }
        if (!placedOnExisting) {
            val newPage = PageOccupancy()
            newPage.tryPlaceFirstAvailable(item)
            pages.add(newPage)
        }
    }

    // Trim trailing completely empty pages while always keeping at least 1 page
    while (pages.size > 1 && pages.last().placed.isEmpty()) {
        pages.removeAt(pages.lastIndex)
    }

    return pages.map { it.placed }
}
