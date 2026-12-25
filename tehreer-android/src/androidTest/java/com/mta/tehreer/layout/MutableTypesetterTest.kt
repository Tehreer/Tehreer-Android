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
import com.mta.tehreer.sfnt.OpenTypeFeature
import com.mta.tehreer.sfnt.SfntTag
import com.mta.tehreer.util.FontFileStore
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
    fun testEmptyText() {
        val subject = MutableTypesetter()

        assertTrue(subject.isMutable)
        assertEquals(0, subject.length)
        assertEquals("", subject.string)
    }

    @Test
    fun testAppend() {
        val subject = MutableTypesetter("Hello")

        subject.append(" world")

        assertEquals("Hello world", subject.string)
        assertEquals(11, subject.length)
    }

    @Test
    fun testInsert() {
        val subject = MutableTypesetter("Hello world")

        subject.insert(5, " wide")
        subject.insert(subject.length, "!")

        assertEquals("Hello wide world!", subject.string)
    }

    @Test(expected = IllegalArgumentException::class)
    fun testInsertPastTheEnd() {
        MutableTypesetter("abc").insert(4, "x")
    }

    @Test
    fun testDelete() {
        val subject = MutableTypesetter("Hello wide world")

        subject.delete(5, 10)

        assertEquals("Hello world", subject.string)
    }

    @Test(expected = IllegalArgumentException::class)
    fun testDeleteOutOfRange() {
        MutableTypesetter("abc").delete(1, 4)
    }

    @Test
    fun testReplace() {
        val subject = MutableTypesetter("Hello wide world")

        subject.replace(6, 10, "narrow")

        assertEquals("Hello narrow world", subject.string)
    }

    @Test
    fun testSetString() {
        val subject = styled("Hello")

        subject.setString("Bye")

        assertEquals("Bye", subject.string)
        assertEquals(3, subject.length)
    }

    @Test
    fun testBatchEditing() {
        val subject = MutableTypesetter("a")

        subject.beginEditing()
        subject.append("b")
        subject.append("c")
        subject.insert(0, "_")
        subject.endEditing()

        assertEquals("_abc", subject.string)
    }

    @Test
    fun testSetAttribute() {
        val subject = styled("Hello wide world")

        subject.setAttribute(Attribute.ForegroundColor(Color.GREEN), 6, 10)
        subject.setAttribute(Attribute.Underline(true), 6, 10)
        subject.setAttribute(Attribute.Strikethrough(true), 0, 5)

        assertEquals(4, subject.getAttributes(6)!!.length)
        assertEquals(Attribute.ForegroundColor(Color.GREEN), subject.getAttribute(Attribute.Name.FOREGROUND_COLOR, 6))
        assertEquals(Attribute.Underline(true), subject.getAttribute(Attribute.Name.UNDERLINE, 6))
        assertEquals(5, subject.getAttributes(0)!!.length)
        assertEquals(Attribute.Strikethrough(true), subject.getAttribute(Attribute.Name.STRIKETHROUGH, 0))
        assertNull(subject.getAttribute(Attribute.Name.FOREGROUND_COLOR, 0))
    }

    @Test
    fun testSetAttributeReplacesTheValue() {
        val subject = styled("Hello")

        subject.setAttribute(Attribute.ForegroundColor(Color.RED), 0, 5)
        subject.setAttribute(Attribute.ForegroundColor(Color.BLUE), 2, 4)

        assertEquals(2, subject.getAttributes(0)!!.length)
        assertEquals(Color.BLUE, subject.find<Attribute.ForegroundColor>(2)!!.color)
        assertEquals(Color.RED, subject.find<Attribute.ForegroundColor>(4)!!.color)
    }

    @Test
    fun testEveryValueIsReadBack() {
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
            Attribute.FontFeatures(setOf(OpenTypeFeature.of(SfntTag.make("liga"), 0))),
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

        subject.setAttributes(attributes, 0, subject.length)

        for (attribute in attributes) {
            assertEquals(attribute, subject.getAttribute(attribute.name, 0))
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun testSetAttributeOutOfRange() {
        MutableTypesetter("abc").setAttribute(Attribute.Underline(true), 0, 4)
    }

    @Test
    fun testRemoveAttribute() {
        val subject = styled("Hello wide world")
        subject.setAttribute(Attribute.Underline(true), 0, 16)

        subject.removeAttribute(Attribute.Name.UNDERLINE, 6, 10)

        assertEquals(6, subject.getAttributes(0)!!.length)
        assertNull(subject.getAttribute(Attribute.Name.UNDERLINE, 6))
        assertNotNull(subject.getAttribute(Attribute.Name.UNDERLINE, 10))
    }

    @Test
    fun testDefaultAttributesFillInWhatTheTextDoesNotSet() {
        val subject = MutableTypesetter("Hello", defaults())

        subject.append(" world")
        val line = subject.createSimpleLine(0, 11)

        assertTrue(line.width > 0.0f)
        assertEquals(20.0f, line.runs[0].typeSize, DELTA)
        assertTrue(subject.getAttributes(0)!!.attributes.isEmpty())
        assertEquals(defaults(), subject.mutableCopy().defaultAttributes)
        assertEquals(defaults(), subject.copy().defaultAttributes)
    }

    @Test
    fun testFalseSwitchesOffADefaultDecoration() {
        val subject = MutableTypesetter("ab", defaults(Attribute.Underline(true)))

        subject.setAttribute(Attribute.Underline(false), 1, 2)
        val runs = subject.createSimpleLine(0, 2).runs

        assertTrue(runs.single { it.startIndex == 0 }.hasUnderline)
        assertFalse(runs.single { it.startIndex == 1 }.hasUnderline)
    }

    @Test
    fun testRelativeSizeIsResolvedAgainstTheDefaultSize() {
        val spanned = SpannableString("Hello wide world")
        spanned.setSpan(RelativeSizeSpan(2.0f), 6, 10, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val subject = MutableTypesetter(spanned, defaults())

        assertNull(subject.getAttribute(Attribute.Name.TYPE_SIZE, 0))
        assertEquals(Attribute.TypeSize(40.0f), subject.getAttribute(Attribute.Name.TYPE_SIZE, 6))
    }

    @Test
    fun testAlignmentSpanKeepsTheDefaultIndent() {
        val spanned = SpannableString("Hello")
        spanned.setSpan(
            AlignmentSpan.Standard(Layout.Alignment.ALIGN_CENTER), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        val subject = MutableTypesetter(spanned, defaults(Attribute.HeadIndent(9.0f)))

        assertNull(subject.getAttribute(Attribute.Name.HEAD_INDENT, 0))
        assertEquals(
            Attribute.TextAlignment(TextAlignment.CENTER), subject.getAttribute(Attribute.Name.TEXT_ALIGNMENT, 0)
        )
    }

    @Test
    fun testToSpannedOfAttributes() {
        val subject = styled("Hello")
        subject.setAttribute(Attribute.TextAlignment(TextAlignment.TRAILING), 0, 5)
        subject.setAttribute(Attribute.FirstLineHeadIndent(10.0f), 0, 5)
        subject.setAttribute(Attribute.HeadIndent(3.0f), 0, 5)

        val spanned = subject.toSpanned()

        val alignment = spanned.getSpans(0, 5, AlignmentSpan::class.java).single()
        assertEquals(Layout.Alignment.ALIGN_OPPOSITE, alignment.alignment)
        val margin = spanned.getSpans(0, 5, LeadingMarginSpan::class.java).single()
        assertEquals(10, margin.getLeadingMargin(true))
        assertEquals(3, margin.getLeadingMargin(false))
    }

    @Test
    fun testReplacementSpan() {
        val replacement = replacementSpan(30)
        val spanned = SpannableString("ab")
        spanned.setSpan(replacement, 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val subject = MutableTypesetter(spanned, defaults())

        assertSame(replacement, subject.toSpanned().getSpans(1, 2, ReplacementSpan::class.java).single())
        assertNull(subject.getAttribute(Attribute.Name.REPLACEMENT, 0))
        assertEquals(30.0f, subject.createSimpleLine(0, 2).runs.single { it.startIndex == 1 }.width, DELTA)
    }

    @Test
    fun testTextReplacement() {
        val replacement = object : TextReplacement {
            override val ascent = 50.0f
            override val descent = 7.0f
            override val width = 30.0f
            override fun draw(canvas: Canvas) {}
        }
        val subject = styled("ab")

        subject.setAttribute(Attribute.Replacement(replacement), 1, 2)
        subject.insert(0, "xyz")

        assertEquals(Attribute.Replacement(replacement), subject.getAttribute(Attribute.Name.REPLACEMENT, 4))
        assertSame(replacement, subject.toSpanned().getSpans(4, 5, TextReplacement::class.java).single())

        val run = subject.createSimpleLine(0, 5).runs.single { it.startIndex == 4 }
        assertEquals(30.0f, run.width, DELTA)
        assertEquals(50.0f, run.ascent, DELTA)
        assertEquals(7.0f, run.descent, DELTA)
    }

    @Test
    fun testTextReplacementInASpannedText() {
        val replacement = object : TextReplacement {
            override val ascent = 50.0f
            override val descent = 7.0f
            override val width = 30.0f
            override fun draw(canvas: Canvas) {}
        }
        val spanned = SpannableString("ab")
        spanned.setSpan(replacement, 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val subject = Typesetter(spanned, defaults())

        assertEquals(30.0f, subject.createSimpleLine(0, 2).runs.single { it.startIndex == 1 }.width, DELTA)
    }

    @Test
    fun testTypesetterOfEditedText() {
        val subject = styled("Hello")
        subject.append(" world")
        subject.setAttribute(Attribute.Typeface(typeface), 5, 11)
        subject.setAttribute(Attribute.TypeSize(20.0f), 5, 11)

        val line = subject.createSimpleLine(0, 11)

        assertEquals(11, line.endIndex)
        assertTrue(line.width > 0.0f)

        val renderer = Renderer()
        renderer.typeface = typeface
        renderer.typeSize = 20.0f
        assertTrue(line.computeInkBox(renderer).width() > 0.0f)
    }

    @Test
    fun testSpannedConstructor() {
        val spanned = SpannableString("Hello")
        spanned.setSpan(TypefaceSpan(typeface), 0, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        spanned.setSpan(TypeSizeSpan(20.0f), 0, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        spanned.setSpan(ForegroundColorSpan(Color.RED), 1, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val subject = MutableTypesetter(spanned)

        assertTrue(subject.isMutable)
        assertEquals("Hello", subject.string)
        assertEquals(2, subject.getAttributes(1)!!.length)
        assertNull(subject.getAttribute(Attribute.Name.FOREGROUND_COLOR, 0))
        assertEquals(Attribute.ForegroundColor(Color.RED), subject.getAttribute(Attribute.Name.FOREGROUND_COLOR, 1))
    }

    private class Quote(private val margin: Int) : LeadingMarginSpan {
        var drawnLines = 0

        override fun getLeadingMargin(first: Boolean) = margin

        override fun drawLeadingMargin(
            c: Canvas, p: Paint, x: Int, dir: Int, top: Int, baseline: Int, bottom: Int,
            text: CharSequence, start: Int, end: Int, first: Boolean, layout: android.text.Layout?
        ) {
            drawnLines++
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
    fun testLinkOfAUrlSpan() {
        val spanned = SpannableString("Hello wide world")
        spanned.setSpan(URLSpan("https://example.com"), 6, 10, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val subject = Typesetter(spanned, defaults())
        val runs = subject.createSimpleLine(0, subject.length).runs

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
    fun testClickableSpansAreKept() {
        val clickable = object : ClickableSpan() {
            override fun onClick(widget: View) {}
        }
        val urlSubclass = object : URLSpan("https://example.com") {}
        val spanned = SpannableString("Hello wide world")
        spanned.setSpan(clickable, 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(urlSubclass, 6, 10, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val subject = Typesetter(spanned, defaults())
        val result = subject.toSpanned()

        assertSame(clickable, result.getSpans(0, 5, ClickableSpan::class.java).single())
        assertSame(urlSubclass, result.getSpans(6, 10, ClickableSpan::class.java).single())
        assertNull(subject.getAttribute(Attribute.Name.LINK, 6))
    }

    @Test
    fun testFramesOfAnEditedTextPaintBackgroundsAndMargins() {
        val quote = Quote(12)
        val highlight = Highlight()
        val spanned = SpannableString("Hello\nworld")
        spanned.setSpan(quote, 0, 6, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(highlight, 6, 11, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val subject = MutableTypesetter(spanned, defaults())
        subject.insert(0, "a ")
        draw(subject)

        assertEquals(1, quote.drawnLines)
        assertEquals(1, highlight.drawnLines)
        assertEquals(Attribute.HeadIndent(12.0f), subject.getAttribute(Attribute.Name.HEAD_INDENT, 0))
        assertSame(quote, subject.toSpanned().getSpans(0, 1, Quote::class.java).single())
    }

    @Test
    fun testIndentsOfOverlappingMarginsAreKept() {
        val outer = Quote(10)
        val inner = Quote(5)
        val spanned = SpannableString("Hello")
        spanned.setSpan(outer, 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(inner, 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val subject = Typesetter(spanned, defaults())
        val again = Typesetter(subject.toSpanned(), defaults())

        assertEquals(Attribute.LeadingMargin(inner), subject.getAttribute(Attribute.Name.LEADING_MARGIN, 0))
        assertEquals(Attribute.HeadIndent(15.0f), subject.getAttribute(Attribute.Name.HEAD_INDENT, 0))
        assertEquals(Attribute.HeadIndent(15.0f), again.getAttribute(Attribute.Name.HEAD_INDENT, 0))
    }

    @Test
    fun testSpannedTextIsMadeAgainAfterAnEdit() {
        val subject = styled("Hello")
        val first = subject.toSpanned()

        assertSame(first, subject.toSpanned())

        subject.setAttribute(Attribute.Underline(true), 0, 5)

        assertEquals(1, subject.toSpanned().getSpans(0, 5, UnderlineSpan::class.java).size)
        assertTrue(first.getSpans(0, 5, UnderlineSpan::class.java).isEmpty())
    }
}

