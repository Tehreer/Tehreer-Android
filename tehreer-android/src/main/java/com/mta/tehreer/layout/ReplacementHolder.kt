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

package com.mta.tehreer.layout

import android.graphics.Canvas
import androidx.annotation.Keep

/**
 * Holds a text replacement for Core, which asks it for the room of the replacement whenever a line
 * is made.
 */
@Keep
internal class ReplacementHolder(val replacement: TextReplacement) {
    /** Whether the replacement has a line of its own. */
    val isBlock: Boolean
        get() = (replacement as? ViewAttachment)?.isBlock == true

    /** Fills the ascent, the descent and the extent of the room, for a frame of the given width. */
    @Keep
    fun computeRoom(layoutWidth: Float, room: FloatArray) {
        when (replacement) {
            is ViewAttachment -> {
                val viewRoom = replacement.computeRoom(layoutWidth)
                room[0] = viewRoom.ascent
                room[1] = viewRoom.descent
                room[2] = viewRoom.extent
            }
            // The span is asked once for all of the room.
            is SpanReplacement -> replacement.computeRoom(room)
            else -> {
                room[0] = replacement.ascent
                room[1] = replacement.descent
                room[2] = replacement.width
            }
        }
    }

    /** Draws the replacement at the origin of its run, with the baseline at zero. */
    fun draw(canvas: Canvas, ascent: Float, descent: Float) {
        if (replacement is SpanReplacement) {
            replacement.draw(canvas, ascent, descent)
        } else {
            replacement.draw(canvas)
        }
    }
}

/**
 * Draws the replacements for Core, which positions them while it draws a run, a line or a frame. A
 * replacement is looked up by the handle that its run has, so it does not matter where in the text
 * it is, or whether the text was edited after the replacement was set.
 */
@Keep
internal class ReplacementDrawer(private val holders: Map<Long, ReplacementHolder>) {
    /** Draws the replacement of a run whose start is at the given position on its baseline. */
    @Keep
    fun drawReplacement(canvas: Canvas, replacement: Long, x: Float, y: Float, ascent: Float, descent: Float) {
        holders[replacement]?.let {
            canvas.translate(x, y)
            it.draw(canvas, ascent, descent)
        }
    }
}
