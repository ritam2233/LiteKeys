package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.SettingsRepository
import com.example.ime.LiteKeysImeService
import com.example.model.KeyCornerPreset
import com.example.model.KeyboardHeightPreset
import com.example.model.KeyboardSettings
import com.example.model.KeyboardThemeId
import com.example.update.UpdateCheckState
import com.example.update.UpdateChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ImeStatus(
  val isEnabled: Boolean = false,
  val isSelected: Boolean = false,
)

data class SandboxState(
  val text: String = "",
  val cursor: Int = 0,
)

data class LiteKeysUiState(
  val settings: KeyboardSettings = KeyboardSettings(),
  val imeStatus: ImeStatus = ImeStatus(),
  val sandbox: SandboxState = SandboxState(),
  val versionName: String = BuildConfig.VERSION_NAME,
  val versionCode: Int = BuildConfig.VERSION_CODE,
  val githubRepo: String = BuildConfig.GITHUB_REPO,
  val updateState: UpdateCheckState = UpdateCheckState.Idle,
)

class LiteKeysViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = SettingsRepository(application)
  private val _uiState = MutableStateFlow(
    LiteKeysUiState(
      settings = repository.currentSettings(),
      imeStatus = queryImeStatus(application),
    ),
  )
  val uiState: StateFlow<LiteKeysUiState> = _uiState.asStateFlow()

  fun refreshImeStatus() {
    val status = queryImeStatus(getApplication())
    _uiState.update { it.copy(imeStatus = status, settings = repository.currentSettings()) }
  }

  fun setTheme(theme: KeyboardThemeId) {
    repository.setTheme(theme)
    _uiState.update { it.copy(settings = repository.currentSettings()) }
  }

  fun setHeightPreset(preset: KeyboardHeightPreset) {
    repository.setHeightPreset(preset)
    _uiState.update { it.copy(settings = repository.currentSettings()) }
  }

  fun setCornerPreset(preset: KeyCornerPreset) {
    repository.setCornerPreset(preset)
    _uiState.update { it.copy(settings = repository.currentSettings()) }
  }

  fun setShowNumberRow(enabled: Boolean) {
    repository.setShowNumberRow(enabled)
    _uiState.update { it.copy(settings = repository.currentSettings()) }
  }

  fun setKeyBorders(enabled: Boolean) {
    repository.setKeyBorders(enabled)
    _uiState.update { it.copy(settings = repository.currentSettings()) }
  }

  fun setAutoCapitalize(enabled: Boolean) {
    repository.setAutoCapitalize(enabled)
    _uiState.update { it.copy(settings = repository.currentSettings()) }
  }

  fun setHapticFeedback(enabled: Boolean) {
    repository.setHapticFeedback(enabled)
    _uiState.update { it.copy(settings = repository.currentSettings()) }
  }

  fun setKeyPopupPreview(enabled: Boolean) {
    repository.setKeyPopupPreview(enabled)
    _uiState.update { it.copy(settings = repository.currentSettings()) }
  }

  fun setKeySound(enabled: Boolean) {
    repository.setKeySound(enabled)
    _uiState.update { it.copy(settings = repository.currentSettings()) }
  }

  // Embedded live keyboard sandbox editing operations
  fun sandboxCommit(value: String) {
    _uiState.update { state ->
      val current = state.sandbox.text
      val pos = state.sandbox.cursor.coerceIn(0, current.length)
      val next = current.substring(0, pos) + value + current.substring(pos)
      state.copy(sandbox = SandboxState(text = next, cursor = pos + value.length))
    }
  }

  fun sandboxBackspace() {
    _uiState.update { state ->
      val current = state.sandbox.text
      val pos = state.sandbox.cursor.coerceIn(0, current.length)
      if (pos <= 0) return@update state
      val next = current.substring(0, pos - 1) + current.substring(pos)
      state.copy(sandbox = SandboxState(text = next, cursor = pos - 1))
    }
  }

  fun sandboxDoubleSpacePeriod() {
    _uiState.update { state ->
      val current = state.sandbox.text
      val pos = state.sandbox.cursor.coerceIn(0, current.length)
      if (pos <= 0) return@update state
      val next = current.substring(0, pos - 1) + ". " + current.substring(pos)
      state.copy(sandbox = SandboxState(text = next, cursor = pos + 1))
    }
  }

  fun sandboxMoveCursor(delta: Int) {
    _uiState.update { state ->
      val nextCursor = (state.sandbox.cursor + delta).coerceIn(0, state.sandbox.text.length)
      state.copy(sandbox = state.sandbox.copy(cursor = nextCursor))
    }
  }

  fun sandboxClear() {
    _uiState.update { it.copy(sandbox = SandboxState()) }
  }

  fun sandboxTextBeforeCursor(): CharSequence {
    val sb = _uiState.value.sandbox
    return sb.text.substring(0, sb.cursor.coerceIn(0, sb.text.length))
  }

  fun checkForUpdates() {
    if (_uiState.value.updateState is UpdateCheckState.Checking) return
    _uiState.update { it.copy(updateState = UpdateCheckState.Checking) }
    viewModelScope.launch {
      val result = UpdateChecker.checkLatestRelease(
        repo = _uiState.value.githubRepo,
        currentVersionName = _uiState.value.versionName,
      )
      _uiState.update { it.copy(updateState = result) }
    }
  }

  override fun onCleared() {
    repository.dispose()
    super.onCleared()
  }

  private fun queryImeStatus(context: Context): ImeStatus {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
      ?: return ImeStatus()
    val serviceId = ComponentName(context, LiteKeysImeService::class.java).flattenToShortString()
    val fullServiceId = ComponentName(context, LiteKeysImeService::class.java).flattenToString()

    val isEnabled = imm.enabledInputMethodList.any {
      it.id == serviceId || it.id == fullServiceId || it.packageName == context.packageName
    }
    val defaultIme = Settings.Secure.getString(
      context.contentResolver,
      Settings.Secure.DEFAULT_INPUT_METHOD,
    ).orEmpty()
    val isSelected = defaultIme == serviceId ||
      defaultIme == fullServiceId ||
      defaultIme.startsWith("${context.packageName}/")

    return ImeStatus(isEnabled = isEnabled, isSelected = isSelected)
  }
}
