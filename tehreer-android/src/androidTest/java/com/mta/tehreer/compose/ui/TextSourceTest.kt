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

import com.mta.tehreer.layout.MutableTypesetter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TextSourceTest {
    @Test
    fun sourcesOfOneTypesetterAreEqual() {
        // Given
        val typesetter = MutableTypesetter("Hello")

        // When
        val first = TextSource.TypesetterSource(typesetter)
        val second = TextSource.TypesetterSource(typesetter)

        // Then
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    fun copyOfAnEditedTypesetterIsAnotherSource() {
        // Given
        val typesetter = MutableTypesetter("Hello")
        val shown = TextSource.TypesetterSource(typesetter)

        // When
        typesetter.append(" world")
        val edited = TextSource.TypesetterSource(typesetter.copy())

        // Then
        assertNotEquals(shown, edited)
    }
}
