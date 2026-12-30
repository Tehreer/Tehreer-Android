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

import com.mta.tehreer.util.FontFileStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TypefaceManagerTest {
    private val typeface = FontFileStore.sudo.typefaces.get(0)

    @After
    fun tearDown() {
        runCatching { TypefaceManager.unregisterTypeface(typeface) }
    }

    @Test
    fun tagLookup() {
        // When
        TypefaceManager.registerTypeface(typeface, 4001)

        // Then
        assertSame(typeface, TypefaceManager.getTypeface(4001))
        assertEquals(4001, TypefaceManager.getTypefaceTag(typeface))
        assertNull(TypefaceManager.getTypeface(4002))
    }

    @Test(expected = IllegalArgumentException::class)
    fun registeringTwiceFails() {
        // Given
        TypefaceManager.registerTypeface(typeface, 4001)

        // When
        TypefaceManager.registerTypeface(typeface, 4002)
    }

    @Test
    fun unregister() {
        // Given
        TypefaceManager.registerTypeface(typeface, 4001)

        // When
        TypefaceManager.unregisterTypeface(typeface)

        // Then
        assertNull(TypefaceManager.getTypeface(4001))
        assertTrue(TypefaceManager.getAvailableTypefaces().none { it === typeface })
    }

    @Test
    fun familyMatching() {
        // Given
        TypefaceManager.registerTypeface(typeface)

        // When
        val family = TypefaceManager.getTypeFamily(typeface.familyName.uppercase())!!

        // Then
        assertTrue(family.typefaces.contains(typeface))
        assertSame(
            typeface,
            TypefaceManager.getTypefaceByStyle(
                typeface.familyName, TypeWidth.NORMAL, TypeWeight.REGULAR, TypeSlope.PLAIN
            )
        )
        assertSame(typeface, TypefaceManager.getTypefaceByName(typeface.fullName))
    }

    @Test
    fun familyIdLookup() {
        // When
        TypefaceManager.registerTypeface(typeface, 4001, 77)

        // Then
        assertEquals(77, TypefaceManager.getTypefaceFamilyId(typeface))
    }

    @Test
    fun matchingByFamilyId() {
        // Given
        TypefaceManager.registerTypeface(typeface, 4001, 77)

        // When
        val match = TypefaceManager.getTypefaceByFamilyId(
            77, TypeWidth.NORMAL, TypeWeight.REGULAR, TypeSlope.PLAIN
        )
        val unknown = TypefaceManager.getTypefaceByFamilyId(
            78, TypeWidth.NORMAL, TypeWeight.REGULAR, TypeSlope.PLAIN
        )

        // Then
        assertSame(typeface, match)
        assertNull(unknown)
    }

    @Test
    fun zeroIsNotAFamilyId() {
        // Given
        TypefaceManager.registerTypeface(typeface)

        // When
        val match = TypefaceManager.getTypefaceByFamilyId(
            0, TypeWidth.NORMAL, TypeWeight.REGULAR, TypeSlope.PLAIN
        )

        // Then
        assertNull(match)
    }

    @Test
    fun familiesOfDifferentIdsAreNotEqual() {
        // Given
        fun familyOf(id: Int): TypeFamily {
            TypefaceManager.registerTypeface(typeface, 4001, id)
            val family = TypefaceManager.getTypeFamily(typeface.familyName)!!
            TypefaceManager.unregisterTypeface(typeface)

            return family
        }

        // When
        val first = familyOf(77)
        val same = familyOf(77)
        val other = familyOf(78)

        // Then
        assertEquals(first, same)
        assertEquals(first.hashCode(), same.hashCode())
        assertNotEquals(first, other)
    }

    @Test
    fun familyIdIsZeroWithoutOne() {
        // When
        TypefaceManager.registerTypeface(typeface)

        // Then
        assertEquals(0, TypefaceManager.getTypefaceFamilyId(typeface))
    }

    @Test(expected = IllegalArgumentException::class)
    fun familyIdOfUnregisteredTypefaceFails() {
        // When
        TypefaceManager.getTypefaceFamilyId(typeface)
    }
}
