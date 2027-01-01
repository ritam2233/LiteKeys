package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ime.KeyboardActionListener
import com.example.ime.LiteKeysKeyboardView
import com.example.model.KeyboardSettings
import com.example.ui.SandboxState
import com.example.ui.theme.LocalLiteKeysColors

@Composable
fun LiveKeyboardPreview(
  settings: KeyboardSettings,
  sandbox: SandboxState,
  onCommitText: (String) -> Unit,
  onBackspace: () -> Unit,
  onDoubleSpacePeriod: () -> Unit,
  onMoveCursor: (Int) -> Unit,
  onClear: () -> Unit,
  onSwitchInputMethod: () -> Unit,
  getTextBeforeCursor: () -> CharSequence,
  modifier: Modifier = Modifier,
) {
  val colors = LocalLiteKeysColors.current
  val currentCommit by rememberUpdatedState(onCommitText)
  val currentBackspace by rememberUpdatedState(onBackspace)
  val currentDoubleSpace by rememberUpdatedState(onDoubleSpacePeriod)
  val currentMoveCursor by rememberUpdatedState(onMoveCursor)
  val currentSwitchIme by rememberUpdatedState(onSwitchInputMethod)
  val currentTextBefore by rememberUpdatedState(getTextBeforeCursor)

  val transition = rememberInfiniteTransition(label = "cursor_blink")
  val cursorAlpha by transition.animateFloat(
    initialValue = 1f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 520),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "cursor_alpha",
  )

  val cardShape = RoundedCornerShape(18.dp)

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(cardShape)
      .background(colors.appSurfaceElevated)
      .border(1.dp, colors.appOutline, cardShape),
  ) {
    // Live text readout bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Box(
        modifier = Modifier
          .weight(1f)
          .testTag("sandbox_text_display"),
      ) {
        if (sandbox.text.isEmpty()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .alpha(cursorAlpha)
                .size(width = 2.dp, height = 18.dp)
                .background(colors.accent),
            )
            Text(
              text = stringResource(R.string.test_field_placeholder),
              style = MaterialTheme.typography.bodyLarge,
              color = colors.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(start = 3.dp),
            )
          }
        } else {
          val safeCursor = sandbox.cursor.coerceIn(0, sandbox.text.length)
          val before = sandbox.text.substring(0, safeCursor)
          val after = sandbox.text.substring(safeCursor)
          val caretColor = colors.accent.copy(alpha = cursorAlpha)
          val annotated = buildAnnotatedString {
            append(before)
            withStyle(SpanStyle(color = caretColor)) {
              append("|")
            }
            append(after)
          }
          Text(
            text = annotated,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (sandbox.text.isNotEmpty()) {
        IconButton(
          onClick = onClear,
          modifier = Modifier.testTag("sandbox_clear_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = stringResource(R.string.cd_clear_text),
            tint = colors.textMuted,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    // Real embedded LiteKeysKeyboardView for instant tactile testing
    AndroidView(
      factory = { context ->
        LiteKeysKeyboardView(context = context, embeddedPreview = true).apply {
          listener = object : KeyboardActionListener {
            override fun onCommitText(text: String) = currentCommit(text)
            override fun onBackspace() = currentBackspace()
            override fun onEnterAction() = currentCommit("\n")
            override fun onMoveCursor(delta: Int) = currentMoveCursor(delta)
            override fun onDoubleSpacePeriod() = currentDoubleSpace()
            override fun onSwitchInputMethod() = currentSwitchIme()
            override fun onOpenSettings() = Unit
            override fun getTextBeforeCursor(): CharSequence = currentTextBefore()
          }
          applySettings(settings)
          resetForNewInput(
            imeActionId = android.view.inputmethod.EditorInfo.IME_ACTION_NONE,
            capsAllowed = true,
          )
        }
      },
      update = { view ->
        view.applySettings(settings)
        view.onSelectionUpdated()
      },
      onRelease = { view ->
        view.dismissOverlays()
      },
      modifier = Modifier
        .fillMaxWidth()
        .testTag("live_keyboard_preview"),
    )
  }
}
