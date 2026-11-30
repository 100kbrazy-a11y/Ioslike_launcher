package com.example.model

import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.example.R
import com.example.ui.theme.IslandAmber
import com.example.ui.theme.IslandCyan
import com.example.ui.theme.IslandGreen

enum class AppCategory(val displayName: String) {
    SOCIAL("Social"),
    UTILITIES("Utilities"),
    PRODUCTIVITY("Productivity & Finance"),
    MEDIA("Entertainment"),
    GAMES("Games"),
    SYSTEM("System"),
    OTHER("Recently Added")
}

enum class IconPackMode(val title: String, val subtitle: String) {
    IOS_SQUIRCLE("iOS 26 Squircle", "Adaptive layer crop & edge-color fill"),
    MINIMAL_LINE("Minimal Line", "Clean stroked vector glyphs on dark glass")
}

@Immutable
data class InstalledIconPack(
    val packageName: String,
    val label: String,
    val previewIcon: Drawable? = null
)

enum class IconAppearanceStyle(val title: String) {
    DEFAULT("Default"),
    DARK("Dark"),
    CLEAR("Glass"),
    TINTED("Tinted")
}

enum class WallpaperMode {
    SYSTEM,
    PRESET,
    CUSTOM_PHOTO
}

enum class HapticTouchSpeed(
    val label: String,
    val subtitle: String,
    val quickActionsDelayMs: Long
) {
    FAST("Fast", "~350ms Quick Actions", 350L),
    DEFAULT("Default", "~500ms Quick Actions", 500L),
    SLOW("Slow", "~1100ms Quick Actions", 1100L)
}

/**
 * iOS-style widget sizes, measured in app-grid cells (columns x rows on the 4-wide home grid):
 * Small 2x2, Medium 4x2, Large 4x4, Extra Large 4x6.
 */
enum class WidgetSpanSize(
    val label: String,
    val title: String,
    val colSpan: Int,
    val rowSpan: Int
) {
    SMALL("2×2", "Small", colSpan = 2, rowSpan = 2),
    MEDIUM("2×4", "Medium", colSpan = 4, rowSpan = 2),
    LARGE("4×4", "Large", colSpan = 4, rowSpan = 4),
    XLARGE("4×6", "Extra Large", colSpan = 4, rowSpan = 6);

    val cellCount: Int get() = colSpan * rowSpan
    val isWide: Boolean get() = colSpan >= 4

    fun nextSize(): WidgetSpanSize = entries[(ordinal + 1) % entries.size]

    companion object {
        /** Reads a stored name, including the three sizes older builds saved. */
        fun fromStored(name: String): WidgetSpanSize? = when (name) {
            "SPAN_1X2", "SPAN_2X2" -> SMALL
            "SPAN_2X3" -> MEDIUM
            else -> runCatching { valueOf(name) }.getOrNull()
        }
    }
}

object LauncherInternalApps {
    const val LAUNCHER_SETTINGS_PACKAGE = "com.islandos.internal.settings"
    const val LAUNCHER_SETTINGS_ACTIVITY = "com.islandos.internal.settings.LauncherSettingsActivity"
    const val LAUNCHER_SETTINGS_LABEL = "Launcher Settings"
}

@Immutable
data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory,
    val icon: Drawable? = null,
    val fittedIcon: ImageBitmap? = null,
    val foregroundGlyph: ImageBitmap? = null,
    val badgeCount: Int = 0
) {
    val appKey: String get() = "$packageName/$activityName"
    val isInternalLauncherApp: Boolean get() = packageName == LauncherInternalApps.LAUNCHER_SETTINGS_PACKAGE
}

@Immutable
data class PersistedAppGroup(
    val id: String,
    val title: String,
    val appKeys: List<String>
)

@Immutable
data class KeepNoteItem(
    val id: String,
    val title: String,
    val content: String,
    val updatedLabel: String
)

@Immutable
data class DeviceFileItem(
    val id: String,
    val name: String,
    val folderLabel: String,
    val sizeLabel: String,
    val pathOrUri: String,
    val mimeType: String
)

@Immutable
data class NewsStoryItem(
    val id: String,
    val section: String,
    val source: String,
    val headline: String,
    val url: String,
    val accentColor: Color
)

enum class WidgetType(
    val title: String,
    val subtitle: String,
    val defaultSpan: WidgetSpanSize
) {
    CLOCK_CALENDAR("Clock & Date", "Live time and calendar card", WidgetSpanSize.SMALL),
    BATTERY_DEVICE("Battery & Storage", "Live power, storage & memory", WidgetSpanSize.SMALL),
    SOLAR_ARC("Solar Rhythm", "Daylight progress & time phase", WidgetSpanSize.SMALL),
    QUICK_APPS("Suggestions", "Recent & suggested launch grid", WidgetSpanSize.MEDIUM),
    CALENDAR_MONTH("Calendar", "Month view with today highlighted", WidgetSpanSize.SMALL),
    WEATHER("Weather", "Live conditions & hourly forecast", WidgetSpanSize.SMALL),
    WORLD_CLOCKS("World Clock", "Four cities with live analog faces", WidgetSpanSize.MEDIUM),
    STOPWATCH_TIMER("Stopwatch & Timer", "Start, lap and count down on Home", WidgetSpanSize.SMALL),
    QUICK_CONTROLS("Controls", "Torch, Wi-Fi, Bluetooth, Camera & more", WidgetSpanSize.SMALL),
    NOTES("Notes", "Your latest notes with quick add", WidgetSpanSize.SMALL),
    NOW_PLAYING("Now Playing", "Current song with play, skip & artwork", WidgetSpanSize.SMALL)
}

