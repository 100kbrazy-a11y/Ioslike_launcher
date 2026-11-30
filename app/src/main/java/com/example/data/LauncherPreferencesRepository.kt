package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.GridCellPosition
import com.example.model.HapticTouchSpeed
import com.example.model.IconAppearanceStyle
import com.example.model.IconPackMode
import com.example.model.KeepNoteItem
import com.example.model.PersistedAppGroup
import com.example.model.WallpaperMode
import com.example.model.WallpaperPreset
import com.example.model.TodayWidgetEntry
import com.example.model.TodayWidgetType
import com.example.model.defaultTodayWidgets
import com.example.model.WidgetSpanSize
import com.example.model.WidgetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.launcherDataStore by preferencesDataStore(name = "island_launcher_prefs")

data class LauncherPreferences(
    val wallpaperMode: WallpaperMode = WallpaperMode.SYSTEM,
    val wallpaperPresetId: String = WallpaperPreset.AURORA.id,
    val customWallpaperPath: String? = null,
    val iconPackMode: IconPackMode = IconPackMode.IOS_SQUIRCLE,
    val customIconPackPackage: String? = null,
    val iconAppearanceStyle: IconAppearanceStyle = IconAppearanceStyle.DEFAULT,
    val isLargeIcons: Boolean = false,
    val isWallpaperDimmed: Boolean = false,
    val tintHue: Float = 225f,
    val nonMainTransparencyFilter: Float = 0.45f,
    val surfaceBlurIntensity: Float = 0.65f,
    val showNotificationBadges: Boolean = true,
    val dockPackages: List<String> = emptyList(),
    val hiddenFromHomePackages: Set<String> = emptySet(),
    val enabledWidgets: List<WidgetType> = emptyList(),
    val todayWidgets: List<TodayWidgetEntry> = defaultTodayWidgets(),
    val widgetSpanSizes: Map<WidgetType, WidgetSpanSize> = emptyMap(),
    val homeItemOrderIds: List<String> = emptyList(),
    val homeGridPositions: Map<String, GridCellPosition> = emptyMap(),
    val appGroups: List<PersistedAppGroup> = emptyList(),
    val keepNotes: List<KeepNoteItem> = defaultKeepNotes(),
    val hasInitializedGroups: Boolean = false,
    val use24HourClock: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val hapticTouchSpeed: HapticTouchSpeed = HapticTouchSpeed.DEFAULT,
    val glassDispersionScale: Float = 0.50f,
    val glassRefractionScale: Float = 0.55f,
    val iconCornerScale: Float = 1.0f,
    val showHomeSearchPill: Boolean = true,
    val showDockBackground: Boolean = true,
    val allowBackgroundLongPressEdit: Boolean = true,
    val autoFocusSpotlightKeyboard: Boolean = true
)

