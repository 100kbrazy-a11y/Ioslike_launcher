package com.example.ui.components

import android.app.WallpaperManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.WallpaperPreset
import com.example.ui.theme.Motion
import com.example.ui.theme.StyleStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Writes the accent colour into Android's own theme setting. Only possible once WRITE_SECURE_SETTINGS was granted with adb. */
object SystemAccent {
    private const val KEY = "theme_customization_overlay_packages"

    fun canWrite(context: Context): Boolean =
        context.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun applySeed(context: Context, argb: Int): Boolean {
        if (!canWrite(context)) return false
        val hex = String.format("%06X", argb and 0xFFFFFF)
        val json = org.json.JSONObject().apply {
            put("android.theme.customization.system_palette", hex)
            put("android.theme.customization.accent_color", hex)
            put("android.theme.customization.color_source", "preset")
            put("android.theme.customization.theme_style", "EXPRESSIVE")
            put("_applied_timestamp", System.currentTimeMillis())
        }
        return runCatching { Settings.Secure.putString(context.contentResolver, KEY, json.toString()) }.getOrDefault(false)
    }

    fun followWallpaper(context: Context): Boolean {
        if (!canWrite(context)) return false
        val json = org.json.JSONObject().apply {
            put("android.theme.customization.color_source", "home_wallpaper")
            put("_applied_timestamp", System.currentTimeMillis())
        }
        return runCatching { Settings.Secure.putString(context.contentResolver, KEY, json.toString()) }.getOrDefault(false)
    }
}

private fun decodeForWallpaper(context: Context, uri: Uri): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 3200) sample *= 2
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}.getOrNull()

private enum class ApplyPhase { IDLE, WORKING, DONE, FAILED }

/**
 * Wallpaper & Style: picks that change Android itself. The wallpaper is set as the real system wallpaper (home, lock or both),
 * and the colour pick recolours the launcher right away and, when Android allows it, the whole system palette too.
 */
@Composable
fun SystemStyleSection(onWallpaperApplied: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // ---- wallpaper ----
    var pending by remember { mutableStateOf<Bitmap?>(null) }
    var target by remember { mutableIntStateOf(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK) }
    var phase by remember { mutableStateOf(ApplyPhase.IDLE) }
    val progress = remember { Animatable(0f) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val bmp = withContext(Dispatchers.IO) { decodeForWallpaper(context, uri) }
            pending = bmp
            phase = ApplyPhase.IDLE
        }
    }

    fun applyWallpaper() {
        val bmp = pending ?: return
        scope.launch {
            phase = ApplyPhase.WORKING
            progress.snapTo(0f)
            // Setting a wallpaper is near-instant, but a short, honest progress run lets the person see that it really happened.
            val run = launch { progress.animateTo(0.92f, Motion.enter(900)) }
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    WallpaperManager.getInstance(context).setBitmap(bmp, null, true, target)
                    true
                }.getOrDefault(false)
            }
            run.join()
            progress.animateTo(1f, Motion.exit(200))
            phase = if (ok) ApplyPhase.DONE else ApplyPhase.FAILED
            if (ok) onWallpaperApplied()
        }
    }

    // ---- colours ----
    var hue by remember { mutableFloatStateOf(250f) }
    var status by remember { mutableStateOf<String?>(null) }
    val canWriteSystem = remember { SystemAccent.canWrite(context) }

    fun pickSeed(argb: Int) {
        StyleStore.updateSeed(argb)
        StyleStore.updateFollowSystem(false)
        status = if (SystemAccent.applySeed(context, argb)) {
            "Applied to Android's system colors and to Home."
        } else {
            "Applied to Home. To recolor all of Android too, grant the one-time permission below."
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel("System wallpaper")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Box(
                modifier = Modifier
                    .size(width = 84.dp, height = 132.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Choose a photo", tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            WallpaperPreset.entries.forEach { preset ->
                Image(
                    painter = painterResource(preset.drawableRes),
                    contentDescription = preset.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 84.dp, height = 132.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable {
                            scope.launch {
                                pending = withContext(Dispatchers.IO) {
                                    BitmapFactory.decodeResource(context.resources, preset.drawableRes)
                                }
                                phase = ApplyPhase.IDLE
                            }
                        }
                )
            }
        }

        val bmp = pending
        if (bmp != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 96.dp, height = 168.dp)
                        .clip(RoundedCornerShape(28.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    val both = WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Home" to WallpaperManager.FLAG_SYSTEM, "Lock" to WallpaperManager.FLAG_LOCK, "Both" to both).forEach { (label, flag) ->
                            ChoiceChip(label, target == flag) { target = flag }
                        }
                    }
                    when (phase) {
                        ApplyPhase.WORKING -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Setting wallpaper…", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                            LinearProgressIndicator(progress = { progress.value }, modifier = Modifier.fillMaxWidth())
                        }
                        ApplyPhase.DONE -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Wallpaper set. Android is updating its colors.", color = Color.White, fontSize = 13.sp)
                        }
                        ApplyPhase.FAILED -> Text("Couldn't set the wallpaper. Try another photo.", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                        ApplyPhase.IDLE -> Button(onClick = { applyWallpaper() }) { Text("Set wallpaper") }
                    }
                }
            }
        }

        SectionLabel("System color")
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            ChoiceChip("Wallpaper colors", StyleStore.followSystem) {
                StyleStore.updateFollowSystem(true)
                status = if (SystemAccent.followWallpaper(context)) "Android follows your wallpaper again." else "Home follows the colors Android makes from your wallpaper."
            }
            StyleStore.presets.forEach { argb ->
                val selected = !StyleStore.followSystem && StyleStore.seed == argb
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (selected) 3.dp else 0.dp, Color.White, CircleShape)
                        .clickable { pickSeed(argb) },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
        Slider(
            value = hue,
            onValueChange = { hue = it },
            onValueChangeFinished = { pickSeed(Color.hsv(hue, 0.7f, 0.9f).toArgb()) },
            valueRange = 0f..360f
        )
        status?.let { Text(it, color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp) }
        if (!canWriteSystem) {
            val cmd = "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"
            Text(
                "Android only lets an app change the system accent after a one-time permission. Run this once from a computer:",
                color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp
            )
            Text(cmd, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            FilledTonalButton(onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("adb", cmd))
                status = "Command copied."
            }) { Text("Copy command") }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else Color.White.copy(alpha = 0.85f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
