package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.util.LruCache
import android.util.Size
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.model.InstalledApp
import com.example.search.QuickAction
import com.example.search.QuickActions
import com.example.search.QuickKind
import com.example.search.ResultType
import com.example.search.SearchAction
import com.example.search.SearchResult
import com.example.search.SmsOutcome
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// =============================================================================================
// State + callbacks shared by every Spotlight result
// =============================================================================================

/** Which result is being held (its quick-action panel is open), whether the message box is showing, and which sections are expanded. */
@Stable
/** Where Spotlight looks. ALL shows the usual top result + top groups; anything else shows only that group. */
enum class SearchScope(val key: String, val label: String) {
    ALL("all", "Everything"),
    APPS("apps", "Apps"),
    CONTACTS("contacts", "Contacts"),
    PHOTOS("photos", "Photos"),
    FILES("files", "Files"),
    CALENDAR("events", "Calendar"),
    SETTINGS("settings", "Settings"),
    PLAY("play", "Play Store"),
    WEB("web", "Web")
}

class SearchScopeState {
    var scope by mutableStateOf(SearchScope.ALL)
    var menuOpen by mutableStateOf(false)
}

class SearchPanelState {
    var heldId by mutableStateOf<String?>(null)
    var composing by mutableStateOf(false)
    val expanded = mutableStateMapOf<ResultType, Boolean>()
    /** which group tile is open (kept while typing); userClosed stops a lone group from re-opening itself */
    var selectedGroup by mutableStateOf<String?>(null)
    var userClosed by mutableStateOf(false)

    fun resetForQuery() {
        heldId = null
        composing = false
        expanded.clear()
    }

    fun selectGroup(key: String) {
        clearHold()
        if (selectedGroup == key) { selectedGroup = null; userClosed = true } else { selectedGroup = key; userClosed = false }
    }

    fun hold(id: String) {
        composing = false
        heldId = if (heldId == id) null else id
    }

    fun clearHold() {
        heldId = null
        composing = false
    }

    fun toggle(type: ResultType) {
        expanded[type] = expanded[type] != true
        clearHold()
    }
}

class SearchResultCallbacks(
    val onOpen: (SearchResult) -> Unit,
    val onQuick: (SearchResult, QuickKind) -> Unit,
    val onSendSms: (SearchResult, String) -> SmsOutcome,
    /** asks for the SMS permission; the lambda receives whether it was granted */
    val onRequestSmsPermission: (onResult: (Boolean) -> Unit) -> Unit,
    /** couldn't send directly: open the messaging app with the text filled in */
    val onSmsFallback: (SearchResult, String) -> Unit
)

// =============================================================================================
// Pictures
// =============================================================================================

private object SearchImages {
    private val cache = LruCache<String, Bitmap>(64)
    private val missing = java.util.Collections.synchronizedSet(HashSet<String>())

    suspend fun contactPhoto(context: Context, lookupUri: String): Bitmap? = load("c:$lookupUri") {
        ContactsContract.Contacts.openContactPhotoInputStream(context.contentResolver, Uri.parse(lookupUri), false)?.use {
            BitmapFactory.decodeStream(it)
        }
    }

    suspend fun fileThumb(context: Context, uri: String, mime: String?): Bitmap? = load("f:$uri") {
        val isMedia = mime != null && (mime.startsWith("image/") || mime.startsWith("video/") || mime.startsWith("audio/"))
        if (!isMedia) return@load null
        if (Build.VERSION.SDK_INT >= 29) {
            context.contentResolver.loadThumbnail(Uri.parse(uri), Size(192, 192), null)
        } else if (mime!!.startsWith("image/")) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 400) sample *= 2
            context.contentResolver.openInputStream(Uri.parse(uri))?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        } else null
    }

    private suspend fun load(key: String, block: () -> Bitmap?): Bitmap? {
        cache.get(key)?.let { return it }
        if (key in missing) return null
        val bmp = withContext(Dispatchers.IO) { try { block() } catch (_: Throwable) { null } }
        if (bmp != null) cache.put(key, bmp) else missing.add(key)
        return bmp
    }
}

private val avatarPalette = listOf(
    Color(0xFF8E8E93) to Color(0xFF636366),
    Color(0xFF5E5CE6) to Color(0xFF3634A3),
    Color(0xFF0A84FF) to Color(0xFF0060C7),
    Color(0xFF30B0C7) to Color(0xFF1C7C91),
    Color(0xFF34C759) to Color(0xFF248A3D),
    Color(0xFFFF9F0A) to Color(0xFFC77700),
    Color(0xFFFF453A) to Color(0xFFC4291F),
    Color(0xFFBF5AF2) to Color(0xFF8944AB)
)

private fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
    }
}