private fun defaultKeepNotes(): List<KeepNoteItem> = listOf(
    KeepNoteItem(
        id = "keep_1",
        title = "Shopping & Errands",
        content = "Coffee beans, sparkling water, USB-C cable, pick up dry cleaning at 5pm",
        updatedLabel = "Keep Notes • Today"
    ),
    KeepNoteItem(
        id = "keep_2",
        title = "Home Screen Ideas & Setup",
        content = "Try Glass monochrome icons, group Google apps into Folder, pin Phone & Safari to dock",
        updatedLabel = "Keep Notes • Yesterday"
    ),
    KeepNoteItem(
        id = "keep_3",
        title = "Project Roadmap & Tasks",
        content = "Review design specs, test swipe down to search, sync files and browser bookmarks",
        updatedLabel = "Keep Notes • Pinned"
    ),
    KeepNoteItem(
        id = "keep_4",
        title = "Wi-Fi & Travel Checklist",
        content = "Passport, boarding pass in Files, charger pack, hotel confirmation #84920",
        updatedLabel = "Keep Notes • Travel"
    )
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
        val WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val ICON_PACK_MODE = stringPreferencesKey("icon_pack_mode")
        val CUSTOM_ICON_PACK_PKG = stringPreferencesKey("custom_icon_pack_pkg")
        val ICON_APPEARANCE_STYLE = stringPreferencesKey("icon_appearance_style")
        val IS_LARGE_ICONS = booleanPreferencesKey("is_large_icons")
        val IS_WALLPAPER_DIMMED = booleanPreferencesKey("is_wallpaper_dimmed")
        val TINT_HUE = floatPreferencesKey("tint_hue")
        val NON_MAIN_TRANSPARENCY = floatPreferencesKey("non_main_transparency")
        val SURFACE_BLUR_INTENSITY = floatPreferencesKey("surface_blur_intensity")
        val SHOW_BADGES = booleanPreferencesKey("show_badges")
        val DOCK_PACKAGES = stringPreferencesKey("dock_packages")
        val HIDDEN_PACKAGES = stringPreferencesKey("hidden_packages")
        val ENABLED_WIDGETS = stringPreferencesKey("enabled_widgets")
        val WIDGET_SPAN_SIZES = stringPreferencesKey("widget_span_sizes")
        val TODAY_WIDGETS = stringPreferencesKey("today_widgets")
        val HOME_ITEM_ORDER = stringPreferencesKey("home_item_order")
        val HOME_GRID_POSITIONS = stringPreferencesKey("home_grid_positions")
        val APP_GROUPS_JSON = stringPreferencesKey("app_groups_json")
        val KEEP_NOTES_JSON = stringPreferencesKey("keep_notes_json")
        val GROUPS_INITIALIZED = booleanPreferencesKey("groups_initialized")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HAPTIC_TOUCH_SPEED = stringPreferencesKey("haptic_touch_speed")
        val GLASS_DISPERSION_SCALE = floatPreferencesKey("glass_dispersion_scale")
        val GLASS_REFRACTION_SCALE = floatPreferencesKey("glass_refraction_scale")
        val ICON_CORNER_SCALE = floatPreferencesKey("icon_corner_scale")
        val SHOW_HOME_SEARCH_PILL = booleanPreferencesKey("show_home_search_pill")
        val SHOW_DOCK_BACKGROUND = booleanPreferencesKey("show_dock_background")
        val ALLOW_BG_LONG_PRESS_EDIT = booleanPreferencesKey("allow_bg_long_press_edit")
        val AUTO_FOCUS_SPOTLIGHT_KB = booleanPreferencesKey("auto_focus_spotlight_kb")
    }

    val preferencesFlow: Flow<LauncherPreferences> = context.launcherDataStore.data.map { prefs ->
        val widgetNames = prefs[Keys.ENABLED_WIDGETS]
        val parsedWidgets = if (widgetNames.isNullOrBlank()) {
            emptyList()
        } else {
            widgetNames.split("|").mapNotNull { name ->
                runCatching { WidgetType.valueOf(name) }.getOrNull()
            }
        }

        val parsedWidgetSpans = buildMap {
            val raw = prefs[Keys.WIDGET_SPAN_SIZES].orEmpty()
            raw.split("|").forEach { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val wType = runCatching { WidgetType.valueOf(parts[0]) }.getOrNull()
                    val wSpan = runCatching { WidgetSpanSize.valueOf(parts[1]) }.getOrNull()
                    if (wType != null && wSpan != null) {
                        put(wType, wSpan)
                    }
                }
            }
        }

        val wallpaperMode = prefs[Keys.WALLPAPER_MODE]?.let {
            runCatching { WallpaperMode.valueOf(it) }.getOrNull()
        } ?: WallpaperMode.SYSTEM

        val iconPackMode = prefs[Keys.ICON_PACK_MODE]?.let {
            runCatching { IconPackMode.valueOf(it) }.getOrNull()
        } ?: IconPackMode.IOS_SQUIRCLE

        val appearanceStyle = prefs[Keys.ICON_APPEARANCE_STYLE]?.let {
            runCatching { IconAppearanceStyle.valueOf(it) }.getOrNull()
        } ?: IconAppearanceStyle.DEFAULT

        LauncherPreferences(
            wallpaperMode = wallpaperMode,
            wallpaperPresetId = prefs[Keys.WALLPAPER_ID] ?: WallpaperPreset.AURORA.id,
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH],
            iconPackMode = iconPackMode,
            customIconPackPackage = prefs[Keys.CUSTOM_ICON_PACK_PKG]?.takeIf { it.isNotBlank() },
            iconAppearanceStyle = appearanceStyle,
            isLargeIcons = prefs[Keys.IS_LARGE_ICONS] ?: false,
            isWallpaperDimmed = prefs[Keys.IS_WALLPAPER_DIMMED] ?: false,
            tintHue = prefs[Keys.TINT_HUE] ?: 225f,
            nonMainTransparencyFilter = (prefs[Keys.NON_MAIN_TRANSPARENCY] ?: 0.45f).coerceIn(0f, 1f),
            surfaceBlurIntensity = (prefs[Keys.SURFACE_BLUR_INTENSITY] ?: 0.65f).coerceIn(0f, 1f),
            showNotificationBadges = prefs[Keys.SHOW_BADGES] ?: true,
            dockPackages = prefs[Keys.DOCK_PACKAGES]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            hiddenFromHomePackages = prefs[Keys.HIDDEN_PACKAGES]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            enabledWidgets = parsedWidgets,
            todayWidgets = prefs[Keys.TODAY_WIDGETS]?.let { raw ->
                raw.split("|").mapNotNull { e ->
                    val parts = e.split(",")
                    if (parts.size != 3) return@mapNotNull null
                    val t = runCatching { TodayWidgetType.valueOf(parts[1]) }.getOrNull() ?: return@mapNotNull null
                    val sp = runCatching { WidgetSpanSize.valueOf(parts[2]) }.getOrNull() ?: return@mapNotNull null
                    TodayWidgetEntry(parts[0], t, sp)
                }
            } ?: defaultTodayWidgets(),
            widgetSpanSizes = parsedWidgetSpans,
            homeItemOrderIds = prefs[Keys.HOME_ITEM_ORDER]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            homeGridPositions = decodeGridPositions(prefs[Keys.HOME_GRID_POSITIONS]),
            appGroups = decodeAppGroups(prefs[Keys.APP_GROUPS_JSON]),
            keepNotes = decodeKeepNotes(prefs[Keys.KEEP_NOTES_JSON]),
            hasInitializedGroups = prefs[Keys.GROUPS_INITIALIZED] ?: false,
            use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            hapticTouchSpeed = prefs[Keys.HAPTIC_TOUCH_SPEED]?.let {
                runCatching { HapticTouchSpeed.valueOf(it) }.getOrNull()
            } ?: HapticTouchSpeed.DEFAULT,
            glassDispersionScale = (prefs[Keys.GLASS_DISPERSION_SCALE] ?: 0.50f).coerceIn(0f, 1f),
            glassRefractionScale = (prefs[Keys.GLASS_REFRACTION_SCALE] ?: 0.55f).coerceIn(0f, 1f),
            iconCornerScale = (prefs[Keys.ICON_CORNER_SCALE] ?: 1.0f).coerceIn(0.45f, 1.55f),
            showHomeSearchPill = prefs[Keys.SHOW_HOME_SEARCH_PILL] ?: true,
            showDockBackground = prefs[Keys.SHOW_DOCK_BACKGROUND] ?: true,
            allowBackgroundLongPressEdit = prefs[Keys.ALLOW_BG_LONG_PRESS_EDIT] ?: true,
            autoFocusSpotlightKeyboard = prefs[Keys.AUTO_FOCUS_SPOTLIGHT_KB] ?: true
        )
    }

    suspend fun setSystemWallpaper() {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.WALLPAPER_MODE] = WallpaperMode.SYSTEM.name
        }
    }

    suspend fun setWallpaperPreset(preset: WallpaperPreset) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.WALLPAPER_MODE] = WallpaperMode.PRESET.name
            prefs[Keys.WALLPAPER_ID] = preset.id
            prefs.remove(Keys.CUSTOM_WALLPAPER_PATH)
        }
    }

    suspend fun saveCustomWallpaper(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val destFile = File(context.filesDir, "custom_wallpaper.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext false

            context.launcherDataStore.edit { prefs ->
                prefs[Keys.WALLPAPER_MODE] = WallpaperMode.CUSTOM_PHOTO.name
                prefs[Keys.CUSTOM_WALLPAPER_PATH] = destFile.absolutePath
            }
            true
        }.getOrDefault(false)
    }

    suspend fun setIconPackMode(mode: IconPackMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.ICON_PACK_MODE] = mode.name
            prefs.remove(Keys.CUSTOM_ICON_PACK_PKG)
        }
    }

    suspend fun setCustomIconPackPackage(packageName: String?) {
        context.launcherDataStore.edit { prefs ->
            if (packageName.isNullOrBlank()) {
                prefs.remove(Keys.CUSTOM_ICON_PACK_PKG)
            } else {
                prefs[Keys.CUSTOM_ICON_PACK_PKG] = packageName
            }
        }
    }

    suspend fun setIconAppearanceStyle(style: IconAppearanceStyle) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.ICON_APPEARANCE_STYLE] = style.name
        }
    }

    suspend fun setLargeIcons(large: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.IS_LARGE_ICONS] = large
        }
    }

    suspend fun setWallpaperDimmed(dimmed: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.IS_WALLPAPER_DIMMED] = dimmed
        }
    }

    suspend fun setTintHue(hue: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.TINT_HUE] = hue.coerceIn(0f, 360f)
        }
    }

    suspend fun setNonMainTransparencyFilter(value: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.NON_MAIN_TRANSPARENCY] = value.coerceIn(0f, 1f)
        }
    }

    suspend fun setSurfaceBlurIntensity(value: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SURFACE_BLUR_INTENSITY] = value.coerceIn(0f, 1f)
        }
    }

    suspend fun setShowNotificationBadges(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_BADGES] = enabled
        }
    }

    suspend fun addKeepNote(title: String, content: String) {
        context.launcherDataStore.edit { prefs ->
            val current = decodeKeepNotes(prefs[Keys.KEEP_NOTES_JSON])
            val newNote = KeepNoteItem(
                id = "keep_${System.currentTimeMillis()}",
                title = title.ifBlank { "Quick Note" },
                content = content.ifBlank { title },
                updatedLabel = "Keep Notes • Just now"
            )
            prefs[Keys.KEEP_NOTES_JSON] = encodeKeepNotes(listOf(newNote) + current)
        }
    }

    suspend fun setDockPackages(packages: List<String>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.DOCK_PACKAGES] = packages.distinct().take(4).joinToString("|")
        }
    }

    suspend fun setHiddenFromHome(packages: Set<String>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HIDDEN_PACKAGES] = packages.joinToString("|")
        }
    }

    suspend fun setEnabledWidgets(widgets: List<WidgetType>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.ENABLED_WIDGETS] = widgets.distinct().joinToString("|") { it.name }
        }
    }

    suspend fun setTodayWidgets(list: List<TodayWidgetEntry>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.TODAY_WIDGETS] = list.joinToString("|") { "${it.id},${it.type.name},${it.span.name}" }
        }
    }

    suspend fun setWidgetSpanSizes(sizes: Map<WidgetType, WidgetSpanSize>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.WIDGET_SPAN_SIZES] = sizes.entries.joinToString("|") { "${it.key.name}:${it.value.name}" }
        }
    }

    suspend fun setHomeItemOrderIds(orderIds: List<String>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HOME_ITEM_ORDER] = orderIds.distinct().joinToString("|")
        }
    }

    suspend fun setHomeGridPositions(positions: Map<String, GridCellPosition>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HOME_GRID_POSITIONS] = encodeGridPositions(positions)
        }
    }

    suspend fun setDockAndGridPositions(
        dockPackages: List<String>,
        positions: Map<String, GridCellPosition>,
        orderIds: List<String>? = null
    ) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.DOCK_PACKAGES] = dockPackages.distinct().take(4).joinToString("|")
            prefs[Keys.HOME_GRID_POSITIONS] = encodeGridPositions(positions)
            if (orderIds != null) {
                prefs[Keys.HOME_ITEM_ORDER] = orderIds.distinct().joinToString("|")
            }
        }
    }

    suspend fun saveAppGroups(groups: List<PersistedAppGroup>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.APP_GROUPS_JSON] = encodeAppGroups(groups)
            prefs[Keys.GROUPS_INITIALIZED] = true
        }
    }

    suspend fun setUse24HourClock(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.USE_24H_CLOCK] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setHapticTouchSpeed(speed: HapticTouchSpeed) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HAPTIC_TOUCH_SPEED] = speed.name
        }
    }

    suspend fun setGlassDispersionScale(value: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.GLASS_DISPERSION_SCALE] = value.coerceIn(0f, 1f)
        }
    }

    suspend fun setGlassRefractionScale(value: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.GLASS_REFRACTION_SCALE] = value.coerceIn(0f, 1f)
        }
    }

    suspend fun setIconCornerScale(value: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.ICON_CORNER_SCALE] = value.coerceIn(0.45f, 1.55f)
        }
    }

    suspend fun setShowHomeSearchPill(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_HOME_SEARCH_PILL] = show
        }
    }

    suspend fun setShowDockBackground(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_DOCK_BACKGROUND] = show
        }
    }

    suspend fun setAllowBackgroundLongPressEdit(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.ALLOW_BG_LONG_PRESS_EDIT] = enabled
        }
    }

    suspend fun setAutoFocusSpotlightKeyboard(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.AUTO_FOCUS_SPOTLIGHT_KB] = enabled
        }
    }

    private fun encodeAppGroups(groups: List<PersistedAppGroup>): String {
        val arr = JSONArray()
        groups.forEach { group ->
            val obj = JSONObject().apply {
                put("id", group.id)
                put("title", group.title)
                put("apps", JSONArray(group.appKeys))
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeAppGroups(raw: String?): List<PersistedAppGroup> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val appsArr = obj.optJSONArray("apps") ?: JSONArray()
                    val keys = buildList {
                        for (j in 0 until appsArr.length()) {
                            val k = appsArr.optString(j)
                            if (k.isNotBlank()) add(k)
                        }
                    }
                    if (keys.isNotEmpty()) {
                        add(
                            PersistedAppGroup(
                                id = obj.optString("id", "group_$i"),
                                title = obj.optString("title", "Folder"),
                                appKeys = keys
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeKeepNotes(notes: List<KeepNoteItem>): String {
        val arr = JSONArray()
        notes.forEach { note ->
            val obj = JSONObject().apply {
                put("id", note.id)
                put("title", note.title)
                put("content", note.content)
                put("updatedLabel", note.updatedLabel)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeKeepNotes(raw: String?): List<KeepNoteItem> {
        if (raw.isNullOrBlank()) return defaultKeepNotes()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        KeepNoteItem(
                            id = obj.optString("id", "keep_$i"),
                            title = obj.optString("title", "Note"),
                            content = obj.optString("content", ""),
                            updatedLabel = obj.optString("updatedLabel", "Keep Notes")
                        )
                    )
                }
            }.ifEmpty { defaultKeepNotes() }
        }.getOrDefault(defaultKeepNotes())
    }

    private fun encodeGridPositions(positions: Map<String, GridCellPosition>): String {
        val arr = JSONArray()
        positions.forEach { (itemId, pos) ->
            val obj = JSONObject().apply {
                put("id", itemId)
                put("p", pos.pageIndex)
                put("c", pos.col)
                put("r", pos.row)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeGridPositions(raw: String?): Map<String, GridCellPosition> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            buildMap {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id", "")
                    if (id.isNotBlank()) {
                        put(
                            id,
                            GridCellPosition(
                                pageIndex = obj.optInt("p", 0).coerceAtLeast(0),
                                col = obj.optInt("c", 0).coerceIn(0, 3),
                                row = obj.optInt("r", 0).coerceIn(0, 5)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }
}
