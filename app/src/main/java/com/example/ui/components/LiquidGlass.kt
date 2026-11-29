package com.example.ui.components

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.rememberAsyncImagePainter
import com.example.liquidglass.GlassMaterial
import com.example.liquidglass.LiquidGlassView
import com.example.model.WallpaperMode
import com.example.model.WallpaperPreset
import com.example.ui.theme.GlassClearBase
import com.example.ui.theme.GlassClearTint
import com.example.ui.theme.GlassModalBase
import com.example.ui.theme.GlassModalTint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.min

@Immutable
data class WallpaperDynamicPalette(
    val primaryEdgeTint: Color = Color(0xFF7C5CFF),
    val secondaryEdgeTint: Color = Color(0xFF5865F2),
    val ambientSurfaceTint: Color = Color(0xFF1F1942),
    val surfaceBlurIntensity: Float = 0.65f
)

val LocalWallpaperDynamicPalette = compositionLocalOf { WallpaperDynamicPalette() }

/**
 * Shared Android View hosts powering `QWEA0/Liquid-Glass-Android` backdrop capture:
 * - [LocalQweaBackdropView]: Wallpaper host behind Home icons, dock, search pill, widgets, and pods.
 * - [LocalQweaModalBackdropView]: Full Home layer (Wallpaper + Pager + Dock) behind open Folders, menus, and Spotlight.
 * - [LocalHasBackdropWallpaper]: Whether an actual image bitmap is available in the wallpaper host for lens refraction.
 */
val LocalQweaBackdropView = compositionLocalOf<View?> { null }
val LocalQweaModalBackdropView = compositionLocalOf<View?> { null }
val LocalIsSystemWallpaper = compositionLocalOf { false }
val LocalHasBackdropWallpaper = compositionLocalOf { false }
val LocalBackdropContentVersion = compositionLocalOf { 0 }
val LocalIsGlassBackdropMoving = compositionLocalOf { false }

@Immutable
data class LiquidGlassTweaks(
    val dispersionScale: Float = 0.50f,
    val refractionScale: Float = 0.55f
)

val LocalLiquidGlassTweaks = compositionLocalOf { LiquidGlassTweaks() }

/**
 * Offscreen invisible mirror View at root (0,0) matching screen bounds, used as `backdropSource`
 * for floating Modals, Folders, and Spotlight. Draws the wallpaper backdrop even when hidden via
 * `View.INVISIBLE` (in SYSTEM wallpaper mode) followed by the sharp unblurred Home layer on top.
 */
class QweaModalBackdropMirrorView(context: Context) : View(context) {
    var wallpaperBackdropView: View? = null
    var homeContentView: View? = null

    init {
        visibility = INVISIBLE
        isClickable = false
        isFocusable = false
        isFocusableInTouchMode = false
        setWillNotDraw(false)
    }

    override fun dispatchTouchEvent(event: MotionEvent?): Boolean = false

    override fun onTouchEvent(event: MotionEvent?): Boolean = false

    override fun draw(canvas: Canvas) {
        val wpView = wallpaperBackdropView
        val homeView = homeContentView
        if (wpView != null && wpView.visibility != VISIBLE) {
            wpView.draw(canvas)
        }
        homeView?.draw(canvas)
    }
}

/**
 * Non-interactive wrapper around [LiquidGlassView].
 * QWEA0's base `LiquidGlassView.onTouchEvent` unconditionally returns `true` even when
 * `enablePressEffect = false` and `isClickable = false`, which causes Compose `AndroidViewHolder`
 * to consume touches and block parent `Modifier.clickable` (e.g. Jiggle `Edit` / `Done` buttons).
 */
internal class NonInteractiveLiquidGlassView(context: Context) : LiquidGlassView(context) {
    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean = false

    override fun onTouchEvent(event: MotionEvent): Boolean = false
}

/**
 * Unattached proxy `backdropSource` used when a Liquid Glass tile, folder, or widget is wobbling
 * (Jiggle Mode) or scaled. Draws the real stationary [realBackdrop] counter-rotated by
 * `-[wiggleAngleDeg]` and counter-scaled by `1 / [contentScale]` around [ownerGlassView]'s screen
 * center so that Compose's forward `graphicsLayer` rotation cancels out to 0° net backdrop
 * rotation on screen while beveled glass rims wobble smoothly over live wallpaper pixels.
 */
internal class JiggleBackdropProxyView(context: Context) : View(context) {
    var realBackdrop: View? = null
    var ownerGlassView: View? = null
    var wiggleAngleDeg: Float = 0f
    var contentScale: Float = 1f

    private val realLoc = IntArray(2)
    private val glassLoc = IntArray(2)

    init {
        visibility = INVISIBLE
        isClickable = false
        isFocusable = false
        isFocusableInTouchMode = false
        setWillNotDraw(false)
    }

