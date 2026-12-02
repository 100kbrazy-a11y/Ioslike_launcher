package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * The launcher's accent roles. They are written by [IslandOSTheme] from the Material You scheme (the system palette, or the
 * colour picked in Wallpaper & Style) and read like ordinary colours everywhere, so a change in the system palette recolours
 * every accent in the app without each screen having to know about it.
 */
object ThemeAccents {
    var primary by mutableStateOf(Color(0xFF38BDF8))
    var onPrimary by mutableStateOf(Color(0xFF00344A))
    var primaryContainer by mutableStateOf(Color(0xFF004B6B))
    var onPrimaryContainer by mutableStateOf(Color(0xFFC6E7FF))
    var secondary by mutableStateOf(Color(0xFFB5C9D7))
    var tertiary by mutableStateOf(Color(0xFFBF5AF2))
    var sheet by mutableStateOf(Color(0xE6141826))
}

// Core iOS 26 Liquid Glass Palette
val IslandObsidian = Color(0xFF0A0D18)
val IslandSurfaceElevated: Color get() = ThemeAccents.sheet

val IslandCyan: Color get() = ThemeAccents.primary
// used as a filled background behind white content, so it follows the deeper container tone
val IslandBlue: Color get() = ThemeAccents.primaryContainer
val IslandGreen = Color(0xFF30D158)
val IslandAmber = Color(0xFFFF9F0A)
val IslandViolet: Color get() = ThemeAccents.tertiary
val IslandCoral = Color(0xFFFF453A)

// Clear Frosted Liquid Glass Surfaces
val GlassClearBase = Color(0x24FFFFFF)
val GlassClearTint = Color(0x2E0A0E1B)
val GlassModalBase = Color(0x2EFFFFFF)
val GlassModalTint = Color(0x520C101E)
val GlassBorderLight = Color(0x66FFFFFF)
val GlassBorderSubtle = Color(0x24FFFFFF)

val ScrimBackdrop = Color(0x5904060D)

// Material 3 Scheme tokens
val MdDarkPrimary = Color(0xFF0A84FF)
val MdDarkOnPrimary = Color.White
val MdDarkSecondary = Color(0xFF38BDF8)
val MdDarkOnSecondary = Color(0xFF001F2A)
val MdDarkTertiary = Color(0xFFBF5AF2)
val MdDarkBackground = Color(0xFF070912)
val MdDarkSurface = Color(0xFF121521)
val MdDarkOnSurface = Color(0xFFF1F5F9)
val MdDarkSurfaceVariant = Color(0xFF1E2233)
val MdDarkOnSurfaceVariant = Color(0xFFCBD5E1)
