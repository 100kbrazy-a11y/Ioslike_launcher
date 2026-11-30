package com.example.search

import java.util.Calendar

/** A date range found inside a query ("last week", "november 2025", "yesterday"), in epoch SECONDS, plus the words that made it. */
class TimeFilter(val fromSec: Long, val toSec: Long, val words: Set<String>)

object TimeQuery {
    private val months = listOf("january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december")
    private val shortMonths = months.map { it.take(3) }
    private val unambiguousShort = setOf("jan", "feb", "apr", "jun", "jul", "aug", "sep", "sept", "oct", "nov", "dec")

    private fun startOfDay(c: Calendar): Calendar = (c.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }

    private fun range(from: Calendar, to: Calendar, words: Set<String>) =
        TimeFilter(from.timeInMillis / 1000, to.timeInMillis / 1000, words)

    fun parse(tokens: List<String>, now: Calendar = Calendar.getInstance()): TimeFilter? {
        if (tokens.isEmpty()) return null
        val t = tokens
        val today = startOfDay(now)
        fun addDays(c: Calendar, d: Int) = (c.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, d) }
        val endOfToday = addDays(today, 1)

        // "last 3 days / weeks / months"
        for (i in 0 until t.size - 2) {
            if (t[i] == "last" || t[i] == "past") {
                val n = t[i + 1].toIntOrNull() ?: continue
                val unit = t[i + 2].removeSuffix("s")
                val from = when (unit) {
                    "day" -> addDays(today, -n)
                    "week" -> addDays(today, -7 * n)
                    "month" -> (today.clone() as Calendar).apply { add(Calendar.MONTH, -n) }
                    "year" -> (today.clone() as Calendar).apply { add(Calendar.YEAR, -n) }
                    else -> continue
                }
                return range(from, endOfToday, setOf(t[i], t[i + 1], t[i + 2]))
            }
        }
        // "last/this week|month|year"
        for (i in 0 until t.size - 1) {
            if ((t[i] == "last" || t[i] == "this" || t[i] == "past") && t[i + 1] in setOf("week", "month", "year")) {
                val words = setOf(t[i], t[i + 1])
                val thisPeriodStart = (today.clone() as Calendar).apply {
                    when (t[i + 1]) {
                        "week" -> set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
                        "month" -> set(Calendar.DAY_OF_MONTH, 1)
                        else -> set(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                if (t[i] == "this") return range(thisPeriodStart, endOfToday, words)
                if (t[i] == "past") return range(addDays(today, when (t[i + 1]) { "week" -> -7; "month" -> -30; else -> -365 }), endOfToday, words)
                val prevStart = (thisPeriodStart.clone() as Calendar).apply {
                    when (t[i + 1]) {
                        "week" -> add(Calendar.DAY_OF_YEAR, -7)
                        "month" -> add(Calendar.MONTH, -1)
                        else -> add(Calendar.YEAR, -1)
                    }
                }
                return range(prevStart, thisPeriodStart, words)
            }
        }
        for (w in t) {
            when (w) {
                "today" -> return range(today, endOfToday, setOf(w))
                "yesterday" -> return range(addDays(today, -1), today, setOf(w))
                "recent", "recently", "latest", "newest" -> return range(addDays(today, -30), endOfToday, setOf(w))
            }
        }
        // "november", "nov 2025", "2024"
        for ((i, w) in t.withIndex()) {
            val m = months.indexOf(w).takeIf { it >= 0 } ?: (if (w in unambiguousShort) shortMonths.indexOf(w.take(3)) else -1)
            if (m >= 0) {
                val yearTok = t.getOrNull(i + 1)?.toIntOrNull()?.takeIf { it in 1990..2100 }
                val words = if (yearTok != null) setOf(w, yearTok.toString()) else setOf(w)
                var year = yearTok ?: now.get(Calendar.YEAR)
                if (yearTok == null && m > now.get(Calendar.MONTH)) year -= 1 // "december" in november means last december
                val from = Calendar.getInstance().apply { clear(); set(year, m, 1) }
                val to = (from.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                return range(from, to, words)
            }
        }
        for (w in t) {
            val y = w.toIntOrNull() ?: continue
            if (y in 1990..2100 && w.length == 4) {
                val from = Calendar.getInstance().apply { clear(); set(y, 0, 1) }
                val to = Calendar.getInstance().apply { clear(); set(y + 1, 0, 1) }
                return range(from, to, setOf(w))
            }
        }
        return null
    }
}
