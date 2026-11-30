package com.example.search

import com.example.search.db.EmbeddingDao
import com.example.search.db.IndexedItem
import com.example.search.db.ItemDao
import com.example.search.db.ItemEmbedding
import java.util.concurrent.ConcurrentHashMap

/**
 * All vectors in memory as flat int8 arrays. Search is a dot product against every vector (vectors are unit length, so
 * that IS cosine similarity); tens of thousands of items take a few milliseconds.
 */
class VectorIndex {
    @Volatile private var engine: String = ""
    private val vectors = ConcurrentHashMap<String, ByteArray>()
    @Volatile private var snapshot: Snapshot? = null

    private class Snapshot(val keys: Array<String>, val data: ByteArray, val dim: Int)

    val size: Int get() = vectors.size

    fun reset(engineName: String) {
        engine = engineName
        vectors.clear()
        snapshot = null
    }

    fun put(key: String, vec: ByteArray) {
        vectors[key] = vec
        snapshot = null
    }

    fun putAll(rows: List<ItemEmbedding>) {
        for (r in rows) vectors[r.itemKey] = r.vec
        snapshot = null
    }

    fun remove(keys: Collection<String>) {
        for (k in keys) vectors.remove(k)
        snapshot = null
    }

    fun retainOnly(keys: Set<String>) {
        val it = vectors.keys.iterator()
        var changed = false
        while (it.hasNext()) {
            if (it.next() !in keys) { it.remove(); changed = true }
        }
        if (changed) snapshot = null
    }

    private fun snapshot(): Snapshot? {
        snapshot?.let { return it }
        synchronized(this) {
            snapshot?.let { return it }
            if (vectors.isEmpty()) return null
            val dim = vectors.values.first().size
            val keys = ArrayList<String>(vectors.size)
            val out = java.io.ByteArrayOutputStream(vectors.size * dim)
            for ((k, v) in vectors) {
                if (v.size != dim) continue
                keys.add(k)
                out.write(v)
            }
            val s = Snapshot(keys.toTypedArray(), out.toByteArray(), dim)
            snapshot = s
            return s
        }
    }

    /** Top [topK] keys by cosine similarity with [query], best first, all at least [minScore]. */
    fun search(query: FloatArray, topK: Int, minScore: Float): List<Pair<String, Float>> {
        val s = snapshot() ?: return emptyList()
        if (query.size != s.dim) return emptyList()
        val bestScores = FloatArray(topK) { Float.NEGATIVE_INFINITY }
        val bestIdx = IntArray(topK) { -1 }
        val n = s.keys.size
        val data = s.data
        val dim = s.dim
        var floor = minScore
        for (i in 0 until n) {
            var dot = 0f
            val base = i * dim
            for (d in 0 until dim) dot += data[base + d] * query[d]
            val score = dot / 127f
            if (score < floor) continue
            // insert into the small sorted top-K list
            var pos = topK - 1
            if (score <= bestScores[pos]) continue
            while (pos > 0 && bestScores[pos - 1] < score) {
                bestScores[pos] = bestScores[pos - 1]
                bestIdx[pos] = bestIdx[pos - 1]
                pos--
            }
            bestScores[pos] = score
            bestIdx[pos] = i
            if (bestIdx[topK - 1] >= 0) floor = maxOf(floor, bestScores[topK - 1])
        }
        val out = ArrayList<Pair<String, Float>>(topK)
        for (j in 0 until topK) {
            val idx = bestIdx[j]
            if (idx >= 0) out.add(s.keys[idx] to bestScores[j])
        }
        return out
    }
}

/** Creates and stores the vectors; answers "what is similar to this text". */
interface SemanticIndexer {
    /** loads stored vectors for the active engine into memory */
    suspend fun load()
    /** makes sure every installed app has a vector */
    suspend fun indexApps(apps: List<IndexedApp>)
    /** embeds up to [limit] items that have no (or an outdated) vector; returns how many were embedded */
    suspend fun embedPending(limit: Int): Int
    /** the closest items to [text] */
    suspend fun similar(text: String, topK: Int): List<Pair<String, Float>>
    val minScore: Float
    val ready: Boolean
}

class RoomSemanticIndexer(
    private val items: ItemDao,
    private val embeddings: EmbeddingDao,
    private val engine: EmbeddingEngine,
    private val index: VectorIndex
) : SemanticIndexer {

    @Volatile private var loaded = false
    override val ready: Boolean get() = loaded
    override val minScore: Float get() = engine.minScore

    override suspend fun load() {
        val name = engine.name
        index.reset(name)
        embeddings.deleteOtherEngines(name)
        var offset = 0
        val page = 2000
        while (true) {
            val rows = embeddings.page(name, page, offset)
            if (rows.isEmpty()) break
            index.putAll(rows)
            offset += rows.size
            if (rows.size < page) break
        }
        loaded = true
    }

    override suspend fun indexApps(apps: List<IndexedApp>) {
        val rows = apps.map { a ->
            val body = "${a.category} ${a.keywords}"
            IndexedItem(
                itemKey = "app:${a.appKey}", type = "app", title = a.label, subtitle = a.category,
                body = body, uri = a.appKey, mime = "", aliases = "", stamp = 0L, deep = 1,
                hash = (a.label + "|" + body).hashCode()
            )
        }
        val existing = items.keys("app").toHashSet()
        val current = rows.map { it.itemKey }.toHashSet()
        val stale = existing.filter { it !in current }
        if (stale.isNotEmpty()) {
            stale.chunked(500).forEach { items.deleteKeys(it) }
            embeddings.deleteOrphans()
            index.remove(stale)
        }
        // only touch rows that are new or changed (REPLACE would otherwise rewrite every app at every launch)
        val known = HashMap<String, IndexedItem>()
        rows.map { it.itemKey }.chunked(800).forEach { chunk -> items.byKeys(chunk).forEach { known[it.itemKey] = it } }
        val changed = rows.filter { known[it.itemKey]?.hash != it.hash }
        if (changed.isNotEmpty()) items.upsert(changed)
        embedPending(400)
    }

    override suspend fun embedPending(limit: Int): Int {
        if (limit <= 0) return 0
        val pending = items.needingEmbedding(engine.name, limit)
        if (pending.isEmpty()) return 0
        val out = ArrayList<ItemEmbedding>(pending.size)
        for (item in pending) {
            val text = buildString {
                append(item.title)
                if (item.subtitle.isNotBlank()) append(". ").append(item.subtitle)
                if (item.body.isNotBlank()) append(". ").append(item.body.take(500))
            }
            val v = engine.embed(text) ?: continue
            val q = VectorCodec.quantize(v)
            out.add(ItemEmbedding(item.itemKey, engine.name, v.size, item.hash, q))
        }
        if (out.isNotEmpty()) {
            embeddings.upsert(out)
            index.putAll(out)
        }
        return out.size
    }

    override suspend fun similar(text: String, topK: Int): List<Pair<String, Float>> {
        if (!ready || index.size == 0) return emptyList()
        val q = engine.embed(text) ?: return emptyList()
        return index.search(q, topK, engine.minScore)
    }
}
