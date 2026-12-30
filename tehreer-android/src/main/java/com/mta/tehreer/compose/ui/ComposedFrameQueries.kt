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
import androidx.compose.ui.geometry.Offset
import com.mta.tehreer.layout.ComposedFrame

/*
 * The questions that the states of [StyledText] and [ScrollableText] answer about the frame that
 * they show. The positions are in the coordinates of the frame, without any padding or scroll.
 */

/** The first char of the cluster that a point hits, or `null` if there is no char there. */
internal fun ComposedFrame.charIndexAt(x: Float, y: Float): Int? {
    return getClusterStartAtPosition(x, y).takeIf { it >= 0 }
}

/** How far apart two pieces of a line can be, in pixels, because of the rounding of their edges. */
private const val EDGE_TOLERANCE = 0.01f

/**
 * The rectangles that the chars from `fromIndex` up to `toIndex` cover, one for each line, and one
 * for each separate piece of a line when the range crosses a change of direction. The whitespace at
 * the end of a line is left out. The list is empty when the range is not in the frame.
 */
internal fun ComposedFrame.selectionRects(fromIndex: Int, toIndex: Int): List<RectF> {
    if (fromIndex < startIndex || toIndex > endIndex || toIndex <= fromIndex) {
        return emptyList()
    }

    val rects = ArrayList<RectF>()
    for (line in lines) {
        val start = maxOf(fromIndex, line.startIndex)
        val end = minOf(toIndex, line.endIndex)
        if (end <= start) {
            continue
        }

        val top = line.originY - line.ascent
        val bottom = top + line.height
        // There is a pair of edges for each glyph run, from left to right. The runs that touch each
        // other are one piece.
        val edges = line.getVisualEdges(start, end)
        // The whitespace at the end of a line hangs out of its margin, so it is not covered.
        val hangingWidth = line.trailingWhitespaceExtent
        val isRTL = (line.paragraphLevel.toInt() and 1) == 1
        val minX = line.originX + if (isRTL) hangingWidth else 0.0f
        val maxX = line.originX + line.width - if (isRTL) 0.0f else hangingWidth
        var piece: RectF? = null
        for (i in 0 until edges.size step 2) {
            val left = maxOf(line.originX + edges[i], minX)
            val right = minOf(line.originX + edges[i + 1], maxX)
            if (right <= left) {
                continue
            }

            if (piece != null && left <= piece.right + EDGE_TOLERANCE) {
                piece.right = maxOf(piece.right, right)
            } else {
                piece = RectF(left, top, right, bottom)
                rects.add(piece)
            }
        }
    }

    return rects
}

/** The top and the bottom point of the caret at a char boundary, or `null` if it is not in the frame. */
internal fun ComposedFrame.caretAt(charIndex: Int): Pair<Offset, Offset>? {
    if (charIndex < startIndex || charIndex > endIndex || lines.isEmpty()) {
        return null
    }

    val line = lines.firstOrNull { charIndex < it.endIndex } ?: lines.last()
    val x = line.originX + line.getCharDistance(charIndex.coerceIn(line.startIndex, line.endIndex))
    val top = line.originY - line.ascent

    return Pair(Offset(x, top), Offset(x, top + line.height))
}