/** Round contact picture; their photo when they have one, otherwise coloured initials. */
@Composable
internal fun ContactAvatar(name: String, lookupUri: String?, size: Dp) {
    val ctx = LocalContext.current
    val photo by produceState<ImageBitmap?>(null, lookupUri) {
        value = if (lookupUri == null) null else SearchImages.contactPhoto(ctx, lookupUri)?.asImageBitmap()
    }
    val (c1, c2) = avatarPalette[(name.hashCode() and Int.MAX_VALUE) % avatarPalette.size]
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(c1, c2))),
        contentAlignment = Alignment.Center
    ) {
        val p = photo
        if (p != null) {
            Image(bitmap = p, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text(
                text = initialsOf(name),
                color = Color.White,
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun settingIcon(id: String): Pair<ImageVector, Color> = when (id) {
    "wifi" -> Icons.Rounded.Wifi to Color(0xFF0A84FF)
    "bluetooth" -> Icons.Rounded.Bluetooth to Color(0xFF0A84FF)
    "airplane" -> Icons.Rounded.AirplanemodeActive to Color(0xFFFF9F0A)
    "mobile_data" -> Icons.Rounded.SignalCellularAlt to Color(0xFF34C759)
    "data_usage" -> Icons.Rounded.DataUsage to Color(0xFF34C759)
    "hotspot" -> Icons.Rounded.WifiTethering to Color(0xFF34C759)
    "vpn" -> Icons.Rounded.Key to Color(0xFF0A84FF)
    "nfc" -> Icons.Rounded.Nfc to Color(0xFF8E8E93)
    "cast" -> Icons.Rounded.Cast to Color(0xFF0A84FF)
    "display", "wallpaper" -> (if (id == "display") Icons.Rounded.BrightnessMedium else Icons.Rounded.Wallpaper) to Color(0xFF5E5CE6)
    "sound" -> Icons.Rounded.VolumeUp to Color(0xFFFF453A)
    "dnd" -> Icons.Rounded.DoNotDisturbOn to Color(0xFF5E5CE6)
    "notifications" -> Icons.Rounded.Notifications to Color(0xFFFF453A)
    "battery", "battery_saver" -> Icons.Rounded.BatteryFull to Color(0xFF34C759)
    "storage", "memory_card" -> (if (id == "storage") Icons.Rounded.Storage else Icons.Rounded.SdCard) to Color(0xFF8E8E93)
    "apps", "default_apps" -> Icons.Rounded.Apps to Color(0xFF0A84FF)
    "location" -> Icons.Rounded.LocationOn to Color(0xFF0A84FF)
    "security" -> Icons.Rounded.Lock to Color(0xFF8E8E93)
    "privacy" -> Icons.Rounded.PrivacyTip to Color(0xFF0A84FF)
    "accounts" -> Icons.Rounded.AccountCircle to Color(0xFF0A84FF)
    "accessibility" -> Icons.Rounded.Accessibility to Color(0xFF0A84FF)
    "language" -> Icons.Rounded.Language to Color(0xFF0A84FF)
    "keyboard" -> Icons.Rounded.Keyboard to Color(0xFF8E8E93)
    "date_time" -> Icons.Rounded.Schedule to Color(0xFFFF9F0A)
    "about" -> Icons.Rounded.Info to Color(0xFF8E8E93)
    "update" -> Icons.Rounded.SystemUpdate to Color(0xFF8E8E93)
    "developer" -> Icons.Rounded.Code to Color(0xFF8E8E93)
    "print" -> Icons.Rounded.Description to Color(0xFF8E8E93)
    "nearby" -> Icons.Rounded.NearMe to Color(0xFF0A84FF)
    "digital_wellbeing" -> Icons.Rounded.Timer to Color(0xFF34C759)
    "autofill" -> Icons.Rounded.Key to Color(0xFF8E8E93)
    "assistant" -> Icons.Rounded.Mic to Color(0xFF5E5CE6)
    "home" -> Icons.Rounded.Home to Color(0xFF0A84FF)
    else -> Icons.Rounded.Settings to Color(0xFF8E8E93)
}

private fun extensionBadge(name: String): Pair<String, Color> {
    return when (val ext = name.substringAfterLast('.', "").lowercase()) {
        "pdf" -> "PDF" to Color(0xFFFF453A)
        "doc", "docx", "odt", "rtf" -> "DOC" to Color(0xFF0A84FF)
        "xls", "xlsx", "ods", "csv" -> "XLS" to Color(0xFF34C759)
        "ppt", "pptx", "odp" -> "PPT" to Color(0xFFFF9F0A)
        "txt", "md", "log", "json" -> "TXT" to Color(0xFF8E8E93)
        "zip", "rar", "7z" -> "ZIP" to Color(0xFF8E8E93)
        "apk" -> "APK" to Color(0xFF34C759)
        "epub" -> "BOOK" to Color(0xFFFF9F0A)
        "mp3", "m4a", "wav", "flac", "ogg", "aac" -> "♪" to Color(0xFFFF375F)
        "mp4", "mov", "mkv", "webm" -> "▶" to Color(0xFFBF5AF2)
        "" -> "FILE" to Color(0xFF8E8E93)
        else -> ext.take(4).uppercase() to Color(0xFF8E8E93)
    }
}

@Composable
private fun appIconFor(app: InstalledApp?): ImageBitmap? = remember(app?.appKey, app?.fittedIcon) {
    app?.fittedIcon ?: runCatching { app?.icon?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
}

@Composable
private fun GlyphBadge(icon: ImageVector, tint: Color, size: Dp, corner: Dp = size * 0.26f) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(corner)).background(tint.copy(alpha = 0.9f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.55f))
    }
}

/** The picture for one result: photo, app icon, file thumbnail, date badge, or a distinct glyph. */
@Composable
internal fun ResultPicture(result: SearchResult, apps: Map<String, InstalledApp>, size: Dp = 40.dp) {
    val corner = size * 0.26f
    when (result.type) {
        ResultType.CONTACT -> ContactAvatar(result.title, (result.action as? SearchAction.OpenUri)?.uri, size)

        ResultType.SHORTCUT -> {
            val pkg = (result.action as? SearchAction.LaunchShortcut)?.packageName
            val icon = appIconFor(apps[pkg])
            if (icon != null) {
                Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(size).clip(RoundedCornerShape(corner)))
            } else GlyphBadge(Icons.Rounded.Bolt, Color(0xFFFF9F0A), size)
        }

        ResultType.APP -> {
            val key = (result.action as? SearchAction.LaunchApp)?.appKey
            val icon = appIconFor(apps[key?.substringBefore('/')])
            if (icon != null) {
                Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(size).clip(RoundedCornerShape(corner)))
            } else GlyphBadge(Icons.Rounded.Apps, Color(0xFF0A84FF), size)
        }

        ResultType.SETTING -> {
            val (icon, tint) = settingIcon(result.id.removePrefix("setting:"))
            GlyphBadge(icon, tint, size)
        }

        ResultType.EVENT -> DateBadge(QuickActions.eventStart(result), size)

        ResultType.FILE, ResultType.SCREENSHOT, ResultType.PHOTO -> {
            val ctx = LocalContext.current
            val uriAction = result.action as? SearchAction.OpenUri
            val thumb by produceState<ImageBitmap?>(null, uriAction?.uri) {
                value = if (uriAction == null) null else SearchImages.fileThumb(ctx, uriAction.uri, uriAction.mime)?.asImageBitmap()
            }
            val t = thumb
            if (t != null) {
                Image(
                    bitmap = t, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(size).clip(RoundedCornerShape(corner))
                )
            } else if (result.type == ResultType.SCREENSHOT || result.type == ResultType.PHOTO) {
                GlyphBadge(Icons.Rounded.Image, if (result.type == ResultType.PHOTO) Color(0xFFFF9F0A) else Color(0xFFBF5AF2), size)
            } else {
                val (label, tint) = extensionBadge(result.title)
                Box(
                    modifier = Modifier.size(size).clip(RoundedCornerShape(corner)).background(tint.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = Color.White, fontSize = (size.value * 0.27f).sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        ResultType.BANG -> {
            val letter = result.title.removePrefix("Search ").removePrefix("Open ").take(1).uppercase().ifEmpty { "!" }
            val (c1, _) = avatarPalette[(result.title.hashCode() and Int.MAX_VALUE) % avatarPalette.size]
            Box(
                modifier = Modifier.size(size).clip(RoundedCornerShape(corner)).background(c1),
                contentAlignment = Alignment.Center
            ) { Text(letter, color = Color.White, fontSize = (size.value * 0.45f).sp, fontWeight = FontWeight.Bold) }
        }

        ResultType.WEB -> GlyphBadge(Icons.Rounded.Search, Color(0xFF64D2FF), size)

        ResultType.INSTANT -> GlyphBadge(
            when (result.badge) {
                "url" -> Icons.Rounded.Link
                "phone" -> Icons.Rounded.Call
                else -> Icons.Rounded.Calculate
            },
            Color(0xFF34C759), size
        )
    }
}

@Composable
private fun DateBadge(startMillis: Long, size: Dp) {
    val month = remember(startMillis) { SimpleDateFormat("MMM", Locale.getDefault()).format(Date(startMillis)).uppercase() }
    val day = remember(startMillis) { Calendar.getInstance().apply { timeInMillis = startMillis }.get(Calendar.DAY_OF_MONTH).toString() }
    Column(
        modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.26f)).background(Color.White),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (startMillis <= 0L) {
            Icon(Icons.Rounded.Event, contentDescription = null, tint = Color(0xFFFF453A), modifier = Modifier.size(size * 0.55f))
        } else {
            Text(month, color = Color(0xFFFF453A), fontSize = (size.value * 0.22f).sp, fontWeight = FontWeight.Bold, lineHeight = (size.value * 0.24f).sp)
            Text(day, color = Color(0xFF1C1C1E), fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.SemiBold, lineHeight = (size.value * 0.44f).sp)
        }
    }
}

// =============================================================================================
// Quick-action panel (the slide-down with three buttons that opens when a result is held)
// =============================================================================================

private fun iconFor(kind: QuickKind): ImageVector = when (kind) {
    QuickKind.CALL -> Icons.Rounded.Call
    QuickKind.MESSAGE -> Icons.Rounded.Sms
    QuickKind.CHAT -> Icons.Rounded.Chat
    QuickKind.OPEN -> Icons.Rounded.OpenInNew
    QuickKind.SHARE -> Icons.Rounded.Share
    QuickKind.COPY -> Icons.Rounded.ContentCopy
    QuickKind.NAVIGATE -> Icons.Rounded.NearMe
    QuickKind.INFO -> Icons.Rounded.Info
    QuickKind.UNINSTALL -> Icons.Rounded.Delete
    QuickKind.GOOGLE_PHOTOS -> Icons.Rounded.Image
}

@Composable
private fun QuickButton(action: QuickAction, modifier: Modifier, onClick: () -> Unit) {
    val destructive = action.kind == QuickKind.UNINSTALL
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.13f))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            iconFor(action.kind), contentDescription = null,
            tint = if (destructive) Color(0xFFFF6961) else Color.White,
            modifier = Modifier.size(22.dp)
        )
        Text(
            action.label,
            color = if (destructive) Color(0xFFFF6961) else Color.White.copy(alpha = 0.9f),
            fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun QuickPanel(result: SearchResult, panel: SearchPanelState, cb: SearchResultCallbacks, headline: String? = null) {
    val actions = remember(result.id, result.extra) { QuickActions.forResult(result) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 2.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (headline != null) {
            Text(
                headline,
                color = Color.White.copy(alpha = 0.7f), fontSize = 12.5.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
        if (panel.composing && result.type == ResultType.CONTACT) {
            MessageComposer(result, panel, cb)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                actions.forEach { a ->
                    QuickButton(a, Modifier.weight(1f)) {
                        if (a.kind == QuickKind.MESSAGE) {
                            panel.composing = true
                        } else {
                            cb.onQuick(result, a.kind)
                            panel.clearHold()
                        }
                    }
                }
            }
        }
    }
}

/** Type a text and send it from Spotlight; you stay where you were. */
@Composable
private fun MessageComposer(result: SearchResult, panel: SearchPanelState, cb: SearchResultCallbacks) {
    var text by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val firstName = result.title.trim().substringBefore(' ')

    fun send() {
        val msg = text.trim()
        if (msg.isEmpty()) return
        when (cb.onSendSms(result, msg)) {
            SmsOutcome.SENT -> panel.clearHold()
            SmsOutcome.NEEDS_PERMISSION -> cb.onRequestSmsPermission { granted ->
                if (granted) {
                    if (cb.onSendSms(result, msg) == SmsOutcome.SENT) panel.clearHold()
                } else {
                    cb.onSmsFallback(result, msg)
                    panel.clearHold()
                }
            }
            SmsOutcome.FAILED -> panel.clearHold() // the view model already opened the messaging app with the text
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.13f)).clickable { panel.composing = false },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Close, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(18.dp)) }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.15f))
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            if (text.isEmpty()) {
                Text("Message $firstName", color = Color.White.copy(alpha = 0.45f), fontSize = 15.sp)
            }
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                cursorBrush = SolidColor(Color.White),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus)
            )
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (text.isBlank()) Color.White.copy(alpha = 0.2f) else Color(0xFF0A84FF))
                .clickable(enabled = text.isNotBlank()) { send() },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(20.dp)) }
    }
}

