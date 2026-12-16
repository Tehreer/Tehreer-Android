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

/**
 * The rectangles that the chars from `fromIndex` up to `toIndex` cover, one for each line, and one
 * for each piece of a line when the range crosses a change of direction. The list is empty when
 * the range is not in the frame.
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
        val edges = line.getVisualEdges(start, end)
        for (i in 0 until edges.size step 2) {
            rects.add(RectF(line.originX + edges[i], top, line.originX + edges[i + 1], bottom))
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
