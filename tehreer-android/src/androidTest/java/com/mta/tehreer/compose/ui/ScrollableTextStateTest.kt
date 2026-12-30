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

import androidx.compose.runtime.snapshots.Snapshot
import com.mta.tehreer.graphics.Renderer
import com.mta.tehreer.layout.Attribute
import com.mta.tehreer.layout.FrameResolver
import com.mta.tehreer.layout.LineLocator
import com.mta.tehreer.layout.Typesetter
import com.mta.tehreer.util.TypefaceStore
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollableTextStateTest {
    private companion object {
        const val DELTA = 0.05f
        const val TEXT = "one\ntwo\nthree\nfour\nfive\nsix\nseven\neight"
    }

    private fun createLayout(): ScrollableTextLayout {
        val resolver = FrameResolver()
        resolver.typesetter = Typesetter(
            TEXT, listOf(Attribute.Typeface(TypefaceStore.nafeesWeb), Attribute.TypeSize(32.0f))
        )
        resolver.frameWidth = 500.0f
        resolver.fitsVertically = true
        val frame = resolver.createFrame(0, TEXT.length)

        return ScrollableTextLayout(frame, LineLocator(frame, Renderer()))
    }

    @Test
    fun scrollToCharIndexWaitsForTheText() = runBlocking {
        // Given
        val state = ScrollableTextState()
        val layout = createLayout()
        val line = layout.frame.lines[3]

        // When
        val scroll = launch { state.scrollToCharIndex(line.startIndex) }
        yield()
        val isWaiting = scroll.isActive
        state.update(layout, viewportHeight = 50, contentHeight = layout.frame.height.toInt(), topInset = 0.0f)
        Snapshot.sendApplyNotifications()
        withTimeout(10_000) { scroll.join() }

        // Then
        assertTrue(isWaiting)
        assertEquals(line.originY - line.ascent, state.scrollOffset, DELTA)
    }
}
