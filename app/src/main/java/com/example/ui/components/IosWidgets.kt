package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WeatherRepository
import com.example.data.WeatherResult
import com.example.data.WeatherSnapshot
import com.example.model.WidgetSpanSize
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.sin

private val WidgetRed = Color(0xFFFF453A)
private val WidgetOrange = Color(0xFFFF9F0A)
private val WidgetGreen = Color(0xFF30D158)
private val WidgetBlue = Color(0xFF0A84FF)

/**
 * The home screen handles every tap itself (so long-press, drag and quick actions stay reliable), which means a widget's own
 * buttons never see a click. Interactive widgets register their button rectangles here; the home gesture asks this registry
 * first and only falls back to "open the widget's app" when no button was hit.
 */
object WidgetTapRegistry {
    private val targets = ConcurrentHashMap<String, Pair<Rect, () -> Unit>>()

    fun dispatch(rootPos: Offset): Boolean {
        val hit = targets.values.firstOrNull { it.first.contains(rootPos) } ?: return false
        hit.second.invoke()
        return true
    }

    internal fun put(key: String, rect: Rect, cb: () -> Unit) {
        targets[key] = rect to cb
    }

    internal fun remove(key: String) {
        targets.remove(key)
    }
}

/** Where a widget lives ("" on the home grid, "today:<id>:" on the Today page) so identical widgets never share tap keys. */
val LocalWidgetTapScope = androidx.compose.runtime.compositionLocalOf { "" }

fun Modifier.widgetTap(key: String, onTap: () -> Unit): Modifier = composed {
    val scopedKey = LocalWidgetTapScope.current + key
    val latest = rememberUpdatedState(onTap)
    DisposableEffect(scopedKey) { onDispose { WidgetTapRegistry.remove(scopedKey) } }
    onGloballyPositioned { c ->
        if (c.isAttached) {
            WidgetTapRegistry.put(scopedKey, c.boundsInRoot()) { latest.value.invoke() }
        }
    }
}