// =============================================================================================
// Result lists
// =============================================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ResultRow(
    result: SearchResult,
    apps: Map<String, InstalledApp>,
    panel: SearchPanelState,
    cb: SearchResultCallbacks,
    subtitle: String,
    big: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val held = panel.heldId == result.id
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { cb.onOpen(result) },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        panel.hold(result.id)
                    }
                )
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ResultPicture(result, apps, if (big) 54.dp else 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    result.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = if (big) 19.sp else 15.sp, fontWeight = if (big) FontWeight.SemiBold else FontWeight.Normal),
                    color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = Color.White.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null,
                tint = Color.White.copy(alpha = 0.45f), modifier = Modifier.size(14.dp)
            )
        }
        AnimatedVisibility(
            visible = held,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            QuickPanel(result, panel, cb)
        }
    }
}

@Composable
private fun MoreRow(expanded: Boolean, hidden: Int, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (expanded) "Show less" else "$hidden more",
            color = Color.White.copy(alpha = 0.72f), fontSize = 13.5.sp, fontWeight = FontWeight.Medium
        )
        Icon(
            if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(20.dp)
        )
    }
}

private fun subtitleOf(r: SearchResult): String =
    if (r.badge == "related") (if (r.subtitle.isBlank()) "Related" else "Related • ${r.subtitle}") else r.subtitle

