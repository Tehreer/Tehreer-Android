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

class NamedStyleTest {
    @Test
    fun equalsByValues() {
        // Given
        val style = NamedStyle("Bold", listOf(0.0f, 700.0f), null)
        val same = NamedStyle("Bold", listOf(0.0f, 700.0f), null)
        val other = style.copy(coordinates = listOf(1.0f, 700.0f))

        // Then
        assertEquals(style, same)
        assertEquals(style.hashCode(), same.hashCode())
        assertNotEquals(style, other)
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesEmptyCoordinates() {
        // Given
        val style = NamedStyle("Bold", listOf(0.0f, 700.0f), null)

        // When
        style.copy(coordinates = emptyList())
    }
}
