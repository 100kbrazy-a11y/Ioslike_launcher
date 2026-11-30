package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

data class WeatherHour(val label: String, val code: Int, val isDay: Boolean, val temp: Int)

data class WeatherDay(val label: String, val code: Int, val high: Int, val low: Int)

data class WeatherSnapshot(
    val place: String,
    val temp: Int,
    val code: Int,
    val isDay: Boolean,
    val high: Int,
    val low: Int,
    val hours: List<WeatherHour>,
    val fahrenheit: Boolean,
    val fetchedAtMs: Long,
    val days: List<WeatherDay> = emptyList(),
    /** minutes after local midnight; -1 when unknown */
    val sunriseMin: Int = -1,
    val sunsetMin: Int = -1,
    val feelsLike: Int? = null,
    val humidity: Int? = null,
    val windSpeed: Int? = null
)

sealed interface WeatherResult {
    data object NeedPermission : WeatherResult
    data object Loading : WeatherResult
    data object Unavailable : WeatherResult
    data class Ready(val snapshot: WeatherSnapshot) : WeatherResult
}

/**
 * Live weather for the Weather widget. Uses the device's coarse location and the free Open-Meteo forecast API
 * (no account or key). The last answer is cached so the widget shows instantly and works offline.
 */
object WeatherRepository {
    private const val PREFS = "weather_cache"
    private const val FRESH_MS = 20 * 60 * 1000L

    fun hasLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun cached(context: Context): WeatherSnapshot? {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = sp.getString("raw", null) ?: return null
        val place = sp.getString("place", "My Location") ?: "My Location"
        val at = sp.getLong("at", 0L)
        return runCatching { parse(raw, place, at) }.getOrNull()
    }

    suspend fun load(context: Context, force: Boolean = false): WeatherResult = withContext(Dispatchers.IO) {
        if (!hasLocationPermission(context)) return@withContext WeatherResult.NeedPermission
        val cache = cached(context)
        if (!force && cache != null && cache.days.isNotEmpty() && System.currentTimeMillis() - cache.fetchedAtMs < FRESH_MS) {
            return@withContext WeatherResult.Ready(cache)
        }
        val loc = findLocation(context)
        if (loc == null) {
            return@withContext cache?.let { WeatherResult.Ready(it) } ?: WeatherResult.Unavailable
        }
        val fahrenheit = Locale.getDefault().country.equals("US", ignoreCase = true)
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${"%.3f".format(Locale.US, loc.latitude)}&longitude=${"%.3f".format(Locale.US, loc.longitude)}" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code,is_day" +
            "&hourly=temperature_2m,weather_code,is_day" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset" +
            "&forecast_days=7&timezone=auto" +
            (if (fahrenheit) "&temperature_unit=fahrenheit&wind_speed_unit=mph" else "")
        val raw = runCatching {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 8000
            c.readTimeout = 8000
            try {
                if (c.responseCode != 200) null else c.inputStream.bufferedReader().use { it.readText() }
            } finally {
                c.disconnect()
            }
        }.getOrNull()
        if (raw == null) {
            return@withContext cache?.let { WeatherResult.Ready(it) } ?: WeatherResult.Unavailable
        }
        val place = placeName(context, loc) ?: cache?.place ?: "My Location"
        val now = System.currentTimeMillis()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("raw", raw).putString("place", place).putLong("at", now).apply()
        runCatching { WeatherResult.Ready(parse(raw, place, now)) }.getOrDefault(WeatherResult.Unavailable)
    }

    private fun parse(raw: String, place: String, fetchedAt: Long): WeatherSnapshot {
        val o = JSONObject(raw)
        val cur = o.getJSONObject("current")
        val curTime = cur.getString("time") // 2026-11-29T10:30
        val hourly = o.getJSONObject("hourly")
        val times = hourly.getJSONArray("time")
        val temps = hourly.getJSONArray("temperature_2m")
        val codes = hourly.getJSONArray("weather_code")
        val days = hourly.getJSONArray("is_day")
        val curHour = curTime.substring(0, 13) // 2026-11-29T10
        var start = 0
        for (i in 0 until times.length()) {
            if (times.getString(i).startsWith(curHour)) { start = i; break }
        }
        val hours = ArrayList<WeatherHour>()
        for (i in start + 1 until minOf(times.length(), start + 13)) {
            val t = times.getString(i)
            val hh = t.substring(11, 13).toInt()
            val label = when {
                hh == 0 -> "12 AM"
                hh < 12 -> "$hh AM"
                hh == 12 -> "12 PM"
                else -> "${hh - 12} PM"
            }
            hours.add(WeatherHour(label, codes.getInt(i), days.getInt(i) == 1, Math.round(temps.getDouble(i)).toInt()))
        }
        val daily = o.getJSONObject("daily")
        val fahrenheit = o.optJSONObject("current_units")?.optString("temperature_2m")?.contains("F") == true
        val dTimes = daily.optJSONArray("time")
        val dCodes = daily.optJSONArray("weather_code")
        val dMax = daily.getJSONArray("temperature_2m_max")
        val dMin = daily.getJSONArray("temperature_2m_min")
        val parseFmt = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = java.text.SimpleDateFormat("EEE", Locale.getDefault())
        val dailyList = ArrayList<WeatherDay>()
        if (dCodes != null && dTimes != null) {
            for (i in 0 until minOf(7, dTimes.length())) {
                val label = if (i == 0) "Today" else runCatching { dayFmt.format(parseFmt.parse(dTimes.getString(i))!!) }.getOrDefault("")
                dailyList.add(WeatherDay(label, dCodes.getInt(i), Math.round(dMax.getDouble(i)).toInt(), Math.round(dMin.getDouble(i)).toInt()))
            }
        }
        fun minutesOf(key: String): Int {
            val arr = daily.optJSONArray(key) ?: return -1
            val t = arr.optString(0)
            return if (t.length >= 16) t.substring(11, 13).toInt() * 60 + t.substring(14, 16).toInt() else -1
        }
        return WeatherSnapshot(
            place = place,
            temp = Math.round(cur.getDouble("temperature_2m")).toInt(),
            code = cur.getInt("weather_code"),
            isDay = cur.getInt("is_day") == 1,
            high = Math.round(dMax.getDouble(0)).toInt(),
            low = Math.round(dMin.getDouble(0)).toInt(),
            hours = hours,
            fahrenheit = fahrenheit,
            fetchedAtMs = fetchedAt,
            days = dailyList,
            sunriseMin = minutesOf("sunrise"),
            sunsetMin = minutesOf("sunset"),
            feelsLike = if (cur.has("apparent_temperature")) Math.round(cur.getDouble("apparent_temperature")).toInt() else null,
            humidity = if (cur.has("relative_humidity_2m")) Math.round(cur.getDouble("relative_humidity_2m")).toInt() else null,
            windSpeed = if (cur.has("wind_speed_10m")) Math.round(cur.getDouble("wind_speed_10m")).toInt() else null
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun findLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = runCatching { lm.getProviders(true) }.getOrDefault(emptyList())
        var best: Location? = null
        for (p in providers) {
            val l = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (best == null || l.time > best.time) best = l
        }
        if (best != null) return best
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val provider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER } ?: return null
            return withTimeoutOrNull(8000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    runCatching {
                        lm.getCurrentLocation(provider, null, context.mainExecutor) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    }.onFailure { if (cont.isActive) cont.resume(null) }
                }
            }
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun placeName(context: Context, loc: Location): String? = runCatching {
        if (!Geocoder.isPresent()) return@runCatching null
        Geocoder(context, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)
            ?.firstOrNull()?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
    }.getOrNull()
}
