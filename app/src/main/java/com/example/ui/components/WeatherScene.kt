package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private enum class SceneKind { CLEAR_DAY, HOT, CLEAR_NIGHT, PARTLY_DAY, PARTLY_NIGHT, CLOUDY, FOG, LIGHT_RAIN, RAIN, STORM, SNOW }

private fun sceneKind(code: Int, isDay: Boolean, hot: Boolean): SceneKind = when (code) {
    0, 1 -> if (!isDay) SceneKind.CLEAR_NIGHT else if (hot) SceneKind.HOT else SceneKind.CLEAR_DAY
    2 -> if (isDay) SceneKind.PARTLY_DAY else SceneKind.PARTLY_NIGHT
    3 -> SceneKind.CLOUDY
    45, 48 -> SceneKind.FOG
    51, 53, 55, 56, 57, 61, 80 -> SceneKind.LIGHT_RAIN
    63, 65, 66, 67, 81, 82 -> SceneKind.RAIN
    in 71..77, 85, 86 -> SceneKind.SNOW
    in 95..99 -> SceneKind.STORM
    else -> SceneKind.CLOUDY
}

private class Seeds {
    private val r = Random(11)
    val x = FloatArray(90) { r.nextFloat() }
    val y = FloatArray(90) { r.nextFloat() }
    val phase = FloatArray(90) { r.nextFloat() }
    val speed = FloatArray(90) { 0.6f + r.nextFloat() * 0.8f }
    val size = FloatArray(90) { r.nextFloat() }
}

/**
 * A living backdrop for the weather widget: twinkling stars at night, drifting clouds, fog banks, heat shimmer,
 * light and heavy rain, snow and lightning. It draws behind the text and never reacts to touches.
 */
@Composable
internal fun WeatherScene(code: Int, isDay: Boolean, hot: Boolean, modifier: Modifier = Modifier) {
    val kind = remember(code, isDay, hot) { sceneKind(code, isDay, hot) }
    val seeds = remember { Seeds() }
    val transition = rememberInfiniteTransition(label = "weatherScene")
    val time = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1_000_000, easing = LinearEasing)),
        label = "weatherTime"
    )
    Canvas(modifier = modifier) {
        sceneDensity = density
        val t = time.value
        when (kind) {
            SceneKind.CLEAR_DAY -> { sun(t, 1f); clouds(seeds, t, 1, 0.22f, Color.White, 0.8f) }
            SceneKind.HOT -> { sun(t, 1.5f); heat(t); }
            SceneKind.CLEAR_NIGHT -> { stars(seeds, t, 46); moonGlow(t) }
            SceneKind.PARTLY_DAY -> { sun(t, 0.9f); clouds(seeds, t, 3, 0.55f, Color.White, 1f) }
            SceneKind.PARTLY_NIGHT -> { stars(seeds, t, 26); moonGlow(t); clouds(seeds, t, 3, 0.45f, Color(0xFFCBD3EA), 1f) }
            SceneKind.CLOUDY -> clouds(seeds, t, 5, 0.62f, Color(0xFFE3E8F0), 1.2f)
            SceneKind.FOG -> fog(t)
            SceneKind.LIGHT_RAIN -> {
                clouds(seeds, t, 3, 0.5f, Color(0xFFC9D3E3), 1f)
                rain(seeds, t, count = 24, lengthDp = 9f, speed = 0.55f, widthDp = 1f, alpha = 0.36f)
            }
            SceneKind.RAIN -> {
                clouds(seeds, t, 4, 0.6f, Color(0xFFAAB6CA), 1.1f)
                rain(seeds, t, count = 62, lengthDp = 16f, speed = 1.25f, widthDp = 1.4f, alpha = 0.55f)
            }
            SceneKind.STORM -> {
                clouds(seeds, t, 5, 0.7f, Color(0xFF7D879C), 1.2f)
                rain(seeds, t, count = 75, lengthDp = 18f, speed = 1.5f, widthDp = 1.5f, alpha = 0.55f)
                lightning(t)
            }
            SceneKind.SNOW -> {
                clouds(seeds, t, 3, 0.45f, Color(0xFFE8EEF8), 1f)
                snow(seeds, t)
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------------------------

private fun DrawScope.sun(t: Float, strength: Float) {
    val pulse = 1f + 0.06f * sin(t * 0.9f)
    val center = Offset(size.width * 0.86f, size.height * 0.18f)
    val radius = size.minDimension * 0.85f * pulse
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFE08A).copy(alpha = (0.65f * strength).coerceAtMost(0.9f)), Color(0xFFFFB347).copy(alpha = 0.18f * strength), Color.Transparent),
            center = center, radius = radius
        ),
        radius = radius, center = center
    )
    drawCircle(Color(0xFFFFF3C4).copy(alpha = 0.85f), radius = 12.dpPx(), center = center)
}

