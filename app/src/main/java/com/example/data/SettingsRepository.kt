package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.KeyCornerPreset
import com.example.model.KeyboardHeightPreset
import com.example.model.KeyboardSettings
import com.example.model.KeyboardThemeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight local-only preferences store using Android SharedPreferences.
 * Avoids extra dependencies while syncing changes immediately between
 * the customization screen and the running InputMethodService.
 */
class SettingsRepository(context: Context) {

  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _settings = MutableStateFlow(readSettings())
  val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

  private val listener =
    SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
      _settings.value = readSettings()
    }

  init {
    prefs.registerOnSharedPreferenceChangeListener(listener)
  }

  fun currentSettings(): KeyboardSettings = readSettings()

  fun setTheme(theme: KeyboardThemeId) {
    prefs.edit().putString(KEY_THEME, theme.storageKey).apply()
    _settings.value = readSettings()
  }

  fun setHeightPreset(preset: KeyboardHeightPreset) {
    prefs.edit().putString(KEY_HEIGHT, preset.storageKey).apply()
    _settings.value = readSettings()
  }

  fun setCornerPreset(preset: KeyCornerPreset) {
    prefs.edit().putString(KEY_CORNER, preset.storageKey).apply()
    _settings.value = readSettings()
  }

  fun setShowNumberRow(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_NUMBER_ROW, enabled).apply()
    _settings.value = readSettings()
  }

  fun setKeyBorders(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_BORDERS, enabled).apply()
    _settings.value = readSettings()
  }

  fun setAutoCapitalize(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_AUTO_CAP, enabled).apply()
    _settings.value = readSettings()
  }

  fun setHapticFeedback(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
    _settings.value = readSettings()
  }

  fun setKeyPopupPreview(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_POPUP, enabled).apply()
    _settings.value = readSettings()
  }

  fun setKeySound(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
    _settings.value = readSettings()
  }

  fun dispose() {
    prefs.unregisterOnSharedPreferenceChangeListener(listener)
  }

  private fun readSettings(): KeyboardSettings =
    KeyboardSettings(
      theme = KeyboardThemeId.fromKey(prefs.getString(KEY_THEME, KeyboardThemeId.DARK.storageKey)),
      heightPreset = KeyboardHeightPreset.fromKey(
        prefs.getString(KEY_HEIGHT, KeyboardHeightPreset.NORMAL.storageKey),
      ),
      cornerPreset = KeyCornerPreset.fromKey(
        prefs.getString(KEY_CORNER, KeyCornerPreset.SOFT.storageKey),
      ),
      showNumberRow = prefs.getBoolean(KEY_NUMBER_ROW, false),
      keyBorders = prefs.getBoolean(KEY_BORDERS, true),
      autoCapitalize = prefs.getBoolean(KEY_AUTO_CAP, true),
      hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true),
      keyPopupPreview = prefs.getBoolean(KEY_POPUP, true),
      keySound = prefs.getBoolean(KEY_SOUND, false),
    )

  companion object {
    const val PREFS_NAME = "litekeys_prefs"
    private const val KEY_THEME = "theme"
    private const val KEY_HEIGHT = "height_preset"
    private const val KEY_CORNER = "corner_preset"
    private const val KEY_NUMBER_ROW = "show_number_row"
    private const val KEY_BORDERS = "key_borders"
    private const val KEY_AUTO_CAP = "auto_capitalize"
    private const val KEY_HAPTIC = "haptic_feedback"
    private const val KEY_POPUP = "key_popup_preview"
    private const val KEY_SOUND = "key_sound"
  }
}
