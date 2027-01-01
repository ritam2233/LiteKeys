package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.KeyboardThemeId
import com.example.ui.theme.LocalLiteKeysColors

@Composable
fun ThemeSwatchCard(
  theme: KeyboardThemeId,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val appColors = LocalLiteKeysColors.current
  val swatchPalette = theme.palette
  val borderColor by animateColorAsState(
    targetValue = if (isSelected) appColors.accent else appColors.appOutline,
    animationSpec = spring(),
    label = "swatch_border",
  )

  val shape = RoundedCornerShape(16.dp)
  Column(
    modifier = modifier
      .testTag("theme_card_${theme.storageKey}")
      .semantics { selected = isSelected }
      .clip(shape)
      .background(appColors.appSurfaceElevated)
      .border(
        width = if (isSelected) 2.dp else 1.dp,
        color = borderColor,
        shape = shape,
      )
      .clickable(onClick = onClick)
      .padding(10.dp),
  ) {
    // Miniature tactile keyboard preview drawn with Canvas
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(56.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(Color(swatchPalette.background)),
    ) {
      val padX = 6.dp.toPx()
      val padY = 6.dp.toPx()
      val gap = 3.dp.toPx()
      val rowCount = 3
      val usableW = size.width - padX * 2
      val usableH = size.height - padY * 2
      val rowH = (usableH - gap * (rowCount - 1)) / rowCount
      val r = CornerRadius(3.dp.toPx(), 3.dp.toPx())

      val keyColor = Color(swatchPalette.keySurface)
      val specialColor = Color(swatchPalette.specialKeySurface)
      val accentColor = Color(swatchPalette.accent)

      // Row 1: 7 letter keys
      val r1Count = 7
      val r1KeyW = (usableW - gap * (r1Count - 1)) / r1Count
      for (i in 0 until r1Count) {
        drawRoundRect(
          color = keyColor,
          topLeft = Offset(padX + i * (r1KeyW + gap), padY),
          size = Size(r1KeyW, rowH),
          cornerRadius = r,
        )
      }

      // Row 2: 6 letter keys centered slightly
      val r2Y = padY + rowH + gap
      val r2Inset = 5.dp.toPx()
      val r2Count = 6
      val r2KeyW = (usableW - r2Inset * 2 - gap * (r2Count - 1)) / r2Count
      for (i in 0 until r2Count) {
        drawRoundRect(
          color = keyColor,
          topLeft = Offset(padX + r2Inset + i * (r2KeyW + gap), r2Y),
          size = Size(r2KeyW, rowH),
          cornerRadius = r,
        )
      }

      // Row 3: ?123 + spacebar + accent Enter key
      val r3Y = r2Y + rowH + gap
      val sideW = usableW * 0.22f
      val spaceW = usableW - sideW * 2 - gap * 2
      drawRoundRect(
        color = specialColor,
        topLeft = Offset(padX, r3Y),
        size = Size(sideW, rowH),
        cornerRadius = r,
      )
      drawRoundRect(
        color = keyColor,
        topLeft = Offset(padX + sideW + gap, r3Y),
        size = Size(spaceW, rowH),
        cornerRadius = r,
      )
      drawRoundRect(
        color = accentColor,
        topLeft = Offset(padX + sideW + spaceW + gap * 2, r3Y),
        size = Size(sideW, rowH),
        cornerRadius = r,
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(Color(swatchPalette.accent)),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = theme.displayName,
          style = MaterialTheme.typography.bodyLarge,
          color = appColors.textPrimary,
        )
      }

      if (isSelected) {
        Box(
          modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(appColors.accent),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = stringResource(R.string.cd_theme_selected),
            tint = appColors.onAccent,
            modifier = Modifier.size(13.dp),
          )
        }
      }
    }
  }
}
