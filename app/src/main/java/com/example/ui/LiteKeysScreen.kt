package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.KeyCornerPreset
import com.example.model.KeyboardHeightPreset
import com.example.model.KeyboardThemeId
import com.example.ui.components.LiveKeyboardPreview
import com.example.ui.components.ThemeSwatchCard
import com.example.ui.theme.LocalLiteKeysColors
import com.example.update.ReleaseInfo
import com.example.update.UpdateCheckState

@Composable
fun LiteKeysScreen(
  uiState: LiteKeysUiState,
  onOpenImeSettings: () -> Unit,
  onShowImePicker: () -> Unit,
  onSelectTheme: (KeyboardThemeId) -> Unit,
  onSelectHeight: (KeyboardHeightPreset) -> Unit,
  onSelectCorner: (KeyCornerPreset) -> Unit,
  onToggleNumberRow: (Boolean) -> Unit,
  onToggleKeyBorders: (Boolean) -> Unit,
  onToggleAutoCap: (Boolean) -> Unit,
  onToggleHaptic: (Boolean) -> Unit,
  onTogglePopup: (Boolean) -> Unit,
  onToggleSound: (Boolean) -> Unit,
  onSandboxCommit: (String) -> Unit,
  onSandboxBackspace: () -> Unit,
  onSandboxDoubleSpace: () -> Unit,
  onSandboxMoveCursor: (Int) -> Unit,
  onSandboxClear: () -> Unit,
  getSandboxTextBeforeCursor: () -> CharSequence,
  onCheckForUpdates: () -> Unit,
  onOpenReleaseUrl: (String) -> Unit,
) {
  val colors = LocalLiteKeysColors.current
  val settings = uiState.settings

  Scaffold(
    containerColor = colors.appSurface,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        HeaderSection()

        SetupStatusCard(
          imeStatus = uiState.imeStatus,
          onOpenImeSettings = onOpenImeSettings,
          onShowImePicker = onShowImePicker,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SectionLabel(text = stringResource(R.string.section_test))
          LiveKeyboardPreview(
            settings = settings,
            sandbox = uiState.sandbox,
            onCommitText = onSandboxCommit,
            onBackspace = onSandboxBackspace,
            onDoubleSpacePeriod = onSandboxDoubleSpace,
            onMoveCursor = onSandboxMoveCursor,
            onClear = onSandboxClear,
            onSwitchInputMethod = onShowImePicker,
            getTextBeforeCursor = getSandboxTextBeforeCursor,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SectionLabel(text = stringResource(R.string.section_themes))
          ThemePickerGrid(
            selectedTheme = settings.theme,
            onSelectTheme = onSelectTheme,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SectionLabel(text = stringResource(R.string.section_layout))
          GroupedSettingsCard {
            ToggleSettingRow(
              title = stringResource(R.string.setting_number_row),
              subtitle = stringResource(R.string.setting_number_row_desc),
              checked = settings.showNumberRow,
              onCheckedChange = onToggleNumberRow,
              testTag = "toggle_number_row",
            )
            CardDivider()
            ToggleSettingRow(
              title = stringResource(R.string.setting_key_borders),
              subtitle = stringResource(R.string.setting_key_borders_desc),
              checked = settings.keyBorders,
              onCheckedChange = onToggleKeyBorders,
              testTag = "toggle_key_borders",
            )
            CardDivider()
            ToggleSettingRow(
              title = stringResource(R.string.setting_auto_cap),
              subtitle = stringResource(R.string.setting_auto_cap_desc),
              checked = settings.autoCapitalize,
              onCheckedChange = onToggleAutoCap,
              testTag = "toggle_auto_cap",
            )
            CardDivider()
            SegmentedSettingRow(
              title = stringResource(R.string.setting_height),
              options = KeyboardHeightPreset.entries,
              selectedOption = settings.heightPreset,
              labelOf = { it.label },
              keyOf = { it.storageKey },
              onSelect = onSelectHeight,
              tagPrefix = "height_option",
            )
            CardDivider()
            SegmentedSettingRow(
              title = stringResource(R.string.setting_corner_radius),
              options = KeyCornerPreset.entries,
              selectedOption = settings.cornerPreset,
              labelOf = { it.label },
              keyOf = { it.storageKey },
              onSelect = onSelectCorner,
              tagPrefix = "corner_option",
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SectionLabel(text = stringResource(R.string.section_feedback))
          GroupedSettingsCard {
            ToggleSettingRow(
              title = stringResource(R.string.setting_haptic),
              subtitle = stringResource(R.string.setting_haptic_desc),
              checked = settings.hapticFeedback,
              onCheckedChange = onToggleHaptic,
              testTag = "toggle_haptic",
            )
            CardDivider()
            ToggleSettingRow(
              title = stringResource(R.string.setting_popup),
              subtitle = stringResource(R.string.setting_popup_desc),
              checked = settings.keyPopupPreview,
              onCheckedChange = onTogglePopup,
              testTag = "toggle_popup",
            )
            CardDivider()
            ToggleSettingRow(
              title = stringResource(R.string.setting_sound),
              subtitle = stringResource(R.string.setting_sound_desc),
              checked = settings.keySound,
              onCheckedChange = onToggleSound,
              testTag = "toggle_sound",
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SectionLabel(text = stringResource(R.string.section_about))
          AboutUpdatesCard(
            versionName = uiState.versionName,
            versionCode = uiState.versionCode,
            updateState = uiState.updateState,
            onCheckForUpdates = onCheckForUpdates,
            onOpenReleaseUrl = onOpenReleaseUrl,
          )
        }

        PrivacyFooter()

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun HeaderSection() {
  val colors = LocalLiteKeysColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Image(
        painter = painterResource(R.drawable.litekeys_launcher_fg_1798786382614),
        contentDescription = stringResource(R.string.cd_app_icon),
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .border(1.dp, colors.appOutline, RoundedCornerShape(12.dp)),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.headlineMedium,
          color = colors.textPrimary,
        )
        Text(
          text = stringResource(R.string.settings_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
      }
    }

    Row(
      modifier = Modifier
        .clip(CircleShape)
        .background(colors.statusSuccessContainer)
        .padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Filled.Lock,
        contentDescription = null,
        tint = colors.statusSuccess,
        modifier = Modifier.size(12.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = stringResource(R.string.privacy_badge),
        style = MaterialTheme.typography.labelSmall,
        color = colors.statusSuccess,
      )
    }
  }
}

@Composable
private fun SetupStatusCard(
  imeStatus: ImeStatus,
  onOpenImeSettings: () -> Unit,
  onShowImePicker: () -> Unit,
) {
  val colors = LocalLiteKeysColors.current
  val shape = RoundedCornerShape(18.dp)

  if (imeStatus.isEnabled && imeStatus.isSelected) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(shape)
        .background(colors.statusSuccessContainer)
        .border(1.dp, colors.statusSuccess.copy(alpha = 0.35f), shape)
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(colors.statusSuccess),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = colors.appSurface,
            modifier = Modifier.size(18.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = stringResource(R.string.setup_active),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
          )
          Text(
            text = stringResource(R.string.setup_active_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
          )
        }
      }
      FilledTonalButton(
        onClick = onShowImePicker,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("switch_ime_button"),
        colors = ButtonDefaults.filledTonalButtonColors(
          containerColor = colors.appSurfaceElevated,
          contentColor = colors.textPrimary,
        ),
      ) {
        Text(text = stringResource(R.string.setup_switch))
      }
    }
    return
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .background(colors.appSurfaceElevated)
      .border(1.dp, colors.appOutline, shape)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = stringResource(R.string.setup_title),
      style = MaterialTheme.typography.titleMedium,
      color = colors.textPrimary,
    )

    SetupStepRow(
      stepNumber = "1",
      title = stringResource(R.string.setup_step_enable),
      subtitle = stringResource(R.string.setup_step_enable_desc),
      done = imeStatus.isEnabled,
      actionLabel = if (imeStatus.isEnabled) stringResource(R.string.setup_enabled)
      else stringResource(R.string.setup_action_enable),
      primaryAction = !imeStatus.isEnabled,
      onClick = onOpenImeSettings,
      testTag = "enable_ime_button",
    )

    HorizontalDivider(color = colors.appOutline)

    SetupStepRow(
      stepNumber = "2",
      title = stringResource(R.string.setup_step_select),
      subtitle = stringResource(R.string.setup_step_select_desc),
      done = imeStatus.isSelected,
      actionLabel = stringResource(R.string.setup_action_select),
      primaryAction = imeStatus.isEnabled && !imeStatus.isSelected,
      onClick = onShowImePicker,
      testTag = "select_ime_button",
    )
  }
}

@Composable
private fun SetupStepRow(
  stepNumber: String,
  title: String,
  subtitle: String,
  done: Boolean,
  actionLabel: String,
  primaryAction: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val colors = LocalLiteKeysColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .weight(1f)
        .padding(end = 10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(if (done) colors.statusSuccess else colors.appOutline),
        contentAlignment = Alignment.Center,
      ) {
        if (done) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = colors.appSurface,
            modifier = Modifier.size(16.dp),
          )
        } else {
          Text(
            text = stepNumber,
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary,
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyLarge,
          color = colors.textPrimary,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
      }
    }

    if (primaryAction) {
      Button(
        onClick = onClick,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag(testTag),
        colors = ButtonDefaults.buttonColors(
          containerColor = colors.accent,
          contentColor = colors.onAccent,
        ),
      ) {
        Text(text = actionLabel)
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
      }
    } else {
      FilledTonalButton(
        onClick = onClick,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag(testTag),
        colors = ButtonDefaults.filledTonalButtonColors(
          containerColor = if (done) colors.statusSuccessContainer else colors.appSurface,
          contentColor = if (done) colors.statusSuccess else colors.textPrimary,
        ),
      ) {
        Text(text = actionLabel)
      }
    }
  }
}

@Composable
private fun ThemePickerGrid(
  selectedTheme: KeyboardThemeId,
  onSelectTheme: (KeyboardThemeId) -> Unit,
) {
  val themes = KeyboardThemeId.entries
  BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
    if (maxWidth >= 520.dp) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        themes.forEach { theme ->
          ThemeSwatchCard(
            theme = theme,
            isSelected = theme == selectedTheme,
            onClick = { onSelectTheme(theme) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ThemeSwatchCard(
            theme = themes[0],
            isSelected = themes[0] == selectedTheme,
            onClick = { onSelectTheme(themes[0]) },
            modifier = Modifier.weight(1f),
          )
          ThemeSwatchCard(
            theme = themes[1],
            isSelected = themes[1] == selectedTheme,
            onClick = { onSelectTheme(themes[1]) },
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ThemeSwatchCard(
            theme = themes[2],
            isSelected = themes[2] == selectedTheme,
            onClick = { onSelectTheme(themes[2]) },
            modifier = Modifier.weight(1f),
          )
          ThemeSwatchCard(
            theme = themes[3],
            isSelected = themes[3] == selectedTheme,
            onClick = { onSelectTheme(themes[3]) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun SectionLabel(text: String) {
  val colors = LocalLiteKeysColors.current
  Text(
    text = text.uppercase(),
    style = MaterialTheme.typography.titleSmall,
    color = colors.textMuted,
    modifier = Modifier.padding(horizontal = 4.dp),
  )
}

@Composable
private fun GroupedSettingsCard(content: @Composable () -> Unit) {
  val colors = LocalLiteKeysColors.current
  val shape = RoundedCornerShape(18.dp)
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .background(colors.appSurfaceElevated)
      .border(1.dp, colors.appOutline, shape),
  ) {
    content()
  }
}

@Composable
private fun CardDivider() {
  val colors = LocalLiteKeysColors.current
  HorizontalDivider(
    color = colors.appOutline,
    modifier = Modifier.padding(horizontal = 16.dp),
  )
}

@Composable
private fun ToggleSettingRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  val colors = LocalLiteKeysColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 64.dp)
      .clickable { onCheckedChange(!checked) }
      .padding(horizontal = 16.dp, vertical = 10.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = 12.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = colors.textPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
      )
    }

    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = colors.onAccent,
        checkedTrackColor = colors.accent,
        uncheckedThumbColor = colors.textMuted,
        uncheckedTrackColor = colors.appSurface,
        uncheckedBorderColor = colors.appOutline,
      ),
    )
  }
}

@Composable
private fun <T> SegmentedSettingRow(
  title: String,
  options: List<T>,
  selectedOption: T,
  labelOf: (T) -> String,
  keyOf: (T) -> String,
  onSelect: (T) -> Unit,
  tagPrefix: String,
) {
  val colors = LocalLiteKeysColors.current
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.bodyLarge,
      color = colors.textPrimary,
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(colors.appSurface)
        .border(1.dp, colors.appOutline, RoundedCornerShape(12.dp))
        .padding(3.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      options.forEach { option ->
        val isSelected = option == selectedOption
        val pillBg by animateColorAsState(
          targetValue = if (isSelected) colors.accent else Color.Transparent,
          animationSpec = spring(),
          label = "segment_bg",
        )
        Box(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(pillBg)
            .semantics { selected = isSelected }
            .clickable { onSelect(option) }
            .testTag("${tagPrefix}_${keyOf(option)}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = labelOf(option),
            style = MaterialTheme.typography.labelLarge,
            color = if (isSelected) colors.onAccent else colors.textMuted,
          )
        }
      }
    }
  }
}