private const val COLLAPSED_COUNT = 3

private val photoIntentWords = setOf("photo", "photos", "picture", "pictures", "pic", "pics", "image", "images", "selfie", "selfies")

private fun looksLikePhotoQuery(q: String): Boolean = q.lowercase().split(Regex("\\s+")).any { it in photoIntentWords }

/** Things only the old (pre-engine) Spotlight knew about: Keep notes, the Files shortcut, document scanning, web search. */
class LegacySearchData(
    val keepNotes: List<com.example.model.KeepNoteItem>,
    val showKeepActions: Boolean,
    val files: List<com.example.model.DeviceFileItem>,
    val showFilesActions: Boolean,
    val showScan: Boolean,
    val onSearchKeepNotes: (String) -> Unit,
    val onCreateKeepNote: (String) -> Unit,
    val onOpenFile: (com.example.model.DeviceFileItem?) -> Unit,
    val onScanDocument: () -> Unit,
    val onSearchWeb: (String) -> Unit
)

private class GroupDef(
    val key: String,
    val label: String,
    val count: Int,
    val picture: @Composable () -> Unit,
    val content: @Composable () -> Unit
)

@Composable
private fun GlassCard(corner: Dp = 24.dp, content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = {})) {
        QweaLiquidGlassBackground(shape = RoundedCornerShape(corner), highContrast = false, useModalBackdrop = true)
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { content() }
    }
}

