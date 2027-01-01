package com.example.ime

/**
 * Pure Kotlin state machine for keyboard page, shift/caps-lock behavior,
 * double-tap spacebar period shortcut, and auto-capitalization decisions.
 */
class KeyboardStateController {

  var page: KeyboardPage = KeyboardPage.LETTERS
    private set

  var shiftState: ShiftState = ShiftState.OFF
    private set

  private var lastShiftTapTimeMs: Long = 0L
  private var lastSpaceTapTimeMs: Long = 0L

  val isUppercase: Boolean
    get() = page == KeyboardPage.LETTERS && shiftState != ShiftState.OFF

  fun onShiftTapped(nowMs: Long) {
    if (page != KeyboardPage.LETTERS) {
      page = KeyboardPage.LETTERS
      shiftState = ShiftState.ONE_SHOT
      lastShiftTapTimeMs = nowMs
      return
    }
    val isDoubleTap = nowMs - lastShiftTapTimeMs <= DOUBLE_TAP_WINDOW_MS
    shiftState = when (shiftState) {
      ShiftState.OFF -> ShiftState.ONE_SHOT
      ShiftState.ONE_SHOT -> if (isDoubleTap) ShiftState.CAPS_LOCK else ShiftState.OFF
      ShiftState.CAPS_LOCK -> ShiftState.OFF
    }
    lastShiftTapTimeMs = if (shiftState == ShiftState.CAPS_LOCK) 0L else nowMs
  }

  fun switchToPage(newPage: KeyboardPage) {
    page = newPage
    if (newPage != KeyboardPage.LETTERS && shiftState == ShiftState.ONE_SHOT) {
      shiftState = ShiftState.OFF
    }
  }

  fun resolveCharacterOutput(key: KeySpec): String {
    val raw = key.output
    val result = if (isUppercase && raw.length == 1 && raw[0].isLetter()) {
      raw.uppercase()
    } else {
      raw
    }
    if (shiftState == ShiftState.ONE_SHOT && raw.length == 1 && raw[0].isLetter()) {
      shiftState = ShiftState.OFF
    }
    return result
  }

  fun resolveCharacterDisplay(key: KeySpec): String =
    if (isUppercase && key.label.length == 1 && key.label[0].isLetter()) {
      key.label.uppercase()
    } else {
      key.label
    }

  /**
   * Returns true if a double-tap on space should convert the preceding space into ". ".
   */
  fun onSpaceTapped(nowMs: Long, textBeforeCursor: CharSequence?): Boolean {
    val withinWindow = nowMs - lastSpaceTapTimeMs <= DOUBLE_TAP_WINDOW_MS
    lastSpaceTapTimeMs = nowMs
    if (!withinWindow || textBeforeCursor.isNullOrEmpty()) return false
    val last = textBeforeCursor.last()
    val prev = if (textBeforeCursor.length >= 2) textBeforeCursor[textBeforeCursor.length - 2] else null
    val shouldInsertPeriod = last == ' ' && prev != null && prev.isLetterOrDigit()
    if (shouldInsertPeriod) {
      lastSpaceTapTimeMs = 0L
    }
    return shouldInsertPeriod
  }

  fun applyAutoCap(
    enabled: Boolean,
    capsAllowedForField: Boolean,
    textBeforeCursor: CharSequence?,
  ) {
    if (page != KeyboardPage.LETTERS || shiftState == ShiftState.CAPS_LOCK) return
    if (!enabled || !capsAllowedForField) {
      if (shiftState == ShiftState.ONE_SHOT) shiftState = ShiftState.OFF
      return
    }
    shiftState = if (shouldCapitalizeAfter(textBeforeCursor)) {
      ShiftState.ONE_SHOT
    } else {
      ShiftState.OFF
    }
  }

  fun resetForNewInput(
    enabled: Boolean,
    capsAllowedForField: Boolean,
    textBeforeCursor: CharSequence?,
  ) {
    page = KeyboardPage.LETTERS
    lastShiftTapTimeMs = 0L
    lastSpaceTapTimeMs = 0L
    shiftState = if (enabled && capsAllowedForField && shouldCapitalizeAfter(textBeforeCursor)) {
      ShiftState.ONE_SHOT
    } else {
      ShiftState.OFF
    }
  }

  companion object {
    const val DOUBLE_TAP_WINDOW_MS = 350L

    fun shouldCapitalizeAfter(textBeforeCursor: CharSequence?): Boolean {
      if (textBeforeCursor.isNullOrEmpty()) return true
      val str = textBeforeCursor.toString()
      if (str.isBlank()) return true
      val lastChar = str.last()
      if (lastChar == '\n') return true
      if (lastChar == ' ') {
        val trimmed = str.trimEnd(' ')
        if (trimmed.isEmpty()) return true
        val endChar = trimmed.last()
        return endChar == '.' || endChar == '!' || endChar == '?' || endChar == '\n'
      }
      return false
    }
  }
}
