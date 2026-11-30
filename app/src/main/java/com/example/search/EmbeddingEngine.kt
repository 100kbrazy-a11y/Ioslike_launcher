package com.example.search

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt

/** Turns text into a unit-length vector so similar meanings have a high dot product. */
interface EmbeddingEngine {
    /** stored next to every vector; vectors from a different engine are ignored and re-created */
    val name: String
    val dim: Int
    /** true when a trained neural model is running, false for the built-in feature-hashing fallback */
    val isNeural: Boolean
    /** cosine similarity needed before a vector match is shown */
    val minScore: Float
    suspend fun embed(text: String): FloatArray?
    fun close()
}

/** Int8 storage for unit vectors: 1 byte per dimension, ~4x smaller than floats, still precise enough for ranking. */
object VectorCodec {
    fun quantize(v: FloatArray): ByteArray {
        val out = ByteArray(v.size)
        for (i in v.indices) out[i] = (v[i].coerceIn(-1f, 1f) * 127f).toInt().toByte()
        return out
    }

    fun dequantize(b: ByteArray): FloatArray {
        val out = FloatArray(b.size)
        for (i in b.indices) out[i] = b[i] / 127f
        return out
    }

    fun normalize(v: FloatArray): FloatArray {
        var n = 0.0
        for (x in v) n += x * x
        val inv = if (n > 1e-12) (1.0 / sqrt(n)).toFloat() else 0f
        for (i in v.indices) v[i] *= inv
        return v
    }
}

// ---------------------------------------------------------------------------------------------
// Built-in embedder: feature hashing over words, word stems, character trigrams and concept groups.
// No model file, works offline from the first launch, and is the fallback if the neural model is missing.
// ---------------------------------------------------------------------------------------------

class HashingEmbeddingEngine(override val dim: Int = 256) : EmbeddingEngine {
    override val name = "hash-v1-$dim"
    override val isNeural = false
    override val minScore = 0.32f

    override suspend fun embed(text: String): FloatArray? = embedSync(text)

    fun embedSync(text: String): FloatArray? {
        val norm = TextMatcher.normalize(text)
        if (norm.isEmpty()) return null
        val v = FloatArray(dim)
        val words = TextMatcher.words(norm).take(80)
        for (w in words) {
            add(v, "w:$w", 1.0f)
            val stem = stem(w)
            if (stem != w) add(v, "w:$stem", 0.8f)
            if (w.length >= 3) {
                val padded = "^$w$"
                for (i in 0..padded.length - 3) add(v, "t:" + padded.substring(i, i + 3), 0.25f)
            }
            for (id in SemanticLexicon.conceptIds(w)) add(v, "c:$id", 0.9f)
            for (id in SemanticLexicon.conceptIds(stem)) add(v, "c:$id", 0.7f)
        }
        // word pairs help phrases like "flight confirmation"
        for (i in 0 until words.size - 1) add(v, "b:${words[i]}_${words[i + 1]}", 0.3f)
        var any = false
        for (x in v) if (x != 0f) { any = true; break }
        if (!any) return null
        return VectorCodec.normalize(v)
    }

    private fun add(v: FloatArray, feature: String, weight: Float) {
        val h = feature.hashCode()
        val mixed = h xor (h ushr 16)
        val idx = (mixed and Int.MAX_VALUE) % dim
        val sign = if ((mixed ushr 5) and 1 == 0) 1f else -1f
        v[idx] += sign * weight
    }

    private fun stem(w: String): String = when {
        w.length > 5 && w.endsWith("ing") -> w.dropLast(3)
        w.length > 4 && w.endsWith("ies") -> w.dropLast(3) + "y"
        w.length > 4 && w.endsWith("es") -> w.dropLast(2)
        w.length > 3 && w.endsWith("ed") -> w.dropLast(2)
        w.length > 3 && w.endsWith("s") && !w.endsWith("ss") -> w.dropLast(1)
        else -> w
    }

    override fun close() {}
}

// ---------------------------------------------------------------------------------------------
// Neural embedder: MediaPipe Text Embedder with the Universal Sentence Encoder (fully offline).
// The model file is packaged as assets/universal_sentence_encoder.tflite. Any failure (file missing,
// unsupported device, native library problem) is caught and the app uses the hashing embedder instead.
// ---------------------------------------------------------------------------------------------

class MediaPipeEmbeddingEngine private constructor(
    private val embedder: com.google.mediapipe.tasks.text.textembedder.TextEmbedder,
    override val dim: Int
) : EmbeddingEngine {
    override val name = "mediapipe-use-$dim"
    override val isNeural = true
    override val minScore = 0.5f
    private val lock = Mutex()

    override suspend fun embed(text: String): FloatArray? = lock.withLock {
        withContext(Dispatchers.Default) {
            try {
                val clipped = if (text.length > 600) text.substring(0, 600) else text
                val result = embedder.embed(clipped)
                val e = result.embeddingResult().embeddings().firstOrNull()?.floatEmbedding() ?: return@withContext null
                VectorCodec.normalize(e.copyOf())
            } catch (_: Throwable) {
                null
            }
        }
    }

    override fun close() {
        try { embedder.close() } catch (_: Throwable) {}
    }

    companion object {
        const val MODEL_ASSET = "universal_sentence_encoder.tflite"

        fun hasModel(context: Context): Boolean =
            try { context.assets.list("")?.contains(MODEL_ASSET) == true } catch (_: Throwable) { false }

        /** Returns null when the model can't run on this device. */
        fun create(context: Context): MediaPipeEmbeddingEngine? {
            return try {
                if (!hasModel(context)) return null
                val base = com.google.mediapipe.tasks.core.BaseOptions.builder()
                    .setModelAssetPath(MODEL_ASSET)
                    .build()
                val options = com.google.mediapipe.tasks.text.textembedder.TextEmbedder.TextEmbedderOptions.builder()
                    .setBaseOptions(base)
                    .setL2Normalize(true)
                    .build()
                val embedder = com.google.mediapipe.tasks.text.textembedder.TextEmbedder.createFromOptions(context, options)
                // probe once to learn the vector size and prove the model works
                val probe = embedder.embed("hello world").embeddingResult().embeddings().firstOrNull()?.floatEmbedding()
                if (probe == null || probe.isEmpty() || probe.all { abs(it) < 1e-9f }) {
                    embedder.close()
                    null
                } else {
                    MediaPipeEmbeddingEngine(embedder, probe.size)
                }
            } catch (_: Throwable) {
                null
            }
        }
    }
}

/** Picks the neural model when it runs, otherwise the built-in embedder. Decided once, on first use. */
class AdaptiveEmbeddingEngine(private val context: Context) : EmbeddingEngine {
    @Volatile private var chosen: EmbeddingEngine? = null
    private val delegate: EmbeddingEngine by lazy {
        (MediaPipeEmbeddingEngine.create(context.applicationContext) ?: HashingEmbeddingEngine()).also { chosen = it }
    }

    /** true only once the model has actually loaded; never blocks (safe to call from the UI) */
    val isNeuralLoaded: Boolean get() = chosen?.isNeural == true

    override val name: String get() = delegate.name
    override val dim: Int get() = delegate.dim
    override val isNeural: Boolean get() = delegate.isNeural
    override val minScore: Float get() = delegate.minScore

    /** Loads the model (can take a moment). Call from a background thread before the first query. */
    suspend fun warmUp() = withContext(Dispatchers.Default) { delegate.name }

    override suspend fun embed(text: String): FloatArray? = delegate.embed(text)
    override fun close() = delegate.close()
}
