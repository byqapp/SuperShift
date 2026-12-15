package com.example

import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.navigation.ShiftKaryaRoot

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    requestHighestRefreshRate()
    setContent {
      ShiftKaryaRoot()
    }
  }

  private fun requestHighestRefreshRate() {
    runCatching {
      val display: Display? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          display
        } else {
          @Suppress("DEPRECATION")
          windowManager.defaultDisplay
        }
      if (display == null) return
      val lp: WindowManager.LayoutParams = window.attributes
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        val currentMode = display.mode
        val best120OrMaxMode =
          display.supportedModes
            .filter {
              it.physicalWidth == currentMode.physicalWidth &&
                it.physicalHeight == currentMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
        if (best120OrMaxMode != null) {
          lp.preferredDisplayModeId = best120OrMaxMode.modeId
          lp.preferredRefreshRate = best120OrMaxMode.refreshRate
        }
      } else {
        @Suppress("DEPRECATION")
        val maxRate = display.supportedRefreshRates.maxOrNull() ?: 120f
        @Suppress("DEPRECATION")
        lp.preferredRefreshRate = maxRate
      }
      window.attributes = lp
    }
  }
}
