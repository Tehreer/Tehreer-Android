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

package com.mta.tehreer.font

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ColorPaletteTest {
    @Test
    fun equalsByValues() {
        // Given
        val palette = ColorPalette("Dark", ColorPalette.USABLE_WITH_DARK_BACKGROUND, listOf(1, 2))
        val same = ColorPalette("Dark", ColorPalette.USABLE_WITH_DARK_BACKGROUND, listOf(1, 2))
        val other = palette.copy(colors = listOf(2, 1))

        // Then
        assertEquals(palette, same)
        assertEquals(palette.hashCode(), same.hashCode())
        assertNotEquals(palette, other)
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesEmptyColors() {
        // Given
        val palette = ColorPalette("Dark", ColorPalette.USABLE_WITH_DARK_BACKGROUND, listOf(1, 2))

        // When
        palette.copy(colors = emptyList())
    }
}
