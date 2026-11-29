package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.util.Calendar

object ColorOsIconPack {

    private const val SIZE = 160
    private const val F = 160f

    enum class ColorOsGlyph {
        PHONE,
        MESSAGES,
        CAMERA,
        GALLERY,
        SETTINGS,
        CLOCK,
        CALCULATOR,
        CALENDAR,
        MUSIC,
        FILES,
        CONTACTS,
        NOTES,
        BROWSER,
        LAUNCHER_SETTINGS
    }

    fun matchGlyph(packageName: String, label: String): ColorOsGlyph? {
        val pkg = packageName.lowercase()
        val lbl = label.lowercase()
        return when {
            pkg == com.example.model.LauncherInternalApps.LAUNCHER_SETTINGS_PACKAGE || lbl == "launcher settings" -> ColorOsGlyph.LAUNCHER_SETTINGS
            pkg.contains("dialer") || pkg.contains("telecom") || lbl == "phone" -> ColorOsGlyph.PHONE
            pkg.contains("messaging") || pkg.contains("mms") || lbl == "messages" -> ColorOsGlyph.MESSAGES
            pkg.contains("camera") || lbl == "camera" -> ColorOsGlyph.CAMERA
            pkg.contains("gallery") || pkg.contains("photos") && !pkg.contains("photoshop") -> ColorOsGlyph.GALLERY
            pkg == "com.android.settings" || lbl == "settings" -> ColorOsGlyph.SETTINGS
            pkg.contains("deskclock") || lbl == "clock" -> ColorOsGlyph.CLOCK
            pkg.contains("calculator") || lbl == "calculator" -> ColorOsGlyph.CALCULATOR
            pkg.contains("calendar") || lbl == "calendar" -> ColorOsGlyph.CALENDAR
            pkg.contains("music") || pkg.contains("phonograph") || lbl == "music" -> ColorOsGlyph.MUSIC
            pkg.contains("documentsui") || pkg.contains("files") && !pkg.contains("profile") -> ColorOsGlyph.FILES
            pkg.contains("contacts") || lbl == "contacts" -> ColorOsGlyph.CONTACTS
            pkg.contains("notes") || pkg.contains("keep") -> ColorOsGlyph.NOTES
            pkg == "com.android.browser" || pkg.contains("webview.shell") || pkg.contains("chrome") || lbl == "safari" || lbl == "browser" -> ColorOsGlyph.BROWSER
            else -> null
        }
    }

    fun renderCustomIcon(glyph: ColorOsGlyph): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        when (glyph) {
            ColorOsGlyph.PHONE -> drawPhone(canvas, includeBg = true)
            ColorOsGlyph.MESSAGES -> drawMessages(canvas, includeBg = true)
            ColorOsGlyph.CAMERA -> drawCamera(canvas, includeBg = true)
            ColorOsGlyph.GALLERY -> drawGallery(canvas, includeBg = true)
            ColorOsGlyph.SETTINGS -> drawSettings(canvas, includeBg = true)
            ColorOsGlyph.CLOCK -> drawClock(canvas, includeBg = true)
            ColorOsGlyph.CALCULATOR -> drawCalculator(canvas, includeBg = true)
            ColorOsGlyph.CALENDAR -> drawCalendar(canvas, includeBg = true)
            ColorOsGlyph.MUSIC -> drawMusic(canvas, includeBg = true)
            ColorOsGlyph.FILES -> drawFiles(canvas, includeBg = true)
            ColorOsGlyph.CONTACTS -> drawContacts(canvas, includeBg = true)
            ColorOsGlyph.NOTES -> drawNotes(canvas, includeBg = true)
            ColorOsGlyph.BROWSER -> drawBrowser(canvas, includeBg = true)
            ColorOsGlyph.LAUNCHER_SETTINGS -> drawLauncherSettings(canvas, includeBg = true)
        }

