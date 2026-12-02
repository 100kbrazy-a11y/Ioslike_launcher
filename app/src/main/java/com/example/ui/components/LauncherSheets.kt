package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.FilterVintage
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.example.model.AppCategory
import com.example.model.HapticTouchSpeed
import com.example.model.HomeItem
import com.example.model.IconAppearanceStyle
import com.example.model.IconPackMode
import com.example.model.InstalledApp
import com.example.model.WallpaperMode
import com.example.model.WallpaperPreset
import com.example.model.WidgetSpanSize
import com.example.model.WidgetType
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.IslandBlue
import com.example.ui.theme.IslandCoral
import com.example.ui.theme.IslandCyan
import com.example.ui.theme.IslandGreen
import com.example.ui.theme.IslandSurfaceElevated
import com.example.ui.theme.ScrimBackdrop
import com.example.viewmodel.LauncherUiState

/**
 * Folders opened from the App Library (the right-most page) use the full-screen iOS look: dimmed blurred wallpaper,
 * a big title top-left and the apps straight on the background in a 4-column grid. Home screen folders keep the glass card.
 */
@Composable
fun FolderOverlayModal(
    folder: HomeItem.AppFolder,
    originRect: Rect?,
    animProgress: Float,
    isJiggleMode: Boolean,
    isReadOnly: Boolean = false,
    isEditingTitleInline: Boolean = false,
    fallbackTitle: String = folder.title,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onRemoveAppFromGroup: (InstalledApp) -> Unit,
    onLongClickApp: ((InstalledApp) -> Unit)? = null,
    onRequestRename: () -> Unit,
    onCommitInlineTitle: (String, Boolean) -> Unit = { _, _ -> },
    onUngroup: () -> Unit,
    onReorderAppInFolder: (String, Int) -> Unit = { _, _ -> },
    onDragPickupHaptic: () -> Unit = {},
    onDragDropHaptic: () -> Unit = {},
    onDragOutStart: (InstalledApp, Offset, Offset) -> Unit = { _, _, _ -> },
    onDragOutMove: (Offset) -> Unit = {},
    onDragOutDrop: (InstalledApp, Offset, Offset, Offset) -> Unit = { _, _, _, _ -> },
    onDragOutCancel: () -> Unit = {}
) {
    if (isReadOnly) {
        LibraryFolderFullScreen(
            folder = folder,
            animProgress = animProgress,
            onDismiss = onDismiss,
            onLaunchApp = onLaunchApp,
            onLongClickApp = onLongClickApp
        )
    } else {
        FolderCardOverlayModal(
            folder, originRect, animProgress, isJiggleMode, isReadOnly, isEditingTitleInline, fallbackTitle,
            onDismiss, onLaunchApp, onRemoveAppFromGroup, onLongClickApp, onRequestRename, onCommitInlineTitle,
            onUngroup, onReorderAppInFolder, onDragPickupHaptic, onDragDropHaptic, onDragOutStart, onDragOutMove,
            onDragOutDrop, onDragOutCancel
        )
    }
}

