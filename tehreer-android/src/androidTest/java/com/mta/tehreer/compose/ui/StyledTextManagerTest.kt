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

import android.graphics.Point
import android.text.SpannedString
import com.mta.tehreer.layout.TextAlignment
import com.mta.tehreer.layout.Typesetter
import com.mta.tehreer.util.TypefaceStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StyledTextManagerTest {
    private companion object {
        const val DELTA = 0.05f
    }

    private fun managerOf(textAlignment: TextAlignment): StyledTextManager {
        val manager = StyledTextManager()
        manager.setupProperties(
            TextProperties(
                source = TextSource.of("اردو", null, null, TypefaceStore.nafeesWeb, 32.0f),
                frame = FrameSettings(textAlignment = textAlignment),
                renderer = RendererSettings(textColor = 0)
            )
        )

        return manager
    }

    @Test
    fun sizeIsThatOfTheTextInAWiderContainer() {
        // Given
        val manager = managerOf(TextAlignment.RIGHT)

        // When
        val size = manager.determineFrameSize(600, 400)

        // Then
        assertNotNull(size)
        assertTrue(size!!.x in 1 until 600)
        assertTrue(size.y in 1 until 400)
    }

    @Test
    fun typesetterOfAnEmptyTextHasNoFrame() {
        // Given
        val manager = StyledTextManager()
        manager.setupProperties(
            TextProperties(
                source = TextSource.TypesetterSource(Typesetter(SpannedString(""))),
                frame = FrameSettings(),
                renderer = RendererSettings(textColor = 0)
            )
        )

        // When
        manager.refreshLayout(Point(600, 400))

        // Then
        assertNull(manager.determineFrameSize(600, 400))
        assertNull(manager.textFrame)
    }

    @Test
    fun linesAreAlignedInTheWholeWidthOfTheLayout() {
        // Given
        val manager = managerOf(TextAlignment.RIGHT)
        val size = manager.determineFrameSize(600, 400)!!

        // When
        manager.refreshLayout(Point(600, size.y))

        // Then
        val frame = manager.textFrame!!
        val line = frame.lines.single()
        assertEquals(600.0f, frame.width, DELTA)
        assertEquals(600.0f, line.originX + line.width, DELTA)
    }
}
