/*
 * Copyright (C) 2026 Muhammad Tayyab Akram
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.mta.tehreer.layout

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.style.AlignmentSpan
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.LineBackgroundSpan
import android.text.style.RelativeSizeSpan
import android.text.style.ReplacementSpan
import android.text.style.URLSpan
import android.text.style.UnderlineSpan
import android.view.View
import com.mta.tehreer.graphics.Renderer
import com.mta.tehreer.layout.style.TypeSizeSpan
import com.mta.tehreer.layout.style.TypefaceSpan
import com.mta.tehreer.sfnt.FontFeature
import com.mta.tehreer.sfnt.SfntTag
import com.mta.tehreer.util.FontFileStore
import java.lang.ref.WeakReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MutableTypesetterTest {
    private companion object {
        const val DELTA = 0.01f
    }

    private val typeface = FontFileStore.sudo.typefaces[0]

    private fun styled(string: String): MutableTypesetter {
        val subject = MutableTypesetter(string)
        subject.setAttribute(Attribute.Typeface(typeface), 0, subject.length)
        subject.setAttribute(Attribute.TypeSize(20.0f), 0, subject.length)

        return subject
    }

    private fun defaults(vararg more: Attribute): List<Attribute> =
        listOf(Attribute.Typeface(typeface), Attribute.TypeSize(20.0f), *more)

    private inline fun <reified T : Attribute> Typesetter.find(index: Int): T? =
        getAttributes(index)!!.attributes.filterIsInstance<T>().singleOrNull()

    private fun replacementSpan(extent: Int) = object : ReplacementSpan() {
        override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?) =
            extent

        override fun draw(
            canvas: Canvas, text: CharSequence?, start: Int, end: Int,
            x: Float, top: Int, y: Int, bottom: Int, paint: Paint
        ) {}
    }

    @Test
    fun emptyText() {
        // When
        val subject = MutableTypesetter()

        // Then
        assertTrue(subject.isMutable)
        assertEquals(0, subject.length)
        assertEquals("", subject.string)
    }

    @Test
    fun appendsAString() {
        // Given
        val subject = MutableTypesetter("Hello")

        // When
        subject.append(" world")

        // Then
        assertEquals("Hello world", subject.string)
        assertEquals(11, subject.length)
    }

    @Test
    fun insertsStrings() {
        // Given
        val subject = MutableTypesetter("Hello world")

        // When
        subject.insert(5, " wide")
        subject.insert(subject.length, "!")

        // Then
        assertEquals("Hello wide world!", subject.string)
    }

    @Test(expected = IllegalArgumentException::class)
    fun insertPastTheEnd() {
        // When
        MutableTypesetter("abc").insert(4, "x")
    }

    @Test
    fun deletesARange() {
        // Given
        val subject = MutableTypesetter("Hello wide world")

        // When
        subject.delete(5, 10)

        // Then
        assertEquals("Hello world", subject.string)
    }

    @Test(expected = IllegalArgumentException::class)
    fun deleteOutOfRange() {
        // When
        MutableTypesetter("abc").delete(1, 4)
    }

    @Test
    fun replacesARange() {
        // Given
        val subject = MutableTypesetter("Hello wide world")

        // When
        subject.replace(6, 10, "narrow")

        // Then
        assertEquals("Hello narrow world", subject.string)
    }

    @Test
    fun setsTheString() {
        // Given
        val subject = styled("Hello")

        // When
        subject.setString("Bye")

        // Then
        assertEquals("Bye", subject.string)
        assertEquals(3, subject.length)
    }

    @Test
    fun setStringRemovesTheAttributes() {
        // Given
        val subject = MutableTypesetter("Hello", defaults())
        subject.setAttribute(Attribute.Underline(true), 0, 5)

        // When
        subject.setString("Bye")

        // Then
        assertTrue(subject.getAttributes(0)!!.attributes.isEmpty())
        assertTrue(subject.createSimpleLine(0, 3).width > 0.0f)
    }

    @Test
    fun replacingTheWholeTextKeepsTheAttributes() {
        // Given
        val subject = MutableTypesetter("Hello", defaults())
        subject.setAttribute(Attribute.Underline(true), 0, 5)

        // When
        subject.replace(0, 5, "Bye")

        // Then
        assertEquals(Attribute.Underline(true), subject.getAttribute(Attribute.Name.UNDERLINE, 0))
        assertEquals(3, subject.getAttributes(0)!!.length)
    }

    @Test
    fun batchEditing() {
        // Given
        val subject = MutableTypesetter("a")

        // When
        subject.beginEditing()
        subject.append("b")
        subject.append("c")
        subject.insert(0, "_")
        subject.endEditing()

        // Then
        assertEquals("_abc", subject.string)
    }

    @Test
    fun setsAttributesOfARange() {
        // Given
        val subject = styled("Hello wide world")

        // When
        subject.setAttribute(Attribute.ForegroundColor(Color.GREEN), 6, 10)
        subject.setAttribute(Attribute.Underline(true), 6, 10)
        subject.setAttribute(Attribute.Strikethrough(true), 0, 5)

        // Then
        assertEquals(4, subject.getAttributes(6)!!.length)
        assertEquals(Attribute.ForegroundColor(Color.GREEN), subject.getAttribute(Attribute.Name.FOREGROUND_COLOR, 6))
        assertEquals(Attribute.Underline(true), subject.getAttribute(Attribute.Name.UNDERLINE, 6))
        assertEquals(5, subject.getAttributes(0)!!.length)
        assertEquals(Attribute.Strikethrough(true), subject.getAttribute(Attribute.Name.STRIKETHROUGH, 0))
        assertNull(subject.getAttribute(Attribute.Name.FOREGROUND_COLOR, 0))
    }

    @Test
    fun setAttributeReplacesTheValue() {
        // Given
        val subject = styled("Hello")

        // When
        subject.setAttribute(Attribute.ForegroundColor(Color.RED), 0, 5)
        subject.setAttribute(Attribute.ForegroundColor(Color.BLUE), 2, 4)

        // Then
        assertEquals(2, subject.getAttributes(0)!!.length)
        assertEquals(Color.BLUE, subject.find<Attribute.ForegroundColor>(2)!!.color)
        assertEquals(Color.RED, subject.find<Attribute.ForegroundColor>(4)!!.color)
    }

    @Test
    fun everyValueIsReadBack() {
        // Given
        val subject = styled("Hello")
        val attributes = listOf(
            Attribute.ScaleX(1.5f),
            Attribute.ScaleY(0.5f),
            Attribute.BaselineOffset(-3.0f),
            Attribute.Obliqueness(-0.25f),
            Attribute.BackgroundColor(Color.YELLOW),
            Attribute.DecorationColor(-0x1),
            Attribute.Underline(false),
            Attribute.Language(SfntTag.make("URD ")),
            Attribute.FontFeatures(setOf(FontFeature(SfntTag.make("liga"), 0))),
            Attribute.TextAlignment(TextAlignment.RIGHT),
            Attribute.FirstLineHeadIndent(4.0f),
            Attribute.HeadIndent(2.0f),
            Attribute.TailIndent(-6.0f),
            Attribute.FirstIndentLineCount(3),
            Attribute.ParagraphSpacingBefore(1.0f),
            Attribute.ParagraphSpacing(2.0f),
            Attribute.LineHeightMultiple(1.25f),
            Attribute.MinimumLineHeight(10.0f),
            Attribute.MaximumLineHeight(90.0f),
            Attribute.LineSpacing(5.0f)
        )

        // When
        subject.setAttributes(attributes, 0, subject.length)

        // Then
        for (attribute in attributes) {
            assertEquals(attribute, subject.getAttribute(attribute.name, 0))
        }
    }

    @Test
    fun equalFontFeaturesDoNotSplitTheText() {
        // Given
        val liga = FontFeature(SfntTag.make("liga"), 0)
        val kern = FontFeature(SfntTag.make("kern"), 1)
        val smcp = FontFeature(SfntTag.make("smcp"), 1)
        val subject = styled("Hello")
        val other = styled("Hello")

        // When
        subject.setAttribute(Attribute.FontFeatures(linkedSetOf(liga, kern, smcp)), 0, 2)
        subject.setAttribute(Attribute.FontFeatures(linkedSetOf(smcp, liga, kern)), 2, 5)
        other.setAttribute(Attribute.FontFeatures(linkedSetOf(kern, smcp, liga)), 0, 5)

        // Then
        assertEquals(5, subject.getAttributes(0)!!.length)
        assertEquals(1, subject.createSimpleLine(0, 5).runs.size)
        assertEquals(other, subject)
    }

    @Test(expected = IllegalArgumentException::class)
    fun setAttributeOutOfRange() {
        // When
        MutableTypesetter("abc").setAttribute(Attribute.Underline(true), 0, 4)
    }

    @Test
    fun removesAnAttributeOfARange() {
        // Given
        val subject = styled("Hello wide world")
        subject.setAttribute(Attribute.Underline(true), 0, 16)

        // When
        subject.removeAttribute(Attribute.Name.UNDERLINE, 6, 10)

        // Then
        assertEquals(6, subject.getAttributes(0)!!.length)
        assertNull(subject.getAttribute(Attribute.Name.UNDERLINE, 6))
        assertNotNull(subject.getAttribute(Attribute.Name.UNDERLINE, 10))
    }

    @Test
    fun defaultAttributesFillInWhatTheTextDoesNotSet() {
        // Given
        val subject = MutableTypesetter("Hello", defaults())

        // When
        subject.append(" world")
        val line = subject.createSimpleLine(0, 11)

        // Then
        assertTrue(line.width > 0.0f)
        assertEquals(20.0f, line.runs[0].typeSize, DELTA)
        assertTrue(subject.getAttributes(0)!!.attributes.isEmpty())
        assertEquals(defaults(), subject.mutableCopy().defaultAttributes)
        assertEquals(defaults(), subject.copy().defaultAttributes)
    }

    @Test
    fun falseSwitchesOffADefaultDecoration() {
        // Given
        val subject = MutableTypesetter("ab", defaults(Attribute.Underline(true)))

        // When
        subject.setAttribute(Attribute.Underline(false), 1, 2)
        val runs = subject.createSimpleLine(0, 2).runs

        // Then
        assertTrue(runs.single { it.startIndex == 0 }.hasUnderline)
        assertFalse(runs.single { it.startIndex == 1 }.hasUnderline)
    }

    @Test
    fun relativeSizeIsResolvedAgainstTheDefaultSize() {
        // Given
        val spanned = SpannableString("Hello wide world")
        spanned.setSpan(RelativeSizeSpan(2.0f), 6, 10, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = MutableTypesetter(spanned, defaults())

        // Then
        assertNull(subject.getAttribute(Attribute.Name.TYPE_SIZE, 0))
        assertEquals(Attribute.TypeSize(40.0f), subject.getAttribute(Attribute.Name.TYPE_SIZE, 6))
    }

    @Test
    fun alignmentSpanKeepsTheDefaultIndent() {
        // Given
        val spanned = SpannableString("Hello")
        spanned.setSpan(
            AlignmentSpan.Standard(Layout.Alignment.ALIGN_CENTER), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        // When
        val subject = MutableTypesetter(spanned, defaults(Attribute.HeadIndent(9.0f)))

        // Then
        assertNull(subject.getAttribute(Attribute.Name.HEAD_INDENT, 0))
        assertEquals(
            Attribute.TextAlignment(TextAlignment.CENTER), subject.getAttribute(Attribute.Name.TEXT_ALIGNMENT, 0)
        )
    }

    @Test
    fun toSpannedOfAttributes() {
        // Given
        val subject = styled("Hello")
        subject.setAttribute(Attribute.TextAlignment(TextAlignment.TRAILING), 0, 5)
        subject.setAttribute(Attribute.FirstLineHeadIndent(10.0f), 0, 5)
        subject.setAttribute(Attribute.HeadIndent(3.0f), 0, 5)

        // When
        val spanned = subject.toSpanned()

        // Then
        val alignment = spanned.getSpans(0, 5, AlignmentSpan::class.java).single()
        assertEquals(Layout.Alignment.ALIGN_OPPOSITE, alignment.alignment)
        val margin = spanned.getSpans(0, 5, LeadingMarginSpan::class.java).single()
        assertEquals(10, margin.getLeadingMargin(true))
        assertEquals(3, margin.getLeadingMargin(false))
    }

    @Test
    fun replacementSpan() {
        // Given
        val replacement = replacementSpan(30)
        val spanned = SpannableString("ab")
        spanned.setSpan(replacement, 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = MutableTypesetter(spanned, defaults())

        // Then
        assertSame(replacement, subject.toSpanned().getSpans(1, 2, ReplacementSpan::class.java).single())
        assertNull(subject.getAttribute(Attribute.Name.REPLACEMENT, 0))
        assertEquals(30.0f, subject.createSimpleLine(0, 2).runs.single { it.startIndex == 1 }.width, DELTA)
    }

    @Test
    fun textReplacement() {
        // Given
        val replacement = object : TextReplacement {
            override val ascent = 50.0f
            override val descent = 7.0f
            override val width = 30.0f
            override fun draw(canvas: Canvas) {}
        }
        val subject = styled("ab")

        // When
        subject.setAttribute(Attribute.Replacement(replacement), 1, 2)
        subject.insert(0, "xyz")

        // Then
        assertEquals(Attribute.Replacement(replacement), subject.getAttribute(Attribute.Name.REPLACEMENT, 4))
        assertSame(replacement, subject.toSpanned().getSpans(4, 5, TextReplacement::class.java).single())

        val run = subject.createSimpleLine(0, 5).runs.single { it.startIndex == 4 }
        assertEquals(30.0f, run.width, DELTA)
        assertEquals(50.0f, run.ascent, DELTA)
        assertEquals(7.0f, run.descent, DELTA)
    }

    @Test
    fun textReplacementInASpannedText() {
        // Given
        val replacement = object : TextReplacement {
            override val ascent = 50.0f
            override val descent = 7.0f
            override val width = 30.0f
            override fun draw(canvas: Canvas) {}
        }
        val spanned = SpannableString("ab")
        spanned.setSpan(replacement, 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = Typesetter(spanned, defaults())

        // Then
        assertEquals(30.0f, subject.createSimpleLine(0, 2).runs.single { it.startIndex == 1 }.width, DELTA)
    }

    @Test
    fun typesetterOfEditedText() {
        // Given
        val subject = styled("Hello")
        subject.append(" world")
        subject.setAttribute(Attribute.Typeface(typeface), 5, 11)
        subject.setAttribute(Attribute.TypeSize(20.0f), 5, 11)

        // When
        val line = subject.createSimpleLine(0, 11)

        // Then
        assertEquals(11, line.endIndex)
        assertTrue(line.width > 0.0f)

        val renderer = Renderer()
        renderer.typeface = typeface
        renderer.typeSize = 20.0f
        assertTrue(line.computeInkBox(renderer).width() > 0.0f)
    }

    @Test
    fun spannedConstructor() {
        // Given
        val spanned = SpannableString("Hello")
        spanned.setSpan(TypefaceSpan(typeface), 0, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        spanned.setSpan(TypeSizeSpan(20.0f), 0, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        spanned.setSpan(ForegroundColorSpan(Color.RED), 1, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = MutableTypesetter(spanned)

        // Then
        assertTrue(subject.isMutable)
        assertEquals("Hello", subject.string)
        assertEquals(2, subject.getAttributes(1)!!.length)
        assertNull(subject.getAttribute(Attribute.Name.FOREGROUND_COLOR, 0))
        assertEquals(Attribute.ForegroundColor(Color.RED), subject.getAttribute(Attribute.Name.FOREGROUND_COLOR, 1))
    }

    private class Quote(private val margin: Int) : LeadingMarginSpan {
        var drawnLines = 0
        val positions = ArrayList<Int>()

        override fun getLeadingMargin(first: Boolean) = margin

        override fun drawLeadingMargin(
            c: Canvas, p: Paint, x: Int, dir: Int, top: Int, baseline: Int, bottom: Int,
            text: CharSequence, start: Int, end: Int, first: Boolean, layout: android.text.Layout?
        ) {
            drawnLines++
            positions.add(x)
        }
    }

    private class Highlight : LineBackgroundSpan {
        var drawnLines = 0

        override fun drawBackground(
            canvas: Canvas, paint: Paint, left: Int, right: Int, top: Int, baseline: Int, bottom: Int,
            text: CharSequence, start: Int, end: Int, lineNumber: Int
        ) {
            drawnLines++
        }
    }

    private fun draw(typesetter: Typesetter) {
        val resolver = FrameResolver()
        resolver.typesetter = typesetter
        resolver.frameWidth = 1000.0f
        resolver.frameHeight = 1000.0f

        val frame = resolver.createFrame(0, typesetter.length)
        val bitmap = Bitmap.createBitmap(1000, 100, Bitmap.Config.ARGB_8888)

        frame.draw(Renderer(), Canvas(bitmap), 0.0f, 0.0f)
    }

    @Test
    fun linkOfAUrlSpan() {
        // Given
        val spanned = SpannableString("Hello wide world")
        spanned.setSpan(URLSpan("https://example.com"), 6, 10, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = Typesetter(spanned, defaults())
        val runs = subject.createSimpleLine(0, subject.length).runs

        // Then
        assertEquals(
            Attribute.Link("https://example.com"), subject.getAttribute(Attribute.Name.LINK, 6)
        )
        assertNull(subject.getAttribute(Attribute.Name.CLICKABLE, 6))
        assertEquals("https://example.com", runs.single { it.startIndex == 6 }.link)
        assertNull(runs.single { it.startIndex == 0 }.link)
        assertEquals(
            "https://example.com", subject.toSpanned().getSpans(6, 10, URLSpan::class.java).single().url
        )
    }

    @Test
    fun clickableSpansAreKept() {
        // Given
        val clickable = object : ClickableSpan() {
            override fun onClick(widget: View) {}
        }
        val urlSubclass = object : URLSpan("https://example.com") {}
        val spanned = SpannableString("Hello wide world")
        spanned.setSpan(clickable, 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(urlSubclass, 6, 10, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = Typesetter(spanned, defaults())
        val result = subject.toSpanned()

        // Then
        assertSame(clickable, result.getSpans(0, 5, ClickableSpan::class.java).single())
        assertSame(urlSubclass, result.getSpans(6, 10, ClickableSpan::class.java).single())
        assertNull(subject.getAttribute(Attribute.Name.LINK, 6))
    }

    @Test
    fun framesOfAnEditedTextPaintBackgroundsAndMargins() {
        // Given
        val quote = Quote(12)
        val highlight = Highlight()
        val spanned = SpannableString("Hello\nworld")
        spanned.setSpan(quote, 0, 6, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(highlight, 6, 11, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = MutableTypesetter(spanned, defaults())
        subject.insert(0, "a ")
        draw(subject)

        // Then
        assertEquals(1, quote.drawnLines)
        assertEquals(1, highlight.drawnLines)
        assertEquals(Attribute.HeadIndent(12.0f), subject.getAttribute(Attribute.Name.HEAD_INDENT, 0))
        assertSame(quote, subject.toSpanned().getSpans(0, 1, Quote::class.java).single())
    }

    @Test
    fun indentsOfOverlappingMarginsAreKept() {
        // Given
        val outer = Quote(10)
        val inner = Quote(5)
        val spanned = SpannableString("Hello")
        spanned.setSpan(outer, 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(inner, 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = Typesetter(spanned, defaults())
        val again = Typesetter(subject.toSpanned(), defaults())

        // Then
        assertEquals(
            Attribute.LeadingMargin(listOf(outer, inner)), subject.getAttribute(Attribute.Name.LEADING_MARGIN, 0)
        )
        assertEquals(Attribute.HeadIndent(15.0f), subject.getAttribute(Attribute.Name.HEAD_INDENT, 0))
        assertEquals(Attribute.HeadIndent(15.0f), again.getAttribute(Attribute.Name.HEAD_INDENT, 0))
    }

    @Test
    fun nestedMarginsArePaintedOnAllOfTheirLines() {
        // Given
        val outer = Quote(10)
        val inner = Quote(5)
        val spanned = SpannableString("aaa\nbbb\nccc\n")
        spanned.setSpan(outer, 0, 12, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(inner, 4, 8, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = Typesetter(spanned, defaults())
        draw(subject)

        // Then
        assertEquals(listOf(0, 0, 0), outer.positions)
        assertEquals(listOf(10), inner.positions)
        assertEquals(0, subject.toSpanned().getSpanStart(outer))
        assertEquals(12, subject.toSpanned().getSpanEnd(outer))
    }

    @Test
    fun nestedLineBackgroundsArePaintedOnAllOfTheirLines() {
        // Given
        val outer = Highlight()
        val inner = Highlight()
        val spanned = SpannableString("aaa\nbbb\nccc\n")
        spanned.setSpan(outer, 0, 12, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(inner, 4, 8, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        draw(Typesetter(spanned, defaults()))

        // Then
        assertEquals(3, outer.drawnLines)
        assertEquals(1, inner.drawnLines)
    }

    @Test
    fun nestedClickableSpansKeepTheirRanges() {
        // Given
        val outer = Click()
        val inner = Click()
        val spanned = SpannableString("Hello wide world")
        spanned.setSpan(outer, 0, 16, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(inner, 6, 10, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = Typesetter(spanned, defaults())
        val result = subject.toSpanned()

        // Then
        assertEquals(
            Attribute.Clickable(listOf(outer, inner)), subject.getAttribute(Attribute.Name.CLICKABLE, 6)
        )
        assertEquals(Attribute.Clickable(outer), subject.getAttribute(Attribute.Name.CLICKABLE, 10))
        assertEquals(0 to 16, result.getSpanStart(outer) to result.getSpanEnd(outer))
        assertEquals(6 to 10, result.getSpanStart(inner) to result.getSpanEnd(inner))
    }

    @Test
    fun marginSpanIsPaintedAfterAStandardMarginThatGoesOn() {
        // Given
        val quote = Quote(10)
        val spanned = SpannableString("aaa\nbbb\n")
        spanned.setSpan(LeadingMarginSpan.Standard(20), 0, 8, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(quote, 0, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        draw(Typesetter(spanned, defaults()))

        // Then
        assertEquals(listOf(20), quote.positions)
    }

    @Test
    fun marginSpanOfAnEmptyParagraphIsPainted() {
        // Given
        val quote = Quote(10)
        val spanned = SpannableString("aaa\n\nbbb")
        spanned.setSpan(quote, 4, 4, Spanned.SPAN_MARK_MARK)

        // When
        val subject = Typesetter(spanned, defaults())
        draw(subject)

        // Then
        assertEquals(1, quote.drawnLines)
        assertEquals(Attribute.LeadingMargin(quote), subject.getAttribute(Attribute.Name.LEADING_MARGIN, 4))
        assertNull(subject.getAttribute(Attribute.Name.LEADING_MARGIN, 0))
    }

    private class Click(val owner: Any? = null) : ClickableSpan() {
        override fun onClick(widget: View) {}
    }

    private class Screen {
        var typesetter: Typesetter? = null
    }

    // In a function of its own, so that no local variable keeps the screen.
    private fun makeScreen(): WeakReference<Screen> {
        val screen = Screen()
        val spanned = SpannableString("Hello")
        spanned.setSpan(Click(screen), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        screen.typesetter = Typesetter(spanned, defaults())

        return WeakReference(screen)
    }

    @Test
    fun spanThatRefersToTheOwnerOfItsTypesetterIsCollected() {
        // Given
        val screen = makeScreen()

        // When
        for (attempt in 0 until 50) {
            if (screen.get() == null) {
                break
            }
            Runtime.getRuntime().gc()
            System.runFinalization()
            Thread.sleep(20)
        }

        // Then
        assertNull(screen.get())
    }

    @Test
    fun spansOutliveTheTextThatTheyCameFrom() {
        // Given
        fun make(): Typesetter {
            val spanned = SpannableString("Hello")
            spanned.setSpan(Click(), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            return Typesetter(spanned, defaults()).mutableCopy().copy()
        }
        val subject = make()

        // When
        Runtime.getRuntime().gc()
        System.runFinalization()

        // Then
        assertEquals(1, subject.toSpanned().getSpans(0, 5, Click::class.java).size)
    }

    @Test
    fun spannedTextIsMadeAgainAfterAnEdit() {
        // Given
        val subject = styled("Hello")
        val first = subject.toSpanned()

        assertSame(first, subject.toSpanned())

        // When
        subject.setAttribute(Attribute.Underline(true), 0, 5)

        // Then
        assertEquals(1, subject.toSpanned().getSpans(0, 5, UnderlineSpan::class.java).size)
        assertTrue(first.getSpans(0, 5, UnderlineSpan::class.java).isEmpty())
    }
}

