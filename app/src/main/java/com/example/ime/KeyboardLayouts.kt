package com.example.ime

enum class KeyboardPage {
  LETTERS,
  SYMBOLS_1,
  SYMBOLS_2,
}

enum class ShiftState {
  OFF,
  ONE_SHOT,
  CAPS_LOCK,
}

enum class KeyType {
  CHAR,
  SHIFT,
  BACKSPACE,
  MODE_SYMBOLS,
  MODE_SYMBOLS_MORE,
  MODE_LETTERS,
  SPACE,
  ENTER,
  GLOBE,
}

data class KeySpec(
  val label: String,
  val output: String = label,
  val type: KeyType = KeyType.CHAR,
  val weight: Float = 1f,
  val horizontalPaddingDp: Float = 0f,
  val isSecondaryStyle: Boolean = false,
)

object KeyboardLayouts {

  private val numberRow: List<KeySpec> =
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { KeySpec(label = it) }

  private val qwertyRow1: List<KeySpec> =
    listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map { KeySpec(label = it) }

  private val qwertyRow2: List<KeySpec> =
    listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").mapIndexed { index, ch ->
      KeySpec(
        label = ch,
        horizontalPaddingDp = if (index == 0 || index == 8) 0f else 0f,
      )
    }

  private val qwertyRow3: List<KeySpec> = buildList {
    add(KeySpec(label = "", type = KeyType.SHIFT, weight = 1.48f, isSecondaryStyle = true))
    listOf("z", "x", "c", "v", "b", "n", "m").forEach { add(KeySpec(label = it, weight = 1f)) }
    add(KeySpec(label = "", type = KeyType.BACKSPACE, weight = 1.48f, isSecondaryStyle = true))
  }

  private val lettersBottomRow: List<KeySpec> = listOf(
    KeySpec(label = "?123", type = KeyType.MODE_SYMBOLS, weight = 1.5f, isSecondaryStyle = true),
    KeySpec(label = ",", output = ",", type = KeyType.CHAR, weight = 0.95f, isSecondaryStyle = true),
    KeySpec(label = "", type = KeyType.GLOBE, weight = 1.0f, isSecondaryStyle = true),
    KeySpec(label = "English", output = " ", type = KeyType.SPACE, weight = 4.2f),
    KeySpec(label = ".", output = ".", type = KeyType.CHAR, weight = 0.95f, isSecondaryStyle = true),
    KeySpec(label = "", type = KeyType.ENTER, weight = 1.5f),
  )

  private val symbols1Row1: List<KeySpec> = numberRow

  private val symbols1Row2: List<KeySpec> =
    listOf("-", "/", ":", ";", "(", ")", "$", "&", "@", "\"").map { KeySpec(label = it) }

  private val symbols1Row3: List<KeySpec> = buildList {
    add(
      KeySpec(
        label = "=\\<",
        type = KeyType.MODE_SYMBOLS_MORE,
        weight = 1.48f,
        isSecondaryStyle = true,
      ),
    )
    listOf(".", ",", "?", "!", "'", "_", "+").forEach { add(KeySpec(label = it, weight = 1f)) }
    add(KeySpec(label = "", type = KeyType.BACKSPACE, weight = 1.48f, isSecondaryStyle = true))
  }

  private val symbolsBottomRow: List<KeySpec> = listOf(
    KeySpec(label = "ABC", type = KeyType.MODE_LETTERS, weight = 1.5f, isSecondaryStyle = true),
    KeySpec(label = ",", output = ",", type = KeyType.CHAR, weight = 0.95f, isSecondaryStyle = true),
    KeySpec(label = "", type = KeyType.GLOBE, weight = 1.0f, isSecondaryStyle = true),
    KeySpec(label = " ", output = " ", type = KeyType.SPACE, weight = 4.2f),
    KeySpec(label = ".", output = ".", type = KeyType.CHAR, weight = 0.95f, isSecondaryStyle = true),
    KeySpec(label = "", type = KeyType.ENTER, weight = 1.5f),
  )

  private val symbols2Row1: List<KeySpec> =
    listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "=").map { KeySpec(label = it) }

  private val symbols2Row2: List<KeySpec> =
    listOf("_", "\\", "|", "~", "<", ">", "€", "£", "¥", "•").map { KeySpec(label = it) }

  private val symbols2Row3: List<KeySpec> = buildList {
    add(
      KeySpec(
        label = "?123",
        type = KeyType.MODE_SYMBOLS,
        weight = 1.48f,
        isSecondaryStyle = true,
      ),
    )
    listOf(".", ",", "?", "!", "'", "`", "~").forEach { add(KeySpec(label = it, weight = 1f)) }
    add(KeySpec(label = "", type = KeyType.BACKSPACE, weight = 1.48f, isSecondaryStyle = true))
  }

  fun rowsFor(page: KeyboardPage, includeNumberRow: Boolean): List<List<KeySpec>> =
    when (page) {
      KeyboardPage.LETTERS -> buildList {
        if (includeNumberRow) add(numberRow)
        add(qwertyRow1)
        add(qwertyRow2)
        add(qwertyRow3)
        add(lettersBottomRow)
      }
      KeyboardPage.SYMBOLS_1 -> listOf(
        symbols1Row1,
        symbols1Row2,
        symbols1Row3,
        symbolsBottomRow,
      )
      KeyboardPage.SYMBOLS_2 -> listOf(
        symbols2Row1,
        symbols2Row2,
        symbols2Row3,
        symbolsBottomRow,
      )
    }

  /** Extra subtle side inset ratio on the 9-key middle QWERTY row. */
  fun rowHorizontalInsetFraction(page: KeyboardPage, rowIndex: Int, includeNumberRow: Boolean): Float {
    if (page != KeyboardPage.LETTERS) return 0f
    val middleRowIdx = if (includeNumberRow) 2 else 1
    return if (rowIndex == middleRowIdx) 0.05f else 0f
  }
}
