package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HapticTouchSpeed
import com.example.model.IconAppearanceStyle
import com.example.model.IconPackMode
import com.example.model.LauncherInternalApps
import com.example.model.WallpaperMode
import com.example.viewmodel.LauncherUiState

private val IosGroupedBg = Color(0xFF000000)
private val IosCardSurface = Color(0xFF1C1C1E)
private val IosSeparator = Color(0xFF38383A)
private val IosSecondaryText = Color(0xFF8E8E93)
private val IosGreen = Color(0xFF34C759)
private val IosBlue = Color(0xFF0A84FF)
private val IosIndigo = Color(0xFF5E5CE6)
private val IosTeal = Color(0xFF30B0C7)
private val IosOrange = Color(0xFFFF9F0A)
private val IosPurple = Color(0xFFBF5AF2)
private val IosRed = Color(0xFFFF453A)
private val IosGray = Color(0xFF636366)

@Composable
fun LauncherSettingsScreen(
    state: LauncherUiState,
    onDismiss: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onOpenWidgetGallery: () -> Unit,
    onSelectAppearanceStyle: (IconAppearanceStyle) -> Unit,
    onTintHueChange: (Float) -> Unit,
    onNonMainTransparencyChange: (Float) -> Unit,
    onSurfaceBlurChange: (Float) -> Unit,
    onGlassDispersionChange: (Float) -> Unit,
    onGlassRefractionChange: (Float) -> Unit,
    onToggleWallpaperDim: (Boolean) -> Unit,
    onSelectIconPack: (IconPackMode) -> Unit,
    onSelectCustomIconPack: (String?) -> Unit,
    onToggleLargeIcons: (Boolean) -> Unit,
    onIconCornerScaleChange: (Float) -> Unit,
    onToggleShowDockBackground: (Boolean) -> Unit,
    onToggleShowHomeSearchPill: (Boolean) -> Unit,
    onToggleBadges: (Boolean) -> Unit,
    onCreateNewFolder: () -> Unit,
    onRestoreHiddenApps: () -> Unit,
    onToggle24h: (Boolean) -> Unit,
    onToggleAutoFocusKeyboard: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectHapticTouchSpeed: (HapticTouchSpeed) -> Unit,
    onToggleBgLongPressEdit: (Boolean) -> Unit,
    onOpenDefaultHomeSettings: () -> Unit,
    onRefreshApps: () -> Unit,
    onResetGridPositions: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val palette = LocalWallpaperDynamicPalette.current
    val prefs = state.preferences
    val listState = rememberLazyListState()
    var searchQuery by remember { mutableStateOf("") }

    val showStickyTitle by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 72
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val safeTop = maxOf(statusTop, cutoutTop, 28.dp)

    val q = searchQuery.trim().lowercase()
    fun matches(vararg keywords: String): Boolean =
        q.isEmpty() || keywords.any { it.contains(q, ignoreCase = true) }

    val cardColor = remember(palette.ambientSurfaceTint) {
        lerp(IosCardSurface, palette.ambientSurfaceTint, 0.16f)
    }

    Box(
        modifier = Modifier
            .testTag("launcher_settings_screen")
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        lerp(IosGroupedBg, palette.ambientSurfaceTint, 0.24f),
                        IosGroupedBg,
                        IosGroupedBg
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                top = safeTop + 56.dp,
                bottom = 44.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Large iOS Navigation Title + Search Pill
            item(key = "header_title_search") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.09f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search settings",
                            tint = IosSecondaryText,
                            modifier = Modifier.size(19.dp)
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search tweaks & options",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                                    color = IosSecondaryText
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 15.sp,
                                    color = Color.White
                                ),
                                cursorBrush = SolidColor(IosBlue),
                                modifier = Modifier
                                    .testTag("launcher_settings_search_input")
                                    .fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = IosSecondaryText,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }
                }
            }

            // Section 1: Appearance & Liquid Glass
            if (matches("wallpaper", "glass", "liquid", "blur", "dispersion", "refraction", "tint", "icon style", "icon pack", "dim")) {
                item(key = "section_liquid_glass") {
                    IosSettingsSection(header = "APPEARANCE", cardColor = cardColor) {
                        if (matches("wallpaper access", "blur", "files", "system wallpaper")) {
                            val ctxAccess = androidx.compose.ui.platform.LocalContext.current
                            IosDisclosureRow(
                                icon = Icons.Rounded.Wallpaper,
                                iconTint = IosTeal,
                                title = "Wallpaper access for blur",
                                valueText = when {
                                    isLiveWallpaperActive(ctxAccess) -> "Live"
                                    canReadSystemWallpaper(ctxAccess) -> "On"
                                    else -> "Off"
                                },
                                onClick = { openWallpaperAccessSettings(ctxAccess) }
                            )
                            IosSectionDivider()
                        }

                        if (prefs.wallpaperMode == com.example.model.WallpaperMode.SYSTEM &&
                            matches("align", "move", "blur", "wallpaper", "offset")
                        ) {
                            val ctxAlign = androidx.compose.ui.platform.LocalContext.current
                            IosDisclosureRow(
                                icon = Icons.Rounded.Wallpaper,
                                iconTint = IosIndigo,
                                title = "Align blur to wallpaper",
                                valueText = if (canReadSystemWallpaper(ctxAlign)) "Move" else "Needs access",
                                onClick = {
                                    if (canReadSystemWallpaper(ctxAlign)) {
                                        GlassAlign.editing = true
                                        onDismiss()
                                    } else {
                                        openWallpaperAccessSettings(ctxAlign)
                                    }
                                }
                            )
                            IosSectionDivider()
                        }

                        if (matches("wallpaper", "background")) {
                            IosDisclosureRow(
                                icon = Icons.Rounded.Wallpaper,
                                iconTint = IosBlue,
                                title = "Wallpaper & Dynamic Tinting",
                                valueText = when (prefs.wallpaperMode) {
                                    WallpaperMode.SYSTEM -> "System"
                                    WallpaperMode.PRESET -> state.activeWallpaperPreset.title
                                    WallpaperMode.CUSTOM_PHOTO -> "Photo"
                                },
                                onClick = onOpenWallpaperPicker
                            )
                            IosSectionDivider()
                        }

                        if (matches("icon style", "appearance", "dark", "glass", "tinted")) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    IosIconBadge(Icons.Rounded.Palette, IosPurple)
                                    Text(
                                        text = "Icon Appearance",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                        color = Color.White
                                    )
                                }
                                IosSegmentedSelector(
                                    options = IconAppearanceStyle.entries.map { it to it.title },
                                    selected = prefs.iconAppearanceStyle,
                                    onSelect = onSelectAppearanceStyle
                                )
                                if (prefs.iconAppearanceStyle == IconAppearanceStyle.TINTED) {
                                    IosSliderControl(
                                        label = "Tint Hue",
                                        valueLabel = "${prefs.tintHue.toInt()}°",
                                        value = prefs.tintHue,
                                        valueRange = 0f..360f,
                                        activeColor = Color.hsv(prefs.tintHue, 0.78f, 0.96f),
                                        onValueChange = onTintHueChange
                                    )
                                }
                                if (prefs.iconAppearanceStyle != IconAppearanceStyle.DEFAULT) {
                                    IosSliderControl(
                                        label = "Reduce Glass Transparency",
                                        valueLabel = "${(prefs.nonMainTransparencyFilter * 100).toInt()}%",
                                        value = prefs.nonMainTransparencyFilter,
                                        valueRange = 0f..1f,
                                        activeColor = IosTeal,
                                        onValueChange = onNonMainTransparencyChange
                                    )
                                }
                            }
                            IosSectionDivider()
                        }

                        if (matches("icon pack", "ios", "minimal")) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    IosIconBadge(Icons.Rounded.Apps, IosIndigo)
                                    Column {
                                        Text(
                                            text = "Icon Pack",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                            color = Color.White
                                        )
                                        Text(
                                            text = prefs.customIconPackPackage?.let { pkg ->
                                                state.installedIconPacks.firstOrNull { it.packageName == pkg }?.label ?: pkg
                                            } ?: prefs.iconPackMode.title,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                            color = IosSecondaryText
                                        )
                                    }
                                }
                                IosSegmentedSelector(
                                    options = IconPackMode.entries.map { mode ->
                                        mode to when (mode) {
                                            IconPackMode.IOS_SQUIRCLE -> "iOS 26"
                                            IconPackMode.MINIMAL_LINE -> "Minimal"
                                        }
                                    },
                                    selected = if (prefs.customIconPackPackage == null) prefs.iconPackMode else null,
                                    onSelect = { onSelectIconPack(it) }
                                )
                                if (state.installedIconPacks.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        state.installedIconPacks.forEach { pack ->
                                            val isSelected = prefs.customIconPackPackage == pack.packageName
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.White.copy(alpha = if (isSelected) 0.14f else 0.05f))
                                                    .clickable { onSelectCustomIconPack(pack.packageName) }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = pack.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = Color.White
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Selected",
                                                        tint = IosBlue,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            IosSectionDivider()
                        }

                        if (matches("blur", "dispersion", "refraction", "liquid", "glass")) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    IosIconBadge(Icons.Rounded.BlurOn, IosTeal)
                                    Text(
                                        text = "Blur",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                        color = Color.White
                                    )
                                }
                                IosSliderControl(
                                    label = "Surface Frost & Blur",
                                    valueLabel = "${(prefs.surfaceBlurIntensity * 100).toInt()}%",
                                    value = prefs.surfaceBlurIntensity,
                                    valueRange = 0f..1f,
                                    activeColor = IosTeal,
                                    onValueChange = onSurfaceBlurChange
                                )
                            }
                            IosSectionDivider()
                        }

                        if (matches("dim", "wallpaper", "dark")) {
                            IosSwitchRow(
                                icon = Icons.Rounded.Brightness4,
                                iconTint = IosGray,
                                title = "Dim Dark Wallpaper",
                                subtitle = "Subtle dark veil for contrast",
                                checked = prefs.isWallpaperDimmed,
                                onCheckedChange = onToggleWallpaperDim
                            )
                        }
                    }
                }
            }

            // Section 2: Home Screen & Dock Layout
            if (matches("home", "icon", "large", "corner", "squircle", "dock", "search pill", "badge", "folder", "hidden")) {
                item(key = "section_home_dock") {
                    IosSettingsSection(header = "HOME SCREEN & DOCK", cardColor = cardColor) {
                        if (matches("large", "label", "icon")) {
                            IosSwitchRow(
                                icon = Icons.Rounded.GridView,
                                iconTint = IosBlue,
                                title = "Large App Icons",
                                subtitle = "Enlarge icons and hide Home labels",
                                checked = prefs.isLargeIcons,
                                onCheckedChange = onToggleLargeIcons,
                                switchTag = "settings_large_icons_switch"
                            )
                            IosSectionDivider()
                        }

                        if (matches("corner", "squircle", "round", "shape")) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    IosIconBadge(Icons.Rounded.RoundedCorner, IosOrange)
                                    Text(
                                        text = "Icon Corner Curvature",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                        color = Color.White
                                    )
                                }
                                val selectedCornerPreset = when {
                                    prefs.iconCornerScale < 0.80f -> 0.65f
                                    prefs.iconCornerScale > 1.18f -> 1.32f
                                    else -> 1.0f
                                }
                                IosSegmentedSelector(
                                    options = listOf(
                                        0.65f to "Classic",
                                        1.0f to "Squircle",
                                        1.32f to "Rounded"
                                    ),
                                    selected = selectedCornerPreset,
                                    onSelect = onIconCornerScaleChange
                                )
                            }
                            IosSectionDivider()
                        }

                        if (matches("dock", "glass", "bar")) {
                            IosSwitchRow(
                                icon = Icons.Rounded.Dock,
                                iconTint = IosIndigo,
                                title = "Dock Background",
                                subtitle = "Show frosted capsule behind Dock apps",
                                checked = prefs.showDockBackground,
                                onCheckedChange = onToggleShowDockBackground,
                                switchTag = "settings_dock_glass_switch"
                            )
                            IosSectionDivider()
                        }

                        if (matches("search pill", "dots", "home")) {
                            IosSwitchRow(
                                icon = Icons.Rounded.ViewCarousel,
                                iconTint = IosTeal,
                                title = "Home Search Pill",
                                subtitle = "Swipe down anywhere still opens Spotlight",
                                checked = prefs.showHomeSearchPill,
                                onCheckedChange = onToggleShowHomeSearchPill,
                                switchTag = "settings_home_search_pill_switch"
                            )
                            IosSectionDivider()
                        }

                        if (matches("badge", "notification", "red")) {
                            IosSwitchRow(
                                icon = Icons.Rounded.NotificationsActive,
                                iconTint = IosRed,
                                title = "Notification Badges",
                                subtitle = "Show unread count pills on icons",
                                checked = prefs.showNotificationBadges,
                                onCheckedChange = onToggleBadges
                            )
                            IosSectionDivider()
                        }

                        if (matches("folder", "group")) {
                            IosDisclosureRow(
                                icon = Icons.Rounded.CreateNewFolder,
                                iconTint = IosOrange,
                                title = "Create New Folder on Home",
                                valueText = "${state.appFolders.size}",
                                onClick = {
                                    onDismiss()
                                    onCreateNewFolder()
                                }
                            )
                        }

                        if (prefs.hiddenFromHomePackages.isNotEmpty() && matches("hidden", "restore")) {
                            IosSectionDivider()
                            IosDisclosureRow(
                                icon = Icons.Rounded.Restore,
                                iconTint = IosGreen,
                                title = "Restore Hidden Home Apps",
                                valueText = "${prefs.hiddenFromHomePackages.size}",
                                onClick = onRestoreHiddenApps
                            )
                        }
                    }
                }
            }

            // Section 3: Widgets, Clock & Search
            if (matches("widget", "clock", "24", "search", "spotlight", "keyboard")) {
                item(key = "section_widgets_search") {
                    IosSettingsSection(header = "WIDGETS, CLOCK & SEARCH", cardColor = cardColor) {
                        if (matches("widget", "gallery")) {
                            IosDisclosureRow(
                                icon = Icons.Rounded.Widgets,
                                iconTint = IosGreen,
                                title = "Widget Gallery",
                                valueText = "${prefs.enabledWidgets.size} active",
                                onClick = onOpenWidgetGallery
                            )
                            IosSectionDivider()
                        }

                        if (matches("clock", "24", "time")) {
                            IosSwitchRow(
                                icon = Icons.Rounded.Schedule,
                                iconTint = IosOrange,
                                title = "24-Hour Clock Format",
                                subtitle = "Updates Clock & Date widget",
                                checked = prefs.use24HourClock,
                                onCheckedChange = onToggle24h
                            )
                            IosSectionDivider()
                        }

                        if (matches("keyboard", "search", "spotlight")) {
                            IosSwitchRow(
                                icon = Icons.Rounded.Keyboard,
                                iconTint = IosBlue,
                                title = "Auto-Open Search Keyboard",
                                subtitle = "Focus search field when opening Spotlight",
                                checked = prefs.autoFocusSpotlightKeyboard,
                                onCheckedChange = onToggleAutoFocusKeyboard
                            )
                        }
                    }
                }
            }

            // Section 3b: Search engine (2.0.1)
            if (matches("search", "spotlight", "contacts", "files", "calendar", "semantic", "ocr", "suggestions", "index")) {
                item(key = "section_search_engine") {
                    SearchEngineSettingsSection(cardColor = cardColor)
                }
            }

            // Section 4: Gestures & Haptics
            if (matches("haptic", "vibration", "touch", "speed", "hold", "jiggle", "edit", "gesture")) {
                item(key = "section_gestures_haptics") {
                    IosSettingsSection(header = "GESTURES & HAPTIC TOUCH", cardColor = cardColor) {
                        if (matches("haptic", "vibration", "tactile")) {
                            IosSwitchRow(
                                icon = Icons.Rounded.Vibration,
                                iconTint = IosPurple,
                                title = "Tactile Haptics",
                                subtitle = "Feedback on Quick Actions, Jiggle & drag",
                                checked = prefs.hapticsEnabled,
                                onCheckedChange = onToggleHaptics
                            )
                            IosSectionDivider()
                        }

                        if (matches("haptic", "speed", "touch", "quick action")) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    IosIconBadge(Icons.Rounded.TouchApp, IosTeal)
                                    Column {
                                        Text(
                                            text = "Haptic Touch Speed",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                            color = Color.White
                                        )
                                        Text(
                                            text = prefs.hapticTouchSpeed.subtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                            color = IosSecondaryText
                                        )
                                    }
                                }
                                IosSegmentedSelector(
                                    options = HapticTouchSpeed.entries.map { it to it.label },
                                    selected = prefs.hapticTouchSpeed,
                                    onSelect = onSelectHapticTouchSpeed
                                )
                            }
                            IosSectionDivider()
                        }

                        if (matches("hold", "background", "wallpaper", "jiggle", "edit")) {
                            IosSwitchRow(
                                icon = Icons.Rounded.AutoAwesome,
                                iconTint = IosBlue,
                                title = "Hold Background to Edit Home",
                                subtitle = "Long-press empty wallpaper to enter Jiggle Mode",
                                checked = prefs.allowBackgroundLongPressEdit,
                                onCheckedChange = onToggleBgLongPressEdit
                            )
                        }
                    }
                }
            }

            // Section 5: System & Launcher Maintenance
            if (matches("default", "home", "refresh", "cache", "reset", "grid", "layout")) {
                item(key = "section_system_maintenance") {
                    IosSettingsSection(header = "LAUNCHER SYSTEM & RESET", cardColor = cardColor) {
                        if (matches("default", "home", "launcher")) {
                            IosDisclosureRow(
                                icon = Icons.Rounded.Home,
                                iconTint = IosBlue,
                                title = "Default Home App",
                                valueText = "Home",
                                onClick = onOpenDefaultHomeSettings
                            )
                            IosSectionDivider()
                        }

                        if (matches("refresh", "cache", "apps", "icon")) {
                            IosDisclosureRow(
                                icon = Icons.Rounded.Refresh,
                                iconTint = IosGreen,
                                title = "Refresh Apps & Icon Cache",
                                valueText = "",
                                onClick = onRefreshApps
                            )
                            IosSectionDivider()
                        }

                        if (matches("reset", "grid", "layout")) {
                            IosDisclosureRow(
                                icon = Icons.Rounded.RestartAlt,
                                iconTint = IosRed,
                                title = "Reset Home Grid Positions",
                                titleColor = IosRed,
                                valueText = "",
                                onClick = onResetGridPositions
                            )
                        }
                    }
                }
            }
        }

        // Sticky iOS Liquid Glass Top Bar (appears seamlessly as you scroll + houses Done button)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(safeTop + 52.dp)
                .then(
                    if (showStickyTitle) {
                        Modifier.background(IosGroupedBg.copy(alpha = 0.78f))
                    } else {
                        Modifier
                    }
                )
        ) {
            if (showStickyTitle) {
                QweaLiquidGlassBackground(
                    shape = RoundedCornerShape(0.dp),
                    highContrast = true,
                    dynamicBackground = false,
                    borderWidth = 0.dp
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = safeTop, start = 16.dp, end = 16.dp)
            ) {
                AnimatedVisibility(
                    visible = showStickyTitle,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = "Launcher Settings",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .testTag("launcher_settings_done_button")
                        .align(Alignment.CenterEnd)
                        .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = IosBlue,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            if (showStickyTitle) {
                HorizontalDivider(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    thickness = 0.5.dp,
                    color = IosSeparator
                )
            }
        }
    }
}