@Composable
private fun AboutUpdatesCard(
  versionName: String,
  versionCode: Int,
  updateState: UpdateCheckState,
  onCheckForUpdates: () -> Unit,
  onOpenReleaseUrl: (String) -> Unit,
) {
  val colors = LocalLiteKeysColors.current
  val shape = RoundedCornerShape(18.dp)

  val latestRelease: ReleaseInfo? = when (updateState) {
    is UpdateCheckState.UpdateAvailable -> updateState.latest
    is UpdateCheckState.UpToDate -> updateState.latest
    else -> null
  }

  val statusText = when (updateState) {
    is UpdateCheckState.Idle -> stringResource(R.string.about_not_checked)
    is UpdateCheckState.Checking -> stringResource(R.string.about_checking)
    is UpdateCheckState.UpdateAvailable -> "v${updateState.latest.versionName}"
    is UpdateCheckState.UpToDate -> "v${updateState.latest.versionName}"
    is UpdateCheckState.Unconfigured -> stringResource(R.string.about_not_checked)
    is UpdateCheckState.NoReleasesYet -> stringResource(R.string.about_not_checked)
    is UpdateCheckState.Error -> stringResource(R.string.about_not_checked)
  }

  val releaseUrlToOpen: String? = when (updateState) {
    is UpdateCheckState.UpdateAvailable -> updateState.latest.htmlUrl
    is UpdateCheckState.UpToDate -> updateState.latest.htmlUrl
    is UpdateCheckState.NoReleasesYet -> updateState.releasesUrl
    is UpdateCheckState.Error -> updateState.fallbackUrl
    else -> null
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .background(colors.appSurfaceElevated)
      .border(1.dp, colors.appOutline, shape)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Installed version & Latest release rows
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = stringResource(R.string.about_installed_version),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
        Text(
          text = "v$versionName (Build $versionCode)",
          style = MaterialTheme.typography.titleMedium,
          color = colors.textPrimary,
          modifier = Modifier.testTag("about_installed_version"),
        )
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = stringResource(R.string.about_latest_version),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
        Text(
          text = statusText,
          style = MaterialTheme.typography.titleMedium,
          color = when (updateState) {
            is UpdateCheckState.UpdateAvailable -> colors.accent
            is UpdateCheckState.UpToDate -> colors.statusSuccess
            else -> colors.textPrimary
          },
          modifier = Modifier.testTag("about_latest_version"),
        )
      }
    }

    // Status pill / feedback message
    when (updateState) {
      is UpdateCheckState.UpdateAvailable -> {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.accent.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = stringResource(R.string.about_update_available),
            style = MaterialTheme.typography.labelLarge,
            color = colors.accent,
          )
          if (updateState.latest.isPrerelease) {
            Text(
              text = stringResource(R.string.about_prerelease_badge),
              style = MaterialTheme.typography.labelSmall,
              color = colors.textMuted,
            )
          }
        }
      }

      is UpdateCheckState.UpToDate -> {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.statusSuccessContainer)
            .padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = colors.statusSuccess,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = stringResource(R.string.about_up_to_date),
            style = MaterialTheme.typography.labelLarge,
            color = colors.statusSuccess,
          )
        }
      }

      is UpdateCheckState.Unconfigured -> {
        Text(
          text = stringResource(R.string.about_unconfigured),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
      }

      is UpdateCheckState.NoReleasesYet -> {
        Text(
          text = stringResource(R.string.about_no_releases),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
      }

      is UpdateCheckState.Error -> {
        Text(
          text = updateState.message,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
        )
      }

      else -> Unit
    }

    // Release notes box when available
    if (latestRelease != null) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(colors.appSurface)
          .border(1.dp, colors.appOutline, RoundedCornerShape(12.dp))
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = buildString {
            append(stringResource(R.string.about_release_notes))
            if (latestRelease.publishedAt.isNotEmpty()) {
              append(" · ${latestRelease.publishedAt}")
            }
          },
          style = MaterialTheme.typography.labelLarge,
          color = colors.textPrimary,
        )
        Text(
          text = latestRelease.releaseNotes,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textMuted,
          modifier = Modifier.testTag("about_release_notes"),
        )
      }
    }

    // Action buttons: Check for Updates & Open Release Page
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = onCheckForUpdates,
        enabled = updateState !is UpdateCheckState.Checking,
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .testTag("check_updates_button"),
        colors = ButtonDefaults.buttonColors(
          containerColor = colors.accent,
          contentColor = colors.onAccent,
        ),
      ) {
        if (updateState is UpdateCheckState.Checking) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = colors.onAccent,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = stringResource(R.string.about_checking))
        } else {
          Text(text = stringResource(R.string.about_check_updates))
        }
      }

      if (releaseUrlToOpen != null) {
        OutlinedButton(
          onClick = { onOpenReleaseUrl(releaseUrlToOpen) },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("open_release_button"),
        ) {
          Text(text = stringResource(R.string.about_open_release))
        }
      }
    }

    Text(
      text = stringResource(R.string.about_manual_notice),
      style = MaterialTheme.typography.labelSmall,
      color = colors.textMuted,
    )
  }
}

@Composable
private fun PrivacyFooter() {
  val colors = LocalLiteKeysColors.current
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(colors.appSurfaceElevated.copy(alpha = 0.65f))
      .border(1.dp, colors.appOutline, RoundedCornerShape(16.dp))
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text = stringResource(R.string.section_privacy),
      style = MaterialTheme.typography.titleMedium,
      color = colors.textPrimary,
    )
    Text(
      text = stringResource(R.string.privacy_footer),
      style = MaterialTheme.typography.bodyMedium,
      color = colors.textMuted,
    )
  }
}
