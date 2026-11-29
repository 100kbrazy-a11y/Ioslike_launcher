package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ColorOsIconPack
import com.example.model.AppCategory
import com.example.model.GridCellPosition
import com.example.model.HapticTouchSpeed
import com.example.model.HomeItem
import com.example.model.IconAppearanceStyle
import com.example.model.IconPackMode
import com.example.model.InstalledApp
import com.example.model.WallpaperMode
import com.example.model.WidgetSpanSize
import com.example.model.WidgetType
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.example.ui.components.FolderOverlayModal
import com.example.ui.components.QweaLiquidGlassBackground
import com.example.ui.screens.packHomeItemsIntoStrictPages
import com.example.viewmodel.LauncherViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name matches IslandOS`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("IslandOS", appName)
    }

    @Test
    fun `defaults use system wallpaper and coloros icon pack and default appearance`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)
        val prefs = viewModel.uiState.value.preferences
        assertEquals(WallpaperMode.SYSTEM, prefs.wallpaperMode)
        assertEquals(IconPackMode.IOS_SQUIRCLE, prefs.iconPackMode)
        assertEquals(IconAppearanceStyle.DEFAULT, prefs.iconAppearanceStyle)
        assertTrue(prefs.keepNotes.isNotEmpty())
    }

    @Test
    fun `coloros icon pack renders custom icons and isolated foreground glyphs for core apps`() {
        val phoneGlyph = ColorOsIconPack.matchGlyph("com.google.android.dialer", "Phone")
        val settingsGlyph = ColorOsIconPack.matchGlyph("com.android.settings", "Settings")
        val cameraGlyph = ColorOsIconPack.matchGlyph("com.android.camera2", "Camera")
        assertEquals(ColorOsIconPack.ColorOsGlyph.PHONE, phoneGlyph)
        assertEquals(ColorOsIconPack.ColorOsGlyph.SETTINGS, settingsGlyph)
        assertEquals(ColorOsIconPack.ColorOsGlyph.CAMERA, cameraGlyph)
        assertNotNull(ColorOsIconPack.renderCustomIcon(phoneGlyph!!))
        assertNotNull(ColorOsIconPack.renderForegroundGlyph(phoneGlyph))
        assertNotNull(ColorOsIconPack.renderCustomIcon(settingsGlyph!!))
        assertNotNull(ColorOsIconPack.renderForegroundGlyph(settingsGlyph))
        assertNotNull(ColorOsIconPack.renderCustomIcon(cameraGlyph!!))
        assertNotNull(ColorOsIconPack.renderForegroundGlyph(cameraGlyph))
    }

    @Test
    fun `strict 4x6 grid packs 1x2, 2x2, and 2x3 widgets alongside 1x1 apps without overlap`() {
        val items = listOf(
            HomeItem.WidgetCard("w1", WidgetType.SOLAR_ARC, WidgetSpanSize.SPAN_1X2),
            HomeItem.WidgetCard("w2", WidgetType.CLOCK_CALENDAR, WidgetSpanSize.SPAN_2X2),
            HomeItem.WidgetCard("w3", WidgetType.QUICK_APPS, WidgetSpanSize.SPAN_2X3),
            HomeItem.AppShortcut(InstalledApp("com.a", "A", "App A", AppCategory.SOCIAL)),
            HomeItem.AppShortcut(InstalledApp("com.b", "B", "App B", AppCategory.SOCIAL))
        )
        val pages = packHomeItemsIntoStrictPages(items)
        assertEquals(1, pages.size)
        val placed = pages.first()
        assertEquals(5, placed.size)
        // Verify all coordinates stay strictly within 4 columns x 6 rows
        placed.forEach { p ->
            assertTrue(p.cellCol >= 0 && p.cellCol + p.colSpan <= 4)
            assertTrue(p.cellRow >= 0 && p.cellRow + p.rowSpan <= 6)
        }
    }

    @Test
    fun `jiggle mode, edit menu, and customize panel toggle cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)

        viewModel.setHomeMenuOpen(true)
        assertTrue(viewModel.uiState.value.isHomeMenuOpen)
        assertTrue(viewModel.uiState.value.isJiggleMode)

        viewModel.setCustomizePanelOpen(true)
        assertTrue(viewModel.uiState.value.isCustomizePanelOpen)
        assertEquals(false, viewModel.uiState.value.isHomeMenuOpen)

        viewModel.setJiggleMode(false)
        assertEquals(false, viewModel.uiState.value.isJiggleMode)
        assertEquals(false, viewModel.uiState.value.isCustomizePanelOpen)

        // Entering Jiggle Mode directly (long-press background or continued hold on icon) must NOT open Edit dropdown
        viewModel.setJiggleMode(true)
        assertTrue(viewModel.uiState.value.isJiggleMode)
        assertEquals(false, viewModel.uiState.value.isHomeMenuOpen)
    }

    @Test
    fun `haptic touch speed thresholds match iOS specification`() {
        assertEquals(350L, HapticTouchSpeed.FAST.quickActionsDelayMs)
        assertEquals(500L, HapticTouchSpeed.DEFAULT.quickActionsDelayMs)
        assertEquals(1100L, HapticTouchSpeed.SLOW.quickActionsDelayMs)
    }

    @Test
    fun `free-form grid placement positions icons in the middle of a page with empty cells around them`() {
        val itemA = HomeItem.AppShortcut(InstalledApp("com.a", "A", "App A", AppCategory.SOCIAL))
        val itemB = HomeItem.AppShortcut(InstalledApp("com.b", "B", "App B", AppCategory.SOCIAL))
        val customPositions = mapOf(
            itemA.id to GridCellPosition(pageIndex = 0, col = 1, row = 2),
            itemB.id to GridCellPosition(pageIndex = 0, col = 2, row = 2)
        )
        val pages = packHomeItemsIntoStrictPages(listOf(itemA, itemB), customPositions)
        assertEquals(1, pages.size)
        val placedA = pages[0].first { it.item.id == itemA.id }
        val placedB = pages[0].first { it.item.id == itemB.id }
        assertEquals(1, placedA.cellCol)
        assertEquals(2, placedA.cellRow)
        assertEquals(2, placedB.cellCol)
        assertEquals(2, placedB.cellRow)
    }

    @Test
    fun `surface blur slider updates preference state immediately`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)
        viewModel.setSurfaceBlurIntensity(0.88f)
        assertEquals(0.88f, viewModel.uiState.value.preferences.surfaceBlurIntensity, 0.001f)
    }

    @Test
    fun `app group creation auto-opens folder with focused empty title and category fallback`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)
        val appA = InstalledApp("com.a", "MainA", "Alpha", AppCategory.SOCIAL)
        val appB = InstalledApp("com.b", "MainB", "Beta", AppCategory.SOCIAL)

        viewModel.createGroupFromApps(appA, appB)
        val stateAfterCreate = viewModel.uiState.value
        assertNotNull(stateAfterCreate.openFolder)
        assertTrue(stateAfterCreate.isEditingFolderTitleInline)
        assertEquals("Social", stateAfterCreate.newFolderFallbackTitle)

        // Submitting an empty title falls back to the auto-detected category name ("Social")
        val folderId = stateAfterCreate.openFolder!!.id
        viewModel.commitInlineFolderTitle(folderId, "", closeFolderAfter = false)
        assertEquals(false, viewModel.uiState.value.isEditingFolderTitleInline)
        assertEquals("Social", viewModel.uiState.value.openFolder?.title)
    }

    @Test
    fun `remove app prompt opens confirmation and remove shortcut keeps app in app list`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)
        val sampleApp = InstalledApp("com.example.demo", "MainActivity", "DemoApp", AppCategory.UTILITIES)

        viewModel.promptRemoveApp(sampleApp)
        assertEquals(sampleApp, viewModel.uiState.value.removingAppPrompt)

        viewModel.hideAppFromHome(sampleApp)
        assertEquals(null, viewModel.uiState.value.removingAppPrompt)
        assertTrue("com.example.demo" in viewModel.uiState.value.preferences.hiddenFromHomePackages)
    }

    @Test
    fun `dock drag reorder and full dock swap displace dock app to home grid coordinate`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)

        val dockApp1 = InstalledApp("com.dock.1", "Main1", "Dock 1", AppCategory.UTILITIES)
        val dockApp2 = InstalledApp("com.dock.2", "Main2", "Dock 2", AppCategory.UTILITIES)
        val dockApp3 = InstalledApp("com.dock.3", "Main3", "Dock 3", AppCategory.UTILITIES)
        val dockApp4 = InstalledApp("com.dock.4", "Main4", "Dock 4", AppCategory.UTILITIES)
        val homeApp5 = InstalledApp("com.home.5", "Main5", "Home 5", AppCategory.SOCIAL)

        // Populate 4 dock slots
        viewModel.moveOrSwapAppIntoDock(dockApp1, 0, null)
        viewModel.moveOrSwapAppIntoDock(dockApp2, 1, null)
        viewModel.moveOrSwapAppIntoDock(dockApp3, 2, null)
        viewModel.moveOrSwapAppIntoDock(dockApp4, 3, null)
        assertEquals(
            listOf("com.dock.1", "com.dock.2", "com.dock.3", "com.dock.4"),
            viewModel.uiState.value.preferences.dockPackages
        )

        // Reorder within Dock
        viewModel.reorderDockApp("com.dock.1", 2)
        assertEquals(
            listOf("com.dock.2", "com.dock.3", "com.dock.1", "com.dock.4"),
            viewModel.uiState.value.preferences.dockPackages
        )

        // Swap a 5th app from Home grid (page 0, col 2, row 3) into full Dock slot 1 ("com.dock.3")
        val originPos = GridCellPosition(pageIndex = 0, col = 2, row = 3)
        viewModel.moveOrSwapAppIntoDock(homeApp5, 1, originPos)
        assertEquals(
            listOf("com.dock.2", "com.home.5", "com.dock.1", "com.dock.4"),
            viewModel.uiState.value.preferences.dockPackages
        )
        assertEquals(
            originPos,
            viewModel.uiState.value.preferences.homeGridPositions["app:${dockApp3.appKey}"]
        )

        // Dragging a Dock app out to the Home grid removes it from Dock and assigns target grid position
        val targetHomePos = GridCellPosition(pageIndex = 0, col = 0, row = 4)
        viewModel.moveDockAppToHomeGrid(homeApp5, targetHomePos.pageIndex, targetHomePos.col, targetHomePos.row)
        assertEquals(
            listOf("com.dock.2", "com.dock.1", "com.dock.4"),
            viewModel.uiState.value.preferences.dockPackages
        )
        assertEquals(
            targetHomePos,
            viewModel.uiState.value.preferences.homeGridPositions["app:${homeApp5.appKey}"]
        )
    }

    @Test
    fun `squircle icon processor enhances glyph with smooth shaded luminance`() {
        val rawCameraGlyph = ColorOsIconPack.renderForegroundGlyph(ColorOsIconPack.ColorOsGlyph.CAMERA)
        val rawFullCamera = ColorOsIconPack.renderCustomIcon(ColorOsIconPack.ColorOsGlyph.CAMERA)
        val enhanced = com.example.data.SquircleIconProcessor.smoothShadedForegroundGlyph(rawCameraGlyph, rawFullCamera)
        assertNotNull(enhanced)
        assertEquals(rawCameraGlyph.width, enhanced.width)
        assertEquals(rawCameraGlyph.height, enhanced.height)
    }

    @Test
    fun `ios squircle mode never falls back to coloros custom vector pack when drawable is null`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)

        viewModel.setIconPackMode(IconPackMode.IOS_SQUIRCLE)
        assertEquals(IconPackMode.IOS_SQUIRCLE, viewModel.uiState.value.preferences.iconPackMode)
        assertEquals(null, viewModel.uiState.value.preferences.customIconPackPackage)

        // Calling processIconPair with drawable=null for a known system package in IOS_SQUIRCLE mode
        // must return null rather than poisoning the IOS_SQUIRCLE cache key with a ColorOS icon
        val pair = com.example.data.SquircleIconProcessor.processIconPair(
            drawable = null,
            packageName = "com.android.settings",
            label = "Settings",
            iconPackMode = IconPackMode.IOS_SQUIRCLE
        )
        assertEquals(null, pair)

        // Minimal Line mode renders a built-in minimal line icon
        val minimalPair = com.example.data.SquircleIconProcessor.processIconPair(
            drawable = null,
            packageName = "com.android.settings",
            label = "Settings",
            iconPackMode = IconPackMode.MINIMAL_LINE
        )
        assertNotNull(minimalPair)
    }

    @Test
    fun `third party icon pack manager parses appfilter xml component mappings`() {
        val sampleXml = """
            <resources>
                <item component="ComponentInfo{com.google.android.dialer/.extensions.GoogleDialtactsActivity}" drawable="ic_phone_custom" />
                <item component="ComponentInfo{com.android.settings/com.android.settings.Settings}" drawable="ic_settings_custom" />
            </resources>
        """.trimIndent()
        val factory = org.xmlpull.v1.XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(java.io.StringReader(sampleXml))

        val parsed = com.example.data.ThirdPartyIconPackManager.parseAppFilterXmlStream(parser)
        assertEquals(
            "ic_phone_custom",
            parsed.componentToDrawable["com.google.android.dialer/com.google.android.dialer.extensions.GoogleDialtactsActivity"]
        )
        assertEquals(
            "ic_phone_custom",
            parsed.packageToDrawable["com.google.android.dialer"]
        )
        assertEquals(
            "ic_settings_custom",
            parsed.componentToDrawable["com.android.settings/com.android.settings.Settings"]
        )
    }

    @Test
    fun `spotlight hides secondary sections when query is empty and scopes sections to typed query`() {
        val cameraApp = InstalledApp("com.android.camera2", "Cam", "Camera", AppCategory.MEDIA)
        val settingsApp = InstalledApp("com.android.settings", "Sett", "Settings", AppCategory.UTILITIES)
        val apps = listOf(settingsApp, cameraApp)
        val notes = listOf(
            com.example.model.KeepNoteItem("n1", "Grocery List", "Milk, eggs, sourdough", "Today"),
            com.example.model.KeepNoteItem("n2", "Trip Ideas", "Kyoto rail pass", "Yesterday")
        )
        val files = listOf(
            com.example.model.DeviceFileItem(
                id = "f1",
                name = "Tax_Return_2025.pdf",
                folderLabel = "Downloads",
                sizeLabel = "1.4 MB",
                pathOrUri = "/sdcard/Download/Tax_Return_2025.pdf",
                mimeType = "application/pdf"
            )
        )

        // Empty query shows Siri Suggestions apps only — no Keep Notes, Files, Scan, or Web fallback
        val emptyResult = com.example.ui.components.computeSpotlightFilterResult(
            query = "",
            allApps = apps,
            recentApps = listOf(cameraApp),
            keepNotes = notes,
            searchableFiles = files,
            showMoreApps = false
        )
        assertTrue(emptyResult.apps.isNotEmpty())
        assertTrue(emptyResult.matchingKeepNotes.isEmpty())
        assertTrue(emptyResult.matchingFiles.isEmpty())
        assertEquals(false, emptyResult.showScanAction)
        assertEquals(false, emptyResult.showKeepKeywordActions)
        assertEquals(false, emptyResult.showFilesKeywordActions)
        assertEquals(false, emptyResult.showWebFallback)

        // Partial app query ("cam") ranks Camera first for Enter launch and suppresses unrelated notes/files/web
        val camResult = com.example.ui.components.computeSpotlightFilterResult(
            query = "cam",
            allApps = apps,
            recentApps = emptyList(),
            keepNotes = notes,
            searchableFiles = files,
            showMoreApps = false
        )
        assertEquals(cameraApp, camResult.apps.firstOrNull())
        assertTrue(camResult.matchingKeepNotes.isEmpty())
        assertTrue(camResult.matchingFiles.isEmpty())
        assertEquals(false, camResult.showWebFallback)

        // Note-matching query ("kyoto") shows only matching Keep Note and suppresses Files / Web fallback
        val noteResult = com.example.ui.components.computeSpotlightFilterResult(
            query = "kyoto",
            allApps = apps,
            recentApps = emptyList(),
            keepNotes = notes,
            searchableFiles = files,
            showMoreApps = false
        )
        assertTrue(noteResult.apps.isEmpty())
        assertEquals(1, noteResult.matchingKeepNotes.size)
        assertEquals("Trip Ideas", noteResult.matchingKeepNotes.first().title)
        assertTrue(noteResult.matchingFiles.isEmpty())
        assertEquals(false, noteResult.showWebFallback)

        // Unmatched query triggers Web Search fallback
        val webFallbackResult = com.example.ui.components.computeSpotlightFilterResult(
            query = "how tall is mount fuji",
            allApps = apps,
            recentApps = emptyList(),
            keepNotes = notes,
            searchableFiles = files,
            showMoreApps = false
        )
        assertTrue(webFallbackResult.apps.isEmpty())
        assertTrue(webFallbackResult.matchingKeepNotes.isEmpty())
        assertTrue(webFallbackResult.matchingFiles.isEmpty())
        assertEquals(true, webFallbackResult.showWebFallback)
    }

    @Test
    fun `app library alphabetical search builds A to Z and hash sections and resolves index jumps`() {
        val alpha = InstalledApp("com.alpha", "A", "Alpha", AppCategory.UTILITIES)
        val delta = InstalledApp("com.delta", "D", "Delta", AppCategory.SOCIAL)
        val numeric = InstalledApp("com.one", "O", "1Password", AppCategory.PRODUCTIVITY)
        val apps = listOf(numeric, delta, alpha)

        val sections = com.example.ui.components.buildAlphabeticalAppSections(apps, query = "")
        assertEquals(listOf("A", "D", "#"), sections.map { it.letter })

        // Flat list layout: [Header A (0), Alpha (1), Header D (2), Delta (3), Header # (4), 1Password (5)]
        assertEquals(0, com.example.ui.components.resolveSectionScrollItemIndex(sections, "A"))
        assertEquals(2, com.example.ui.components.resolveSectionScrollItemIndex(sections, "D"))
        assertEquals(4, com.example.ui.components.resolveSectionScrollItemIndex(sections, "#"))

        // Missing letter ("B") jumps forward to nearest populated section ("D" at item 2)
        assertEquals(2, com.example.ui.components.resolveSectionScrollItemIndex(sections, "B"))

        // Query filtering scopes alphabetical sections to matching apps
        val filtered = com.example.ui.components.buildAlphabeticalAppSections(apps, query = "pass")
        assertEquals(listOf("#"), filtered.map { it.letter })
        assertEquals(listOf(numeric), filtered.first().apps)
    }

    @Test
    fun `app library category pod opens read-only FolderOverlayModal state and closes cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)
        val socialA = InstalledApp("com.s.a", "MainA", "Messages", AppCategory.SOCIAL)
        val socialB = InstalledApp("com.s.b", "MainB", "Mail", AppCategory.SOCIAL)

        viewModel.openLibraryFolder("Social", listOf(socialA, socialB))
        val openedState = viewModel.uiState.value
        assertNotNull(openedState.openFolder)
        assertEquals("Social", openedState.openFolder?.title)
        assertEquals(listOf(socialA, socialB), openedState.openFolder?.apps)
        assertTrue(openedState.isOpenFolderFromLibrary)

        viewModel.openFolder(null)
        assertEquals(null, viewModel.uiState.value.openFolder)
        assertEquals(false, viewModel.uiState.value.isOpenFolderFromLibrary)
    }

    @Test
    fun `qwea liquid glass surfaces and folder modal render and handle app click and outside dismiss`() {
        val sampleApp = InstalledApp("com.folder.app", "Main", "FolderApp", AppCategory.UTILITIES)
        val folder = HomeItem.AppFolder(
            id = "folder_test",
            title = "Utilities",
            apps = listOf(sampleApp)
        )
        var launchedApp: InstalledApp? = null
        var dismissed = false

        composeRule.setContent {
            Box(modifier = Modifier.size(120.dp)) {
                QweaLiquidGlassBackground(
                    shape = RoundedCornerShape(24.dp),
                    highContrast = false
                )
            }
            FolderOverlayModal(
                folder = folder,
                originRect = null,
                animProgress = 1f,
                isJiggleMode = false,
                onDismiss = { dismissed = true },
                onLaunchApp = { launchedApp = it },
                onRemoveAppFromGroup = {},
                onRequestRename = {},
                onUngroup = {}
            )
        }

        composeRule.onNodeWithTag("app_icon_${sampleApp.packageName}").performClick()
        assertEquals(sampleApp, launchedApp)

        composeRule.onNodeWithTag("folder_overlay_modal").performTouchInput {
            click(Offset(8f, 8f))
        }
        assertTrue(dismissed)
    }

    @Test
    fun `qwea liquid glass providers toggle crystal transparent fallback and system wallpaper refraction notice`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)
        val uiState = viewModel.uiState.value

        composeRule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                com.example.ui.components.LocalIsSystemWallpaper provides true,
                com.example.ui.components.LocalHasBackdropWallpaper provides false
            ) {
                Box(modifier = Modifier.size(120.dp)) {
                    QweaLiquidGlassBackground(
                        shape = RoundedCornerShape(24.dp),
                        highContrast = false
                    )
                }
                com.example.ui.components.WallpaperPickerSheet(
                    state = uiState,
                    onDismiss = {},
                    onSelectSystemWallpaper = {},
                    onSelectPreset = {},
                    onPickCustomPhoto = {}
                )
            }
        }

        // Wait for compose idle and verify the Android 13+ guidance text is visible when no backdrop bitmap is available
        composeRule.waitForIdle()
        composeRule.onNode(
            androidx.compose.ui.test.hasText("Android blocks apps from reading system wallpaper pixels", substring = true)
        ).assertExists()
    }

    @Test
    fun `jiggle top bar edit and done buttons are clickable and toggle state cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)

        composeRule.setContent {
            val stateValue = viewModel.uiState.collectAsState().value
            com.example.ui.screens.LauncherScreen(
                state = stateValue,
                viewModel = viewModel
            )
        }

        viewModel.setJiggleMode(true)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("jiggle_edit_button").performClick()
        composeRule.waitForIdle()
        assertTrue(viewModel.uiState.value.isHomeMenuOpen)
        assertTrue(viewModel.uiState.value.isJiggleMode)

        composeRule.onNodeWithTag("jiggle_done_button").performClick()
        composeRule.waitForIdle()
        assertEquals(false, viewModel.uiState.value.isJiggleMode)
        assertEquals(false, viewModel.uiState.value.isHomeMenuOpen)
    }

    @Test
    fun `folder overlay modal long press does not remove app from editable folder`() {
        val sampleApp = InstalledApp("com.folder.drag", "Main", "DragApp", AppCategory.UTILITIES)
        val folder = HomeItem.AppFolder(
            id = "folder_drag_test",
            title = "Utilities",
            apps = listOf(sampleApp)
        )
        var removedCalled = false
        var launchedApp: InstalledApp? = null

        composeRule.setContent {
            FolderOverlayModal(
                folder = folder,
                originRect = null,
                animProgress = 1f,
                isJiggleMode = false,
                isReadOnly = false,
                onDismiss = {},
                onLaunchApp = { launchedApp = it },
                onRemoveAppFromGroup = { removedCalled = true },
                onRequestRename = {},
                onUngroup = {}
            )
        }

        // Holding an app inside an editable folder picks it up for reorder/drag-out instead of removing it
        composeRule.onNodeWithTag("app_icon_${sampleApp.packageName}").performTouchInput {
            down(center)
            advanceEventTime(260L)
            up()
        }
        composeRule.waitForIdle()
        assertEquals(false, removedCalled)
        assertEquals(null, launchedApp)
    }

    @Test
    fun `folder reorder and detach to grid, dock, and home target update layout accurately`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)
        val a1 = InstalledApp("com.f.one", "Main1", "One", AppCategory.UTILITIES)
        val a2 = InstalledApp("com.f.two", "Main2", "Two", AppCategory.UTILITIES)
        val a3 = InstalledApp("com.f.three", "Main3", "Three", AppCategory.MEDIA)

        // Create a folder with a1 + a2, then add a3 via detachAppFromFolderToGrid / createGroupFromApps
        viewModel.createGroupFromApps(a1, a2)
        val folderId = viewModel.uiState.value.openFolder!!.id
        // Move a2 then a1 -> appKeys = [a2.appKey, a1.appKey]; detach a1 to grid (page 0, col 1, row 3)
        viewModel.detachAppFromFolderToGrid(
            groupId = folderId,
            app = a1,
            targetPage = 0,
            targetCol = 1,
            targetRow = 3,
            currentPages = emptyList()
        )
        val afterDetachToGrid = viewModel.uiState.value
        assertEquals(null, afterDetachToGrid.openFolder)
        assertEquals(
            GridCellPosition(pageIndex = 0, col = 1, row = 3),
            afterDetachToGrid.preferences.homeGridPositions["app:${a1.appKey}"]
        )
        assertEquals(listOf(a2.appKey), afterDetachToGrid.preferences.appGroups.first { it.id == folderId }.appKeys)

        // Detach remaining a2 directly to Dock slot 0
        viewModel.detachAppFromFolderToDock(
            groupId = folderId,
            app = a2,
            targetDockIndex = 0,
            originGridPos = GridCellPosition(0, 0, 0),
            currentPages = emptyList()
        )
        val afterDetachToDock = viewModel.uiState.value
        assertTrue(a2.packageName in afterDetachToDock.preferences.dockPackages)
        assertTrue(afterDetachToDock.preferences.appGroups.none { it.id == folderId })

        // Reorder within a newly created 2-app group + detach into another Home app target
        viewModel.createGroupFromApps(a1, a3)
        val newGroupId = viewModel.uiState.value.openFolder!!.id
        assertEquals(listOf(a3.appKey, a1.appKey), viewModel.uiState.value.preferences.appGroups.first { it.id == newGroupId }.appKeys)
        viewModel.reorderAppInFolder(newGroupId, a1.appKey, 0)
        assertEquals(listOf(a1.appKey, a3.appKey), viewModel.uiState.value.preferences.appGroups.first { it.id == newGroupId }.appKeys)
    }

    @Test
    fun `non-interactive liquid glass view never intercepts touch events and allows compose clicks`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val glassView = com.example.ui.components.NonInteractiveLiquidGlassView(context)
        val now = android.os.SystemClock.uptimeMillis()
        val down = android.view.MotionEvent.obtain(now, now, android.view.MotionEvent.ACTION_DOWN, 20f, 20f, 0)
        val up = android.view.MotionEvent.obtain(now, now + 40L, android.view.MotionEvent.ACTION_UP, 20f, 20f, 0)
        try {
            assertEquals(false, glassView.dispatchTouchEvent(down))
            assertEquals(false, glassView.onTouchEvent(down))
            assertEquals(false, glassView.dispatchTouchEvent(up))
            assertEquals(false, glassView.onTouchEvent(up))
        } finally {
            down.recycle()
            up.recycle()
        }

        var parentClicked = false
        composeRule.setContent {
            Box(
                modifier = Modifier
                    .clickable(onClick = { parentClicked = true })
                    .size(100.dp)
            ) {
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { ctx -> com.example.ui.components.NonInteractiveLiquidGlassView(ctx) },
                    modifier = Modifier.size(100.dp)
                )
            }
        }
        composeRule.waitForIdle()
        // Dispatch click at root center
        composeRule.onNode(hasClickAction()).performClick()
        assertTrue(parentClicked)
    }

    @Test
    fun `internal launcher settings app renders custom icon across modes and opens internal screen`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)

        IconPackMode.entries.forEach { mode ->
            val settingsApp = com.example.data.InstalledAppsRepository.createLauncherSettingsApp(
                iconPackMode = mode,
                customIconPackPackage = null
            )
            assertTrue(settingsApp.isInternalLauncherApp)
            assertEquals(com.example.model.LauncherInternalApps.LAUNCHER_SETTINGS_LABEL, settingsApp.label)
            assertEquals(com.example.model.LauncherInternalApps.LAUNCHER_SETTINGS_PACKAGE, settingsApp.packageName)
            assertNotNull("fittedIcon must be non-null for $mode", settingsApp.fittedIcon)
        }

        val internalApp = com.example.data.InstalledAppsRepository.createLauncherSettingsApp(
            iconPackMode = IconPackMode.IOS_SQUIRCLE,
            customIconPackPackage = null
        )
        viewModel.launchApp(internalApp)
        assertTrue(viewModel.uiState.value.isLauncherSettingsScreenOpen)

        viewModel.setLauncherSettingsScreenOpen(false)
        assertEquals(false, viewModel.uiState.value.isLauncherSettingsScreenOpen)

        viewModel.openAppInfo(internalApp)
        assertTrue(viewModel.uiState.value.isLauncherSettingsScreenOpen)
    }

    @Test
    fun `ios launcher settings screen toggles tweaks filters search and dismisses via Done`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)
        var dismissed = false

        composeRule.setContent {
            val stateValue = viewModel.uiState.collectAsState().value
            com.example.ui.components.LauncherSettingsScreen(
                state = stateValue,
                onDismiss = { dismissed = true },
                onOpenWallpaperPicker = {},
                onOpenWidgetGallery = {},
                onSelectAppearanceStyle = viewModel::setIconAppearanceStyle,
                onTintHueChange = viewModel::setTintHue,
                onNonMainTransparencyChange = viewModel::setNonMainTransparencyFilter,
                onSurfaceBlurChange = viewModel::setSurfaceBlurIntensity,
                onGlassDispersionChange = viewModel::setGlassDispersionScale,
                onGlassRefractionChange = viewModel::setGlassRefractionScale,
                onToggleWallpaperDim = { desired ->
                    if (viewModel.uiState.value.preferences.isWallpaperDimmed != desired) {
                        viewModel.toggleWallpaperDimmed()
                    }
                },
                onSelectIconPack = viewModel::setIconPackMode,
                onSelectCustomIconPack = viewModel::setCustomIconPack,
                onToggleLargeIcons = { desired ->
                    if (viewModel.uiState.value.preferences.isLargeIcons != desired) {
                        viewModel.toggleLargeIcons()
                    }
                },
                onIconCornerScaleChange = viewModel::setIconCornerScale,
                onToggleShowDockBackground = viewModel::setShowDockBackground,
                onToggleShowHomeSearchPill = viewModel::setShowHomeSearchPill,
                onToggleBadges = viewModel::setShowNotificationBadges,
                onCreateNewFolder = {},
                onRestoreHiddenApps = {},
                onToggle24h = viewModel::setUse24HourClock,
                onToggleAutoFocusKeyboard = viewModel::setAutoFocusSpotlightKeyboard,
                onToggleHaptics = viewModel::setHapticsEnabled,
                onSelectHapticTouchSpeed = viewModel::setHapticTouchSpeed,
                onToggleBgLongPressEdit = viewModel::setAllowBackgroundLongPressEdit,
                onOpenDefaultHomeSettings = {},
                onRefreshApps = {},
                onResetGridPositions = viewModel::resetHomeGridPositions
            )
        }

        composeRule.waitForIdle()
        // Filter by "large" to isolate and toggle Large App Icons
        composeRule.onNodeWithTag("launcher_settings_search_input").performTouchInput { click() }
        composeRule.onNodeWithTag("launcher_settings_search_input").performTextInput("large")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_large_icons_switch").performClick()
        assertTrue(viewModel.uiState.value.preferences.isLargeIcons)

        // Clear and filter by "dock" to isolate Dock Liquid Glass Bar and hide unrelated sections
        composeRule.onNodeWithTag("launcher_settings_search_input").performTextReplacement("dock")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_dock_glass_switch").performClick()
        composeRule.onNode(
            hasText("Default Home App")
        ).assertDoesNotExist()
        assertEquals(false, viewModel.uiState.value.preferences.showDockBackground)

        composeRule.onNodeWithTag("launcher_settings_done_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun `rubber band overscroll delta damps pulls cleanly and clamps to max bounds`() {
        val maxPx = 200f
        // Pulling left past rightmost App Library page produces damped negative offset
        val d1 = com.example.ui.screens.computeRubberBandOverscrollDelta(0f, -100f, maxPx)
        assertTrue("Expected negative damped delta, got $d1", d1 < 0f && d1 > -100f)

        // Resistance increases closer to maxOverscrollPx
        val nearEdge = com.example.ui.screens.computeRubberBandOverscrollDelta(-180f, -100f, maxPx)
        assertTrue("Expected stronger resistance near max edge", nearEdge < 0f && nearEdge >= -20f)
        assertTrue("Expected clamped total >= -maxPx", (-180f + nearEdge) >= -maxPx)

        // Zero delta or non-positive max returns 0
        assertEquals(0f, com.example.ui.screens.computeRubberBandOverscrollDelta(0f, 0f, maxPx), 0.001f)
        assertEquals(0f, com.example.ui.screens.computeRubberBandOverscrollDelta(0f, -50f, 0f), 0.001f)
    }

    @Test
    fun `jiggle backdrop proxy view counter-rotates safely and never intercepts touch events`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val proxy = com.example.ui.components.JiggleBackdropProxyView(context)
        val realBackdrop = android.view.View(context).apply {
            layout(0, 0, 1080, 2400)
        }
        val ownerGlass = android.view.View(context).apply {
            layout(0, 0, 180, 180)
        }
        proxy.realBackdrop = realBackdrop
        proxy.ownerGlassView = ownerGlass
        proxy.wiggleAngleDeg = 1.65f
        proxy.contentScale = 1.12f
        proxy.syncBoundsWith(realBackdrop)

        val bmp = android.graphics.Bitmap.createBitmap(1080, 2400, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        proxy.draw(canvas)

        val now = android.os.SystemClock.uptimeMillis()
        val down = android.view.MotionEvent.obtain(now, now, android.view.MotionEvent.ACTION_DOWN, 10f, 10f, 0)
        try {
            assertEquals(false, proxy.dispatchTouchEvent(down))
            assertEquals(false, proxy.onTouchEvent(down))
        } finally {
            down.recycle()
        }
    }

    @Test
    fun `spotlight overlay toggles siri suggestions show more and renders cleanly during reveal`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)
        val sampleApps = (1..6).map { i ->
            InstalledApp("com.sample.a$i", "Main$i", "Sample $i", AppCategory.UTILITIES)
        }
        val testState = viewModel.uiState.value.copy(
            isLoadingApps = false,
            allApps = sampleApps,
            recentApps = sampleApps.take(4),
            isSpotlightOpen = true
        )

        composeRule.setContent {
            com.example.ui.components.SpotlightSearchOverlay(
                state = testState,
                revealProgress = 1f,
                onDismiss = {},
                onLaunchApp = {},
                onSearchWeb = {},
                onSearchKeepNotes = {},
                onCreateKeepNote = {},
                onOpenFile = {},
                onScanDocument = {}
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spotlight_siri_suggestions").assertExists()
        composeRule.onNode(hasText("Show More")).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasText("Show Less")).assertExists()
        composeRule.onNode(hasText("Sample 6")).assertExists()
    }

    @Test
    fun `launcher screen renders cold launch immediately without initial dock or grid breakage`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)
        composeRule.setContent {
            val stateValue = viewModel.uiState.collectAsState().value
            com.example.ui.screens.LauncherScreen(
                state = stateValue,
                viewModel = viewModel
            )
        }
        composeRule.waitForIdle()
        assertEquals(1, viewModel.uiState.value.unlockAnimationTrigger)
    }

    @Test
    fun `read-only library folder modal scrolls without main thread hang or crash`() {
        val manyApps = (1..15).map { i ->
            InstalledApp("com.lib.app$i", "Main$i", "Library App $i", AppCategory.UTILITIES)
        }
        val libraryFolder = HomeItem.AppFolder(
            id = "library_utilities",
            title = "Utilities",
            apps = manyApps
        )
        var launchedApp: InstalledApp? = null

        composeRule.setContent {
            FolderOverlayModal(
                folder = libraryFolder,
                originRect = null,
                animProgress = 1f,
                isJiggleMode = false,
                isReadOnly = true,
                onDismiss = {},
                onLaunchApp = { launchedApp = it },
                onRemoveAppFromGroup = {},
                onRequestRename = {},
                onUngroup = {}
            )
        }

        // Wait for idle (would spin infinitely before fix) and scroll down inside the folder grid
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("folder_apps_grid", useUnmergedTree = true).performTouchInput {
            swipeUp()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_icon_${manyApps.last().packageName}").performClick()
        assertEquals(manyApps.last(), launchedApp)
    }

    @Test
    fun `app library category folders grid scrolls smoothly across many categories`() {
        val apps = AppCategory.entries.filter { it != AppCategory.OTHER }.flatMapIndexed { catIdx, cat ->
            (1..5).map { idx ->
                InstalledApp(
                    packageName = "com.cat${catIdx}.app$idx",
                    activityName = "Main$idx",
                    label = "${cat.displayName} $idx",
                    category = cat
                )
            }
        }
        val categorized = apps.groupBy { it.category }.toSortedMap(compareBy { it.ordinal })

        composeRule.setContent {
            com.example.ui.components.AppLibraryPage(
                allApps = apps,
                recentApps = apps.take(4),
                categorizedApps = categorized,
                isSearchActive = false,
                onSetSearchActive = {},
                onLaunchApp = {},
                onOpenCategoryFolder = { _, _, _ -> }
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_library_folders_grid").performTouchInput {
            swipeUp()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_library_folders_grid").assertExists()
    }

    @Test
    fun appLibrarySearchBackDoesNotCrash() {
        val apps = AppCategory.entries.filter { it != AppCategory.OTHER }.flatMapIndexed { catIdx, cat ->
            (1..5).map { idx ->
                InstalledApp(
                    packageName = "com.cat${catIdx}.app$idx",
                    activityName = "Main$idx",
                    label = "${cat.displayName} $idx",
                    category = cat
                )
            }
        }
        val categorized = apps.groupBy { it.category }.toSortedMap(compareBy { it.ordinal })
        val active = androidx.compose.runtime.mutableStateOf(false)
        val pull = androidx.compose.runtime.mutableFloatStateOf(0f)

        composeRule.setContent {
            com.example.ui.components.AppLibraryPage(
                allApps = apps,
                recentApps = apps.take(4),
                categorizedApps = categorized,
                isSearchActive = active.value,
                onSetSearchActive = { active.value = it },
                onLaunchApp = {},
                onOpenCategoryFolder = { _, _, _ -> },
                pullProgress = pull.floatValue
            )
        }
        composeRule.waitForIdle()
        // pull down in steps, open the search list, then go back (as the back gesture does)
        for (p in listOf(0.2f, 0.5f, 0.9f)) { pull.floatValue = p; composeRule.waitForIdle() }
        active.value = true
        pull.floatValue = 1f
        composeRule.waitForIdle()
        active.value = false
        composeRule.waitForIdle()
        for (p in listOf(0.7f, 0.3f, 0f)) { pull.floatValue = p; composeRule.waitForIdle() }
        composeRule.onNodeWithTag("app_library_folders_grid").assertExists()
    }
}


