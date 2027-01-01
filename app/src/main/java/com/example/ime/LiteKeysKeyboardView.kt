package com.example.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.PopupWindow
import android.widget.TextView
import com.example.model.KeyboardSettings
import kotlin.math.abs

interface KeyboardActionListener {
  fun onCommitText(text: String)
  fun onBackspace()
  fun onEnterAction()
  fun onMoveCursor(delta: Int)
  fun onDoubleSpacePeriod()
  fun onSwitchInputMethod()
  fun onOpenSettings()
  fun getTextBeforeCursor(): CharSequence?
}

/**
 * Lightweight Canvas-rendered native Android keyboard view.
 * Shared between LiteKeysImeService (real system-wide typing) and
 * the interactive live preview inside MainActivity.
 */
class LiteKeysKeyboardView(
  context: Context,
  private val embeddedPreview: Boolean = false,
) : View(context) {

  private data class KeyBox(
    val spec: KeySpec,
    val drawRect: RectF,
    val touchRect: RectF,
  )

  var listener: KeyboardActionListener? = null
  var imeAction: Int = EditorInfo.IME_ACTION_UNSPECIFIED
    set(value) {
      field = value
      invalidate()
    }
  var capsAllowedForField: Boolean = true

  private var settings: KeyboardSettings = KeyboardSettings()
  private val state = KeyboardStateController()
  private var keyBoxes: List<KeyBox> = emptyList()

  // Active multi-touch tracking keyed by pointerId
  private val pressedKeys = LinkedHashMap<Int, KeyBox>()

  // Gesture state for backspace repeat, long-press globe, and spacebar cursor drag
  private val mainHandler = Handler(Looper.getMainLooper())
  private var backspacePointerId: Int = MotionEvent.INVALID_POINTER_ID
  private var isBackspaceRepeating = false
  private val backspaceRepeatRunnable = object : Runnable {
    override fun run() {
      if (backspacePointerId == MotionEvent.INVALID_POINTER_ID) return
      isBackspaceRepeating = true
      performKeyFeedback(playHaptic = true, playSound = false)
      listener?.onBackspace()
      syncAutoCap()
      mainHandler.postDelayed(this, BACKSPACE_REPEAT_MS)
    }
  }

  private var globePointerId: Int = MotionEvent.INVALID_POINTER_ID
  private var globeLongPressed = false
  private val globeLongPressRunnable = Runnable {
    if (globePointerId != MotionEvent.INVALID_POINTER_ID) {
      globeLongPressed = true
      performKeyFeedback(playHaptic = true, playSound = false)
      listener?.onOpenSettings()
    }
  }

  private var spacePointerId: Int = MotionEvent.INVALID_POINTER_ID
  private var spaceDragStartX = 0f
  private var spaceDragAccumX = 0f
  private var isSpaceDragging = false

  // Optional bottom navigation bar inset (applied only in IME mode)
  private var bottomInsetPx = 0

  // Audio feedback
  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

  // Pre-allocated Paints & Paths for zero-allocation drawing
  private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val keyFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val keyShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val keyBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
  }
  private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
  }
  private val subLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
  }
  private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    strokeCap = Paint.Cap.ROUND
    strokeJoin = Paint.Join.ROUND
  }
  private val iconPath = Path()
  private val windowLocation = IntArray(2)

  // Floating key-preview bubble
  private val popupTextView = TextView(context).apply {
    gravity = Gravity.CENTER
    setTypeface(Typeface.SANS_SERIF, Typeface.BOLD)
  }
  private val popupBackground = GradientDrawable()
  private val popupWindow = PopupWindow(popupTextView, 0, 0, false).apply {
    isTouchable = false
    isClippingEnabled = false
    animationStyle = 0
  }

  private val density = resources.displayMetrics.density
  private val keyGapX = 5f * density
  private val keyGapY = 8f * density
  private val sidePad = 4f * density
  private val topPad = 8f * density
  private val bottomPad = 8f * density
  private val shadowOffsetPx = 1.6f * density
  private val borderWidthPx = 0.9f * density
  private val spaceDragThresholdPx = 14f * density
  private val spaceDragStepPx = 16f * density

  init {
    isClickable = true
    isFocusable = false
    isHapticFeedbackEnabled = true
  }

  fun applySettings(newSettings: KeyboardSettings) {
    val heightChanged = settings.heightPreset != newSettings.heightPreset
    val numberRowChanged = settings.showNumberRow != newSettings.showNumberRow
    settings = newSettings
    if (heightChanged || numberRowChanged) {
      requestLayout()
      rebuildKeyBoxes(width, height)
    }
    if (!newSettings.keyPopupPreview) {
      dismissPopup()
    }
    invalidate()
  }

  fun setBottomInset(insetPx: Int) {
    val target = if (embeddedPreview) 0 else insetPx.coerceAtLeast(0)
    if (bottomInsetPx != target) {
      bottomInsetPx = target
      requestLayout()
      rebuildKeyBoxes(width, height)
      invalidate()
    }
  }

  fun resetForNewInput(imeActionId: Int, capsAllowed: Boolean) {
    imeAction = imeActionId
    capsAllowedForField = capsAllowed
    cancelAllPointers()
    state.resetForNewInput(
      enabled = settings.autoCapitalize,
      capsAllowedForField = capsAllowed,
      textBeforeCursor = listener?.getTextBeforeCursor(),
    )
    rebuildKeyBoxes(width, height)
    invalidate()
  }

  fun onSelectionUpdated() {
    syncAutoCap()
    invalidate()
  }

  fun dismissOverlays() {
    cancelAllPointers()
    dismissPopup()
  }

  override fun onDetachedFromWindow() {
    cancelAllPointers()
    dismissPopup()
    super.onDetachedFromWindow()
  }

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    val desiredWidth = MeasureSpec.getSize(widthMeasureSpec)
    val rowCount = KeyboardLayouts.rowsFor(state.page, settings.showNumberRow).size
    val scale = if (embeddedPreview) 0.86f else 1f
    val rowH = settings.heightPreset.rowHeightDp * density * scale
    val desiredHeight = (topPad + bottomPad + rowCount * rowH + bottomInsetPx).toInt()
    val resolvedHeight = resolveSize(desiredHeight, heightMeasureSpec)
    setMeasuredDimension(desiredWidth, resolvedHeight)
  }

  override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
    super.onSizeChanged(w, h, oldw, oldh)
    rebuildKeyBoxes(w, h)
  }

  private fun rebuildKeyBoxes(totalW: Int, totalH: Int) {
    if (totalW <= 0 || totalH <= 0) {
      keyBoxes = emptyList()
      return
    }
    val rows = KeyboardLayouts.rowsFor(state.page, settings.showNumberRow)
    val contentH = (totalH - topPad - bottomPad - bottomInsetPx).coerceAtLeast(1f)
    val rowHeight = contentH / rows.size
    val built = ArrayList<KeyBox>(42)

    rows.forEachIndexed { rowIdx, row ->
      val extraInset = totalW * KeyboardLayouts.rowHorizontalInsetFraction(
        page = state.page,
        rowIndex = rowIdx,
        includeNumberRow = settings.showNumberRow,
      )
      val rowLeft = sidePad + extraInset
      val rowWidth = (totalW - 2 * sidePad - 2 * extraInset).coerceAtLeast(1f)
      val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()

      var cursorX = rowLeft
      val rowTop = topPad + rowIdx * rowHeight
      val rowBottom = rowTop + rowHeight

      row.forEachIndexed { colIdx, keySpec ->
        val slotW = rowWidth * (keySpec.weight / totalWeight)
        val drawLeft = cursorX + keyGapX * 0.5f
        val drawRight = cursorX + slotW - keyGapX * 0.5f
        val drawTop = rowTop + keyGapY * 0.5f
        val drawBottom = rowBottom - keyGapY * 0.5f

        // Expand edge keys' touch rects to screen edges so thumb taps never miss.
        val touchLeft = if (colIdx == 0) 0f else cursorX
        val touchRight = if (colIdx == row.lastIndex) totalW.toFloat() else cursorX + slotW

        built.add(
          KeyBox(
            spec = keySpec,
            drawRect = RectF(drawLeft, drawTop, drawRight, drawBottom),
            touchRect = RectF(touchLeft, rowTop, touchRight, rowBottom),
          ),
        )
        cursorX += slotW
      }
    }
    keyBoxes = built
  }

  override fun onDraw(canvas: Canvas) {
    val palette = settings.theme.palette
    bgPaint.color = palette.background
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    val radiusPx = settings.cornerPreset.radiusDp * density
    val pressedSet = pressedKeys.values.toSet()

    keyBorderPaint.strokeWidth = borderWidthPx
    keyBorderPaint.color = palette.keyBorder

    for (box in keyBoxes) {
      val spec = box.spec
      val rect = box.drawRect
      val isPressed = box in pressedSet
      val isEnter = spec.type == KeyType.ENTER
      val isShiftActive = spec.type == KeyType.SHIFT && state.shiftState != ShiftState.OFF

      val fillColor = when {
        isEnter -> if (isPressed) palette.accentPressed else palette.accent
        isShiftActive -> if (isPressed) palette.accentPressed else palette.accent
        spec.isSecondaryStyle -> if (isPressed) palette.specialKeyPressed else palette.specialKeySurface
        else -> if (isPressed) palette.keySurfacePressed else palette.keySurface
      }

      if (settings.keyBorders && !isPressed) {
        keyShadowPaint.color = palette.keyShadow
        canvas.drawRoundRect(
          rect.left,
          rect.top + shadowOffsetPx,
          rect.right,
          rect.bottom + shadowOffsetPx,
          radiusPx,
          radiusPx,
          keyShadowPaint,
        )
      }

      keyFillPaint.color = fillColor
      canvas.drawRoundRect(rect, radiusPx, radiusPx, keyFillPaint)

      if (settings.keyBorders && !isEnter && !isShiftActive) {
        canvas.drawRoundRect(rect, radiusPx, radiusPx, keyBorderPaint)
      }

      val centerX = rect.centerX()
      val centerY = rect.centerY()

      when (spec.type) {
        KeyType.SHIFT -> drawShiftIcon(
          canvas = canvas,
          cx = centerX,
          cy = centerY,
          color = if (isShiftActive) palette.onAccent else palette.keyText,
          filled = state.shiftState != ShiftState.OFF,
          capsLock = state.shiftState == ShiftState.CAPS_LOCK,
        )

        KeyType.BACKSPACE -> drawBackspaceIcon(
          canvas = canvas,
          cx = centerX,
          cy = centerY,
          color = palette.keyText,
        )

        KeyType.GLOBE -> drawGlobeIcon(
          canvas = canvas,
          cx = centerX,
          cy = centerY,
          color = palette.keyTextMuted,
        )

        KeyType.ENTER -> drawEnterKey(
          canvas = canvas,
          cx = centerX,
          cy = centerY,
          color = palette.onAccent,
        )

        KeyType.SPACE -> {
          val text = if (isSpaceDragging) "‹  move cursor  ›" else "LiteKeys"
          subLabelPaint.color = palette.keyTextMuted
          subLabelPaint.alpha = if (isSpaceDragging) 230 else 115
          subLabelPaint.textSize = (if (embeddedPreview) 10.5f else 11.5f) * density
          val baseline = centerY - (subLabelPaint.descent() + subLabelPaint.ascent()) / 2f
          canvas.drawText(text, centerX, baseline, subLabelPaint)
          subLabelPaint.alpha = 255
        }

        KeyType.MODE_SYMBOLS,
        KeyType.MODE_SYMBOLS_MORE,
        KeyType.MODE_LETTERS,
        -> {
          labelPaint.color = palette.keyText
          labelPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
          labelPaint.textSize = (if (embeddedPreview) 12.5f else 14f) * density
          val baseline = centerY - (labelPaint.descent() + labelPaint.ascent()) / 2f
          canvas.drawText(spec.label, centerX, baseline, labelPaint)
        }

        KeyType.CHAR -> {
          val display = state.resolveCharacterDisplay(spec)
          labelPaint.color = palette.keyText
          labelPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
          val baseSp = if (spec.label == "," || spec.label == ".") 21f else 20f
          labelPaint.textSize = (if (embeddedPreview) baseSp * 0.86f else baseSp) * density
          val baseline = centerY - (labelPaint.descent() + labelPaint.ascent()) / 2f
          canvas.drawText(display, centerX, baseline, labelPaint)
        }
      }
    }
  }

  private fun drawShiftIcon(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    color: Int,
    filled: Boolean,
    capsLock: Boolean,
  ) {
    val s = (if (embeddedPreview) 7.5f else 9f) * density
    val yOffset = if (capsLock) -1.5f * density else 0f
    iconPath.reset()
    iconPath.moveTo(cx, cy - s + yOffset)
    iconPath.lineTo(cx + s, cy + 0.5f * density + yOffset)
    iconPath.lineTo(cx + s * 0.44f, cy + 0.5f * density + yOffset)
    iconPath.lineTo(cx + s * 0.44f, cy + s * 0.78f + yOffset)
    iconPath.lineTo(cx - s * 0.44f, cy + s * 0.78f + yOffset)
    iconPath.lineTo(cx - s * 0.44f, cy + 0.5f * density + yOffset)
    iconPath.lineTo(cx - s, cy + 0.5f * density + yOffset)
    iconPath.close()

    iconPaint.color = color
    iconPaint.strokeWidth = 1.8f * density
    iconPaint.style = if (filled) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE
    canvas.drawPath(iconPath, iconPaint)

    if (capsLock) {
      val barY = cy + s * 1.18f + yOffset
      canvas.drawLine(cx - s * 0.55f, barY, cx + s * 0.55f, barY, iconPaint)
    }
  }

  private fun drawBackspaceIcon(canvas: Canvas, cx: Float, cy: Float, color: Int) {
    val w = (if (embeddedPreview) 9.5f else 11.2f) * density
    val h = (if (embeddedPreview) 6.2f else 7.2f) * density
    iconPath.reset()
    iconPath.moveTo(cx - w, cy)
    iconPath.lineTo(cx - w * 0.42f, cy - h)
    iconPath.lineTo(cx + w, cy - h)
    iconPath.lineTo(cx + w, cy + h)
    iconPath.lineTo(cx - w * 0.42f, cy + h)
    iconPath.close()

    iconPaint.color = color
    iconPaint.style = Paint.Style.STROKE
    iconPaint.strokeWidth = 1.75f * density
    canvas.drawPath(iconPath, iconPaint)

    val xCenter = cx + w * 0.25f
    val xSize = h * 0.45f
    canvas.drawLine(xCenter - xSize, cy - xSize, xCenter + xSize, cy + xSize, iconPaint)
    canvas.drawLine(xCenter + xSize, cy - xSize, xCenter - xSize, cy + xSize, iconPaint)
  }

  private fun drawGlobeIcon(canvas: Canvas, cx: Float, cy: Float, color: Int) {
    val r = (if (embeddedPreview) 7.5f else 9f) * density
    iconPaint.color = color
    iconPaint.style = Paint.Style.STROKE
    iconPaint.strokeWidth = 1.55f * density
    canvas.drawCircle(cx, cy, r, iconPaint)
    canvas.drawOval(cx - r * 0.46f, cy - r, cx + r * 0.46f, cy + r, iconPaint)
    canvas.drawLine(cx - r, cy, cx + r, cy, iconPaint)
  }

  private fun drawEnterKey(canvas: Canvas, cx: Float, cy: Float, color: Int) {
    val r = (if (embeddedPreview) 7.5f else 8.8f) * density
    iconPaint.color = color
    iconPaint.style = Paint.Style.STROKE
    iconPaint.strokeWidth = 2.0f * density
    iconPath.reset()

    when (imeAction) {
      EditorInfo.IME_ACTION_SEARCH -> {
        val circleR = r * 0.62f
        canvas.drawCircle(cx - r * 0.18f, cy - r * 0.18f, circleR, iconPaint)
        canvas.drawLine(
          cx + r * 0.28f,
          cy + r * 0.28f,
          cx + r * 0.85f,
          cy + r * 0.85f,
          iconPaint,
        )
      }

      EditorInfo.IME_ACTION_DONE -> {
        iconPath.moveTo(cx - r * 0.78f, cy + r * 0.05f)
        iconPath.lineTo(cx - r * 0.2f, cy + r * 0.62f)
        iconPath.lineTo(cx + r * 0.85f, cy - r * 0.55f)
        canvas.drawPath(iconPath, iconPaint)
      }

      EditorInfo.IME_ACTION_SEND -> {
        iconPaint.style = Paint.Style.FILL_AND_STROKE
        iconPath.moveTo(cx - r * 0.8f, cy - r * 0.68f)
        iconPath.lineTo(cx + r * 0.9f, cy)
        iconPath.lineTo(cx - r * 0.8f, cy + r * 0.68f)
        iconPath.lineTo(cx - r * 0.42f, cy)
        iconPath.close()
        canvas.drawPath(iconPath, iconPaint)
      }

      EditorInfo.IME_ACTION_GO,
      EditorInfo.IME_ACTION_NEXT,
      -> {
        canvas.drawLine(cx - r * 0.82f, cy, cx + r * 0.75f, cy, iconPaint)
        iconPath.moveTo(cx + r * 0.18f, cy - r * 0.58f)
        iconPath.lineTo(cx + r * 0.78f, cy)
        iconPath.lineTo(cx + r * 0.18f, cy + r * 0.58f)
        canvas.drawPath(iconPath, iconPaint)
      }

      else -> {
        // Classic return arrow
        iconPath.moveTo(cx + r * 0.82f, cy - r * 0.52f)
        iconPath.lineTo(cx + r * 0.82f, cy + r * 0.22f)
        iconPath.lineTo(cx - r * 0.76f, cy + r * 0.22f)
        canvas.drawPath(iconPath, iconPaint)
        iconPath.reset()
        iconPath.moveTo(cx - r * 0.26f, cy - r * 0.28f)
        iconPath.lineTo(cx - r * 0.8f, cy + r * 0.22f)
        iconPath.lineTo(cx - r * 0.26f, cy + r * 0.72f)
        canvas.drawPath(iconPath, iconPaint)
      }
    }
  }

  override fun onTouchEvent(event: MotionEvent): Boolean {
    val actionIndex = event.actionIndex
    val pointerId = event.getPointerId(actionIndex)

    when (event.actionMasked) {
      MotionEvent.ACTION_DOWN,
      MotionEvent.ACTION_POINTER_DOWN,
      -> {
        val x = event.getX(actionIndex)
        val y = event.getY(actionIndex)
        val hit = findKeyAt(x, y) ?: return true
        pressedKeys[pointerId] = hit
        handleKeyDown(pointerId, hit, x)
        invalidate()
      }

      MotionEvent.ACTION_MOVE -> {
        for (i in 0 until event.pointerCount) {
          val pid = event.getPointerId(i)
          val x = event.getX(i)
          val y = event.getY(i)

          if (pid == spacePointerId) {
            val deltaFromStart = x - spaceDragStartX
            if (!isSpaceDragging && abs(deltaFromStart) > spaceDragThresholdPx) {
              isSpaceDragging = true
              spaceDragAccumX = x
            }
            if (isSpaceDragging) {
              val dx = x - spaceDragAccumX
              val steps = (dx / spaceDragStepPx).toInt()
              if (steps != 0) {
                listener?.onMoveCursor(steps)
                performKeyFeedback(playHaptic = true, playSound = false)
                spaceDragAccumX += steps * spaceDragStepPx
              }
              invalidate()
            }
            continue
          }

          if (pid == backspacePointerId || pid == globePointerId) continue

          val newHit = findKeyAt(x, y)
          val prevHit = pressedKeys[pid]
          if (newHit != null && newHit != prevHit) {
            pressedKeys[pid] = newHit
            if (newHit.spec.type == KeyType.CHAR) {
              showPopupFor(newHit)
            } else {
              dismissPopup()
            }
            invalidate()
          }
        }
      }

      MotionEvent.ACTION_UP,
      MotionEvent.ACTION_POINTER_UP,
      -> {
        val hit = pressedKeys.remove(pointerId)
        if (hit != null) {
          handleKeyUp(pointerId, hit)
        }
        if (pressedKeys.isEmpty()) {
          dismissPopup()
        }
        invalidate()
      }

      MotionEvent.ACTION_CANCEL -> {
        cancelAllPointers()
        dismissPopup()
        invalidate()
      }
    }
    return true
  }

  private fun handleKeyDown(pointerId: Int, box: KeyBox, x: Float) {
    val spec = box.spec
    performKeyFeedback(
      playHaptic = settings.hapticFeedback,
      playSound = settings.keySound,
    )

    when (spec.type) {
      KeyType.CHAR -> showPopupFor(box)

      KeyType.BACKSPACE -> {
        backspacePointerId = pointerId
        isBackspaceRepeating = false
        listener?.onBackspace()
        syncAutoCap()
        mainHandler.postDelayed(backspaceRepeatRunnable, BACKSPACE_INITIAL_DELAY_MS)
      }

      KeyType.GLOBE -> {
        globePointerId = pointerId
        globeLongPressed = false
        mainHandler.postDelayed(globeLongPressRunnable, GLOBE_LONG_PRESS_MS)
      }

      KeyType.SPACE -> {
        spacePointerId = pointerId
        spaceDragStartX = x
        spaceDragAccumX = x
        isSpaceDragging = false
      }

      else -> Unit
    }
  }

  private fun handleKeyUp(pointerId: Int, box: KeyBox) {
    val spec = box.spec
    val now = System.currentTimeMillis()

    when (spec.type) {
      KeyType.CHAR -> {
        val text = state.resolveCharacterOutput(spec)
        listener?.onCommitText(text)
        syncAutoCap()
      }

      KeyType.SHIFT -> {
        state.onShiftTapped(now)
      }

      KeyType.BACKSPACE -> {
        if (pointerId == backspacePointerId) {
          mainHandler.removeCallbacks(backspaceRepeatRunnable)
          backspacePointerId = MotionEvent.INVALID_POINTER_ID
          isBackspaceRepeating = false
        }
      }

      KeyType.MODE_SYMBOLS -> {
        val changed = state.page != KeyboardPage.SYMBOLS_1
        state.switchToPage(KeyboardPage.SYMBOLS_1)
        if (changed) {
          requestLayout()
          rebuildKeyBoxes(width, height)
        }
      }

      KeyType.MODE_SYMBOLS_MORE -> {
        state.switchToPage(KeyboardPage.SYMBOLS_2)
        rebuildKeyBoxes(width, height)
      }

      KeyType.MODE_LETTERS -> {
        val changed = state.page != KeyboardPage.LETTERS
        state.switchToPage(KeyboardPage.LETTERS)
        if (changed) {
          requestLayout()
          rebuildKeyBoxes(width, height)
        }
        syncAutoCap()
      }

      KeyType.SPACE -> {
        if (pointerId == spacePointerId) {
          val wasDragging = isSpaceDragging
          spacePointerId = MotionEvent.INVALID_POINTER_ID
          isSpaceDragging = false
          if (!wasDragging) {
            if (state.onSpaceTapped(now, listener?.getTextBeforeCursor())) {
              listener?.onDoubleSpacePeriod()
            } else {
              listener?.onCommitText(" ")
            }
            syncAutoCap()
          }
        }
      }

      KeyType.ENTER -> {
        listener?.onEnterAction()
        syncAutoCap()
      }

      KeyType.GLOBE -> {
        if (pointerId == globePointerId) {
          mainHandler.removeCallbacks(globeLongPressRunnable)
          globePointerId = MotionEvent.INVALID_POINTER_ID
          if (!globeLongPressed) {
            listener?.onSwitchInputMethod()
          }
          globeLongPressed = false
        }
      }
    }
  }

  private fun cancelAllPointers() {
    mainHandler.removeCallbacks(backspaceRepeatRunnable)
    mainHandler.removeCallbacks(globeLongPressRunnable)
    backspacePointerId = MotionEvent.INVALID_POINTER_ID
    globePointerId = MotionEvent.INVALID_POINTER_ID
    spacePointerId = MotionEvent.INVALID_POINTER_ID
    isSpaceDragging = false
    isBackspaceRepeating = false
    globeLongPressed = false
    pressedKeys.clear()
  }

  private fun syncAutoCap() {
    state.applyAutoCap(
      enabled = settings.autoCapitalize,
      capsAllowedForField = capsAllowedForField,
      textBeforeCursor = listener?.getTextBeforeCursor(),
    )
  }

  private fun findKeyAt(x: Float, y: Float): KeyBox? =
    keyBoxes.firstOrNull { it.touchRect.contains(x, y) }

  private fun performKeyFeedback(playHaptic: Boolean, playSound: Boolean) {
    if (playHaptic) {
      performHapticFeedback(
        HapticFeedbackConstants.KEYBOARD_TAP,
        HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING,
      )
    }
    if (playSound) {
      audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.5f)
    }
  }

  private fun showPopupFor(box: KeyBox) {
    if (!settings.keyPopupPreview || !isAttachedToWindow || windowToken == null) return
    val spec = box.spec
    if (spec.type != KeyType.CHAR) return

    val palette = settings.theme.palette
    val display = state.resolveCharacterDisplay(spec)
    val popW = (box.drawRect.width() * 1.28f).toInt().coerceAtLeast((44 * density).toInt())
    val popH = (56 * density).toInt()

    popupBackground.setColor(palette.popupBackground)
    popupBackground.cornerRadius = (settings.cornerPreset.radiusDp + 4f) * density
    popupBackground.setStroke((1f * density).toInt(), palette.accent)

    popupTextView.background = popupBackground
    popupTextView.text = display
    popupTextView.setTextColor(palette.popupText)
    popupTextView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)

    getLocationInWindow(windowLocation)
    val x = (windowLocation[0] + box.drawRect.centerX() - popW / 2f).toInt()
    val y = (windowLocation[1] + box.drawRect.top - popH - 6f * density).toInt()

    try {
      if (popupWindow.isShowing) {
        popupWindow.update(x, y, popW, popH)
      } else {
        popupWindow.width = popW
        popupWindow.height = popH
        popupWindow.showAtLocation(this, Gravity.NO_GRAVITY, x, y)
      }
    } catch (_: RuntimeException) {
      // Window token may become invalid during rapid IME transitions.
    }
  }

  private fun dismissPopup() {
    try {
      if (popupWindow.isShowing) {
        popupWindow.dismiss()
      }
    } catch (_: RuntimeException) {
      // Safely ignore if window already detached.
    }
  }

  companion object {
    private const val BACKSPACE_INITIAL_DELAY_MS = 420L
    private const val BACKSPACE_REPEAT_MS = 55L
    private const val GLOBE_LONG_PRESS_MS = 480L
  }
}