@Composable
private fun IosSettingsSection(
    header: String,
    cardColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.5.sp
            ),
            color = IosSecondaryText,
            modifier = Modifier.padding(start = 18.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            cardColor.copy(alpha = 0.96f),
                            cardColor.copy(alpha = 0.86f)
                        )
                    )
                )
                .border(
                    0.8.dp,
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.04f))),
                    RoundedCornerShape(24.dp)
                ),
            content = content
        )
    }
}

@Composable
private fun IosSectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 60.dp, end = 16.dp),
        thickness = 0.5.dp,
        color = IosSeparator
    )
}

@Composable
private fun IosIconBadge(
    icon: ImageVector,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.92f), tint.copy(alpha = 0.66f)))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun IosDisclosureRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    valueText: String,
    titleColor: Color = Color.White,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosIconBadge(icon = icon, tint = iconTint)
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
            color = titleColor,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (valueText.isNotEmpty()) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = IosSecondaryText,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = IosSecondaryText.copy(alpha = 0.72f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun IosSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosIconBadge(icon = icon, tint = iconTint)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = IosSecondaryText,
                    maxLines = 2
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTag != null) Modifier.testTag(switchTag) else Modifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = IosGreen,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFF39393D),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun <T> IosSegmentedSelector(
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF2C2C2E))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (item, label) ->
            val isSelected = selected == item
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) Color(0xFF636366).copy(alpha = 0.72f) else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(vertical = 7.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun IosSliderControl(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    activeColor: Color,
    onValueChange: (Float) -> Unit,
    sliderTag: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = Color.White.copy(alpha = 0.85f)
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                color = IosSecondaryText
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = if (sliderTag != null) Modifier.testTag(sliderTag) else Modifier,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = activeColor,
                inactiveTrackColor = Color(0xFF3A3A3C)
            )
        )
    }
}


