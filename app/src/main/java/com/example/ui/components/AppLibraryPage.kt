package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.layout
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppCategory
import com.example.model.InstalledApp
import com.example.ui.theme.IslandCyan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class LibraryPodGroup(
    val id: String,
    val title: String,
    val apps: List<InstalledApp>
)

internal data class AlphabeticalAppSection(
    val letter: String,
    val apps: List<InstalledApp>
)

internal val ALPHABET_INDEX_KEYS: List<String> = ('A'..'Z').map { it.toString() } + "#"

internal fun buildAlphabeticalAppSections(
    allApps: List<InstalledApp>,
    query: String
): List<AlphabeticalAppSection> {
    val trimmed = query.trim()
    val filtered = if (trimmed.isEmpty()) {
        allApps
    } else {
        allApps.filter { app ->
            app.label.contains(trimmed, ignoreCase = true) ||
                app.packageName.contains(trimmed, ignoreCase = true) ||
                app.category.displayName.contains(trimmed, ignoreCase = true)
        }
    }

    val sorted = filtered.sortedBy { it.label.lowercase() }
    val grouped = sorted.groupBy { app ->
        val first = app.label.trim().firstOrNull()?.uppercaseChar()
        if (first != null && first in 'A'..'Z') first.toString() else "#"
    }

    return ALPHABET_INDEX_KEYS.mapNotNull { key ->
        val sectionApps = grouped[key] ?: return@mapNotNull null
        if (sectionApps.isEmpty()) null else AlphabeticalAppSection(letter = key, apps = sectionApps)
    }
}

