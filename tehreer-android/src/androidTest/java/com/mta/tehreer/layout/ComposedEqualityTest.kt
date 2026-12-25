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

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.SpannableString
import android.text.Spanned
import android.text.style.LineBackgroundSpan
import android.text.style.URLSpan
import com.mta.tehreer.util.TypefaceStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ComposedEqualityTest {
    private val defaults = listOf(
        Attribute.Typeface(TypefaceStore.nafeesWeb),
        Attribute.TypeSize(20.0f)
    )

    private fun frame(typesetter: Typesetter): ComposedFrame {
        val resolver = FrameResolver()
        resolver.typesetter = typesetter
        resolver.frameWidth = 1000.0f
        resolver.frameHeight = 1000.0f

        return resolver.createFrame(0, typesetter.length)
    }

    private fun spanned(text: String, span: Any): SpannableString {
        val spanned = SpannableString(text)
        spanned.setSpan(span, 0, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        return spanned
    }

    private fun highlight() = object : LineBackgroundSpan {
        override fun drawBackground(
            canvas: Canvas, paint: Paint, left: Int, right: Int, top: Int, baseline: Int, bottom: Int,
            text: CharSequence, start: Int, end: Int, lineNumber: Int
        ) {}
    }

    private fun assertEqualContent(first: Any, second: Any) {
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    fun testFramesOfEqualTextsAreEqual() {
        val span = highlight()
        val first = frame(Typesetter(spanned("Hello wide world", span), defaults))
        val second = frame(Typesetter(spanned("Hello wide world", span), defaults))

        assertEqualContent(first, second)
        assertEqualContent(first.lines[0], second.lines[0])
        assertEqualContent(first.lines[0].runs[0], second.lines[0].runs[0])
    }

    @Test
    fun testLinesOfDifferentTextsAreNotEqual() {
        val first = Typesetter("Hello", defaults).createSimpleLine(0, 5)
        val second = Typesetter("Hellp", defaults).createSimpleLine(0, 5)

        assertNotEquals(first, second)
        assertNotEquals(first.runs[0], second.runs[0])
    }

    @Test
    fun testRunsWithDifferentLooksAreNotEqual() {
        val plain = Typesetter("Hello", defaults).createSimpleLine(0, 5).runs[0]
        val attributes = listOf(
            Attribute.ForegroundColor(Color.RED),
            Attribute.Obliqueness(0.25f),
            Attribute.Underline(true),
            Attribute.Link("https://example.com")
        )

        for (attribute in attributes) {
            val changed = Typesetter("Hello", defaults + attribute).createSimpleLine(0, 5).runs[0]

            assertNotEquals(attribute.toString(), plain, changed)
        }
    }

    @Test
    fun testRunsWithDifferentLinksAreNotEqual() {
        val first = Typesetter(spanned("Hello", URLSpan("https://example.com")), defaults)
        val second = Typesetter(spanned("Hello", URLSpan("https://example.org")), defaults)

        assertNotEquals(first.createSimpleLine(0, 5), second.createSimpleLine(0, 5))
    }

    @Test
    fun testFramesThatPaintDifferentBackgroundsAreNotEqual() {
        val first = frame(Typesetter(spanned("Hello", highlight()), defaults))
        val second = frame(Typesetter(spanned("Hello", highlight()), defaults))

        assertEquals(first.lines, second.lines)
        assertNotEquals(first, second)
    }

    @Test
    fun testAnEditDoesNotChangeTheLinesMadeBefore() {
        val typesetter = MutableTypesetter("Hello", defaults)
        val before = typesetter.createSimpleLine(0, 5)

        typesetter.replace(4, 5, "p")
        val after = typesetter.createSimpleLine(0, 5)

        assertEquals("Hellp", typesetter.string)
        assertNotEquals(before, after)
        assertEquals(before, Typesetter("Hello", defaults).createSimpleLine(0, 5))
    }
}
