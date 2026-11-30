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

enum class WidgetSpanSize(
    val label: String,
    val colSpan: Int,
    val rowSpan: Int
) {
    SPAN_1X2("1×2", colSpan = 2, rowSpan = 1),
    SPAN_2X2("2×2", colSpan = 2, rowSpan = 2),
    SPAN_2X3("2×3", colSpan = 2, rowSpan = 3);

    val cellCount: Int get() = colSpan * rowSpan

    fun nextSize(): WidgetSpanSize = when (this) {
        SPAN_1X2 -> SPAN_2X2
        SPAN_2X2 -> SPAN_2X3
        SPAN_2X3 -> SPAN_1X2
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
    CLOCK_CALENDAR("Clock & Date", "Live time and calendar card", WidgetSpanSize.SPAN_2X2),
    BATTERY_DEVICE("Battery & Storage", "Live power, storage & memory", WidgetSpanSize.SPAN_2X2),
    SOLAR_ARC("Solar Rhythm", "Daylight progress & time phase", WidgetSpanSize.SPAN_1X2),
    QUICK_APPS("Suggestions", "Recent & suggested launch grid", WidgetSpanSize.SPAN_2X3),
    CALENDAR_MONTH("Calendar", "Month view with today highlighted", WidgetSpanSize.SPAN_2X2),
    WEATHER("Weather", "Live conditions & hourly forecast", WidgetSpanSize.SPAN_2X2),
    WORLD_CLOCKS("World Clock", "Four cities with live analog faces", WidgetSpanSize.SPAN_1X2),
    STOPWATCH_TIMER("Stopwatch & Timer", "Start, lap and count down on Home", WidgetSpanSize.SPAN_2X2),
    QUICK_CONTROLS("Controls", "Torch, Wi-Fi, Bluetooth, Camera & more", WidgetSpanSize.SPAN_2X2),
    NOTES("Notes", "Your latest notes with quick add", WidgetSpanSize.SPAN_2X2),
    NOW_PLAYING("Now Playing", "Current song with play, skip & artwork", WidgetSpanSize.SPAN_2X2)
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
    UP_NEXT("Up Next", "Your next events from the calendar", WidgetSpanSize.SPAN_2X2),
    TODO("To-Do", "A checklist you can tick off right here", WidgetSpanSize.SPAN_2X2),
    FAVORITES("Favorites", "Starred contacts, tap to call", WidgetSpanSize.SPAN_1X2),
    HEADLINES("Headlines", "Live top stories", WidgetSpanSize.SPAN_2X2),
    PHOTO("Photo", "Any picture you choose", WidgetSpanSize.SPAN_2X2),
    WEATHER("Weather", "Live conditions & hourly forecast", WidgetSpanSize.SPAN_2X2, WidgetType.WEATHER),
    CALENDAR("Month", "Month view with today highlighted", WidgetSpanSize.SPAN_2X2, WidgetType.CALENDAR_MONTH),
    CLOCK("Clock & Date", "Live time and date", WidgetSpanSize.SPAN_2X2, WidgetType.CLOCK_CALENDAR),
    WORLD_CLOCKS("World Clock", "Four cities with live analog faces", WidgetSpanSize.SPAN_1X2, WidgetType.WORLD_CLOCKS),
    SUGGESTIONS("Suggestions", "Recent & suggested apps", WidgetSpanSize.SPAN_2X2, WidgetType.QUICK_APPS),
    NOTES("Notes", "Your latest notes with quick add", WidgetSpanSize.SPAN_2X2, WidgetType.NOTES),
    STOPWATCH("Stopwatch & Timer", "Start, lap and count down", WidgetSpanSize.SPAN_2X2, WidgetType.STOPWATCH_TIMER),
    CONTROLS("Controls", "Torch, Wi-Fi, Bluetooth, Camera & more", WidgetSpanSize.SPAN_2X2, WidgetType.QUICK_CONTROLS),
    NOW_PLAYING("Now Playing", "Current song with play and skip", WidgetSpanSize.SPAN_2X2, WidgetType.NOW_PLAYING),
    BATTERY("Battery & Storage", "Live power, storage & memory", WidgetSpanSize.SPAN_1X2, WidgetType.BATTERY_DEVICE),
    SOLAR("Solar Rhythm", "Daylight progress", WidgetSpanSize.SPAN_1X2, WidgetType.SOLAR_ARC)
}

@Immutable
data class TodayWidgetEntry(
    val id: String,
    val type: TodayWidgetType,
    val span: WidgetSpanSize
)

fun defaultTodayWidgets(): List<TodayWidgetEntry> = listOf(
    TodayWidgetEntry("d1", TodayWidgetType.UP_NEXT, WidgetSpanSize.SPAN_2X2),
    TodayWidgetEntry("d2", TodayWidgetType.WEATHER, WidgetSpanSize.SPAN_1X2),
    TodayWidgetEntry("d3", TodayWidgetType.TODO, WidgetSpanSize.SPAN_2X2),
    TodayWidgetEntry("d4", TodayWidgetType.SUGGESTIONS, WidgetSpanSize.SPAN_2X2),
    TodayWidgetEntry("d5", TodayWidgetType.HEADLINES, WidgetSpanSize.SPAN_2X2)
)
