package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.IconPackMode
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class ProcessedIconPair(
    val fittedIcon: ImageBitmap,
    val foregroundGlyph: ImageBitmap
)

object SquircleIconProcessor {

    private const val ICON_SIZE = 160
    private val memoryCache = ConcurrentHashMap<String, ProcessedIconPair>()

    private fun buildCacheKey(
        packageName: String,
        iconPackMode: IconPackMode,
        customIconPackPackage: String?
    ): String {
        if (packageName.isBlank()) return ""
        val customSuffix = customIconPackPackage?.takeIf { it.isNotBlank() } ?: "builtin"
        return "${packageName}_${iconPackMode.name}_$customSuffix"
    }

    fun getCachedPair(
        packageName: String,
        iconPackMode: IconPackMode,
        customIconPackPackage: String? = null
    ): ProcessedIconPair? {
        val key = buildCacheKey(packageName, iconPackMode, customIconPackPackage)
        if (key.isEmpty()) return null
        return memoryCache[key]
    }

    fun processIconPair(
        drawable: Drawable?,
        packageName: String = "",
        label: String = "",
        iconPackMode: IconPackMode = IconPackMode.COLOR_OS,
        customIconPackPackage: String? = null,
        diskCacheDir: File? = null
    ): ProcessedIconPair? {
        val cacheKey = buildCacheKey(packageName, iconPackMode, customIconPackPackage)
        if (cacheKey.isNotEmpty()) {
            memoryCache[cacheKey]?.let { return it }
        }

        // 1. Check disk cache if available
        if (cacheKey.isNotEmpty() && diskCacheDir != null) {
            val safeName = cacheKey.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val fullFile = File(diskCacheDir, "${safeName}_full.png")
            val fgFile = File(diskCacheDir, "${safeName}_fg.png")
            if (fullFile.exists() && fgFile.exists()) {
                val loadedPair = runCatching {
                    val fullBmp = BitmapFactory.decodeFile(fullFile.absolutePath)
                    val fgBmp = BitmapFactory.decodeFile(fgFile.absolutePath)
                    if (fullBmp != null && fgBmp != null) {
                        ProcessedIconPair(fullBmp.asImageBitmap(), fgBmp.asImageBitmap())
                    } else null
                }.getOrNull()
                if (loadedPair != null) {
                    memoryCache[cacheKey] = loadedPair
                    return loadedPair
                }
            }
        }

        // 2. Built-in ColorOS or Minimal Line vector packs (ONLY when no 3rd-party custom pack is active
        //    AND iconPackMode is COLOR_OS or MINIMAL_LINE — or for synthetic internal IslandOS apps!)
        val isInternalLauncherApp = packageName == com.example.model.LauncherInternalApps.LAUNCHER_SETTINGS_PACKAGE
        val matchedGlyph = if (customIconPackPackage.isNullOrBlank()) {
            ColorOsIconPack.matchGlyph(packageName, label)
        } else null

        if (matchedGlyph != null &&
            (iconPackMode == IconPackMode.COLOR_OS ||
                iconPackMode == IconPackMode.MINIMAL_LINE ||
                (isInternalLauncherApp && drawable == null))
        ) {
            return runCatching {
                val fullBmp = if (iconPackMode == IconPackMode.MINIMAL_LINE) {
                    ColorOsIconPack.renderMinimalLineIcon(matchedGlyph)
                } else {
                    ColorOsIconPack.renderCustomIcon(matchedGlyph)
                }
                val rawFgBmp = ColorOsIconPack.renderForegroundGlyph(matchedGlyph)
                val fgBmp = smoothShadedForegroundGlyph(rawFgBmp, fullBmp)
                saveToDiskAsync(cacheKey, fullBmp, fgBmp, diskCacheDir)
                ProcessedIconPair(
                    fittedIcon = fullBmp.asImageBitmap(),
                    foregroundGlyph = fgBmp.asImageBitmap()
                ).also {
                    if (cacheKey.isNotEmpty()) memoryCache[cacheKey] = it
                }
            }.getOrNull()
        }

        if (drawable == null) return null

        return runCatching {
            val baseBitmap: Bitmap
            val rawFgBitmap: Bitmap

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
                baseBitmap = renderAdaptiveIcon(drawable)
                rawFgBitmap = extractAdaptiveForeground(drawable)
            } else {
                baseBitmap = renderLegacyIconWithEdgeFill(drawable)
                rawFgBitmap = extractLegacyForeground(baseBitmap)
            }

            val finalFullBitmap = when {
                !customIconPackPackage.isNullOrBlank() -> baseBitmap
                iconPackMode == IconPackMode.MINIMAL_LINE -> renderMinimalLineFromGlyph(rawFgBitmap)
                iconPackMode == IconPackMode.COLOR_OS -> applyColorOsFinish(baseBitmap)
                else -> baseBitmap
            }

            saveToDiskAsync(cacheKey, finalFullBitmap, rawFgBitmap, diskCacheDir)

            ProcessedIconPair(
                fittedIcon = finalFullBitmap.asImageBitmap(),
                foregroundGlyph = rawFgBitmap.asImageBitmap()
            ).also {
                if (cacheKey.isNotEmpty()) memoryCache[cacheKey] = it
            }
        }.getOrNull()
    }

    fun processToSquircleBitmap(
        drawable: Drawable?,
        packageName: String = "",
        label: String = "",
        iconPackMode: IconPackMode = IconPackMode.COLOR_OS,
        customIconPackPackage: String? = null
    ): ImageBitmap? {
        return processIconPair(
            drawable = drawable,
            packageName = packageName,
            label = label,
            iconPackMode = iconPackMode,
            customIconPackPackage = customIconPackPackage,
            diskCacheDir = null
        )?.fittedIcon
    }

    fun processForegroundGlyph(
        drawable: Drawable?,
        packageName: String = "",
        label: String = "",
        iconPackMode: IconPackMode = IconPackMode.COLOR_OS,
        customIconPackPackage: String? = null
    ): ImageBitmap? {
        return processIconPair(
            drawable = drawable,
            packageName = packageName,
            label = label,
            iconPackMode = iconPackMode,
            customIconPackPackage = customIconPackPackage,
            diskCacheDir = null
        )?.foregroundGlyph
    }

    private fun renderMinimalLineFromGlyph(fgGlyph: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        drawVerticalGradient(canvas, Color.rgb(26, 31, 48), Color.rgb(13, 16, 26))
        val monoMatrix = ColorMatrix(
            floatArrayOf(
                0.30f, 0.59f, 0.11f, 0f, 38f,
                0.30f, 0.59f, 0.11f, 0f, 42f,
                0.30f, 0.59f, 0.11f, 0f, 52f,
                0f, 0f, 0f, 0.96f, 0f
            )
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(monoMatrix)
        }
        canvas.drawBitmap(fgGlyph, 0f, 0f, paint)
        ColorOsIconPack.applyAquamorphicSheen(canvas)
        return output
    }

    private fun saveToDiskAsync(
        cacheKey: String,
        fullBmp: Bitmap,
        fgBmp: Bitmap,
        diskCacheDir: File?
    ) {
        if (cacheKey.isEmpty() || diskCacheDir == null) return
        runCatching {
            if (!diskCacheDir.exists()) diskCacheDir.mkdirs()
            val safeName = cacheKey.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val fullFile = File(diskCacheDir, "${safeName}_full.png")
            val fgFile = File(diskCacheDir, "${safeName}_fg.png")
            FileOutputStream(fullFile).use { out ->
                fullBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileOutputStream(fgFile).use { out ->
                fgBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
    }

    private fun extractAdaptiveForeground(adaptive: AdaptiveIconDrawable): Bitmap {
        val fgRaw = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        val fgCanvas = Canvas(fgRaw)
        val fg = adaptive.foreground
        if (fg != null) {
            val fgBleed = (ICON_SIZE * 0.18f).toInt()
            fg.bounds = Rect(-fgBleed, -fgBleed, ICON_SIZE + fgBleed, ICON_SIZE + fgBleed)
            fg.draw(fgCanvas)
        }

        val baseGlyph = if (hasTransparentCorners(fgRaw)) {
            normalizeForegroundGlyph(fgRaw)
        } else {
            segmentMainSubjectFromBackground(fgRaw)
        }
        return smoothShadedForegroundGlyph(baseGlyph, fgRaw)
    }

    private fun extractLegacyForeground(fullBitmap: Bitmap): Bitmap {
        val baseGlyph = segmentMainSubjectFromBackground(fullBitmap)
        return smoothShadedForegroundGlyph(baseGlyph, fullBitmap)
    }

    /**
     * Separates the main foreground subject/glyph from the non-main background fill.
     */
    private fun segmentMainSubjectFromBackground(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val (topBg, botBg) = sampleDominantEdgeColors(source)
        val topR = Color.red(topBg)
        val topG = Color.green(topBg)
        val topB = Color.blue(topBg)
        val botR = Color.red(botBg)
        val botG = Color.green(botBg)
        val botB = Color.blue(botBg)

        val outPixels = IntArray(w * h)
        val centerRadius = w * 0.44f
        val cx = w * 0.5f
        val cy = h * 0.5f

        var fgPixelCount = 0

        for (y in 0 until h) {
            val t = y.toFloat() / h.toFloat()
            val bgR = topR + (botR - topR) * t
            val bgG = topG + (botG - topG) * t
            val bgB = topB + (botB - topB) * t

            for (x in 0 until w) {
                val idx = y * w + x
                val c = pixels[idx]
                val a = Color.alpha(c)
                if (a < 20) {
                    outPixels[idx] = Color.TRANSPARENT
                    continue
                }

                val dx = x - cx
                val dy = y - cy
                val distFromCenter = sqrt(dx * dx + dy * dy)
                if (distFromCenter > centerRadius) {
                    outPixels[idx] = Color.TRANSPARENT
                    continue
                }

                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)

                val colorDist = sqrt(
                    (r - bgR) * (r - bgR) +
                        (g - bgG) * (g - bgG) +
                        (b - bgB) * (b - bgB)
                )

                if (colorDist > 22f) {
                    val edgeSoftness = ((colorDist - 22f) / 36f).coerceIn(0f, 1f)
                    val radialFade = if (distFromCenter > centerRadius * 0.84f) {
                        ((centerRadius - distFromCenter) / (centerRadius * 0.16f)).coerceIn(0f, 1f)
                    } else 1f
                    val finalAlpha = (a * edgeSoftness * radialFade).toInt().coerceIn(0, 255)
                    if (finalAlpha > 35) fgPixelCount++

                    val boost = 1.14f
                    val br = (r * boost + 16f).toInt().coerceIn(0, 255)
                    val bg = (g * boost + 16f).toInt().coerceIn(0, 255)
                    val bb = (b * boost + 16f).toInt().coerceIn(0, 255)
                    outPixels[idx] = Color.argb(finalAlpha, br, bg, bb)
                } else {
                    outPixels[idx] = Color.TRANSPARENT
                }
            }
        }

        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        if (fgPixelCount < (w * h) / 35) {
            val canvas = Canvas(output)
            val inset = (w * 0.22f).toInt()
            val dest = Rect(inset, inset, w - inset, h - inset)
            val src = Rect(inset / 2, inset / 2, w - inset / 2, h - inset / 2)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(source, src, dest, paint)
            return output
        }

        output.setPixels(outPixels, 0, w, 0, 0, w, h)
        return output
    }

    private fun normalizeForegroundGlyph(fgRaw: Bitmap): Bitmap {
        val w = fgRaw.width
        val h = fgRaw.height
        val pixels = IntArray(w * h)
        fgRaw.getPixels(pixels, 0, w, 0, 0, w, h)

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = Color.alpha(c)
            if (a > 10) {
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                val lum = (0.299f * r + 0.587f * g + 0.114f * b)
                if (lum < 65f) {
                    val lift = (95 - lum.toInt()).coerceAtLeast(40)
                    pixels[i] = Color.argb(
                        a,
                        (r + lift).coerceIn(0, 255),
                        (g + lift).coerceIn(0, 255),
                        (b + lift).coerceIn(0, 255)
                    )
                }
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Smooth iOS 18/26 foreground glyph normalizer:
     * Preserves natural anti-aliased alpha edges, vibrant RGB channels for Dark mode,
     * and smooth multi-tonal luminance (165..255) with subtle top-down specular shading
     * so Clear (Glass) and Tinted modes render clean, smooth shaded white or tinted glyphs
     * without harsh posterized black/gray outlines.
     */
    fun smoothShadedForegroundGlyph(glyphBitmap: Bitmap, fullSourceBitmap: Bitmap? = null): Bitmap {
        val w = glyphBitmap.width
        val h = glyphBitmap.height
        val glyphPixels = IntArray(w * h)
        glyphBitmap.getPixels(glyphPixels, 0, w, 0, 0, w, h)

        val outPixels = IntArray(w * h)
        for (y in 0 until h) {
            // Subtle iOS top-to-bottom lighting curve (1.06 at top -> 0.94 at bottom)
            val verticalShade = 1.05f - 0.10f * (y.toFloat() / h.toFloat())
            for (x in 0 until w) {
                val idx = y * w + x
                val c = glyphPixels[idx]
                val a = Color.alpha(c)
                if (a < 8) {
                    outPixels[idx] = Color.TRANSPARENT
                    continue
                }

                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                val lum = 0.299f * r + 0.587f * g + 0.114f * b

                // Smoothly lift dark colors into a clean luminous range (160..255) while preserving
                // natural hue ratios for Dark mode and smooth tonal shading for Clear/Tinted modes
                val targetLum = (162f + (lum / 255f) * 93f) * verticalShade
                val scale = if (lum > 12f) (targetLum / lum).coerceIn(0.85f, 2.4f) else 1.8f

                val outR = (r * scale + 24f).toInt().coerceIn(145, 255)
                val outG = (g * scale + 24f).toInt().coerceIn(145, 255)
                val outB = (b * scale + 24f).toInt().coerceIn(145, 255)
                outPixels[idx] = Color.argb(a, outR, outG, outB)
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPixels, 0, w, 0, 0, w, h)
        return out
    }

    fun enhanceGlyphWithEdgeContours(glyphBitmap: Bitmap, fullSourceBitmap: Bitmap? = null): Bitmap {
        return smoothShadedForegroundGlyph(glyphBitmap, fullSourceBitmap)
    }

    private fun applyColorOsFinish(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val cm = ColorMatrix().apply { setSaturation(1.16f) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        ColorOsIconPack.applyAquamorphicSheen(canvas)
        return output
    }

    private fun renderAdaptiveIcon(adaptive: AdaptiveIconDrawable): Bitmap {
        val output = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val bleed = (ICON_SIZE * 0.22f).toInt()
        val expandedBounds = Rect(-bleed, -bleed, ICON_SIZE + bleed, ICON_SIZE + bleed)

        val bg = adaptive.background
        val fg = adaptive.foreground

        if (bg != null) {
            bg.bounds = expandedBounds
            bg.draw(canvas)
        }

        if (bg == null || hasTransparentCorners(output)) {
            val fgRaw = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
            val fgCanvas = Canvas(fgRaw)
            fg?.let {
                it.bounds = expandedBounds
                it.draw(fgCanvas)
            }
            val (topCol, bottomCol) = sampleDominantEdgeColors(fgRaw)
            drawVerticalGradient(canvas, topCol, bottomCol)
            if (bg != null) {
                bg.bounds = expandedBounds
                bg.draw(canvas)
            }
        }

        if (fg != null) {
            val fgBleed = (ICON_SIZE * 0.20f).toInt()
            fg.bounds = Rect(-fgBleed, -fgBleed, ICON_SIZE + fgBleed, ICON_SIZE + fgBleed)
            fg.draw(canvas)
        }

        return output
    }

    private fun renderLegacyIconWithEdgeFill(drawable: Drawable): Bitmap {
        val raw = if (drawable is BitmapDrawable && drawable.bitmap != null) {
            Bitmap.createScaledBitmap(drawable.bitmap, ICON_SIZE, ICON_SIZE, true)
        } else {
            Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888).also { bmp ->
                val c = Canvas(bmp)
                drawable.setBounds(0, 0, ICON_SIZE, ICON_SIZE)
                drawable.draw(c)
            }
        }

        if (!hasTransparentCorners(raw)) {
            return raw
        }

        val bounds = findOpaqueBounds(raw)
        val artWidth = (bounds.width()).coerceAtLeast(1)
        val artHeight = (bounds.height()).coerceAtLeast(1)
        val coverage = max(artWidth, artHeight).toFloat() / ICON_SIZE.toFloat()

        val (topColor, bottomColor) = sampleDominantEdgeColors(raw)

        val output = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        drawVerticalGradient(canvas, topColor, bottomColor)

        val targetOccupancy = if (coverage > 0.80f) 0.94f else 0.78f
        val scale = (ICON_SIZE * targetOccupancy) / max(artWidth, artHeight).toFloat()
        val drawW = artWidth * scale
        val drawH = artHeight * scale
        val left = (ICON_SIZE - drawW) / 2f
        val top = (ICON_SIZE - drawH) / 2f

        val destRect = Rect(
            left.toInt(),
            top.toInt(),
            (left + drawW).toInt(),
            (top + drawH).toInt()
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(raw, bounds, destRect, paint)
        return output
    }

    private fun hasTransparentCorners(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        val inset = (w * 0.08f).toInt().coerceAtLeast(3)
        val points = listOf(
            inset to inset,
            (w - 1 - inset) to inset,
            inset to (h - 1 - inset),
            (w - 1 - inset) to (h - 1 - inset)
        )
        return points.any { (x, y) ->
            Color.alpha(bitmap.getPixel(x, y)) < 215
        }
    }

    private fun findOpaqueBounds(bitmap: Bitmap): Rect {
        val w = bitmap.width
        val h = bitmap.height
        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0
        for (y in 0 until h step 2) {
            for (x in 0 until w step 2) {
                if (Color.alpha(bitmap.getPixel(x, y)) > 36) {
                    minX = min(minX, x)
                    minY = min(minY, y)
                    maxX = max(maxX, x)
                    maxY = max(maxY, y)
                }
            }
        }
        return if (maxX > minX && maxY > minY) {
            Rect(minX, minY, (maxX + 2).coerceAtMost(w), (maxY + 2).coerceAtMost(h))
        } else {
            Rect(0, 0, w, h)
        }
    }

    private fun sampleDominantEdgeColors(bitmap: Bitmap): Pair<Int, Int> {
        val w = bitmap.width
        val h = bitmap.height
        var topR = 0L
        var topG = 0L
        var topB = 0L
        var topCount = 0L
        var botR = 0L
        var botG = 0L
        var botB = 0L
        var botCount = 0L

        for (y in (h * 0.1f).toInt() until (h * 0.9f).toInt() step 3) {
            var leftPixel: Int? = null
            var rightPixel: Int? = null
            for (x in 0 until w step 2) {
                val p = bitmap.getPixel(x, y)
                if (Color.alpha(p) > 210) {
                    leftPixel = p
                    break
                }
            }
            for (x in (w - 1) downTo 0 step 2) {
                val p = bitmap.getPixel(x, y)
                if (Color.alpha(p) > 210) {
                    rightPixel = p
                    break
                }
            }
            listOfNotNull(leftPixel, rightPixel).forEach { p ->
                if (y < h / 2) {
                    topR += Color.red(p)
                    topG += Color.green(p)
                    topB += Color.blue(p)
                    topCount++
                } else {
                    botR += Color.red(p)
                    botG += Color.green(p)
                    botB += Color.blue(p)
                    botCount++
                }
            }
        }

        if (topCount == 0L && botCount == 0L) {
            return Color.rgb(34, 42, 68) to Color.rgb(20, 26, 44)
        }

        val topColor = if (topCount > 0L) {
            Color.rgb((topR / topCount).toInt(), (topG / topCount).toInt(), (topB / topCount).toInt())
        } else {
            Color.rgb((botR / botCount).toInt(), (botG / botCount).toInt(), (botB / botCount).toInt())
        }

        val bottomColor = if (botCount > 0L) {
            Color.rgb((botR / botCount).toInt(), (botG / botCount).toInt(), (botB / botCount).toInt())
        } else {
            topColor
        }

        return topColor to bottomColor
    }

    private fun drawVerticalGradient(canvas: Canvas, topColor: Int, bottomColor: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                ICON_SIZE.toFloat(),
                topColor,
                bottomColor,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, ICON_SIZE.toFloat(), ICON_SIZE.toFloat(), paint)
    }
}
