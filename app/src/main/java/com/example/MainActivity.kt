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
    }

    override fun onResume() {
        super.onResume()
        requestHighRefreshRate()
    }

    /**
     * Compose animations already follow the display's vsync, so they only look "locked" when the system keeps the launcher at a
     * low rate. Ask for the display's fastest mode (at the current resolution) and, on newer Android, the HIGH frame-rate
     * category, so scrolling, page slides and the glass run at the panel's real refresh rate.
     */
    private fun requestHighRefreshRate() {
        runCatching {
            @Suppress("DEPRECATION")
            val display = if (android.os.Build.VERSION.SDK_INT >= 30) display else windowManager.defaultDisplay
            if (display != null) {
                val current = display.mode
                val best = display.supportedModes
                    .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
                    .maxByOrNull { it.refreshRate }
                if (best != null && best.modeId != current.modeId || (best != null && window.attributes.preferredDisplayModeId != best.modeId)) {
                    window.attributes = window.attributes.also { it.preferredDisplayModeId = best!!.modeId }
                }
                if (best != null) {
                    window.attributes = window.attributes.also { it.preferredRefreshRate = best.refreshRate }
                }
            }
        }
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            runCatching {
                window.decorView.requestedFrameRate = android.view.View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            launcherViewModel.setSpotlightOpen(false)
            launcherViewModel.openFolder(null)
            launcherViewModel.setHomeMenuOpen(false)
            launcherViewModel.setCustomizePanelOpen(false)
            launcherViewModel.setLauncherSettingsScreenOpen(false)
        }
    }
}
