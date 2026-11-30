package com.example.search.index

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.zip.ZipInputStream
import kotlin.coroutines.resume

/**
 * Pulls searchable text out of a file: plain text, .docx, PDFs and screenshots (the last two through on-device OCR).
 * Everything is best-effort and bounded; a file that can't be read just ends up with no extra text.
 */
class TextExtractor(private val context: Context) {

    private val recognizer by lazy {
        try {
            com.google.mlkit.vision.text.TextRecognition.getClient(
                com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS
            )
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun extract(uri: String, mime: String, name: String, type: String, ocr: Boolean): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return try {
            when {
                type == "photo" -> labelPhoto(Uri.parse(uri))
                type == "screenshot" -> if (ocr) ocrImage(Uri.parse(uri)) else ""
                ext == "pdf" || mime == "application/pdf" -> pdf(Uri.parse(uri), ocr)
                ext == "docx" -> docx(Uri.parse(uri))
                mime.startsWith("text/") || ext in setOf("txt", "md", "csv", "log", "json") -> plain(Uri.parse(uri))
                else -> ""
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            ""
        }.let { clean(it) }
    }

    private fun clean(s: String): String = s.replace(Regex("\\s+"), " ").trim().take(MAX_CHARS)

    private fun plain(uri: Uri): String =
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(8 * 1024)
            val n = input.read(buf)
            if (n <= 0) "" else String(buf, 0, n, Charsets.UTF_8)
        }.orEmpty()

    private fun docx(uri: Uri): String {
        val input = context.contentResolver.openInputStream(uri) ?: return ""
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val bytes = ByteArray(160 * 1024)
                    var total = 0
                    while (total < bytes.size) {
                        val r = zip.read(bytes, total, bytes.size - total)
                        if (r <= 0) break
                        total += r
                    }
                    val xml = String(bytes, 0, total, Charsets.UTF_8)
                    return xml.replace(Regex("</w:p>"), " ").replace(Regex("<[^>]+>"), "")
                }
                entry = zip.nextEntry
            }
        }
        return ""
    }

    private suspend fun pdf(uri: Uri, ocr: Boolean): String {
        if (!ocr || recognizer == null) return ""
        val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: return ""
        val sb = StringBuilder()
        pfd.use { fd ->
            PdfRenderer(fd).use { renderer ->
                val pages = minOf(renderer.pageCount, 2)
                for (i in 0 until pages) {
                    renderer.openPage(i).use { page ->
                        val scale = 1200f / maxOf(page.width, 1)
                        val w = (page.width * scale).toInt().coerceIn(200, 1600)
                        val h = (page.height * scale).toInt().coerceIn(200, 2200)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        try {
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            sb.append(recognize(bmp)).append(' ')
                        } finally {
                            bmp.recycle()
                        }
                    }
                }
            }
        }
        return sb.toString()
    }

    private val labeler by lazy {
        try {
            com.google.mlkit.vision.label.ImageLabeling.getClient(
                com.google.mlkit.vision.label.defaults.ImageLabelerOptions.Builder().setConfidenceThreshold(0.6f).build()
            )
        } catch (_: Throwable) {
            null
        }
    }

    /** "Beach, Sky, Sunset": what the picture shows, from the on-device image labeler. */
    private suspend fun labelPhoto(uri: Uri): String {
        val l = labeler ?: return ""
        val bmp = decode(uri, 640) ?: return ""
        return try {
            suspendCancellableCoroutine<String> { cont ->
                try {
                    l.process(com.google.mlkit.vision.common.InputImage.fromBitmap(bmp, 0))
                        .addOnSuccessListener { labels ->
                            if (cont.isActive) cont.resume(labels.sortedByDescending { it.confidence }.take(8).joinToString(", ") { it.text })
                        }
                        .addOnFailureListener { if (cont.isActive) cont.resume("") }
                } catch (_: Throwable) {
                    if (cont.isActive) cont.resume("")
                }
            }
        } finally {
            bmp.recycle()
        }
    }

    private fun decode(uri: Uri, maxSide: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        if (opts.outWidth <= 0) return null
        var sample = 1
        while (maxOf(opts.outWidth, opts.outHeight) / (sample * 2) >= maxSide) sample *= 2
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }

    private suspend fun ocrImage(uri: Uri): String {
        if (recognizer == null) return ""
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        if (opts.outWidth <= 0) return ""
        var sample = 1
        while (maxOf(opts.outWidth, opts.outHeight) / sample > 1800) sample *= 2
        val decode = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decode) } ?: return ""
        return try { recognize(bmp) } finally { bmp.recycle() }
    }

    private suspend fun recognize(bmp: Bitmap): String = suspendCancellableCoroutine { cont ->
        val r = recognizer
        if (r == null) { cont.resume(""); return@suspendCancellableCoroutine }
        try {
            r.process(com.google.mlkit.vision.common.InputImage.fromBitmap(bmp, 0))
                .addOnSuccessListener { if (cont.isActive) cont.resume(it.text) }
                .addOnFailureListener { if (cont.isActive) cont.resume("") }
        } catch (_: Throwable) {
            if (cont.isActive) cont.resume("")
        }
    }

    fun close() {
        try { recognizer?.close() } catch (_: Throwable) {}
        try { labeler?.close() } catch (_: Throwable) {}
    }

    companion object { const val MAX_CHARS = 6000 }
}

/** Fills in the text of files that were only indexed by name so far. Runs from WorkManager, never in the foreground. */
class DeepIndexer(
    private val db: com.example.search.db.SearchDatabase,
    private val extractor: TextExtractor,
    private val prefs: com.example.search.SearchPrefs
) {
    /** processes up to [maxItems] files or until [deadlineMs] (uptime clock); returns how many were handled */
    suspend fun run(maxItems: Int, deadlineMs: Long): Int {
        var done = 0
        while (done < maxItems && android.os.SystemClock.elapsedRealtime() < deadlineMs) {
            val batch = db.items().pendingDeep(10)
            if (batch.isEmpty()) break
            for (item in batch) {
                if (android.os.SystemClock.elapsedRealtime() >= deadlineMs) return done
                val text = extractor.extract(item.uri, item.mime, item.title, item.type, prefs.ocr)
                val body = text
                db.items().updateBody(item.itemKey, body, (item.title + "|" + item.subtitle + "|" + body.take(500)).hashCode())
                done++
            }
        }
        return done
    }
}
