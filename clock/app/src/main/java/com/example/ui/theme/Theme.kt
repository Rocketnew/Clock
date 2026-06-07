package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = CyberCyan,
    secondary = CyberTeal,
    tertiary = CyberOrange,
    background = CyberBlack,
    surface = DarkGrey80,
    onBackground = SlateText,
    onSurface = SlateText,
    primaryContainer = CardGrey,
    onPrimaryContainer = OffWhite,
    surfaceVariant = CardGrey,
    outline = BorderGrey
  )

private val LightColorScheme = DarkColorScheme // Default to AMOLED Dark always as requested

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force Dark as requested
  dynamicColor: Boolean = false, // Use our handcrafted luxury palette for perfect match
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
