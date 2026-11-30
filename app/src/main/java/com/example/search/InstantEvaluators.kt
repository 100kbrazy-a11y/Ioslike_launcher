package com.example.search

import android.content.Context
import org.json.JSONObject
import java.math.BigDecimal
import java.math.MathContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.PI
import kotlin.math.E
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Result of an evaluator: what to show and what to copy. */
data class InstantAnswer(val value: String, val expression: String, val badge: String)

// ---------------------------------------------------------------------------------------------
// Math
// ---------------------------------------------------------------------------------------------

object MathEvaluator {
    private val allowed = Regex("^[0-9a-z\\s+\\-*/^%().,×÷!]+$")
    private val percentOf = Regex("^\\s*([0-9]+(?:\\.[0-9]+)?)\\s*%\\s*of\\s*([0-9]+(?:\\.[0-9]+)?)\\s*$")
    private val functions = setOf("sqrt", "sin", "cos", "tan", "ln", "log", "abs", "round", "floor", "ceil", "exp")

    fun evaluate(input: String): InstantAnswer? {
        val s = input.trim().lowercase()
        if (s.length < 3) return null
        percentOf.matchEntire(s)?.let { m ->
            val v = m.groupValues[1].toDouble() * m.groupValues[2].toDouble() / 100.0
            return format(v)?.let { InstantAnswer(it, input.trim(), "calc") }
        }
        if (!allowed.matches(s)) return null
        if (s.none { it.isDigit() }) return null
        val hasOperator = s.any { it in "+-*/^%×÷!" } || s.contains("(")
        if (!hasOperator) return null
        // "2x3" should be a multiplication, "x" alone must not be
        val cleaned = s
            .replace('×', '*').replace('÷', '/')
            .replace(Regex("(?<=[0-9)])\\s*x\\s*(?=[0-9(])"), "*")
            .replace(Regex("(?<=[0-9]),(?=[0-9]{3}(?![0-9]))"), "")
            .replace("**", "^")
        return try {
            val p = Parser(cleaned)
            val v = p.parse()
            format(v)?.let { InstantAnswer(it, input.trim(), "calc") }
        } catch (_: Exception) {
            null
        }
    }

    fun format(v: Double): String? {
        if (v.isNaN() || v.isInfinite()) return null
        if (abs(v) >= 1e15 || (abs(v) < 1e-9 && v != 0.0)) {
            return String.format(java.util.Locale.US, "%.6e", v)
        }
        val bd = BigDecimal(v).round(MathContext(12)).stripTrailingZeros()
        val plain = bd.toPlainString()
        return if (plain == "-0") "0" else plain
    }

    private class Parser(val src: String) {
        var pos = 0

        fun parse(): Double {
            val v = expr()
            skip()
            if (pos != src.length) throw IllegalArgumentException("trailing input")
            return v
        }

        private fun skip() { while (pos < src.length && src[pos].isWhitespace()) pos++ }
        private fun peek(): Char { skip(); return if (pos < src.length) src[pos] else '\u0000' }

        private fun expr(): Double {
            var v = term()
            while (true) {
                when (peek()) {
                    '+' -> { pos++; v += term() }
                    '-' -> { pos++; v -= term() }
                    else -> return v
                }
            }
        }

        private fun term(): Double {
            var v = unary()
            while (true) {
                val c = peek()
                when {
                    c == '*' -> { pos++; v *= unary() }
                    c == '/' -> { pos++; v /= unary() }
                    src.startsWith("mod", pos) -> { pos += 3; v %= unary() }
                    // implicit multiplication: 2(3+4), 2pi
                    c == '(' || (c.isLetter() && !src.startsWith("mod", pos)) -> v *= unary()
                    else -> return v
                }
            }
        }

        private fun unary(): Double {
            return when (peek()) {
                '-' -> { pos++; -unary() }
                '+' -> { pos++; unary() }
                else -> power()
            }
        }

        private fun power(): Double {
            val base = postfix()
            if (peek() == '^') {
                pos++
                return base.pow(unary())
            }
            return base
        }

        private fun postfix(): Double {
            var v = primary()
            while (true) {
                when (peek()) {
                    '%' -> {
                        // "50%" means 0.5 unless an operand follows ("10 % 3" is not supported on purpose)
                        pos++; v /= 100.0
                    }
                    '!' -> {
                        pos++
                        if (v < 0 || v > 170 || v != Math.floor(v)) throw IllegalArgumentException("factorial")
                        var f = 1.0
                        for (i in 2..v.toInt()) f *= i
                        v = f
                    }
                    else -> return v
                }
            }
        }

