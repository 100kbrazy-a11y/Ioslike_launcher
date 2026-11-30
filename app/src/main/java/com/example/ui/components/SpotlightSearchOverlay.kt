package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeviceFileItem
import com.example.model.InstalledApp
import com.example.model.KeepNoteItem
import com.example.ui.theme.IslandAmber
import com.example.ui.theme.IslandBlue
import com.example.ui.theme.IslandCyan
import com.example.viewmodel.LauncherUiState
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

internal data class SpotlightFilterResult(
    val apps: List<InstalledApp>,
    val matchingKeepNotes: List<KeepNoteItem>,
    val matchingFiles: List<DeviceFileItem>,
    val showScanAction: Boolean,
    val showKeepKeywordActions: Boolean,
    val showFilesKeywordActions: Boolean,
    val showWebFallback: Boolean
)

internal fun rankMatchingApps(query: String, allApps: List<InstalledApp>): List<InstalledApp> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    val wordDelimiters = charArrayOf(' ', '-', '_', '.')
    return allApps
        .mapNotNull { app ->
            val labelLower = app.label.lowercase()
            val qLower = q.lowercase()
            val rank = when {
                labelLower == qLower -> 0
                labelLower.startsWith(qLower) -> 1
                labelLower.split(*wordDelimiters).any { it.startsWith(qLower) } -> 2
                labelLower.contains(qLower) -> 3
                app.packageName.contains(qLower, ignoreCase = true) -> 4
                else -> return@mapNotNull null
            }
            rank to app
        }
        .sortedWith(compareBy<Pair<Int, InstalledApp>> { it.first }.thenBy { it.second.label.lowercase() })
        .map { it.second }
}

internal fun isScanDocumentQuery(query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return false
    val scanKeywords = listOf("scan", "scanner", "document", "pdf", "receipt")
    return scanKeywords.any { kw ->
        (q.length >= 2 && kw.startsWith(q)) || q.contains(kw)
    }
}

internal fun isKeepNoteKeywordQuery(query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.length < 3) return false
    return listOf("note", "notes", "keep").any { kw -> kw.startsWith(q) || q.contains(kw) }
}

internal fun isFilesKeywordQuery(query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.length < 3) return false
    return listOf("file", "files", "folder", "downloads", "document", "documents").any { kw ->
        kw.startsWith(q) || q.contains(kw)
    }
}

internal fun isWebSearchQuery(query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return false
    if (q.startsWith("http://") || q.startsWith("https://") || q.startsWith("www.")) return true
    if (listOf(".com", ".org", ".net", ".io", ".dev", ".edu", ".gov").any { q.contains(it) }) return true
    return q.length >= 3 && listOf("search", "web", "browser", "google", "internet").any { kw ->
        kw.startsWith(q) || q.contains(kw)
    }
}

internal fun computeSpotlightFilterResult(
    query: String,
    allApps: List<InstalledApp>,
    recentApps: List<InstalledApp>,
    keepNotes: List<KeepNoteItem>,
    searchableFiles: List<DeviceFileItem>,
    showMoreApps: Boolean
): SpotlightFilterResult {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) {
        val pool = (recentApps + allApps).distinctBy { it.appKey }
        return SpotlightFilterResult(
            apps = pool.take(if (showMoreApps) 8 else 4),
            matchingKeepNotes = emptyList(),
            matchingFiles = emptyList(),
            showScanAction = false,
            showKeepKeywordActions = false,
            showFilesKeywordActions = false,
            showWebFallback = false
        )
    }

    val matchingApps = rankMatchingApps(trimmed, allApps).take(8)
    val matchingNotes = keepNotes.filter {
        it.title.contains(trimmed, ignoreCase = true) ||
            it.content.contains(trimmed, ignoreCase = true)
    }
    val matchingFiles = searchableFiles.filter {
        it.name.contains(trimmed, ignoreCase = true) ||
            it.folderLabel.contains(trimmed, ignoreCase = true)
    }
    val showScan = isScanDocumentQuery(trimmed)
    val showKeepKw = isKeepNoteKeywordQuery(trimmed)
    val showFilesKw = isFilesKeywordQuery(trimmed)
    val hasAnyLocalMatch = matchingApps.isNotEmpty() ||
        matchingNotes.isNotEmpty() ||
        matchingFiles.isNotEmpty() ||
        showScan ||
        showKeepKw ||
        showFilesKw

    return SpotlightFilterResult(
        apps = matchingApps,
        matchingKeepNotes = matchingNotes,
        matchingFiles = matchingFiles,
        showScanAction = showScan,
        showKeepKeywordActions = showKeepKw,
        showFilesKeywordActions = showFilesKw,
        showWebFallback = !hasAnyLocalMatch || isWebSearchQuery(trimmed)
    )
}

