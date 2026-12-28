package com.quran.labs.androidquran.view

import android.content.Context
import android.os.Looper
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.util.TypedValue
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.quran.labs.androidquran.base.TestApplication
import com.quran.mobile.translation.model.LocalTranslation
import com.quran.mobile.translation.verse.AyahTranslation
import com.quran.mobile.translation.verse.QuranAyahInfo
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

@Config(application = TestApplication::class, sdk = [33])
@RunWith(RobolectricTestRunner::class)
class InlineTranslationViewTest {
  private val context: Context = ApplicationProvider.getApplicationContext()

  @Test
  fun setAyahsAppliesTheGivenAyahAndTranslationTextSizes() {
    val view = InlineTranslationView(context)

    view.setAyahs(listOf(localTranslation()), listOf(quranAyahInfo()), translationTextSize = 24, ayahTextSize = 18)
    assertTextSizes(view, ayahTextSize = 18, translationTextSize = 24)

    view.setAyahs(listOf(localTranslation()), listOf(quranAyahInfo()), translationTextSize = 30, ayahTextSize = 20)
    assertTextSizes(view, ayahTextSize = 20, translationTextSize = 30)
  }

  @Test
  fun searchHighlightsVowelledTextForAPlainQuery() {
    val view = viewWith("وَٱسۡتَعِينُواْ بِٱلصَّبۡرِ", "إن الصبر ضياء")

    assertThat(view.search("الصبر")).isEqualTo(2)
    assertThat(view.highlights().map { it.first }).containsExactly("ٱلصَّبۡرِ", "الصبر").inOrder()

    assertThat(view.search("الشكر")).isEqualTo(0)
    assertThat(view.highlights()).isEmpty()
  }

  @Test
  fun onlyTheSelectedMatchStandsOut() {
    val view = viewWith("patience", "Patience")
    view.search("patience")
    val (match) = view.highlights().map { it.second }.distinct()

    for ((selected, other) in listOf(0 to 1, 1 to 0)) {
      view.selectMatch(selected)
      val colors = view.highlights().map { it.second }
      assertThat(colors).hasSize(2)
      assertThat(colors[selected]).isNotEqualTo(match)
      assertThat(colors[other]).isEqualTo(match)
    }
  }

  @Test
  fun anEmptyQueryClearsTheHighlights() {
    val view = viewWith("patience")
    view.search("patience")
    view.selectMatch(0)

    assertThat(view.search("")).isEqualTo(0)
    view.selectMatch(0)
    assertThat(view.highlights()).isEmpty()
  }

  // the default graphics mode never wraps text
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Test
  fun selectingAMatchBringsItIntoView() {
    val words = "word ".repeat(1000)
    val view = viewWith("patience ${words}patience $words")
    view.measure(
      View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY)
    )
    view.layout(0, 0, 400, 300)
    assertThat(view.search("patience")).isEqualTo(2)

    val text = (view.getChildAt(0) as LinearLayout).getChildAt(1) as TextView
    val offsets = listOf(0, "patience $words".length)
    for (index in listOf(0, 1, 0)) {
      view.selectMatch(index)
      shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
      view.computeScroll()

      val line = text.layout.getLineForOffset(offsets[index])
      val textTop = text.top + text.totalPaddingTop
      assertThat(textTop + text.layout.getLineTop(line)).isAtLeast(view.scrollY)
      assertThat(textTop + text.layout.getLineBottom(line)).isAtMost(view.scrollY + view.height)
    }
  }

  private fun viewWith(vararg texts: String) = InlineTranslationView(context).apply {
    val ayahs = texts.mapIndexed { index, text ->
      QuranAyahInfo(2, index + 1, null, listOf(AyahTranslation(localTranslation(), text)), index + 8)
    }
    setAyahs(listOf(localTranslation()), ayahs, translationTextSize = 15, ayahTextSize = 15)
  }

  /** The highlighted text and its color, in reading order. */
  private fun InlineTranslationView.highlights(): List<Pair<String, Int>> {
    val rows = getChildAt(0) as LinearLayout
    return (0 until rows.childCount).map { rows.getChildAt(it) }.filterIsInstance<TextView>().flatMap { row ->
      val text = row.text as? Spanned ?: return@flatMap emptyList()
      text.getSpans(0, text.length, BackgroundColorSpan::class.java)
        .sortedBy { text.getSpanStart(it) }
        .map { text.substring(text.getSpanStart(it), text.getSpanEnd(it)) to it.backgroundColor }
    }
  }

  private fun assertTextSizes(view: InlineTranslationView, ayahTextSize: Int, translationTextSize: Int) {
    val rows = view.getChildAt(0) as LinearLayout
    val ayahHeader = rows.getChildAt(0) as TextView
    val translationText = rows.getChildAt(1) as TextView
    assertThat(ayahHeader.textSize).isWithin(0.01f).of(ayahTextSize.toPx())
    assertThat(translationText.textSize).isWithin(0.01f).of(translationTextSize.toPx())
  }

  private fun localTranslation() = LocalTranslation(
    filename = "quran.en.test.db",
    translator = "Test Translator",
    languageCode = "en"
  )

  private fun quranAyahInfo() = QuranAyahInfo(
    1,
    1,
    "Arabic text",
    listOf(AyahTranslation(localTranslation(), "Translation text")),
    1
  )

  private fun Int.toPx(): Float {
    return TypedValue.applyDimension(
      TypedValue.COMPLEX_UNIT_SP,
      toFloat(),
      context.resources.displayMetrics
    )
  }
}
