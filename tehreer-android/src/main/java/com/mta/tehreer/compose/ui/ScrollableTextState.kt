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
import androidx.compose.foundation.ScrollIndicatorState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import com.mta.tehreer.layout.ComposedFrame
import com.mta.tehreer.layout.LineLocator
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/**
 * A range of chars that [ScrollableText] covers with a color behind the text, such as a selected
 * verse. Highlights only repaint, the text is not laid out again, so they can follow a finger.
 *
 * @property fromIndex The index of the first char of the range.
 * @property toIndex The index after the last char of the range.
 * @property color The ARGB color of this highlight, or `null` to use the `highlightColor` of the
 *     text.
 */
data class TextHighlight(val fromIndex: Int, val toIndex: Int, val color: Int? = null) {
    init {
        require(fromIndex >= 0 && toIndex >= fromIndex) { "Bad Range: [$fromIndex, $toIndex)" }
    }
}

/**
 * The text that [ScrollableText] has laid out for its current width: the frame, and the locator
 * that finds the lines on the screen.
 */
internal class ScrollableTextLayout(
    val frame: ComposedFrame,
    val locator: LineLocator
)

/**
 * Creates and remembers a [ScrollableTextState] across recompositions and, while the offset of the
 * scroll is concerned, across the recreation of the activity.
 */
@Composable
fun rememberScrollableTextState(initialScrollOffset: Float = 0.0f): ScrollableTextState {
    return rememberSaveable(saver = ScrollableTextState.Saver) {
        ScrollableTextState(initialScrollOffset)
    }
}

/**
 * The state of a [ScrollableText]. It scrolls the text and answers the questions about what is
 * displayed. All the coordinates that it takes and gives are in the text, whose origin is the top
 * left corner of its first line, whatever is scrolled and whatever padding the text has.
 *
 * The queries about the text return their default (`null`, an empty list or `0`) until the text is
 * laid out, which happens off the main thread, so a request to scroll to a char that is not laid
 * out yet waits for it.
 */
@Stable
class ScrollableTextState(initialScrollOffset: Float = 0.0f) {
    private var offset by mutableFloatStateOf(initialScrollOffset.coerceAtLeast(0.0f))
    private var viewport by mutableIntStateOf(0)
    private var content by mutableIntStateOf(0)

    private var layout by mutableStateOf<ScrollableTextLayout?>(null)
    private var inset by mutableFloatStateOf(0.0f)

    internal val scrollableState = ScrollableState { delta ->
        val oldOffset = offset
        val newOffset = (oldOffset + delta).coerceIn(0.0f, maxScrollOffset)
        offset = newOffset

        newOffset - oldOffset
    }

    /** The distance of the top of the text from the top of the view, in pixels. */
    val scrollOffset: Float
        get() = offset

    /** The farthest [scrollOffset] that the text allows, which is `0` when it fits the view. */
    val maxScrollOffset: Float
        get() = (content - viewport).coerceAtLeast(0).toFloat()

    /** The height of the view, in pixels. */
    val viewportHeight: Int
        get() = viewport

    /** The height of the text with its padding, in pixels. */
    val contentHeight: Int
        get() = content

    /**
     * The position of the text in its view, in pixels, for a scrollbar, such as the
     * `nonInteractiveScrollbar` of Material 3.
     */
    val scrollIndicatorState: ScrollIndicatorState = object : ScrollIndicatorState {
        override val scrollOffset: Int
            get() = offset.toInt()

        override val contentSize: Int
            get() = content

        override val viewportSize: Int
            get() = viewport
    }

    /** Whether the text is being dragged or is flinging. */
    val isScrollInProgress: Boolean
        get() = scrollableState.isScrollInProgress

    /** The frame that is laid out for the whole text, or `null` while there is none. */
    val composedFrame: ComposedFrame?
        get() = layout?.frame

    /**
     * The index of the first char that is visible, or `null` when no text is laid out.
     */
    val firstVisibleCharIndex: Int?
        get() {
            val layout = layout ?: return null
            val frame = layout.frame
            if (frame.lines.isEmpty()) {
                return null
            }

            val lineIndex = layout.locator
                .getFirstLineIndexBelow(offset - inset)
                .coerceIn(0, frame.lines.size - 1)

            return frame.lines[lineIndex].startIndex
        }

    internal fun update(layout: ScrollableTextLayout?, viewportHeight: Int, contentHeight: Int, topInset: Float) {
        this.layout = layout
        this.viewport = viewportHeight
        this.content = contentHeight
        this.inset = topInset

        offset = offset.coerceIn(0.0f, maxScrollOffset)
    }

    /**
     * Scrolls to a distance from the top of the text, limited to what the text allows.
     *
     * @param offset The distance in pixels.
     * @param animate Whether to scroll smoothly.
     */
    suspend fun scrollToOffset(offset: Float, animate: Boolean = false) {
        require(offset.isFinite()) { "Offset: $offset" }

        val delta = offset.coerceIn(0.0f, maxScrollOffset) - this.offset
        if (animate) {
            scrollableState.animateScrollBy(delta)
        } else {
            scrollableState.scrollBy(delta)
        }
    }

    /**
     * Scrolls so that the line that has the specified char is at the top of the view. If no text is
     * laid out yet, the call waits until one is.
     *
     * @param charIndex The index of a char.
     * @param animate Whether to scroll smoothly.
     * @throws IllegalArgumentException if the char is not in the text that is laid out.
     */
    suspend fun scrollToCharIndex(charIndex: Int, animate: Boolean = false) {
        val layout = snapshotFlow { layout }.filterNotNull().first()
        val frame = layout.frame
        require(charIndex in frame.startIndex until frame.endIndex) {
            "Char Index: $charIndex, Frame Range: [${frame.startIndex}, ${frame.endIndex})"
        }

        val line = frame.lines[frame.getLineIndexForChar(charIndex)]
        scrollToOffset(inset + line.originY - line.ascent, animate)
    }

    /**
     * Finds the char that is under a position of the text. The answer is the first char of the
     * cluster that the point hits, so a surrogate pair, a ligature or a base with marks is never
     * split. It follows the bidirectional order of the lines.
     *
     * @return The index, or `null` if there is no char at the position.
     */
    fun getCharIndexAtPosition(x: Float, y: Float): Int? {
        return layout?.frame?.charIndexAt(x, y)
    }

    /**
     * Returns the rectangles that the chars from `fromIndex` up to `toIndex` cover, one for each
     * line they occupy (and one for each separate piece of a line, when the range crosses a
     * change of direction), in the order of the lines. They are returned even if they are scrolled
     * out of the view. The list is empty when the range is not in the laid out text.
     */
    fun getSelectionRects(fromIndex: Int, toIndex: Int): List<RectF> {
        return layout?.frame?.selectionRects(fromIndex, toIndex) ?: emptyList()
    }

    /**
     * Returns where the insertion point of a char boundary is: the x of the caret and the top and the
     * bottom of its line, as an [Offset] pair of the top and the bottom point. It is right inside
     * right-to-left runs too.
     *
     * @param charIndex The index of a char boundary, from the start of the text up to its end.
     * @return The top and the bottom point of the caret, or `null` if it is not in the text that is
     *     laid out.
     */
    fun getCaretPosition(charIndex: Int): Pair<Offset, Offset>? {
        return layout?.frame?.caretAt(charIndex)
    }

    companion object {
        val Saver: Saver<ScrollableTextState, Float> = Saver(
            save = { it.scrollOffset },
            restore = { ScrollableTextState(it) }
        )
    }
}