    fun syncBoundsWith(backdrop: View) {
        backdrop.getLocationOnScreen(realLoc)
        val targetW = (realLoc[0] + backdrop.width).coerceAtLeast(1)
        val targetH = (realLoc[1] + backdrop.height).coerceAtLeast(1)
        if (left != 0 || top != 0 || right != targetW || bottom != targetH) {
            layout(0, 0, targetW, targetH)
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean = false

    override fun onTouchEvent(event: MotionEvent?): Boolean = false

    override fun draw(canvas: Canvas) {
        val real = realBackdrop ?: return
        val gv = ownerGlassView
        if (gv == null || gv.width <= 0 || gv.height <= 0) {
            real.draw(canvas)
            return
        }
        real.getLocationOnScreen(realLoc)
        gv.getLocationOnScreen(glassLoc)

        val pivotX = glassLoc[0] + gv.width * 0.5f
        val pivotY = glassLoc[1] + gv.height * 0.5f
        val invScale = if (abs(contentScale - 1f) > 0.005f && contentScale > 0.2f) 1f / contentScale else 1f

        val saveCount = canvas.save()
        if (abs(wiggleAngleDeg) > 0.01f) {
            canvas.rotate(-wiggleAngleDeg, pivotX, pivotY)
        }
        if (invScale != 1f) {
            canvas.scale(invScale, invScale, pivotX, pivotY)
        }
        canvas.translate(realLoc[0].toFloat(), realLoc[1].toFloat())
        real.draw(canvas)
        canvas.restoreToCount(saveCount)
    }
}

private val IS_ROBOLECTRIC: Boolean
    get() = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

/**
 * Legacy single-pass GPU backdrop blur state kept as a Robolectric & Dialog-window fallback
 * for surfaces inside separate Android Dialog windows (e.g., Material3 ModalBottomSheet).
 */
@Stable
class LiquidGlassBackdropState(
    val rawLayer: GraphicsLayer,
    val blurredLayer: GraphicsLayer
) {
    var originInRoot by mutableStateOf(Offset.Zero)
    var hasRecordedFrame by mutableStateOf(false)
    var isBackdropBlurAvailable by mutableStateOf(false)
    var cachedBlurRadiusPx by mutableFloatStateOf(-1f)
}

val LocalLiquidGlassBackdrop = compositionLocalOf<LiquidGlassBackdropState?> { null }

@Composable
fun rememberLiquidGlassBackdropState(): LiquidGlassBackdropState {
    val rawLayer = rememberGraphicsLayer()
    val blurredLayer = rememberGraphicsLayer()
    return remember(rawLayer, blurredLayer) {
        LiquidGlassBackdropState(rawLayer = rawLayer, blurredLayer = blurredLayer)
    }
}

fun Modifier.liquidGlassBackdropSource(
    state: LiquidGlassBackdropState,
    blurRadiusDp: Dp = 26.dp,
    enabled: Boolean = true
): Modifier = this
    .onGloballyPositioned { coords ->
        state.originInRoot = coords.positionInRoot()
    }
    .drawWithContent {
        if (!enabled) {
            state.isBackdropBlurAvailable = false
            state.hasRecordedFrame = false
            drawContent()
            return@drawWithContent
        }

        state.rawLayer.record {
            this@drawWithContent.drawContent()
        }
        drawLayer(state.rawLayer)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val radiusPx = blurRadiusDp.toPx().coerceIn(2f, 96f)
            if (abs(state.cachedBlurRadiusPx - radiusPx) > 1f) {
                runCatching {
                    state.blurredLayer.renderEffect = AndroidRenderEffect.createBlurEffect(
                        radiusPx,
                        radiusPx,
                        Shader.TileMode.CLAMP
                    ).asComposeRenderEffect()
                    state.cachedBlurRadiusPx = radiusPx
                }
            }
            runCatching {
                state.blurredLayer.record {
                    drawLayer(state.rawLayer)
                }
                state.isBackdropBlurAvailable = true
                state.hasRecordedFrame = true
            }.onFailure {
                state.isBackdropBlurAvailable = false
            }
        } else {
            state.isBackdropBlurAvailable = false
            state.hasRecordedFrame = false
        }
    }

/**
 * Android View wallpaper host powering `QWEA0/Liquid-Glass-Android` backdrop capture across all
 * translucent Home, Dock, Widget, Folder, App Box, App Library, and Modal surfaces.
 */
@Composable
fun QweaWallpaperBackdropHost(
    wallpaperMode: WallpaperMode,
    activePreset: WallpaperPreset,
    customWallpaperPath: String?,
    wallpaperScale: Float,
    isWallpaperDimmed: Boolean,
    blurDp: Dp,
    resumeTrigger: Int = 0,
    onBackdropViewReady: (View?) -> Unit,
    onHasBackdropBitmapChanged: (Boolean) -> Unit = {},
    onBackdropContentVersionChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalWallpaperDynamicPalette.current
    val density = LocalDensity.current
    val isSystemWallpaper = wallpaperMode == WallpaperMode.SYSTEM

    var systemWallpaperEventSeq by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    DisposableEffect(wallpaperMode) {
        if (wallpaperMode == WallpaperMode.SYSTEM &&
            !IS_ROBOLECTRIC &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1
        ) {
            val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull()
            val listener = WallpaperManager.OnColorsChangedListener { _, which ->
                if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                    systemWallpaperEventSeq++
                }
            }
            runCatching {
                wm?.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
            }
            onDispose {
                runCatching { wm?.removeOnColorsChangedListener(listener) }
            }
        } else {
            onDispose { }
        }
    }

    // Decode custom photo wallpaper or attempt zero-permission system wallpaper capture off main thread
    var customBitmap by remember(wallpaperMode, customWallpaperPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(wallpaperMode, customWallpaperPath) {
        customBitmap = if (wallpaperMode == WallpaperMode.CUSTOM_PHOTO && !customWallpaperPath.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                decodeSampledWallpaperBitmap(customWallpaperPath, maxDimension = 1920)
            }
        } else {
            null
        }
    }

