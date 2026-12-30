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

import android.graphics.RectF
import com.mta.tehreer.sfnt.SfntTag
import com.mta.tehreer.util.FontFileStore
import com.mta.tehreer.util.TypefaceStore
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TypefaceTest {
    private val typeface = FontFileStore.sudo.typefaces[0]

    @Test
    fun isVariableFollowsVariationAxes() {
        // Then
        // Sudo is a variable font, while NafeesWeb is not.
        assertTrue(typeface.isVariable)
        assertTrue(typeface.variationAxes != null)
        assertFalse(TypefaceStore.nafeesWeb.isVariable)
        assertTrue(TypefaceStore.nafeesWeb.variationAxes == null)
    }

    @Test
    fun variationInstanceIsVariable() {
        // Given
        val axes = typeface.variationAxes!!

        // When
        val instance = typeface.getVariationInstance(FloatArray(axes.size) { axes[it].defaultValue })!!

        // Then
        assertTrue(instance.isVariable)
    }

    @Test
    fun variationInstanceKeepsItsCoordinatesAsGiven() {
        // Given
        val axes = typeface.variationAxes!!
        val limits = FloatArray(axes.size) { axes[it].maxValue }
        val beyond = FloatArray(axes.size) { axes[it].maxValue + 100.5f }
        val glyphId = typeface.getGlyphId('a'.code)

        // When
        val instance = typeface.getVariationInstance(beyond)!!
        val limited = typeface.getVariationInstance(limits)!!

        // Then
        assertArrayEquals(beyond, instance.variationCoordinates, 0.0f)
        // The glyphs are those of the limited coordinates.
        val expected = RectF().also { limited.getGlyphPath(glyphId, 1000.0f, null).computeBounds(it, true) }
        val actual = RectF().also { instance.getGlyphPath(glyphId, 1000.0f, null).computeBounds(it, true) }
        val regular = RectF().also { typeface.getGlyphPath(glyphId, 1000.0f, null).computeBounds(it, true) }
        assertEquals(expected, actual)
        assertNotEquals(regular, actual)
    }

    @Test
    fun variationCoordinatesCannotBeChangedThroughTheirArrays() {
        // Given
        val given = floatArrayOf(1.0f, 900.0f)
        val instance = typeface.getVariationInstance(given)!!

        // When
        given.fill(0.0f)
        instance.variationCoordinates!!.fill(0.0f)

        // Then
        assertArrayEquals(floatArrayOf(1.0f, 900.0f), instance.variationCoordinates, 0.0f)
    }

    @Test
    fun derivedInstancesHaveTheRightCoordinates() {
        // Given
        val rocher = FontFileStore.rocherColor.typefaces[0]
        val original = rocher.variationCoordinates!!
        val beyond = FloatArray(original.size) { rocher.variationAxes!![it].maxValue + 50.0f }
        val other = FloatArray(original.size) { rocher.variationAxes!![it].minValue }
        val colors = rocher.associatedColors!!

        // When
        val variation = rocher.getVariationInstance(beyond)!!
        val colorOfVariation = variation.getColorInstance(colors)!!
        val colorOfOriginal = rocher.getColorInstance(colors)!!
        val variationOfVariation = variation.getVariationInstance(other)!!

        // Then
        assertArrayEquals(beyond, colorOfVariation.variationCoordinates, 0.0f)
        assertArrayEquals(original, colorOfOriginal.variationCoordinates, 0.0f)
        assertArrayEquals(other, variationOfVariation.variationCoordinates, 0.0f)
        assertArrayEquals(original, rocher.variationCoordinates, 0.0f)
    }

    @Test
    fun variantGlyphIdIsZeroWithoutVariant() {
        // Then
        // The font has no variation sequences, so the variant is the missing glyph.
        assertEquals(0, typeface.getVariantGlyphId('a'.code, 0xFE00))
        assertNotEquals(0, typeface.getGlyphId('a'.code))
    }

    @Test
    fun styleNameIsNotEmpty() {
        // Then
        assertTrue(typeface.styleName.isNotEmpty())
    }

    @Test
    fun tableDataIsReadWholeOrInPart() {
        // Given
        val nafeesWeb = TypefaceStore.nafeesWeb
        val tag = SfntTag.make("head")

        // When
        val data = nafeesWeb.getTableData(tag)!!
        val magicNumber = nafeesWeb.getTableData(tag, 12, 4)

        // Then
        assertEquals(54, data.size)
        assertEquals(54, nafeesWeb.getTableSize(tag))
        assertArrayEquals(byteArrayOf(0x5F, 0x0F, 0x3C, 0xF5.toByte()), magicNumber)
        assertArrayEquals(data.copyOfRange(12, 16), magicNumber)
    }

    @Test
    fun missingTableHasNoData() {
        // Given
        val tag = SfntTag.make("ZZZZ")

        // Then
        assertNull(TypefaceStore.nafeesWeb.getTableData(tag))
        assertEquals(0, TypefaceStore.nafeesWeb.getTableSize(tag))
    }

    @Test
    fun glyphNameComesFromTheFont() {
        // Then
        assertEquals(".notdef", TypefaceStore.nafeesWeb.getGlyphName(0))
    }
}
