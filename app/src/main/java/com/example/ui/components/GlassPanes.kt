package com.example.ui.components

import android.content.Context
import android.view.View
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onSizeChanged
import com.example.liquidglass.GlassMaterial
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Strata-Music-style glass for the Home screen.
 *
 * Instead of every card owning its own embedded glass view (which could lag behind animations, flip to a flat fallback and
 * cost a lot to keep in sync), all glass of the Home grid and Dock is real [LiquidGlassView] "panes" living in ONE layer that
 * sits between the wallpaper and the Home UI. A control that wants glass only reports where it is; right before every frame
 * is drawn the host reads where each control is NOW (including zoom, page swipes and fly-in animations) and puts its pane
 * exactly there. The panes read only the wallpaper, so they bend the wallpaper and never the controls on top of them.
 */
object GlassEngine {
    /** true = the pane engine above; false = the classic per-card glass (kept as a safety switch in Settings). */
    var panes by mutableStateOf(true)

    /** true = liquid glass (refraction, bevel, dispersion); false = plain blur glass: same surfaces, no lens effect */
    var liquid by mutableStateOf(true)

    fun load(context: Context) {
        val p = context.getSharedPreferences("glass_prefs", Context.MODE_PRIVATE)
        panes = p.getBoolean("pane_engine", true)
        liquid = p.getBoolean("liquid_glass", true)
    }

    fun setLiquid(context: Context, value: Boolean) {
        liquid = value
        context.getSharedPreferences("glass_prefs", Context.MODE_PRIVATE).edit().putBoolean("liquid_glass", value).apply()
    }

    fun set(context: Context, value: Boolean) {
        panes = value
        context.getSharedPreferences("glass_prefs", Context.MODE_PRIVATE).edit().putBoolean("pane_engine", value).apply()
    }
}

/**
 * Manual fix for system-wallpaper glass: the OS draws the real wallpaper, the glass samples a copy of it. If the two ever sit a
 * little apart, the user lines the copy up by hand (Settings > Align glass to wallpaper); the result is stored here.
 */
object GlassAlign {
    /** shift as a fraction of the screen width / height, and extra zoom of the sampled copy */
    var dx by mutableFloatStateOf(0f)
    var dy by mutableFloatStateOf(0f)
    var scale by mutableFloatStateOf(1f)
    /** true while the alignment overlay is open (the copy is shown half transparent over the real wallpaper) */
    var editing by mutableStateOf(false)

    fun load(context: Context) {
        val p = context.getSharedPreferences("glass_prefs", Context.MODE_PRIVATE)
        dx = p.getFloat("align_dx", 0f)
        dy = p.getFloat("align_dy", 0f)
        scale = p.getFloat("align_scale", 1f)
    }

    fun save(context: Context) {
        context.getSharedPreferences("glass_prefs", Context.MODE_PRIVATE).edit()
            .putFloat("align_dx", dx).putFloat("align_dy", dy).putFloat("align_scale", scale).apply()
    }

    fun reset() {
        dx = 0f; dy = 0f; scale = 1f
    }
}

val LocalGlassPaneHost = compositionLocalOf<GlassPaneHost?> { null }

/** Only the Home grid and the Dock opt in; everything else (sheets, folders, search) keeps drawing its own glass on top. */
val LocalUseGlassPanes = compositionLocalOf { false }

/** The opacity of the controls the pane belongs to (fly-in, being dragged, dock fade...), multiplied down the tree. */
val LocalGlassPaneAlpha = compositionLocalOf { 1f }

data class GlassPaneSpec(
    val material: GlassMaterial,
    val blurAmount: Float,
    val refractionPx: Float,
    val bevelPx: Float,
    val edgeSoftnessPx: Float,
    val dispersion: Float,
    val saturation: Float,
    val cornerPx: Float,
    val tintArgb: Int,
    val tintAlpha: Float
)

