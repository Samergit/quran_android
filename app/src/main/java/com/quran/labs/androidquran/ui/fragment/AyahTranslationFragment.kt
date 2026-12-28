package com.quran.labs.androidquran.ui.fragment

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.doOnLayout
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quran.data.core.QuranInfo
import com.quran.data.model.VerseRange
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.common.ui.core.QuranTheme
import com.quran.labs.androidquran.presenter.translation.InlineTranslationPresenterFactory
import com.quran.labs.androidquran.ui.PagerActivity
import com.quran.labs.androidquran.ui.helpers.SlidingPagerAdapter
import com.quran.labs.androidquran.view.InlineTranslationView
import com.quran.mobile.di.AyahActionFragmentProvider
import com.quran.mobile.feature.translation.inline.InlineTranslationBody
import com.quran.mobile.feature.translation.inline.InlineTranslationContent
import com.quran.mobile.feature.translation.inline.InlineTranslationSearch
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.abs

class AyahTranslationFragment : AyahActionFragment() {
  @Inject lateinit var quranInfo: QuranInfo
  @Inject lateinit var presenterFactory: InlineTranslationPresenterFactory

  private val verseRange = MutableStateFlow<VerseRange?>(null)
  private val search = InlineTranslationSearch()

  object Provider : AyahActionFragmentProvider {
    override val order = SlidingPagerAdapter.TRANSLATION_PAGE
    override val iconResId = R.drawable.ic_translation
    override fun newAyahActionFragment() = AyahTranslationFragment()
  }

  override fun onAttach(context: Context) {
    super.onAttach(context)
    (activity as? PagerActivity)?.pagerActivityComponent?.inject(this)
  }

  override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
    val states = presenterFactory.create(verseRange).states()
    var lastScroll: Pair<VerseRange, Int>? = null
    return ComposeView(requireContext()).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      setContent {
        val state = states.collectAsStateWithLifecycle(initialValue = null).value ?: return@setContent
        QuranTheme {
          InlineTranslationContent(
            state = state,
            onNextAyah = { readingEventPresenter.selectNextAyah(fallback = end) },
            onPreviousAyah = { readingEventPresenter.selectPreviousAyah(fallback = end) },
            onManageTranslations = { (activity as? PagerActivity)?.startTranslationManager() },
            search = search
          ) { verses ->
            key(verses.range) {
              val view = remember { mutableStateOf<InlineTranslationView?>(null) }
              AndroidView(
                factory = { context ->
                  InlineTranslationView(context).apply {
                    val saved = lastScroll
                    lastScroll = null
                    if (saved?.first == verses.range) {
                      doOnLayout { scrollTo(0, saved.second) }
                    }
                    view.value = this
                  }
                },
                modifier = Modifier.fillMaxSize(),
                onRelease = { lastScroll = verses.range to it.scrollY },
                update = {
                  it.setAyahs(
                    verses.result.translations,
                    verses.result.verses,
                    verses.translationTextSize,
                    verses.ayahTextSize
                  )
                }
              )
              view.value?.let { SearchVerses(it, verses) }
            }
          }
        }
      }
    }
  }

  @Composable
  private fun SearchVerses(view: InlineTranslationView, verses: InlineTranslationBody.Verses) {
    val query = search.query
    // new verses replace the text along with its highlights
    LaunchedEffect(view, verses, query) {
      search.onMatchesFound(view.search(query))
      snapshotFlow { search.selectedIndex }.collect { view.selectMatch(it) }
    }
  }

  override fun onToggleDetailsPanel(isVisible: Boolean) {
    if (!isVisible) search.close()
  }

  override fun refreshView() {
    val start = start
    val end = end
    if (start != null && end != null) {
      verseRange.value =
        VerseRange(start.sura, start.ayah, end.sura, end.ayah, 1 + abs(quranInfo.diff(start, end)))
    }
  }
}
