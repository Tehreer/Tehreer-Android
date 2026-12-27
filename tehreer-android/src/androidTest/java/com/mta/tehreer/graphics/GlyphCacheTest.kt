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
package com.mta.tehreer.graphics

import android.graphics.Bitmap
import android.graphics.Canvas
import com.mta.tehreer.collections.FloatList
import com.mta.tehreer.collections.IntList
import com.mta.tehreer.collections.PointList
import com.mta.tehreer.util.TypefaceStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphCacheTest {
    @Test
    fun capacityOfNewCache() {
        // When
        val subject = GlyphCache(4096L)

        // Then
        assertEquals(4096L, subject.capacity)
        assertEquals(0L, subject.size)
    }

    @Test
    fun defaultCache() {
        // Then
        assertSame(GlyphCache.default, GlyphCache.default)
        assertEquals(8L * 1024L * 1024L, GlyphCache.default.capacity)
    }

    @Test
    fun capacityProperty() {
        // Given
        val subject = GlyphCache(4096L)

        // When
        subject.capacity = 8192L

        // Then
        assertEquals(8192L, subject.capacity)
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeCapacityIsRejected() {
        // When
        GlyphCache(-1L)
    }

    @Test
    fun sizeGrowsAndClearDropsEverything() {
        // Given
        val subject = GlyphCache(1024L * 1024L)
        val renderer = Renderer()
        renderer.typeface = TypefaceStore.nafeesWeb
        renderer.typeSize = 32.0f
        renderer.glyphCache = subject

        val glyphId = renderer.typeface!!.getGlyphId('ت'.code)

        // When
        renderer.getGlyphImage(glyphId)
        val size = subject.size

        // Then
        assertTrue(size > 0L)

        // When
        subject.clear()

        // Then
        assertEquals(0L, subject.size)
    }

    @Test
    fun sizeIncludesTheBitmapOfAGlyph() {
        // Given
        val subject = GlyphCache(1024L * 1024L)
        val renderer = Renderer()
        renderer.typeface = TypefaceStore.nafeesWeb
        renderer.typeSize = 32.0f
        renderer.glyphCache = subject

        val glyphId = renderer.typeface!!.getGlyphId('ت'.code)
        val image = renderer.getGlyphImage(glyphId)!!
        val size = subject.size

        // When
        image.bitmap
        renderer.getGlyphImage(glyphId)

        // Then
        assertEquals(size + image.width * image.height, subject.size)
    }

    @Test
    fun drawnGlyphsStayWithinTheCapacity() {
        // Given
        val subject = GlyphCache(16L * 1024L)
        val renderer = Renderer()
        renderer.typeface = TypefaceStore.nafeesWeb
        renderer.typeSize = 64.0f
        renderer.glyphCache = subject

        val glyphIds = IntArray(40) { it + 20 }
        val canvas = Canvas(Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888))

        // When
        renderer.drawGlyphs(
            canvas,
            IntList.of(*glyphIds),
            PointList.of(*FloatArray(glyphIds.size * 2)),
            FloatList.of(*FloatArray(glyphIds.size))
        )

        // Then
        assertTrue(subject.size > 0L)
        assertTrue(subject.size <= subject.capacity)
    }

    @Test
    fun shrinkingCapacityDropsGlyphs() {
        // Given
        val subject = GlyphCache(1024L * 1024L)
        val renderer = Renderer()
        renderer.typeface = TypefaceStore.nafeesWeb
        renderer.typeSize = 32.0f
        renderer.glyphCache = subject

        // When
        renderer.getGlyphImage(renderer.typeface!!.getGlyphId('ت'.code))

        // Then
        assertTrue(subject.size > 0L)

        // When
        subject.capacity = 0L

        // Then
        assertEquals(0L, subject.size)
    }
}
