package com.example.search

import com.example.search.db.FrecencyDao
import com.example.search.db.FrecencyEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ln
import kotlin.math.pow

/** Remembers what the user opens. Reads are in-memory; writes go to Room in the background. */
class FrecencyStore(private val dao: FrecencyDao, private val scope: CoroutineScope) {
    private val map = ConcurrentHashMap<String, FrecencyEntry>()

    init {
        scope.launch(Dispatchers.IO) {
            try {
                dao.deleteOlderThan(System.currentTimeMillis() - 180L * DAY_MS)
                for (e in dao.all()) map[e.itemKey] = e
            } catch (_: Exception) {
            }
        }
    }

    fun snapshot(): Map<String, FrecencyEntry> = map

    fun record(id: String) {
        val now = System.currentTimeMillis()
        val old = map[id]
        val updated = FrecencyEntry(id, (old?.count ?: 0) + 1, now)
        map[id] = updated
        scope.launch(Dispatchers.IO) {
            try { dao.upsert(updated) } catch (_: Exception) {}
        }
    }

    companion object { const val DAY_MS = 24L * 60 * 60 * 1000 }
}

/**
 * Merges lexical (keyword / initialism / typo) and semantic (vector) candidates into one ordered list.
 *
 *  score = (0.62 * lexical + 0.30 * semantic + 0.08 * reciprocal-rank-fusion + boost) * typePrior * frecency
 *
 * Reciprocal Rank Fusion rewards items that rank well in BOTH lists, so a result that matches the words and the meaning
 * beats one that only matches one of them.
 */
class ResultRanker {

    private class Merged(
        var c: Candidate,
        var lexical: Float,
        var semantic: Float
    )

    fun rank(
        query: ParsedQuery,
        candidates: List<Candidate>,
        frecency: Map<String, FrecencyEntry>,
        semanticMin: Float,
        now: Long = System.currentTimeMillis()
    ): List<SearchResult> {
        if (query.isEmpty || candidates.isEmpty()) return emptyList()

        // 1. merge candidates that describe the same thing (the app provider and the vector search both find "app:x")
        val merged = LinkedHashMap<String, Merged>()
        for (c in candidates) {
            val lex = c.lexicalOverride ?: TextMatcher.score(query.raw, c.title, c.aliases)
            val existing = merged[c.id]
            if (existing == null) {
                merged[c.id] = Merged(c, lex, c.semantic)
            } else {
                existing.lexical = maxOf(existing.lexical, lex)
                existing.semantic = maxOf(existing.semantic, c.semantic)
                if (c.pinned && !existing.c.pinned) existing.c = c
                else if (existing.c.aliases.isEmpty() && c.aliases.isNotEmpty()) existing.c = existing.c.copy(aliases = c.aliases)
            }
        }

        // 2. drop weak candidates
        val kept = merged.values.filter { it.c.pinned || it.lexical >= LEXICAL_MIN || it.semantic >= semanticMin }

        // 3. reciprocal rank fusion between the two orderings
        val lexRank = HashMap<String, Int>()
        kept.filter { it.lexical >= LEXICAL_MIN }
            .sortedByDescending { it.lexical }
            .forEachIndexed { i, m -> lexRank[m.c.id] = i }
        val semRank = HashMap<String, Int>()
        kept.filter { it.semantic >= semanticMin }
            .sortedByDescending { it.semantic }
            .forEachIndexed { i, m -> semRank[m.c.id] = i }
        val maxRrf = 2f / (RRF_K + 1f)

        // 4. final score
        val scored = ArrayList<SearchResult>(kept.size)
        for (m in kept) {
            val c = m.c
            val rrf = (lexRank[c.id]?.let { 1f / (RRF_K + it + 1f) } ?: 0f) +
                (semRank[c.id]?.let { 1f / (RRF_K + it + 1f) } ?: 0f)
            val semNorm = if (m.semantic >= semanticMin) {
                0.1f + 0.9f * ((m.semantic - semanticMin) / (1f - semanticMin)).coerceIn(0f, 1f)
            } else 0f
            val blend = 0.62f * m.lexical + 0.30f * semNorm + 0.08f * (rrf / maxRrf)
            val fr = frecencyMultiplier(frecency[c.id], now)
            val score = if (c.pinned) 10f - c.type.order * 0.01f + m.lexical
            else (blend + c.boost) * typePrior(c.type) * (if (m.lexical >= 0.5f) fr else 1f + (fr - 1f) * 0.3f)
            val badge = c.badge ?: if (m.lexical < LEXICAL_MIN && m.semantic >= semanticMin) "related" else null
            scored.add(SearchResult(c.id, c.type, c.title, c.subtitle, c.action, score, badge, c.extra))
        }

        // 5. order, with a per-section cap so one source can't flood the list
        val sorted = scored.sortedWith(
            compareByDescending<SearchResult> { it.score }
                .thenBy { it.title.length }
                .thenBy { it.title.lowercase() }
        )
        val perType = HashMap<ResultType, Int>()
        val out = ArrayList<SearchResult>()
        for (r in sorted) {
            val n = perType.getOrDefault(r.type, 0)
            if (n >= cap(r.type)) continue
            perType[r.type] = n + 1
            out.add(r)
        }
        return out
    }

    private fun frecencyMultiplier(e: FrecencyEntry?, now: Long): Float {
        if (e == null || e.count <= 0) return 1f
        val ageDays = ((now - e.lastUsed).coerceAtLeast(0L)).toDouble() / FrecencyStore.DAY_MS
        val decay = 0.5.pow(ageDays / 14.0).coerceAtLeast(0.2)
        val lift = (0.14 * ln(1.0 + e.count)).coerceAtMost(0.5) * decay
        return (1.0 + lift).toFloat()
    }

    private fun typePrior(t: ResultType): Float = when (t) {
        ResultType.APP -> 1.0f
        ResultType.CONTACT -> 1.0f
        ResultType.SETTING -> 0.96f
        ResultType.EVENT -> 0.95f
        ResultType.SHORTCUT -> 0.93f
        ResultType.PHOTO -> 0.92f
        ResultType.FILE -> 0.9f
        ResultType.SCREENSHOT -> 0.85f
        ResultType.BANG -> 1.0f
        ResultType.WEB -> 0.5f
        ResultType.INSTANT -> 1.0f
    }

    private fun cap(t: ResultType): Int = when (t) {
        ResultType.APP -> 10
        ResultType.SHORTCUT -> 5
        ResultType.SETTING -> 5
        ResultType.CONTACT -> 6
        ResultType.EVENT -> 5
        ResultType.PHOTO -> 24
        ResultType.FILE -> 8
        ResultType.SCREENSHOT -> 6
        ResultType.BANG -> 4
        ResultType.WEB -> 5
        ResultType.INSTANT -> 4
    }

    companion object {
        const val LEXICAL_MIN = 0.45f
        const val RRF_K = 60f
    }
}