        private fun primary(): Double {
            val c = peek()
            if (c == '(') {
                pos++
                val v = expr()
                if (peek() != ')') throw IllegalArgumentException("missing )")
                pos++
                return v
            }
            if (c.isDigit() || c == '.') {
                val start = pos
                while (pos < src.length && (src[pos].isDigit() || src[pos] == '.')) pos++
                return src.substring(start, pos).toDouble()
            }
            if (c.isLetter()) {
                val start = pos
                while (pos < src.length && src[pos].isLetter()) pos++
                val name = src.substring(start, pos)
                when (name) {
                    "pi" -> return PI
                    "e" -> return E
                }
                if (name in functions) {
                    if (peek() != '(') throw IllegalArgumentException("function needs (")
                    pos++
                    val arg = expr()
                    if (peek() != ')') throw IllegalArgumentException("missing )")
                    pos++
                    return when (name) {
                        "sqrt" -> sqrt(arg)
                        "sin" -> sin(Math.toRadians(arg))
                        "cos" -> cos(Math.toRadians(arg))
                        "tan" -> tan(Math.toRadians(arg))
                        "ln" -> ln(arg)
                        "log" -> log10(arg)
                        "abs" -> abs(arg)
                        "round" -> Math.round(arg).toDouble()
                        "floor" -> Math.floor(arg)
                        "ceil" -> Math.ceil(arg)
                        "exp" -> kotlin.math.exp(arg)
                        else -> throw IllegalArgumentException(name)
                    }
                }
                throw IllegalArgumentException("unknown $name")
            }
            throw IllegalArgumentException("unexpected '$c'")
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Units
// ---------------------------------------------------------------------------------------------

object UnitConverter {
    private class UnitDef(val symbol: String, val dimension: String, val toBase: Double)

    private val units = HashMap<String, UnitDef>()

    private fun add(dimension: String, symbol: String, toBase: Double, vararg names: String) {
        val u = UnitDef(symbol, dimension, toBase)
        units[symbol.lowercase()] = u
        for (n in names) units[n.lowercase()] = u
    }

    init {
        // length (metres)
        add("length", "mm", 0.001, "millimeter", "millimeters", "millimetre", "millimetres")
        add("length", "cm", 0.01, "centimeter", "centimeters", "centimetre", "centimetres")
        add("length", "m", 1.0, "meter", "meters", "metre", "metres")
        add("length", "km", 1000.0, "kilometer", "kilometers", "kilometre", "kilometres", "kms")
        add("length", "in", 0.0254, "inch", "inches")
        add("length", "ft", 0.3048, "foot", "feet")
        add("length", "yd", 0.9144, "yard", "yards")
        add("length", "mi", 1609.344, "mile", "miles")
        add("length", "nmi", 1852.0, "nautical mile", "nautical miles")
        // mass (kilograms)
        add("mass", "mg", 1e-6, "milligram", "milligrams")
        add("mass", "g", 0.001, "gram", "grams")
        add("mass", "kg", 1.0, "kilogram", "kilograms", "kilo", "kilos", "kgs")
        add("mass", "t", 1000.0, "tonne", "tonnes", "metric ton", "metric tons")
        add("mass", "oz", 0.028349523125, "ounce", "ounces")
        add("mass", "lb", 0.45359237, "lbs", "pound", "pounds")
        add("mass", "st", 6.35029318, "stone", "stones")
        // volume (litres)
        add("volume", "ml", 0.001, "milliliter", "milliliters", "millilitre", "millilitres")
        add("volume", "l", 1.0, "liter", "liters", "litre", "litres")
        add("volume", "gal", 3.785411784, "gallon", "gallons")
        add("volume", "qt", 0.946352946, "quart", "quarts")
        add("volume", "pt", 0.473176473, "pint", "pints")
        add("volume", "cup", 0.2365882365, "cups")
        add("volume", "fl oz", 0.0295735295625, "floz", "fluid ounce", "fluid ounces")
        add("volume", "tbsp", 0.01478676478125, "tablespoon", "tablespoons")
        add("volume", "tsp", 0.00492892159375, "teaspoon", "teaspoons")
        // speed (m/s)
        add("speed", "m/s", 1.0, "mps", "meters per second")
        add("speed", "km/h", 1.0 / 3.6, "kmh", "kph", "kmph", "kilometers per hour")
        add("speed", "mph", 0.44704, "miles per hour")
        add("speed", "kn", 0.514444, "knot", "knots", "kt")
        add("speed", "ft/s", 0.3048, "fps")
        // time (seconds)
        add("time", "ms", 0.001, "millisecond", "milliseconds")
        add("time", "s", 1.0, "sec", "secs", "second", "seconds")
        add("time", "min", 60.0, "mins", "minute", "minutes")
        add("time", "h", 3600.0, "hr", "hrs", "hour", "hours")
        add("time", "d", 86400.0, "day", "days")
        add("time", "wk", 604800.0, "week", "weeks")
        add("time", "mo", 2629746.0, "month", "months")
        add("time", "yr", 31556952.0, "year", "years", "y")
        // data (bytes)
        add("data", "B", 1.0, "byte", "bytes")
        add("data", "KB", 1e3, "kilobyte", "kilobytes")
        add("data", "MB", 1e6, "megabyte", "megabytes")
        add("data", "GB", 1e9, "gigabyte", "gigabytes", "gig", "gigs")
        add("data", "TB", 1e12, "terabyte", "terabytes")
        add("data", "KiB", 1024.0, "kibibyte")
        add("data", "MiB", 1048576.0, "mebibyte")
        add("data", "GiB", 1073741824.0, "gibibyte")
        // area (square metres)
        add("area", "m²", 1.0, "m2", "sqm", "square meter", "square meters", "square metre", "square metres")
        add("area", "km²", 1e6, "km2", "sqkm", "square kilometer", "square kilometers")
        add("area", "cm²", 1e-4, "cm2", "square centimeter", "square centimeters")
        add("area", "ha", 1e4, "hectare", "hectares")
        add("area", "ac", 4046.8564224, "acre", "acres")
        add("area", "ft²", 0.09290304, "ft2", "sqft", "square foot", "square feet")
        add("area", "in²", 6.4516e-4, "in2", "sqin", "square inch", "square inches")
        add("area", "mi²", 2589988.110336, "mi2", "sqmi", "square mile", "square miles")
        // temperature (handled specially)
        add("temp", "°C", 0.0, "c", "celsius", "centigrade", "degc", "deg c", "degrees celsius")
        add("temp", "°F", 0.0, "f", "fahrenheit", "degf", "deg f", "degrees fahrenheit")
        add("temp", "K", 0.0, "k", "kelvin")
    }

    private val pattern = Regex(
        "^\\s*(-?[0-9]+(?:[.,][0-9]+)?)\\s*([^0-9\\s][^0-9]*?)\\s+(?:to|in|into|as|=|->|→)\\s+(.+?)\\s*$",
        RegexOption.IGNORE_CASE
    )

    private fun lookup(raw: String): UnitDef? {
        val key = raw.trim().lowercase().removeSuffix(".").replace("°", "").replace("degrees ", "deg ").trim()
        return units[key] ?: units[raw.trim().lowercase()]
    }

    fun convert(input: String): InstantAnswer? {
        val m = pattern.matchEntire(input) ?: return null
        val amount = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val from = lookup(m.groupValues[2]) ?: return null
        val to = lookup(m.groupValues[3]) ?: return null
        if (from.dimension != to.dimension) return null
        val result = if (from.dimension == "temp") {
            val celsius = when (from.symbol) {
                "°C" -> amount
                "°F" -> (amount - 32.0) * 5.0 / 9.0
                else -> amount - 273.15
            }
            when (to.symbol) {
                "°C" -> celsius
                "°F" -> celsius * 9.0 / 5.0 + 32.0
                else -> celsius + 273.15
            }
        } else {
            amount * from.toBase / to.toBase
        }
        val shown = formatNumber(result) ?: return null
        val src = formatNumber(amount) ?: return null
        return InstantAnswer("$shown ${to.symbol}", "$src ${from.symbol} → ${to.symbol}", "unit")
    }

    fun formatNumber(v: Double): String? {
        if (v.isNaN() || v.isInfinite()) return null
        if (abs(v) >= 1e12) return String.format(java.util.Locale.US, "%.4e", v)
        val bd = BigDecimal(v).round(MathContext(8)).stripTrailingZeros()
        return bd.toPlainString()
    }
}

// ---------------------------------------------------------------------------------------------
// Currency (live rates when online, built-in approximate rates otherwise)
// ---------------------------------------------------------------------------------------------

object CurrencyRates {
    private const val PREFS = "search_currency"
    private const val TTL_MS = 12L * 60 * 60 * 1000

    /** per 1 USD; only used until the first successful download */
    private val builtIn = mapOf(
        "USD" to 1.0, "EUR" to 0.92, "GBP" to 0.79, "JPY" to 150.0, "CAD" to 1.36, "AUD" to 1.52, "CHF" to 0.88,
        "CNY" to 7.2, "INR" to 83.0, "MXN" to 17.0, "BRL" to 5.0, "KRW" to 1330.0, "SEK" to 10.5, "NOK" to 10.7,
        "NZD" to 1.64, "SGD" to 1.34, "HKD" to 7.8, "TRY" to 30.0, "ZAR" to 18.5, "PLN" to 4.0, "RUB" to 92.0,
        "AED" to 3.67, "THB" to 35.5, "PHP" to 56.0
    )

    @Volatile var rates: Map<String, Double> = builtIn
    @Volatile var updatedAt: Long = 0L

    val names: Map<String, String> = mapOf(
        "dollar" to "USD", "dollars" to "USD", "usd" to "USD", "bucks" to "USD", "us dollar" to "USD", "us dollars" to "USD",
        "euro" to "EUR", "euros" to "EUR", "eur" to "EUR",
        "pound" to "GBP", "pounds" to "GBP", "gbp" to "GBP", "sterling" to "GBP",
        "yen" to "JPY", "jpy" to "JPY", "cad" to "CAD", "aud" to "AUD", "chf" to "CHF", "franc" to "CHF", "francs" to "CHF",
        "yuan" to "CNY", "cny" to "CNY", "rmb" to "CNY", "rupee" to "INR", "rupees" to "INR", "inr" to "INR",
        "peso" to "MXN", "pesos" to "MXN", "mxn" to "MXN", "brl" to "BRL", "real" to "BRL", "krw" to "KRW", "won" to "KRW",
        "sek" to "SEK", "nok" to "NOK", "nzd" to "NZD", "sgd" to "SGD", "hkd" to "HKD", "try" to "TRY", "lira" to "TRY",
        "zar" to "ZAR", "rand" to "ZAR", "pln" to "PLN", "zloty" to "PLN", "rub" to "RUB", "ruble" to "RUB", "rubles" to "RUB",
        "aed" to "AED", "dirham" to "AED", "thb" to "THB", "baht" to "THB", "php" to "PHP"
    )

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val json = p.getString("rates", null) ?: return
        try {
            val o = JSONObject(json)
            val m = HashMap<String, Double>()
            for (k in o.keys()) m[k] = o.getDouble(k)
            if (m.containsKey("USD") && m.size > 20) {
                rates = m
                updatedAt = p.getLong("updated", 0L)
            }
        } catch (_: Exception) {
        }
    }

    /** Blocking download; call from a background thread / worker. Returns true when fresh rates were stored. */
    fun refresh(context: Context, force: Boolean = false): Boolean {
        if (!force && System.currentTimeMillis() - updatedAt < TTL_MS && updatedAt > 0) return false
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL("https://open.er-api.com/v6/latest/USD").openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
            }
            if (conn.responseCode != 200) return false
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val r = JSONObject(body).getJSONObject("rates")
            val m = HashMap<String, Double>()
            for (k in r.keys()) m[k] = r.getDouble(k)
            if (m.size < 20 || !m.containsKey("USD")) return false
            rates = m
            updatedAt = System.currentTimeMillis()
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("rates", r.toString())
                .putLong("updated", updatedAt)
                .apply()
            true
        } catch (_: Exception) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    private val pattern = Regex(
        "^\\s*([\\p{Sc}]?)\\s*(-?[0-9]+(?:[.,][0-9]+)?)\\s*([a-zA-Z ]{0,14}?)\\s+(?:to|in|into|->|→)\\s+([a-zA-Z ]{2,14})\\s*$"
    )