    // Note: key `remember` on `wallpaperMode` ONLY (not `resumeTrigger`), so resuming never flashes null
    var systemBitmap by remember(wallpaperMode) { mutableStateOf<Bitmap?>(null) }
    // Returning to the launcher must be instant: only decode the system wallpaper again when it actually changed
    // (cheap id check), never on every resume - the decode used to restart the whole glass backdrop each time.
    var loadedSystemWallpaperId by remember(wallpaperMode) { mutableStateOf(-1) }
    LaunchedEffect(wallpaperMode, resumeTrigger, systemWallpaperEventSeq) {
        if (wallpaperMode == WallpaperMode.SYSTEM && !IS_ROBOLECTRIC) {
            val currentId = withContext(Dispatchers.IO) {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        WallpaperManager.getInstance(context).getWallpaperId(WallpaperManager.FLAG_SYSTEM)
                    } else -2
                }.getOrDefault(-2)
            }
            val unchanged = currentId >= 0 && currentId == loadedSystemWallpaperId && systemBitmap != null
            if (!unchanged) {
                val bmp = withContext(Dispatchers.IO) {
                    tryLoadSystemWallpaperBitmap(context, maxDimension = 1920)
                }
                if (bmp != null || systemBitmap == null) systemBitmap = bmp
                loadedSystemWallpaperId = currentId
            }
        } else {
            systemBitmap = null
        }
    }

    val hasBackdropBitmap = when (wallpaperMode) {
        WallpaperMode.PRESET -> true
        WallpaperMode.CUSTOM_PHOTO -> customBitmap != null
        WallpaperMode.SYSTEM -> systemBitmap != null
    }
    LaunchedEffect(hasBackdropBitmap) {
        onHasBackdropBitmapChanged(hasBackdropBitmap)
    }

    val backdropContentVersion = remember(
        wallpaperMode,
        activePreset,
        customWallpaperPath,
        systemBitmap,
        customBitmap,
        isWallpaperDimmed,
        blurDp,
        wallpaperScale,
        GlassAlign.dx,
        GlassAlign.dy,
        GlassAlign.scale
    ) {
        var h = wallpaperMode.ordinal
        h = 31 * h + activePreset.ordinal
        h = 31 * h + (customWallpaperPath?.hashCode() ?: 0)
        h = 31 * h + (systemBitmap?.generationId ?: 0)
        h = 31 * h + (customBitmap?.generationId ?: 0)
        h = 31 * h + (if (isWallpaperDimmed) 1 else 0)
        h = 31 * h + (blurDp.value * 10f).toInt()
        h = 31 * h + (wallpaperScale * 100f).toInt()
        h = 31 * h + (GlassAlign.dx * 10000f).toInt()
        h = 31 * h + (GlassAlign.dy * 10000f).toInt()
        h = 31 * h + (GlassAlign.scale * 1000f).toInt()
        h
    }
    LaunchedEffect(backdropContentVersion) {
        onBackdropContentVersionChanged(backdropContentVersion)
    }

    if (IS_ROBOLECTRIC) {
        Box(modifier = modifier.fillMaxSize()) {
            when {
                isSystemWallpaper -> Unit
                wallpaperMode == WallpaperMode.CUSTOM_PHOTO &&
                    !customWallpaperPath.isNullOrBlank() &&
                    File(customWallpaperPath).exists() -> {
                    Image(
                        painter = rememberAsyncImagePainter(model = File(customWallpaperPath)),
                        contentDescription = "Custom Wallpaper",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    Image(
                        painter = painterResource(id = activePreset.drawableRes),
                        contentDescription = activePreset.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            val dimExtra = if (isWallpaperDimmed) 0.30f else 0f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = (if (isSystemWallpaper) 0.04f else 0.06f) + dimExtra),
                                palette.ambientSurfaceTint.copy(alpha = 0.04f + dimExtra * 0.65f),
                                Color.Black.copy(alpha = (if (isSystemWallpaper) 0.14f else 0.16f) + dimExtra)
                            )
                        )
                    )
            )
        }
        return
    }

    val blurPx = with(density) { blurDp.toPx() }
    val dimExtra = if (isWallpaperDimmed) 0.30f else 0f
    val topScrimColor = if (isSystemWallpaper) {
        Color.Black.copy(alpha = dimExtra).toArgb()
    } else {
        Color.Black.copy(alpha = 0.05f + dimExtra).toArgb()
    }
    val midScrimColor = if (isSystemWallpaper) {
        palette.ambientSurfaceTint.copy(alpha = dimExtra * 0.35f).toArgb()
    } else {
        palette.ambientSurfaceTint.copy(alpha = 0.04f + dimExtra * 0.60f).toArgb()
    }
    val botScrimColor = if (isSystemWallpaper) {
        Color.Black.copy(alpha = dimExtra).toArgb()
    } else {
        Color.Black.copy(alpha = 0.14f + dimExtra).toArgb()
    }

    AndroidView(
        factory = { ctx ->
            val imageView = ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                isClickable = false
                isFocusable = false
                setTag(TAG_IMAGE_VIEW)
            }
            val overlayView = View(ctx).apply {
                isClickable = false
                isFocusable = false
                setTag(TAG_OVERLAY_VIEW)
            }
            WallpaperHostLayout(ctx).apply {
                clipChildren = false
                clipToPadding = false
                isClickable = false
                isFocusable = false
                isFocusableInTouchMode = false
                addView(
                    imageView,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                )
                addView(
                    overlayView,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                )
                onBackdropViewReady(this)
            }
        },
        update = { container ->
            // In SYSTEM mode keep the container INVISIBLE so OS live wallpaper shines behind MainActivity,
            // while BackdropCapture.draw(canvas, container, glassView) and QweaModalBackdropMirrorView
            // still draw imageView + overlayView pixels for lens refraction.
            val aligning = isSystemWallpaper && GlassAlign.editing
            val targetVis = if (isSystemWallpaper && !aligning) View.INVISIBLE else View.VISIBLE
            if (container.visibility != targetVis) {
                container.visibility = targetVis
            }
            // while aligning, show the glass' copy half transparent over the real wallpaper so the two can be lined up
            val targetAlpha = if (aligning) 0.5f else 1f
            if (container.alpha != targetAlpha) container.alpha = targetAlpha

            val imageView = container.findViewWithTag<ImageView>(TAG_IMAGE_VIEW)
            val overlayView = container.findViewWithTag<View>(TAG_OVERLAY_VIEW)

            imageView?.apply {
                val alignScale = if (isSystemWallpaper) GlassAlign.scale else 1f
                val finalScale = wallpaperScale * alignScale
                if (scaleX != finalScale) scaleX = finalScale
                if (scaleY != finalScale) scaleY = finalScale
                // never move the copy further than the bitmap reaches, so no empty strip can show next to it
                val maxTx = ((width * finalScale - container.width) / 2f).coerceAtLeast(0f)
                val maxTy = ((height * finalScale - container.height) / 2f).coerceAtLeast(0f)
                var tx = if (isSystemWallpaper) GlassAlign.dx * container.width else 0f
                var ty = if (isSystemWallpaper) GlassAlign.dy * container.height else 0f
                if (isSystemWallpaper && width > 0 && height > 0 && container.width > 0 && container.height > 0) {
                    val cTx = tx.coerceIn(-maxTx, maxTx)
                    val cTy = ty.coerceIn(-maxTy, maxTy)
                    if (cTx != tx) { tx = cTx; GlassAlign.dx = cTx / container.width }
                    if (cTy != ty) { ty = cTy; GlassAlign.dy = cTy / container.height }
                }
                if (translationX != tx) translationX = tx
                if (translationY != ty) translationY = ty
                val sysBmp = systemBitmap
                val customBmp = customBitmap
                when {
                    isSystemWallpaper && sysBmp != null -> {
                        if (visibility != View.VISIBLE) visibility = View.VISIBLE
                        // Cover the screen with the WHOLE bitmap (not a crop of it), so moving it while aligning can reveal the
                        // part of the wallpaper that lies beyond the screen instead of an empty edge.
                        (container as? WallpaperHostLayout)?.setBitmapSize(sysBmp.width, sysBmp.height)
                        if (scaleType != ImageView.ScaleType.FIT_XY) scaleType = ImageView.ScaleType.FIT_XY
                        if (getTag(KEY_BOUND_SYSTEM) != sysBmp.generationId) {
                            setImageBitmap(sysBmp)
                            setTag(KEY_BOUND_SYSTEM, sysBmp.generationId)
                            setTag(KEY_BOUND_PATH, null)
                            setTag(KEY_BOUND_PRESET, null)
                        }
                    }
                    isSystemWallpaper -> {
                        if (visibility != View.GONE) visibility = View.GONE
                        if (getTag(KEY_BOUND_SYSTEM) != null || drawable != null) {
                            setImageDrawable(null)
                            setTag(KEY_BOUND_SYSTEM, null)
                            setTag(KEY_BOUND_PATH, null)
                            setTag(KEY_BOUND_PRESET, null)
                        }
                    }
                    wallpaperMode == WallpaperMode.CUSTOM_PHOTO && customBmp != null -> {
                        (container as? WallpaperHostLayout)?.setBitmapSize(0, 0)
                        if (scaleType != ImageView.ScaleType.CENTER_CROP) scaleType = ImageView.ScaleType.CENTER_CROP
                        if (visibility != View.VISIBLE) visibility = View.VISIBLE
                        val customKey = "${customWallpaperPath}_${customBmp.generationId}"
                        if (getTag(KEY_BOUND_PATH) != customKey) {
                            setImageBitmap(customBmp)
                            setTag(KEY_BOUND_PATH, customKey)
                            setTag(KEY_BOUND_PRESET, null)
                            setTag(KEY_BOUND_SYSTEM, null)
                        }
                    }
                    else -> {
                        (container as? WallpaperHostLayout)?.setBitmapSize(0, 0)
                        if (scaleType != ImageView.ScaleType.CENTER_CROP) scaleType = ImageView.ScaleType.CENTER_CROP
                        if (visibility != View.VISIBLE) visibility = View.VISIBLE
                        if (getTag(KEY_BOUND_PRESET) != activePreset.drawableRes) {
                            setImageResource(activePreset.drawableRes)
                            setTag(KEY_BOUND_PRESET, activePreset.drawableRes)
                            setTag(KEY_BOUND_PATH, null)
                            setTag(KEY_BOUND_SYSTEM, null)
                        }
                    }
                }
            }

            val scrimKey = Triple(topScrimColor, midScrimColor, botScrimColor)
            if (overlayView != null && overlayView.getTag(KEY_BOUND_SCRIM) != scrimKey) {
                overlayView.setTag(KEY_BOUND_SCRIM, scrimKey)
                overlayView.background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(topScrimColor, midScrimColor, botScrimColor)
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val desiredBlurKey = if (!isSystemWallpaper && blurPx > 1f) blurPx.toInt() else 0
                if (container.getTag(KEY_BOUND_BLUR) != desiredBlurKey) {
                    container.setTag(KEY_BOUND_BLUR, desiredBlurKey)
                    if (desiredBlurKey > 0) {
                        container.setRenderEffect(
                            AndroidRenderEffect.createBlurEffect(
                                desiredBlurKey.toFloat(),
                                desiredBlurKey.toFloat(),
                                Shader.TileMode.CLAMP
                            )
                        )
                    } else {
                        container.setRenderEffect(null)
                    }
                }
            }
            onBackdropViewReady(container)
        },
        onRelease = {
            onBackdropViewReady(null)
        },
        modifier = modifier.fillMaxSize()
    )
}