private fun DrawScope.moonGlow(t: Float) {
    val center = Offset(size.width * 0.86f, size.height * 0.2f)
    val radius = size.minDimension * 0.6f * (1f + 0.04f * sin(t * 0.7f))
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFBFD0FF).copy(alpha = 0.32f), Color.Transparent), center = center, radius = radius),
        radius = radius, center = center
    )
}

private fun DrawScope.stars(s: Seeds, t: Float, count: Int) {
    for (i in 0 until count) {
        val x = s.x[i] * size.width
        val y = s.y[i] * size.height * 0.8f
        val twinkle = 0.35f + 0.65f * abs(sin(t * (0.5f + s.speed[i]) + s.phase[i] * 6.28f))
        val r = (0.5f + s.size[i] * 1.2f).dpPx()
        drawCircle(Color.White.copy(alpha = twinkle), radius = r, center = Offset(x, y))
        if (s.size[i] > 0.82f) {
            // a few brighter stars get a little cross sparkle
            val len = r * 3.2f * twinkle
            drawLine(Color.White.copy(alpha = twinkle * 0.7f), Offset(x - len, y), Offset(x + len, y), strokeWidth = 0.7.dpPx())
            drawLine(Color.White.copy(alpha = twinkle * 0.7f), Offset(x, y - len), Offset(x, y + len), strokeWidth = 0.7.dpPx())
        }
    }
}

private fun DrawScope.cloud(cx: Float, cy: Float, w: Float, color: Color, alpha: Float) {
    val bounds = Rect(cx - w * 0.6f, cy - w * 0.55f, cx + w * 0.6f, cy + w * 0.4f)
    val layerAlpha = alpha
    drawIntoCanvas { canvas ->
        canvas.saveLayer(bounds, Paint().apply { this.alpha = layerAlpha })
        drawCircle(color, radius = w * 0.26f, center = Offset(cx - w * 0.24f, cy + w * 0.04f))
        drawCircle(color, radius = w * 0.34f, center = Offset(cx + w * 0.0f, cy - w * 0.1f))
        drawCircle(color, radius = w * 0.25f, center = Offset(cx + w * 0.28f, cy + w * 0.04f))
        drawRoundRect(
            color, topLeft = Offset(cx - w * 0.48f, cy + w * 0.0f),
            size = Size(w * 0.96f, w * 0.26f), cornerRadius = CornerRadius(w * 0.13f)
        )
        canvas.restore()
    }
}

private fun DrawScope.clouds(s: Seeds, t: Float, count: Int, alpha: Float, color: Color, scale: Float) {
    for (i in 0 until count) {
        val w = size.width * (0.34f + s.size[i + 20] * 0.2f) * scale
        val drift = 0.012f + s.speed[i + 20] * 0.012f
        val x = (((s.phase[i + 20] + t * drift) % 1.6f) - 0.3f) * size.width
        val y = size.height * (0.1f + (i % 3) * 0.17f + s.y[i + 20] * 0.08f)
        cloud(x, y, w, color, (alpha * (0.75f + 0.25f * s.size[i + 20])).coerceIn(0f, 1f))
    }
}