class GlassPaneHost(private val context: Context) {
    val root: FrameLayout = object : FrameLayout(context) {
        override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean = false
        override fun onTouchEvent(event: android.view.MotionEvent?): Boolean = false
    }.apply {
        clipChildren = false
        clipToPadding = false
        isClickable = false
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private class PaneState(var spec: GlassPaneSpec, var alpha: Float, var coords: LayoutCoordinates?)

    private val panes = LinkedHashMap<Long, PaneState>()
    private val views = HashMap<Long, NonInteractiveLiquidGlassView>()
    private val appliedSpec = HashMap<Long, GlassPaneSpec>()
    private val hostLoc = IntArray(2)
    private var nextId = 1L
    private var observer: ViewTreeObserver? = null

    var backdrop: View? = null
        set(value) {
            if (field !== value) {
                field = value
                views.values.forEach { it.backdropSource = value; it.invalidate() }
            }
        }

    /** the wallpaper pixels behind changed (new wallpaper, blur, zoom): redraw every pane once */
    var backdropVersion: Int = 0
        set(value) {
            if (field != value) {
                field = value
                views.values.forEach { it.invalidate() }
            }
        }

    /** while the wallpaper itself is animating (zoom when a modal opens) the panes redraw every frame */
    var dynamic: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                views.forEach { (_, v) -> v.enableDynamicBackground = value && resumed }
            }
        }

    var resumed: Boolean = true
        set(value) {
            if (field != value) {
                field = value
                views.forEach { (_, v) ->
                    v.enableSensorHighlight = value
                    v.enableDynamicBackground = dynamic && value
                }
            }
        }

    private val preDraw = ViewTreeObserver.OnPreDrawListener {
        sync()
        true
    }

    init {
        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                observer = root.viewTreeObserver.also { it.addOnPreDrawListener(preDraw) }
            }

            override fun onViewDetachedFromWindow(v: View) {
                observer?.let { if (it.isAlive) it.removeOnPreDrawListener(preDraw) }
                observer = null
            }
        })
    }

    fun newId(): Long = nextId++

    fun setSpec(id: Long, spec: GlassPaneSpec, alpha: Float) {
        val st = panes[id]
        if (st == null) {
            panes[id] = PaneState(spec, alpha, null)
        } else {
            st.spec = spec
            st.alpha = alpha
        }
    }

    fun setCoords(id: Long, coords: LayoutCoordinates) {
        panes[id]?.coords = coords
    }

    fun remove(id: Long) {
        panes.remove(id)
        appliedSpec.remove(id)
        views.remove(id)?.let { root.removeView(it) }
    }

    /** runs right before each frame: put every pane exactly where its control is in THIS frame */
    private fun sync() {
        runCatching { syncPanes() }
    }

    private fun syncPanes() {
        if (panes.isEmpty()) return
        root.getLocationInWindow(hostLoc)
        val hostW = root.width
        val hostH = root.height
        val bd = backdrop
        for ((id, st) in panes.entries.toList()) {
            val view = views.getOrPut(id) { createView() }
            val c = st.coords?.takeIf { it.isAttached }
            var visible = false
            if (c != null && bd != null && st.alpha > 0.01f) {
                val sz = c.size
                val w = sz.width
                val h = sz.height
                // read the control's real transform (zoom, fly-in scale, jiggle rotation) from three corners + centre
                val tl = c.localToWindow(Offset.Zero)
                val tr = c.localToWindow(Offset(w.toFloat(), 0f))
                val bl = c.localToWindow(Offset(0f, h.toFloat()))
                val ctr = c.localToWindow(Offset(w / 2f, h / 2f))
                val sx = kotlin.math.hypot(tr.x - tl.x, tr.y - tl.y) / w.coerceAtLeast(1)
                val sy = kotlin.math.hypot(bl.x - tl.x, bl.y - tl.y) / h.coerceAtLeast(1)
                val rot = Math.toDegrees(kotlin.math.atan2((tr.y - tl.y).toDouble(), (tr.x - tl.x).toDouble())).toFloat()
                val cx = ctr.x - hostLoc[0]
                val cy = ctr.y - hostLoc[1]
                val halfW = w * sx / 2f
                val halfH = h * sy / 2f
                if (w >= 2 && h >= 2 && cx + halfW > 0f && cy + halfH > 0f && cx - halfW < hostW && cy - halfH < hostH) {
                    visible = true
                    val lp = view.layoutParams as FrameLayout.LayoutParams
                    if (lp.width != w || lp.height != h || view.width != w || view.height != h) {
                        lp.width = w
                        lp.height = h
                        view.layoutParams = lp
                        view.measure(
                            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
                        )
                        view.layout(0, 0, w, h)
                        view.pivotX = w / 2f
                        view.pivotY = h / 2f
                    }
                    val tx = cx - w / 2f
                    val ty = cy - h / 2f
                    if (view.translationX != tx) view.translationX = tx
                    if (view.translationY != ty) view.translationY = ty
                    if (view.scaleX != sx) view.scaleX = sx
                    if (view.scaleY != sy) view.scaleY = sy
                    if (view.rotation != rot) view.rotation = rot
                    if (view.alpha != st.alpha) view.alpha = st.alpha.coerceIn(0f, 1f)
                    if (view.backdropSource !== bd) view.backdropSource = bd
                    if (appliedSpec[id] != st.spec) {
                        appliedSpec[id] = st.spec
                        apply(view, st.spec)
                    }
                }
            }
            val vis = if (visible) View.VISIBLE else View.INVISIBLE
            if (view.visibility != vis) view.visibility = vis
        }
    }

    private fun createView(): NonInteractiveLiquidGlassView {
        val v = NonInteractiveLiquidGlassView(context).apply {
            isClickable = false
            isFocusable = false
            isFocusableInTouchMode = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            enablePressEffect = false
            enableDynamicBackground = dynamic && resumed
            useShaderPipeline = true
            useHardwareBlurWhenPossible = true
            adaptiveLensScale = true
            refractionOutward = false
            enableSensorHighlight = resumed
            setWillNotDraw(false)
            visibility = View.INVISIBLE
        }
        root.addView(v, FrameLayout.LayoutParams(1, 1))
        return v
    }

    private fun apply(v: NonInteractiveLiquidGlassView, s: GlassPaneSpec) {
        v.material = s.material
        v.enableAdaptiveTint = false
        v.blurAmount = s.blurAmount
        v.refractionHeight = s.refractionPx
        v.bevelWidth = s.bevelPx
        v.edgeSoftness = s.edgeSoftnessPx
        v.dispersionStrength = s.dispersion
        v.saturation = s.saturation
        v.cornerRadius = s.cornerPx
        v.setGlassTint(s.tintArgb, s.tintAlpha)
        v.invalidate()
    }
}