/** Search index progress + switches for what Spotlight can search. Self-contained: reads and writes the search preferences directly. */
@Composable
private fun SearchEngineSettingsSection(cardColor: Color) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val services = remember { runCatching { com.example.search.SearchServices.get(context) }.getOrNull() } ?: return
    val prefs = services.prefs
    var contacts by remember { mutableStateOf(prefs.contacts) }
    var files by remember { mutableStateOf(prefs.files) }
    var photos by remember { mutableStateOf(prefs.photos) }
    var calendar by remember { mutableStateOf(prefs.calendar) }
    var semantic by remember { mutableStateOf(prefs.semantic) }
    var ocr by remember { mutableStateOf(prefs.ocr) }
    var web by remember { mutableStateOf(prefs.webSuggestions) }
    val allFiles = com.example.search.SearchPermissions.allFilesAccess()
    val status by services.status.collectAsState()

    androidx.compose.runtime.LaunchedEffect(Unit) { services.refreshStatus() }

    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) {
        prefs.accessAsked = true
        services.onSourcesChanged()
        services.startManualIndex()
    }

    fun changed() {
        services.onSourcesChanged()
        val missing = services.missingPermissions()
        if (missing.isNotEmpty()) launcher.launch(missing)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        IosSettingsSection(header = "SEARCH INDEX", cardColor = cardColor) {
            IndexProgressCard(
                status = status,
                onIndexNow = {
                    val missing = services.missingPermissions()
                    if (missing.isNotEmpty()) launcher.launch(missing) else services.startManualIndex()
                },
                onStop = { services.stopManualIndex() }
            )
        }

        IosSettingsSection(header = "SEARCH ON THIS PHONE", cardColor = cardColor) {
            IosSwitchRow(
                icon = Icons.Rounded.Person,
                iconTint = IosBlue,
                title = "Contacts",
                subtitle = "Names, nicknames, numbers and notes",
                checked = contacts,
                onCheckedChange = { contacts = it; prefs.contacts = it; changed() }
            )
            IosSectionDivider()
            IosSwitchRow(
                icon = Icons.Rounded.Image,
                iconTint = IosOrange,
                title = "Photos",
                subtitle = "Finds what\u2019s in your pictures and when they were taken",
                checked = photos,
                onCheckedChange = { photos = it; prefs.photos = it; changed() }
            )
            IosSectionDivider()
            IosSwitchRow(
                icon = Icons.Rounded.Description,
                iconTint = IosBlue,
                title = "Files & Screenshots",
                subtitle = "Documents, downloads, media and the text inside them",
                checked = files,
                onCheckedChange = { files = it; prefs.files = it; changed() }
            )
            IosSectionDivider()
            IosSwitchRow(
                icon = Icons.Rounded.Event,
                iconTint = IosRed,
                title = "Calendar",
                subtitle = "Events from two weeks ago to six months ahead",
                checked = calendar,
                onCheckedChange = { calendar = it; prefs.calendar = it; changed() }
            )
            IosSectionDivider()
            IosSwitchRow(
                icon = Icons.Rounded.AutoAwesome,
                iconTint = IosPurple,
                title = "Search by meaning",
                subtitle = if (services.engine.isNeuralLoaded) "Runs a small language model on this phone" else "Built-in word-meaning matching",
                checked = semantic,
                onCheckedChange = { semantic = it; prefs.semantic = it }
            )
            IosSectionDivider()
            IosSwitchRow(
                icon = Icons.Rounded.TextFields,
                iconTint = IosGreen,
                title = "Read text in screenshots & scanned PDFs",
                subtitle = "On-device OCR, runs while charging or idle",
                checked = ocr,
                onCheckedChange = { ocr = it; prefs.ocr = it; com.example.search.index.IndexScheduler.requestDeep(context) }
            )
            IosSectionDivider()
            IosSwitchRow(
                icon = Icons.Rounded.Public,
                iconTint = IosOrange,
                title = "Web suggestions",
                subtitle = "Sends what you type to Google to suggest searches",
                checked = web,
                onCheckedChange = { web = it; prefs.webSuggestions = it }
            )
            if ((files || photos) && !allFiles && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                IosSectionDivider()
                IosDisclosureRow(
                    icon = Icons.Rounded.Folder,
                    iconTint = IosOrange,
                    title = "Allow access to all files",
                    valueText = "Needed for PDFs & docs",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                                    .setData(android.net.Uri.parse("package:" + context.packageName))
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
            }
        }

        IosSettingsSection(header = "GOOGLE PHOTOS", cardColor = cardColor) {
            IosDisclosureRow(
                icon = Icons.Rounded.Image,
                iconTint = IosOrange,
                title = "Open Google Photos",
                valueText = "Search there",
                onClick = {
                    runCatching {
                        val launch = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.photos")
                            ?: android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://photos.google.com"))
                        context.startActivity(launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            )
        }
        Text(
            text = "Google no longer lets other apps search your Google Photos library, so Spotlight reads the photos on this phone itself " +
                "(what\u2019s in them and when they were taken) and offers a \u201CSearch Google Photos\u201D shortcut for everything in the cloud.",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
            color = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun IndexProgressCard(status: com.example.search.IndexStatus, onIndexNow: () -> Unit, onStop: () -> Unit) {
    val progress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = status.overall.coerceIn(0f, 1f),
        animationSpec = androidx.compose.animation.core.tween(500),
        label = "indexProgress"
    )
    val done = status.overall >= 0.999f && !status.running
    val headline = when {
        status.running -> status.phase.ifBlank { "Indexing" } + "\u2026"
        done -> "Everything is searchable"
        status.total == 0 -> "Nothing indexed yet"
        else -> "Paused \u2022 tap Index Now to continue"
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 34.sp, fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
                Text(
                    text = headline,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (status.running) Color.White.copy(alpha = 0.16f) else IosBlue)
                    .clickable { if (status.running) onStop() else onIndexNow() }
                    .padding(horizontal = 18.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (status.running) "Stop" else if (done) "Re-index" else "Index Now",
                    color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                )
            }
        }
        androidx.compose.material3.LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = if (done) IosGreen else IosBlue,
            trackColor = Color.White.copy(alpha = 0.14f)
        )
        val c = status.counts
        fun n(key: String) = c[key] ?: 0
        val parts = listOf(
            "Photos" to n("photo"), "Files" to n("file"), "Screenshots" to n("screenshot"),
            "Contacts" to n("contact"), "Events" to n("event"), "Apps" to n("app")
        ).filter { it.second > 0 }
        if (parts.isNotEmpty()) {
            Text(
                text = parts.joinToString("  \u2022  ") { "${it.first} ${"%,d".format(it.second)}" },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.6f)
            )
        }
        if (status.total > 0) {
            Text(
                text = "${"%,d".format(status.understood)} of ${"%,d".format(status.total)} items understood" +
                    if (status.pendingReading > 0) " \u2022 ${"%,d".format(status.pendingReading)} waiting to be read" else "",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.45f)
            )
        }
    }
}
