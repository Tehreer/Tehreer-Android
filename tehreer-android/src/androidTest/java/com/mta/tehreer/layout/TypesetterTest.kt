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

import android.content.Context
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.text.Layout
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.AlignmentSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.ReplacementSpan
import android.text.style.ScaleXSpan
import android.text.style.StrikethroughSpan
import android.text.style.TextAppearanceSpan
import android.text.style.URLSpan
import android.text.style.UnderlineSpan
import android.view.View
import androidx.test.platform.app.InstrumentationRegistry
import com.mta.tehreer.layout.style.DecorationColorSpan
import com.mta.tehreer.layout.style.FontFeaturesSpan
import com.mta.tehreer.layout.style.TypeSizeSpan
import com.mta.tehreer.layout.style.TypefaceSpan
import com.mta.tehreer.sfnt.FontFeature
import com.mta.tehreer.sfnt.SfntTag
import com.mta.tehreer.util.FontFileStore
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class TypesetterTest {
    private companion object {
        const val STRING = "Hello wide world"
    }

    private val typeface = FontFileStore.sudo.typefaces[0]

    private fun spanned(): SpannableStringBuilder {
        val spanned = SpannableStringBuilder(STRING)
        spanned.setSpan(TypefaceSpan(typeface), 0, STRING.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        spanned.setSpan(TypeSizeSpan(20.0f), 0, STRING.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        spanned.setSpan(ForegroundColorSpan(Color.RED), 6, 10, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(UnderlineSpan(), 6, 10, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        return spanned
    }

    private fun namesOf(run: AttributeRun): List<Attribute.Name> = run.attributes.map { it.name }

    @Test
    fun stringText() {
        // When
        val subject = Typesetter(STRING)

        // Then
        assertEquals(STRING.length, subject.length)
        assertEquals(STRING, subject.string)
        assertEquals(STRING, subject.toString())
        assertFalse(subject.isMutable)
    }

    @Test
    fun stringTextHasNoAttributes() {
        // When
        val run = Typesetter(STRING).getAttributes(0)!!

        // Then
        assertTrue(run.attributes.isEmpty())
        assertEquals(STRING.length, run.length)
    }

    @Test
    fun stringTextWithDefaultAttributes() {
        // When
        val subject = Typesetter(STRING, listOf(Attribute.Typeface(typeface), Attribute.TypeSize(20.0f)))

        // Then
        assertTrue(subject.getAttributes(0)!!.attributes.isEmpty())
        assertTrue(subject.createSimpleLine(0, subject.length).width > 0.0f)
    }

    @Test
    fun emptyText() {
        // When
        val subject = Typesetter("")

        // Then
        assertEquals(0, subject.length)
        assertEquals("", subject.string)
        assertNull(subject.getAttributes(0))
    }

    @Test
    fun substring() {
        // Given
        val subject = Typesetter(STRING)

        // Then
        assertEquals("wide", subject.getString(6, 10))
        assertEquals("", subject.getString(3, 3))
    }

    @Test(expected = IllegalArgumentException::class)
    fun substringOutOfRange() {
        // When
        Typesetter(STRING).getString(0, STRING.length + 1)
    }

    @Test
    fun spannedText() {
        // When
        val subject = Typesetter(spanned())

        // Then
        assertEquals(STRING, subject.string)
        assertFalse(subject.isMutable)
    }

    @Test
    fun attributesOfSpannedText() {
        // Given
        val subject = Typesetter(spanned())

        // When
        val first = subject.getAttributes(0)!!
        val second = subject.getAttributes(6)!!

        // Then
        assertEquals(6, first.length)
        assertTrue(namesOf(first).contains(Attribute.Name.TYPEFACE))
        assertTrue(namesOf(first).contains(Attribute.Name.TYPE_SIZE))
        assertFalse(namesOf(first).contains(Attribute.Name.FOREGROUND_COLOR))

        assertEquals(4, second.length)
        assertTrue(second.attributes.contains(Attribute.ForegroundColor(Color.RED)))
        assertTrue(second.attributes.contains(Attribute.Underline(true)))
        assertTrue(second.attributes.contains(Attribute.TypeSize(20.0f)))
        assertSame(typeface, second.attributes.filterIsInstance<Attribute.Typeface>().single().typeface)

        assertEquals(STRING.length - 10, subject.getAttributes(10)!!.length)
        assertNull(subject.getAttributes(STRING.length))
        assertNull(subject.getAttributes(-1))
    }

    @Test
    fun copyIsImmutableAndEqual() {
        // Given
        val subject = Typesetter(spanned())

        // When
        val copy = subject.copy()

        // Then
        assertNotSame(subject, copy)
        assertFalse(copy.isMutable)
        assertEquals(subject.string, copy.string)
        assertEquals(subject.getAttributes(6)!!.length, copy.getAttributes(6)!!.length)
        assertSame(typeface, copy.getAttributes(0)!!.attributes.filterIsInstance<Attribute.Typeface>().single().typeface)
    }

    @Test
    fun mutableCopyIsIndependent() {
        // Given
        val subject = Typesetter(spanned())

        // When
        val copy = subject.mutableCopy()
        copy.append("!")

        // Then
        assertTrue(copy.isMutable)
        assertEquals(STRING + "!", copy.string)
        assertEquals(STRING, subject.string)
    }

    @Test
    fun linesOfSpannedText() {
        // Given
        val subject = Typesetter(spanned())

        // When
        val line = subject.createSimpleLine(0, STRING.length)

        // Then
        assertEquals(STRING.length, line.endIndex)
        assertEquals(STRING, subject.toSpanned().toString())
        assertSame(typeface, line.runs[0].typeface)
    }

    @Test
    fun threadsGetTheSameSpannedText() {
        // Given
        val subject = Typesetter(spanned())
        val start = CountDownLatch(1)
        val results = ConcurrentLinkedQueue<Spanned>()
        val threads = List(8) {
            thread {
                start.await()
                results.add(subject.toSpanned())
            }
        }

        // When
        start.countDown()
        threads.forEach { it.join() }

        // Then
        assertEquals(8, results.size)
        results.forEach { assertSame(subject.toSpanned(), it) }
    }

    @Test
    fun spannedOfCopyIsMadeOfAttributes() {
        // When
        val copy = Typesetter(spanned()).mutableCopy().copy()

        // Then
        assertEquals(STRING, copy.toSpanned().toString())
        assertSame(copy.toSpanned(), copy.toSpanned())
        assertEquals(1, copy.toSpanned().getSpans(0, copy.length, UnderlineSpan::class.java).size)
    }

    @Test
    fun linesKeepTheTextAsItWas() {
        // Given
        val subject = Typesetter(spanned()).mutableCopy()
        val line = subject.createSimpleLine(0, STRING.length)

        // When
        subject.append(" and more")

        // Then
        assertEquals(STRING.length, line.endIndex)
        assertEquals(STRING + " and more", subject.string)
        assertSame(typeface, line.runs[0].typeface)
        assertEquals(STRING.length + 9, subject.createSimpleLine(0, subject.length).endIndex)
    }

    @Test
    fun typesetterOfEmptySpannedIsEmpty() {
        // Given
        val defaults = listOf(Attribute.Typeface(typeface), Attribute.TypeSize(20.0f))
        val styled = SpannableStringBuilder("")
        styled.setSpan(UnderlineSpan(), 0, 0, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        styled.setSpan(LeadingMarginSpan.Standard(10), 0, 0, Spanned.SPAN_INCLUSIVE_INCLUSIVE)

        for (spanned in listOf(SpannableStringBuilder(""), styled)) {
            // When
            val subject = Typesetter(spanned, defaults)
            val withoutTypeface = Typesetter(spanned)

            // Then
            assertEquals(0, subject.length)
            assertEquals("", subject.string)
            assertNull(subject.getAttributes(0))
            assertEquals("", subject.toSpanned().toString())
            assertEquals(defaults, subject.defaultAttributes)
            assertEquals(Typesetter("", defaults), subject)
            assertEquals(0, withoutTypeface.length)
        }
    }

    @Test(expected = IllegalStateException::class)
    fun copyInBatchFails() {
        // Given
        val subject = Typesetter(spanned()).mutableCopy()

        // When
        subject.beginEditing()
        subject.copy()
    }

    @Test(expected = RuntimeException::class)
    fun lineInBatchFails() {
        // Given
        val subject = Typesetter(spanned()).mutableCopy()

        // When
        subject.beginEditing()
        subject.createSimpleLine(0, STRING.length)
    }

    @Test
    fun graphemeBoundaries() {
        // Given
        val subject = Typesetter("a\u0301b\uD83D\uDE00c")

        // Then
        assertEquals(2, subject.findBoundary(0, BoundaryType.GRAPHEME, BoundaryDirection.FORWARD))
        assertEquals(3, subject.findBoundary(2, BoundaryType.GRAPHEME, BoundaryDirection.FORWARD))
        assertEquals(5, subject.findBoundary(3, BoundaryType.GRAPHEME, BoundaryDirection.FORWARD))
        assertEquals(3, subject.findBoundary(5, BoundaryType.GRAPHEME, BoundaryDirection.BACKWARD))
        assertEquals(0, subject.findBoundary(1, BoundaryType.GRAPHEME, BoundaryDirection.BACKWARD))
        assertEquals(BoundaryRange(3, 5), subject.getBoundaryRange(4, BoundaryType.GRAPHEME))
    }

    @Test
    fun wordBoundaries() {
        // Given
        val subject = Typesetter(STRING)

        // Then
        assertEquals(5, subject.findBoundary(0, BoundaryType.WORD, BoundaryDirection.FORWARD))
        assertEquals(6, subject.findBoundary(5, BoundaryType.WORD, BoundaryDirection.FORWARD))
        assertEquals(6, subject.findBoundary(8, BoundaryType.WORD, BoundaryDirection.BACKWARD))
        assertEquals(BoundaryRange(6, 10), subject.getBoundaryRange(7, BoundaryType.WORD))
        assertEquals(BoundaryRange(5, 6), subject.getBoundaryRange(5, BoundaryType.WORD))
    }

    @Test
    fun paragraphBoundaries() {
        // Given
        val subject = Typesetter("one\ntwo\nthree")

        // Then
        assertEquals(4, subject.findBoundary(0, BoundaryType.PARAGRAPH, BoundaryDirection.FORWARD))
        assertEquals(8, subject.findBoundary(4, BoundaryType.PARAGRAPH, BoundaryDirection.FORWARD))
        assertEquals(4, subject.findBoundary(7, BoundaryType.PARAGRAPH, BoundaryDirection.BACKWARD))
        assertEquals(BoundaryRange(4, 8), subject.getBoundaryRange(5, BoundaryType.PARAGRAPH))
    }

    @Test
    fun boundariesAtTheEnds() {
        // Given
        val subject = Typesetter(STRING)

        // Then
        assertNull(subject.findBoundary(0, BoundaryType.WORD, BoundaryDirection.BACKWARD))
        assertNull(subject.findBoundary(STRING.length, BoundaryType.WORD, BoundaryDirection.FORWARD))
        assertEquals(STRING.length, subject.findBoundary(STRING.length - 1, BoundaryType.GRAPHEME, BoundaryDirection.FORWARD))
        assertEquals(BoundaryRange(STRING.length, STRING.length), subject.getBoundaryRange(STRING.length, BoundaryType.WORD))
    }

    @Test
    fun boundariesOutOfRange() {
        // Given
        val subject = Typesetter(STRING)

        // Then
        assertNull(subject.findBoundary(-1, BoundaryType.WORD, BoundaryDirection.FORWARD))
        assertNull(subject.findBoundary(STRING.length + 1, BoundaryType.WORD, BoundaryDirection.BACKWARD))
        assertNull(subject.getBoundaryRange(STRING.length + 1, BoundaryType.WORD))
    }

    @Test
    fun boundariesNeedNoTypeface() {
        // Given
        val subject = MutableTypesetter("two words")

        // Then
        assertEquals(3, subject.findBoundary(0, BoundaryType.WORD, BoundaryDirection.FORWARD))
    }

    @Test
    fun boundariesAfterEdits() {
        // Given
        val subject = MutableTypesetter(STRING)

        // When
        subject.insert(0, "Oh ")

        // Then
        assertEquals(2, subject.findBoundary(0, BoundaryType.WORD, BoundaryDirection.FORWARD))
        assertEquals(BoundaryRange(3, 8), subject.getBoundaryRange(4, BoundaryType.WORD))
    }

    @Test
    fun boundariesInBatchAreUnavailable() {
        // Given
        val subject = MutableTypesetter(STRING)

        // When
        subject.beginEditing()

        // Then
        assertNull(subject.findBoundary(0, BoundaryType.WORD, BoundaryDirection.FORWARD))
        assertNull(subject.getBoundaryRange(0, BoundaryType.WORD))

        // When
        subject.endEditing()

        // Then
        assertEquals(5, subject.findBoundary(0, BoundaryType.WORD, BoundaryDirection.FORWARD))
    }

    private val defaults = listOf(Attribute.Typeface(typeface), Attribute.TypeSize(20.0f))

    private fun replacement() = object : ReplacementSpan() {
        var seen: String? = null

        override fun getSize(
            paint: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?
        ): Int {
            seen = text.substring(start, end) + "/" + text.length

            return 30
        }

        override fun draw(
            canvas: Canvas, text: CharSequence, start: Int, end: Int,
            x: Float, top: Int, y: Int, bottom: Int, paint: Paint
        ) {}
    }

    private fun linked(url: String, span: Any): SpannableString {
        val spanned = SpannableString("Hello wide world")
        spanned.setSpan(URLSpan(url), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(span, 6, 7, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        return spanned
    }

    @Test
    fun typesettersWithTheSameContentAreEqual() {
        // Given
        val span = replacement()
        val first = Typesetter(linked("https://example.com", span), defaults)
        val second = Typesetter(linked("https://example.com", span), defaults)

        // Then
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertEquals(first, second.mutableCopy())
    }

    @Test
    fun typesettersWithDifferentContentAreNotEqual() {
        // Given
        val span = replacement()
        val subject = Typesetter(linked("https://example.com", span), defaults)

        // Then
        assertNotEquals(subject, Typesetter(linked("https://example.org", span), defaults))
        assertNotEquals(subject, Typesetter(linked("https://example.com", replacement()), defaults))
        assertNotEquals(
            subject, Typesetter(linked("https://example.com", span), defaults + Attribute.Underline(true))
        )

        // When
        val edited = subject.mutableCopy()
        edited.setAttribute(Attribute.ForegroundColor(Color.RED), 0, 1)

        // Then
        assertNotEquals(subject, edited)
    }

    @Test
    fun typesettersWithTheSameAttachmentAreEqual() {
        // Given
        val attachment = object : ViewAttachment() {
            override val height = 40
            override fun createView(context: Context) = View(context)
        }
        val spanned = SpannableString("\uFFFC")
        spanned.setSpan(attachment, 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // Then
        assertEquals(Typesetter(spanned, defaults), Typesetter(spanned, defaults))
    }

    private fun appearance(): SpannableString {
        val context = InstrumentationRegistry.getInstrumentation().context
        val spanned = SpannableString("Hello")
        spanned.setSpan(
            TextAppearanceSpan(context, com.mta.tehreer.test.R.style.FontFeaturesOnly),
            0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        return spanned
    }

    private fun features(tag: String, value: Int) =
        FontFeature(SfntTag.make(tag), value)

    @Test
    fun fontFeaturesOfATextAppearanceSpan() {
        // Given
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)

        // When
        val subject = Typesetter(appearance(), defaults)
        val run = subject.createSimpleLine(0, 5).runs.single()

        // Then
        assertEquals(
            Attribute.FontFeatures(setOf(features("smcp", 1), features("liga", 0))),
            subject.getAttribute(Attribute.Name.FONT_FEATURES, 0)
        )
        // The appearance says nothing about the size and the typeface, so they stay.
        assertEquals(20.0f, run.typeSize)
        assertEquals(typeface, run.typeface)
    }

    @Test
    fun fontFeaturesSpanIsKeptOverATextAppearanceSpan() {
        // Given
        val set = setOf(features("tnum", 1))
        val spanned = appearance()
        spanned.setSpan(FontFeaturesSpan(set), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = Typesetter(spanned, defaults)

        // Then
        assertEquals(Attribute.FontFeatures(set), subject.getAttribute(Attribute.Name.FONT_FEATURES, 0))
    }

    @Test
    fun absoluteSizeSpanInDipIsScaledByTheDensity() {
        // Given
        val density = Resources.getSystem().displayMetrics.density
        assumeTrue(density != 1.0f)
        val spanned = SpannableString("Hello")
        spanned.setSpan(AbsoluteSizeSpan(16, true), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = Typesetter(spanned, defaults)

        // Then
        assertEquals(Attribute.TypeSize(16 * density), subject.getAttribute(Attribute.Name.TYPE_SIZE, 0))
    }

    @Test
    fun absoluteSizeSpanInPixelsIsNotScaled() {
        // Given
        val spanned = SpannableString("Hello")
        spanned.setSpan(AbsoluteSizeSpan(16), 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = Typesetter(spanned, defaults)

        // Then
        assertEquals(Attribute.TypeSize(16.0f), subject.getAttribute(Attribute.Name.TYPE_SIZE, 0))
    }

    @Test
    fun aReplacementSpanThatAnotherSpanSplitsIsOneReplacement() {
        // Given
        val spanned = SpannableString("Hello")
        spanned.setSpan(replacement(), 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(AbsoluteSizeSpan(40), 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        // When
        val subject = Typesetter(spanned, defaults)

        // Then
        assertEquals(
            subject.getAttribute(Attribute.Name.REPLACEMENT, 0),
            subject.getAttribute(Attribute.Name.REPLACEMENT, 1)
        )
    }

    @Test
    fun aReplacementSpanIsGivenTheCharactersThatItReplaces() {
        // Given
        val span = replacement()

        // When
        val subject = Typesetter(linked("https://example.com", span), defaults)
        subject.createSimpleLine(0, subject.length)

        // Then
        assertEquals("w/1", span.seen)
    }
}

