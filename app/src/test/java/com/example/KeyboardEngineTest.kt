package com.example

import com.example.ime.KeySpec
import com.example.ime.KeyType
import com.example.ime.KeyboardLayouts
import com.example.ime.KeyboardPage
import com.example.ime.KeyboardStateController
import com.example.ime.ShiftState
import com.example.model.KeyboardThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardEngineTest {

  @Test
  fun shift_cyclesOneShotThenCapsLockOnDoubleTap() {
    val controller = KeyboardStateController()
    assertEquals(ShiftState.OFF, controller.shiftState)

    controller.onShiftTapped(1000L)
    assertEquals(ShiftState.ONE_SHOT, controller.shiftState)
    assertTrue(controller.isUppercase)

    controller.onShiftTapped(1200L)
    assertEquals(ShiftState.CAPS_LOCK, controller.shiftState)
    assertTrue(controller.isUppercase)

    controller.onShiftTapped(1500L)
    assertEquals(ShiftState.OFF, controller.shiftState)
    assertFalse(controller.isUppercase)
  }

  @Test
  fun oneShotShift_resetsAfterTypingLetter_capsLockStaysOn() {
    val controller = KeyboardStateController()
    controller.onShiftTapped(100L)
    assertEquals("A", controller.resolveCharacterOutput(KeySpec("a")))
    assertEquals(ShiftState.OFF, controller.shiftState)
    assertEquals("b", controller.resolveCharacterOutput(KeySpec("b")))

    controller.onShiftTapped(500L)
    controller.onShiftTapped(650L)
    assertEquals(ShiftState.CAPS_LOCK, controller.shiftState)
    assertEquals("C", controller.resolveCharacterOutput(KeySpec("c")))
    assertEquals("D", controller.resolveCharacterOutput(KeySpec("d")))
    assertEquals(ShiftState.CAPS_LOCK, controller.shiftState)
  }

  @Test
  fun autoCap_triggersOnStartAndAfterSentenceEnd() {
    assertTrue(KeyboardStateController.shouldCapitalizeAfter(""))
    assertTrue(KeyboardStateController.shouldCapitalizeAfter("Hello. "))
    assertTrue(KeyboardStateController.shouldCapitalizeAfter("Wait! "))
    assertTrue(KeyboardStateController.shouldCapitalizeAfter("Line 1\n"))
    assertFalse(KeyboardStateController.shouldCapitalizeAfter("Hello "))
    assertFalse(KeyboardStateController.shouldCapitalizeAfter("abc"))
  }

  @Test
  fun doubleTapSpace_insertsPeriodAfterWord() {
    val controller = KeyboardStateController()
    assertFalse(controller.onSpaceTapped(1000L, "Hello"))
    assertTrue(controller.onSpaceTapped(1200L, "Hello "))
    assertFalse(controller.onSpaceTapped(2000L, "Hello "))
  }

  @Test
  fun layouts_includeRequiredKeysAndOptionalNumberRow() {
    val baseRows = KeyboardLayouts.rowsFor(KeyboardPage.LETTERS, includeNumberRow = false)
    val withNumbers = KeyboardLayouts.rowsFor(KeyboardPage.LETTERS, includeNumberRow = true)
    assertEquals(4, baseRows.size)
    assertEquals(5, withNumbers.size)

    val allLetters = baseRows.flatten().filter { it.type == KeyType.CHAR }.map { it.label }.toSet()
    ('a'..'z').forEach { letter ->
      assertTrue("Missing letter $letter", letter.toString() in allLetters)
    }

    val types = baseRows.flatten().map { it.type }.toSet()
    assertTrue(KeyType.SHIFT in types)
    assertTrue(KeyType.BACKSPACE in types)
    assertTrue(KeyType.SPACE in types)
    assertTrue(KeyType.ENTER in types)
    assertTrue(KeyType.MODE_SYMBOLS in types)

    val sym1 = KeyboardLayouts.rowsFor(KeyboardPage.SYMBOLS_1, includeNumberRow = false).flatten()
    ('0'..'9').forEach { digit ->
      assertTrue("Missing digit $digit", sym1.any { it.label == digit.toString() })
    }
    assertTrue(sym1.any { it.label == "@" })

    val sym2 = KeyboardLayouts.rowsFor(KeyboardPage.SYMBOLS_2, includeNumberRow = false).flatten()
    assertTrue(sym2.any { it.label == "#" })
    assertTrue(sym2.any { it.label == "{" })
    assertTrue(sym2.any { it.label == "€" })
  }

  @Test
  fun themes_includeDarkLightOceanPurple() {
    assertEquals(
      listOf("dark", "light", "ocean", "purple"),
      KeyboardThemeId.entries.map { it.storageKey },
    )
    assertEquals(KeyboardThemeId.OCEAN, KeyboardThemeId.fromKey("ocean"))
    assertEquals(KeyboardThemeId.DARK, KeyboardThemeId.fromKey("unknown"))
  }
}
