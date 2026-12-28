package com.quran.mobile.feature.translation.inline

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.quran.labs.androidquran.common.ui.core.QuranIcons
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.mobile.feature.translation.R
import java.text.NumberFormat

@Composable
internal fun InlineTranslationSearchBar(search: InlineTranslationSearch, modifier: Modifier = Modifier) {
  Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    SearchField(search, Modifier.weight(1f))
    if (search.query.isNotEmpty()) {
      MatchCount(search, Modifier.padding(horizontal = 8.dp))
      val canMove = search.matchCount > 1
      IconButton(onClick = search::selectPrevious, enabled = canMove) {
        Icon(
          imageVector = QuranIcons.ExpandMore,
          contentDescription = stringResource(R.string.translation_search_previous),
          modifier = Modifier.rotate(180f)
        )
      }
      IconButton(onClick = search::selectNext, enabled = canMove) {
        Icon(QuranIcons.ExpandMore, stringResource(R.string.translation_search_next))
      }
    }
    IconButton(onClick = search::close) {
      Icon(QuranIcons.Close, stringResource(R.string.translation_search_close))
    }
  }
}

@Composable
private fun SearchField(search: InlineTranslationSearch, modifier: Modifier) {
  val focus = remember { FocusRequester() }
  val keyboard = LocalSoftwareKeyboardController.current
  val style = MaterialTheme.typography.bodyLarge.copy(
    color = MaterialTheme.colorScheme.onSurface,
    textDirection = TextDirection.Content
  )
  LaunchedEffect(focus) { focus.requestFocus() }
  BasicTextField(
    state = search.text,
    modifier = modifier.heightIn(min = 48.dp).focusRequester(focus),
    lineLimits = TextFieldLineLimits.SingleLine,
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    // the keyboard covers most of the text that was searched
    onKeyboardAction = { keyboard?.hide() },
    textStyle = style,
    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
    decorator = { field ->
      Box(contentAlignment = Alignment.CenterStart) {
        if (search.text.text.isEmpty()) {
          Text(
            text = stringResource(R.string.translation_search_hint),
            style = style,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        // Otherwise the field is only ten letters wide, which misplaces right-to-left text.
        Box(modifier = Modifier.fillMaxWidth(), propagateMinConstraints = true) { field() }
      }
    }
  )
}

@Composable
private fun MatchCount(search: InlineTranslationSearch, modifier: Modifier) {
  val locale = LocalConfiguration.current.locales[0]
  val numbers = remember(locale) { NumberFormat.getIntegerInstance(locale) }
  val selected = if (search.matchCount == 0) 0 else search.selectedIndex + 1
  Text(
    text = "${numbers.format(selected)}/${numbers.format(search.matchCount)}",
    modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines = 1
  )
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun InlineTranslationSearchBarPreview() {
  QuranTheme {
    InlineTranslationSearchBar(remember { InlineTranslationSearch().apply { open() } })
  }
}