private fun Context.safeStart(intent: Intent) {
    runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

// ---------------------------------------------------------------------------------------------------------------------
// Calendar
// ---------------------------------------------------------------------------------------------------------------------

@Composable
internal fun CalendarMonthWidgetContent(timeMillis: Long, spanSize: WidgetSpanSize) {
    val cal = remember(timeMillis / 60_000L) { Calendar.getInstance().apply { timeInMillis = timeMillis } }
    val today = cal.get(Calendar.DAY_OF_MONTH)
    val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault())?.uppercase() ?: ""
    val weekday = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.getDefault())?.uppercase() ?: ""

    if (spanSize == WidgetSpanSize.SPAN_1X2) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.Center) {
                Text(weekday, color = WidgetRed, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                Text("$today", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Light)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(monthName, color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "${cal.get(Calendar.YEAR)}",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 12.sp
                )
            }
        }
        return
    }

    val first = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
    val offset = (first.get(Calendar.DAY_OF_WEEK) - cal.firstDayOfWeek + 7) % 7
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val weekLetters = remember {
        val c = Calendar.getInstance()
        (0 until 7).map { i ->
            val d = (c.firstDayOfWeek - 1 + i) % 7 + 1
            val cc = Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, d) }
            cc.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault())?.take(1)?.uppercase() ?: ""
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(monthName, color = WidgetRed, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            weekLetters.forEach { w ->
                Text(
                    w,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        for (row in 0 until 6) {
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                for (col in 0 until 7) {
                    val day = row * 7 + col - offset + 1
                    Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        if (day in 1..daysInMonth) {
                            val isToday = day == today
                            if (isToday) {
                                Box(
                                    modifier = Modifier
                                        .size(19.dp)
                                        .clip(CircleShape)
                                        .background(WidgetRed)
                                )
                            }
                            Text(
                                "$day",
                                color = Color.White.copy(alpha = if (isToday) 1f else 0.88f),
                                fontSize = 11.sp,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Weather
// ---------------------------------------------------------------------------------------------------------------------

private fun weatherEmoji(code: Int, isDay: Boolean): String = when (code) {
    0 -> if (isDay) "☀️" else "🌙"
    1 -> if (isDay) "🌤️" else "🌙"
    2 -> if (isDay) "⛅" else "☁️"
    3 -> "☁️"
    45, 48 -> "🌫️"
    in 51..57 -> "🌦️"
    in 61..67 -> "🌧️"
    in 71..77 -> "❄️"
    in 80..82 -> "🌧️"
    85, 86 -> "🌨️"
    in 95..99 -> "⛈️"
    else -> "☁️"
}

private fun weatherLabel(code: Int): String = when (code) {
    0 -> "Clear"
    1 -> "Mostly Clear"
    2 -> "Partly Cloudy"
    3 -> "Cloudy"
    45, 48 -> "Foggy"
    in 51..57 -> "Drizzle"
    in 61..67 -> "Rain"
    in 71..77 -> "Snow"
    in 80..82 -> "Showers"
    85, 86 -> "Snow Showers"
    in 95..99 -> "Thunderstorms"
    else -> "Cloudy"
}

private fun weatherSky(code: Int, isDay: Boolean, hot: Boolean = false): List<Color> = when {
    !isDay -> listOf(Color(0xFF1B2250), Color(0xFF0B0F2A))
    hot && code <= 1 -> listOf(Color(0xFFFF9F43), Color(0xFFD9481F))
    code in 95..99 -> listOf(Color(0xFF4A4F63), Color(0xFF23263A))
    code in 51..67 || code in 80..82 -> listOf(Color(0xFF5C6F8C), Color(0xFF2E3B52))
    code in 71..77 || code == 85 || code == 86 -> listOf(Color(0xFF8AA6C4), Color(0xFF52688A))
    code == 3 || code == 45 || code == 48 -> listOf(Color(0xFF7C8CA3), Color(0xFF475770))
    else -> listOf(Color(0xFF3D8BFF), Color(0xFF1B54C9))
}

@Composable
internal fun WeatherWidgetContent(spanSize: WidgetSpanSize) {
    val context = LocalContext.current
    var result by remember { mutableStateOf<WeatherResult>(WeatherRepository.cached(context)?.let { WeatherResult.Ready(it) } ?: WeatherResult.Loading) }
    var permissionTick by remember { mutableStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permissionTick++ }

    LaunchedEffect(permissionTick) {
        while (true) {
            val r = WeatherRepository.load(context, force = false)
            if (r !is WeatherResult.Unavailable || result !is WeatherResult.Ready) result = r
            delay(20 * 60 * 1000L)
        }
    }

    val ready = (result as? WeatherResult.Ready)?.snapshot
    val hot = ready != null && ((ready.fahrenheit && ready.temp >= 90) || (!ready.fahrenheit && ready.temp >= 32))
    val sky = if (ready != null) weatherSky(ready.code, ready.isDay, hot) else listOf(Color(0xFF3D8BFF), Color(0xFF1B54C9))

    // The colour and the animated scene fill the whole widget edge to edge; only the text is inset.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(sky.map { it.copy(alpha = 0.52f) }))
            .then(
                if (result is WeatherResult.NeedPermission) {
                    Modifier.widgetTap("weather_main") { launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
                } else {
                    Modifier
                }
            )
    ) {
        if (ready != null) {
            WeatherScene(code = ready.code, isDay = ready.isDay, hot = hot, modifier = Modifier.fillMaxSize())
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (spanSize.rowSpan == 1) 16.dp else 18.dp,
                    vertical = if (spanSize.rowSpan == 1) 9.dp else 14.dp
                )
        ) {
        when (val r = result) {
            is WeatherResult.Ready -> WeatherBody(r.snapshot, spanSize)
            WeatherResult.NeedPermission -> Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("🌤️", fontSize = 30.sp)
                Text("Tap to show weather", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Uses your approximate location", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            }
            WeatherResult.Unavailable -> Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Weather unavailable", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Check location & internet", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            }
            WeatherResult.Loading -> Text(
                "Loading weather…",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        }
    }
}

@Composable
private fun WeatherBody(w: WeatherSnapshot, spanSize: WidgetSpanSize) {
    val unit = "°"
    if (spanSize == WidgetSpanSize.SPAN_1X2) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(w.place, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${w.temp}$unit", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Light)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(weatherEmoji(w.code, w.isDay), fontSize = 26.sp)
                Text("H:${w.high}$unit L:${w.low}$unit", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
            }
        }
        return
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(w.place, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${w.temp}$unit", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Light)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(weatherEmoji(w.code, w.isDay), fontSize = 28.sp)
                Text(weatherLabel(w.code), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text("H:${w.high}$unit  L:${w.low}$unit", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
            }
        }
        val shown = if (spanSize == WidgetSpanSize.SPAN_2X3) w.hours.take(6) else w.hours.take(5)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            shown.forEach { h ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(h.label, color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp)
                    Text(weatherEmoji(h.code, h.isDay), fontSize = 16.sp)
                    Text("${h.temp}$unit", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// World clock
// ---------------------------------------------------------------------------------------------------------------------

private data class WorldCity(val name: String, val zoneId: String)

private val WorldCities = listOf(
    WorldCity("New York", "America/New_York"),
    WorldCity("London", "Europe/London"),
    WorldCity("Tokyo", "Asia/Tokyo"),
    WorldCity("Sydney", "Australia/Sydney"),
    WorldCity("Dubai", "Asia/Dubai")
)

@Composable
private fun MiniAnalogClock(hour: Int, minute: Int, isNight: Boolean, size: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(color = if (isNight) Color(0xFF1C1C1E) else Color(0xFFF2F2F7), radius = r, center = c)
        val h = ((hour % 12) + minute / 60f) / 12f * 2f * Math.PI.toFloat() - Math.PI.toFloat() / 2f
        val m = minute / 60f * 2f * Math.PI.toFloat() - Math.PI.toFloat() / 2f
        val fg = if (isNight) Color.White else Color(0xFF1C1C1E)
        drawLine(
            fg, c, Offset(c.x + cos(h) * r * 0.5f, c.y + sin(h) * r * 0.5f),
            strokeWidth = r * 0.12f, cap = StrokeCap.Round
        )
        drawLine(
            fg, c, Offset(c.x + cos(m) * r * 0.78f, c.y + sin(m) * r * 0.78f),
            strokeWidth = r * 0.08f, cap = StrokeCap.Round
        )
        drawCircle(color = WidgetOrange, radius = r * 0.09f, center = c)
    }
}

@Composable
internal fun WorldClocksWidgetContent(timeMillis: Long, spanSize: WidgetSpanSize, use24h: Boolean) {
    val localZone = TimeZone.getDefault()
    val cities = remember {
        val list = ArrayList<Pair<String, TimeZone>>()
        list.add("Local" to localZone)
        WorldCities.forEach { if (it.zoneId != localZone.id) list.add(it.name to TimeZone.getTimeZone(it.zoneId)) }
        list.take(4)
    }
    val items = cities.map { (name, zone) ->
        val c = Calendar.getInstance(zone).apply { timeInMillis = timeMillis }
        val h = c.get(Calendar.HOUR_OF_DAY)
        val offsetH = (zone.getOffset(timeMillis) - localZone.getOffset(timeMillis)) / 3_600_000f
        val dayRel = when {
            c.get(Calendar.DAY_OF_YEAR) == Calendar.getInstance(localZone).apply { timeInMillis = timeMillis }.get(Calendar.DAY_OF_YEAR) -> "Today"
            else -> if (offsetH > 0) "Tomorrow" else "Yesterday"
        }
        val offText = if (offsetH == 0f) "" else ", ${if (offsetH > 0) "+" else ""}${if (offsetH % 1f == 0f) offsetH.toInt().toString() else offsetH.toString()}HRS"
        val timeText = if (use24h) String.format(Locale.US, "%02d:%02d", h, c.get(Calendar.MINUTE))
        else String.format(Locale.US, "%d:%02d %s", if (c.get(Calendar.HOUR) == 0) 12 else c.get(Calendar.HOUR), c.get(Calendar.MINUTE), if (h < 12) "AM" else "PM")
        WorldClockItem(name, "$dayRel$offText", timeText, h, c.get(Calendar.MINUTE), h < 6 || h >= 19)
    }

    if (spanSize == WidgetSpanSize.SPAN_1X2) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { it0 ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    MiniAnalogClock(it0.hour, it0.minute, it0.night, 38.dp)
                    Text(it0.name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(it0.time, color = Color.White.copy(alpha = 0.6f), fontSize = 9.5.sp, maxLines = 1)
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
            items.forEach { it0 ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniAnalogClock(it0.hour, it0.minute, it0.night, 34.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(it0.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(it0.rel, color = Color.White.copy(alpha = 0.55f), fontSize = 10.5.sp, maxLines = 1)
                    }
                    Text(it0.time, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Light)
                }
            }
        }
    }
}

private data class WorldClockItem(
    val name: String,
    val rel: String,
    val time: String,
    val hour: Int,
    val minute: Int,
    val night: Boolean
)

// ---------------------------------------------------------------------------------------------------------------------
// Stopwatch & timer (state lives here so it keeps running when the page scrolls away)
// ---------------------------------------------------------------------------------------------------------------------

private object ClockToolState {
    var timerMode by mutableStateOf(false)

    var swRunning by mutableStateOf(false)
    var swBaseMs by mutableLongStateOf(0L)
    var swStartedAt by mutableLongStateOf(0L)
    val laps = mutableStateListOf<Long>()

    var tmRunning by mutableStateOf(false)
    var tmTotalMs by mutableLongStateOf(5 * 60_000L)
    var tmRemainingMs by mutableLongStateOf(5 * 60_000L)
    var tmEndsAt by mutableLongStateOf(0L)

    fun swElapsed(now: Long): Long = if (swRunning) swBaseMs + (now - swStartedAt) else swBaseMs
}

private fun fmtMs(ms: Long, centis: Boolean): String {
    val total = ms.coerceAtLeast(0L)
    val m = total / 60_000
    val s = (total / 1000) % 60
    val c = (total / 10) % 100
    return if (centis) String.format(Locale.US, "%02d:%02d.%02d", m, s, c) else String.format(Locale.US, "%02d:%02d", m, s)
}

private fun vibrateDone(context: Context) {
    runCatching {
        val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 250, 120, 250, 120, 400), -1))
        } else {
            @Suppress("DEPRECATION") v.vibrate(longArrayOf(0, 250, 120, 250, 120, 400), -1)
        }
    }
}

@Composable
internal fun StopwatchTimerWidgetContent(spanSize: WidgetSpanSize) {
    val context = LocalContext.current
    val st = ClockToolState
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(st.swRunning, st.tmRunning) {
        while (st.swRunning || st.tmRunning) {
            now = SystemClock.elapsedRealtime()
            if (st.tmRunning) {
                val left = st.tmEndsAt - now
                if (left <= 0L) {
                    st.tmRunning = false
                    st.tmRemainingMs = 0L
                    vibrateDone(context)
                } else {
                    st.tmRemainingMs = left
                }
            }
            delay(40L)
        }
        now = SystemClock.elapsedRealtime()
    }

    val timer = st.timerMode
    val compact = spanSize == WidgetSpanSize.SPAN_1X2
    val display = if (timer) fmtMs(st.tmRemainingMs, false) else fmtMs(st.swElapsed(now), true)
    val running = if (timer) st.tmRunning else st.swRunning

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModeChip("Stopwatch", !timer, "clk_mode_sw") { st.timerMode = false }
            ModeChip("Timer", timer, "clk_mode_tm") { st.timerMode = true }
        }
        Text(
            display,
            color = Color.White,
            fontSize = if (compact) 28.sp else 38.sp,
            fontWeight = FontWeight.Light,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        if (!compact && timer) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf(1, 5, 10, 25).forEach { min ->
                    val sel = st.tmTotalMs == min * 60_000L
                    ModeChip("${min}m", sel, "clk_preset_$min") {
                        if (!st.tmRunning) {
                            st.tmTotalMs = min * 60_000L
                            st.tmRemainingMs = st.tmTotalMs
                        }
                    }
                }
            }
        } else if (!compact && st.laps.isNotEmpty()) {
            val last = st.laps.last()
            Text(
                "Lap ${st.laps.size}  ${fmtMs(last, true)}",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            CircleAction(
                label = if (timer) "Reset" else if (running) "Lap" else "Reset",
                color = Color.White.copy(alpha = 0.22f),
                textColor = Color.White,
                key = "clk_left"
            ) {
                if (timer) {
                    st.tmRunning = false
                    st.tmRemainingMs = st.tmTotalMs
                } else if (st.swRunning) {
                    val t = st.swElapsed(SystemClock.elapsedRealtime())
                    st.laps.add(t - (st.laps.sumOf { it }))
                } else {
                    st.swBaseMs = 0L
                    st.laps.clear()
                }
            }
            CircleAction(
                label = if (running) "Stop" else "Start",
                color = (if (running) WidgetRed else WidgetGreen).copy(alpha = 0.35f),
                textColor = if (running) WidgetRed else WidgetGreen,
                key = "clk_right"
            ) {
                val t = SystemClock.elapsedRealtime()
                if (timer) {
                    if (st.tmRunning) {
                        st.tmRunning = false
                        st.tmRemainingMs = (st.tmEndsAt - t).coerceAtLeast(0L)
                    } else {
                        if (st.tmRemainingMs <= 0L) st.tmRemainingMs = st.tmTotalMs
                        st.tmEndsAt = t + st.tmRemainingMs
                        st.tmRunning = true
                    }
                } else {
                    if (st.swRunning) {
                        st.swBaseMs = st.swElapsed(t)
                        st.swRunning = false
                    } else {
                        st.swStartedAt = t
                        st.swRunning = true
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, key: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.08f))
            .widgetTap(key, onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun CircleAction(label: String, color: Color, textColor: Color, key: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(color)
            .widgetTap(key, onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = textColor, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Quick controls
// ---------------------------------------------------------------------------------------------------------------------

@Composable
internal fun QuickControlsWidgetContent(spanSize: WidgetSpanSize) {
    val context = LocalContext.current
    var torchOn by remember { mutableStateOf(false) }
    val cameraManager = remember { context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager }
    val torchId = remember {
        runCatching {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }
    DisposableEffect(cameraManager) {
        val cb = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == torchId) torchOn = enabled
            }
        }
        runCatching { cameraManager?.registerTorchCallback(cb, null) }
        onDispose { runCatching { cameraManager?.unregisterTorchCallback(cb) } }
    }

    data class Control(val key: String, val label: String, val icon: ImageVector, val on: Boolean, val tint: Color, val action: () -> Unit)

    val controls = buildList {
        add(Control("qc_flash", "Torch", if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff, torchOn, WidgetOrange) {
            if (torchId != null) runCatching { cameraManager?.setTorchMode(torchId, !torchOn) }
        })
        add(Control("qc_wifi", "Wi-Fi", Icons.Rounded.Wifi, false, WidgetBlue) {
            context.safeStart(
                Intent(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIFI_SETTINGS)
            )
        })
        add(Control("qc_bt", "Bluetooth", Icons.Rounded.Bluetooth, false, WidgetBlue) {
            context.safeStart(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        })
        add(Control("qc_cam", "Camera", Icons.Rounded.CameraAlt, false, Color(0xFF8E8E93)) {
            context.safeStart(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
        })
        if (spanSize != WidgetSpanSize.SPAN_1X2) {
            add(Control("qc_air", "Airplane", Icons.Rounded.AirplanemodeActive, false, WidgetOrange) {
                context.safeStart(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
            })
            add(Control("qc_set", "Settings", Icons.Rounded.Settings, false, Color(0xFF8E8E93)) {
                context.safeStart(Intent(Settings.ACTION_SETTINGS))
            })
        }
    }

    val perRow = if (spanSize == WidgetSpanSize.SPAN_1X2) 4 else 2
    val rows = controls.chunked(perRow)
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                row.forEach { c ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(
                            modifier = Modifier
                                .size(if (spanSize == WidgetSpanSize.SPAN_1X2) 42.dp else 50.dp)
                                .clip(CircleShape)
                                .background(if (c.on) c.tint else Color.White.copy(alpha = 0.18f))
                                .widgetTap(c.key, c.action),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = c.icon,
                                contentDescription = c.label,
                                tint = if (c.on) Color.Black.copy(alpha = 0.85f) else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        if (spanSize != WidgetSpanSize.SPAN_1X2) {
                            Text(c.label, color = Color.White.copy(alpha = 0.8f), fontSize = 10.5.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Notes
// ---------------------------------------------------------------------------------------------------------------------

/** Lets widgets reach the app without being handed the view model. Set once by the launcher screen. */
object WidgetActions {
    var addNote: (String) -> Unit = {}
}

private val NotesYellow = Color(0xFFFFD60A)

@Composable
internal fun NotesWidgetContent(notes: List<com.example.model.KeepNoteItem>, spanSize: WidgetSpanSize) {
    var composing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val shown = notes.take(if (spanSize == WidgetSpanSize.SPAN_1X2) 1 else if (spanSize == WidgetSpanSize.SPAN_2X2) 2 else 4)

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Notes", color = NotesYellow, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(NotesYellow)
                    .widgetTap("notes_add") { composing = true },
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = Color.Black, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (shown.isEmpty()) {
            Text("No notes yet. Tap + to write one.", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
        shown.forEach { n ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(n.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    n.content,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    maxLines = if (spanSize == WidgetSpanSize.SPAN_2X3) 3 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (composing) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { composing = false },
            containerColor = Color(0xFF1C1C1E),
            titleContentColor = Color.White,
            title = { Text("New note") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Write something…") },
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = NotesYellow,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                        cursorColor = NotesYellow
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    WidgetActions.addNote(draft)
                    draft = ""
                    composing = false
                }) { Text("Save", color = NotesYellow) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { composing = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.7f))
                }
            }
        )
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Now playing
// ---------------------------------------------------------------------------------------------------------------------

private class NowPlayingInfo(
    val title: String,
    val artist: String,
    val art: android.graphics.Bitmap?,
    val playing: Boolean,
    val controller: android.media.session.MediaController
)

private fun listenerEnabled(context: Context): Boolean =
    androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

@Composable
internal fun NowPlayingWidgetContent(spanSize: WidgetSpanSize) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var enabled by remember { mutableStateOf(listenerEnabled(context)) }
    var info by remember { mutableStateOf<NowPlayingInfo?>(null) }

    DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) enabled = listenerEnabled(context)
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    DisposableEffect(enabled) {
        if (!enabled) {
            info = null
            return@DisposableEffect onDispose { }
        }
        val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? android.media.session.MediaSessionManager
        val component = android.content.ComponentName(context, com.example.MediaAccessService::class.java)
        var bound: android.media.session.MediaController? = null
        fun publish(c: android.media.session.MediaController?) {
            if (c == null) { info = null; return }
            val md = c.metadata
            val title = md?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE)
                ?: md?.getString(android.media.MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: "Unknown"
            val artist = md?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST)
                ?: md?.getString(android.media.MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: ""
            val art = md?.getBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: md?.getBitmap(android.media.MediaMetadata.METADATA_KEY_ART)
                ?: md?.getBitmap(android.media.MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            val playing = c.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING
            info = NowPlayingInfo(title, artist, art, playing, c)
        }
        val controllerCallback = object : android.media.session.MediaController.Callback() {
            override fun onPlaybackStateChanged(state: android.media.session.PlaybackState?) { publish(bound) }
            override fun onMetadataChanged(metadata: android.media.MediaMetadata?) { publish(bound) }
        }
        fun bind(c: android.media.session.MediaController?) {
            if (bound?.sessionToken != c?.sessionToken) {
                runCatching { bound?.unregisterCallback(controllerCallback) }
                bound = c
                runCatching { c?.registerCallback(controllerCallback) }
            }
            publish(c)
        }
        fun refresh() {
            val list = runCatching { msm?.getActiveSessions(component) }.getOrNull().orEmpty()
            val pick = list.firstOrNull { it.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING } ?: list.firstOrNull()
            bind(pick)
        }
        val sessionsListener = android.media.session.MediaSessionManager.OnActiveSessionsChangedListener { refresh() }
        runCatching { msm?.addOnActiveSessionsChangedListener(sessionsListener, component) }
        refresh()
        onDispose {
            runCatching { msm?.removeOnActiveSessionsChangedListener(sessionsListener) }
            runCatching { bound?.unregisterCallback(controllerCallback) }
        }
    }

    val i = info
    if (!enabled) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widgetTap("np_enable") { context.safeStart(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("🎵", fontSize = 28.sp)
            Text("Show what's playing", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("Tap, then switch on Home", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
        }
        return
    }
    if (i == null) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("🎧", fontSize = 28.sp)
            Text("Nothing playing", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        return
    }

    val compact = spanSize == WidgetSpanSize.SPAN_1X2
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        val artSize = if (compact) 56.dp else 72.dp
        Box(
            modifier = Modifier.size(artSize).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            if (i.art != null) {
                androidx.compose.foundation.Image(
                    bitmap = i.art.asImageBitmap(),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("🎵", fontSize = 26.sp)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(i.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(i.artist, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                TransportButton("⏮", "np_prev") { runCatching { i.controller.transportControls.skipToPrevious() } }
                TransportButton(if (i.playing) "⏸" else "▶", "np_play") {
                    runCatching { if (i.playing) i.controller.transportControls.pause() else i.controller.transportControls.play() }
                }
                TransportButton("⏭", "np_next") { runCatching { i.controller.transportControls.skipToNext() } }
            }
        }
    }
}

@Composable
private fun TransportButton(symbol: String, key: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .widgetTap(key, onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = Color.White, fontSize = 15.sp)
    }
}
