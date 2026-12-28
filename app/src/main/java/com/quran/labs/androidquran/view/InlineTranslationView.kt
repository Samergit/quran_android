package com.quran.labs.androidquran.view

import android.content.Context
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.StyleRes
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import com.quran.common.search.NoteTextIndex
import com.quran.common.search.NoteTextQuery
import com.quran.labs.androidquran.R
import com.quran.labs.androidquran.ui.helpers.TranslationFootnoteHelper
import com.quran.labs.androidquran.ui.helpers.TypefaceWrappingSpan
import com.quran.labs.androidquran.ui.util.TypefaceManager
import com.quran.mobile.translation.model.LocalTranslation
import com.quran.mobile.translation.verse.AyahTranslation
import com.quran.mobile.translation.verse.QuranAyahInfo

class InlineTranslationView @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null,
  defStyle: Int = 0
) : ScrollView(context, attrs, defStyle) {
  private var leftRightMargin = 0
  private var topBottomMargin = 0

  @StyleRes
  private var textStyle = 0
  private var ayahFontSize = 0
  private var translationFontSize = 0
  private var footerSpacerHeight = 0
  private var inlineAyahColor: Int = 0
  private var ayahTextColor: Int = 0

  private lateinit var linearLayout: LinearLayout

  private var ayat: List<QuranAyahInfo>? = null
  private var translations: List<LocalTranslation>? = null

  private val ayahViews = mutableListOf<TextView>()
  private var matches: List<Match> = emptyList()
  private var selectedMatch: Match? = null

  init {
    init(context)
  }

  private fun init(context: Context) {
    isFillViewport = true
    linearLayout = LinearLayout(context).apply {
      orientation = LinearLayout.VERTICAL
    }
    addView(linearLayout, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    leftRightMargin = resources.getDimensionPixelSize(R.dimen.translation_left_right_margin)
    topBottomMargin = resources.getDimensionPixelSize(R.dimen.translation_top_bottom_margin)
    footerSpacerHeight = resources.getDimensionPixelSize(R.dimen.translation_footer_spacer)
    initResources()
  }

  private fun initResources() {
    textStyle = R.style.TranslationText
    inlineAyahColor = ContextCompat.getColor(context, R.color.accent_color)
    ayahTextColor = ContextCompat.getColor(context, R.color.text_primary)
  }

  fun refresh() {
    val ayat = ayat
    val translations = translations
    if (ayat != null && translations != null) {
      initResources()
      setAyahs(translations, ayat, translationFontSize, ayahFontSize)
    }
  }

  fun setAyahs(
    translations: List<LocalTranslation>,
    ayat: List<QuranAyahInfo>,
    translationTextSize: Int,
    ayahTextSize: Int
  ) {
    translationFontSize = translationTextSize
    ayahFontSize = ayahTextSize
    linearLayout.removeAllViews()
    ayahViews.clear()
    matches = emptyList()
    selectedMatch = null
    if (ayat.isNotEmpty() && translations.isNotEmpty()) {
      this.ayat = ayat
      this.translations = translations
      var i = 0
      val ayatSize = ayat.size
      while (i < ayatSize) {
        addTextForAyah(translations, ayat[i])
        i++
      }
      addFooterSpacer()
    }
  }

  fun resetScroll() {
    scrollTo(0, 0)
  }

  /**
   * Highlights [query] in the text of the ayahs, ignoring vowel marks and variants of a letter.
   * An empty query clears the highlights.
   *
   * @return the number of matches
   */
  fun search(query: String): Int {
    val textQuery = NoteTextQuery(query)
    matches.forEach { it.clearHighlight() }
    matches = ayahViews.flatMap { view ->
      NoteTextIndex(view.text.toString()).matchRanges(textQuery).map { Match(view, it) }
    }
    selectedMatch = null
    val color = ContextCompat.getColor(context, R.color.translation_search_match)
    matches.forEach { it.highlight(color) }
    return matches.size
  }

  /** Scrolls to the match at [index] of the last [search], and makes it stand out from the others. */
  fun selectMatch(index: Int) {
    val match = matches.getOrNull(index) ?: return
    selectedMatch?.highlight(ContextCompat.getColor(context, R.color.translation_search_match))
    selectedMatch = match
    match.highlight(ContextCompat.getColor(context, R.color.translation_search_selected_match))
    // the text may be new and not have its lines yet
    doOnLayout {
      val lines = match.view.layout
      if (lines != null && match === selectedMatch) {
        val lineTop = lines.getLineTop(lines.getLineForOffset(match.range.first))
        val top = match.view.top + match.view.totalPaddingTop + lineTop
        // leave some of the text before the match in view
        smoothScrollTo(0, top - height / 4)
      }
    }
  }

  private class Match(val view: TextView, val range: IntRange) {
    private var span: BackgroundColorSpan? = null

    fun highlight(color: Int) {
      clearHighlight()
      span = BackgroundColorSpan(color).also {
        text.setSpan(it, range.first, range.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
      }
    }

    fun clearHighlight() {
      span?.let { text.removeSpan(it) }
      span = null
    }

    // selectable text is always spannable
    private val text: Spannable
      get() = view.text as Spannable
  }

  private fun addFooterSpacer() {
    val params = LinearLayout.LayoutParams(
      LayoutParams.MATCH_PARENT, footerSpacerHeight
    )
    val view = View(context)
    linearLayout.addView(view, params)
  }

  private fun addTextForAyah(translations: List<LocalTranslation>, ayah: QuranAyahInfo) {
    var params = LinearLayout.LayoutParams(
      LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT
    )
    params.setMargins(leftRightMargin, topBottomMargin, leftRightMargin, topBottomMargin)
    val suraNumber = ayah.sura
    val ayahNumber = ayah.ayah
    val ayahHeader = TextView(context)
    ayahHeader.setTextColor(ayahTextColor)
    ayahHeader.textSize = ayahFontSize.toFloat()
    ayahHeader.setTypeface(null, Typeface.BOLD)
    ayahHeader.text = context.resources.getString(R.string.sura_ayah, suraNumber, ayahNumber)
    linearLayout.addView(ayahHeader, params)
    val ayahView = TextView(context)
    ayahView.setTextAppearance(context, textStyle)
    ayahView.setTextColor(ayahTextColor)
    ayahView.textSize = translationFontSize.toFloat()

    // translation
    val showHeader = translations.size > 1
    val builder = SpannableStringBuilder()
    for ((index, ayahTranslation) in ayah.translations.withIndex()) {
      if (showHeader) {
        if (index > 0) {
          builder.append("\n\n")
        }
        val start = builder.length
        builder.append(ayahTranslation.translation.resolveTranslatorName())
        builder.setSpan(
          StyleSpan(Typeface.BOLD),
          start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        builder.append("\n\n")
      }

      // irrespective of whether it's a link or not, show the text
      builder.append(stylize(ayahTranslation))
    }
    ayahView.append(builder)
    params = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    params.setMargins(leftRightMargin, topBottomMargin, leftRightMargin, topBottomMargin)
    ayahView.setTextIsSelectable(true)
    linearLayout.addView(ayahView, params)
    ayahViews.add(ayahView)
  }

  private fun collapsedFootnoteSpan(number: Int): SpannableString {
    return SpannableString("")
  }

  private fun expandedFootnote(
    spannableStringBuilder: SpannableStringBuilder,
    start: Int,
    end: Int
  ): SpannableStringBuilder {
    return spannableStringBuilder
  }

  private fun stylize(ayahTranslation: AyahTranslation): CharSequence {
    val spannableStringBuilder = SpannableStringBuilder(ayahTranslation.text)

    if (ayahTranslation.translation.languageCode == "ar") {
      val spans = listOf(
        TypefaceWrappingSpan(TypefaceManager.getTafseerTypeface(context)),
        RelativeSizeSpan(1.1f)
      )

      spans.forEach { span ->
        spannableStringBuilder.setSpan(
          span,
          0,
          spannableStringBuilder.length,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
      }
    }

    ayahTranslation.ayat.forEach { range ->
      val span = ForegroundColorSpan(inlineAyahColor)
      spannableStringBuilder.setSpan(
        span,
        range.first,
        range.last + 1,
        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
      )
    }

    return TranslationFootnoteHelper.footnoteCognizantText(
      ayahTranslation.footnotes,
      spannableStringBuilder,
      listOf(),
      ::collapsedFootnoteSpan,
      ::expandedFootnote
    )
  }
}
