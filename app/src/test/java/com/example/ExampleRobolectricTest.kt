package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsRepository
import com.example.ime.LiteKeysImeService
import com.example.model.KeyCornerPreset
import com.example.model.KeyboardHeightPreset
import com.example.model.KeyboardThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches LiteKeys`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("LiteKeys", context.getString(R.string.app_name))
  }

  @Test
  fun `settings repository persists all customization locally`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = SettingsRepository(context)
    repo.setTheme(KeyboardThemeId.PURPLE)
    repo.setHeightPreset(KeyboardHeightPreset.TALL)
    repo.setCornerPreset(KeyCornerPreset.ROUND)
    repo.setShowNumberRow(true)
    repo.setKeyBorders(false)
    repo.setAutoCapitalize(false)
    repo.setHapticFeedback(false)
    repo.setKeyPopupPreview(false)
    repo.setKeySound(true)
    repo.dispose()

    val reloaded = SettingsRepository(context).currentSettings()
    assertEquals(KeyboardThemeId.PURPLE, reloaded.theme)
    assertEquals(KeyboardHeightPreset.TALL, reloaded.heightPreset)
    assertEquals(KeyCornerPreset.ROUND, reloaded.cornerPreset)
    assertTrue(reloaded.showNumberRow)
    assertFalse(reloaded.keyBorders)
    assertFalse(reloaded.autoCapitalize)
    assertFalse(reloaded.hapticFeedback)
    assertFalse(reloaded.keyPopupPreview)
    assertTrue(reloaded.keySound)
  }

  @Test
  fun `manifest registers LiteKeysImeService with BIND_INPUT_METHOD`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val serviceInfo = context.packageManager.getServiceInfo(
      android.content.ComponentName(context, LiteKeysImeService::class.java),
      PackageManager.GET_META_DATA,
    )
    assertNotNull(serviceInfo)
    assertEquals("android.permission.BIND_INPUT_METHOD", serviceInfo.permission)
  }
}