@Composable
fun SpotlightSearchOverlay(
    state: LauncherUiState,
    revealProgress: Float = 1f,
    onDismiss: () -> Unit,
    onDragDismissDelta: (Float) -> Unit = {},
    onEndDragDismiss: () -> Unit = {},
    onLaunchApp: (InstalledApp) -> Unit,
    onSearchWeb: (String) -> Unit,
    onSearchKeepNotes: (String) -> Unit,
    onCreateKeepNote: (String) -> Unit,
    onOpenFile: (DeviceFileItem?) -> Unit,
    onScanDocument: () -> Unit,
    /** ranked output of the search engine and the query it answers (the UI ignores output for an older query) */
    searchResults: List<com.example.search.SearchResult> = emptyList(),
    searchResultsQuery: String = "",
    onOpenSearchResult: (com.example.search.SearchResult) -> Unit = {},
    showSearchAccessPrompt: Boolean = false,
    onAllowSearchAccess: () -> Unit = {},
    onQuickAction: (com.example.search.SearchResult, com.example.search.QuickKind) -> Unit = { _, _ -> },
    onSendSms: (com.example.search.SearchResult, String) -> com.example.search.SmsOutcome = { _, _ -> com.example.search.SmsOutcome.FAILED },
    onRequestSmsPermission: (onResult: (Boolean) -> Unit) -> Unit = { it(false) },
    onSmsFallback: (com.example.search.SearchResult, String) -> Unit = { _, _ -> }
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val viewConfig = LocalViewConfiguration.current
    var showMoreApps by remember { mutableStateOf(false) }
    val clampedProgress = revealProgress.coerceIn(0f, 1f)

    val query = state.spotlightQuery.trim()
    val filterResult = remember(
        query,
        state.allApps,
        state.recentApps,
        state.preferences.keepNotes,
        state.searchableFiles,
        showMoreApps
    ) {
        computeSpotlightFilterResult(
            query = query,
            allApps = state.allApps,
            recentApps = state.recentApps,
            keepNotes = state.preferences.keepNotes,
            searchableFiles = state.searchableFiles,
            showMoreApps = showMoreApps
        )
    }
    val panel = remember(query) { SearchPanelState() }
    val resultCallbacks = remember(onOpenSearchResult, onQuickAction, onSendSms, onRequestSmsPermission, onSmsFallback) {
        SearchResultCallbacks(onOpenSearchResult, onQuickAction, onSendSms, onRequestSmsPermission, onSmsFallback)
    }
    val appsByPackage = remember(state.allApps) { state.allApps.distinctBy { it.packageName }.associateBy { it.packageName } }
    val engineReady = query.isNotEmpty() && searchResultsQuery.trim() == query
    val engineResults = if (engineReady) searchResults else emptyList()
    val engineApps = remember(engineResults, state.allApps) {
        if (!engineReady) null else {
            val byKey = state.allApps.associateBy { it.appKey }
            engineResults.asSequence()
                .filter { it.type == com.example.search.ResultType.APP }
                .mapNotNull { r -> (r.action as? com.example.search.SearchAction.LaunchApp)?.let { byKey[it.appKey] } }
                .take(8)
                .toList()
        }
    }
    val allMatchedApps = if (query.isEmpty()) filterResult.apps else (engineApps ?: filterResult.apps)
    val suggestedOrFilteredApps = if (query.isNotEmpty() && !showMoreApps) allMatchedApps.take(4) else allMatchedApps
    val matchingKeepNotes = filterResult.matchingKeepNotes
    val engineHasFiles = engineResults.any { it.type == com.example.search.ResultType.FILE }
    val matchingFiles = if (engineHasFiles) emptyList() else filterResult.matchingFiles
    val showWebFallbackNow = if (engineReady) {
        engineResults.none { it.type != com.example.search.ResultType.WEB } || isWebSearchQuery(query)
    } else filterResult.showWebFallback

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val safeTopPadding = maxOf(statusTop, cutoutTop, 38.dp) + 8.dp

    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    var hasTransientMotion by remember { mutableStateOf(false) }
    var isFirstLayoutSample by remember { mutableStateOf(true) }
    LaunchedEffect(imeBottomPx, showMoreApps, query) {
        if (isFirstLayoutSample) {
            isFirstLayoutSample = false
        } else {
            hasTransientMotion = true
            delay(380L)
            hasTransientMotion = false
        }
    }
    val isOverlayGlassMoving = LocalIsGlassBackdropMoving.current ||
        clampedProgress in 0.001f..0.999f ||
        listState.isScrollInProgress ||
        hasTransientMotion

    val palette = LocalWallpaperDynamicPalette.current
    val surfaceBlur = palette.surfaceBlurIntensity.coerceIn(0f, 1f)

    CompositionLocalProvider(LocalIsGlassBackdropMoving provides isOverlayGlassMoving) {
        Box(
            modifier = Modifier
                .testTag("spotlight_overlay")
            .fillMaxSize()
            .background(
                lerp(
                    Color(0xFF070916),
                    palette.ambientSurfaceTint,
                    0.38f
                ).copy(alpha = (0.28f + surfaceBlur * 0.42f) * clampedProgress)
            )
            .pointerInput(listState) {
                val touchSlop = viewConfig.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var totalDx = 0f
                    var totalDy = 0f
                    var isDraggingUpDismiss = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.changedToUpIgnoreConsumed()) {
                            if (isDraggingUpDismiss) {
                                change.consume()
                                onEndDragDismiss()
                            }
                            break
                        }
                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y
                        val atTopOfList = listState.firstVisibleItemIndex == 0 &&
                            listState.firstVisibleItemScrollOffset == 0

                        if (!isDraggingUpDismiss) {
                            if (abs(totalDx) > touchSlop * 1.3f && abs(totalDx) > abs(totalDy)) {
                                break
                            }
                            // Swipe up when at top of results dismisses search and shrinks the pill back
                            if (totalDy < -touchSlop * 1.2f && abs(totalDy) > abs(totalDx) * 1.25f && atTopOfList) {
                                isDraggingUpDismiss = true
                                keyboardController?.hide()
                            }
                        }

                        if (isDraggingUpDismiss) {
                            change.consume()
                            onDragDismissDelta(delta.y)
                        }
                    }
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(top = safeTopPadding)
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Scrollable Results Area (moves 1:1 with layout offset so AndroidView glass coordinates stay exact)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .offset {
                        IntOffset(0, (-(1f - clampedProgress) * 52.dp.toPx()).roundToInt())
                    }
                    .graphicsLayer {
                        alpha = (clampedProgress * 2.4f).coerceIn(0f, 1f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    ),
                contentPadding = PaddingValues(top = 14.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 0. Calculator / conversion / link / phone answers from the search engine
                searchInstantSection(engineResults, panel, resultCallbacks)

                // 1. Suggestions Header + 4-Column Frosted Glass Pod
                // Shown when empty (Suggestions) or when matching apps exist (Top Hit Apps)
                if (query.isEmpty() || suggestedOrFilteredApps.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .testTag("spotlight_siri_suggestions")
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (query.isEmpty()) "Suggestions" else "Top Hit Apps",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                if ((query.isEmpty() && state.allApps.size > 4) || (query.isNotEmpty() && allMatchedApps.size > 4)) {
                                    Text(
                                        text = if (showMoreApps) "Show Less" else "Show More",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.clickable { showMoreApps = !showMoreApps }
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                QweaLiquidGlassBackground(
                                    shape = RoundedCornerShape(28.dp),
                                    highContrast = false,
                                    useModalBackdrop = true,
                                    dynamicBackground = isOverlayGlassMoving
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 16.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    suggestedOrFilteredApps.chunked(4).forEach { rowApps ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            rowApps.forEachIndexed { idx, app ->
                                                AppShortcutTile(
                                                    app = app,
                                                    index = idx,
                                                    isJiggleMode = false,
                                                    iconSize = 62.dp,
                                                    onClick = { onLaunchApp(app) },
                                                    onLongClick = {
                                                        if (!app.isInternalLauncherApp) panel.hold("app:${app.appKey}")
                                                    }
                                                )
                                            }
                                            repeat((4 - rowApps.size).coerceAtLeast(0)) {
                                                Spacer(modifier = Modifier.size(62.dp))
                                            }
                                        }
                                    }
                                    val heldApp = suggestedOrFilteredApps.firstOrNull { "app:${it.appKey}" == panel.heldId }
                                    if (heldApp != null) {
                                        val appResult = com.example.search.SearchResult(
                                            id = "app:${heldApp.appKey}", type = com.example.search.ResultType.APP, title = heldApp.label,
                                            subtitle = heldApp.category.displayName,
                                            action = com.example.search.SearchAction.LaunchApp(heldApp.appKey), score = 0f
                                        )
                                        val appTransition = remember(heldApp.appKey) {
                                            androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true }
                                        }
                                        androidx.compose.animation.AnimatedVisibility(
                                            visibleState = appTransition,
                                            enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn()
                                        ) {
                                            QuickPanel(appResult, panel, resultCallbacks, headline = heldApp.label)
                                        }
                                    }
                                }
                                }
                            }
                        }
                    }
                }

                // 1b. Permission prompt (empty screen) and the engine's shortcut / settings / contact / calendar / file / web sections
                searchAccessPrompt(visible = query.isEmpty() && showSearchAccessPrompt, onAllow = onAllowSearchAccess)
                searchEngineSections(engineResults, query, appsByPackage, panel, resultCallbacks)

                // 2. Contextual Scan Document Action (only shown when typed query applies to scanning/documents)
                if (filterResult.showScanAction) {
                    item {
                        Column(
                            modifier = Modifier
                                .testTag("spotlight_scan_action")
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                        ) {
                            SpotlightShortcutActionRow(
                                badgeColor = Color(0xFF38BDF8),
                                badgeIcon = Icons.Rounded.Folder,
                                title = "Scan Document",
                                trailingIcon = Icons.Rounded.CropFree,
                                onClick = onScanDocument
                            )
                        }
                    }
                }

                // 3. Keep Notes Search Section (only when notes match query or query targets Keep/Notes)
                if (matchingKeepNotes.isNotEmpty() || filterResult.showKeepKeywordActions) {
                    item {
                        SpotlightSectionCard(
                            title = if (matchingKeepNotes.isNotEmpty()) {
                                "Keep Notes (${matchingKeepNotes.size})"
                            } else {
                                "Keep Notes"
                            }
                        ) {
                            matchingKeepNotes.forEachIndexed { idx, note ->
                                SpotlightResultItemRow(
                                    icon = Icons.Rounded.Lightbulb,
                                    iconBg = Color(0xFFF59E0B),
                                    title = note.title,
                                    subtitle = "${note.content} • ${note.updatedLabel}",
                                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                    onClick = { onSearchKeepNotes(query.ifBlank { note.title }) }
                                )
                                if (idx < matchingKeepNotes.lastIndex || filterResult.showKeepKeywordActions) {
                                    HorizontalDivider(
                                        color = Color.White.copy(alpha = 0.10f),
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(start = 52.dp)
                                    )
                                }
                            }

                            if (filterResult.showKeepKeywordActions) {
                                SpotlightResultItemRow(
                                    icon = Icons.Rounded.Search,
                                    iconBg = IslandAmber,
                                    title = "Search \"$query\" in Keep Notes",
                                    subtitle = "Open Google Keep Notes search",
                                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                    onClick = { onSearchKeepNotes(query) }
                                )
                                HorizontalDivider(
                                    color = Color.White.copy(alpha = 0.10f),
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(start = 52.dp)
                                )
                                SpotlightResultItemRow(
                                    icon = Icons.AutoMirrored.Rounded.NoteAdd,
                                    iconBg = Color(0xFF10B981),
                                    title = "Save \"$query\" to Keep Notes",
                                    subtitle = "Create a new Keep Note and open Keep",
                                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                    onClick = { onCreateKeepNote(query) }
                                )
                            }
                        }
                    }
                }

                // 4. Files & On-Device Documents Search Section (only when files match query or query targets Files)
                if (matchingFiles.isNotEmpty() || filterResult.showFilesKeywordActions) {
                    item {
                        SpotlightSectionCard(
                            title = if (matchingFiles.isNotEmpty()) {
                                "Files (${matchingFiles.size})"
                            } else {
                                "Files & Documents"
                            }
                        ) {
                            matchingFiles.forEachIndexed { idx, fileItem ->
                                SpotlightResultItemRow(
                                    icon = Icons.Rounded.Description,
                                    iconBg = Color(0xFF38BDF8),
                                    title = fileItem.name,
                                    subtitle = "${fileItem.folderLabel} • ${fileItem.sizeLabel}",
                                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                    onClick = { onOpenFile(fileItem) }
                                )
                                if (idx < matchingFiles.lastIndex || filterResult.showFilesKeywordActions) {
                                    HorizontalDivider(
                                        color = Color.White.copy(alpha = 0.10f),
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(start = 52.dp)
                                    )
                                }
                            }

                            if (filterResult.showFilesKeywordActions) {
                                SpotlightResultItemRow(
                                    icon = Icons.Rounded.Folder,
                                    iconBg = Color(0xFF0284C7),
                                    title = "Browse \"$query\" in Files",
                                    subtitle = "Open system Files & Document Picker",
                                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                    onClick = { onOpenFile(null) }
                                )
                            }
                        }
                    }
                }

                // 5. Web Search Fallback (shown when no local items match or query targets the web)
                if (showWebFallbackNow) {
                    item {
                        SpotlightSectionCard(title = "Web Search • Default Browser") {
                            SpotlightResultItemRow(
                                icon = Icons.Rounded.Language,
                                iconBg = IslandBlue,
                                title = "Search Web for \"$query\"",
                                subtitle = "Opens in your default browser",
                                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                onClick = { onSearchWeb(query) }
                            )
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.10f),
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 52.dp)
                            )
                            SpotlightResultItemRow(
                                icon = Icons.Rounded.Search,
                                iconBg = IslandCyan,
                                title = "$query news & updates",
                                subtitle = "Google Search • Default Browser",
                                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                onClick = { onSearchWeb("$query news") }
                            )
                        }
                    }
                }
            }

            // Reserved bottom space where the single UnifiedMorphingSearchPill docks
            Spacer(modifier = Modifier.height(68.dp))
        }
    }
    }
}

