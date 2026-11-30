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
class SearchPanelState {
    var heldId by mutableStateOf<String?>(null)
    var composing by mutableStateOf(false)
    val expanded = mutableStateMapOf<ResultType, Boolean>()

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
    subtitle: String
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
            ResultPicture(result, apps, 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    result.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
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

/** Calculator answers, conversions, links and phone numbers: shown first, big; hold for copy / share. */
@OptIn(ExperimentalFoundationApi::class)
fun LazyListScope.searchInstantSection(results: List<SearchResult>, panel: SearchPanelState, cb: SearchResultCallbacks) {
    val instant = results.filter { it.type == ResultType.INSTANT }
    if (instant.isEmpty()) return
    item(key = "engine_instant") {
        val haptic = LocalHapticFeedback.current
        SpotlightSectionCard(title = ResultType.INSTANT.label) {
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
}

private val photoIntentWords = setOf("photo", "photos", "picture", "pictures", "pic", "pics", "image", "images", "selfie", "selfies")

private fun looksLikePhotoQuery(q: String): Boolean = q.lowercase().split(Regex("\\s+")).any { it in photoIntentWords }

/** Everything except apps (those are in the app pod) and instant answers: one card per kind, top 3 plus a "more" arrow. */
fun LazyListScope.searchEngineSections(
    results: List<SearchResult>,
    query: String,
    apps: Map<String, InstalledApp>,
    panel: SearchPanelState,
    cb: SearchResultCallbacks
) {
    val grouped = results
        .filter { it.type != ResultType.APP && it.type != ResultType.INSTANT }
        .groupBy { it.type }
    val photoIntent = looksLikePhotoQuery(query)
    for (type in ResultType.entries.sortedBy { it.order }) {
        val rows = grouped[type].orEmpty()
        if (type == ResultType.PHOTO) {
            if (rows.isEmpty() && !photoIntent) continue
            item(key = "engine_PHOTO") { PhotosCard(rows, query, panel, cb) }
            continue
        }
        if (rows.isEmpty()) continue
        item(key = "engine_${type.name}") {
            if (type == ResultType.CONTACT) {
                ContactsCard(rows, panel, cb)
            } else {
                val expanded = panel.expanded[type] == true
                val shown = if (expanded) rows else rows.take(COLLAPSED_COUNT)
                SpotlightSectionCard(title = type.label) {
                    shown.forEachIndexed { idx, r ->
                        ResultRow(r, apps, panel, cb, subtitleOf(r))
                        if (idx < shown.lastIndex) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp, modifier = Modifier.padding(start = 66.dp))
                        }
                    }
                    if (rows.size > COLLAPSED_COUNT) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp)
                        MoreRow(expanded, rows.size - COLLAPSED_COUNT) { panel.toggle(type) }
                    }
                }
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

/** Photos as a grid of thumbnails (what is in them and when they were taken), with a hand-off to Google Photos search. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotosCard(photos: List<SearchResult>, query: String, panel: SearchPanelState, cb: SearchResultCallbacks) {
    val haptic = LocalHapticFeedback.current
    val expanded = panel.expanded[ResultType.PHOTO] == true
    val shown = if (expanded) photos else photos.take(COLLAPSED_COUNT)
    val cells: List<SearchResult?> = buildList {
        addAll(shown)
        if (photos.size > COLLAPSED_COUNT) add(null)
    }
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

    SpotlightSectionCard(title = ResultType.PHOTO.label) {
        if (photos.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                cells.chunked(4).forEach { rowCells ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowCells.forEach { c ->
                            if (c == null) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f).aspectRatio(1f).clip(shape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .clickable { panel.toggle(ResultType.PHOTO) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        if (expanded) "Less" else "+${photos.size - COLLAPSED_COUNT}",
                                        color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.Medium
                                    )
                                }
                            } else {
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
                        }
                        repeat(4 - rowCells.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (held != null) {
                val transition = remember(held.id) { MutableTransitionState(false).apply { targetState = true } }
                AnimatedVisibility(visibleState = transition, enter = expandVertically() + fadeIn()) {
                    QuickPanel(held, panel, cb, headline = held.title + " \u2022 " + held.subtitle)
                }
            }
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
}

/** Contacts as round pictures with their names underneath; hold one for Call / Message / Chat. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactsCard(contacts: List<SearchResult>, panel: SearchPanelState, cb: SearchResultCallbacks) {
    val haptic = LocalHapticFeedback.current
    val expanded = panel.expanded[ResultType.CONTACT] == true
    val shown = if (expanded) contacts else contacts.take(COLLAPSED_COUNT)
    // a null cell is the round "more / less" button
    val cells: List<SearchResult?> = buildList {
        addAll(shown)
        if (contacts.size > COLLAPSED_COUNT) add(null)
    }
    val held = contacts.firstOrNull { it.id == panel.heldId }

    SpotlightSectionCard(title = ResultType.CONTACT.label) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            cells.chunked(4).forEach { rowCells ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
                    rowCells.forEach { c ->
                        if (c == null) {
                            Column(
                                modifier = Modifier.width(72.dp).clickable { panel.toggle(ResultType.CONTACT) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    if (expanded) "Less" else "${contacts.size - COLLAPSED_COUNT} more",
                                    color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, maxLines = 1, textAlign = TextAlign.Center
                                )
                            }
                        } else {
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
                    }
                    repeat(4 - rowCells.size) { Spacer(Modifier.width(72.dp)) }
                }
            }
        }
        if (held != null) {
            HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp)
            val transition = remember(held.id) { MutableTransitionState(false).apply { targetState = true } }
            Spacer(Modifier.height(8.dp))
            AnimatedVisibility(visibleState = transition, enter = expandVertically() + fadeIn()) {
                QuickPanel(held, panel, cb, headline = held.title + (held.extra?.let { " • $it" } ?: ""))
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
