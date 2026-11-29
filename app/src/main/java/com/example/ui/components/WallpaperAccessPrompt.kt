package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Opens the screen where the user can give the launcher access to read their real wallpaper (needed so glass can bend it). */
fun openWallpaperAccessSettings(context: Context) {
    val pkg = Uri.parse("package:${context.packageName}")
    val intents = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            add(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pkg))
            add(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
        add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg))
    }
    for (i in intents) {
        if (runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
    }
}

/**
 * One-time explanation shown when the system wallpaper is in use but cannot be read: without access the glass cannot bend
 * the wallpaper (Android would otherwise give the launcher the phone's default picture, which does not match).
 */
@Composable
fun WallpaperAccessPrompt(isSystemWallpaper: Boolean, resumeTrigger: Int) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("glass_prefs", Context.MODE_PRIVATE) }
    var dismissed by remember { mutableStateOf(prefs.getBoolean("wallpaper_prompt_dismissed", false)) }
    val canRead = remember(resumeTrigger) { canReadSystemWallpaper(context) }
    val live = remember(resumeTrigger) { isLiveWallpaperActive(context) }
    if (!isSystemWallpaper || canRead || live || dismissed) return

    AlertDialog(
        onDismissRequest = {
            dismissed = true
            prefs.edit().putBoolean("wallpaper_prompt_dismissed", true).apply()
        },
        containerColor = Color(0xFF1C1C1E),
        titleContentColor = Color.White,
        textContentColor = Color.White.copy(alpha = 0.78f),
        title = { Text("Bend your real wallpaper") },
        text = {
            Text(
                "Liquid Glass can refract your actual system wallpaper, but Android only lets an app read it with \"All files access\". " +
                    "Nothing leaves your phone. Without it the glass stays frosted instead of bending the picture."
            )
        },
        confirmButton = {
            TextButton(onClick = {
                dismissed = true
                prefs.edit().putBoolean("wallpaper_prompt_dismissed", true).apply()
                openWallpaperAccessSettings(context)
            }) { Text("Allow", color = Color(0xFF0A84FF)) }
        },
        dismissButton = {
            TextButton(onClick = {
                dismissed = true
                prefs.edit().putBoolean("wallpaper_prompt_dismissed", true).apply()
            }) { Text("Not now", color = Color.White.copy(alpha = 0.7f)) }
        }
    )
}
