package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.KeyboardThemeId

val LocalLiteKeysColors = staticCompositionLocalOf {
  KeyboardThemeId.DARK.palette.toComposeColors()
}

@Composable
fun LiteKeysTheme(
  themeId: KeyboardThemeId,
  content: @Composable () -> Unit,
) {
  val palette = themeId.palette.toComposeColors()

  val colorScheme = if (themeId.isDark) {
    darkColorScheme(
      primary = palette.accent,
      onPrimary = palette.onAccent,
      secondary = palette.statusSuccess,
      background = palette.appSurface,
      onBackground = palette.textPrimary,
      surface = palette.appSurface,
      onSurface = palette.textPrimary,
      surfaceVariant = palette.appSurfaceElevated,
      onSurfaceVariant = palette.textMuted,
      outline = palette.appOutline,
    )
  } else {
    lightColorScheme(
      primary = palette.accent,
      onPrimary = palette.onAccent,
      secondary = palette.statusSuccess,
      background = palette.appSurface,
      onBackground = palette.textPrimary,
      surface = palette.appSurface,
      onSurface = palette.textPrimary,
      surfaceVariant = palette.appSurfaceElevated,
      onSurfaceVariant = palette.textMuted,
      outline = palette.appOutline,
    )
  }

  CompositionLocalProvider(LocalLiteKeysColors provides palette) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = LiteKeysTypography,
      content = content,
    )
  }
}
