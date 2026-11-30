package com.example.search

import java.text.Normalizer
import kotlin.math.max
import kotlin.math.min

/**
 * Lexical matching: exact, prefix, word-start, initialisms ("ytm" -> YouTube Music), substring, and typo tolerance
 * (Damerau-Levenshtein + Jaro-Winkler). Everything returns 0..1.
 */
object TextMatcher {
    private val diacritics = Regex("\\p{M}+")
    private val nonAlnum = Regex("[^\\p{L}\\p{N}]+")

    fun normalize(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(diacritics, "")
            .lowercase()
            .replace(nonAlnum, " ")
            .trim()

    fun words(norm: String): List<String> = if (norm.isEmpty()) emptyList() else norm.split(' ')

    /** first letter of every whitespace-separated word: "Wi-Fi Settings" -> "ws" */
    private fun initialsByWord(original: String): String =
        original.split(' ', '\t', '\n').filter { it.isNotEmpty() }
            .mapNotNull { w -> w.firstOrNull { it.isLetterOrDigit() } }
            .joinToString("").lowercase()

    /** first letter of every word AND every camelCase/hyphen boundary: "YouTube Music" -> "ytm", "Wi-Fi Settings" -> "wfs" */
    private fun initialsByBoundary(original: String): String {
        val sb = StringBuilder()
        var prev = ' '
        for (c in original) {
            val isStart = c.isLetterOrDigit() && (!prev.isLetterOrDigit() || (c.isUpperCase() && prev.isLowerCase()))
            if (isStart) sb.append(c.lowercaseChar())
            prev = c
        }
        return sb.toString()
    }

    /** Best match score of [query] against [title] and its [aliases]. */
    fun score(query: String, title: String, aliases: List<String> = emptyList()): Float {
        val qn = normalize(query)
        if (qn.isEmpty()) return 0f
        var best = scoreOne(qn, title)
        for (a in aliases) {
            if (best >= 0.98f) break
            best = max(best, scoreOne(qn, a) * 0.94f)
        }
        return best
    }

    private fun scoreOne(qn: String, original: String): Float {
        val tn = normalize(original)
        if (tn.isEmpty()) return 0f
        if (tn == qn) return 1f
        val qCompact = qn.replace(" ", "")
        val tCompact = tn.replace(" ", "")
        if (tCompact == qCompact) return 0.98f
        if (tn.startsWith(qn)) return 0.93f

        var best = 0f
        val tw = words(tn)
        val qw = words(qn)

        // every query word starts a different title word ("vid edit" -> "Video Editor")
        val prefixIdx = wordPrefixIndex(qw, tw)
        if (prefixIdx >= 0) best = max(best, 0.86f - 0.025f * min(prefixIdx, 4))

        // initialisms
        if (qCompact.length >= 2) {
            val byWord = initialsByWord(original)
            val byBoundary = initialsByBoundary(original)
            if (byWord == qCompact || byBoundary == qCompact) best = max(best, 0.88f)
            else if (qCompact.length >= 3 && (byWord.startsWith(qCompact) || byBoundary.startsWith(qCompact))) best = max(best, 0.8f)
        }

        if (tn.contains(qn)) best = max(best, 0.62f + 0.1f * (qn.length.toFloat() / tn.length))
        if (tCompact.contains(qCompact) && qCompact.length >= 3) best = max(best, 0.58f)

        if (best >= 0.8f) return best

        // typo tolerance
        if (qCompact.length >= 3) {
            best = max(best, fuzzy(qn, qCompact, tw, tCompact))
        }
        return best
    }

    /** index of the first title word matched, or -1 when some query word doesn't start a distinct title word */
    private fun wordPrefixIndex(qw: List<String>, tw: List<String>): Int {
        if (qw.isEmpty() || tw.isEmpty()) return -1
        val used = BooleanArray(tw.size)
        var first = -1
        for (q in qw) {
            var found = -1
            for (i in tw.indices) {
                if (!used[i] && tw[i].startsWith(q)) { found = i; break }
            }
            if (found < 0) return -1
            used[found] = true
            if (first < 0 || found < first) first = found
        }
        return first
    }

    private fun fuzzy(qn: String, qCompact: String, tw: List<String>, tCompact: String): Float {
        var best = 0f
        val allowed = when {
            qCompact.length <= 4 -> 1
            qCompact.length <= 7 -> 2
            else -> 3
        }
        if (!qn.contains(' ')) {
            for (w in tw) {
                if (kotlin.math.abs(w.length - qCompact.length) > allowed + 3) continue
                var d = osa(qCompact, w)
                var penalty = 0f
                if (w.length > qCompact.length) {
                    val dp = osa(qCompact, w.substring(0, qCompact.length))
                    if (dp + 0 < d) { d = dp; penalty = 0.05f }
                }
                if (d <= allowed) best = max(best, 0.72f - 0.13f * d - penalty)
                if (qCompact.length >= 4) {
                    val jw = jaroWinkler(qCompact, w)
                    if (jw >= 0.9f) best = max(best, 0.5f + (jw - 0.9f) * 2f)
                }
            }
        } else {
            val head = if (tCompact.length > qCompact.length) tCompact.substring(0, qCompact.length) else tCompact
            val d = osa(qCompact, head)
            if (d <= allowed) best = max(best, 0.68f - 0.13f * d)
        }
        return best
    }

    /** Optimal string alignment distance (Damerau-Levenshtein restricted: adjacent swaps count as one edit). */
    fun osa(a: String, b: String): Int {
        val n = a.length
        val m = b.length
        if (n == 0) return m
        if (m == 0) return n
        val d = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) d[i][0] = i
        for (j in 0..m) d[0][j] = j
        for (i in 1..n) {
            for (j in 1..m) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = min(min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    v = min(v, d[i - 2][j - 2] + 1)
                }
                d[i][j] = v
            }
        }
        return d[n][m]
    }

    fun jaroWinkler(s1: String, s2: String): Float {
        if (s1 == s2) return 1f
        val l1 = s1.length
        val l2 = s2.length
        if (l1 == 0 || l2 == 0) return 0f
        val range = max(max(l1, l2) / 2 - 1, 0)
        val m1 = BooleanArray(l1)
        val m2 = BooleanArray(l2)
        var matches = 0
        for (i in 0 until l1) {
            val lo = max(0, i - range)
            val hi = min(i + range + 1, l2)
            for (j in lo until hi) {
                if (!m2[j] && s1[i] == s2[j]) {
                    m1[i] = true; m2[j] = true; matches++
                    break
                }
            }
        }
        if (matches == 0) return 0f
        var t = 0
        var k = 0
        for (i in 0 until l1) {
            if (m1[i]) {
                while (!m2[k]) k++
                if (s1[i] != s2[k]) t++
                k++
            }
        }
        val m = matches.toFloat()
        val jaro = (m / l1 + m / l2 + (m - t / 2f) / m) / 3f
        var prefix = 0
        while (prefix < min(4, min(l1, l2)) && s1[prefix] == s2[prefix]) prefix++
        return jaro + prefix * 0.1f * (1f - jaro)
    }
}
