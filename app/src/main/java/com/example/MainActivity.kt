package com.example

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.LauncherScreen
import com.example.ui.theme.IslandOSTheme
import com.example.viewmodel.LauncherViewModel

class MainActivity : ComponentActivity() {

    private val launcherViewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashCatcher()
        com.example.ui.theme.StyleStore.init(this)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            IslandOSTheme {
                val uiState by launcherViewModel.uiState.collectAsStateWithLifecycle()
                LauncherScreen(
                    state = uiState,
                    viewModel = launcherViewModel
                )
            }
        }
        // cold start from a swipe out of an app
        GestureNavContract.handle(this, intent)
    }

    private val frameHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var boosted = false
    private val settleToAdaptive = Runnable { applyFrameRate(high = false) }

    override fun onResume() {
        super.onResume()
        boostFrameRate(1500L) // launch / return-home animations
        showLastCrashIfAny()
    }

    /** Saves the stack trace of any crash so it can be shown (and copied) the next time the launcher opens. */
    private fun installCrashCatcher() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                java.io.File(filesDir, "last_crash.txt").writeText(
                    "Thread: ${thread.name}\n" + android.util.Log.getStackTraceString(throwable)
                )
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    private fun showLastCrashIfAny() {
        val f = java.io.File(filesDir, "last_crash.txt")
        if (!f.exists()) return
        val text = runCatching { f.readText() }.getOrNull()
        f.delete()
        if (text.isNullOrBlank()) return
        runCatching {
            android.app.AlertDialog.Builder(this)
                .setTitle("Home crashed last time")
                .setMessage(text.take(3500))
                .setPositiveButton("Copy") { _, _ ->
                    val cm = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("crash", text))
                }
                .setNegativeButton("Close", null)
                .show()
        }
    }

    override fun onPause() {
        frameHandler.removeCallbacks(settleToAdaptive)
        applyFrameRate(high = false)
        super.onPause()
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean {
        if (ev != null) {
            when (ev.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_MOVE -> boostFrameRate(1200L)
                // keep the fast rate while a fling / spring / page settle plays out after the finger lifts
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> boostFrameRate(1000L)
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    /**
     * Adaptive refresh rate: the launcher asks for the display's fastest rate only while something is moving (touch, a scroll or
     * page settle, a launch animation) and then lets go of the request, so a variable-refresh panel can drop back down when the
     * screen is static instead of sitting at 120 Hz all the time.
     */
    private fun boostFrameRate(holdMs: Long) {
        frameHandler.removeCallbacks(settleToAdaptive)
        if (!boosted) applyFrameRate(high = true)
        frameHandler.postDelayed(settleToAdaptive, holdMs)
    }

    private fun applyFrameRate(high: Boolean) {
        boosted = high
        runCatching {
            @Suppress("DEPRECATION")
            val display = if (android.os.Build.VERSION.SDK_INT >= 30) display else windowManager.defaultDisplay
            val lp = window.attributes
            // never pin one display mode: 0 leaves the choice to the system so it can use every rate the panel offers
            lp.preferredDisplayModeId = 0
            lp.preferredRefreshRate = if (high && display != null) {
                val cur = display.mode
                display.supportedModes
                    .filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
                    .maxOfOrNull { it.refreshRate } ?: 0f
            } else 0f
            window.attributes = lp
        }
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            runCatching {
                window.decorView.requestedFrameRate = if (high) {
                    android.view.View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
                } else {
                    android.view.View.REQUESTED_FRAME_RATE_CATEGORY_NO_PREFERENCE
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // swiping out of an app: tell the system where its icon is so the app window can fly there
        GestureNavContract.handle(this, intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            launcherViewModel.setSpotlightOpen(false)
            launcherViewModel.openFolder(null)
            launcherViewModel.setHomeMenuOpen(false)
            launcherViewModel.setCustomizePanelOpen(false)
            launcherViewModel.setLauncherSettingsScreenOpen(false)
        }
    }
}