sealed interface HomeItem {
    val id: String
    val colSpan: Int
    val rowSpan: Int

    @Immutable
    data class AppShortcut(
        val app: InstalledApp
    ) : HomeItem {
        override val id: String = "app:${app.appKey}"
        override val colSpan: Int = 1
        override val rowSpan: Int = 1
    }

    @Immutable
    data class AppFolder(
        override val id: String,
        val title: String,
        val apps: List<InstalledApp>
    ) : HomeItem {
        override val colSpan: Int = 1
        override val rowSpan: Int = 1
    }

    @Immutable
    data class WidgetCard(
        override val id: String,
        val type: WidgetType,
        val spanSize: WidgetSpanSize = type.defaultSpan
    ) : HomeItem {
        override val colSpan: Int = spanSize.colSpan
        override val rowSpan: Int = spanSize.rowSpan
    }
}

@Immutable
data class GridCellPosition(
    val pageIndex: Int,
    val col: Int,
    val row: Int
)

@Immutable
data class PlacedGridItem(
    val item: HomeItem,
    val cellCol: Int,
    val cellRow: Int,
    val colSpan: Int,
    val rowSpan: Int
)

enum class WallpaperPreset(
    val id: String,
    val title: String,
    @param:DrawableRes val drawableRes: Int,
    val accentColor: Color
) {
    AURORA("aurora", "Aurora Mesh", R.drawable.img_wallpaper_aurora, IslandCyan),
    TITANIUM("titanium", "Dark Titanium", R.drawable.img_wallpaper_titanium, IslandAmber),
    EMERALD("emerald", "Botanical Glass", R.drawable.img_wallpaper_emerald, IslandGreen)
}

@Immutable
data class DeviceTelemetry(
    val batteryPercent: Int = 85,
    val isCharging: Boolean = false,
    val pluggedSource: String = "Battery",
    val batteryTempC: Float = 31.2f,
    val storageUsedGb: Float = 24.5f,
    val storageTotalGb: Float = 64.0f,
    val ramUsedGb: Float = 3.2f,
    val ramTotalGb: Float = 8.0f
)


/** Everything that can live on the Today page. [base] widgets reuse the home-screen widget of the same name. */
enum class TodayWidgetType(
    val title: String,
    val subtitle: String,
    val defaultSpan: WidgetSpanSize,
    val base: WidgetType? = null
) {
    UP_NEXT("Up Next", "Your next events from the calendar", WidgetSpanSize.SMALL),
    TODO("To-Do", "A checklist you can tick off right here", WidgetSpanSize.SMALL),
    FAVORITES("Favorites", "Starred contacts, tap to call", WidgetSpanSize.MEDIUM),
    HEADLINES("Headlines", "Live top stories", WidgetSpanSize.LARGE),
    PHOTO("Photo", "Any picture you choose", WidgetSpanSize.SMALL),
    WEATHER("Weather", "Live conditions, hourly & 7-day forecast", WidgetSpanSize.SMALL, WidgetType.WEATHER),
    CALENDAR("Month", "Month view with today highlighted", WidgetSpanSize.SMALL, WidgetType.CALENDAR_MONTH),
    CLOCK("Clock & Date", "Live time and date", WidgetSpanSize.SMALL, WidgetType.CLOCK_CALENDAR),
    WORLD_CLOCKS("World Clock", "Four cities with live analog faces", WidgetSpanSize.MEDIUM, WidgetType.WORLD_CLOCKS),
    SUGGESTIONS("Suggestions", "Recent & suggested apps", WidgetSpanSize.MEDIUM, WidgetType.QUICK_APPS),
    NOTES("Notes", "Your latest notes with quick add", WidgetSpanSize.SMALL, WidgetType.NOTES),
    STOPWATCH("Stopwatch & Timer", "Start, lap and count down", WidgetSpanSize.SMALL, WidgetType.STOPWATCH_TIMER),
    CONTROLS("Controls", "Torch, Wi-Fi, Bluetooth, Camera & more", WidgetSpanSize.SMALL, WidgetType.QUICK_CONTROLS),
    NOW_PLAYING("Now Playing", "Current song with play and skip", WidgetSpanSize.SMALL, WidgetType.NOW_PLAYING),
    BATTERY("Battery & Storage", "Live power, storage & memory", WidgetSpanSize.SMALL, WidgetType.BATTERY_DEVICE),
    SOLAR("Solar Rhythm", "Daylight progress", WidgetSpanSize.SMALL, WidgetType.SOLAR_ARC)
}

@Immutable
data class TodayWidgetEntry(
    val id: String,
    val type: TodayWidgetType,
    val span: WidgetSpanSize
)

fun defaultTodayWidgets(): List<TodayWidgetEntry> = listOf(
    TodayWidgetEntry("d1", TodayWidgetType.WEATHER, WidgetSpanSize.SMALL),
    TodayWidgetEntry("d2", TodayWidgetType.UP_NEXT, WidgetSpanSize.SMALL),
    TodayWidgetEntry("d3", TodayWidgetType.TODO, WidgetSpanSize.MEDIUM),
    TodayWidgetEntry("d4", TodayWidgetType.SUGGESTIONS, WidgetSpanSize.MEDIUM),
    TodayWidgetEntry("d5", TodayWidgetType.HEADLINES, WidgetSpanSize.LARGE)
)
