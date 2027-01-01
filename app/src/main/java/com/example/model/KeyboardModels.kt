package com.example.model

enum class KeyboardThemeId(
  val storageKey: String,
  val displayName: String,
  val isDark: Boolean,
  val palette: KeyboardPalette,
) {
  DARK(
    storageKey = "dark",
    displayName = "Dark",
    isDark = true,
    palette = KeyboardPalette(
      background = 0xFF0E131B.toInt(),
      keySurface = 0xFF232B38.toInt(),
      keySurfacePressed = 0xFF334155.toInt(),
      keyShadow = 0xFF06090D.toInt(),
      keyBorder = 0xFF2F3A4B.toInt(),
      specialKeySurface = 0xFF181F2A.toInt(),
      specialKeyPressed = 0xFF293446.toInt(),
      accent = 0xFF38BDF8.toInt(),
      accentPressed = 0xFF0EA5E9.toInt(),
      onAccent = 0xFF061A27.toInt(),
      keyText = 0xFFF1F5F9.toInt(),
      keyTextMuted = 0xFF94A3B8.toInt(),
      popupBackground = 0xFF2C3647.toInt(),
      popupText = 0xFFFFFFFF.toInt(),
      appSurface = 0xFF141B26.toInt(),
      appSurfaceElevated = 0xFF1B2432.toInt(),
      appOutline = 0xFF263244.toInt(),
      statusSuccess = 0xFF34D399.toInt(),
      statusSuccessContainer = 0xFF0E2F28.toInt(),
    ),
  ),
  LIGHT(
    storageKey = "light",
    displayName = "Light",
    isDark = false,
    palette = KeyboardPalette(
      background = 0xFFE5EAF0.toInt(),
      keySurface = 0xFFFFFFFF.toInt(),
      keySurfacePressed = 0xFFDCE5F0.toInt(),
      keyShadow = 0xFFBCC6D4.toInt(),
      keyBorder = 0xFFD0D8E3.toInt(),
      specialKeySurface = 0xFFCFDAE6.toInt(),
      specialKeyPressed = 0xFFBDCBDA.toInt(),
      accent = 0xFF2563EB.toInt(),
      accentPressed = 0xFF1D4ED8.toInt(),
      onAccent = 0xFFFFFFFF.toInt(),
      keyText = 0xFF0F172A.toInt(),
      keyTextMuted = 0xFF52627A.toInt(),
      popupBackground = 0xFFFFFFFF.toInt(),
      popupText = 0xFF0F172A.toInt(),
      appSurface = 0xFFF5F7FA.toInt(),
      appSurfaceElevated = 0xFFFFFFFF.toInt(),
      appOutline = 0xFFD8E0EA.toInt(),
      statusSuccess = 0xFF059669.toInt(),
      statusSuccessContainer = 0xFFD1FAE5.toInt(),
    ),
  ),
  OCEAN(
    storageKey = "ocean",
    displayName = "Ocean",
    isDark = true,
    palette = KeyboardPalette(
      background = 0xFF061923.toInt(),
      keySurface = 0xFF0F2F40.toInt(),
      keySurfacePressed = 0xFF1B4B62.toInt(),
      keyShadow = 0xFF030D13.toInt(),
      keyBorder = 0xFF1C455B.toInt(),
      specialKeySurface = 0xFF092331.toInt(),
      specialKeyPressed = 0xFF143C51.toInt(),
      accent = 0xFF2DD4BF.toInt(),
      accentPressed = 0xFF14B8A6.toInt(),
      onAccent = 0xFF04221F.toInt(),
      keyText = 0xFFE6F8FB.toInt(),
      keyTextMuted = 0xFF7CB4C8.toInt(),
      popupBackground = 0xFF164359.toInt(),
      popupText = 0xFFF0FDFA.toInt(),
      appSurface = 0xFF09212E.toInt(),
      appSurfaceElevated = 0xFF0F2D3D.toInt(),
      appOutline = 0xFF1A4357.toInt(),
      statusSuccess = 0xFF2DD4BF.toInt(),
      statusSuccessContainer = 0xFF0C3638.toInt(),
    ),
  ),
  PURPLE(
    storageKey = "purple",
    displayName = "Purple",
    isDark = true,
    palette = KeyboardPalette(
      background = 0xFF140D22.toInt(),
      keySurface = 0xFF271C3E.toInt(),
      keySurfacePressed = 0xFF3A2B5A.toInt(),
      keyShadow = 0xFF0A0612.toInt(),
      keyBorder = 0xFF3B2B5C.toInt(),
      specialKeySurface = 0xFF1C1330.toInt(),
      specialKeyPressed = 0xFF2E214B.toInt(),
      accent = 0xFFC084FC.toInt(),
      accentPressed = 0xFFA855F7.toInt(),
      onAccent = 0xFF1E0836.toInt(),
      keyText = 0xFFF5F0FF.toInt(),
      keyTextMuted = 0xFFA794CC.toInt(),
      popupBackground = 0xFF362756.toInt(),
      popupText = 0xFFFFFFFF.toInt(),
      appSurface = 0xFF1B122D.toInt(),
      appSurfaceElevated = 0xFF24183B.toInt(),
      appOutline = 0xFF362657.toInt(),
      statusSuccess = 0xFF6EE7B7.toInt(),
      statusSuccessContainer = 0xFF143531.toInt(),
    ),
  );

  companion object {
    fun fromKey(key: String?): KeyboardThemeId =
      entries.firstOrNull { it.storageKey == key } ?: DARK
  }
}

data class KeyboardPalette(
  val background: Int,
  val keySurface: Int,
  val keySurfacePressed: Int,
  val keyShadow: Int,
  val keyBorder: Int,
  val specialKeySurface: Int,
  val specialKeyPressed: Int,
  val accent: Int,
  val accentPressed: Int,
  val onAccent: Int,
  val keyText: Int,
  val keyTextMuted: Int,
  val popupBackground: Int,
  val popupText: Int,
  val appSurface: Int,
  val appSurfaceElevated: Int,
  val appOutline: Int,
  val statusSuccess: Int,
  val statusSuccessContainer: Int,
)

enum class KeyboardHeightPreset(
  val storageKey: String,
  val label: String,
  val rowHeightDp: Float,
) {
  COMPACT("compact", "Compact", 44f),
  NORMAL("normal", "Normal", 50f),
  TALL("tall", "Tall", 57f);

  companion object {
    fun fromKey(key: String?): KeyboardHeightPreset =
      entries.firstOrNull { it.storageKey == key } ?: NORMAL
  }
}

enum class KeyCornerPreset(
  val storageKey: String,
  val label: String,
  val radiusDp: Float,
) {
  SHARP("sharp", "Sharp", 4f),
  SOFT("soft", "Soft", 8f),
  ROUND("round", "Round", 14f);

  companion object {
    fun fromKey(key: String?): KeyCornerPreset =
      entries.firstOrNull { it.storageKey == key } ?: SOFT
  }
}

data class KeyboardSettings(
  val theme: KeyboardThemeId = KeyboardThemeId.DARK,
  val heightPreset: KeyboardHeightPreset = KeyboardHeightPreset.NORMAL,
  val cornerPreset: KeyCornerPreset = KeyCornerPreset.SOFT,
  val showNumberRow: Boolean = false,
  val keyBorders: Boolean = true,
  val autoCapitalize: Boolean = true,
  val hapticFeedback: Boolean = true,
  val keyPopupPreview: Boolean = true,
  val keySound: Boolean = false,
)
