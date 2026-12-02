package com.example.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The look choices that belong to the whole phone rather than to one screen: whether the launcher follows Android's own
 * (wallpaper-derived) palette, or a colour the person picked. Read by [IslandOSTheme] before any screen is drawn.
 */
object StyleStore {
    private var prefs: SharedPreferences? = null

    /** true: use the colours Android generates for the system (wallpaper or the system accent). false: [seed]. */
    var followSystem by mutableStateOf(true)
        private set
    var seed by mutableIntStateOf(DEFAULT_SEED)
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("style", Context.MODE_PRIVATE)
        prefs = p
        followSystem = p.getBoolean("follow_system", true)
        seed = p.getInt("seed", DEFAULT_SEED)
    }

    fun updateFollowSystem(value: Boolean) {
        followSystem = value
        prefs?.edit()?.putBoolean("follow_system", value)?.apply()
    }

    fun updateSeed(argb: Int) {
        seed = argb
        prefs?.edit()?.putInt("seed", argb)?.apply()
    }

    const val DEFAULT_SEED = 0xFF6750A4.toInt()

    /** Starting points for the colour picker, in Material You's own key colours. */
    val presets = listOf(
        0xFF6750A4.toInt(), 0xFF1B6EF3.toInt(), 0xFF00897B.toInt(), 0xFF2E7D32.toInt(),
        0xFF9E9D24.toInt(), 0xFFF9A825.toInt(), 0xFFEF6C00.toInt(), 0xFFD32F2F.toInt(),
        0xFFC2185B.toInt(), 0xFF8E24AA.toInt(), 0xFF546E7A.toInt()
    )
}