/** Holds the wallpaper image; when a bitmap size is set the image is laid out to cover the screen at full size, centred. */
internal class WallpaperHostLayout(context: Context) : FrameLayout(context) {
    private var bmpW = 0
    private var bmpH = 0

    fun setBitmapSize(w: Int, h: Int) {
        if (w != bmpW || h != bmpH) {
            bmpW = w
            bmpH = h
            requestLayout()
        }
    }

    private fun coverSize(): Pair<Int, Int>? {
        if (bmpW <= 0 || bmpH <= 0 || measuredWidth <= 0 || measuredHeight <= 0) return null
        val s = maxOf(measuredWidth.toFloat() / bmpW, measuredHeight.toFloat() / bmpH)
        return Pair((bmpW * s).toInt().coerceAtLeast(measuredWidth), (bmpH * s).toInt().coerceAtLeast(measuredHeight))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val size = coverSize() ?: return
        getChildAt(0)?.measure(
            MeasureSpec.makeMeasureSpec(size.first, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(size.second, MeasureSpec.EXACTLY)
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val img = getChildAt(0) ?: return
        if (coverSize() == null) return
        val w = img.measuredWidth
        val h = img.measuredHeight
        val l = (right - left - w) / 2
        val t = (bottom - top - h) / 2
        img.layout(l, t, l + w, t + h)
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean = false
    override fun onTouchEvent(event: MotionEvent?): Boolean = false
}

private const val TAG_IMAGE_VIEW = "qwea_backdrop_image"
private const val TAG_OVERLAY_VIEW = "qwea_backdrop_overlay"
private const val KEY_BOUND_PRESET = 0x7f0b0001
private const val KEY_BOUND_PATH = 0x7f0b0002
private const val KEY_BOUND_SYSTEM = 0x7f0b0003
private const val KEY_BOUND_SCRIM = 0x7f0b0004
private const val KEY_BOUND_BLUR = 0x7f0b0005
private const val KEY_APPLIED_GLASS_CONFIG = 0x7f0b0006
private const val KEY_PENDING_SETTLE_RUNNABLE = 0x7f0b0007

/**
 * Android only hands the real system wallpaper to apps that hold file access (READ_EXTERNAL_STORAGE up to Android 12,
 * "All files access" on 13+). Without it the calls below quietly return the phone's DEFAULT wallpaper - a picture that does
 * not match what the user actually sees - so we refuse to use them and the glass stays frosted instead of bending the wrong image.
 */
internal fun canReadSystemWallpaper(context: android.content.Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && android.os.Environment.isExternalStorageManager()) return true
    return androidx.core.content.ContextCompat.checkSelfPermission(
        context, android.Manifest.permission.READ_EXTERNAL_STORAGE
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
}

internal fun isLiveWallpaperActive(context: android.content.Context): Boolean =
    runCatching { WallpaperManager.getInstance(context).wallpaperInfo != null }.getOrDefault(false)

private fun tryLoadSystemWallpaperBitmap(context: android.content.Context, maxDimension: Int): Bitmap? = runCatching {
    val wm = WallpaperManager.getInstance(context) ?: return@runCatching null
    // A live wallpaper only has a preview thumbnail (never what is on screen) and without file access we would get the default
    // wallpaper: in both cases there is nothing true to bend, so use frosted glass rather than a mismatching copy.
    if (wm.wallpaperInfo != null) return@runCatching null
    if (!canReadSystemWallpaper(context)) return@runCatching null
    val drawable = runCatching { wm.peekDrawable() }.getOrNull()
        ?: runCatching { wm.peekFastDrawable() }.getOrNull()
        ?: runCatching { wm.drawable }.getOrNull()
        ?: runCatching { wm.fastDrawable }.getOrNull()

    if (drawable != null) {
        val rawW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxDimension
        val rawH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxDimension
        val scale = min(1f, maxDimension.toFloat() / maxOf(rawW, rawH).coerceAtLeast(1).toFloat())
        val w = (rawW * scale).toInt().coerceAtLeast(1)
        val h = (rawH * scale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return@runCatching bmp
    }

    if (wm.wallpaperInfo == null) {
        val pfd = runCatching { wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
        if (pfd != null) {
            return@runCatching pfd.use { descriptor ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFileDescriptor(descriptor.fileDescriptor, null, bounds)
                var sample = 1
                while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeFileDescriptor(descriptor.fileDescriptor, null, opts)
            }
        }
    }
    null
}.getOrNull()

private fun decodeSampledWallpaperBitmap(path: String, maxDimension: Int): Bitmap? = runCatching {
    val file = File(path)
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    var sample = 1
    while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    BitmapFactory.decodeFile(file.absolutePath, opts)
}.getOrNull()

private data class QweaGlassAppliedConfig(
    val backdropIdentityHash: Int,
    val backdropContentVersion: Int,
    val material: GlassMaterial,
    val highContrast: Boolean,
    val isResumed: Boolean,
    val usingJiggleProxy: Boolean,
    val blurAmount: Float,
    val refractionPx: Float,
    val bevelPx: Float,
    val edgeSoftnessPx: Float,
    val dispersionStrength: Float,
    val saturation: Float,
    val cornerPx: Float,
    val tintArgb: Int,
    val tintAlpha: Float
)

private fun schedulePostSettleGlassInvalidate(view: LiquidGlassView) {
    val prev = view.getTag(KEY_PENDING_SETTLE_RUNNABLE) as? Runnable
    if (prev != null) view.removeCallbacks(prev)
    val runnable = Runnable {
        if (view.isAttachedToWindow) {
            view.invalidate()
        }
    }
    view.setTag(KEY_PENDING_SETTLE_RUNNABLE, runnable)
    view.postDelayed(runnable, 48L)
}

/**
 * Genuine `QWEA0/Liquid-Glass-Android` backdrop view placed behind transparent Compose card content.
 * Uses [GlassMaterial.CLEAR] on Home surfaces (Dock, Search Pill, App Boxes, Folder Tiles, Widgets, Pods)
 * and [GlassMaterial.REGULAR] on floating Modals/Menus, with hardware tilt-sensor specular highlights
 * and subtle chromatic edge dispersion.
 */
@Composable
fun BoxScope.QweaLiquidGlassBackground(
    shape: Shape = RoundedCornerShape(28.dp),
    highContrast: Boolean = false,
    borderWidth: Dp = 0.95.dp,
    highlightColor: Color? = null,
    tintOverride: Color? = null,
    useModalBackdrop: Boolean = highContrast,
    dynamicBackground: Boolean = false,
    wiggleAngleDeg: Float = 0f,
    contentScale: Float = 1f,
    refractEnabled: Boolean = true,
    modifier: Modifier = Modifier.matchParentSize()
) {
    QweaLiquidGlassSurfaceInternal(
        shape = shape,
        highContrast = highContrast,
        borderWidth = borderWidth,
        highlightColor = highlightColor,
        tintOverride = tintOverride,
        useModalBackdrop = useModalBackdrop,
        dynamicBackground = dynamicBackground,
        wiggleAngleDeg = wiggleAngleDeg,
        contentScale = contentScale,
        refractEnabled = refractEnabled,
        modifier = modifier
    )
}

@Composable
fun QweaLiquidGlassSurfaceInternal(
    shape: Shape = RoundedCornerShape(28.dp),
    highContrast: Boolean = false,
    borderWidth: Dp = 0.95.dp,
    highlightColor: Color? = null,
    tintOverride: Color? = null,
    useModalBackdrop: Boolean = highContrast,
    dynamicBackground: Boolean = false,
    wiggleAngleDeg: Float = 0f,
    contentScale: Float = 1f,
    refractEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalWallpaperDynamicPalette.current
    val glassTweaks = LocalLiquidGlassTweaks.current
    val wallpaperBackdropView = LocalQweaBackdropView.current
    val modalBackdropView = LocalQweaModalBackdropView.current
    val isSystemWallpaper = LocalIsSystemWallpaper.current
    val hasBackdropWallpaper = LocalHasBackdropWallpaper.current
    val backdropContentVersion = LocalBackdropContentVersion.current
    val isGlobalBackdropMoving = LocalIsGlassBackdropMoving.current

    val activeBackdropView = if (useModalBackdrop) {
        modalBackdropView ?: wallpaperBackdropView
    } else {
        wallpaperBackdropView
    }

    val isJigglingOrScaled = abs(wiggleAngleDeg) > 0.01f || abs(contentScale - 1f) > 0.005f
    val effectiveDynamicBackground = dynamicBackground || isJigglingOrScaled || isGlobalBackdropMoving || useModalBackdrop

    // Run hardware AGSL LiquidGlassView lens when refractEnabled is true and backdropSource has wallpaper pixels.
    // While morphing/scaling from origin or when Android 13+ blocks pixel readback without permission, render
    // crisp Compose frosted/crystal rim glass so off-screen transform frames or empty buffers are never captured.
    val canRefractBackdrop = !IS_ROBOLECTRIC &&
        refractEnabled &&
        activeBackdropView != null &&
        (hasBackdropWallpaper || !isSystemWallpaper)

    val paneHost = LocalGlassPaneHost.current
    if (canRefractBackdrop && paneHost != null && LocalUseGlassPanes.current && GlassEngine.panes && !useModalBackdrop) {
        Box(modifier = modifier) {
            QweaGlassPane(
                host = paneHost,
                shape = shape,
                borderWidth = borderWidth,
                highlightColor = highlightColor,
                tintOverride = tintOverride
            )
        }
        return
    }

    if (!canRefractBackdrop) {
        Box(
            modifier = modifier.liquidGlass(
                shape = shape,
                highContrast = highContrast,
                borderWidth = borderWidth,
                highlightColor = highlightColor,
                crystalTransparent = isSystemWallpaper && !useModalBackdrop && !hasBackdropWallpaper
            )
        )
        return
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var sizePx by remember { mutableStateOf(IntSize.Zero) }
    var lastBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var glassViewRef by remember { mutableStateOf<LiquidGlassView?>(null) }
    val jiggleProxyView = remember(context) { JiggleBackdropProxyView(context) }

    // Until the real glass has drawn its first frames, show the frosted fallback in its place so a freshly opened folder / search
    // surface is never see-through or empty for a moment ("glass loading in after it opens").
    var glassReady by remember { mutableStateOf(false) }
    LaunchedEffect(glassViewRef) {
        if (glassViewRef != null && !glassReady) {
            repeat(4) { androidx.compose.runtime.withFrameNanos { } }
            glassReady = true
        }
    }

    val latestDynamicActive = rememberUpdatedState(effectiveDynamicBackground && isResumed)
    DisposableEffect(glassViewRef, effectiveDynamicBackground, isResumed) {
        val gv = glassViewRef
        if (gv != null && effectiveDynamicBackground && isResumed) {
            val choreographer = Choreographer.getInstance()
            var running = true
            val callback = object : Choreographer.FrameCallback {
                override fun doFrame(frameTimeNanos: Long) {
                    if (!running || !latestDynamicActive.value) return
                    if (gv.isAttachedToWindow &&
                        gv.visibility == View.VISIBLE &&
                        gv.width > 0 &&
                        gv.height > 0
                    ) {
                        gv.invalidate()
                    }
                    choreographer.postFrameCallback(this)
                }
            }
            choreographer.postFrameCallback(callback)
            onDispose {
                running = false
                choreographer.removeFrameCallback(callback)
                gv.postOnAnimation {
                    if (gv.isAttachedToWindow) {
                        gv.invalidate()
                    }
                }
            }
        } else {
            onDispose { }
        }
    }

    val blurFactor = palette.surfaceBlurIntensity.coerceIn(0f, 1f)
    val resolvedMaterial = if (highContrast) GlassMaterial.REGULAR else GlassMaterial.CLEAR

    val cornerPx = remember(shape, sizePx, density, layoutDirection) {
        val w = sizePx.width.toFloat().coerceAtLeast(1f)
        val h = sizePx.height.toFloat().coerceAtLeast(1f)
        when {
            shape === CircleShape -> min(w, h) * 0.5f
            shape is CornerBasedShape -> shape.topStart.toPx(Size(w, h), density)
            else -> with(density) { 24.dp.toPx() }
        }.coerceAtLeast(0f)
    }

    val dispersionFactor = glassTweaks.dispersionScale.coerceIn(0f, 1f)
    val refractionFactor = glassTweaks.refractionScale.coerceIn(0f, 1f)

    val liquidOn = GlassEngine.liquid
    // QWEA0 LiquidGlassView computes blurRadius = (4 + blurAmount * 32) * material.blurScale
    val blurAmountVal = if (!liquidOn) {
        (0.34f + blurFactor * 0.36f).coerceIn(0.34f, 0.70f)
    } else if (highContrast) {
        (0.22f + blurFactor * 0.54f).coerceIn(0.20f, 0.78f)
    } else {
        (0.04f + blurFactor * 0.24f).coerceIn(0.04f, 0.30f)
    }
    val refractionPx = with(density) {
        if (!liquidOn) {
            1.5.dp.toPx()
        } else {
            val base = if (highContrast) 18f + blurFactor * 14f else 26f + blurFactor * 18f
            (base + refractionFactor * if (highContrast) 28f else 48f).dp.toPx()
        }
    }
    val bevelPx = with(density) {
        if (!liquidOn) 3.dp.toPx() else (10f + blurFactor * 5f + refractionFactor * 14f).dp.toPx()
    }
    val edgeSoftnessPx = with(density) { 1.6.dp.toPx() }
    val dispersionStrengthVal = if (!liquidOn) {
        0f
    } else if (highContrast) {
        0.02f + dispersionFactor * 0.30f
    } else {
        0.03f + dispersionFactor * 0.42f
    }
    val saturationVal = if (!liquidOn) 125f else if (highContrast) 130f else 144f

    val resolvedTint = tintOverride ?: if (highContrast) {
        palette.ambientSurfaceTint.copy(alpha = (0.20f + blurFactor * 0.18f).coerceIn(0.14f, 0.42f))
    } else {
        Color.White.copy(alpha = 0.08f)
    }

    val targetConfig = QweaGlassAppliedConfig(
        backdropIdentityHash = System.identityHashCode(activeBackdropView),
        backdropContentVersion = backdropContentVersion,
        material = resolvedMaterial,
        highContrast = highContrast,
        isResumed = isResumed,
        usingJiggleProxy = isJigglingOrScaled,
        blurAmount = blurAmountVal,
        refractionPx = refractionPx,
        bevelPx = bevelPx,
        edgeSoftnessPx = edgeSoftnessPx,
        dispersionStrength = dispersionStrengthVal,
        saturation = saturationVal,
        cornerPx = cornerPx,
        tintArgb = resolvedTint.toArgb(),
        tintAlpha = resolvedTint.alpha
    )

    Box(
        modifier = modifier
            .clip(shape)
            .onSizeChanged { newSize ->
                if (newSize != sizePx) {
                    sizePx = newSize
                }
            }
            .onGloballyPositioned { coords ->
                if (!coords.isAttached) return@onGloballyPositioned
                val newBounds = coords.boundsInRoot()
                val prev = lastBoundsInRoot
                if (prev == null ||
                    abs(newBounds.left - prev.left) > 0.5f ||
                    abs(newBounds.top - prev.top) > 0.5f ||
                    abs(newBounds.width - prev.width) > 0.5f ||
                    abs(newBounds.height - prev.height) > 0.5f
                ) {
                    lastBoundsInRoot = newBounds
                    glassViewRef?.let { gv ->
                        if (gv.isAttachedToWindow && gv.width > 0 && gv.height > 0) {
                            gv.invalidate()
                            schedulePostSettleGlassInvalidate(gv)
                        }
                    }
                }
            }
    ) {
        if (!glassReady) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .liquidGlass(shape = shape, highContrast = highContrast, borderWidth = borderWidth, highlightColor = null)
            )
        }
        AndroidView(
            factory = { ctx ->
                NonInteractiveLiquidGlassView(ctx).apply {
                    isClickable = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    enablePressEffect = false
                    enableDynamicBackground = false
                    useShaderPipeline = true
                    useHardwareBlurWhenPossible = true
                    adaptiveLensScale = true
                    refractionOutward = false
                    enableAdaptiveTint = highContrast
                    setWillNotDraw(false)
                    glassViewRef = this
                }
            },
            update = { view ->
                glassViewRef = view
                if (isJigglingOrScaled && activeBackdropView != null) {
                    jiggleProxyView.realBackdrop = activeBackdropView
                    jiggleProxyView.ownerGlassView = view
                    jiggleProxyView.wiggleAngleDeg = wiggleAngleDeg
                    jiggleProxyView.contentScale = contentScale
                    jiggleProxyView.syncBoundsWith(activeBackdropView)
                }
                val desiredBackdrop: View? = if (isJigglingOrScaled && activeBackdropView != null) {
                    jiggleProxyView
                } else {
                    activeBackdropView
                }
                if (desiredBackdrop != null && view.backdropSource !== desiredBackdrop) {
                    view.backdropSource = desiredBackdrop
                }

                val prevConfig = view.getTag(KEY_APPLIED_GLASS_CONFIG) as? QweaGlassAppliedConfig
                if (prevConfig != targetConfig) {
                    view.setTag(KEY_APPLIED_GLASS_CONFIG, targetConfig)
                    view.alpha = 1.0f
                    view.material = resolvedMaterial
                    view.enableAdaptiveTint = highContrast
                    view.enableSensorHighlight = isResumed
                    // Keep QWEA0's internal self-invalidation disabled; Choreographer drives VSync updates cleanly
                    view.enableDynamicBackground = false
                    view.blurAmount = blurAmountVal
                    view.refractionHeight = refractionPx
                    view.bevelWidth = bevelPx
                    view.edgeSoftness = edgeSoftnessPx
                    view.dispersionStrength = dispersionStrengthVal
                    view.saturation = saturationVal
                    view.cornerRadius = cornerPx
                    view.setGlassTint(resolvedTint.toArgb(), resolvedTint.alpha)
                    view.invalidate()
                    if (prevConfig == null ||
                        prevConfig.backdropContentVersion != targetConfig.backdropContentVersion ||
                        prevConfig.backdropIdentityHash != targetConfig.backdropIdentityHash
                    ) {
                        schedulePostSettleGlassInvalidate(view)
                    }
                }
            },
            onRelease = { view ->
                val pending = view.getTag(KEY_PENDING_SETTLE_RUNNABLE) as? Runnable
                if (pending != null) view.removeCallbacks(pending)
                view.setTag(KEY_PENDING_SETTLE_RUNNABLE, null)
                view.setTag(KEY_APPLIED_GLASS_CONFIG, null)
                jiggleProxyView.realBackdrop = null
                jiggleProxyView.ownerGlassView = null
                view.enableSensorHighlight = false
                view.enableDynamicBackground = false
                if (glassViewRef === view) {
                    glassViewRef = null
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (highlightColor != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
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

private const val LIQUID_GLASS_OPTICAL_RIM_AGSL = """
    uniform float2 resolution;
    uniform float cornerRadius;
    uniform float blurFactor;
    uniform float4 primaryTint;
    uniform float4 secondaryTint;

    float sdRoundedRect(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + float2(r);
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = resolution * 0.5;
        float2 p = fragCoord - halfSize;
        float r = min(cornerRadius, min(halfSize.x, halfSize.y));
        float d = sdRoundedRect(p, halfSize, r);

        float innerDist = max(-d, 0.0);
        float rimBand = max(7.0, min(halfSize.x, halfSize.y) * 0.22);
        float edgeFactor = exp(-innerDist / (rimBand * 0.34));

        float2 grad = normalize(p + float2(0.001, 0.001));
        float topLeftSpec = clamp(dot(grad, float2(-0.68, -0.73)), 0.0, 1.0);
        float botRightBounce = clamp(dot(grad, float2(0.68, 0.73)), 0.0, 1.0);

        float fresnel = pow(topLeftSpec, 1.55) * edgeFactor * (0.28 + blurFactor * 0.14);
        float counterRim = pow(botRightBounce, 1.9) * edgeFactor * (0.14 + blurFactor * 0.10);

        float topDome = clamp(1.0 - (fragCoord.y / max(resolution.y, 1.0)), 0.0, 1.0);
        float domeSheen = pow(topDome, 2.3) * (0.06 + blurFactor * 0.09);

        half3 rgb = half3(1.0) * half(fresnel + domeSheen)
            + half3(primaryTint.rgb) * half(edgeFactor * 0.14 + fresnel * 0.32)
            + half3(secondaryTint.rgb) * half(counterRim * 0.85);
        float a = clamp(fresnel + counterRim * 0.75 + domeSheen + edgeFactor * 0.08, 0.0, 0.44);
        return half4(rgb, half(a));
    }
"""

@Composable
fun rememberWallpaperDynamicPalette(
    wallpaperMode: WallpaperMode,
    activePreset: WallpaperPreset,
    customWallpaperPath: String?,
    surfaceBlurIntensity: Float = 0.65f,
    resumeTrigger: Int = 0
): WallpaperDynamicPalette {
    val context = LocalContext.current
    var targetPalette by remember { mutableStateOf(WallpaperDynamicPalette()) }

    DisposableEffect(wallpaperMode) {
        if (wallpaperMode == WallpaperMode.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull()
            fun updateFromSystemColors(colors: WallpaperColors?) {
                if (colors != null) {
                    val pArgb = colors.primaryColor.toArgb()
                    val sArgb = colors.secondaryColor?.toArgb() ?: pArgb
                    val tArgb = colors.tertiaryColor?.toArgb() ?: sArgb
                    targetPalette = buildDynamicPaletteFromArgb(pArgb, sArgb, tArgb)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val sysPrimary = runCatching {
                        ContextCompat.getColor(context, android.R.color.system_accent1_400)
                    }.getOrDefault(0xFF7C5CFF.toInt())
                    val sysSecondary = runCatching {
                        ContextCompat.getColor(context, android.R.color.system_accent2_400)
                    }.getOrDefault(0xFF5865F2.toInt())
                    targetPalette = buildDynamicPaletteFromArgb(sysPrimary, sysSecondary, sysPrimary)
                }
            }

            runCatching {
                updateFromSystemColors(wm?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM))
            }

            val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
                if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                    updateFromSystemColors(colors)
                }
            }
            runCatching {
                wm?.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
            }
            onDispose {
                runCatching { wm?.removeOnColorsChangedListener(listener) }
            }
        } else {
            onDispose { }
        }
    }

    LaunchedEffect(wallpaperMode, activePreset, customWallpaperPath) {
        when (wallpaperMode) {
            WallpaperMode.PRESET -> {
                targetPalette = when (activePreset) {
                    WallpaperPreset.AURORA -> WallpaperDynamicPalette(
                        primaryEdgeTint = Color(0xFF5EEAD4),
                        secondaryEdgeTint = Color(0xFF818CF8),
                        ambientSurfaceTint = Color(0xFF152238)
                    )
                    WallpaperPreset.TITANIUM -> WallpaperDynamicPalette(
                        primaryEdgeTint = Color(0xFFF59E0B),
                        secondaryEdgeTint = Color(0xFF818CF8),
                        ambientSurfaceTint = Color(0xFF261C2E)
                    )
                    WallpaperPreset.EMERALD -> WallpaperDynamicPalette(
                        primaryEdgeTint = Color(0xFF34D399),
                        secondaryEdgeTint = Color(0xFF38BDF8),
                        ambientSurfaceTint = Color(0xFF122B2A)
                    )
                }
            }
            WallpaperMode.CUSTOM_PHOTO -> {
                if (!customWallpaperPath.isNullOrBlank()) {
                    val extracted = withContext(Dispatchers.IO) {
                        extractPaletteFromFile(customWallpaperPath)
                    }
                    if (extracted != null) {
                        targetPalette = extracted
                    }
                }
            }
            WallpaperMode.SYSTEM -> Unit
        }
    }

    val animatedPrimary by animateColorAsState(
        targetValue = targetPalette.primaryEdgeTint,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "wallpaper_primary_edge_tint"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = targetPalette.secondaryEdgeTint,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "wallpaper_secondary_edge_tint"
    )
    val animatedSurface by animateColorAsState(
        targetValue = targetPalette.ambientSurfaceTint,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "wallpaper_ambient_surface_tint"
    )

    return WallpaperDynamicPalette(
        primaryEdgeTint = animatedPrimary,
        secondaryEdgeTint = animatedSecondary,
        ambientSurfaceTint = animatedSurface,
        surfaceBlurIntensity = surfaceBlurIntensity.coerceIn(0f, 1f)
    )
}

private fun buildDynamicPaletteFromArgb(primaryArgb: Int, secondaryArgb: Int, tertiaryArgb: Int): WallpaperDynamicPalette {
    val hsl1 = FloatArray(3)
    val hsl2 = FloatArray(3)
    ColorUtils.colorToHSL(primaryArgb, hsl1)
    ColorUtils.colorToHSL(secondaryArgb, hsl2)

    hsl1[1] = hsl1[1].coerceIn(0.48f, 0.88f)
    hsl1[2] = hsl1[2].coerceIn(0.58f, 0.76f)

    hsl2[0] = if (abs(hsl2[0] - hsl1[0]) < 12f) (hsl1[0] + 28f) % 360f else hsl2[0]
    hsl2[1] = hsl2[1].coerceIn(0.45f, 0.85f)
    hsl2[2] = hsl2[2].coerceIn(0.54f, 0.74f)

    val surfHsl = floatArrayOf(
        hsl1[0],
        (hsl1[1] * 0.68f).coerceIn(0.28f, 0.65f),
        0.16f
    )

    val tertiaryHsl = FloatArray(3)
    ColorUtils.colorToHSL(tertiaryArgb, tertiaryHsl)

    return WallpaperDynamicPalette(
        primaryEdgeTint = Color(ColorUtils.HSLToColor(hsl1)),
        secondaryEdgeTint = Color(ColorUtils.HSLToColor(hsl2)),
        ambientSurfaceTint = Color(ColorUtils.HSLToColor(surfHsl))
    )
}

private fun extractPaletteFromFile(path: String): WallpaperDynamicPalette? = runCatching {
    val file = File(path)
    if (!file.exists()) return null
    val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
    val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0
    val w = bmp.width
    val h = bmp.height
    for (y in 0 until h step 2) {
        for (x in 0 until w step 2) {
            val px = bmp.getPixel(x, y)
            rSum += (px shr 16) and 0xFF
            gSum += (px shr 8) and 0xFF
            bSum += px and 0xFF
            count++
        }
    }
    if (count == 0) return null
    val avgArgb = android.graphics.Color.rgb(
        (rSum / count).toInt(),
        (gSum / count).toInt(),
        (bSum / count).toInt()
    )
    buildDynamicPaletteFromArgb(avgArgb, avgArgb, avgArgb)
}.getOrNull()

/**
 * Pure-Compose frosted glass Modifier used inside Dialog-window ModalBottomSheets
 * and as the deterministic Robolectric test fallback.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(28.dp),
    highContrast: Boolean = false,
    borderWidth: Dp = 0.95.dp,
    highlightColor: Color? = null,
    crystalTransparent: Boolean = false
): Modifier {
    val palette = LocalWallpaperDynamicPalette.current
    val backdropState = LocalLiquidGlassBackdrop.current
    val blurFactor = palette.surfaceBlurIntensity.coerceIn(0f, 1f)
    val posInRootState = remember { mutableStateOf(Offset.Unspecified) }
    val agslRimShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_GLASS_OPTICAL_RIM_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    val baseFill = when {
        crystalTransparent -> Color.White.copy(alpha = 0.05f + blurFactor * 0.06f)
        highContrast -> {
            val alpha = (0.38f + blurFactor * 0.54f).coerceIn(0.28f, 0.94f)
            lerp(
                GlassModalBase.copy(alpha = alpha),
                palette.ambientSurfaceTint.copy(alpha = alpha),
                0.42f + blurFactor * 0.14f
            )
        }
        else -> {
            val alpha = (0.10f + blurFactor * 0.44f).coerceIn(0.08f, 0.58f)
            lerp(
                GlassClearBase.copy(alpha = alpha),
                palette.ambientSurfaceTint.copy(alpha = alpha),
                0.36f + blurFactor * 0.18f
            )
        }
    }
    val darkVeil = when {
        crystalTransparent -> Color.Transparent
        highContrast -> {
            val alpha = (0.32f + blurFactor * 0.54f).coerceIn(0.24f, 0.88f)
            lerp(
                GlassModalTint.copy(alpha = alpha),
                palette.ambientSurfaceTint.copy(alpha = alpha),
                0.45f
            )
        }
        else -> {
            val alpha = (0.08f + blurFactor * 0.40f).coerceIn(0.06f, 0.52f)
            lerp(
                GlassClearTint.copy(alpha = alpha),
                palette.ambientSurfaceTint.copy(alpha = alpha),
                0.36f
            )
        }
    }

    val borderBrush = if (highlightColor != null) {
        Brush.linearGradient(
            colors = listOf(
                highlightColor.copy(alpha = 0.90f),
                Color.White.copy(alpha = 0.48f),
                palette.primaryEdgeTint.copy(alpha = 0.65f),
                highlightColor.copy(alpha = 0.82f)
            )
        )
    } else {
        val rimBoost = 0.14f * blurFactor
        Brush.linearGradient(
            colors = listOf(
                lerp(Color.White, palette.primaryEdgeTint, 0.38f).copy(alpha = (0.50f + rimBoost).coerceAtMost(0.78f)),
                palette.primaryEdgeTint.copy(alpha = (if (highContrast) 0.46f else 0.34f) + rimBoost),
                palette.secondaryEdgeTint.copy(alpha = (if (highContrast) 0.40f else 0.28f) + rimBoost),
                lerp(Color.White, palette.secondaryEdgeTint, 0.45f).copy(alpha = (0.32f + rimBoost).coerceAtMost(0.62f))
            )
        )
    }

    return this
        .onGloballyPositioned { coords ->
            posInRootState.value = coords.positionInRoot()
        }
        .clip(shape)
        .drawBehind {
            val cardPos = posInRootState.value
            if (backdropState != null &&
                backdropState.isBackdropBlurAvailable &&
                backdropState.hasRecordedFrame &&
                cardPos.isSpecified
            ) {
                val origin = backdropState.originInRoot
                translate(
                    left = -(cardPos.x - origin.x),
                    top = -(cardPos.y - origin.y)
                ) {
                    drawLayer(backdropState.blurredLayer)
                }
            }

            drawRect(color = darkVeil)
            drawRect(color = baseFill)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                agslRimShader != null &&
                size.width > 2f &&
                size.height > 2f
            ) {
                val cornerPx = if (shape is CornerBasedShape) {
                    shape.topStart.toPx(size, this)
                } else {
                    24.dp.toPx()
                }
                val shaderRendered = runCatching {
                    agslRimShader.setFloatUniform("resolution", size.width, size.height)
                    agslRimShader.setFloatUniform("cornerRadius", cornerPx)
                    agslRimShader.setFloatUniform("blurFactor", blurFactor)
                    agslRimShader.setFloatUniform(
                        "primaryTint",
                        palette.primaryEdgeTint.red,
                        palette.primaryEdgeTint.green,
                        palette.primaryEdgeTint.blue,
                        1f
                    )
                    agslRimShader.setFloatUniform(
                        "secondaryTint",
                        palette.secondaryEdgeTint.red,
                        palette.secondaryEdgeTint.green,
                        palette.secondaryEdgeTint.blue,
                        1f
                    )
                    drawRect(brush = ShaderBrush(agslRimShader))
                }.isSuccess
                if (shaderRendered) return@drawBehind
            }

            val sheenAlpha = (0.08f + blurFactor * 0.24f).coerceIn(0.05f, 0.34f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        lerp(Color.White, palette.primaryEdgeTint, 0.40f).copy(alpha = sheenAlpha),
                        Color.White.copy(alpha = sheenAlpha * 0.55f),
                        palette.ambientSurfaceTint.copy(alpha = 0.04f + blurFactor * 0.12f),
                        palette.secondaryEdgeTint.copy(alpha = 0.06f + blurFactor * 0.14f)
                    )
                )
            )
        }
        .border(width = borderWidth, brush = borderBrush, shape = shape)
}