/**
 * A pane of glass for a Home control. Draws nothing itself (the real glass is in the host layer below the Home UI); it only
 * reports its position and look, plus the optional highlight rim on top.
 */
@Composable
fun BoxScope.QweaGlassPane(
    host: GlassPaneHost,
    shape: Shape,
    borderWidth: Dp,
    highlightColor: Color?,
    tintOverride: Color?,
    modifier: Modifier = Modifier.matchParentSize()
) {
    val palette = LocalWallpaperDynamicPalette.current
    val tweaks = LocalLiquidGlassTweaks.current
    val density = LocalDensity.current
    val alphaMul = LocalGlassPaneAlpha.current
    val liquid = GlassEngine.liquid
    val id = remember(host) { host.newId() }
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    val blurFactor = palette.surfaceBlurIntensity.coerceIn(0f, 1f)
    val dispersionFactor = tweaks.dispersionScale.coerceIn(0f, 1f)
    val refractionFactor = tweaks.refractionScale.coerceIn(0f, 1f)

    val cornerPx = remember(shape, sizePx, density) {
        val w = sizePx.width.toFloat().coerceAtLeast(1f)
        val h = sizePx.height.toFloat().coerceAtLeast(1f)
        when {
            shape === CircleShape -> min(w, h) * 0.5f
            shape is CornerBasedShape -> shape.topStart.toPx(Size(w, h), density)
            else -> with(density) { 24.dp.toPx() }
        }.coerceAtLeast(0f)
    }
    val tint = tintOverride ?: Color.White.copy(alpha = 0.08f)
    val spec = GlassPaneSpec(
        material = GlassMaterial.CLEAR,
        blurAmount = if (liquid) (0.04f + blurFactor * 0.24f).coerceIn(0.04f, 0.30f) else (0.34f + blurFactor * 0.36f).coerceIn(0.34f, 0.70f),
        refractionPx = with(density) { if (liquid) (26f + blurFactor * 18f + refractionFactor * 48f).dp.toPx() else 1.5.dp.toPx() },
        bevelPx = with(density) { if (liquid) (10f + blurFactor * 5f + refractionFactor * 14f).dp.toPx() else 3.dp.toPx() },
        edgeSoftnessPx = with(density) { 1.6.dp.toPx() },
        dispersion = if (liquid) 0.03f + dispersionFactor * 0.42f else 0f,
        saturation = if (liquid) 144f else 125f,
        cornerPx = cornerPx,
        tintArgb = tint.toArgb(),
        tintAlpha = tint.alpha
    )
    SideEffect { host.setSpec(id, spec, alphaMul) }
    DisposableEffect(host, id) { onDispose { host.remove(id) } }

    Box(
        modifier = modifier
            .onSizeChanged { if (it != sizePx) sizePx = it }
            .onGloballyPositioned { host.setCoords(id, it) }
    ) {
        if (highlightColor != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = borderWidth,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                highlightColor.copy(alpha = 0.92f),
                                Color.White.copy(alpha = 0.52f),
                                palette.primaryEdgeTint.copy(alpha = 0.68f),
                                highlightColor.copy(alpha = 0.85f)
                            )
                        ),
                        shape = shape
                    )
            )
        }
    }
}