@Composable
private fun LibraryFolderFullScreen(
    folder: HomeItem.AppFolder,
    animProgress: Float,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongClickApp: ((InstalledApp) -> Unit)?
) {
    val apps = remember(folder.apps) { folder.apps.distinctBy { it.appKey } }
    BoxWithConstraints(
        modifier = Modifier
            .testTag("folder_overlay_modal")
            .fillMaxSize()
            .drawBehind {
                val a = animProgress.coerceIn(0f, 1f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF070816).copy(alpha = 0.72f * a),
                            Color(0xFF0B0A18).copy(alpha = 0.58f * a)
                        )
                    )
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        val titleTop = (maxHeight * 0.17f).coerceAtLeast(96.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = animProgress.coerceIn(0f, 1f)
                }
                .statusBarsPadding()
        ) {
            Spacer(modifier = Modifier.height(titleTop))
            Text(
                text = folder.title,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp
                ),
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.padding(start = 32.dp, end = 24.dp, bottom = 26.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .testTag("folder_apps_grid")
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 64.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(apps, key = { it.appKey }) { app ->
                    AppShortcutTile(
                        app = app,
                        index = 0,
                        isJiggleMode = false,
                        iconSize = 62.dp,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongClickApp?.invoke(app) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderCardOverlayModal(
    folder: HomeItem.AppFolder,
    originRect: Rect?,
    animProgress: Float,
    isJiggleMode: Boolean,
    isReadOnly: Boolean = false,
    isEditingTitleInline: Boolean = false,
    fallbackTitle: String = folder.title,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onRemoveAppFromGroup: (InstalledApp) -> Unit,
    onLongClickApp: ((InstalledApp) -> Unit)? = null,
    onRequestRename: () -> Unit,
    onCommitInlineTitle: (String, Boolean) -> Unit = { _, _ -> },
    onUngroup: () -> Unit,
    onReorderAppInFolder: (String, Int) -> Unit = { _, _ -> },
    onDragPickupHaptic: () -> Unit = {},
    onDragDropHaptic: () -> Unit = {},
    onDragOutStart: (InstalledApp, Offset, Offset) -> Unit = { _, _, _ -> },
    onDragOutMove: (Offset) -> Unit = {},
    onDragOutDrop: (InstalledApp, Offset, Offset, Offset) -> Unit = { _, _, _, _ -> },
    onDragOutCancel: () -> Unit = {}
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val titleFocusRequester = remember { FocusRequester() }
    var inlineTitleText by remember(folder.id, isEditingTitleInline) {
        mutableStateOf("")
    }

    var folderCardBoundsInRoot by remember(folder.id) { mutableStateOf<Rect?>(null) }
    var gridRootTopLeft by remember(folder.id) { mutableStateOf(Offset.Zero) }
    val appBoundsMap = remember(folder.id) { mutableStateMapOf<String, Rect>() }
    var activeInternalDraggedApp by remember(folder.id) { mutableStateOf<InstalledApp?>(null) }
    var internalDragCenterInGrid by remember { mutableStateOf(Offset.Zero) }
    var isDraggedOut by remember(folder.id) { mutableStateOf(false) }

    val latestApps by rememberUpdatedState(folder.apps)
    val latestIsJiggleMode by rememberUpdatedState(isJiggleMode)

    val draggedOutFadeAlpha by animateFloatAsState(
        targetValue = if (isDraggedOut) 0f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "folder_drag_out_alpha"
    )

    val removeBadgeHitRadiusPx = with(density) { 20.dp.toPx() }
    val outsideCardMarginPx = with(density) { 18.dp.toPx() }
    val internalIconSizePx = with(density) { 62.dp.toPx() }

    LaunchedEffect(folder.id, isEditingTitleInline) {
        if (isEditingTitleInline) {
            inlineTitleText = ""
            delay(90L)
            runCatching { titleFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .testTag("folder_overlay_modal")
            .fillMaxSize()
            .background(
                Color(0x66060818).copy(
                    alpha = (0.45f * animProgress * draggedOutFadeAlpha).coerceIn(0f, 0.55f)
                )
            )
            .then(
                if (isDraggedOut) {
                    Modifier
                } else {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (isEditingTitleInline) {
                                keyboardController?.hide()
                                onCommitInlineTitle(inlineTitleText, true)
                            } else {
                                onDismiss()
                            }
                        }
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val screenCenterX = with(density) { (maxWidth / 2f).toPx() }
        val screenCenterY = with(density) { (maxHeight / 2f).toPx() }

        val originCenterX = originRect?.center?.x ?: screenCenterX
        val originCenterY = originRect?.center?.y ?: screenCenterY

        val currentTranslationX = (originCenterX - screenCenterX) * (1f - animProgress)
        val currentTranslationY = (originCenterY - screenCenterY) * (1f - animProgress)
        val dragOutScale = if (isDraggedOut) 0.90f else 1f
        val currentScale = (0.22f + (0.78f * animProgress)) * dragOutScale
        val currentAlpha = ((animProgress * 1.25f).coerceIn(0f, 1f)) * draggedOutFadeAlpha

        val palette = LocalWallpaperDynamicPalette.current
        val blurFactor = palette.surfaceBlurIntensity.coerceIn(0f, 1f)
        // Enable QWEA0 hardware lens refraction only once settled near 1:1 scale at screen center
        // so Frame 1 of the zoom animation never freezes an off-screen scaled backdrop crop.
        val isFolderGlassSettled = !isDraggedOut && animProgress >= 0.96f

        Column(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    translationX = currentTranslationX
                    translationY = currentTranslationY
                    scaleX = currentScale
                    scaleY = currentScale
                    alpha = currentAlpha
                }
                .then(
                    if (isDraggedOut) {
                        Modifier
                    } else {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (isEditingTitleInline) {
                                    keyboardController?.hide()
                                    onCommitInlineTitle(inlineTitleText, false)
                                }
                            }
                        )
                    }
                ),
            horizontalAlignment = Alignment.Start
        ) {
            if (isEditingTitleInline && !isReadOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            lerp(Color(0xFF2E2A4A), palette.ambientSurfaceTint, 0.50f)
                                .copy(alpha = (0.42f + blurFactor * 0.42f).coerceIn(0.32f, 0.86f))
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.36f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (inlineTitleText.isEmpty()) {
                            Text(
                                text = fallbackTitle.ifBlank { "Folder Name" },
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp
                                ),
                                color = Color.White.copy(alpha = 0.42f),
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = inlineTitleText,
                            onValueChange = { inlineTitleText = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                                color = Color.White
                            ),
                            cursorBrush = SolidColor(Color.White),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboardController?.hide()
                                    onCommitInlineTitle(inlineTitleText, false)
                                }
                            ),
                            modifier = Modifier
                                .testTag("folder_inline_title_input")
                                .fillMaxWidth()
                                .focusRequester(titleFocusRequester)
                        )
                    }
                    if (inlineTitleText.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f))
                                .clickable { inlineTitleText = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear folder name",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .padding(start = 10.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (!isReadOnly) Modifier.clickable(onClick = onRequestRename) else Modifier
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = folder.title,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 33.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = Color.White
                    )
                }
            }

            // Frosted 3x3 Liquid Glass Folder Card (supports drag reorder inside & drag out onto Home/Dock)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(328.dp)
                    .onGloballyPositioned { coords ->
                        if (!coords.isAttached) return@onGloballyPositioned
                        val b = coords.boundsInRoot()
                        if (b.width > 0f && b.height > 0f && !isDraggedOut) {
                            folderCardBoundsInRoot = b
                        }
                    }
            ) {
                QweaLiquidGlassBackground(
                    shape = RoundedCornerShape(42.dp),
                    highContrast = true,
                    dynamicBackground = true,
                    refractEnabled = isFolderGlassSettled,
                    borderWidth = 1.1.dp
                )
                val folderDragModifier = if (isReadOnly) {
                    Modifier
                } else {
                    Modifier.pointerInput(folder.id) {
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            val downRootPos = gridRootTopLeft + down.position

                                if (latestIsJiggleMode) {
                                    val hitRemoveBadge = latestApps.any { app ->
                                        val rect = appBoundsMap[app.appKey] ?: return@any false
                                        val badgeCenter = Offset(
                                            rect.left + with(density) { 12.dp.toPx() },
                                            rect.top + with(density) { 12.dp.toPx() }
                                        )
                                        (downRootPos - badgeCenter).getDistance() <= removeBadgeHitRadiusPx
                                    }
                                    if (hitRemoveBadge) return@awaitEachGesture
                                }

                                val hitApp = latestApps.firstOrNull { app ->
                                    appBoundsMap[app.appKey]?.contains(downRootPos) == true
                                } ?: return@awaitEachGesture

                                val initialCenter = appBoundsMap[hitApp.appKey]?.center ?: downRootPos
                                val grabOffset = downRootPos - initialCenter
                                val holdDelayMs = if (latestIsJiggleMode) 135L else 175L
                                var isDragArmed = false
                                var isDragging = false
                                var draggedOutsideLocal = false
                                var lastReorderMs = 0L
                                val velocityTracker = VelocityTracker()
                                velocityTracker.addPosition(down.uptimeMillis, downRootPos)

                                val pickupJob: Job = scope.launch {
                                    delay(holdDelayMs)
                                    isDragArmed = true
                                    isDragging = true
                                    activeInternalDraggedApp = hitApp
                                    internalDragCenterInGrid = initialCenter - gridRootTopLeft
                                    onDragPickupHaptic()
                                }

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        val currentRootPos = gridRootTopLeft + change.position
                                        val totalDelta = currentRootPos - downRootPos
                                        velocityTracker.addPosition(change.uptimeMillis, currentRootPos)

                                        if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                                            pickupJob.cancel()
                                            val heldLongEnough = (change.uptimeMillis - down.uptimeMillis) >= holdDelayMs
                                            if (draggedOutsideLocal) {
                                                change.consume()
                                                val vel = velocityTracker.calculateVelocity()
                                                if (change.changedToUpIgnoreConsumed()) {
                                                    onDragOutDrop(
                                                        hitApp,
                                                        currentRootPos,
                                                        grabOffset,
                                                        Offset(vel.x, vel.y)
                                                    )
                                                } else {
                                                    onDragOutCancel()
                                                }
                                                isDraggedOut = false
                                            } else if (isDragArmed || isDragging || heldLongEnough) {
                                                change.consume()
                                                activeInternalDraggedApp = null
                                                onDragDropHaptic()
                                            }
                                            break
                                        }

                                        val dist = totalDelta.getDistance()
                                        if (!isDragArmed) {
                                            if (dist > 14f) {
                                                pickupJob.cancel()
                                                break
                                            }
                                        } else {
                                            change.consume()
                                            if (!isDragging) {
                                                isDragging = true
                                                activeInternalDraggedApp = hitApp
                                                internalDragCenterInGrid = currentRootPos - grabOffset - gridRootTopLeft
                                            }

                                            val cardRect = folderCardBoundsInRoot
                                            val outsideNow = cardRect != null &&
                                                !cardRect.inflate(outsideCardMarginPx).contains(currentRootPos)

                                            if (!draggedOutsideLocal && outsideNow) {
                                                draggedOutsideLocal = true
                                                isDraggedOut = true
                                                activeInternalDraggedApp = null
                                                onDragOutStart(hitApp, currentRootPos, grabOffset)
                                            }

                                            if (draggedOutsideLocal) {
                                                onDragOutMove(currentRootPos)
                                            } else {
                                                val dragCenterRoot = currentRootPos - grabOffset
                                                internalDragCenterInGrid = dragCenterRoot - gridRootTopLeft
                                                val currentApps = latestApps
                                                val currentIdx = currentApps.indexOfFirst { it.appKey == hitApp.appKey }
                                                val now = SystemClock.uptimeMillis()
                                                if (currentIdx >= 0 && currentApps.size > 1 && now - lastReorderMs > 120L) {
                                                    val closestEntry = currentApps.withIndex()
                                                        .mapNotNull { (idx, candidate) ->
                                                            val rect = appBoundsMap[candidate.appKey] ?: return@mapNotNull null
                                                            idx to (rect.center - dragCenterRoot).getDistance()
                                                        }
                                                        .minByOrNull { it.second }
                                                    if (closestEntry != null && closestEntry.first != currentIdx) {
                                                        lastReorderMs = now
                                                        onReorderAppInFolder(hitApp.appKey, closestEntry.first)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } finally {
                                    pickupJob.cancel()
                                    if (!draggedOutsideLocal) {
                                        activeInternalDraggedApp = null
                                    }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                        .onGloballyPositioned { coords ->
                            if (coords.isAttached) {
                                gridRootTopLeft = coords.boundsInRoot().topLeft
                            }
                        }
                        .then(folderDragModifier)
                ) {
                    val uniqueFolderApps = remember(folder.apps) {
                        folder.apps.distinctBy { it.appKey }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier
                            .testTag("folder_apps_grid")
                            .fillMaxSize()
                    ) {
                        items(uniqueFolderApps, key = { it.appKey }) { app ->
                            val isHiddenDuringDrag = activeInternalDraggedApp?.appKey == app.appKey
                            Box(
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        if (!coords.isAttached) return@onGloballyPositioned
                                        val r = coords.boundsInRoot()
                                        if (r.width > 0f && r.height > 0f) {
                                            appBoundsMap[app.appKey] = r
                                        }
                                    }
                                    .graphicsLayer {
                                        alpha = if (isHiddenDuringDrag) 0f else 1f
                                    }
                            ) {
                                AppShortcutTile(
                                    app = app,
                                    index = 0,
                                    isJiggleMode = isJiggleMode && !isReadOnly,
                                    iconSize = 62.dp,
                                    onClick = {
                                        if (!isJiggleMode || isReadOnly) onLaunchApp(app)
                                    },
                                    onLongClick = {
                                        if (isReadOnly) {
                                            onLongClickApp?.invoke(app)
                                        }
                                    },
                                    onRemoveClick = {
                                        if (!isReadOnly) onRemoveAppFromGroup(app)
                                    }
                                )
                            }
                        }
                    }

                    // Floating dragged app inside folder before leaving folder bounds
                    val internalDragged = activeInternalDraggedApp
                    if (internalDragged != null && !isDraggedOut) {
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (internalDragCenterInGrid.x - internalIconSizePx * 0.5f).roundToInt(),
                                        (internalDragCenterInGrid.y - internalIconSizePx * 0.5f).roundToInt()
                                    )
                                }
                                .graphicsLayer {
                                    scaleX = 1.15f
                                    scaleY = 1.15f
                                }
                        ) {
                            SquircleAppIcon(
                                fittedIcon = internalDragged.fittedIcon,
                                foregroundGlyph = internalDragged.foregroundGlyph,
                                drawable = internalDragged.icon,
                                packageName = internalDragged.packageName,
                                label = internalDragged.label,
                                size = 62.dp,
                                cornerRadius = (62f * 0.255f).dp
                            )
                        }
                    }
                }
            }

            if (isJiggleMode && !isReadOnly) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.clickable(onClick = onUngroup)
                    ) {
                        QweaLiquidGlassBackground(
                            shape = RoundedCornerShape(20.dp),
                            highContrast = true,
                            dynamicBackground = true,
                            refractEnabled = isFolderGlassSettled
                        )
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = "Ungroup Folder",
                                style = MaterialTheme.typography.labelMedium,
                                color = IslandCoral
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditHomePopoverMenu(
    onDismiss: () -> Unit,
    onAddWidget: () -> Unit,
    onCustomize: () -> Unit,
    onEditWallpaper: () -> Unit,
    onEditPages: () -> Unit
) {
    // Top-left anchored frosted glass popover menu matching Screenshot 1
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val headerBottomClearance = maxOf(statusTop, cutoutTop, 38.dp) + 60.dp

    Column(
        modifier = Modifier
            .testTag("home_options_menu")
            .fillMaxSize()
    ) {
        // Leave the top Jiggle Edit / Done capsule row unblocked so Edit toggles & Done exits directly
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerBottomClearance)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(start = 18.dp, top = 2.dp),
            contentAlignment = Alignment.TopStart
        ) {
        val palette = LocalWallpaperDynamicPalette.current
        val blurFactor = palette.surfaceBlurIntensity.coerceIn(0f, 1f)
        val menuAlphaTop = (0.38f + blurFactor * 0.54f).coerceIn(0.28f, 0.94f)
        val menuAlphaBot = (0.44f + blurFactor * 0.52f).coerceIn(0.34f, 0.96f)
        Box(
            modifier = Modifier
                .width(236.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            QweaLiquidGlassBackground(
                shape = RoundedCornerShape(26.dp),
                highContrast = true,
                dynamicBackground = true,
                tintOverride = lerp(Color(0xFF1A1C35), palette.ambientSurfaceTint, 0.55f).copy(
                    alpha = (menuAlphaTop * 0.36f).coerceIn(0.14f, 0.36f)
                )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
            ) {
            EditPopoverRow(
                icon = Icons.Outlined.AddBox,
                label = "Add Widget",
                onClick = {
                    onDismiss()
                    onAddWidget()
                }
            )
            EditPopoverRow(
                icon = Icons.Outlined.Palette,
                label = "Customize",
                onClick = {
                    onDismiss()
                    onCustomize()
                }
            )
            EditPopoverRow(
                icon = Icons.Outlined.FilterVintage,
                label = "Edit Wallpaper",
                onClick = {
                    onDismiss()
                    onEditWallpaper()
                }
            )
            EditPopoverRow(
                icon = Icons.Outlined.AutoAwesomeMosaic,
                label = "Edit Pages",
                onClick = {
                    onDismiss()
                    onEditPages()
                }
            )
            }
        }
        }
    }
}

