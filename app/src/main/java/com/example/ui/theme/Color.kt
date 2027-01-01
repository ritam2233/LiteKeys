package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.KeyboardPalette

data class LiteKeysColors(
  val background: Color,
  val keySurface: Color,
  val keySurfacePressed: Color,
  val keyShadow: Color,
  val keyBorder: Color,
  val specialKeySurface: Color,
  val accent: Color,
  val onAccent: Color,
  val textPrimary: Color,
  val textMuted: Color,
  val appSurface: Color,
  val appSurfaceElevated: Color,
  val appOutline: Color,
  val statusSuccess: Color,
  val statusSuccessContainer: Color,
)

fun KeyboardPalette.toComposeColors(): LiteKeysColors = LiteKeysColors(
  background = Color(background),
  keySurface = Color(keySurface),
  keySurfacePressed = Color(keySurfacePressed),
  keyShadow = Color(keyShadow),
  keyBorder = Color(keyBorder),
  specialKeySurface = Color(specialKeySurface),
  accent = Color(accent),
  onAccent = Color(onAccent),
  textPrimary = Color(keyText),
  textMuted = Color(keyTextMuted),
  appSurface = Color(appSurface),
  appSurfaceElevated = Color(appSurfaceElevated),
  appOutline = Color(appOutline),
  statusSuccess = Color(statusSuccess),
  statusSuccessContainer = Color(statusSuccessContainer),
)
