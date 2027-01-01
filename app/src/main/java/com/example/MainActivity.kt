package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.LiteKeysScreen
import com.example.ui.LiteKeysViewModel
import com.example.ui.theme.LiteKeysTheme
import com.example.update.UpdateChecker

class MainActivity : ComponentActivity() {

  private val viewModel: LiteKeysViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.auto(
        android.graphics.Color.TRANSPARENT,
        android.graphics.Color.TRANSPARENT,
      ),
      navigationBarStyle = SystemBarStyle.auto(
        android.graphics.Color.TRANSPARENT,
        android.graphics.Color.TRANSPARENT,
      ),
    )

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val isDark = uiState.settings.theme.isDark

      LaunchedEffect(isDark) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
      }

      LiteKeysTheme(themeId = uiState.settings.theme) {
        LiteKeysScreen(
          uiState = uiState,
          onOpenImeSettings = ::openInputMethodSettings,
          onShowImePicker = ::showInputMethodPicker,
          onSelectTheme = viewModel::setTheme,
          onSelectHeight = viewModel::setHeightPreset,
          onSelectCorner = viewModel::setCornerPreset,
          onToggleNumberRow = viewModel::setShowNumberRow,
          onToggleKeyBorders = viewModel::setKeyBorders,
          onToggleAutoCap = viewModel::setAutoCapitalize,
          onToggleHaptic = viewModel::setHapticFeedback,
          onTogglePopup = viewModel::setKeyPopupPreview,
          onToggleSound = viewModel::setKeySound,
          onSandboxCommit = viewModel::sandboxCommit,
          onSandboxBackspace = viewModel::sandboxBackspace,
          onSandboxDoubleSpace = viewModel::sandboxDoubleSpacePeriod,
          onSandboxMoveCursor = viewModel::sandboxMoveCursor,
          onSandboxClear = viewModel::sandboxClear,
          getSandboxTextBeforeCursor = viewModel::sandboxTextBeforeCursor,
          onCheckForUpdates = viewModel::checkForUpdates,
          onOpenReleaseUrl = ::openGithubReleaseUrl,
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshImeStatus()
  }

  private fun openInputMethodSettings() {
    val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    startActivity(intent)
  }

  private fun showInputMethodPicker() {
    val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
    imm.showInputMethodPicker()
  }

  private fun openGithubReleaseUrl(rawUrl: String) {
    val fallback = UpdateChecker.allReleasesPageUrl(BuildConfig.GITHUB_REPO)
    val safeUrl = UpdateChecker.validateGithubUrl(rawUrl, fallback)
    if (!safeUrl.startsWith("https://github.com")) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      startActivity(intent)
    } catch (_: RuntimeException) {
      // No browser app installed to handle the link.
    }
  }
}
