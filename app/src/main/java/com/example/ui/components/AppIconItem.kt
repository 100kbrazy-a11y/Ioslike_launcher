package com.example.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SquircleIconProcessor
import com.example.model.HomeItem
import com.example.model.IconAppearanceStyle
import com.example.model.IconPackMode
import com.example.model.InstalledApp
import com.example.ui.theme.IslandCyan
import java.text.NumberFormat
import java.util.Locale

@Immutable
data class IconVisualConfig(
    val style: IconAppearanceStyle = IconAppearanceStyle.DEFAULT,
    val iconPackMode: IconPackMode = IconPackMode.IOS_SQUIRCLE,
    val customIconPackPackage: String? = null,
    val tintHue: Float = 225f,
    val nonMainTransparencyFilter: Float = 0.45f,
    val surfaceBlurIntensity: Float = 0.65f,
    val isLargeIcons: Boolean = false,
    val showBadges: Boolean = true,
    val iconCornerScale: Float = 1.0f
)

val LocalIconVisualConfig = compositionLocalOf { IconVisualConfig() }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppShortcutTile(
    app: InstalledApp,
    index: Int,
    isJiggleMode: Boolean,
    showLabel: Boolean = true,
    iconSize: Dp = 60.dp,
    isDropTarget: Boolean = false,
    isPressedOverride: Boolean = false,
    enableBuiltinLongClick: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRemoveClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visualConfig = LocalIconVisualConfig.current
    val effectiveShowLabel = showLabel && !visualConfig.isLargeIcons
    val effectiveIconSize = if (showLabel && visualConfig.isLargeIcons) iconSize + 6.dp else iconSize

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = when {
            isDropTarget -> 1.12f
            isPressed || isPressedOverride -> 0.91f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.65f),
        label = "icon_press_scale"
    )

    val jiggleAngleState: androidx.compose.runtime.State<Float>? = if (isJiggleMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "jiggle")
        val phase = ((index % 4) * 1.4f) - 2.1f
        val angle = infiniteTransition.animateFloat(
            initialValue = -1.65f + phase * 0.1f,
            targetValue = 1.65f - phase * 0.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 150, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "jiggle_rot"
        )
        angle
    } else null

    val clickModifier = if (enableBuiltinLongClick) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
            onLongClick = onLongClick
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .testTag("app_icon_${app.packageName}")
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                rotationZ = jiggleAngleState?.value ?: 0f
            }
            .then(clickModifier)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isDropTarget) {
                // Apple-style frosted folder creation cushion blooming behind the target icon
                val cushionSize = effectiveIconSize + 14.dp
                val cornerScale = visualConfig.iconCornerScale.coerceIn(0.45f, 1.55f)
                val cushionCorner = (cushionSize.value * 0.27f * cornerScale)
                    .coerceIn(8f, cushionSize.value * 0.5f).dp
                Box(
                    modifier = Modifier.size(cushionSize)
                ) {
                    QweaLiquidGlassBackground(
                        shape = RoundedCornerShape(cushionCorner),
                        highContrast = false,
                        borderWidth = 1.6.dp,
                        highlightColor = IslandCyan
                    )
                }
            }
            SquircleAppIcon(
                fittedIcon = app.fittedIcon,
                foregroundGlyph = app.foregroundGlyph,
                drawable = app.icon,
                packageName = app.packageName,
                label = app.label,
                size = effectiveIconSize,
                cornerRadius = (effectiveIconSize.value * 0.255f).dp,
                isHighlighted = isDropTarget,
                wiggleAngleDeg = 0f,
                contentScale = pressScale
            )

            // iOS Notification Badge (top-right)
            if (visualConfig.showBadges && app.badgeCount > 0) {
                val formattedBadge = remember(app.badgeCount) {
                    NumberFormat.getIntegerInstance(Locale.US).format(app.badgeCount)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-5).dp)
                        .height(22.dp)
                        .widthIn(min = 22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF3B30))
                        .padding(horizontal = if (formattedBadge.length > 2) 6.dp else 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formattedBadge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            // iOS Jiggle Mode Minus Badge (top-left frosted grey circle)
            if (isJiggleMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-6).dp, y = (-6).dp)
                        .size(23.dp)
                        .clip(CircleShape)
                        .background(Color(0xD9767684))
                        .border(0.6.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .then(
                            if (onRemoveClick != null) {
                                Modifier.clickable(onClick = onRemoveClick)
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(2.2.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF14141C))
                    )
                }
            }
        }
        if (effectiveShowLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.6f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f
                    )
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(effectiveIconSize + 16.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderTile(
    folder: HomeItem.AppFolder,
    index: Int = 0,
    isJiggleMode: Boolean,
    isDropTarget: Boolean = false,
    isPressedOverride: Boolean = false,
    iconSize: Dp = 60.dp,
    enableBuiltinLongClick: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRemoveClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visualConfig = LocalIconVisualConfig.current
    val effectiveIconSize = if (visualConfig.isLargeIcons) iconSize + 6.dp else iconSize

    val scale by animateFloatAsState(
        targetValue = when {
            isDropTarget -> 1.12f
            isPressedOverride -> 0.91f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.65f),
        label = "folder_drop_scale"
    )
    val jiggleAngleState: androidx.compose.runtime.State<Float>? = if (isJiggleMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "folder_jiggle")
        val phase = ((index % 3) * 1.2f) - 1.2f
        val angle = infiniteTransition.animateFloat(
            initialValue = -1.4f + phase * 0.1f,
            targetValue = 1.4f - phase * 0.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 165, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "folder_jiggle_rot"
        )
        angle
    } else null

    val cornerScale = visualConfig.iconCornerScale.coerceIn(0.45f, 1.55f)
    val corner = (effectiveIconSize.value * 0.26f * cornerScale)
        .coerceIn(6f, effectiveIconSize.value * 0.5f).dp
    val miniSize = (effectiveIconSize.value * 0.34f).dp

    val clickMod = if (enableBuiltinLongClick) {
        Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .testTag("folder_${folder.id}")
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = jiggleAngleState?.value ?: 0f
            }
            .then(clickMod)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopStart) {
            Box(
                modifier = Modifier
                    .size(effectiveIconSize)
                    .then(
                        // the pane glass lives BELOW the Home UI, so a shadow drawn here would sit on top of it as a clear square
                        if (LocalUseGlassPanes.current && GlassEngine.panes && LocalGlassPaneHost.current != null) Modifier
                        else Modifier.shadow(6.dp, RoundedCornerShape(corner), ambientColor = Color.Black.copy(alpha = 0.25f))
                    )
            ) {
                QweaLiquidGlassBackground(
                    shape = RoundedCornerShape(corner),
                    highContrast = false,
                    borderWidth = if (isDropTarget) 1.8.dp else 0.9.dp,
                    highlightColor = if (isDropTarget) IslandCyan else null,
                    wiggleAngleDeg = 0f,
                    contentScale = scale
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                ) {
                    val previewApps = folder.apps.take(4)
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (row in 0..1) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (col in 0..1) {
                                val idx = row * 2 + col
                                val app = previewApps.getOrNull(idx)
                                if (app != null) {
                                    SquircleAppIcon(
                                        fittedIcon = app.fittedIcon,
                                        foregroundGlyph = app.foregroundGlyph,
                                        drawable = app.icon,
                                        packageName = app.packageName,
                                        label = app.label,
                                        size = miniSize,
                                        cornerRadius = 6.dp
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(miniSize))
                                }
                            }
                        }
                    }
                }
                }
            }
            if (isJiggleMode && onRemoveClick != null) {
                Box(
                    modifier = Modifier
                        .offset(x = (-6).dp, y = (-6).dp)
                        .size(23.dp)
                        .clip(CircleShape)
                        .background(Color(0xD9767684))
                        .border(0.6.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .clickable(onClick = onRemoveClick),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(2.2.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF14141C))
                    )
                }
            }
        }
        if (!visualConfig.isLargeIcons) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = folder.title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.6f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f
                    )
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(effectiveIconSize + 14.dp)
            )
        }
    }
}