        applyAquamorphicSheen(canvas)
        return bitmap
    }

    /**
     * Renders the Minimal Line built-in icon pack variant: deep obsidian slate backdrop
     * with crisp stroked vector line art and subtle cyan/white specular accents.
     */
    fun renderMinimalLineIcon(glyph: ColorOsGlyph): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawGradientBg(canvas, Color.rgb(26, 31, 48), Color.rgb(13, 16, 26))
        val fg = renderForegroundGlyph(glyph)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(fg, 0f, 0f, paint)
        applyAquamorphicSheen(canvas)
        return bitmap
    }

    /**
     * Renders ONLY the isolated foreground glyph in smooth iOS 18/26 multi-layered
     * white & soft-shaded alpha on a transparent canvas for Clear (Glass), Dark, and Tinted modes.
     */
    fun renderForegroundGlyph(glyph: ColorOsGlyph): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        when (glyph) {
            ColorOsGlyph.PHONE -> drawPhone(canvas, includeBg = false)
            ColorOsGlyph.MESSAGES -> drawMessages(canvas, includeBg = false)
            ColorOsGlyph.CAMERA -> drawCamera(canvas, includeBg = false)
            ColorOsGlyph.GALLERY -> drawGallery(canvas, includeBg = false)
            ColorOsGlyph.SETTINGS -> drawSettings(canvas, includeBg = false)
            ColorOsGlyph.CLOCK -> drawClock(canvas, includeBg = false)
            ColorOsGlyph.CALCULATOR -> drawCalculator(canvas, includeBg = false)
            ColorOsGlyph.CALENDAR -> drawCalendar(canvas, includeBg = false)
            ColorOsGlyph.MUSIC -> drawMusic(canvas, includeBg = false)
            ColorOsGlyph.FILES -> drawFiles(canvas, includeBg = false)
            ColorOsGlyph.CONTACTS -> drawContacts(canvas, includeBg = false)
            ColorOsGlyph.NOTES -> drawNotes(canvas, includeBg = false)
            ColorOsGlyph.BROWSER -> drawBrowser(canvas, includeBg = false)
            ColorOsGlyph.LAUNCHER_SETTINGS -> drawLauncherSettings(canvas, includeBg = false)
        }

        return bitmap
    }

    fun applyAquamorphicSheen(canvas: Canvas) {
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, F * 0.7f, F * 0.65f,
                intArrayOf(
                    Color.argb(68, 255, 255, 255),
                    Color.argb(12, 255, 255, 255),
                    Color.argb(0, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, F, F, sheenPaint)

        val bottomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, F * 0.6f, 0f, F,
                Color.TRANSPARENT,
                Color.argb(38, 0, 0, 0),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, F * 0.6f, F, F, bottomPaint)
    }

    private fun drawGradientBg(canvas: Canvas, topColor: Int, bottomColor: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, F * 0.35f, F, topColor, bottomColor, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, F, F, paint)
    }

    private fun clearPaint() = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }

    private fun shadedGlyphGradientPaint(
        topAlpha: Int = 255,
        bottomAlpha: Int = 205
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, F * 0.18f, 0f, F * 0.82f,
            Color.argb(topAlpha, 255, 255, 255),
            Color.argb(bottomAlpha, 218, 228, 245),
            Shader.TileMode.CLAMP
        )
    }

    private fun drawPhone(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(42, 232, 138), Color.rgb(11, 168, 88))
        }
        val waveOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (includeBg) Color.argb(135, 255, 255, 255) else Color.argb(165, 215, 226, 245)
            style = Paint.Style.STROKE
            strokeWidth = 4.6f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(RectF(F * 0.46f, F * 0.22f, F * 0.80f, F * 0.56f), -65f, 80f, false, waveOuter)
        canvas.drawArc(RectF(F * 0.52f, F * 0.29f, F * 0.73f, F * 0.50f), -65f, 80f, false, waveOuter)

        val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (includeBg) Color.WHITE else Color.argb(242, 238, 244, 255)
            style = Paint.Style.STROKE
            strokeWidth = F * 0.115f
            strokeCap = Paint.Cap.ROUND
        }
        val path = Path().apply {
            moveTo(F * 0.32f, F * 0.30f)
            quadTo(F * 0.34f, F * 0.68f, F * 0.70f, F * 0.70f)
        }
        canvas.drawPath(path, handlePaint)

        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val earRect = RectF(F * 0.24f, F * 0.21f, F * 0.43f, F * 0.41f)
        val mouthRect = RectF(F * 0.59f, F * 0.57f, F * 0.79f, F * 0.76f)
        canvas.drawRoundRect(earRect, 12f, 12f, capPaint)
        canvas.drawRoundRect(mouthRect, 12f, 12f, capPaint)
    }

    private fun drawMessages(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(52, 240, 180), Color.rgb(12, 175, 132))
        }
        val bubble = if (includeBg) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        } else {
            shadedGlyphGradientPaint(topAlpha = 250, bottomAlpha = 212)
        }
        val rect = RectF(F * 0.19f, F * 0.23f, F * 0.81f, F * 0.72f)
        canvas.drawRoundRect(rect, 34f, 34f, bubble)

        val tail = Path().apply {
            moveTo(F * 0.30f, F * 0.68f)
            lineTo(F * 0.23f, F * 0.81f)
            lineTo(F * 0.44f, F * 0.70f)
            close()
        }
        canvas.drawPath(tail, bubble)

        val dotPaint = if (includeBg) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(16, 185, 140) }
        } else {
            clearPaint()
        }
        val dotX = floatArrayOf(F * 0.37f, F * 0.50f, F * 0.63f)
        for (cx in dotX) {
            canvas.drawCircle(cx, F * 0.48f, 6.8f, dotPaint)
        }
    }

    private fun drawCamera(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(66, 76, 98), Color.rgb(24, 29, 42))
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(218, 226, 238) }
            canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.29f, ring)

            val outerLens = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(19, 25, 38) }
            canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.22f, outerLens)

            val glass = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    F * 0.35f, F * 0.35f, F * 0.65f, F * 0.65f,
                    Color.rgb(56, 189, 248), Color.rgb(37, 99, 235), Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.13f, glass)
        } else {
            val topPrism = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(235, 236, 242, 255)
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(RectF(F * 0.36f, F * 0.19f, F * 0.64f, F * 0.29f), 10f, 10f, topPrism)

            val bodyFill = shadedGlyphGradientPaint(topAlpha = 248, bottomAlpha = 208)
            val bodyRect = RectF(F * 0.17f, F * 0.26f, F * 0.83f, F * 0.77f)
            canvas.drawRoundRect(bodyRect, 24f, 24f, bodyFill)

            // Smooth cutout aperture + inner lens ring
            canvas.drawCircle(F * 0.5f, F * 0.525f, F * 0.185f, clearPaint())
            val lensInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 5.2f
            }
            canvas.drawCircle(F * 0.5f, F * 0.525f, F * 0.12f, lensInner)
        }

        val glint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(F * 0.44f, F * 0.46f, 4.8f, glint)

        val flashDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (includeBg) Color.rgb(251, 191, 36) else Color.WHITE
        }
        if (includeBg) {
            canvas.drawCircle(F * 0.71f, F * 0.33f, 5.5f, flashDot)
        } else {
            canvas.drawCircle(F * 0.71f, F * 0.34f, 4.8f, clearPaint())
        }
    }

    private fun drawGallery(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(255, 255, 255), Color.rgb(232, 240, 254))
        }
        val petals = listOf(
            (if (includeBg) Color.argb(215, 251, 113, 133) else Color.argb(242, 255, 255, 255)) to Pair(0.50f, 0.30f),
            (if (includeBg) Color.argb(215, 251, 191, 36) else Color.argb(215, 232, 240, 255)) to Pair(0.70f, 0.50f),
            (if (includeBg) Color.argb(215, 52, 211, 153) else Color.argb(242, 255, 255, 255)) to Pair(0.50f, 0.70f),
            (if (includeBg) Color.argb(215, 56, 189, 248) else Color.argb(215, 232, 240, 255)) to Pair(0.30f, 0.50f),
            (if (includeBg) Color.argb(190, 167, 139, 250) else Color.argb(180, 210, 222, 245)) to Pair(0.36f, 0.36f),
            (if (includeBg) Color.argb(190, 244, 114, 182) else Color.argb(180, 210, 222, 245)) to Pair(0.64f, 0.36f),
            (if (includeBg) Color.argb(180, 52, 211, 153) else Color.argb(180, 210, 222, 245)) to Pair(0.36f, 0.64f),
            (if (includeBg) Color.argb(180, 251, 191, 36) else Color.argb(180, 210, 222, 245)) to Pair(0.64f, 0.64f)
        )
        petals.forEach { (col, pos) ->
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
            canvas.drawCircle(F * pos.first, F * pos.second, F * 0.145f, p)
        }
        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.085f, core)
    }

    private fun drawSettings(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(120, 136, 162), Color.rgb(58, 70, 94))
        }
        val gearPaint = if (includeBg) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        } else {
            shadedGlyphGradientPaint(topAlpha = 250, bottomAlpha = 210)
        }
        for (i in 0 until 8) {
            canvas.save()
            canvas.rotate(i * 45f, F * 0.5f, F * 0.5f)
            canvas.drawRoundRect(RectF(F * 0.435f, F * 0.15f, F * 0.565f, F * 0.32f), 8f, 8f, gearPaint)
            canvas.restore()
        }
        canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.255f, gearPaint)
        if (includeBg) {
            val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(72, 85, 112) }
            canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.12f, inner)
            val core = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(56, 189, 248) }
            canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.055f, core)
        } else {
            canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.145f, clearPaint())
            val spokeWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 5.0f
            }
            for (s in 0 until 3) {
                canvas.save()
                canvas.rotate(s * 120f, F * 0.5f, F * 0.5f)
                canvas.drawLine(F * 0.5f, F * 0.35f, F * 0.5f, F * 0.65f, spokeWhite)
                canvas.restore()
            }
            canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.068f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        }
    }

    private fun drawClock(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(59, 66, 98), Color.rgb(24, 28, 46))
            val dial = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.34f, dial)
            val hand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(24, 28, 46)
                strokeWidth = 7f
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(F * 0.5f, F * 0.5f, F * 0.5f, F * 0.28f, hand)
            canvas.drawLine(F * 0.5f, F * 0.5f, F * 0.66f, F * 0.56f, hand)
            val sec = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(249, 115, 22)
                strokeWidth = 3.5f
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(F * 0.5f, F * 0.5f, F * 0.35f, F * 0.63f, sec)
            canvas.drawCircle(F * 0.5f, F * 0.5f, 5.5f, sec)
        } else {
            val faceFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(145, 215, 226, 245)
                style = Paint.Style.FILL
            }
            canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.33f, faceFill)

            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 7.2f
            }
            canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.33f, ring)

            val hand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                strokeWidth = 7.5f
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(F * 0.5f, F * 0.5f, F * 0.5f, F * 0.28f, hand)
            canvas.drawLine(F * 0.5f, F * 0.5f, F * 0.66f, F * 0.56f, hand)
            canvas.drawCircle(F * 0.5f, F * 0.5f, 6.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        }
    }

    private fun drawCalculator(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(46, 52, 68), Color.rgb(22, 26, 36))
        } else {
            val plate = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(150, 212, 224, 245)
            }
            canvas.drawRoundRect(RectF(F * 0.18f, F * 0.18f, F * 0.82f, F * 0.82f), 26f, 26f, plate)
        }
        val sym = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = 6.8f
            strokeCap = Paint.Cap.ROUND
        }
        // Plus
        canvas.drawLine(F * 0.26f, F * 0.34f, F * 0.42f, F * 0.34f, sym)
        canvas.drawLine(F * 0.34f, F * 0.26f, F * 0.34f, F * 0.42f, sym)
        // Minus
        canvas.drawLine(F * 0.58f, F * 0.34f, F * 0.74f, F * 0.34f, sym)
        // Multiply
        canvas.drawLine(F * 0.28f, F * 0.58f, F * 0.40f, F * 0.70f, sym)
        canvas.drawLine(F * 0.40f, F * 0.58f, F * 0.28f, F * 0.70f, sym)
        // Equals Pill
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (includeBg) Color.rgb(249, 115, 22) else Color.WHITE
        }
        canvas.drawRoundRect(RectF(F * 0.54f, F * 0.54f, F * 0.78f, F * 0.76f), 14f, 14f, pillPaint)
        val eqStroke = if (includeBg) sym else clearPaint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 5.8f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(F * 0.60f, F * 0.62f, F * 0.72f, F * 0.62f, eqStroke)
        canvas.drawLine(F * 0.60f, F * 0.69f, F * 0.72f, F * 0.69f, eqStroke)
    }

    private fun drawCalendar(canvas: Canvas, includeBg: Boolean) {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH).toString()
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(255, 255, 255), Color.rgb(236, 241, 249))
            val header = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, F, F * 0.32f, Color.rgb(251, 113, 133), Color.rgb(225, 29, 72), Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, F, F * 0.30f, header)
        } else {
            val cardBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(160, 214, 225, 245)
            }
            canvas.drawRoundRect(RectF(F * 0.18f, F * 0.18f, F * 0.82f, F * 0.82f), 24f, 24f, cardBody)
            val topBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(RectF(F * 0.18f, F * 0.18f, F * 0.82f, F * 0.35f), 22f, 22f, topBar)
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (includeBg) Color.rgb(24, 30, 46) else Color.WHITE
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val yPos = F * 0.63f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(day, F * 0.5f, yPos, textPaint)
    }

    private fun drawMusic(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(251, 113, 133), Color.rgb(225, 29, 72))
        }
        val notePaint = if (includeBg) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        } else {
            shadedGlyphGradientPaint(topAlpha = 255, bottomAlpha = 218)
        }
        canvas.drawCircle(F * 0.35f, F * 0.67f, 16.5f, notePaint)
        canvas.drawCircle(F * 0.65f, F * 0.61f, 16.5f, notePaint)
        canvas.drawRoundRect(RectF(F * 0.41f, F * 0.25f, F * 0.49f, F * 0.67f), 5f, 5f, notePaint)
        canvas.drawRoundRect(RectF(F * 0.71f, F * 0.20f, F * 0.79f, F * 0.61f), 5f, 5f, notePaint)
        val bar = Path().apply {
            moveTo(F * 0.41f, F * 0.25f)
            lineTo(F * 0.79f, F * 0.19f)
            lineTo(F * 0.79f, F * 0.31f)
            lineTo(F * 0.41f, F * 0.37f)
            close()
        }
        canvas.drawPath(bar, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
    }

    private fun drawFiles(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(251, 191, 36), Color.rgb(234, 88, 12))
        }
        val back = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (includeBg) Color.argb(210, 255, 232, 185) else Color.argb(175, 212, 224, 245)
        }
        canvas.drawRoundRect(RectF(F * 0.19f, F * 0.23f, F * 0.56f, F * 0.48f), 12f, 12f, back)

        if (!includeBg) {
            val docSheet = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(215, 236, 242, 255) }
            canvas.drawRoundRect(RectF(F * 0.24f, F * 0.30f, F * 0.76f, F * 0.46f), 8f, 8f, docSheet)
        }

        val front = if (includeBg) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        } else {
            shadedGlyphGradientPaint(topAlpha = 255, bottomAlpha = 220)
        }
        val frontRect = RectF(F * 0.19f, F * 0.36f, F * 0.81f, F * 0.76f)
        canvas.drawRoundRect(frontRect, 20f, 20f, front)
    }

    private fun drawContacts(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(251, 146, 60), Color.rgb(234, 88, 12))
        }
        val headFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val bodyFill = if (includeBg) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        } else {
            shadedGlyphGradientPaint(topAlpha = 250, bottomAlpha = 212)
        }
        canvas.drawCircle(F * 0.50f, F * 0.36f, F * 0.145f, headFill)
        canvas.drawArc(RectF(F * 0.25f, F * 0.53f, F * 0.75f, F * 0.93f), 180f, 180f, true, bodyFill)
    }

    private fun drawNotes(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(255, 252, 235), Color.rgb(245, 240, 210))
            val top = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 204, 21) }
            canvas.drawRect(0f, 0f, F, F * 0.30f, top)
        } else {
            val pageBody = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(165, 214, 225, 245) }
            canvas.drawRoundRect(RectF(F * 0.20f, F * 0.18f, F * 0.80f, F * 0.82f), 20f, 20f, pageBody)
            val top = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(RectF(F * 0.20f, F * 0.18f, F * 0.80f, F * 0.34f), 18f, 18f, top)
        }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (includeBg) Color.rgb(148, 163, 184) else Color.WHITE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(F * 0.28f, F * 0.49f, F * 0.72f, F * 0.49f, line)
        canvas.drawLine(F * 0.28f, F * 0.62f, F * 0.72f, F * 0.62f, line)
        canvas.drawLine(F * 0.28f, F * 0.74f, F * 0.56f, F * 0.74f, line)
    }

    private fun drawBrowser(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            drawGradientBg(canvas, Color.rgb(56, 189, 248), Color.rgb(37, 99, 235))
        } else {
            val dialFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(145, 212, 224, 245)
            }
            canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.31f, dialFill)
        }
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 8.2f
        }
        canvas.drawCircle(F * 0.5f, F * 0.5f, F * 0.31f, ring)
        val needle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val path = Path().apply {
            moveTo(F * 0.65f, F * 0.35f)
            lineTo(F * 0.54f, F * 0.54f)
            lineTo(F * 0.35f, F * 0.65f)
            lineTo(F * 0.46f, F * 0.46f)
            close()
        }
        canvas.drawPath(path, needle)
    }

    private fun drawLauncherSettings(canvas: Canvas, includeBg: Boolean) {
        if (includeBg) {
            // Brushed iOS-inspired metallic silver/slate titanium backing
            drawGradientBg(canvas, Color.rgb(206, 212, 224), Color.rgb(92, 102, 120))
            val innerPlate = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, F * 0.14f, 0f, F * 0.86f,
                    Color.rgb(52, 58, 72), Color.rgb(26, 31, 44), Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(F * 0.50f, F * 0.50f, F * 0.37f, innerPlate)
            val outerBezel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(175, 240, 246, 255)
                style = Paint.Style.STROKE
                strokeWidth = 3.5f
            }
            canvas.drawCircle(F * 0.50f, F * 0.50f, F * 0.37f, outerBezel)
        }

        // Precision outer mechanical gear + IslandOS cyan accent center + secondary tuning gear
        val primaryGearPaint = if (includeBg) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, F * 0.2f, 0f, F * 0.8f,
                    Color.rgb(245, 248, 255), Color.rgb(174, 186, 206), Shader.TileMode.CLAMP
                )
            }
        } else {
            shadedGlyphGradientPaint(topAlpha = 255, bottomAlpha = 210)
        }

        val cx = F * 0.45f
        val cy = F * 0.52f
        for (i in 0 until 8) {
            canvas.save()
            canvas.rotate(i * 45f, cx, cy)
            canvas.drawRoundRect(
                RectF(cx - F * 0.052f, cy - F * 0.295f, cx + F * 0.052f, cy - F * 0.17f),
                6f, 6f, primaryGearPaint
            )
            canvas.restore()
        }
        canvas.drawCircle(cx, cy, F * 0.21f, primaryGearPaint)

        // Spokes / center axle cutout
        if (includeBg) {
            val hubDark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 41, 56) }
            canvas.drawCircle(cx, cy, F * 0.12f, hubDark)
            val cyanCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    cx - 12f, cy - 12f, cx + 12f, cy + 12f,
                    Color.rgb(56, 189, 248), Color.rgb(10, 132, 255), Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, F * 0.068f, cyanCore)
        } else {
            canvas.drawCircle(cx, cy, F * 0.105f, clearPaint())
        }

        // Secondary interlocking small top-right gear (highlights deep customization & tweaks)
        val sx = F * 0.72f
        val sy = F * 0.30f
        val secondaryPaint = if (includeBg) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(56, 189, 248) }
        } else {
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 240, 246, 255) }
        }
        for (i in 0 until 6) {
            canvas.save()
            canvas.rotate(i * 60f + 15f, sx, sy)
            canvas.drawRoundRect(
                RectF(sx - F * 0.032f, sy - F * 0.145f, sx + F * 0.032f, sy - F * 0.075f),
                4f, 4f, secondaryPaint
            )
            canvas.restore()
        }
        canvas.drawCircle(sx, sy, F * 0.095f, secondaryPaint)
        if (includeBg) {
            val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 41, 56) }
            canvas.drawCircle(sx, sy, F * 0.038f, hole)
        } else {
            canvas.drawCircle(sx, sy, F * 0.040f, clearPaint())
        }
    }
}
