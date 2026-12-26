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

/**
 * Content that is shown in place of a part of a text, taking the room that it tells. It is set with
 * [Attribute.Replacement], or put into a `Spanned` like a span.
 *
 * The room is asked for on whichever thread lays out the text, so a replacement must be safe to use
 * from any thread. A replacement is usually a class with properties that do not change.
 */
interface TextReplacement {
    /** The room above the baseline, as a positive number of pixels. */
    val ascent: Float

    /** The room below the baseline, in pixels. */
    val descent: Float

    /** The room along the line, in pixels. */
    val width: Float

    /**
     * Draws the content.
     *
     * @param canvas The canvas, whose origin is at the left of the room on the baseline.
     */
    fun draw(canvas: Canvas)
}