@Composable
private fun HeldPanel(held: SearchResult?, panel: SearchPanelState, cb: SearchResultCallbacks, headline: String?) {
    if (held == null) return
    val transition = remember(held.id) { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(visibleState = transition, enter = expandVertically() + fadeIn()) {
        QuickPanel(held, panel, cb, headline = headline)
    }
}

@Composable
private fun GroupTile(group: GroupDef, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val rotation by androidx.compose.animation.core.animateFloatAsState(if (selected) 180f else 0f, label = "groupChevron")
    val shape = RoundedCornerShape(20.dp)
    Box(modifier = modifier.clip(shape).clickable(onClick = onClick)) {
        QweaLiquidGlassBackground(shape = shape, highContrast = false, useModalBackdrop = true)
        if (selected) {
            Box(modifier = Modifier.matchParentSize().background(Color.White.copy(alpha = 0.13f), shape).border(1.dp, Color.White.copy(alpha = 0.38f), shape))
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 11.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) { group.picture() }
            Text(group.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(
                if (group.count > 0) "${group.count}" else " ",
                color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, lineHeight = 12.sp
            )
            Icon(
                Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rotation }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InstantCard(instant: List<SearchResult>, panel: SearchPanelState, cb: SearchResultCallbacks) {
    val haptic = LocalHapticFeedback.current
    GlassCard {
        instant.forEachIndexed { idx, r ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { cb.onOpen(r) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                panel.hold(r.id)
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            r.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 30.sp, fontWeight = FontWeight.SemiBold),
                            color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                r.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                                color = Color.White.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                when (r.badge) { "url" -> "Open"; "phone" -> "Call"; else -> "Tap to copy" },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = Color.White.copy(alpha = 0.42f)
                            )
                        }
                    }
                    ResultPicture(r, emptyMap(), 38.dp)
                }
                AnimatedVisibility(visible = panel.heldId == r.id, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    QuickPanel(r, panel, cb)
                }
            }
            if (idx < instant.lastIndex) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))
            }
        }
    }
}