@Composable
private fun EditPopoverRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Normal
            ),
            color = Color.White
        )
    }
}

@Composable
fun HomeCustomizeBottomPanel(
    state: LauncherUiState,
    onDismiss: () -> Unit,
    onSelectAppearanceStyle: (IconAppearanceStyle) -> Unit,
    onToggleWallpaperDim: () -> Unit,
    onToggleLargeIcons: () -> Unit,
    onTintHueChange: (Float) -> Unit,
    onNonMainTransparencyChange: (Float) -> Unit,
    onSurfaceBlurChange: (Float) -> Unit,
    onSelectIconPack: (IconPackMode) -> Unit,
    onSelectCustomIconPack: (String?) -> Unit = {}
) {
    // Bottom frosted glass Customize card matching Screenshot 2
    Box(
        modifier = Modifier
            .testTag("customize_bottom_panel")
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        val palette = LocalWallpaperDynamicPalette.current
        val blurFactor = palette.surfaceBlurIntensity.coerceIn(0f, 1f)
        val panelAlphaTop = (0.36f + blurFactor * 0.56f).coerceIn(0.26f, 0.94f)
        val panelAlphaBot = (0.42f + blurFactor * 0.54f).coerceIn(0.32f, 0.96f)
        Box(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            QweaLiquidGlassBackground(
                shape = RoundedCornerShape(36.dp),
                highContrast = true,
                dynamicBackground = true,
                tintOverride = lerp(Color(0xFF2E1A62), palette.ambientSurfaceTint, 0.62f).copy(
                    alpha = (panelAlphaTop * 0.36f).coerceIn(0.16f, 0.38f)
                )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // Header Row: Sun (Dim Wallpaper) | Customize | Large/Small Icons Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.preferences.isWallpaperDimmed) Color.White.copy(alpha = 0.26f)
                            else Color.Transparent
                        )
                        .clickable(onClick = onToggleWallpaperDim),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = "Dim Wallpaper",
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }

                Text(
                    text = "Customize",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 18.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White
                )

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.preferences.isLargeIcons) Color.White.copy(alpha = 0.26f)
                            else Color.Transparent
                        )
                        .clickable(onClick = onToggleLargeIcons),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.preferences.isLargeIcons) Icons.Rounded.Widgets else Icons.Rounded.GridView,
                        contentDescription = "Toggle Large Icons",
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            // 4 Weather-Style Icon Appearance Preview Tiles: Default | Dark | Clear | Tinted
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconAppearanceStyle.entries.forEach { style ->
                    val selected = state.preferences.iconAppearanceStyle == style
                    CustomizeStyleOptionTile(
                        style = style,
                        selected = selected,
                        tintHue = state.preferences.tintHue,
                        onClick = { onSelectAppearanceStyle(style) }
                    )
                }
            }

            // Smooth Tint Hue Slider when Tinted mode is active
            AnimatedVisibility(visible = state.preferences.iconAppearanceStyle == IconAppearanceStyle.TINTED) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tint Color",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "${state.preferences.tintHue.toInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    Slider(
                        value = state.preferences.tintHue,
                        onValueChange = onTintHueChange,
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.hsv(state.preferences.tintHue, 0.75f, 0.98f),
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        )
                    )
                }
            }

            // Selective Non-Main Background Transparency Reduction Filter Slider
            AnimatedVisibility(visible = state.preferences.iconAppearanceStyle != IconAppearanceStyle.DEFAULT) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Reduce Background Transparency",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "${(state.preferences.nonMainTransparencyFilter * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                    Slider(
                        value = state.preferences.nonMainTransparencyFilter,
                        onValueChange = onNonMainTransparencyChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = IslandCyan,
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        )
                    )
                }
            }

            // Adjustable Translucent Surface Blur Slider (controls all glass UI surfaces + Glass icon backdrops)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Surface Blur",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                    Text(
                        text = "${(state.preferences.surfaceBlurIntensity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
                Slider(
                    value = state.preferences.surfaceBlurIntensity,
                    onValueChange = onSurfaceBlurChange,
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("surface_blur_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = palette.primaryEdgeTint,
                        inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                    )
                )
            }

            // Built-in & Installed 3rd-Party Icon Pack Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.22f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconPackMode.entries.forEach { mode ->
                        val isSelected = state.preferences.customIconPackPackage == null &&
                            state.preferences.iconPackMode == mode
                        Box(
                            modifier = Modifier
                                .testTag("icon_pack_mode_${mode.name.lowercase()}")
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) Color.White.copy(alpha = 0.22f) else Color.Transparent
                                )
                                .clickable { onSelectIconPack(mode) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (state.installedIconPacks.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        state.installedIconPacks.take(3).forEach { pack ->
                            val isSelected = state.preferences.customIconPackPackage == pack.packageName
                            Box(
                                modifier = Modifier
                                    .testTag("custom_icon_pack_${pack.packageName}")
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) IslandCyan.copy(alpha = 0.28f)
                                        else Color.Black.copy(alpha = 0.20f)
                                    )
                                    .border(
                                        width = 0.8.dp,
                                        color = if (isSelected) IslandCyan else Color.White.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectCustomIconPack(pack.packageName) }
                                    .padding(vertical = 7.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = pack.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) IslandCyan else Color.White,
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
}

@Composable
private fun CustomizeStyleOptionTile(
    style: IconAppearanceStyle,
    selected: Boolean,
    tintHue: Float,
    onClick: () -> Unit
) {
    val tintColor = remember(tintHue) { Color.hsv(tintHue.coerceIn(0f, 360f), 0.72f, 0.96f) }

    Column(
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Weather-style squircle preview icon matching Screenshot 2
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(
                    when (style) {
                        IconAppearanceStyle.DEFAULT -> Brush.verticalGradient(
                            listOf(Color(0xFF2B7CE9), Color(0xFF1954B8))
                        )
                        IconAppearanceStyle.DARK -> Brush.verticalGradient(
                            listOf(Color(0xFF1E1F26), Color(0xFF0E0F14))
                        )
                        IconAppearanceStyle.CLEAR -> Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.12f))
                        )
                        IconAppearanceStyle.TINTED -> Brush.verticalGradient(
                            listOf(Color(0xFF141833), Color(0xFF0B0E21))
                        )
                    }
                )
                .border(
                    width = if (selected) 2.dp else 0.9.dp,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(17.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sunColor = when (style) {
                    IconAppearanceStyle.DEFAULT -> Color(0xFFFFCC00)
                    IconAppearanceStyle.DARK -> Color(0xFFFACC15)
                    IconAppearanceStyle.CLEAR -> Color.White.copy(alpha = 0.92f)
                    IconAppearanceStyle.TINTED -> tintColor.copy(alpha = 0.90f)
                }
                val cloudColor = when (style) {
                    IconAppearanceStyle.DEFAULT -> Color.White
                    IconAppearanceStyle.DARK -> Color.White
                    IconAppearanceStyle.CLEAR -> Color.White
                    IconAppearanceStyle.TINTED -> tintColor
                }

                // Sun circle at top-right of cloud
                drawCircle(
                    color = sunColor,
                    radius = size.minDimension * 0.20f,
                    center = Offset(size.width * 0.64f, size.height * 0.38f)
                )
                // Cloud puffs
                drawCircle(
                    color = cloudColor,
                    radius = size.minDimension * 0.21f,
                    center = Offset(size.width * 0.44f, size.height * 0.50f)
                )
                drawCircle(
                    color = cloudColor,
                    radius = size.minDimension * 0.17f,
                    center = Offset(size.width * 0.30f, size.height * 0.56f)
                )
                drawCircle(
                    color = cloudColor,
                    radius = size.minDimension * 0.16f,
                    center = Offset(size.width * 0.62f, size.height * 0.57f)
                )
            }
        }

        // Selection Pill Label underneath
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(
                    if (selected) Color.White.copy(alpha = 0.24f) else Color.Transparent
                )
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = style.title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) Color.White else Color.White.copy(alpha = 0.78f)
            )
        }
    }
}

