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
import android.graphics.Paint
import android.graphics.Paint.FontMetricsInt
import android.text.style.ReplacementSpan

/**
 * The replacement that a `ReplacementSpan` of Android stands for. The span is given the characters
 * that it replaces, and nothing around them. The metrics of the typeface are what the span starts
 * from, as it can change them.
 */
internal class SpanReplacement private constructor(
    val span: ReplacementSpan,
    private val text: String,
    private val typefaceAscent: Float,
    private val typefaceDescent: Float,
    private val typefaceLeading: Float
) : TextReplacement {
    override val ascent: Float
        get() = FloatArray(3).also { computeRoom(it) }[0]

    override val descent: Float
        get() = FloatArray(3).also { computeRoom(it) }[1]

    override val width: Float
        get() = FloatArray(3).also { computeRoom(it) }[2]

    /** Fills the ascent, the descent and the extent that the span gives. */
    fun computeRoom(room: FloatArray) {
        val metrics = FontMetricsInt()
        metrics.ascent = -(typefaceAscent + 0.5f).toInt()
        metrics.descent = (typefaceDescent + 0.5f).toInt()
        metrics.leading = (typefaceLeading + 0.5f).toInt()

        val extent = span.getSize(Paint(), text, 0, text.length, metrics)

        room[0] = (-metrics.ascent).toFloat()
        room[1] = metrics.descent.toFloat()
        room[2] = extent.toFloat()
    }

    override fun draw(canvas: Canvas) {
        val room = FloatArray(3)
        computeRoom(room)
        draw(canvas, room[0], room[1])
    }

    /** Draws the span at the origin, with the baseline at zero and the room of its run. */
    fun draw(canvas: Canvas, ascent: Float, descent: Float) {
        span.draw(
            canvas, text, 0, text.length,
            0.0f, -(ascent + 0.5f).toInt(),
            0, (descent + 0.5f).toInt(),
            Paint()
        )
    }

    companion object {
        private val interner = WeakInterner<SpanReplacement>()

        /** Returns the replacement of a span for the characters and the metrics of a typeface. */
        fun of(
            span: ReplacementSpan, text: String, ascent: Float, descent: Float, leading: Float
        ): SpanReplacement = interner.intern(
            span,
            {
                it.span === span && it.text == text && it.typefaceAscent == ascent &&
                    it.typefaceDescent == descent && it.typefaceLeading == leading
            }
        ) {
            SpanReplacement(span, text, ascent, descent, leading)
        }
    }
}
