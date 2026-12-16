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

import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.mta.tehreer.layout.ComposedFrame

/**
 * Remembers the state of a [StyledText], which answers the questions about the text that it shows.
 */
@Composable
fun rememberStyledTextState(): StyledTextState {
    return remember { StyledTextState() }
}

/**
 * The state of a [StyledText]. Hand it to the text to ask where its chars are, once the text has
 * been laid out. The positions are in the coordinates of the text, from its top left.
 */
@Stable
class StyledTextState {
    private var frame by mutableStateOf<ComposedFrame?>(null)

    internal fun update(frame: ComposedFrame?) {
        this.frame = frame
    }

    /**
     * The frame that is shown, or `null` when the text has no size yet. It is made again when the
     * text or its size changes.
     */
    val composedFrame: ComposedFrame?
        get() = frame

    /**
     * Finds the char that is under a position of the text. The answer is the first char of the
     * cluster that the point hits, so a surrogate pair, a ligature or a base with marks is never
     * split. It follows the bidirectional order of the lines.
     *
     * @return The index, or `null` if there is no char at the position.
     */
    fun getCharIndexAtPosition(x: Float, y: Float): Int? {
        return frame?.charIndexAt(x, y)
    }

    /**
     * Returns the rectangles that the chars from `fromIndex` up to `toIndex` cover, one for each
     * line they occupy (and one for each piece of a line, when the range crosses a change of
     * direction), in the order of the lines. The list is empty when the range is not in the text.
     */
    fun getSelectionRects(fromIndex: Int, toIndex: Int): List<RectF> {
        return frame?.selectionRects(fromIndex, toIndex) ?: emptyList()
    }

    /**
     * Returns where the insertion point of a char boundary is, from Core's caret math, so it is
     * right inside right-to-left runs too: the top and the bottom point of the caret.
     *
     * @param charIndex The index of a char boundary, from the start of the text up to its end.
     * @return The top and the bottom point of the caret, or `null` if it is not in the text.
     */
    fun getCaretPosition(charIndex: Int): Pair<Offset, Offset>? {
        return frame?.caretAt(charIndex)
    }
}