    private fun symbolToCode(s: String): String? = when (s) {
        "$" -> "USD"; "€" -> "EUR"; "£" -> "GBP"; "¥" -> "JPY"; "₹" -> "INR"; else -> null
    }

    fun convert(input: String): InstantAnswer? {
        val m = pattern.matchEntire(input) ?: return null
        val amount = m.groupValues[2].replace(',', '.').toDoubleOrNull() ?: return null
        val fromName = m.groupValues[3].trim().lowercase()
        val from = symbolToCode(m.groupValues[1]) ?: names[fromName] ?: return null
        val to = names[m.groupValues[4].trim().lowercase()] ?: return null
        val rf = rates[from] ?: return null
        val rt = rates[to] ?: return null
        val result = amount / rf * rt
        val shown = String.format(java.util.Locale.US, "%,.2f", result)
        val src = UnitConverter.formatNumber(amount) ?: return null
        val fresh = updatedAt > 0
        val note = if (fresh) "" else " • approximate offline rate"
        return InstantAnswer("$shown $to", "$src $from → $to$note", "currency")
    }
}

// ---------------------------------------------------------------------------------------------
// URLs, phone numbers, search bangs
// ---------------------------------------------------------------------------------------------

object PatternDetectors {
    private val url = Regex("^(https?://)?([a-z0-9-]+\\.)+[a-z]{2,}(:[0-9]+)?(/\\S*)?$", RegexOption.IGNORE_CASE)
    private val phone = Regex("^\\+?[0-9][0-9\\s().-]{5,}[0-9]$")

