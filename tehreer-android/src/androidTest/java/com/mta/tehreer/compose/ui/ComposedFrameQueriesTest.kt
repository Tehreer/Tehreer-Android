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

package com.mta.tehreer.compose.ui

import com.mta.tehreer.layout.Attribute
import com.mta.tehreer.layout.ComposedFrame
import com.mta.tehreer.layout.FrameResolver
import com.mta.tehreer.layout.Typesetter
import com.mta.tehreer.util.TypefaceStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposedFrameQueriesTest {
    private companion object {
        const val DELTA = 0.05f
    }

    private fun frameOf(text: String): ComposedFrame {
        val attributes = listOf(Attribute.Typeface(TypefaceStore.nafeesWeb), Attribute.TypeSize(32.0f))
        val resolver = FrameResolver()
        resolver.typesetter = Typesetter(text, attributes)
        resolver.frameWidth = 2000.0f

        return resolver.createFrame(0, text.length)
    }

    @Test
    fun runsThatTouchAreInOneSelectionRect() {
        // Given
        val text = "اردو (glyphs) اردو"
        val frame = frameOf(text)
        val from = text.indexOf('(')
        val to = text.indexOf(')') + 1
        val line = frame.lines.single()
        val edges = line.getVisualEdges(from, to)

        // When
        val rects = frame.selectionRects(from, to)

        // Then
        assertTrue("The range must be in more than one run", edges.size > 2)
        assertEquals(1, rects.size)
        assertEquals(line.originX + edges.first(), rects[0].left, DELTA)
        assertEquals(line.originX + edges.last(), rects[0].right, DELTA)
    }

    @Test
    fun selectionRectsLeaveOutTheTrailingWhitespace() {
        // Given
        for (text in listOf("glyphs and glyphs   ", "اردو زبان   ")) {
            val frame = frameOf(text)
            val line = frame.lines.single()
            val isRTL = line.paragraphLevel.toInt() and 1 == 1
            assertTrue(line.trailingWhitespaceExtent > 0.0f)

            // When
            val rect = frame.selectionRects(0, text.length).single()
            val whitespace = frame.selectionRects(text.length - 2, text.length)

            // Then
            val left = line.originX + if (isRTL) line.trailingWhitespaceExtent else 0.0f
            assertEquals(left, rect.left, DELTA)
            assertEquals(line.width - line.trailingWhitespaceExtent, rect.width(), DELTA)
            assertTrue(whitespace.isEmpty())
        }
    }

    @Test
    fun piecesThatAreApartHaveTheirOwnSelectionRects() {
        // Given
        val text = "اردو glyphs"
        val frame = frameOf(text)

        // When
        val rects = frame.selectionRects(2, text.indexOf('g') + 2)

        // Then
        assertEquals(2, rects.size)
        assertTrue(rects[0].right < rects[1].left)
    }
}
