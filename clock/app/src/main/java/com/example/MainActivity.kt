package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.clock.ClockLauncherScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.vault.VaultDashboardScreen

class MainActivity : ComponentActivity() {
  private var isUnlocked by mutableStateOf(false)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    
    // In emulator / stream environments, FLAG_SECURE can make the streaming preview black.
    // Commented out to ensure the app is visible in the AI Studio live preview.
    /*
    window.setFlags(
        WindowManager.LayoutParams.FLAG_SECURE,
        WindowManager.LayoutParams.FLAG_SECURE
    )
    */

    setContent {
      MyApplicationTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
          if (isUnlocked) {
            VaultDashboardScreen(
              onLogout = { isUnlocked = false }
            )
          } else {
            ClockLauncherScreen(
              onUnlockSuccess = { isUnlocked = true }
            )
          }
        }
      }
    }
  }

  override fun onStop() {
    super.onStop()
    // Auto lock when app goes to background
    isUnlocked = false
  }
}
