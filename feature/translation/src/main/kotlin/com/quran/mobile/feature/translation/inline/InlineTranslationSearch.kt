package com.quran.mobile.feature.translation.inline

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * A search of the text that the panel shows.
 *
 * Whatever draws the text finds [query] in it, reports the matches to [onMatchesFound], and keeps
 * the match at [selectedIndex] in view.
 */
@Stable
class InlineTranslationSearch {
  internal val text = TextFieldState()

  var isOpen by mutableStateOf(false)
    private set
  var matchCount by mutableIntStateOf(0)
    private set
  var selectedIndex by mutableIntStateOf(0)
    private set

  /** Empty unless the search is open. */
  val query: String
    get() = if (isOpen) text.text.trim().toString() else ""

  fun open() {
    isOpen = true
  }

  fun close() {
    isOpen = false
    text.clearText()
  }

  fun onMatchesFound(count: Int) {
    matchCount = count
    selectedIndex = 0
  }

  internal fun selectNext() = select(selectedIndex + 1)

  internal fun selectPrevious() = select(selectedIndex - 1)

  /** Goes around from the last match to the first and back. */
  private fun select(index: Int) {
    if (matchCount > 0) selectedIndex = index.mod(matchCount)
  }
}