private fun DrawScope.rain(s: Seeds, t: Float, count: Int, lengthDp: Float, speed: Float, widthDp: Float, alpha: Float) {
    val len = lengthDp.dpPx()
    val slant = len * 0.22f
    for (i in 0 until count) {
        val sp = speed * (0.75f + s.speed[i % 90] * 0.5f)
        val progress = (s.phase[i % 90] + t * sp * 0.9f) % 1f
        val y = progress * (size.height + len) - len
        val x = s.x[i % 90] * (size.width + slant * 2f) - slant * (1f - progress)
        drawLine(
            Color.White.copy(alpha = alpha * (0.6f + 0.4f * s.size[i % 90])),
            Offset(x, y), Offset(x - slant, y + len),
            strokeWidth = widthDp.dpPx(), cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.snow(s: Seeds, t: Float) {
    for (i in 0 until 60) {
        val fall = 0.05f + s.speed[i] * 0.06f
        val progress = (s.phase[i] + t * fall) % 1f
        val y = progress * (size.height + 12.dpPx()) - 6.dpPx()
        val sway = sin(t * (0.6f + s.speed[i] * 0.5f) + s.phase[i] * 6.28f) * 10.dpPx()
        val x = s.x[i] * size.width + sway
        val r = (1.2f + s.size[i] * 2.4f).dpPx()
        drawCircle(Color.White.copy(alpha = 0.55f + 0.4f * s.size[i]), radius = r, center = Offset(x, y))
    }
}

private fun DrawScope.fog(t: Float) {
    for (i in 0 until 5) {
        val bandH = size.height * 0.26f
        val y = size.height * (0.04f + i * 0.2f) + sin(t * 0.2f + i) * 6.dpPx()
        val shift = sin(t * (0.12f + i * 0.03f) + i * 1.7f) * size.width * 0.18f
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.26f - i * 0.02f), Color.White.copy(alpha = 0.18f), Color.Transparent),
                startX = shift - size.width * 0.1f, endX = size.width * 1.1f + shift
            ),
            topLeft = Offset(-size.width * 0.15f, y), size = Size(size.width * 1.3f, bandH),
            cornerRadius = CornerRadius(bandH / 2f)
        )
    }
}

private fun DrawScope.heat(t: Float) {
    // warm wash from below plus rippling shimmer lines that drift upward
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFFF7A1A).copy(alpha = 0.30f))))
    val path = Path()
    for (i in 0 until 6) {
        val rise = ((t * 0.05f + i / 6f) % 1f)
        val baseY = size.height * (1.05f - rise * 0.9f)
        path.reset()
        var x = 0f
        path.moveTo(0f, baseY)
        while (x <= size.width) {
            val y = baseY + sin(x / size.width * 6.28f * 2.6f + t * 1.8f + i) * 4.dpPx()
            path.lineTo(x, y)
            x += 10f
        }
        val a = 0.22f * sin(rise * PI.toFloat())
        drawPath(path, Color(0xFFFFE6B0).copy(alpha = a.coerceAtLeast(0f)), style = Stroke(width = 1.8.dpPx(), cap = StrokeCap.Round))
    }
}

private fun DrawScope.lightning(t: Float) {
    val cycle = t % 7f
    val flash = when {
        cycle < 0.10f -> 1f - cycle / 0.10f
        cycle in 0.30f..0.38f -> 0.6f * (1f - (cycle - 0.30f) / 0.08f)
        else -> 0f
    }
    if (flash > 0f) {
        drawRect(Color.White.copy(alpha = 0.32f * flash))
        val x0 = size.width * (0.25f + ((t / 7f).toInt() % 3) * 0.2f)
        val p = Path().apply {
            moveTo(x0, 0f)
            lineTo(x0 - 10.dpPx(), size.height * 0.35f)
            lineTo(x0 + 6.dpPx(), size.height * 0.35f)
            lineTo(x0 - 12.dpPx(), size.height * 0.75f)
        }
        drawPath(p, Color.White.copy(alpha = 0.9f * flash), style = Stroke(width = 2.2.dpPx(), cap = StrokeCap.Round))
    }
}

/** Set at the start of every draw pass (drawing always happens on the main thread), so sizes below can be written in dp. */
private var sceneDensity = 1f

private fun Number.dpPx(): Float = toFloat() * sceneDensity