@Composable
fun AppContextMenuModal(
    app: InstalledApp,
    isPinnedToDock: Boolean,
    hasExistingGroups: Boolean,
    onDismiss: () -> Unit,
    onCreateNewGroup: () -> Unit,
    onAddToGroup: () -> Unit,
    onToggleDockPin: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onEnterJiggleMode: () -> Unit,
    onHideFromHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .testTag("app_context_menu")
            .fillMaxSize()
            .background(ScrimBackdrop)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SquircleAppIcon(
                    fittedIcon = app.fittedIcon,
                    foregroundGlyph = app.foregroundGlyph,
                    drawable = app.icon,
                    packageName = app.packageName,
                    label = app.label,
                    size = 74.dp,
                    cornerRadius = 19.dp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                QweaLiquidGlassBackground(
                    shape = RoundedCornerShape(24.dp),
                    highContrast = true,
                    dynamicBackground = true
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    ContextMenuRow(
                        title = "Create New Group",
                        icon = Icons.Rounded.CreateNewFolder,
                        tint = IslandCyan,
                        onClick = onCreateNewGroup
                    )
                    if (hasExistingGroups) {
                        ContextMenuRow(
                            title = "Add to Group…",
                            icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                            tint = Color.White,
                            onClick = onAddToGroup
                        )
                    }
                    ContextMenuRow(
                        title = if (isPinnedToDock) "Unpin from Dock" else "Pin to Dock",
                        icon = Icons.Rounded.PushPin,
                        tint = Color.White,
                        onClick = onToggleDockPin
                    )
                    ContextMenuRow(
                        title = "Edit Home Screen",
                        icon = Icons.Rounded.Edit,
                        tint = Color.White,
                        onClick = {
                            onDismiss()
                            onEnterJiggleMode()
                        }
                    )
                    ContextMenuRow(
                        title = if (app.isInternalLauncherApp) "Open Tweaks" else "App Info",
                        icon = if (app.isInternalLauncherApp) Icons.Rounded.Tune else Icons.Rounded.Info,
                        tint = Color.White,
                        onClick = onOpenAppInfo
                    )
                    ContextMenuRow(
                        title = if (app.isInternalLauncherApp) "Remove from Home" else "Remove",
                        icon = Icons.Rounded.RemoveCircleOutline,
                        tint = IslandCoral,
                        onClick = onHideFromHome
                    )
                }
            }
        }
    }
}