    fun asUrl(input: String): String? {
        val s = input.trim()
        if (s.contains(' ') || !url.matches(s)) return null
        return if (s.startsWith("http://", true) || s.startsWith("https://", true)) s else "https://$s"
    }

    fun asPhone(input: String): String? {
        val s = input.trim()
        if (!phone.matches(s)) return null
        val digits = s.count { it.isDigit() }
        if (digits < 7 || digits > 15) return null
        return s
    }
}

object Bangs {
    class Bang(val name: String, val urlTemplate: String)

    private val table = mapOf(
        "g" to Bang("Google", "https://www.google.com/search?q={q}"),
        "yt" to Bang("YouTube", "https://www.youtube.com/results?search_query={q}"),
        "maps" to Bang("Google Maps", "https://www.google.com/maps/search/{q}"),
        "m" to Bang("Google Maps", "https://www.google.com/maps/search/{q}"),
        "w" to Bang("Wikipedia", "https://en.wikipedia.org/wiki/Special:Search?search={q}"),
        "wiki" to Bang("Wikipedia", "https://en.wikipedia.org/wiki/Special:Search?search={q}"),
        "ddg" to Bang("DuckDuckGo", "https://duckduckgo.com/?q={q}"),
        "gh" to Bang("GitHub", "https://github.com/search?q={q}"),
        "r" to Bang("Reddit", "https://www.reddit.com/search/?q={q}"),
        "a" to Bang("Amazon", "https://www.amazon.com/s?k={q}"),
        "amz" to Bang("Amazon", "https://www.amazon.com/s?k={q}"),
        "imdb" to Bang("IMDb", "https://www.imdb.com/find/?q={q}"),
        "so" to Bang("Stack Overflow", "https://stackoverflow.com/search?q={q}"),
        "x" to Bang("X", "https://x.com/search?q={q}"),
        "sp" to Bang("Spotify", "https://open.spotify.com/search/{q}"),
        "tr" to Bang("Google Translate", "https://translate.google.com/?sl=auto&tl=en&text={q}"),
        "news" to Bang("Google News", "https://news.google.com/search?q={q}"),
        "img" to Bang("Google Images", "https://www.google.com/search?tbm=isch&q={q}"),
        "play" to Bang("Google Play", "https://play.google.com/store/search?q={q}&c=apps")
    )

    val all: Map<String, Bang> get() = table

    /** "!yt cats" -> (YouTube, "cats"); "!yt" -> (YouTube, "") */
    fun parse(input: String): Pair<Bang, String>? {
        val s = input.trim()
        if (!s.startsWith("!") || s.length < 2) return null
        val space = s.indexOf(' ')
        val key = (if (space < 0) s.substring(1) else s.substring(1, space)).lowercase()
        val bang = table[key] ?: return null
        val rest = if (space < 0) "" else s.substring(space + 1).trim()
        return bang to rest
    }

    fun url(bang: Bang, q: String): String =
        bang.urlTemplate.replace("{q}", URLEncoder.encode(q, "UTF-8"))
}
