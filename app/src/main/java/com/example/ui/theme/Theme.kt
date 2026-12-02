package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.SchemeExpressive
import com.google.android.material.color.utilities.TonalPalette

/**
 * Material 3 Expressive shapes: generously rounded, with the extra-large radii the expressive components use.
 */
val IslandShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(44.dp)
)

/** A full Material 3 (Expressive variant) dark scheme grown from one key colour, using the same tone steps Android uses. */
private fun seededDarkScheme(seed: Int): ColorScheme {
    val s = SchemeExpressive(Hct.fromInt(seed), true, 0.0)
    fun c(p: TonalPalette, tone: Int) = Color(p.tone(tone))
    val pr = s.primaryPalette
    val sc = s.secondaryPalette
    val tr = s.tertiaryPalette
    val n = s.neutralPalette
    val nv = s.neutralVariantPalette
    val er = s.errorPalette
    return darkColorScheme(
        primary = c(pr, 80), onPrimary = c(pr, 20), primaryContainer = c(pr, 30), onPrimaryContainer = c(pr, 90),
        secondary = c(sc, 80), onSecondary = c(sc, 20), secondaryContainer = c(sc, 30), onSecondaryContainer = c(sc, 90),
        tertiary = c(tr, 80), onTertiary = c(tr, 20), tertiaryContainer = c(tr, 30), onTertiaryContainer = c(tr, 90),
        error = c(er, 80), onError = c(er, 20), errorContainer = c(er, 30), onErrorContainer = c(er, 90),
        background = c(n, 6), onBackground = c(n, 90),
        surface = c(n, 6), onSurface = c(n, 90),
        surfaceVariant = c(nv, 30), onSurfaceVariant = c(nv, 80),
        outline = c(nv, 60), outlineVariant = c(nv, 30),
        inverseSurface = c(n, 90), inverseOnSurface = c(n, 20), inversePrimary = c(pr, 40),
        surfaceTint = c(pr, 80),
        surfaceDim = c(n, 6), surfaceBright = c(n, 24),
        surfaceContainerLowest = c(n, 4), surfaceContainerLow = c(n, 10), surfaceContainer = c(n, 12),
        surfaceContainerHigh = c(n, 17), surfaceContainerHighest = c(n, 22)
    )
}

/**
 * The launcher's UI sits on top of the wallpaper with light text, so it always uses the dark side of Material You: either the
 * palette Android generated for the system (Android 12+, follows the wallpaper and the system accent) or the picked colour.
 */
@Composable
fun IslandOSTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val followSystem = StyleStore.followSystem && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val seed = StyleStore.seed
    val colorScheme = remember(followSystem, seed, configuration) {
        if (followSystem) dynamicDarkColorScheme(context) else seededDarkScheme(seed)
    }
    // written before the content below is composed, so every accent read this frame already has the new colours
    remember(colorScheme) {
        ThemeAccents.primary = colorScheme.primary
        ThemeAccents.onPrimary = colorScheme.onPrimary
        ThemeAccents.primaryContainer = colorScheme.primaryContainer
        ThemeAccents.onPrimaryContainer = colorScheme.onPrimaryContainer
        ThemeAccents.secondary = colorScheme.secondary
        ThemeAccents.tertiary = colorScheme.tertiary
        ThemeAccents.sheet = colorScheme.surfaceContainerHigh
        true
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = IslandTypography,
        shapes = IslandShapes,
        content = content
    )
}
