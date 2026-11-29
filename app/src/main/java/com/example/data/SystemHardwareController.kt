package com.example.data

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.DeviceTelemetry
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class SystemHardwareController(private val context: Context) {

    fun observeBatteryTelemetry(): Flow<DeviceTelemetry> = callbackFlow {
        fun buildTelemetry(intent: Intent?): DeviceTelemetry {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val percent = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 85

            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

            val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            val pluggedLabel = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "Fast AC"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB Power"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                else -> if (isCharging) "Charging" else "Battery"
            }

            val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 310) ?: 310
            val tempC = rawTemp / 10f

            val (storageUsed, storageTotal) = readStorageGb()
            val (ramUsed, ramTotal) = readRamGb()

            return DeviceTelemetry(
                batteryPercent = percent.coerceIn(0, 100),
                isCharging = isCharging,
                pluggedSource = pluggedLabel,
                batteryTempC = tempC,
                storageUsedGb = storageUsed,
                storageTotalGb = storageTotal,
                ramUsedGb = ramUsed,
                ramTotalGb = ramTotal
            )
        }

        val initialIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        trySend(buildTelemetry(initialIntent))

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(buildTelemetry(intent))
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    private fun readStorageGb(): Pair<Float, Float> {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes / (1024f * 1024f * 1024f)
            val avail = stat.availableBytes / (1024f * 1024f * 1024f)
            (total - avail).coerceAtLeast(0f) to total.coerceAtLeast(1f)
        }.getOrDefault(24.5f to 64.0f)
    }

    private fun readRamGb(): Pair<Float, Float> {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            val total = memInfo.totalMem / (1024f * 1024f * 1024f)
            val avail = memInfo.availMem / (1024f * 1024f * 1024f)
            (total - avail).coerceAtLeast(0f) to total.coerceAtLeast(1f)
        }.getOrDefault(3.2f to 8.0f)
    }

    private fun getVibrator(): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }.getOrNull()

    fun performLightHaptic() {
        performDragPickupTickHaptic()
    }

    /**
     * Quick Actions trigger (~500ms hold on icon): sharp "click" haptic.
     */
    fun performQuickActionClickHaptic() {
        runCatching {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(14L, 230))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(14L)
            }
        }
    }

    /**
     * Jiggle mode entry (~2500ms continued hold on icon or ~500ms hold on wallpaper): dull "thud" haptic.
     */
    fun performJiggleThudHaptic() {
        runCatching {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(34L, 175))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(34L)
            }
        }
    }

    /**
     * Icon pickup during drag (>10px movement): subtle tick haptic.
     */
    fun performDragPickupTickHaptic() {
        runCatching {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(10L, 110))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(10L)
            }
        }
    }

    /**
     * Icon drop into slot: confirmation tick haptic.
     */
    fun performDragDropTickHaptic() {
        runCatching {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(13L, 155))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(13L)
            }
        }
    }
}