@Composable
private fun PhotoThumb(result: SearchResult, modifier: Modifier) {
    val ctx = LocalContext.current
    val uriAction = result.action as? SearchAction.OpenUri
    val thumb by produceState<ImageBitmap?>(null, uriAction?.uri) {
        value = if (uriAction == null) null else SearchImages.fileThumb(ctx, uriAction.uri, uriAction.mime ?: "image/*")?.asImageBitmap()
    }
    Box(modifier = modifier.background(Color.White.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
        val t = thumb
        if (t != null) {
            Image(bitmap = t, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Rounded.Image, contentDescription = null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(24.dp))
        }
    }
}

private const val ROWS_COLLAPSED = 4
private const val GRID_COLLAPSED = 8

/** Rows with "N more" under them; used by every group that is a plain list. */
@Composable
private fun RowsContent(
    type: ResultType,
    rows: List<SearchResult>,
    apps: Map<String, InstalledApp>,
    panel: SearchPanelState,
    cb: SearchResultCallbacks,
    leading: @Composable () -> Unit = {},
    extra: @Composable () -> Unit = {}
) {
    val expanded = panel.expanded[type] == true
    val shown = if (expanded) rows else rows.take(ROWS_COLLAPSED)
    leading()
    shown.forEachIndexed { idx, r ->
        ResultRow(r, apps, panel, cb, subtitleOf(r))
        if (idx < shown.lastIndex || rows.size > ROWS_COLLAPSED) {
            HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp, modifier = Modifier.padding(start = 66.dp))
        }
    }
    if (rows.size > ROWS_COLLAPSED) MoreRow(expanded, rows.size - ROWS_COLLAPSED) { panel.toggle(type) }
    extra()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppsContent(
    rows: List<SearchResult>,
    appsByKey: Map<String, InstalledApp>,
    panel: SearchPanelState,
    cb: SearchResultCallbacks
) {
    val expanded = panel.expanded[ResultType.APP] == true
    val shown = if (expanded) rows else rows.take(GRID_COLLAPSED)
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        shown.chunked(4).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
                rowItems.forEachIndexed { idx, r ->
                    val app = (r.action as? SearchAction.LaunchApp)?.appKey?.let { appsByKey[it] }
                    if (app != null) {
                        AppShortcutTile(
                            app = app, index = idx, isJiggleMode = false, iconSize = 58.dp,
                            onClick = { cb.onOpen(r) },
                            onLongClick = { if (!app.isInternalLauncherApp) panel.hold(r.id) }
                        )
                    } else {
                        Spacer(Modifier.size(58.dp))
                    }
                }
                repeat((4 - rowItems.size).coerceAtLeast(0)) { Spacer(Modifier.size(58.dp)) }
            }
        }
    }
    HeldPanel(rows.firstOrNull { it.id == panel.heldId }, panel, cb, rows.firstOrNull { it.id == panel.heldId }?.title)
    if (rows.size > GRID_COLLAPSED) MoreRow(expanded, rows.size - GRID_COLLAPSED) { panel.toggle(ResultType.APP) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactsContent(rows: List<SearchResult>, panel: SearchPanelState, cb: SearchResultCallbacks) {
    val haptic = LocalHapticFeedback.current
    val held = rows.firstOrNull { it.id == panel.heldId }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.take(12).chunked(4).forEach { rowCells ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
                rowCells.forEach { c ->
                    val isHeld = panel.heldId == c.id
                    Column(
                        modifier = Modifier
                            .width(72.dp)
                            .combinedClickable(
                                onClick = { cb.onOpen(c) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    panel.hold(c.id)
                                }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier.then(
                                if (isHeld) Modifier.background(Color.White.copy(alpha = 0.22f), CircleShape).padding(3.dp) else Modifier
                            )
                        ) { ContactAvatar(c.title, (c.action as? SearchAction.OpenUri)?.uri, if (isHeld) 50.dp else 56.dp) }
                        Text(
                            c.title.trim().substringBefore(' '),
                            color = Color.White, fontSize = 12.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                        )
                    }
                }
                repeat(4 - rowCells.size) { Spacer(Modifier.width(72.dp)) }
            }
        }
    }
    HeldPanel(held, panel, cb, held?.let { it.title + (it.extra?.let { n -> " \u2022 $n" } ?: "") })
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotosContent(photos: List<SearchResult>, query: String, panel: SearchPanelState, cb: SearchResultCallbacks) {
    val haptic = LocalHapticFeedback.current
    val expanded = panel.expanded[ResultType.PHOTO] == true
    val shown = if (expanded) photos else photos.take(GRID_COLLAPSED)
    val held = photos.firstOrNull { it.id == panel.heldId }
    val q = query.trim()
    val googleLink = remember(q) {
        SearchResult(
            id = "gphotos:$q", type = ResultType.PHOTO, title = "Search Google Photos", subtitle = "",
            action = SearchAction.WebUrl("https://photos.google.com/search/" + URLEncoder.encode(q, "UTF-8").replace("+", "%20")),
            score = 0f
        )
    }
    val shape = RoundedCornerShape(14.dp)
    if (photos.isNotEmpty()) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            shown.chunked(4).forEach { rowCells ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowCells.forEach { c ->
                        val isHeld = panel.heldId == c.id
                        PhotoThumb(
                            c,
                            Modifier
                                .weight(1f).aspectRatio(1f).clip(shape)
                                .then(if (isHeld) Modifier.border(2.dp, Color.White, shape) else Modifier)
                                .combinedClickable(
                                    onClick = { cb.onOpen(c) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        panel.hold(c.id)
                                    }
                                )
                        )
                    }
                    repeat(4 - rowCells.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        HeldPanel(held, panel, cb, held?.let { it.title + " \u2022 " + it.subtitle })
        if (photos.size > GRID_COLLAPSED) MoreRow(expanded, photos.size - GRID_COLLAPSED) { panel.toggle(ResultType.PHOTO) }
        HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp)
    }
    if (q.length >= 2) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { cb.onOpen(googleLink) }.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlyphBadge(Icons.Rounded.Image, Color(0xFFFF9F0A), 34.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text("Search Google Photos", style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp), color = Color.White)
                Text(
                    "\u201C$q\u201D in the Photos app",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = Color.White.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = Color.White.copy(alpha = 0.45f), modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun PlainActionRow(icon: ImageVector, tint: Color, title: String, subtitle: String, onClick: () -> Unit) {
    SpotlightResultItemRow(icon = icon, iconBg = tint, title = title, subtitle = subtitle, trailingIcon = Icons.AutoMirrored.Rounded.ArrowForwardIos, onClick = onClick)
}

/**
 * The whole Spotlight answer for a typed query: ONE top result, then a compact row of group tiles (only the groups that apply).
 * Tap a tile to drop its results open underneath; its chevron flips to point up.
 */
@Composable
internal fun SearchGroupsUi(
    results: List<SearchResult>,
    query: String,
    appsByKey: Map<String, InstalledApp>,
    appsByPackage: Map<String, InstalledApp>,
    panel: SearchPanelState,
    cb: SearchResultCallbacks,
    legacy: LegacySearchData,
    scope: SearchScope = SearchScope.ALL
) {
    val q = query.trim()
    val instants = results.filter { it.type == ResultType.INSTANT }
    val topHit = if (instants.isEmpty()) results.firstOrNull { it.type != ResultType.WEB && it.id != "app:none" } else null
    val rest = results.filter { it.type != ResultType.INSTANT && it.id != topHit?.id }
    val byType = rest.groupBy { it.type }
    val webRows = byType[ResultType.BANG].orEmpty() + byType[ResultType.WEB].orEmpty()
    val engineFiles = byType[ResultType.FILE].orEmpty()
    val photoRows = byType[ResultType.PHOTO].orEmpty()
    val photoIntent = looksLikePhotoQuery(q)

    val groups = ArrayList<GroupDef>()

    byType[ResultType.APP]?.takeIf { it.isNotEmpty() }?.let { rows ->
        groups.add(GroupDef("apps", "Apps", rows.size, { ResultPicture(rows.first(), appsByPackage, 36.dp) }) {
            AppsContent(rows, appsByKey, panel, cb)
        })
    }
    byType[ResultType.CONTACT]?.takeIf { it.isNotEmpty() }?.let { rows ->
        groups.add(GroupDef("contacts", "Contacts", rows.size, { ResultPicture(rows.first(), appsByPackage, 36.dp) }) {
            ContactsContent(rows, panel, cb)
        })
    }
    if (photoRows.isNotEmpty() || photoIntent || scope == SearchScope.PHOTOS) {
        groups.add(GroupDef(
            "photos", "Photos", photoRows.size,
            { if (photoRows.isNotEmpty()) ResultPicture(photoRows.first(), appsByPackage, 36.dp) else GlyphBadge(Icons.Rounded.Image, Color(0xFFFF9F0A), 36.dp) }
        ) { PhotosContent(photoRows, q, panel, cb) })
    }
    byType[ResultType.SHORTCUT]?.takeIf { it.isNotEmpty() }?.let { rows ->
        groups.add(GroupDef("shortcuts", "Shortcuts", rows.size, { ResultPicture(rows.first(), appsByPackage, 36.dp) }) {
            RowsContent(ResultType.SHORTCUT, rows, appsByPackage, panel, cb)
        })
    }
    val legacyFiles = if (engineFiles.isEmpty()) legacy.files else emptyList()
    if (engineFiles.isNotEmpty() || legacyFiles.isNotEmpty() || legacy.showFilesActions || legacy.showScan) {
        groups.add(GroupDef(
            "files", "Files", engineFiles.size + legacyFiles.size,
            { if (engineFiles.isNotEmpty()) ResultPicture(engineFiles.first(), appsByPackage, 36.dp) else GlyphBadge(Icons.Rounded.Folder, Color(0xFF38BDF8), 36.dp) }
        ) {
            RowsContent(
                ResultType.FILE, engineFiles, appsByPackage, panel, cb,
                leading = {
                    if (legacy.showScan) {
                        PlainActionRow(Icons.Rounded.CropFree, Color(0xFF38BDF8), "Scan Document", "Open the document scanner", legacy.onScanDocument)
                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp, modifier = Modifier.padding(start = 66.dp))
                    }
                },
                extra = {
                    legacyFiles.forEach { f ->
                        PlainActionRow(Icons.Rounded.Description, Color(0xFF38BDF8), f.name, "${f.folderLabel} \u2022 ${f.sizeLabel}") { legacy.onOpenFile(f) }
                    }
                    if (legacy.showFilesActions) {
                        PlainActionRow(Icons.Rounded.Folder, Color(0xFF0284C7), "Browse Files", "Open the system Files app") { legacy.onOpenFile(null) }
                    }
                }
            )
        })
    }
    byType[ResultType.SCREENSHOT]?.takeIf { it.isNotEmpty() }?.let { rows ->
        groups.add(GroupDef("screenshots", "Screenshots", rows.size, { ResultPicture(rows.first(), appsByPackage, 36.dp) }) {
            RowsContent(ResultType.SCREENSHOT, rows, appsByPackage, panel, cb)
        })
    }
    byType[ResultType.EVENT]?.takeIf { it.isNotEmpty() }?.let { rows ->
        groups.add(GroupDef("events", "Calendar", rows.size, { ResultPicture(rows.first(), appsByPackage, 36.dp) }) {
            RowsContent(ResultType.EVENT, rows, appsByPackage, panel, cb)
        })
    }
    byType[ResultType.SETTING]?.takeIf { it.isNotEmpty() }?.let { rows ->
        groups.add(GroupDef("settings", "Settings", rows.size, { ResultPicture(rows.first(), appsByPackage, 36.dp) }) {
            RowsContent(ResultType.SETTING, rows, appsByPackage, panel, cb)
        })
    }
    if (legacy.keepNotes.isNotEmpty() || legacy.showKeepActions) {
        groups.add(GroupDef("notes", "Notes", legacy.keepNotes.size, { GlyphBadge(Icons.Rounded.Lightbulb, Color(0xFFF59E0B), 36.dp) }) {
            legacy.keepNotes.take(4).forEach { note ->
                PlainActionRow(Icons.Rounded.Lightbulb, Color(0xFFF59E0B), note.title, "${note.content} \u2022 ${note.updatedLabel}") {
                    legacy.onSearchKeepNotes(q.ifBlank { note.title })
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
            }
            if (legacy.showKeepActions) {
                PlainActionRow(Icons.Rounded.Search, Color(0xFFFF9F0A), "Search \u201C$q\u201D in Keep Notes", "Open Google Keep search") { legacy.onSearchKeepNotes(q) }
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                PlainActionRow(Icons.AutoMirrored.Rounded.NoteAdd, Color(0xFF10B981), "Save \u201C$q\u201D to Keep Notes", "Create a note and open Keep") { legacy.onCreateKeepNote(q) }
            }
        })
    }
    // the web is always an option, so this tile always exists
    groups.add(GroupDef("web", "Web", webRows.size, { GlyphBadge(Icons.Rounded.Language, Color(0xFF0A84FF), 36.dp) }) {
        RowsContent(
            ResultType.WEB, webRows, appsByPackage, panel, cb,
            leading = {
                PlainActionRow(Icons.Rounded.Language, Color(0xFF0A84FF), "Search the web for \u201C$q\u201D", "Opens in your default browser") { legacy.onSearchWeb(q) }
                if (webRows.isNotEmpty()) HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp, modifier = Modifier.padding(start = 66.dp))
            }
        )
    })

    // Play Store: search apps/games there. Floats up when the query reads like "get me an app" or nothing installed matched.
    val playLink = { extra: String ->
        SearchResult(
            id = "play:$extra:$q", type = ResultType.WEB, title = "Google Play", subtitle = "",
            action = SearchAction.WebUrl("https://play.google.com/store/search?q=" + URLEncoder.encode(q, "UTF-8").replace("+", "%20") + extra),
            score = 0f
        )
    }
    groups.add(GroupDef("play", "Play Store", 0, { GlyphBadge(Icons.Rounded.PlayArrow, Color(0xFF30D158), 36.dp) }) {
        PlainActionRow(Icons.Rounded.PlayArrow, Color(0xFF30D158), "Search apps for \u201C$q\u201D", "Opens in the Play Store") { cb.onOpen(playLink("&c=apps")) }
        HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
        PlainActionRow(Icons.Rounded.Search, Color(0xFF0A84FF), "Search all of Google Play", "Apps, games, books and movies") { cb.onOpen(playLink("")) }
    })

    // Only the three groups that matter most are shown; everything else stays out of the way.
    fun best(rows: List<SearchResult>?) = rows?.maxOfOrNull { it.score } ?: 0f
    val appIntent = q.lowercase().split(Regex("\\s+")).any { it in setOf("app", "apps", "download", "install", "game", "games", "playstore") }
    val rank = mapOf(
        "apps" to best(byType[ResultType.APP]),
        "contacts" to best(byType[ResultType.CONTACT]),
        "photos" to if (photoIntent) 10f else best(photoRows),
        "shortcuts" to best(byType[ResultType.SHORTCUT]),
        "files" to if (engineFiles.isNotEmpty()) best(engineFiles) else if (legacyFiles.isNotEmpty()) 0.2f else 0.03f,
        "screenshots" to best(byType[ResultType.SCREENSHOT]),
        "events" to best(byType[ResultType.EVENT]),
        "settings" to best(byType[ResultType.SETTING]),
        "notes" to if (legacy.keepNotes.isNotEmpty()) 0.3f else 0.03f,
        "web" to if (webRows.isNotEmpty()) 0.1f else 0.04f,
        "play" to if (appIntent) 9f else if (byType[ResultType.APP].isNullOrEmpty()) 0.08f else 0.02f
    )
    if (scope != SearchScope.ALL) {
        val only = groups.firstOrNull { it.key == scope.key }
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Searching in ${scope.label}",
                color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 6.dp)
            )
            GlassCard {
                if (only != null) {
                    only.content()
                } else {
                    Text(
                        "Nothing found in ${scope.label}",
                        color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth().padding(18.dp), textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }
    val shownGroups = groups.sortedByDescending { rank[it.key] ?: 0f }.take(3)
    groups.clear()
    groups.addAll(shownGroups)

    val effective = panel.selectedGroup?.takeIf { key -> groups.any { it.key == key } }
        ?: if (groups.size == 1 && !panel.userClosed) groups[0].key else null

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (instants.isNotEmpty()) {
            InstantCard(instants, panel, cb)
        } else if (topHit != null) {
            GlassCard { ResultRow(topHit, appsByPackage, panel, cb, subtitleOf(topHit), big = true) }
        }

        groups.chunked(3).forEachIndexed { rowIndex, rowGroups ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowGroups.forEach { g ->
                    GroupTile(g, selected = g.key == effective, onClick = { panel.selectGroup(g.key) }, modifier = Modifier.weight(1f))
                }
                repeat(3 - rowGroups.size) { Spacer(Modifier.weight(1f)) }
            }
            val openInRow = rowGroups.firstOrNull { it.key == effective }
            var lastKey by remember(rowIndex) { mutableStateOf<String?>(null) }
            androidx.compose.runtime.SideEffect { if (openInRow != null) lastKey = openInRow.key }
            val display = openInRow ?: rowGroups.firstOrNull { it.key == lastKey }
            AnimatedVisibility(
                visible = openInRow != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                if (display != null) GlassCard { display.content() }
            }
        }
    }
}


/** Shown on the empty Spotlight screen until the user lets search read contacts, files and calendar. */
fun LazyListScope.searchAccessPrompt(visible: Boolean, onAllow: () -> Unit) {
    if (!visible) return
    item(key = "engine_access") {
        SpotlightSectionCard(title = "Search more") {
            SpotlightResultItemRow(
                icon = Icons.Rounded.Public,
                iconBg = Color(0xFF0A84FF),
                title = "Search contacts, files & calendar",
                subtitle = "Tap to allow on-device search. Nothing leaves your phone.",
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                onClick = onAllow
            )
        }
    }
}