/**
 * The single, unified Search Pill / Spotlight Search Bar in the entire launcher.
 * - At [morphProgress] == 0f, it sits at the exact [homePillRect] coordinates (88.dp x 30.dp) right above the Dock.
 * - As the user swipes down ([morphProgress] moves 0f -> 1f), this exact same pill expands and moves to the bottom
 *   Spotlight search bar position (100% width x 50.dp height).
 * - When the user swipes up or presses Back ([morphProgress] moves 1f -> 0f), this exact same pill shrinks and moves
 *   back to the exact same spot above the Dock — never a clone.
 */
@Composable
fun UnifiedMorphingSearchPill(
    state: LauncherUiState,
    homePillRect: Rect?,
    morphProgress: Float,
    unlockFlyInProgress: Float,
    homeChromeVisibility: Float = 1f,
    /** how far the pager has moved off the Home pages, in page widths (+ = Today side, - = App Library side): the pill slides with them */
    pageSlideFraction: Float = 0f,
    showPageDots: Boolean,
    homePageCount: Int,
    activeHomePageIndex: Int,
    onSearchPillClick: () -> Unit,
    onDotClick: (Int) -> Unit,
    onQueryChange: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onSearchWeb: (String) -> Unit,
    onDragDismissDelta: (Float) -> Unit,
    onEndDragDismiss: () -> Unit,
    /** best match from the search engine for what is typed right now (null while it is still working) */
    topSearchResult: com.example.search.SearchResult? = null,
    onOpenSearchResult: (com.example.search.SearchResult) -> Unit = {}
) {
    val density = LocalDensity.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val viewConfig = LocalViewConfiguration.current
    val p = morphProgress.coerceIn(0f, 1f)

    LaunchedEffect(state.isSpotlightOpen, p > 0.92f, state.preferences.autoFocusSpotlightKeyboard) {
        if (state.isSpotlightOpen && p > 0.92f) {
            if (state.preferences.autoFocusSpotlightKeyboard) {
                runCatching { focusRequester.requestFocus() }
                keyboardController?.show()
            }
        } else if (!state.isSpotlightOpen && p < 0.5f) {
            keyboardController?.hide()
        }
    }

    val query = state.spotlightQuery.trim()
    val firstMatchingApp = remember(query, state.allApps) {
        if (query.isEmpty()) null else rankMatchingApps(query, state.allApps).firstOrNull()
    }
    val submitQueryAction = {
        if (query.isNotEmpty()) {
            keyboardController?.hide()
            if (topSearchResult != null) {
                onOpenSearchResult(topSearchResult)
            } else if (firstMatchingApp != null) {
                onLaunchApp(firstMatchingApp)
            } else {
                onSearchWeb(query)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val rootWidthPx = with(density) { maxWidth.toPx() }
        val rootHeightPx = with(density) { maxHeight.toPx() }

        val navBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
        val imeBottomPx = WindowInsets.ime.getBottom(density).toFloat()
        val activeBottomInsetPx = maxOf(navBottomPx, imeBottomPx)

        // Exact origin coordinates of the Search Pill slot right above the Dock
        val defaultPillWidthPx = with(density) { 88.dp.toPx() }
        val defaultPillHeightPx = with(density) { 30.dp.toPx() }
        val startWidthPx = homePillRect?.width?.takeIf { it > 1f } ?: defaultPillWidthPx
        val startHeightPx = homePillRect?.height?.takeIf { it > 1f } ?: defaultPillHeightPx
        val startLeftPx = (homePillRect?.left ?: ((rootWidthPx - startWidthPx) / 2f)) + pageSlideFraction * rootWidthPx * (1f - p)
        val baseStartTopPx = homePillRect?.top
            ?: (rootHeightPx - navBottomPx - with(density) { 142.dp.toPx() })
        val unlockOffsetY = (1f - unlockFlyInProgress.coerceIn(0f, 1f)) * with(density) { 64.dp.toPx() } * (1f - p)
        val chromeSlideOffsetY = (1f - homeChromeVisibility.coerceIn(0f, 1f)) * with(density) { 145.dp.toPx() } * (1f - p)
        val startTopPx = baseStartTopPx + unlockOffsetY + chromeSlideOffsetY

        // Target coordinates when fully expanded as the Spotlight Search Bar
        val maxBarWidthPx = with(density) { 508.dp.toPx() }
        val horizontalMarginPx = with(density) { 32.dp.toPx() }
        val endWidthPx = minOf(rootWidthPx - horizontalMarginPx, maxBarWidthPx).coerceAtLeast(startWidthPx)
        val endHeightPx = with(density) { 50.dp.toPx() }
        val endLeftPx = (rootWidthPx - endWidthPx) / 2f
        val endTopPx = rootHeightPx - activeBottomInsetPx - endHeightPx - with(density) { 12.dp.toPx() }

        // Continuous 1:1 linear interpolation between the exact Home Pill Rect and the Expanded Search Bar Rect
        val currentLeftPx = startLeftPx + (endLeftPx - startLeftPx) * p
        val currentTopPx = startTopPx + (endTopPx - startTopPx) * p
        val currentWidthDp = with(density) { (startWidthPx + (endWidthPx - startWidthPx) * p).toDp() }
        val currentHeightDp = with(density) { (startHeightPx + (endHeightPx - startHeightPx) * p).toDp() }
        val currentCornerDp = (15f + 10f * p).dp

        val dotCountToRender = max(homePageCount, 1)
        val showDotsInCapsule = showPageDots && p < 0.08f
        val palette = LocalWallpaperDynamicPalette.current
        val blurFactor = palette.surfaceBlurIntensity.coerceIn(0f, 1f)
        val pillBaseAlpha = (0.22f + blurFactor * 0.58f + 0.16f * p).coerceIn(0.16f, 0.94f)
        val chromeAlpha = maxOf(homeChromeVisibility.coerceIn(0f, 1f), (p * 2.5f).coerceIn(0f, 1f))

        var pillImeAnimating by remember { mutableStateOf(false) }
        var isFirstPillImeSample by remember { mutableStateOf(true) }
        LaunchedEffect(imeBottomPx) {
            if (isFirstPillImeSample) {
                isFirstPillImeSample = false
            } else {
                pillImeAnimating = true
                delay(380L)
                pillImeAnimating = false
            }
        }
        val isPillMoving = LocalIsGlassBackdropMoving.current ||
            (p in 0.005f..0.995f) ||
            (unlockFlyInProgress in 0.005f..0.995f) ||
            (homeChromeVisibility in 0.005f..0.995f) ||
            pillImeAnimating

        Box(
            modifier = Modifier
                .testTag("spotlight_trigger")
                .offset {
                    IntOffset(
                        x = currentLeftPx.roundToInt(),
                        y = currentTopPx.roundToInt()
                    )
                }
                .width(currentWidthDp)
                .height(currentHeightDp)
                .graphicsLayer {
                    alpha = unlockFlyInProgress.coerceIn(0f, 1f) * chromeAlpha
                }
                .clip(RoundedCornerShape(currentCornerDp))
                .pointerInput(p > 0.4f) {
                    if (p <= 0.4f) return@pointerInput
                    val touchSlop = viewConfig.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var totalDx = 0f
                        var totalDy = 0f
                        var isDraggingUp = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.changedToUpIgnoreConsumed()) {
                                if (isDraggingUp) {
                                    change.consume()
                                    onEndDragDismiss()
                                }
                                break
                            }
                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y
                            if (!isDraggingUp && totalDy < -touchSlop && abs(totalDy) > abs(totalDx) * 1.2f) {
                                isDraggingUp = true
                                keyboardController?.hide()
                            }
                            if (isDraggingUp) {
                                change.consume()
                                onDragDismissDelta(delta.y)
                            }
                        }
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = p < 0.25f && !showDotsInCapsule,
                    onClick = onSearchPillClick
                ),
            contentAlignment = Alignment.Center
        ) {
            QweaLiquidGlassBackground(
                shape = RoundedCornerShape(currentCornerDp),
                highContrast = false,
                useModalBackdrop = p > 0.05f,
                dynamicBackground = isPillMoving,
                tintOverride = if (p > 0.08f) {
                    Color.White.copy(alpha = (0.06f + 0.08f * p).coerceIn(0.05f, 0.14f))
                } else {
                    null
                }
            )
            if (p < 0.22f) {
                // Compact Home Pill state: stationary zero-bounce crossfade between Page Dots and "Search"
                val compactAlpha = (1f - (p / 0.22f)).coerceIn(0f, 1f)
                val dotsAlpha by animateFloatAsState(
                    targetValue = if (showDotsInCapsule) 1f else 0f,
                    animationSpec = tween(durationMillis = 135, easing = LinearEasing),
                    label = "pill_dots_alpha"
                )
                val searchLabelAlpha = (1f - dotsAlpha).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = compactAlpha },
                    contentAlignment = Alignment.Center
                ) {
                    if (dotsAlpha > 0.01f) {
                        Row(
                            modifier = Modifier.graphicsLayer { alpha = dotsAlpha },
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(dotCountToRender) { idx ->
                                val selected = activeHomePageIndex == idx
                                Box(
                                    modifier = Modifier
                                        .size(6.5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) Color.White else Color.White.copy(alpha = 0.36f)
                                        )
                                        .clickable(enabled = showDotsInCapsule) { onDotClick(idx) }
                                )
                            }
                        }
                    }

                    if (searchLabelAlpha > 0.01f) {
                        Row(
                            modifier = Modifier.graphicsLayer { alpha = searchLabelAlpha },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Search",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (p >= 0.12f) {
                // Expanding / Expanded Search Input state inside the exact same pill container
                val expandedAlpha = ((p - 0.12f) / 0.28f).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = (12f + 4f * p).dp)
                        .graphicsLayer { alpha = expandedAlpha },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size((13f + 8f * p).dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = (6f + 4f * p).dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (state.spotlightQuery.isEmpty()) {
                            Text(
                                text = "Search",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = (12.5f + 4.5f * p).sp
                                ),
                                color = Color.White.copy(alpha = 0.52f),
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = state.spotlightQuery,
                            onValueChange = onQueryChange,
                            enabled = p > 0.5f,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 17.sp,
                                color = Color.White
                            ),
                            cursorBrush = SolidColor(Color.White),
                            keyboardOptions = KeyboardOptions(
                                imeAction = if (firstMatchingApp != null) ImeAction.Go else ImeAction.Search
                            ),
                            keyboardActions = KeyboardActions(
                                onSearch = { submitQueryAction() },
                                onGo = { submitQueryAction() },
                                onDone = { submitQueryAction() }
                            ),
                            modifier = Modifier
                                .testTag("spotlight_input")
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onPreviewKeyEvent { keyEvent ->
                                    if (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter) {
                                        if (keyEvent.type == KeyEventType.KeyUp) {
                                            submitQueryAction()
                                        }
                                        true
                                    } else {
                                        false
                                    }
                                }
                        )
                    }
                    if (p > 0.45f) {
                        val trailingAlpha = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
                        Box(modifier = Modifier.graphicsLayer { alpha = trailingAlpha }) {
                            if (state.spotlightQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Voice Search",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .size(21.dp)
                                        .clickable { onSearchWeb("") }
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
private fun SpotlightShortcutActionRow(
    badgeColor: Color,
    badgeIcon: ImageVector,
    title: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = badgeIcon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = trailingIcon,
            contentDescription = title,
            tint = Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun SpotlightSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White.copy(alpha = 0.72f),
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            QweaLiquidGlassBackground(
                shape = RoundedCornerShape(24.dp),
                highContrast = false,
                useModalBackdrop = true
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun SpotlightResultItemRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(iconBg.copy(alpha = 0.88f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.45f),
            modifier = Modifier.size(14.dp)
        )
    }
}
