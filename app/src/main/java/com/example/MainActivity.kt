package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.game.VesperViewModel
import com.example.game.ui.VesperDriftApp
import com.example.ui.theme.VesperDriftTheme

class MainActivity : ComponentActivity() {
  private val viewModel: VesperViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    hideSystemBarsForImmersiveLandscape()
    setContent {
      VesperDriftTheme {
        VesperDriftApp(viewModel = viewModel)
      }
    }
  }

  private fun hideSystemBarsForImmersiveLandscape() {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) hideSystemBarsForImmersiveLandscape()
  }

  override fun onPause() {
    super.onPause()
    viewModel.onAppPaused()
  }

  override fun onResume() {
    super.onResume()
    viewModel.onAppResumed()
  }
}