@Composable
fun RemoveAppPromptModal(
    app: InstalledApp,
    onDismiss: () -> Unit,
    onRemoveShortcut: () -> Unit,
    onDeleteApp: () -> Unit
) {
    Box(
        modifier = Modifier
            .testTag("remove_app_prompt_modal")
            .fillMaxSize()
            .background(ScrimBackdrop)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            QweaLiquidGlassBackground(
                shape = RoundedCornerShape(28.dp),
                highContrast = true,
                dynamicBackground = true
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            SquircleAppIcon(
                fittedIcon = app.fittedIcon,
                foregroundGlyph = app.foregroundGlyph,
                drawable = app.icon,
                packageName = app.packageName,
                label = app.label,
                size = 62.dp,
                cornerRadius = 16.dp
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Remove “${app.label}”?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = if (app.isInternalLauncherApp) {
                        "Removing the shortcut removes it from your Home Screen while keeping Launcher Settings available in App Library and Search."
                    } else {
                        "Removing the shortcut removes it from your Home Screen while keeping it in your App List, or you can delete the app."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.76f)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .testTag("remove_shortcut_button")
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(IslandCyan.copy(alpha = 0.22f))
                        .border(
                            width = 0.9.dp,
                            color = IslandCyan.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable(onClick = onRemoveShortcut)
                        .padding(vertical = 12.dp, horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Remove Shortcut",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Still in App Library",
                            style = MaterialTheme.typography.labelSmall,
                            color = IslandCyan
                        )
                    }
                }

                if (!app.isInternalLauncherApp) {
                    Box(
                        modifier = Modifier
                            .testTag("delete_app_button")
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(IslandCoral.copy(alpha = 0.22f))
                            .border(
                                width = 0.9.dp,
                                color = IslandCoral.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable(onClick = onDeleteApp)
                            .padding(vertical = 12.dp, horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Delete App",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = IslandCoral
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .testTag("cancel_remove_app_button")
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 11.dp, horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
            }
        }
    }
}

@Composable
fun FolderContextMenuModal(
    folder: HomeItem.AppFolder,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onEnterJiggleMode: () -> Unit,
    onUngroup: () -> Unit
) {
    Box(
        modifier = Modifier
            .testTag("folder_context_menu")
            .fillMaxSize()
            .background(ScrimBackdrop)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "${folder.title} (${folder.apps.size})",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                QweaLiquidGlassBackground(
                    shape = RoundedCornerShape(24.dp),
                    highContrast = true,
                    dynamicBackground = true
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    ContextMenuRow(
                        title = "Rename Folder",
                        icon = Icons.Rounded.Edit,
                        tint = Color.White,
                        onClick = onRename
                    )
                    ContextMenuRow(
                        title = "Edit Home Screen",
                        icon = Icons.Rounded.Edit,
                        tint = Color.White,
                        onClick = {
                            onDismiss()
                            onEnterJiggleMode()
                        }
                    )
                    ContextMenuRow(
                        title = "Ungroup Apps",
                        icon = Icons.Rounded.FolderOff,
                        tint = IslandCoral,
                        onClick = onUngroup
                    )
                }
            }
        }
    }
}

@Composable
fun GroupPickerModal(
    app: InstalledApp,
    folders: List<HomeItem.AppFolder>,
    onDismiss: () -> Unit,
    onSelectGroup: (HomeItem.AppFolder) -> Unit,
    onCreateNewGroup: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScrimBackdrop)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            QweaLiquidGlassBackground(
                shape = RoundedCornerShape(26.dp),
                highContrast = true,
                dynamicBackground = true
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            Text(
                text = "Move ${app.label} to Folder",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            LazyColumn(
                modifier = Modifier.height((folders.size * 52).coerceIn(60, 240).dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(folders, key = { it.id }) { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onSelectGroup(folder) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(folder.title, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Text("${folder.apps.size} apps", style = MaterialTheme.typography.labelSmall, color = IslandCyan)
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(IslandBlue.copy(alpha = 0.28f))
                    .clickable(onClick = onCreateNewGroup)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(" New Folder", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
            }
        }
    }
}

@Composable
fun RenameGroupModal(
    folder: HomeItem.AppFolder,
    onDismiss: () -> Unit,
    onConfirmRename: (String) -> Unit
) {
    var titleText by remember(folder.id) { mutableStateOf(folder.title) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScrimBackdrop)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            QweaLiquidGlassBackground(
                shape = RoundedCornerShape(26.dp),
                highContrast = true,
                dynamicBackground = true
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Text("Rename Folder", style = MaterialTheme.typography.titleLarge, color = Color.White)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                BasicTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    cursorBrush = SolidColor(IslandCyan),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
                Text(
                    text = "Save",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = IslandCyan,
                    modifier = Modifier
                        .clickable { onConfirmRename(titleText) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            }
        }
    }
}

@Composable
private fun ContextMenuRow(
    title: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = tint
        )
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryAppsBottomSheet(
    category: AppCategory,
    apps: List<InstalledApp>,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongClickApp: (InstalledApp) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = IslandSurfaceElevated,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.height(340.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(apps, key = { it.appKey }) { app ->
                    AppShortcutTile(
                        app = app,
                        index = 0,
                        isJiggleMode = false,
                        iconSize = 54.dp,
                        onClick = {
                            onDismiss()
                            onLaunchApp(app)
                        },
                        onLongClick = { onLongClickApp(app) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperPickerSheet(
    state: LauncherUiState,
    onDismiss: () -> Unit,
    onSelectSystemWallpaper: () -> Unit,
    onSelectPreset: (WallpaperPreset) -> Unit,
    onPickCustomPhoto: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = IslandSurfaceElevated,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Wallpaper & Style",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            SystemStyleSection(onWallpaperApplied = onSelectSystemWallpaper)
            Text(
                text = "Launcher backdrop",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp)
            )

            val isSystemSelected = state.preferences.wallpaperMode == WallpaperMode.SYSTEM
            val hasBackdropBitmap = LocalHasBackdropWallpaper.current
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(
                            shape = RoundedCornerShape(18.dp),
                            highContrast = false,
                            highlightColor = if (isSystemSelected) IslandCyan else null
                        )
                        .clickable(onClick = onSelectSystemWallpaper)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = "System Wallpaper",
                            tint = IslandCyan
                        )
                        Column {
                            Text(
                                text = "Use Phone System Wallpaper",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Live or static wallpaper from Android",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                    }
                    if (isSystemSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Active",
                            tint = IslandCyan
                        )
                    }
                }

                if (isSystemSelected && !hasBackdropBitmap) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Android blocks apps from reading system wallpaper pixels on Android 13+. Pick a Preset or Choose from Photos for full Liquid Glass refraction.",
                            style = MaterialTheme.typography.labelSmall,
                            color = IslandCyan.copy(alpha = 0.90f)
                        )
                        Text(
                            text = "Match wallpaper photo for Liquid Glass ->",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(IslandCyan.copy(alpha = 0.22f))
                                .clickable(onClick = onPickCustomPhoto)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WallpaperPreset.entries.forEach { preset ->
                    val selected = state.preferences.wallpaperMode == WallpaperMode.PRESET &&
                        state.preferences.wallpaperPresetId == preset.id
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectPreset(preset) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) IslandCyan else GlassBorderLight,
                                    shape = RoundedCornerShape(20.dp)
                                ),
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            Image(
                                painter = painterResource(id = preset.drawableRes),
                                contentDescription = preset.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(IslandCyan),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = Color.Black,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(18.dp), highContrast = false)
                    .clickable(onClick = onPickCustomPhoto)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = "Pick Photo",
                    tint = IslandCyan
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Choose from Photos",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Uses zero-permission Android Photo Picker",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetGallerySheet(
    enabledWidgets: List<WidgetType>,
    widgetSpanSizes: Map<WidgetType, WidgetSpanSize>,
    onDismiss: () -> Unit,
    onToggleWidget: (WidgetType) -> Unit,
    onSelectWidgetSpan: (WidgetType, WidgetSpanSize) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = IslandSurfaceElevated,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Add Widget (Strict 4×6 Grid)",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            WidgetType.entries.forEach { widgetType ->
                val isEnabled = widgetType in enabledWidgets
                val activeSpan = widgetSpanSizes[widgetType] ?: widgetType.defaultSpan
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(
                            shape = RoundedCornerShape(20.dp),
                            highContrast = false,
                            highlightColor = if (isEnabled) IslandGreen else null
                        )
                        .clickable { onToggleWidget(widgetType) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = widgetType.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = widgetType.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(if (isEnabled) IslandGreen else IslandBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isEnabled) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = if (isEnabled) "Enabled" else "Add",
                                tint = if (isEnabled) Color.Black else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Grid Size Selector: Small | Medium | Large | Extra Large
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Size",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        WidgetSpanSize.entries.forEach { span ->
                            val selected = activeSpan == span
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) IslandCyan.copy(alpha = 0.28f)
                                        else Color.White.copy(alpha = 0.10f)
                                    )
                                    .border(
                                        width = 0.8.dp,
                                        color = if (selected) IslandCyan else Color.White.copy(alpha = 0.20f),
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectWidgetSpan(widgetType, span) }
                                    .padding(horizontal = 4.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (span == WidgetSpanSize.XLARGE) "X-Large" else span.title,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) IslandCyan else Color.White
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherSettingsSheet(
    state: LauncherUiState,
    onDismiss: () -> Unit,
    onSelectIconPack: (IconPackMode) -> Unit,
    onSelectCustomIconPack: (String?) -> Unit = {},
    onToggle24h: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectHapticTouchSpeed: (HapticTouchSpeed) -> Unit = {},
    onToggleBadges: (Boolean) -> Unit,
    onCreateNewFolder: () -> Unit,
    onRestoreHiddenApps: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenFullSettings: () -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = IslandSurfaceElevated,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Edit Pages & Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(18.dp),
                        highContrast = false,
                        highlightColor = IslandCyan.copy(alpha = 0.6f)
                    )
                    .clickable {
                        onDismiss()
                        onOpenFullSettings()
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = IslandCyan)
                    Column {
                        Text("All Launcher Settings", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("Glass optics, icon shape, dock, search & gestures", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                    }
                }
                Icon(Icons.Rounded.Add, contentDescription = null, tint = IslandCyan)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(18.dp), highContrast = false)
                    .clickable {
                        onDismiss()
                        onCreateNewFolder()
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = IslandCyan)
                    Column {
                        Text("Create New Folder on Page", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("Or drag any two apps together on Home", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                    }
                }
                Icon(Icons.Rounded.Add, contentDescription = null, tint = IslandCyan)
            }

            // Icon Pack Selector (Built-in + Installed 3rd-Party Icon Pack APKs)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(18.dp), highContrast = false)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activePackSubtitle = state.preferences.customIconPackPackage?.let { pkg ->
                    state.installedIconPacks.firstOrNull { it.packageName == pkg }?.label ?: pkg
                } ?: state.preferences.iconPackMode.title
                Column {
                    Text("Icon Pack", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        text = "Active: $activePackSubtitle",
                        style = MaterialTheme.typography.labelSmall,
                        color = IslandCyan
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconPackMode.entries.forEach { mode ->
                        val selected = state.preferences.customIconPackPackage == null &&
                            state.preferences.iconPackMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (selected) IslandCyan.copy(alpha = 0.28f) else Color.Transparent
                                )
                                .clickable { onSelectIconPack(mode) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) IslandCyan else Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (state.installedIconPacks.isNotEmpty()) {
                    Text(
                        text = "Installed Icon Pack APKs",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.installedIconPacks.forEach { pack ->
                            val selected = state.preferences.customIconPackPackage == pack.packageName
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) IslandCyan.copy(alpha = 0.22f)
                                        else Color.White.copy(alpha = 0.08f)
                                    )
                                    .clickable { onSelectCustomIconPack(pack.packageName) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pack.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (selected) IslandCyan else Color.White
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = IslandCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Supports installed ADW, Nova & Lawnchair icon pack APKs",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }
            }

            // Haptic Touch Speed Selector (Fast ~350ms / Default ~500ms / Slow ~1100ms)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(18.dp), highContrast = false)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Haptic Touch Speed", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            "Quick Actions hold duration (${state.preferences.hapticTouchSpeed.subtitle})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HapticTouchSpeed.entries.forEach { speed ->
                        val selected = state.preferences.hapticTouchSpeed == speed
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (selected) IslandCyan.copy(alpha = 0.28f) else Color.Transparent
                                )
                                .clickable { onSelectHapticTouchSpeed(speed) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = speed.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) IslandCyan else Color.White
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(18.dp), highContrast = false)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Notification Badges", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("Show red count pills on Phone & Mail", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                }
                Switch(
                    checked = state.preferences.showNotificationBadges,
                    onCheckedChange = onToggleBadges,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = IslandGreen)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(18.dp), highContrast = false)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("24-Hour Clock", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("Applies to Clock & Calendar widget", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                }
                Switch(
                    checked = state.preferences.use24HourClock,
                    onCheckedChange = onToggle24h,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = IslandGreen)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(18.dp), highContrast = false)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Tactile Haptics", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("Click for Quick Actions, thud for Jiggle, tick on drag", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                }
                Switch(
                    checked = state.preferences.hapticsEnabled,
                    onCheckedChange = onToggleHaptics,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = IslandGreen)
                )
            }

            if (state.preferences.hiddenFromHomePackages.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(shape = RoundedCornerShape(18.dp), highContrast = false)
                        .clickable {
                            onRestoreHiddenApps()
                            onDismiss()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = "Restore", tint = IslandCyan)
                    Text(
                        "Restore ${state.preferences.hiddenFromHomePackages.size} Hidden Apps",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
