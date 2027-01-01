package com.example.ime

import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.MainActivity
import com.example.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Real system-wide Android InputMethodService for LiteKeys.
 * Commits text directly via InputConnection into any Android app.
 */
class LiteKeysImeService : InputMethodService(), KeyboardActionListener {

  private lateinit var settingsRepository: SettingsRepository
  private var keyboardView: LiteKeysKeyboardView? = null
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  override fun onCreate() {
    super.onCreate()
    settingsRepository = SettingsRepository(this)
    serviceScope.launch {
      settingsRepository.settings.collectLatest { settings ->
        keyboardView?.applySettings(settings)
      }
    }
  }

  override fun onCreateInputView(): View {
    val view = LiteKeysKeyboardView(context = this, embeddedPreview = false).apply {
      listener = this@LiteKeysImeService
      applySettings(settingsRepository.currentSettings())
    }
    ViewCompat.setOnApplyWindowInsetsListener(view) { target, insets ->
      val navBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
      (target as LiteKeysKeyboardView).setBottomInset(navBars.bottom)
      insets
    }
    keyboardView = view
    return view
  }

  override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
    super.onStartInputView(info, restarting)
    val view = keyboardView ?: return
    view.applySettings(settingsRepository.currentSettings())
    val actionId = resolveActionId(info)
    val capsAllowed = isCapsAllowed(info)
    view.resetForNewInput(imeActionId = actionId, capsAllowed = capsAllowed)
  }

  override fun onUpdateSelection(
    oldSelStart: Int,
    oldSelEnd: Int,
    newSelStart: Int,
    newSelEnd: Int,
    candidatesStart: Int,
    candidatesEnd: Int,
  ) {
    super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
    keyboardView?.onSelectionUpdated()
  }

  override fun onFinishInputView(finishingInput: Boolean) {
    keyboardView?.dismissOverlays()
    super.onFinishInputView(finishingInput)
  }

  override fun onDestroy() {
    keyboardView?.dismissOverlays()
    keyboardView = null
    settingsRepository.dispose()
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onCommitText(text: String) {
    val ic = currentInputConnection ?: return
    ic.commitText(text, 1)
  }

  override fun onBackspace() {
    val ic = currentInputConnection ?: return
    val selected = ic.getSelectedText(0)
    if (!selected.isNullOrEmpty()) {
      ic.commitText("", 1)
      return
    }
    val before = ic.getTextBeforeCursor(2, 0)
    if (!before.isNullOrEmpty()) {
      val deleteCount = if (before.length >= 2 && Character.isSurrogatePair(before[0], before[1])) 2 else 1
      ic.deleteSurroundingText(deleteCount, 0)
    } else {
      sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
    }
  }

  override fun onEnterAction() {
    val ic = currentInputConnection ?: return
    val info = currentInputEditorInfo
    val actionId = resolveActionId(info)
    val isMultiLine = info != null &&
      (info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0 &&
      (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

    if (!isMultiLine && actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
      val handled = ic.performEditorAction(actionId)
      if (handled) return
    }
    ic.commitText("\n", 1)
  }

  override fun onMoveCursor(delta: Int) {
    if (delta == 0) return
    val keyCode = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
    repeat(kotlin.math.abs(delta)) {
      sendDownUpKeyEvents(keyCode)
    }
  }

  override fun onDoubleSpacePeriod() {
    val ic = currentInputConnection ?: return
    ic.deleteSurroundingText(1, 0)
    ic.commitText(". ", 1)
  }

  override fun onSwitchInputMethod() {
    val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
    imm.showInputMethodPicker()
  }

  override fun onOpenSettings() {
    val intent = Intent(this, MainActivity::class.java).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
    startActivity(intent)
  }

  override fun getTextBeforeCursor(): CharSequence? =
    currentInputConnection?.getTextBeforeCursor(40, 0)

  private fun resolveActionId(info: EditorInfo?): Int {
    if (info == null) return EditorInfo.IME_ACTION_NONE
    if (info.actionLabel != null && info.actionId != 0) return info.actionId
    val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
    return when (action) {
      EditorInfo.IME_ACTION_GO,
      EditorInfo.IME_ACTION_SEARCH,
      EditorInfo.IME_ACTION_SEND,
      EditorInfo.IME_ACTION_NEXT,
      EditorInfo.IME_ACTION_DONE,
      -> action
      else -> EditorInfo.IME_ACTION_NONE
    }
  }

  private fun isCapsAllowed(info: EditorInfo?): Boolean {
    if (info == null) return true
    val klass = info.inputType and InputType.TYPE_MASK_CLASS
    if (klass != InputType.TYPE_CLASS_TEXT) return false
    val variation = info.inputType and InputType.TYPE_MASK_VARIATION
    return when (variation) {
      InputType.TYPE_TEXT_VARIATION_PASSWORD,
      InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
      InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
      InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
      InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
      InputType.TYPE_TEXT_VARIATION_URI,
      -> false
      else -> true
    }
  }
}