internal fun resolveSectionScrollItemIndex(
    sections: List<AlphabeticalAppSection>,
    targetLetter: String
): Int {
    if (sections.isEmpty()) return 0
    val headerIndices = mutableMapOf<String, Int>()
    var cursor = 0
    for (section in sections) {
        headerIndices[section.letter] = cursor
        cursor += 1 + section.apps.size
    }
    headerIndices[targetLetter]?.let { return it }

    val targetPos = ALPHABET_INDEX_KEYS.indexOf(targetLetter).takeIf { it >= 0 } ?: 0
    for (idx in targetPos until ALPHABET_INDEX_KEYS.size) {
        headerIndices[ALPHABET_INDEX_KEYS[idx]]?.let { return it }
    }
    for (idx in (targetPos - 1) downTo 0) {
        headerIndices[ALPHABET_INDEX_KEYS[idx]]?.let { return it }
    }
    return 0
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppLibraryPage(
    allApps: List<InstalledApp>,
    recentApps: List<InstalledApp>,
    categorizedApps: Map<AppCategory, List<InstalledApp>>,
    isSearchActive: Boolean,
    onSetSearchActive: (Boolean) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongClickApp: (InstalledApp) -> Unit = {},
    onOpenCategoryFolder: (title: String, apps: List<InstalledApp>, originRect: Rect?) -> Unit,
    onAtTopChanged: (Boolean) -> Unit = {},
    onScrollStateChanged: (Boolean) -> Unit = {},
    /** 0..1 while the user pulls down to search (and while it settles); negative = not driven, follow [isSearchActive]. */
    pullProgress: Float = -1f,
    modifier: Modifier = Modifier
) {
    val reveal = if (pullProgress < 0f) (if (isSearchActive) 1f else 0f) else pullProgress.coerceIn(0f, 1f)
    val pullDensity = androidx.compose.ui.platform.LocalDensity.current
    var query by remember { mutableStateOf("") }
    val gridState = rememberLazyGridState()
    val azListState = rememberLazyListState()
    val podBoundsMap = remember { mutableStateMapOf<String, Rect>() }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // The text field itself only appears once the pull has finished; until then the "App Library" label glides left and dims.
    val showField = isSearchActive && (pullProgress < 0f || pullProgress >= 0.97f)
    LaunchedEffect(showField) {
        if (showField) {
            delay(40L)
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        }
    }
    LaunchedEffect(isSearchActive) {
        if (!isSearchActive) {
            query = ""
            keyboardController?.hide()
        }
    }

    val isAtTop by remember(isSearchActive) {
        derivedStateOf {
            if (isSearchActive) {
                azListState.firstVisibleItemIndex == 0 && azListState.firstVisibleItemScrollOffset == 0
            } else {
                gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
            }
        }
    }
    LaunchedEffect(isAtTop) {
        onAtTopChanged(isAtTop)
    }
    val isLibraryScrollInProgress by remember(isSearchActive) {
        derivedStateOf {
            if (isSearchActive) azListState.isScrollInProgress else gridState.isScrollInProgress
        }
    }
    LaunchedEffect(isLibraryScrollInProgress) {
        onScrollStateChanged(isLibraryScrollInProgress)
    }
    DisposableEffect(Unit) {
        onDispose {
            onAtTopChanged(true)
            onScrollStateChanged(false)
        }
    }

    val alphabeticalSections = remember(allApps, query) {
        buildAlphabeticalAppSections(allApps = allApps, query = query)
    }
    val topSearchMatch = remember(query, allApps) {
        if (query.trim().isEmpty()) null else rankMatchingApps(query, allApps).firstOrNull()
    }
    val submitSearchAction = {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && topSearchMatch != null) {
            keyboardController?.hide()
            onLaunchApp(topSearchMatch)
        }
    }

    Column(
        modifier = modifier
            .testTag("app_library_page")
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Top App Library Search Bar Pill + Cancel Button (iOS App Library style)
        Row(
            modifier = Modifier
                .zIndex(1f)
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = !isSearchActive
                    ) {
                        onSetSearchActive(true)
                    }
            ) {
                QweaLiquidGlassBackground(
                    shape = RoundedCornerShape(22.dp),
                    highContrast = false
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    contentAlignment = if (showField) Alignment.CenterStart
                    else androidx.compose.ui.BiasAlignment(horizontalBias = -reveal, verticalBias = 0f)
                ) {
                if (!showField) {
                    // 0.85 (resting, centred) -> 0.56 (the search placeholder colour) while sliding to the left edge
                    val labelAlpha = 0.85f - 0.29f * reveal
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search App Library",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "App Library",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = Color.White.copy(alpha = labelAlpha)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search App Library",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "App Library",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = Color.White.copy(alpha = 0.56f),
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 17.sp,
                                    color = Color.White
                                ),
                                cursorBrush = SolidColor(Color.White),
                                keyboardOptions = KeyboardOptions(
                                    imeAction = if (topSearchMatch != null) ImeAction.Go else ImeAction.Search
                                ),
                                keyboardActions = KeyboardActions(
                                    onSearch = { submitSearchAction() },
                                    onGo = { submitSearchAction() },
                                    onDone = { submitSearchAction() }
                                ),
                                modifier = Modifier
                                    .testTag("app_library_search")
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter) {
                                            if (keyEvent.type == KeyEventType.KeyUp) {
                                                submitSearchAction()
                                            }
                                            true
                                        } else {
                                            false
                                        }
                                    }
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    tint = Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
                }
            }

            // The bar eases down to its search width while Cancel grows and fades in beside it, driven by the pull.
            Box(
                modifier = Modifier
                    .width((78.dp * reveal))
                    .graphicsLayer { alpha = reveal }
                    .clipToBounds()
            ) {
                Box(
                    modifier = Modifier
                        .requiredWidth(78.dp)
                        .testTag("app_library_cancel_button")
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = isSearchActive) {
                            keyboardController?.hide()
                            query = ""
                            onSetSearchActive(false)
                        }
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color.White.copy(alpha = 0.94f),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        if (isSearchActive) {
            // iOS App Library A–Z Alphabetical List + Right-Edge A–Z # Scroller Index
            val availableLetters = remember(alphabeticalSections) {
                alphabeticalSections.map { it.letter }.toSet()
            }
            var activeScrubLetter by remember { mutableStateOf<String?>(null) }
            var indexBarHeightPx by remember { mutableIntStateOf(1) }

            Box(
                modifier = Modifier
                    .testTag("app_library_az_list_container")
                    .graphicsLayer { alpha = reveal }
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .imePadding()
            ) {
                if (alphabeticalSections.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No installed apps matching \"$query\"",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.68f),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                    LazyColumn(
                        state = azListState,
                        modifier = Modifier
                            .testTag("app_library_az_list")
                            .fillMaxSize()
                            .padding(end = 26.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = navBottom + 28.dp)
                    ) {
                        alphabeticalSections.forEach { section ->
                            item(key = "header_${section.letter}") {
                                Text(
                                    text = section.letter,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 4.dp, top = 12.dp, bottom = 6.dp)
                                )
                            }
                            itemsIndexed(
                                items = section.apps,
                                key = { idx, app -> "az_${section.letter}_${idx}_${app.appKey}" }
                            ) { idx, app ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .combinedClickable(
                                                onClick = {
                                                    keyboardController?.hide()
                                                    onLaunchApp(app)
                                                },
                                                onLongClick = {
                                                    onLongClickApp(app)
                                                }
                                            )
                                            .padding(horizontal = 4.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        SquircleAppIcon(
                                            fittedIcon = app.fittedIcon,
                                            foregroundGlyph = app.foregroundGlyph,
                                            drawable = app.icon,
                                            packageName = app.packageName,
                                            label = app.label,
                                            size = 46.dp,
                                            cornerRadius = 11.5.dp
                                        )
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 16.5.sp,
                                                fontWeight = FontWeight.Normal
                                            ),
                                            color = Color.White.copy(alpha = 0.96f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (idx < section.apps.lastIndex) {
                                        HorizontalDivider(
                                            color = Color.White.copy(alpha = 0.10f),
                                            thickness = 0.45.dp,
                                            modifier = Modifier.padding(start = 64.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }

                    // Right-Edge Vertical A–Z # Index Bar (tap or drag to jump directly to section)
                    Column(
                        modifier = Modifier
                            .testTag("app_library_az_index_bar")
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .padding(top = 6.dp, bottom = navBottom + 18.dp)
                            .width(24.dp)
                            .onSizeChanged { indexBarHeightPx = it.height.coerceAtLeast(1) }
                            .pointerInput(alphabeticalSections, indexBarHeightPx) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()

                                    fun jumpToY(yPx: Float) {
                                        val frac = (yPx / indexBarHeightPx.toFloat()).coerceIn(0f, 0.9999f)
                                        val letterIdx = (frac * ALPHABET_INDEX_KEYS.size)
                                            .toInt()
                                            .coerceIn(0, ALPHABET_INDEX_KEYS.lastIndex)
                                        val letter = ALPHABET_INDEX_KEYS[letterIdx]
                                        if (activeScrubLetter != letter) {
                                            activeScrubLetter = letter
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val targetItem = resolveSectionScrollItemIndex(
                                                sections = alphabeticalSections,
                                                targetLetter = letter
                                            )
                                            scope.launch {
                                                azListState.scrollToItem(targetItem)
                                            }
                                        }
                                    }

                                    jumpToY(down.position.y)
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (change.changedToUpIgnoreConsumed()) {
                                            change.consume()
                                            activeScrubLetter = null
                                            break
                                        }
                                        change.consume()
                                        jumpToY(change.position.y)
                                    }
                                }
                            },
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ALPHABET_INDEX_KEYS.forEach { letter ->
                            val isSelected = activeScrubLetter == letter
                            val hasApps = letter in availableLetters
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (isSelected) 11.5.sp else 10.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    lineHeight = 11.sp
                                ),
                                color = when {
                                    isSelected -> IslandCyan
                                    hasApps -> Color.White.copy(alpha = 0.88f)
                                    else -> Color.White.copy(alpha = 0.42f)
                                },
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Floating Section Scrub Bubble when dragging the A–Z index
                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeScrubLetter != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 36.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            QweaLiquidGlassBackground(
                                shape = RoundedCornerShape(16.dp),
                                highContrast = true,
                                useModalBackdrop = true,
                                dynamicBackground = true
                            )
                            Text(
                                text = activeScrubLetter.orEmpty(),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        } else {
            val podGroups = remember(allApps, recentApps, categorizedApps) {
                buildList {
                    val suggestions = (recentApps + allApps).distinctBy { it.appKey }.take(4)
                    if (suggestions.isNotEmpty()) {
                        add(
                            LibraryPodGroup(
                                id = "pod_suggestions",
                                title = "Suggestions",
                                apps = suggestions
                            )
                        )
                    }
                    val recentlyAdded = allApps.reversed().take(7)
                    if (recentlyAdded.isNotEmpty()) {
                        add(
                            LibraryPodGroup(
                                id = "pod_recently_added",
                                title = "Recently Added",
                                apps = recentlyAdded
                            )
                        )
                    }
                    categorizedApps.forEach { (category, apps) ->
                        if (category != AppCategory.OTHER && apps.isNotEmpty()) {
                            add(
                                LibraryPodGroup(
                                    id = "pod_${category.name}",
                                    title = category.displayName,
                                    apps = apps
                                )
                            )
                        }
                    }
                }
            }

            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                val underBarDp = 68.dp // spacer + search bar + spacer: the grid extends up behind them
                val underBarPx = with(pullDensity) { underBarDp.roundToPx() }
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val p = measurable.measure(
                                constraints.copy(minHeight = 0, maxHeight = constraints.maxHeight + underBarPx)
                            )
                            layout(p.width, constraints.maxHeight) { p.place(0, -underBarPx) }
                        }
                        .graphicsLayer {
                            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                            // everything under the search bar is pulled down and fades away as the search list comes in
                            translationY = reveal * with(pullDensity) { 96.dp.toPx() }
                            alpha = (1f - reveal * 1.15f).coerceIn(0f, 1f)
                        }
                        .drawWithContent {
                            drawContent()
                            // content slides behind the bar and fades out instead of being cut off by a hard edge
                            val fadeStart = underBarPx * 0.55f
                            val fadeEnd = underBarPx + 34.dp.toPx()
                            drawRect(
                                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0f to Color.Transparent,
                                        (fadeStart / size.height).coerceIn(0f, 1f) to Color.Transparent,
                                        (fadeEnd / size.height).coerceIn(0f, 1f) to Color.Black,
                                        1f to Color.Black
                                    )
                                ),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                            )
                        }
                        .testTag("app_library_folders_grid")
                        .widthIn(max = 560.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(top = underBarDp, bottom = navBottom + 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(podGroups, key = { it.id }) { pod ->
                        Box(
                            modifier = Modifier.graphicsLayer {
                                // blur ramps up as a card's top edge climbs behind the search bar
                                if (android.os.Build.VERSION.SDK_INT >= 31) {
                                    val y = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == pod.id }?.offset?.y
                                    if (y != null) {
                                        val zone = underBarPx + 70.dp.toPx()
                                        val t = ((zone - y) / zone).coerceIn(0f, 1f)
                                        if (t > 0.01f) {
                                            val r = t * 14.dp.toPx()
                                            renderEffect = androidx.compose.ui.graphics.BlurEffect(
                                                r, r, androidx.compose.ui.graphics.TileMode.Decal
                                            )
                                        }
                                    }
                                }
                            }
                        ) {
                            CategoryPodCard(
                                title = pod.title,
                                apps = pod.apps,
                                onLaunchApp = onLaunchApp,
                                onOpenFolder = {
                                    onOpenCategoryFolder(pod.title, pod.apps, podBoundsMap[pod.id])
                                },
                                onBoundsChanged = { rect -> podBoundsMap[pod.id] = rect }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryPodCard(
    title: String,
    apps: List<InstalledApp>,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenFolder: () -> Unit,
    onBoundsChanged: (Rect) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(166.dp)
                .onGloballyPositioned { coords ->
                    if (!coords.isAttached) return@onGloballyPositioned
                    val r = coords.boundsInRoot()
                    if (r.width > 0f && r.height > 0f) {
                        onBoundsChanged(r)
                    }
                }
                .clickable(onClick = onOpenFolder)
        ) {
            QweaLiquidGlassBackground(
                shape = RoundedCornerShape(30.dp),
                highContrast = false
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                val topThree = apps.take(3)
            val overflowApps = apps.drop(3)

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LibraryPodSlot(topThree.getOrNull(0), onLaunchApp, Modifier.weight(1f))
                    LibraryPodSlot(topThree.getOrNull(1), onLaunchApp, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LibraryPodSlot(topThree.getOrNull(2), onLaunchApp, Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenFolder),
                        contentAlignment = Alignment.Center
                    ) {
                        if (overflowApps.size <= 1) {
                            val fourth = overflowApps.firstOrNull()
                            if (fourth != null) {
                                SquircleAppIcon(
                                    fittedIcon = fourth.fittedIcon,
                                    foregroundGlyph = fourth.foregroundGlyph,
                                    drawable = fourth.icon,
                                    packageName = fourth.packageName,
                                    label = fourth.label,
                                    size = 56.dp,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.clickable { onLaunchApp(fourth) }
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    overflowApps.getOrNull(0)?.let {
                                        SquircleAppIcon(
                                            fittedIcon = it.fittedIcon,
                                            foregroundGlyph = it.foregroundGlyph,
                                            drawable = it.icon,
                                            packageName = it.packageName,
                                            label = it.label,
                                            size = 25.dp,
                                            cornerRadius = 6.dp
                                        )
                                    }
                                    overflowApps.getOrNull(1)?.let {
                                        SquircleAppIcon(
                                            fittedIcon = it.fittedIcon,
                                            foregroundGlyph = it.foregroundGlyph,
                                            drawable = it.icon,
                                            packageName = it.packageName,
                                            label = it.label,
                                            size = 25.dp,
                                            cornerRadius = 6.dp
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    overflowApps.getOrNull(2)?.let {
                                        SquircleAppIcon(
                                            fittedIcon = it.fittedIcon,
                                            foregroundGlyph = it.foregroundGlyph,
                                            drawable = it.icon,
                                            packageName = it.packageName,
                                            label = it.label,
                                            size = 25.dp,
                                            cornerRadius = 6.dp
                                        )
                                    }
                                    overflowApps.getOrNull(3)?.let {
                                        SquircleAppIcon(
                                            fittedIcon = it.fittedIcon,
                                            foregroundGlyph = it.foregroundGlyph,
                                            drawable = it.icon,
                                            packageName = it.packageName,
                                            label = it.label,
                                            size = 25.dp,
                                            cornerRadius = 6.dp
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
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LibraryPodSlot(
    app: InstalledApp?,
    onLaunchApp: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (app != null) {
            SquircleAppIcon(
                fittedIcon = app.fittedIcon,
                foregroundGlyph = app.foregroundGlyph,
                drawable = app.icon,
                packageName = app.packageName,
                label = app.label,
                size = 56.dp,
                cornerRadius = 14.dp,
                modifier = Modifier.clickable { onLaunchApp(app) }
            )
        }
    }
}
