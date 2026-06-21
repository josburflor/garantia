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
    primary = TechIndigo,
    secondary = MutedIndigo,
    tertiary = AccentGold,
    background = DeepBlue,
    surface = DeepBlue,
    onPrimary = SurfaceLowest,
    onSecondary = SurfaceLowest,
    onBackground = BackgroundPink,
    onSurface = BackgroundPink
  )

private val LightColorScheme =
  lightColorScheme(
    primary = DeepBlue,
    secondary = TechIndigo,
    tertiary = AccentGold,
    background = BackgroundPink,
    surface = SurfaceLowest,
    onPrimary = SurfaceLowest,
    onSecondary = SurfaceLowest,
    onTertiary = DeepBlue,
    onBackground = OnSurfaceText,
    onSurface = OnSurfaceText
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is disabled by default to show our custom theme
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
