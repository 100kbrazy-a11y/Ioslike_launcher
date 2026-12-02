package com.example.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.InstalledAppsRepository
import com.example.data.LauncherPreferences
import com.example.data.LauncherPreferencesRepository
import com.example.data.SystemHardwareController
import com.example.model.AppCategory
import com.example.model.DeviceFileItem
import com.example.model.DeviceTelemetry
import com.example.model.GridCellPosition
import com.example.model.HapticTouchSpeed
import com.example.model.HomeItem
import com.example.model.IconAppearanceStyle
import com.example.model.IconPackMode
import com.example.model.InstalledApp
import com.example.model.InstalledIconPack
import com.example.model.NewsStoryItem
import com.example.model.PersistedAppGroup
import com.example.model.PlacedGridItem
import com.example.model.WallpaperPreset
import com.example.model.WidgetSpanSize
import com.example.model.WidgetType
import kotlin.math.abs
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Immutable
data class LauncherUiState(
    val isLoadingApps: Boolean = true,
    val allApps: List<InstalledApp> = emptyList(),
    val installedIconPacks: List<InstalledIconPack> = emptyList(),
    val dockApps: List<InstalledApp> = emptyList(),
    val homeItems: List<HomeItem> = emptyList(),
    val appFolders: List<HomeItem.AppFolder> = emptyList(),
    val categorizedApps: Map<AppCategory, List<InstalledApp>> = emptyMap(),
    val recentApps: List<InstalledApp> = emptyList(),
    val searchableFiles: List<DeviceFileItem> = emptyList(),
    val newsStories: List<NewsStoryItem> = defaultNewsStories(),
    val preferences: LauncherPreferences = LauncherPreferences(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val currentTimeMillis: Long = System.currentTimeMillis(),
    val unlockAnimationTrigger: Int = 1,
    // Editing, Grouping & Overlays
    val isJiggleMode: Boolean = false,
    val isHomeMenuOpen: Boolean = false,
    val isCustomizePanelOpen: Boolean = false,
    val openFolder: HomeItem.AppFolder? = null,
    val isOpenFolderFromLibrary: Boolean = false,
    val isEditingFolderTitleInline: Boolean = false,
    val newFolderFallbackTitle: String = "Folder",
    val contextMenuApp: InstalledApp? = null,
    val contextMenuFolder: HomeItem.AppFolder? = null,
    val removingAppPrompt: InstalledApp? = null,
    val groupPickerForApp: InstalledApp? = null,
    val renamingFolder: HomeItem.AppFolder? = null,
    val isSpotlightOpen: Boolean = false,
    val spotlightQuery: String = "",
    val isWallpaperSheetOpen: Boolean = false,
    val isWidgetGalleryOpen: Boolean = false,
    val isSettingsSheetOpen: Boolean = false,
    val isLauncherSettingsScreenOpen: Boolean = false,
    val expandedLibraryCategory: AppCategory? = null,
    val toastMessage: String? = null
) {
    val activeWallpaperPreset: WallpaperPreset
        get() = WallpaperPreset.entries.firstOrNull { it.id == preferences.wallpaperPresetId }
            ?: WallpaperPreset.AURORA
}

private fun defaultNewsStories(): List<NewsStoryItem> = listOf(
    NewsStoryItem(
        id = "news_1",
        section = "Trending",
        source = "BuzzFeed",
        headline = "40 Things That Exist Outside The US That Prove Everyday Design Can Be Way Smarter",
        url = "https://www.buzzfeed.com",
        accentColor = Color(0xFFF59E0B)
    ),
    NewsStoryItem(
        id = "news_2",
        section = "Trending",
        source = "ESPN",
        headline = "College Football Playoff Rankings: Key Matchups & Conference Championship Outlook",
        url = "https://www.espn.com",
        accentColor = Color(0xFFEF4444)
    ),
    NewsStoryItem(
        id = "news_3",
        section = "Top Stories",
        source = "Reuters",
        headline = "Air travel updates and major hub schedules across North America this weekend",
        url = "https://www.reuters.com",
        accentColor = Color(0xFF38BDF8)
    )
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appsRepo = InstalledAppsRepository(application)
    private val prefsRepo = LauncherPreferencesRepository(application)
    private val hardware = SystemHardwareController(application)

    @Volatile
    private var loadedPackMode: IconPackMode? = null

    @Volatile
    private var loadedCustomPackPkg: String? = null

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    // --- Search engine (2.0.1 The Endeavor Update) ---
    private val _searchOutput = MutableStateFlow(com.example.search.SearchOutput("", emptyList()))
    /** ranked Spotlight results and the query they answer; kept out of [uiState] so typing doesn't recompose the whole launcher */
    val searchOutput: StateFlow<com.example.search.SearchOutput> = _searchOutput.asStateFlow()
    private val _searchAccessMissing = MutableStateFlow(false)
    /** true while contacts / files / calendar access has never been offered to the user */
    val searchAccessMissing: StateFlow<Boolean> = _searchAccessMissing.asStateFlow()
    @Volatile var searchServices: com.example.search.SearchServices? = null
        private set

    private fun startSearchEngine() {
        viewModelScope.launch(Dispatchers.Default) {
            val s = runCatching { com.example.search.SearchServices.get(getApplication<Application>()) }.getOrNull() ?: return@launch
            searchServices = s
            refreshSearchAccess()
            launch { s.repository.output.collect { _searchOutput.value = it } }
            launch {
                _uiState.map { it.allApps }.distinctUntilChanged().collect { apps ->
                    if (apps.isNotEmpty()) runCatching { s.onAppsChanged(apps) }
                }
            }
            launch { _uiState.map { it.spotlightQuery }.distinctUntilChanged().collect { s.repository.setQuery(it) } }
        }
    }

    fun refreshSearchAccess() {
        val s = searchServices
        _searchAccessMissing.value = s != null && !s.prefs.accessAsked && s.missingPermissions().isNotEmpty()
    }

    fun searchPermissionsToRequest(): Array<String> = searchServices?.missingPermissions() ?: emptyArray()

    /** the system permission dialog was answered (or Settings changed a switch) */
    fun onSearchSourcesChanged() {
        val s = searchServices ?: return
        s.prefs.accessAsked = true
        s.onSourcesChanged()
        refreshSearchAccess()
    }

    fun runQuickAction(result: com.example.search.SearchResult, kind: com.example.search.QuickKind) {
        val s = searchServices ?: return
        if (kind == com.example.search.QuickKind.OPEN) {
            openSearchResult(result)
            return
        }
        hapticIfEnabled()
        s.quick.run(result, kind) { }
    }

    /** sends a text from Spotlight without leaving the launcher */
    fun sendQuickSms(result: com.example.search.SearchResult, text: String): com.example.search.SmsOutcome {
        val s = searchServices ?: return com.example.search.SmsOutcome.FAILED
        val number = result.extra.orEmpty()
        val outcome = s.quick.sendSms(number, text)
        when (outcome) {
            com.example.search.SmsOutcome.SENT -> _uiState.update { it.copy(toastMessage = "Sent to ${result.title}") }
            com.example.search.SmsOutcome.NEEDS_PERMISSION -> Unit
            com.example.search.SmsOutcome.FAILED -> s.quick.openMessages(number, text)
        }
        return outcome
    }

    fun openMessagesWithText(result: com.example.search.SearchResult, text: String) {
        searchServices?.quick?.openMessages(result.extra.orEmpty(), text)
    }

    fun openSearchResult(result: com.example.search.SearchResult) {
        hapticIfEnabled()
        val s = searchServices ?: return
        s.frecency.record(result.id)
        when (val a = result.action) {
            is com.example.search.SearchAction.LaunchApp ->
                _uiState.value.allApps.firstOrNull { it.appKey == a.appKey }?.let { launchApp(it) }
            else -> {
                _uiState.update { it.copy(isSpotlightOpen = false, spotlightQuery = "") }
                s.actions.execute(a) { }
            }
        }
    }

    private val screenUnlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_USER_PRESENT,
                Intent.ACTION_SCREEN_ON -> {
                    triggerUnlockFlyInAnimation()
                }
            }
        }
    }

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            loadAppsAndFiles(forceRefresh = true)
        }
    }

    private fun buildInitialState(): LauncherUiState {
        val instantApps = appsRepo.getInstantMemoryApps()
        val instantFiles = appsRepo.getInstantMemoryFiles() ?: emptyList()
        return if (!instantApps.isNullOrEmpty()) {
            val base = LauncherUiState(
                isLoadingApps = false,
                allApps = instantApps,
                searchableFiles = instantFiles,
                categorizedApps = instantApps.groupBy { it.category }
                    .toSortedMap(compareBy { it.ordinal })
            )
            recomputeHomeLayout(base)
        } else {
            LauncherUiState()
        }
    }

    init {
        startSearchEngine()
        startInitialStartupAndObserve()
        observeTelemetry()
        startClockLoop()
        registerSystemReceivers()
    }

    private fun registerSystemReceivers() {
        val app = getApplication<Application>()
        runCatching {
            val unlockFilter = IntentFilter().apply {
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                app.registerReceiver(screenUnlockReceiver, unlockFilter, Context.RECEIVER_EXPORTED)
            } else {
                app.registerReceiver(screenUnlockReceiver, unlockFilter)
            }
        }

        runCatching {
            val pkgFilter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addDataScheme("package")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                app.registerReceiver(packageChangeReceiver, pkgFilter, Context.RECEIVER_EXPORTED)
            } else {
                app.registerReceiver(packageChangeReceiver, pkgFilter)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        val app = getApplication<Application>()
        runCatching { app.unregisterReceiver(screenUnlockReceiver) }
        runCatching { app.unregisterReceiver(packageChangeReceiver) }
    }

    fun triggerUnlockFlyInAnimation() {
        _uiState.update { state ->
            state.copy(
                unlockAnimationTrigger = state.unlockAnimationTrigger + 1,
                isSpotlightOpen = false,
                openFolder = null,
                isHomeMenuOpen = false
            )
        }
    }

    private fun startInitialStartupAndObserve() {
        viewModelScope.launch {
            val baselinePrefs = _uiState.value.preferences
            // Read persisted DataStore preferences once first so icon pack & layout match saved state
            val initialPrefs = runCatching { prefsRepo.preferencesFlow.first() }
                .getOrDefault(baselinePrefs)

            val packMode = initialPrefs.iconPackMode
            val customPackPkg = initialPrefs.customIconPackPackage

            val fastSnapshot = if (_uiState.value.allApps.isEmpty()) {
                appsRepo.loadFastSnapshotApps(packMode, customPackPkg)
            } else null
            val instantFiles = appsRepo.getInstantMemoryFiles()

            if (!fastSnapshot.isNullOrEmpty()) {
                loadedPackMode = packMode
                loadedCustomPackPkg = customPackPkg
                _uiState.update { state ->
                    val effectivePrefs = if (state.preferences == baselinePrefs) {
                        initialPrefs
                    } else {
                        state.preferences
                    }
                    val updated = state.copy(
                        preferences = effectivePrefs,
                        isLoadingApps = false,
                        allApps = fastSnapshot,
                        searchableFiles = instantFiles ?: state.searchableFiles,
                        categorizedApps = fastSnapshot.groupBy { it.category }
                            .toSortedMap(compareBy { it.ordinal })
                    )
                    recomputeHomeLayout(updated)
                }
            } else {
                loadedPackMode = packMode
                loadedCustomPackPkg = customPackPkg
                _uiState.update { state ->
                    if (state.preferences != baselinePrefs || state.preferences == initialPrefs) {
                        state
                    } else {
                        recomputeHomeLayout(state.copy(preferences = initialPrefs))
                    }
                }
            }

            // Start continuous preference observation only after initial snapshot/prefs sync
            observePreferences()

            // Stage 2: Load full installed apps, 3rd-party icon packs, and files concurrently
            refreshCatalogStage2(forceRefresh = false)
        }
    }

    private suspend fun refreshCatalogStage2(forceRefresh: Boolean) {
        val activePackMode = _uiState.value.preferences.iconPackMode
        val activeCustomPackPkg = _uiState.value.preferences.customIconPackPackage
        val (apps, iconPacks, files) = coroutineScope {
            val appsDeferred = async {
                appsRepo.loadInstalledApps(
                    iconPackMode = activePackMode,
                    customIconPackPackage = activeCustomPackPkg,
                    forceRefresh = forceRefresh
                )
            }
            val packsDeferred = async { appsRepo.loadInstalledIconPacks() }
            val filesDeferred = async { appsRepo.loadSearchableFiles() }
            Triple(appsDeferred.await(), packsDeferred.await(), filesDeferred.await())
        }
        loadedPackMode = activePackMode
        loadedCustomPackPkg = activeCustomPackPkg

        _uiState.update { state ->
            val updated = state.copy(
                isLoadingApps = false,
                allApps = apps,
                installedIconPacks = iconPacks,
                searchableFiles = files,
                categorizedApps = apps.groupBy { it.category }
                    .toSortedMap(compareBy { it.ordinal })
            )
            seedDefaultGroupIfNeeded(updated)
            recomputeHomeLayout(updated)
        }
    }

    private fun loadAppsAndFiles(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            refreshCatalogStage2(forceRefresh = forceRefresh)
        }
    }

    /**
     * Called on ON_RESUME: returns in 0ms if apps are already cached in memory.
     */
    fun onHomeResumed() {
        if (_uiState.value.allApps.isEmpty()) {
            loadAppsAndFiles(forceRefresh = false)
        } else {
            // Coming back from an app must not do package-manager work every time: refresh the icon pack list at most
            // every 30 seconds (installs/uninstalls are handled by the package change path).
            val now = System.currentTimeMillis()
            if (now - lastIconPackScanMs > 30_000L) {
                lastIconPackScanMs = now
                viewModelScope.launch {
                    val iconPacks = appsRepo.loadInstalledIconPacks()
                    _uiState.update { it.copy(installedIconPacks = iconPacks) }
                }
            }
        }
    }

    private var lastIconPackScanMs = 0L

    fun refreshInstalledApps() {
        onHomeResumed()
    }

    private fun seedDefaultGroupIfNeeded(state: LauncherUiState) {
        if (state.preferences.hasInitializedGroups || state.allApps.isEmpty()) return
        val googleOrUtil = state.allApps.filter {
            it.packageName.contains("google") ||
                it.category == AppCategory.PRODUCTIVITY ||
                it.category == AppCategory.UTILITIES
        }
        if (googleOrUtil.size >= 3) {
            val initialGroup = PersistedAppGroup(
                id = "group_folder",
                title = "Folder",
                appKeys = googleOrUtil.take(9).map { it.appKey }
            )
            viewModelScope.launch {
                prefsRepo.saveAppGroups(listOf(initialGroup))
            }
        } else {
            viewModelScope.launch {
                prefsRepo.saveAppGroups(emptyList())
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefsRepo.preferencesFlow
                .distinctUntilChanged()
                .collectLatest { prefs ->
                    val packChanged = loadedPackMode != prefs.iconPackMode ||
                        loadedCustomPackPkg != prefs.customIconPackPackage
                    _uiState.update { state ->
                        if (state.preferences == prefs) {
                            state
                        } else {
                            recomputeHomeLayout(state.copy(preferences = prefs))
                        }
                    }
                    if (packChanged && _uiState.value.allApps.isNotEmpty()) {
                        val reprocessed = appsRepo.reprocessIcons(
                            apps = _uiState.value.allApps,
                            iconPackMode = prefs.iconPackMode,
                            customIconPackPackage = prefs.customIconPackPackage
                        )
                        loadedPackMode = prefs.iconPackMode
                        loadedCustomPackPkg = prefs.customIconPackPackage
                        _uiState.update { state ->
                            val updated = state.copy(
                                allApps = reprocessed,
                                categorizedApps = reprocessed.groupBy { it.category }
                                    .toSortedMap(compareBy { it.ordinal })
                            )
                            recomputeHomeLayout(updated)
                        }
                    }
                }
        }
    }

    private fun observeTelemetry() {
        viewModelScope.launch {
            hardware.observeBatteryTelemetry().collectLatest { telemetry ->
                _uiState.update { it.copy(telemetry = telemetry) }
            }
        }
    }

    private fun startClockLoop() {
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val delayToNextMinute = (60_000L - (now % 60_000L)).coerceIn(1_000L, 60_000L)
                delay(delayToNextMinute + 40L)
                _uiState.update { it.copy(currentTimeMillis = System.currentTimeMillis()) }
            }
        }
    }

    private fun recomputeHomeLayout(state: LauncherUiState): LauncherUiState {
        val apps = state.allApps
        if (apps.isEmpty()) return state

        val pinnedPackages = state.preferences.dockPackages
        val dockApps = if (pinnedPackages.isNotEmpty()) {
            pinnedPackages.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
        } else {
            val placedIds = state.preferences.homeGridPositions.keys
            val homeOrderIds = state.preferences.homeItemOrderIds.toSet()
            pickDefaultDockApps(
                apps.filter {
                    val itemId = "app:${it.appKey}"
                    itemId !in placedIds && itemId !in homeOrderIds
                }
            )
        }.take(4)

        val dockSet = dockApps.map { it.packageName }.toSet()
        val hiddenSet = state.preferences.hiddenFromHomePackages
        val appsByKey = apps.associateBy { it.appKey }

        // Resolve persisted custom app groups
        val resolvedFolders = state.preferences.appGroups.mapNotNull { group ->
            val members = group.appKeys.mapNotNull { key ->
                appsByKey[key]?.takeIf { it.packageName !in dockSet && it.packageName !in hiddenSet }
            }
            if (members.isNotEmpty()) {
                HomeItem.AppFolder(
                    id = group.id,
                    title = group.title,
                    apps = members
                )
            } else {
                null
            }
        }

        val groupedKeys = resolvedFolders.flatMap { folder -> folder.apps.map { it.appKey } }.toSet()

        val defaultItems = mutableListOf<HomeItem>()
        state.preferences.enabledWidgets.forEach { widgetType ->
            val span = state.preferences.widgetSpanSizes[widgetType] ?: widgetType.defaultSpan
            defaultItems.add(
                HomeItem.WidgetCard(
                    id = "widget_${widgetType.name}",
                    type = widgetType,
                    spanSize = span
                )
            )
        }

        resolvedFolders.forEach { folder ->
            defaultItems.add(folder)
        }

        apps.filter {
            it.packageName !in dockSet &&
                it.packageName !in hiddenSet &&
                it.appKey !in groupedKeys
        }.forEach { app ->
            defaultItems.add(HomeItem.AppShortcut(app))
        }

        // Apply persisted custom grid order so dragged apps, folders, and widgets keep their exact order
        val orderMap = state.preferences.homeItemOrderIds
            .withIndex()
            .associate { (idx, id) -> id to idx }

        val orderedItems = if (orderMap.isEmpty()) {
            defaultItems
        } else {
            val (known, unknown) = defaultItems.partition { it.id in orderMap }
            known.sortedBy { orderMap[it.id] ?: Int.MAX_VALUE } + unknown
        }

        val refreshedOpenFolder = state.openFolder?.let { open ->
            resolvedFolders.firstOrNull { it.id == open.id } ?: open
        }

        return state.copy(
            dockApps = dockApps,
            homeItems = orderedItems,
            appFolders = resolvedFolders,
            openFolder = refreshedOpenFolder
        )
    }

    private fun pickDefaultDockApps(apps: List<InstalledApp>): List<InstalledApp> {
        val preferredKeywords = listOf(
            listOf("dialer", "phone", "contacts"),
            listOf("chrome", "browser", "webview", "safari"),
            listOf("messaging", "sms", "messages", "chat"),
            listOf("music", "spotify", "youtube", "camera", "settings")
        )
        val chosen = mutableListOf<InstalledApp>()
        for (keywords in preferredKeywords) {
            val match = apps.firstOrNull { app ->
                app !in chosen && keywords.any { kw ->
                    app.packageName.lowercase().contains(kw) || app.label.lowercase().contains(kw)
                }
            }
            if (match != null) chosen.add(match)
        }
        for (app in apps) {
            if (chosen.size >= 4) break
            if (app !in chosen) chosen.add(app)
        }
        return chosen
    }

    // --- Auto-Reflow Drag & Reorder on Strict 4x6 Grid ---

    /**
     * Moves [draggedId] to the slot of [targetId], shifting neighboring items in an iOS-style reflow.
     */
    fun reorderHomeItemOnGrid(draggedId: String, targetId: String) {
        if (draggedId == targetId) return
        val currentList = _uiState.value.homeItems.toMutableList()
        val fromIdx = currentList.indexOfFirst { it.id == draggedId }
        val toIdx = currentList.indexOfFirst { it.id == targetId }
        if (fromIdx == -1 || toIdx == -1 || fromIdx == toIdx) return

        val moved = currentList.removeAt(fromIdx)
        currentList.add(toIdx, moved)

        hapticIfEnabled()
        _uiState.update { it.copy(homeItems = currentList) }
        viewModelScope.launch {
            prefsRepo.setHomeItemOrderIds(currentList.map { it.id })
        }
    }

    /**
     * Moves [draggedId] to a specific target index on the current page's item list (e.g. when dropped into an empty cell).
     */
    fun moveHomeItemToIndex(draggedId: String, targetGlobalIndex: Int) {
        val currentList = _uiState.value.homeItems.toMutableList()
        val fromIdx = currentList.indexOfFirst { it.id == draggedId }
        if (fromIdx == -1) return
        val clampedTarget = targetGlobalIndex.coerceIn(0, (currentList.size - 1).coerceAtLeast(0))
        if (fromIdx == clampedTarget) return

        val moved = currentList.removeAt(fromIdx)
        currentList.add(clampedTarget, moved)

        hapticIfEnabled()
        _uiState.update { it.copy(homeItems = currentList) }
        viewModelScope.launch {
            prefsRepo.setHomeItemOrderIds(currentList.map { it.id })
        }
    }

    /**
     * Places [draggedId] at any arbitrary (targetPage, targetCol, targetRow) coordinate on the 4x6 grid,
     * preserving empty spaces around items and pushing any colliding item to the nearest free slot.
     */
    fun moveHomeItemToCoordinate(
        draggedId: String,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        currentPages: List<List<PlacedGridItem>>
    ) {
        val allHomeItems = _uiState.value.homeItems
        val draggedHomeItem = allHomeItems.firstOrNull { it.id == draggedId } ?: return
        val w = draggedHomeItem.colSpan.coerceIn(1, 4)
        val h = draggedHomeItem.rowSpan.coerceIn(1, 6)
        val clampedPage = targetPage.coerceAtLeast(0)
        val clampedCol = targetCol.coerceIn(0, 4 - w)
        val clampedRow = targetRow.coerceIn(0, 6 - h)

        val existingPos = _uiState.value.preferences.homeGridPositions[draggedId]
        if (existingPos != null &&
            existingPos.pageIndex == clampedPage &&
            existingPos.col == clampedCol &&
            existingPos.row == clampedRow
        ) {
            return
        }

        // Snapshot current coordinates of all items across all pages so nothing snaps back to top-left
        val updatedPositions = _uiState.value.preferences.homeGridPositions.toMutableMap()
        currentPages.forEachIndexed { pageIdx, pageItems ->
            pageItems.forEach { placed ->
                if (placed.item.id !in updatedPositions) {
                    updatedPositions[placed.item.id] = GridCellPosition(
                        pageIndex = pageIdx,
                        col = placed.cellCol,
                        row = placed.cellRow
                    )
                }
            }
        }

        // Assign dragged item to its new target coordinate
        updatedPositions[draggedId] = GridCellPosition(
            pageIndex = clampedPage,
            col = clampedCol,
            row = clampedRow
        )

        // Resolve any collisions on targetPage by pushing colliding items to the nearest free slot
        val itemsById = allHomeItems.associateBy { it.id }
        val pageOccupied = Array(6) { BooleanArray(4) }

        fun canFitOnPage(occ: Array<BooleanArray>, r: Int, c: Int, spanW: Int, spanH: Int): Boolean {
            if (r < 0 || c < 0 || r + spanH > 6 || c + spanW > 4) return false
            for (dr in 0 until spanH) {
                for (dc in 0 until spanW) {
                    if (occ[r + dr][c + dc]) return false
                }
            }
            return true
        }

        fun markOnPage(occ: Array<BooleanArray>, r: Int, c: Int, spanW: Int, spanH: Int) {
            for (dr in 0 until spanH) {
                for (dc in 0 until spanW) {
                    occ[r + dr][c + dc] = true
                }
            }
        }

        // Mark dragged item's new footprint first
        markOnPage(pageOccupied, clampedRow, clampedCol, w, h)

        // Identify other items currently assigned to clampedPage
        val otherItemsOnPage = updatedPositions.entries
            .filter { (id, pos) -> id != draggedId && pos.pageIndex == clampedPage && id in itemsById }
            .map { (id, pos) -> Triple(id, itemsById.getValue(id), pos) }

        val collidingItems = mutableListOf<Triple<String, HomeItem, GridCellPosition>>()

        // Keep non-colliding items in their exact spots; collect colliding items
        for (entry in otherItemsOnPage) {
            val (_, item, pos) = entry
            val iw = item.colSpan.coerceIn(1, 4)
            val ih = item.rowSpan.coerceIn(1, 6)
            if (canFitOnPage(pageOccupied, pos.row, pos.col, iw, ih)) {
                markOnPage(pageOccupied, pos.row, pos.col, iw, ih)
            } else {
                collidingItems.add(entry)
            }
        }

        // Relocate each colliding item to the nearest free slot on clampedPage (by Manhattan distance)
        for ((colId, colItem, oldPos) in collidingItems) {
            val iw = colItem.colSpan.coerceIn(1, 4)
            val ih = colItem.rowSpan.coerceIn(1, 6)
            var bestCell: Pair<Int, Int>? = null
            var bestDist = Int.MAX_VALUE

            for (r in 0..(6 - ih)) {
                for (c in 0..(4 - iw)) {
                    if (canFitOnPage(pageOccupied, r, c, iw, ih)) {
                        val dist = abs(c - oldPos.col) + abs(r - oldPos.row)
                        if (dist < bestDist) {
                            bestDist = dist
                            bestCell = c to r
                        }
                    }
                }
            }

            if (bestCell != null) {
                markOnPage(pageOccupied, bestCell.second, bestCell.first, iw, ih)
                updatedPositions[colId] = GridCellPosition(
                    pageIndex = clampedPage,
                    col = bestCell.first,
                    row = bestCell.second
                )
            } else {
                // Page is completely full -> spill to next page's first available slot
                updatedPositions[colId] = GridCellPosition(
                    pageIndex = clampedPage + 1,
                    col = 0,
                    row = 0
                )
            }
        }

        if (collidingItems.isNotEmpty()) {
            hapticIfEnabled()
        }

        _uiState.update { state ->
            state.copy(
                preferences = state.preferences.copy(homeGridPositions = updatedPositions)
            )
        }
        viewModelScope.launch {
            prefsRepo.setHomeGridPositions(updatedPositions)
        }
    }

    // --- Custom App Groups (Drag-to-Group & Menu) ---

    fun createGroupFromApps(first: InstalledApp, second: InstalledApp) {
        if (first.appKey == second.appKey) return
        hapticIfEnabled()
        val groupTitle = when {
            first.category == second.category && first.category != AppCategory.OTHER -> first.category.displayName
            second.category != AppCategory.OTHER -> second.category.displayName
            first.category != AppCategory.OTHER -> first.category.displayName
            else -> "Folder"
        }
        val groupId = "group_${System.currentTimeMillis()}"
        val secondItemId = "app:${second.appKey}"
        val firstItemId = "app:${first.appKey}"
        val currentOrder = _uiState.value.homeItems.map { item ->
            if (item.id == secondItemId) groupId else item.id
        }.filterNot { it == firstItemId }

        val updatedPositions = _uiState.value.preferences.homeGridPositions.toMutableMap()
        val targetPos = updatedPositions.remove(secondItemId)
        updatedPositions.remove(firstItemId)
        if (targetPos != null) {
            updatedPositions[groupId] = targetPos
        }

        val newFolderItem = HomeItem.AppFolder(
            id = groupId,
            title = groupTitle,
            apps = listOf(second, first)
        )
        val newGroup = PersistedAppGroup(
            id = groupId,
            title = groupTitle,
            appKeys = listOf(second.appKey, first.appKey)
        )
        val updatedGroups = _uiState.value.preferences.appGroups
            .map { group ->
                group.copy(appKeys = group.appKeys.filterNot { it == first.appKey || it == second.appKey })
            }
            .filter { it.appKeys.isNotEmpty() } + newGroup

        // Immediately open the newly created folder with its inline title field empty and focused
        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    preferences = state.preferences.copy(
                        homeItemOrderIds = currentOrder,
                        homeGridPositions = updatedPositions,
                        appGroups = updatedGroups
                    ),
                    openFolder = newFolderItem,
                    isEditingFolderTitleInline = true,
                    newFolderFallbackTitle = groupTitle,
                    contextMenuApp = null,
                    groupPickerForApp = null
                )
            )
        }

        viewModelScope.launch {
            prefsRepo.setHomeItemOrderIds(currentOrder)
            prefsRepo.setHomeGridPositions(updatedPositions)
            prefsRepo.saveAppGroups(updatedGroups)
        }
    }

    fun createGroupWithSingleApp(app: InstalledApp, title: String = "") {
        hapticIfEnabled()
        val fallbackTitle = title.ifBlank {
            if (app.category != AppCategory.OTHER) app.category.displayName else "Folder"
        }
        val groupId = "group_${System.currentTimeMillis()}"
        val appItemId = "app:${app.appKey}"
        val currentOrder = _uiState.value.homeItems.map { item ->
            if (item.id == appItemId) groupId else item.id
        }
        val updatedPositions = _uiState.value.preferences.homeGridPositions.toMutableMap()
        val targetPos = updatedPositions.remove(appItemId)
        if (targetPos != null) {
            updatedPositions[groupId] = targetPos
        }

        val newFolderItem = HomeItem.AppFolder(
            id = groupId,
            title = fallbackTitle,
            apps = listOf(app)
        )
        val newGroup = PersistedAppGroup(
            id = groupId,
            title = fallbackTitle,
            appKeys = listOf(app.appKey)
        )
        val updatedGroups = _uiState.value.preferences.appGroups
            .map { group ->
                group.copy(appKeys = group.appKeys.filterNot { it == app.appKey })
            }
            .filter { it.appKeys.isNotEmpty() } + newGroup

        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    preferences = state.preferences.copy(
                        homeItemOrderIds = currentOrder,
                        homeGridPositions = updatedPositions,
                        appGroups = updatedGroups
                    ),
                    openFolder = newFolderItem,
                    isEditingFolderTitleInline = true,
                    newFolderFallbackTitle = fallbackTitle,
                    contextMenuApp = null,
                    groupPickerForApp = null
                )
            )
        }

        viewModelScope.launch {
            prefsRepo.setHomeItemOrderIds(currentOrder)
            prefsRepo.setHomeGridPositions(updatedPositions)
            prefsRepo.saveAppGroups(updatedGroups)
        }
    }

    fun createEmptyOrSuggestedGroup() {
        hapticIfEnabled()
        val ungroupedApps = _uiState.value.homeItems
            .filterIsInstance<HomeItem.AppShortcut>()
            .map { it.app }
        if (ungroupedApps.size >= 2) {
            createGroupFromApps(ungroupedApps[0], ungroupedApps[1])
            _uiState.update { it.copy(isHomeMenuOpen = false) }
        } else if (ungroupedApps.size == 1) {
            createGroupWithSingleApp(ungroupedApps[0])
            _uiState.update { it.copy(isHomeMenuOpen = false) }
        } else {
            _uiState.update {
                it.copy(
                    isHomeMenuOpen = false,
                    toastMessage = "Drag any two icons together to create a folder"
                )
            }
        }
    }

    fun addAppToGroup(app: InstalledApp, groupId: String) {
        hapticIfEnabled()
        val updatedGroups = _uiState.value.preferences.appGroups.map { group ->
            val cleaned = group.appKeys.filterNot { it == app.appKey }
            if (group.id == groupId) {
                group.copy(appKeys = cleaned + app.appKey)
            } else {
                group.copy(appKeys = cleaned)
            }
        }.filter { it.appKeys.isNotEmpty() }

        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    preferences = state.preferences.copy(appGroups = updatedGroups),
                    contextMenuApp = null,
                    groupPickerForApp = null
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.saveAppGroups(updatedGroups)
        }
    }

    fun removeAppFromGroup(app: InstalledApp, groupId: String) {
        hapticIfEnabled()
        viewModelScope.launch {
            val current = _uiState.value.preferences.appGroups.map { group ->
                if (group.id == groupId) {
                    group.copy(appKeys = group.appKeys.filterNot { it == app.appKey })
                } else {
                    group
                }
            }.filter { it.appKeys.isNotEmpty() }
            prefsRepo.saveAppGroups(current)
        }
    }

    /**
     * Reorders an app inside an existing editable folder while dragging within folder bounds.
     */
    fun reorderAppInFolder(groupId: String, appKey: String, targetIndex: Int) {
        val currentGroups = _uiState.value.preferences.appGroups
        val group = currentGroups.firstOrNull { it.id == groupId } ?: return
        val fromIdx = group.appKeys.indexOf(appKey)
        if (fromIdx == -1 || group.appKeys.size <= 1) return
        val toIdx = targetIndex.coerceIn(0, group.appKeys.lastIndex)
        if (fromIdx == toIdx) return

        val reorderedKeys = group.appKeys.toMutableList().apply {
            val moved = removeAt(fromIdx)
            add(toIdx, moved)
        }
        val updatedGroups = currentGroups.map {
            if (it.id == groupId) it.copy(appKeys = reorderedKeys) else it
        }

        hapticIfEnabled()
        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    preferences = state.preferences.copy(appGroups = updatedGroups)
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.saveAppGroups(updatedGroups)
        }
    }

    /**
     * Detaches [app] from [groupId] when dragged out of an open folder onto a Home 4x6 grid cell.
     */
    fun detachAppFromFolderToGrid(
        groupId: String,
        app: InstalledApp,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        currentPages: List<List<PlacedGridItem>> = emptyList()
    ) {
        val appItemId = "app:${app.appKey}"
        val knownApps = if (_uiState.value.allApps.any { it.appKey == app.appKey }) {
            _uiState.value.allApps
        } else {
            _uiState.value.allApps + app
        }

        val updatedPositions = _uiState.value.preferences.homeGridPositions.toMutableMap()
        currentPages.forEachIndexed { pageIdx, pageItems ->
            pageItems.forEach { placed ->
                if (placed.item.id !in updatedPositions) {
                    updatedPositions[placed.item.id] = GridCellPosition(
                        pageIndex = pageIdx,
                        col = placed.cellCol,
                        row = placed.cellRow
                    )
                }
            }
        }

        val updatedGroups = _uiState.value.preferences.appGroups.map { group ->
            if (group.id == groupId) {
                group.copy(appKeys = group.appKeys.filterNot { it == app.appKey })
            } else {
                group
            }
        }.filter { it.appKeys.isNotEmpty() }

        val folderStillExists = updatedGroups.any { it.id == groupId }
        val baseOrder = _uiState.value.homeItems.map { it.id }.toMutableList()
        if (appItemId !in baseOrder) {
            val folderIdx = baseOrder.indexOf(groupId)
            if (folderIdx >= 0) {
                baseOrder.add(folderIdx + 1, appItemId)
            } else {
                baseOrder.add(appItemId)
            }
        }
        if (!folderStillExists) {
            baseOrder.remove(groupId)
            updatedPositions.remove(groupId)
        }

        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    allApps = knownApps,
                    openFolder = null,
                    isOpenFolderFromLibrary = false,
                    isEditingFolderTitleInline = false,
                    preferences = state.preferences.copy(
                        appGroups = updatedGroups,
                        homeItemOrderIds = baseOrder,
                        homeGridPositions = updatedPositions
                    )
                )
            )
        }

        moveHomeItemToCoordinate(
            draggedId = appItemId,
            targetPage = targetPage,
            targetCol = targetCol,
            targetRow = targetRow,
            currentPages = currentPages
        )

        viewModelScope.launch {
            prefsRepo.saveAppGroups(updatedGroups)
            prefsRepo.setHomeItemOrderIds(baseOrder)
        }
    }

    /**
     * Detaches [app] from [groupId] when dragged out of an open folder directly into the Dock.
     */
    fun detachAppFromFolderToDock(
        groupId: String,
        app: InstalledApp,
        targetDockIndex: Int,
        originGridPos: GridCellPosition?,
        currentPages: List<List<PlacedGridItem>> = emptyList()
    ) {
        val updatedGroups = _uiState.value.preferences.appGroups.map { group ->
            if (group.id == groupId) {
                group.copy(appKeys = group.appKeys.filterNot { it == app.appKey })
            } else {
                group
            }
        }.filter { it.appKeys.isNotEmpty() }

        val updatedPositions = _uiState.value.preferences.homeGridPositions.toMutableMap()
        val updatedOrderIds = _uiState.value.homeItems.map { it.id }.toMutableList()
        if (updatedGroups.none { it.id == groupId }) {
            updatedOrderIds.remove(groupId)
            updatedPositions.remove(groupId)
        }

        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    openFolder = null,
                    isOpenFolderFromLibrary = false,
                    isEditingFolderTitleInline = false,
                    preferences = state.preferences.copy(
                        appGroups = updatedGroups,
                        homeItemOrderIds = updatedOrderIds,
                        homeGridPositions = updatedPositions
                    )
                )
            )
        }

        moveOrSwapAppIntoDock(
            draggedApp = app,
            targetDockIndex = targetDockIndex,
            originGridPos = originGridPos,
            currentPages = currentPages
        )

        viewModelScope.launch {
            prefsRepo.saveAppGroups(updatedGroups)
        }
    }

    /**
     * Detaches [app] from [sourceGroupId] and merges it into a target Home app or folder.
     */
    fun detachAppFromFolderToHomeTarget(
        sourceGroupId: String,
        app: InstalledApp,
        targetItem: HomeItem
    ) {
        if (targetItem is HomeItem.AppFolder && targetItem.id == sourceGroupId) {
            _uiState.update {
                it.copy(openFolder = null, isOpenFolderFromLibrary = false, isEditingFolderTitleInline = false)
            }
            return
        }
        when (targetItem) {
            is HomeItem.AppShortcut -> {
                createGroupFromApps(app, targetItem.app)
            }
            is HomeItem.AppFolder -> {
                addAppToGroup(app, targetItem.id)
                _uiState.update {
                    it.copy(openFolder = null, isOpenFolderFromLibrary = false, isEditingFolderTitleInline = false)
                }
            }
            else -> Unit
        }
    }

    fun renameGroup(groupId: String, newTitle: String) {
        val fallback = _uiState.value.newFolderFallbackTitle.ifBlank { "Folder" }
        val trimmed = newTitle.trim().ifEmpty { fallback }
        hapticIfEnabled()
        val updatedGroups = _uiState.value.preferences.appGroups.map { group ->
            if (group.id == groupId) group.copy(title = trimmed) else group
        }
        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    preferences = state.preferences.copy(appGroups = updatedGroups),
                    renamingFolder = null,
                    isEditingFolderTitleInline = false
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.saveAppGroups(updatedGroups)
        }
    }

    fun startInlineFolderRename(folder: HomeItem.AppFolder) {
        hapticIfEnabled()
        _uiState.update {
            it.copy(
                openFolder = folder,
                isEditingFolderTitleInline = true,
                newFolderFallbackTitle = folder.title.ifBlank { "Folder" },
                contextMenuFolder = null
            )
        }
    }

    fun commitInlineFolderTitle(groupId: String, typedTitle: String, closeFolderAfter: Boolean = false) {
        val fallback = _uiState.value.newFolderFallbackTitle.ifBlank { "Folder" }
        val finalTitle = typedTitle.trim().ifEmpty { fallback }
        val updatedGroups = _uiState.value.preferences.appGroups.map { group ->
            if (group.id == groupId) group.copy(title = finalTitle) else group
        }
        _uiState.update { state ->
            val recomputed = recomputeHomeLayout(
                state.copy(
                    preferences = state.preferences.copy(appGroups = updatedGroups),
                    isEditingFolderTitleInline = false
                )
            )
            if (closeFolderAfter) recomputed.copy(openFolder = null) else recomputed
        }
        viewModelScope.launch {
            prefsRepo.saveAppGroups(updatedGroups)
        }
    }

    fun ungroupFolder(groupId: String) {
        hapticIfEnabled()
        viewModelScope.launch {
            val current = _uiState.value.preferences.appGroups.filterNot { it.id == groupId }
            prefsRepo.saveAppGroups(current)
            _uiState.update { it.copy(contextMenuFolder = null, openFolder = null) }
        }
    }

    // --- Spotlight Search: Web (Default Browser), Keep Notes & Files ---

    fun searchWebInDefaultBrowser(query: String) {
        hapticIfEnabled()
        _uiState.update { it.copy(isSpotlightOpen = false, spotlightQuery = "") }
        val ok = appsRepo.searchWebInDefaultBrowser(query)
        if (!ok) {
            _uiState.update { it.copy(toastMessage = "No browser found to handle search") }
        }
    }

    fun openNewsStory(story: NewsStoryItem) {
        hapticIfEnabled()
        appsRepo.openUrlInDefaultBrowser(story.url)
    }

    fun searchInKeepNotes(query: String) {
        hapticIfEnabled()
        _uiState.update { it.copy(isSpotlightOpen = false, spotlightQuery = "") }
        appsRepo.openOrSearchKeepNotes(query)
    }

    fun addQuickNote(text: String) {
        if (text.isBlank()) return
        hapticIfEnabled()
        viewModelScope.launch {
            val first = text.trim().lines().first()
            prefsRepo.addKeepNote(title = first.take(36), content = text.trim())
            _uiState.update { it.copy(toastMessage = "Note saved") }
        }
    }

    fun createKeepNoteAndOpen(text: String) {
        hapticIfEnabled()
        viewModelScope.launch {
            prefsRepo.addKeepNote(
                title = text.take(36),
                content = text
            )
            _uiState.update {
                it.copy(
                    isSpotlightOpen = false,
                    spotlightQuery = "",
                    toastMessage = "Saved to Keep Notes"
                )
            }
            appsRepo.openOrSearchKeepNotes(query = text, createNoteBody = text)
        }
    }

    fun openFileFromSpotlight(fileItem: DeviceFileItem?) {
        hapticIfEnabled()
        _uiState.update { it.copy(isSpotlightOpen = false, spotlightQuery = "") }
        appsRepo.openFilesApp(fileItem)
    }

    fun openDocumentScanner() {
        hapticIfEnabled()
        _uiState.update { it.copy(isSpotlightOpen = false, spotlightQuery = "") }
        appsRepo.openDocumentScannerOrCamera()
    }

    fun openCalendarApp() {
        hapticIfEnabled()
        val calApp = _uiState.value.allApps.firstOrNull {
            it.packageName.contains("calendar", ignoreCase = true) ||
                it.label.contains("calendar", ignoreCase = true)
        }
        if (calApp != null) {
            launchApp(calApp)
        } else {
            runCatching {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_APP_CALENDAR)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                getApplication<Application>().startActivity(intent)
            }.onFailure {
                val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
                runCatching {
                    val viewIntent = Intent(Intent.ACTION_VIEW, builder.build()).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    getApplication<Application>().startActivity(viewIntent)
                }
            }
        }
    }

    fun openWeatherAppOrForecast() {
        hapticIfEnabled()
        val weatherApp = _uiState.value.allApps.firstOrNull {
            it.packageName.contains("weather", ignoreCase = true) ||
                it.label.contains("weather", ignoreCase = true)
        }
        if (weatherApp != null) {
            launchApp(weatherApp)
        } else {
            appsRepo.searchWebInDefaultBrowser("local weather forecast")
        }
    }

    // --- App Launching & Home Screen Customization ---

    fun launchApp(app: InstalledApp) {
        hapticIfEnabled()
        com.example.GestureNavRegistry.noteLaunch(app.packageName)
        searchServices?.frecency?.record("app:${app.appKey}")
        if (app.isInternalLauncherApp) {
            _uiState.update { state ->
                val updatedRecents = (listOf(app) + state.recentApps.filterNot {
                    it.appKey == app.appKey
                }).take(8)
                state.copy(
                    recentApps = updatedRecents,
                    isLauncherSettingsScreenOpen = true,
                    isSpotlightOpen = false,
                    openFolder = null,
                    isOpenFolderFromLibrary = false,
                    contextMenuApp = null,
                    contextMenuFolder = null,
                    isHomeMenuOpen = false,
                    isCustomizePanelOpen = false,
                    isSettingsSheetOpen = false,
                    isJiggleMode = false,
                    toastMessage = null
                )
            }
            return
        }
        val launched = appsRepo.launchApp(app)
        _uiState.update { state ->
            val updatedRecents = (listOf(app) + state.recentApps.filterNot {
                it.appKey == app.appKey
            }).take(8)
            state.copy(
                recentApps = updatedRecents,
                isSpotlightOpen = false,
                openFolder = null,
                isOpenFolderFromLibrary = false,
                contextMenuApp = null,
                contextMenuFolder = null,
                isHomeMenuOpen = false,
                isCustomizePanelOpen = false,
                isJiggleMode = false,
                toastMessage = if (!launched) "Unable to launch ${app.label}" else null
            )
        }
    }

    fun openAppInfo(app: InstalledApp) {
        if (app.isInternalLauncherApp) {
            setLauncherSettingsScreenOpen(true)
            return
        }
        _uiState.update { it.copy(contextMenuApp = null) }
        appsRepo.openAppInfo(app.packageName)
    }

    fun openSystemMainSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
        }
    }

    fun pinOrUnpinDock(app: InstalledApp) {
        hapticIfEnabled()
        val currentDock = _uiState.value.dockApps.map { it.packageName }
            .ifEmpty { _uiState.value.preferences.dockPackages }
            .toMutableList()
        if (app.packageName in currentDock) {
            currentDock.remove(app.packageName)
        } else {
            if (currentDock.size >= 4) {
                currentDock.removeAt(currentDock.lastIndex)
            }
            currentDock.add(app.packageName)
        }
        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    preferences = state.preferences.copy(dockPackages = currentDock),
                    contextMenuApp = null
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.setDockPackages(currentDock)
        }
    }

    /**
     * Reorders an app already inside the Dock to [targetDockIndex] (0..3) without creating folders.
     */
    fun reorderDockApp(packageName: String, targetDockIndex: Int) {
        val currentDock = _uiState.value.dockApps.map { it.packageName }
            .ifEmpty { _uiState.value.preferences.dockPackages }
            .toMutableList()
        val fromIdx = currentDock.indexOf(packageName)
        if (fromIdx == -1 || currentDock.size <= 1) return
        val toIdx = targetDockIndex.coerceIn(0, currentDock.lastIndex)
        if (fromIdx == toIdx) return

        val moved = currentDock.removeAt(fromIdx)
        currentDock.add(toIdx, moved)

        hapticIfEnabled()
        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    preferences = state.preferences.copy(dockPackages = currentDock)
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.setDockPackages(currentDock)
        }
    }

    /**
     * Moves a Home screen app into the Dock at [targetDockIndex] (or reorders it if already in Dock).
     * When the Dock already has 4 apps, swaps the displaced Dock app back onto the Home grid at [originGridPos].
     * Never creates folders in the Dock.
     */
    fun moveOrSwapAppIntoDock(
        draggedApp: InstalledApp,
        targetDockIndex: Int,
        originGridPos: GridCellPosition?,
        currentPages: List<List<PlacedGridItem>> = emptyList()
    ) {
        val knownApps = if (_uiState.value.allApps.any { it.appKey == draggedApp.appKey }) {
            _uiState.value.allApps
        } else {
            _uiState.value.allApps + draggedApp
        }
        val currentDock = _uiState.value.dockApps.map { it.packageName }
            .ifEmpty { _uiState.value.preferences.dockPackages }
            .toMutableList()

        if (draggedApp.packageName in currentDock) {
            reorderDockApp(draggedApp.packageName, targetDockIndex)
            return
        }

        hapticIfEnabled()

        // Snapshot current coordinates of all Home grid items so nothing shifts unexpectedly
        val updatedPositions = _uiState.value.preferences.homeGridPositions.toMutableMap()
        currentPages.forEachIndexed { pageIdx, pageItems ->
            pageItems.forEach { placed ->
                if (placed.item.id !in updatedPositions) {
                    updatedPositions[placed.item.id] = GridCellPosition(
                        pageIndex = pageIdx,
                        col = placed.cellCol,
                        row = placed.cellRow
                    )
                }
            }
        }

        val draggedItemId = "app:${draggedApp.appKey}"
        // Prefer the latest grid coordinate occupied by draggedItemId right before entering the Dock
        val vacatedPos = updatedPositions.remove(draggedItemId) ?: originGridPos
        var updatedOrderIds = _uiState.value.homeItems.map { it.id }

        if (currentDock.size < 4) {
            val insertIdx = targetDockIndex.coerceIn(0, currentDock.size)
            currentDock.add(insertIdx, draggedApp.packageName)
            updatedOrderIds = updatedOrderIds.filterNot { it == draggedItemId }
        } else {
            val swapIdx = targetDockIndex.coerceIn(0, 3)
            val displacedPkg = currentDock[swapIdx]
            currentDock[swapIdx] = draggedApp.packageName

            val displacedApp = knownApps.firstOrNull { it.packageName == displacedPkg }
            val displacedItemId = if (displacedApp != null) {
                "app:${displacedApp.appKey}"
            } else {
                "app:$displacedPkg/"
            }
            updatedPositions[displacedItemId] = vacatedPos ?: GridCellPosition(
                pageIndex = 0,
                col = swapIdx.coerceIn(0, 3),
                row = 5
            )
            updatedOrderIds = if (draggedItemId in updatedOrderIds) {
                updatedOrderIds.map { if (it == draggedItemId) displacedItemId else it }
            } else {
                updatedOrderIds + displacedItemId
            }
        }

        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    allApps = knownApps,
                    preferences = state.preferences.copy(
                        dockPackages = currentDock,
                        homeGridPositions = updatedPositions,
                        homeItemOrderIds = updatedOrderIds
                    )
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.setDockAndGridPositions(
                dockPackages = currentDock,
                positions = updatedPositions,
                orderIds = updatedOrderIds
            )
        }
    }

    /**
     * Moves an app dragged out of the Dock onto the 4x6 Home grid at (targetPage, targetCol, targetRow).
     */
    fun moveDockAppToHomeGrid(
        dockApp: InstalledApp,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        currentPages: List<List<PlacedGridItem>> = emptyList()
    ) {
        val knownApps = if (_uiState.value.allApps.any { it.appKey == dockApp.appKey }) {
            _uiState.value.allApps
        } else {
            _uiState.value.allApps + dockApp
        }
        val currentDock = _uiState.value.dockApps.map { it.packageName }
            .ifEmpty { _uiState.value.preferences.dockPackages }
            .toMutableList()
        if (dockApp.packageName !in currentDock) return

        currentDock.remove(dockApp.packageName)
        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    allApps = knownApps,
                    preferences = state.preferences.copy(dockPackages = currentDock)
                )
            )
        }
        moveHomeItemToCoordinate(
            draggedId = "app:${dockApp.appKey}",
            targetPage = targetPage,
            targetCol = targetCol,
            targetRow = targetRow,
            currentPages = currentPages
        )
        val latestPrefs = _uiState.value.preferences
        viewModelScope.launch {
            prefsRepo.setDockAndGridPositions(
                dockPackages = currentDock,
                positions = latestPrefs.homeGridPositions,
                orderIds = latestPrefs.homeItemOrderIds
            )
        }
    }

    fun promptRemoveApp(app: InstalledApp?) {
        if (app != null) hapticIfEnabled()
        _uiState.update {
            it.copy(
                removingAppPrompt = app,
                contextMenuApp = null,
                contextMenuFolder = null
            )
        }
    }

    fun hideAppFromHome(app: InstalledApp) {
        hapticIfEnabled()
        val hidden = _uiState.value.preferences.hiddenFromHomePackages + app.packageName
        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    preferences = state.preferences.copy(hiddenFromHomePackages = hidden),
                    contextMenuApp = null,
                    removingAppPrompt = null,
                    toastMessage = "${app.label} shortcut removed • Still in App List"
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.setHiddenFromHome(hidden)
        }
    }

    fun deleteApp(app: InstalledApp) {
        if (app.isInternalLauncherApp) {
            hideAppFromHome(app)
            return
        }
        hapticIfEnabled()
        _uiState.update {
            it.copy(
                contextMenuApp = null,
                removingAppPrompt = null
            )
        }
        appsRepo.uninstallApp(app.packageName)
    }

    fun restoreAllHiddenApps() {
        viewModelScope.launch {
            prefsRepo.setHiddenFromHome(emptySet())
            _uiState.update { it.copy(toastMessage = "All hidden apps restored to Home") }
        }
    }

    fun setTodayWidgets(list: List<com.example.model.TodayWidgetEntry>) {
        viewModelScope.launch { prefsRepo.setTodayWidgets(list) }
    }

    fun toggleWidget(type: WidgetType) {
        hapticIfEnabled()
        viewModelScope.launch {
            val current = _uiState.value.preferences.enabledWidgets.toMutableList()
            if (type in current) current.remove(type) else current.add(type)
            prefsRepo.setEnabledWidgets(current)
        }
    }

    fun setWidgetSpanSize(type: WidgetType, spanSize: WidgetSpanSize) {
        hapticIfEnabled()
        viewModelScope.launch {
            val updated = _uiState.value.preferences.widgetSpanSizes.toMutableMap().apply {
                put(type, spanSize)
            }
            prefsRepo.setWidgetSpanSizes(updated)
        }
    }

    fun cycleWidgetSpanSize(type: WidgetType) {
        val currentSpan = _uiState.value.preferences.widgetSpanSizes[type] ?: type.defaultSpan
        setWidgetSpanSize(type, currentSpan.nextSize())
    }

    fun setWallpaperUseSystem() {
        hapticIfEnabled()
        viewModelScope.launch {
            prefsRepo.setSystemWallpaper()
        }
    }

    fun selectWallpaperPreset(preset: WallpaperPreset) {
        hapticIfEnabled()
        viewModelScope.launch {
            prefsRepo.setWallpaperPreset(preset)
        }
    }

    fun setIconPackMode(mode: IconPackMode) {
        hapticIfEnabled()
        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    preferences = state.preferences.copy(
                        iconPackMode = mode,
                        customIconPackPackage = null
                    )
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.setIconPackMode(mode)
            if (_uiState.value.allApps.isNotEmpty() &&
                (loadedPackMode != mode || loadedCustomPackPkg != null)
            ) {
                val reprocessed = appsRepo.reprocessIcons(
                    apps = _uiState.value.allApps,
                    iconPackMode = mode,
                    customIconPackPackage = null
                )
                loadedPackMode = mode
                loadedCustomPackPkg = null
                _uiState.update { state ->
                    recomputeHomeLayout(
                        state.copy(
                            allApps = reprocessed,
                            categorizedApps = reprocessed.groupBy { it.category }
                                .toSortedMap(compareBy { it.ordinal })
                        )
                    )
                }
            }
        }
    }

    fun setCustomIconPack(packageName: String?) {
        hapticIfEnabled()
        val cleanPkg = packageName?.takeIf { it.isNotBlank() }
        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    preferences = state.preferences.copy(
                        customIconPackPackage = cleanPkg
                    )
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.setCustomIconPackPackage(cleanPkg)
            val currentMode = _uiState.value.preferences.iconPackMode
            if (_uiState.value.allApps.isNotEmpty() && loadedCustomPackPkg != cleanPkg) {
                val reprocessed = appsRepo.reprocessIcons(
                    apps = _uiState.value.allApps,
                    iconPackMode = currentMode,
                    customIconPackPackage = cleanPkg
                )
                loadedPackMode = currentMode
                loadedCustomPackPkg = cleanPkg
                _uiState.update { state ->
                    recomputeHomeLayout(
                        state.copy(
                            allApps = reprocessed,
                            categorizedApps = reprocessed.groupBy { it.category }
                                .toSortedMap(compareBy { it.ordinal })
                        )
                    )
                }
            }
        }
    }

    fun setIconAppearanceStyle(style: IconAppearanceStyle) {
        hapticIfEnabled()
        viewModelScope.launch {
            prefsRepo.setIconAppearanceStyle(style)
        }
    }

    fun toggleLargeIcons() {
        hapticIfEnabled()
        val next = !_uiState.value.preferences.isLargeIcons
        _uiState.update { it.copy(preferences = it.preferences.copy(isLargeIcons = next)) }
        viewModelScope.launch {
            prefsRepo.setLargeIcons(next)
        }
    }

    fun toggleWallpaperDimmed() {
        hapticIfEnabled()
        val next = !_uiState.value.preferences.isWallpaperDimmed
        _uiState.update { it.copy(preferences = it.preferences.copy(isWallpaperDimmed = next)) }
        viewModelScope.launch {
            prefsRepo.setWallpaperDimmed(next)
        }
    }

    fun setTintHue(hue: Float) {
        viewModelScope.launch {
            prefsRepo.setTintHue(hue)
        }
    }

    fun setNonMainTransparencyFilter(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _uiState.update { state ->
            state.copy(preferences = state.preferences.copy(nonMainTransparencyFilter = clamped))
        }
        viewModelScope.launch {
            prefsRepo.setNonMainTransparencyFilter(clamped)
        }
    }

    fun setSurfaceBlurIntensity(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _uiState.update { state ->
            state.copy(preferences = state.preferences.copy(surfaceBlurIntensity = clamped))
        }
        viewModelScope.launch {
            prefsRepo.setSurfaceBlurIntensity(clamped)
        }
    }

    fun setShowNotificationBadges(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setShowNotificationBadges(enabled)
        }
    }

    fun saveCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            val saved = prefsRepo.saveCustomWallpaper(uri)
            if (!saved) {
                _uiState.update { it.copy(toastMessage = "Could not load selected image") }
            }
        }
    }

    fun setUse24HourClock(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setUse24HourClock(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    fun setHapticTouchSpeed(speed: HapticTouchSpeed) {
        hapticIfEnabled()
        viewModelScope.launch { prefsRepo.setHapticTouchSpeed(speed) }
    }

    fun setGlassDispersionScale(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _uiState.update { it.copy(preferences = it.preferences.copy(glassDispersionScale = clamped)) }
        viewModelScope.launch { prefsRepo.setGlassDispersionScale(clamped) }
    }

    fun setGlassRefractionScale(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _uiState.update { it.copy(preferences = it.preferences.copy(glassRefractionScale = clamped)) }
        viewModelScope.launch { prefsRepo.setGlassRefractionScale(clamped) }
    }

    fun setIconCornerScale(value: Float) {
        val clamped = value.coerceIn(0.45f, 1.55f)
        _uiState.update { it.copy(preferences = it.preferences.copy(iconCornerScale = clamped)) }
        viewModelScope.launch { prefsRepo.setIconCornerScale(clamped) }
    }

    fun setShowHomeSearchPill(show: Boolean) {
        hapticIfEnabled()
        _uiState.update { it.copy(preferences = it.preferences.copy(showHomeSearchPill = show)) }
        viewModelScope.launch { prefsRepo.setShowHomeSearchPill(show) }
    }

    fun setShowDockBackground(show: Boolean) {
        hapticIfEnabled()
        _uiState.update { it.copy(preferences = it.preferences.copy(showDockBackground = show)) }
        viewModelScope.launch { prefsRepo.setShowDockBackground(show) }
    }

    fun setAllowBackgroundLongPressEdit(enabled: Boolean) {
        hapticIfEnabled()
        _uiState.update { it.copy(preferences = it.preferences.copy(allowBackgroundLongPressEdit = enabled)) }
        viewModelScope.launch { prefsRepo.setAllowBackgroundLongPressEdit(enabled) }
    }

    fun setAutoFocusSpotlightKeyboard(enabled: Boolean) {
        hapticIfEnabled()
        _uiState.update { it.copy(preferences = it.preferences.copy(autoFocusSpotlightKeyboard = enabled)) }
        viewModelScope.launch { prefsRepo.setAutoFocusSpotlightKeyboard(enabled) }
    }

    fun resetHomeGridPositions() {
        hapticIfEnabled()
        _uiState.update { state ->
            recomputeHomeLayout(
                state.copy(
                    preferences = state.preferences.copy(
                        homeGridPositions = emptyMap(),
                        homeItemOrderIds = emptyList()
                    ),
                    toastMessage = "Home grid layout reset"
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.setHomeGridPositions(emptyMap())
            prefsRepo.setHomeItemOrderIds(emptyList())
        }
    }

    fun refreshAppsAndClearCache() {
        hapticIfEnabled()
        appsRepo.clearCaches()
        loadAppsAndFiles(forceRefresh = true)
        _uiState.update { it.copy(toastMessage = "App list and icons refreshed") }
    }

    fun openDefaultLauncherSystemSettings() {
        hapticIfEnabled()
        val app = getApplication<Application>()
        val opened = runCatching {
            app.startActivity(
                Intent(Settings.ACTION_HOME_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        }.getOrElse {
            runCatching {
                app.startActivity(
                    Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                true
            }.getOrDefault(false)
        }
        if (!opened) {
            _uiState.update { it.copy(toastMessage = "Open Android Settings > Default apps > Home app") }
        }
    }

    fun performQuickActionClickHaptic() {
        if (_uiState.value.preferences.hapticsEnabled) {
            hardware.performQuickActionClickHaptic()
        }
    }

    fun performJiggleThudHaptic() {
        if (_uiState.value.preferences.hapticsEnabled) {
            hardware.performJiggleThudHaptic()
        }
    }

    fun performDragPickupTickHaptic() {
        if (_uiState.value.preferences.hapticsEnabled) {
            hardware.performDragPickupTickHaptic()
        }
    }

    fun performDragDropTickHaptic() {
        if (_uiState.value.preferences.hapticsEnabled) {
            hardware.performDragDropTickHaptic()
        }
    }

    // --- Overlay Controls ---

    fun setJiggleMode(enabled: Boolean) {
        if (enabled) performJiggleThudHaptic()
        _uiState.update {
            it.copy(
                isJiggleMode = enabled,
                contextMenuApp = null,
                contextMenuFolder = null,
                isHomeMenuOpen = false,
                isCustomizePanelOpen = if (!enabled) false else it.isCustomizePanelOpen
            )
        }
    }

    fun setHomeMenuOpen(open: Boolean) {
        if (open) hapticIfEnabled()
        _uiState.update {
            it.copy(
                isHomeMenuOpen = open,
                isJiggleMode = if (open) true else it.isJiggleMode,
                isCustomizePanelOpen = false,
                contextMenuApp = null,
                contextMenuFolder = null
            )
        }
    }

    fun setCustomizePanelOpen(open: Boolean) {
        if (open) hapticIfEnabled()
        _uiState.update {
            it.copy(
                isCustomizePanelOpen = open,
                isHomeMenuOpen = false,
                contextMenuApp = null,
                contextMenuFolder = null
            )
        }
    }

    fun openFolder(folder: HomeItem.AppFolder?) {
        hapticIfEnabled()
        _uiState.update {
            it.copy(
                openFolder = folder,
                isOpenFolderFromLibrary = false,
                isEditingFolderTitleInline = if (folder == null) false else it.isEditingFolderTitleInline,
                contextMenuFolder = null
            )
        }
    }

    fun openLibraryFolder(title: String, apps: List<InstalledApp>) {
        if (apps.isEmpty()) return
        hapticIfEnabled()
        _uiState.update {
            it.copy(
                openFolder = HomeItem.AppFolder(
                    id = "library_${title.lowercase().replace(' ', '_')}",
                    title = title,
                    apps = apps
                ),
                isOpenFolderFromLibrary = true,
                isEditingFolderTitleInline = false,
                contextMenuApp = null,
                contextMenuFolder = null,
                expandedLibraryCategory = null
            )
        }
    }

    fun showAppContextMenu(app: InstalledApp?) {
        if (app != null) performQuickActionClickHaptic()
        _uiState.update { it.copy(contextMenuApp = app, contextMenuFolder = null) }
    }

    fun showFolderContextMenu(folder: HomeItem.AppFolder?) {
        if (folder != null) performQuickActionClickHaptic()
        _uiState.update { it.copy(contextMenuFolder = folder, contextMenuApp = null) }
    }

    fun openGroupPickerForApp(app: InstalledApp?) {
        _uiState.update { it.copy(groupPickerForApp = app, contextMenuApp = null) }
    }

    fun openRenameFolder(folder: HomeItem.AppFolder?) {
        _uiState.update { it.copy(renamingFolder = folder, contextMenuFolder = null) }
    }

    fun setSpotlightOpen(open: Boolean) {
        if (open) hapticIfEnabled()
        _uiState.update {
            it.copy(
                isSpotlightOpen = open,
                spotlightQuery = if (!open) "" else it.spotlightQuery,
                isHomeMenuOpen = false,
                isCustomizePanelOpen = false
            )
        }
    }

    fun updateSpotlightQuery(query: String) {
        _uiState.update { it.copy(spotlightQuery = query) }
    }

    fun setWallpaperSheetOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isWallpaperSheetOpen = open,
                isHomeMenuOpen = false,
                isCustomizePanelOpen = false
            )
        }
    }

    fun setWidgetGalleryOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isWidgetGalleryOpen = open,
                isHomeMenuOpen = false,
                isCustomizePanelOpen = false
            )
        }
    }

    fun setSettingsSheetOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isSettingsSheetOpen = open,
                isHomeMenuOpen = false,
                isCustomizePanelOpen = false
            )
        }
    }

    fun setLauncherSettingsScreenOpen(open: Boolean) {
        if (open) hapticIfEnabled()
        _uiState.update {
            it.copy(
                isLauncherSettingsScreenOpen = open,
                isSettingsSheetOpen = false,
                isHomeMenuOpen = false,
                isCustomizePanelOpen = false,
                isSpotlightOpen = false,
                openFolder = null,
                contextMenuApp = null,
                contextMenuFolder = null
            )
        }
    }

    fun setExpandedLibraryCategory(category: AppCategory?) {
        _uiState.update { it.copy(expandedLibraryCategory = category) }
    }

    fun clearToastMessage() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun hapticIfEnabled() {
        if (_uiState.value.preferences.hapticsEnabled) {
            hardware.performLightHaptic()
        }
    }
}
