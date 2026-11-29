package com.example.ui.components

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Manual fix for system-wallpaper blur: the OS draws the real wallpaper, the blur samples a copy of it. If the two ever sit a
 * little apart, the user lines the copy up by hand (Settings > Align blur to wallpaper); the result is stored here.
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