@Composable
fun SquircleAppIcon(
    fittedIcon: ImageBitmap? = null,
    foregroundGlyph: ImageBitmap? = null,
    drawable: Drawable? = null,
    packageName: String = "",
    label: String,
    size: Dp = 60.dp,
    cornerRadius: Dp = 16.dp,
    isHighlighted: Boolean = false,
    overrideStyle: IconAppearanceStyle? = null,
    wiggleAngleDeg: Float = 0f,
    contentScale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val visualConfig = LocalIconVisualConfig.current
    val style = overrideStyle ?: visualConfig.style
    val nonMainFilter = visualConfig.nonMainTransparencyFilter.coerceIn(0f, 1f)
    val tintColor = remember(visualConfig.tintHue) {
        Color.hsv(visualConfig.tintHue.coerceIn(0f, 360f), 0.76f, 0.98f)
    }

    val precomputedPair = remember(
        fittedIcon,
        foregroundGlyph,
        drawable,
        packageName,
        visualConfig.iconPackMode,
        visualConfig.customIconPackPackage
    ) {
        if (fittedIcon != null && foregroundGlyph != null) {
            fittedIcon to foregroundGlyph
        } else {
            val cached = SquircleIconProcessor.getCachedPair(
                packageName = packageName,
                iconPackMode = visualConfig.iconPackMode,
                customIconPackPackage = visualConfig.customIconPackPackage
            )
            if (cached != null || fittedIcon != null) {
                (fittedIcon ?: cached?.fittedIcon) to (foregroundGlyph ?: cached?.foregroundGlyph ?: fittedIcon ?: cached?.fittedIcon)
            } else {
                null
            }
        }
    }

    val asyncPair by produceState<Pair<ImageBitmap?, ImageBitmap?>?>(
        initialValue = precomputedPair,
        key1 = precomputedPair,
        key2 = drawable,
        key3 = Triple(packageName, visualConfig.iconPackMode, visualConfig.customIconPackPackage)
    ) {
        if (precomputedPair != null) {
            value = precomputedPair
        } else {
            val computed = withContext(Dispatchers.Default) {
                SquircleIconProcessor.processIconPair(
                    drawable = drawable,
                    packageName = packageName,
                    label = label,
                    iconPackMode = visualConfig.iconPackMode,
                    customIconPackPackage = visualConfig.customIconPackPackage
                )
            }
            if (computed != null) {
                value = computed.fittedIcon to computed.foregroundGlyph
            }
        }
    }

    val resolvedPair = asyncPair ?: precomputedPair ?: (null to null)
    val fullBitmap = resolvedPair.first
    val fgBitmap = resolvedPair.second

    // Smooth iOS 18/26 Foreground ColorFilters for Dark, Clear (Glass), and Tinted modes
    val foregroundColorFilter = remember(style, tintColor) {
        when (style) {
            IconAppearanceStyle.DEFAULT -> null
            IconAppearanceStyle.DARK -> {
                // Keep foreground colors vibrant and luminous against the obsidian dark background
                val sat = ColorMatrix().apply { setToSaturation(1.24f) }
                val lift = ColorMatrix(
                    floatArrayOf(
                        1.10f, 0f, 0f, 0f, 12f,
                        0f, 1.10f, 0f, 0f, 12f,
                        0f, 0f, 1.12f, 0f, 14f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                sat.timesAssign(lift)
                ColorFilter.colorMatrix(sat)
            }
            IconAppearanceStyle.CLEAR -> {
                // Smooth iOS 18/26 Glass mode: maps glyph luminance smoothly into crisp shaded white
                // (210..255) while preserving natural anti-aliased alpha and internal layered shading
                val smoothShadedWhite = ColorMatrix(
                    floatArrayOf(
                        0.26f, 0.52f, 0.10f, 0f, 44f,
                        0.26f, 0.52f, 0.10f, 0f, 46f,
                        0.26f, 0.52f, 0.10f, 0f, 50f,
                        0f, 0f, 0f, 1.0f, 0f
                    )
                )
                ColorFilter.colorMatrix(smoothShadedWhite)
            }
            IconAppearanceStyle.TINTED -> {
                // Smooth iOS 18/26 Tinted mode: maps glyph luminance into rich shaded tintColor
                // with soft specular highlight on brighter glyph layers
                val r = tintColor.red
                val g = tintColor.green
                val b = tintColor.blue
                val scaleR = 0.88f * r + 0.14f
                val scaleG = 0.88f * g + 0.14f
                val scaleB = 0.88f * b + 0.14f
                val offsetR = 24f * r
                val offsetG = 24f * g
                val offsetB = 24f * b
                val tintedMatrix = ColorMatrix(
                    floatArrayOf(
                        0.30f * scaleR, 0.59f * scaleR, 0.11f * scaleR, 0f, offsetR,
                        0.30f * scaleG, 0.59f * scaleG, 0.11f * scaleG, 0f, offsetG,
                        0.30f * scaleB, 0.59f * scaleB, 0.11f * scaleB, 0f, offsetB,
                        0f, 0f, 0f, 1.0f, 0f
                    )
                )
                ColorFilter.colorMatrix(tintedMatrix)
            }
        }
    }

    val wallpaperPalette = LocalWallpaperDynamicPalette.current
    val surfaceBlur = visualConfig.surfaceBlurIntensity.coerceIn(0f, 1f)

    // Non-main background brush: transparency & frosted diffusion are controlled by nonMainFilter + surfaceBlur + wallpaper refraction
    val nonMainBgBrush = remember(style, nonMainFilter, surfaceBlur, tintColor, wallpaperPalette) {
        when (style) {
            IconAppearanceStyle.DEFAULT -> Brush.verticalGradient(
                listOf(Color(0xFF1A2034), Color(0xFF111524))
            )
            IconAppearanceStyle.DARK -> {
                val bgAlpha = (0.64f + nonMainFilter * 0.20f + surfaceBlur * 0.16f).coerceIn(0.56f, 1f)
                Brush.verticalGradient(
                    listOf(
                        lerp(Color(0xFF202436), wallpaperPalette.ambientSurfaceTint, 0.26f + surfaceBlur * 0.12f).copy(alpha = bgAlpha),
                        lerp(Color(0xFF0C0E17), wallpaperPalette.ambientSurfaceTint, 0.20f + surfaceBlur * 0.10f).copy(alpha = bgAlpha)
                    )
                )
            }
            IconAppearanceStyle.CLEAR -> {
                // iOS 18/26 Translucent Liquid Glass backdrop with enough smoked frost depth
                // so smooth white glyphs remain crisp and legible over any wallpaper
                val combinedFrost = (nonMainFilter * 0.48f + surfaceBlur * 0.52f).coerceIn(0f, 1f)
                val topAlpha = (0.34f + combinedFrost * 0.48f).coerceIn(0.28f, 0.86f)
                val botAlpha = (0.42f + combinedFrost * 0.46f).coerceIn(0.34f, 0.90f)
                Brush.linearGradient(
                    colors = listOf(
                        lerp(Color(0xFF3E4A68), wallpaperPalette.primaryEdgeTint, 0.32f + surfaceBlur * 0.16f).copy(alpha = topAlpha),
                        lerp(Color(0xFF28314A), wallpaperPalette.ambientSurfaceTint, 0.36f + surfaceBlur * 0.18f).copy(alpha = (topAlpha + botAlpha) * 0.5f),
                        lerp(Color(0xFF192034), wallpaperPalette.secondaryEdgeTint, 0.30f + surfaceBlur * 0.16f).copy(alpha = botAlpha)
                    )
                )
            }
            IconAppearanceStyle.TINTED -> {
                val bgAlpha = (0.68f + nonMainFilter * 0.18f + surfaceBlur * 0.14f).coerceIn(0.60f, 1f)
                Brush.verticalGradient(
                    listOf(
                        lerp(Color(0xFF181B28), tintColor, 0.14f).copy(alpha = bgAlpha),
                        lerp(Color(0xFF0A0C14), tintColor, 0.08f).copy(alpha = bgAlpha)
                    )
                )
            }
        }
    }

    val borderBrush = remember(isHighlighted, style, tintColor, wallpaperPalette, nonMainFilter, surfaceBlur) {
        when {
            isHighlighted -> Brush.linearGradient(listOf(IslandCyan, IslandCyan))
            style == IconAppearanceStyle.CLEAR -> {
                val topEdgeAlpha = (0.68f + nonMainFilter * 0.14f + surfaceBlur * 0.16f).coerceIn(0.55f, 0.96f)
                val botEdgeAlpha = (0.32f + surfaceBlur * 0.22f).coerceIn(0.28f, 0.68f)
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topEdgeAlpha),
                        lerp(Color.White, wallpaperPalette.primaryEdgeTint, 0.38f).copy(alpha = (topEdgeAlpha + botEdgeAlpha) * 0.5f),
                        lerp(Color.White, wallpaperPalette.secondaryEdgeTint, 0.45f).copy(alpha = botEdgeAlpha)
                    )
                )
            }
            style == IconAppearanceStyle.TINTED -> {
                Brush.linearGradient(
                    colors = listOf(
                        lerp(tintColor, Color.White, 0.38f).copy(alpha = 0.78f),
                        tintColor.copy(alpha = 0.52f + surfaceBlur * 0.18f),
                        tintColor.copy(alpha = 0.34f + surfaceBlur * 0.14f)
                    )
                )
            }
            style == IconAppearanceStyle.DARK -> {
                Brush.linearGradient(
                    colors = listOf(
                        lerp(Color.White, wallpaperPalette.primaryEdgeTint, 0.35f).copy(alpha = 0.34f + surfaceBlur * 0.12f),
                        lerp(Color.White, wallpaperPalette.secondaryEdgeTint, 0.45f).copy(alpha = 0.18f + surfaceBlur * 0.10f)
                    )
                )
            }
            else -> Brush.linearGradient(
                colors = listOf(
                    lerp(Color.White, wallpaperPalette.primaryEdgeTint, 0.30f).copy(alpha = 0.32f),
                    lerp(Color.White, wallpaperPalette.secondaryEdgeTint, 0.35f).copy(alpha = 0.20f)
                )
            )
        }
    }

    val cornerScale = visualConfig.iconCornerScale.coerceIn(0.45f, 1.55f)
    val scaledCornerRadius = (cornerRadius.value * cornerScale).coerceIn(2f, size.value * 0.5f).dp
    val shape = RoundedCornerShape(scaledCornerRadius)
    val useQweaGlassAppBox = size >= 36.dp &&
        (style == IconAppearanceStyle.CLEAR || style == IconAppearanceStyle.TINTED)

    Box(
        modifier = modifier
            .size(size)
            .shadow(if (style == IconAppearanceStyle.CLEAR) (2f + surfaceBlur * 3f).dp else 5.dp, shape)
            .clip(shape)
            .then(if (useQweaGlassAppBox) Modifier else Modifier.background(nonMainBgBrush))
            .border(
                width = if (isHighlighted) 2.dp else if (style == IconAppearanceStyle.CLEAR || style == IconAppearanceStyle.TINTED) 1.15.dp else 0.85.dp,
                brush = borderBrush,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (useQweaGlassAppBox) {
            QweaLiquidGlassBackground(
                shape = shape,
                highContrast = false,
                borderWidth = if (isHighlighted) 2.dp else 1.15.dp,
                highlightColor = if (isHighlighted) IslandCyan else null,
                wiggleAngleDeg = wiggleAngleDeg,
                contentScale = contentScale,
                tintOverride = when {
                    style == IconAppearanceStyle.TINTED -> {
                        tintColor.copy(alpha = (0.26f + nonMainFilter * 0.24f + surfaceBlur * 0.12f).coerceIn(0.20f, 0.68f))
                    }
                    nonMainFilter > 0.04f -> {
                        wallpaperPalette.ambientSurfaceTint.copy(
                            alpha = (nonMainFilter * 0.45f).coerceIn(0.05f, 0.48f)
                        )
                    }
                    else -> null
                }
            )
        }
        when (style) {
            IconAppearanceStyle.DEFAULT -> {
                if (fullBitmap != null) {
                    Image(
                        bitmap = fullBitmap,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.52f)
                    )
                }
            }
            IconAppearanceStyle.DARK,
            IconAppearanceStyle.CLEAR,
            IconAppearanceStyle.TINTED -> {
                // Subtle ambient glow in Tinted or Glass mode on the non-main background
                if (style == IconAppearanceStyle.TINTED) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        tintColor.copy(alpha = 0.18f + nonMainFilter * 0.10f + surfaceBlur * 0.14f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                } else if (style == IconAppearanceStyle.CLEAR) {
                    // Subtle top-left specular frost sheen so QWEA0 lens refraction and dispersion stay crisp
                    val frostSheen = if (useQweaGlassAppBox) {
                        (0.08f + nonMainFilter * 0.08f + surfaceBlur * 0.14f).coerceIn(0.06f, 0.30f)
                    } else {
                        (0.14f + nonMainFilter * 0.14f + surfaceBlur * 0.26f).coerceIn(0.10f, 0.54f)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = frostSheen),
                                        lerp(Color.White, wallpaperPalette.primaryEdgeTint, 0.35f).copy(alpha = frostSheen * 0.45f),
                                        Color.White.copy(alpha = frostSheen * 0.28f)
                                    )
                                )
                            )
                    )
                }

                // Main Foreground Glyph with glowing Sobel edge contours & internal detail lines
                val targetGlyph = fgBitmap ?: fullBitmap
                if (targetGlyph != null) {
                    Image(
                        bitmap = targetGlyph,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        colorFilter = foregroundColorFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = label,
                        tint = if (style == IconAppearanceStyle.TINTED) tintColor else Color.White,
                        modifier = Modifier.size(size * 0.52f)
                    )
                }
            }
        }
    }
}
