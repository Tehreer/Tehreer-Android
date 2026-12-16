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

package com.mta.tehreer.demo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview

/** The numbers of a glyph in font units, with the y axis of `top` and `bottom` pointing up. */
class GlyphMeasure(
    val advance: Float,
    val left: Float,
    val bottom: Float,
    val right: Float,
    val top: Float,
    val isEmpty: Boolean
)

private const val BOX_WIDTH = 400f
private const val BOX_HEIGHT = 300f
private const val ASCENT_Y = 50f
private const val DESCENT_Y = 240f
private const val ORIGIN_X = 70f
private const val SIDE = 70f

/**
 * The outline of a glyph against the ascent, baseline and descent lines of its font, between the
 * origin and the advance, with the box of its ink. The figure is laid out in the units of a 400 by
 * 300 box and scaled to fit the width.
 */
@Composable
fun GlyphFigure(
    measure: GlyphMeasure,
    ascent: Int,
    descent: Int,
    path: android.graphics.Path?,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val tag = MaterialTheme.typography.labelSmall.copy(color = scheme.onSurfaceVariant)
    val boundsTag = MaterialTheme.typography.labelSmall.copy(color = scheme.error)

    Canvas(modifier = modifier.fillMaxWidth().aspectRatio(BOX_WIDTH / BOX_HEIGHT)) {
        val unit = (DESCENT_Y - ASCENT_Y) / (ascent + descent)
        val advance = measure.advance * unit
        val originX = maxOf(ORIGIN_X, ORIGIN_X - measure.left * unit)
        val boxWidth = maxOf(BOX_WIDTH, originX + maxOf(advance, measure.right * unit) + SIDE)
        val scale = minOf(size.width / boxWidth, size.height / BOX_HEIGHT)
        val shift = (size.width - boxWidth * scale) / 2f
        val baseline = (ASCENT_Y + ascent * unit) * scale
        val x = { value: Float -> shift + value * scale }
        val line = scheme.outlineVariant

        drawLine(line, Offset(x(originX), 10f * scale), Offset(x(originX), 290f * scale), strokeWidth = 3f)
        drawLine(line, Offset(x(originX + advance), 10f * scale), Offset(x(originX + advance), 290f * scale), strokeWidth = 3f)
        drawLine(line, Offset(x(0f), ASCENT_Y * scale), Offset(x(boxWidth), ASCENT_Y * scale), strokeWidth = 3f)
        drawLine(line, Offset(x(0f), DESCENT_Y * scale), Offset(x(boxWidth), DESCENT_Y * scale), strokeWidth = 3f)
        drawLine(scheme.primary, Offset(x(0f), baseline), Offset(x(boxWidth), baseline), strokeWidth = 5f)

        if (path != null) {
            val transformed = android.graphics.Path(path)
            val matrix = android.graphics.Matrix()
            matrix.postScale(unit * scale, unit * scale)
            matrix.postTranslate(x(originX), baseline)
            transformed.transform(matrix)
            val shape = transformed.asComposePath()

            drawPath(shape, scheme.primaryContainer)
            drawPath(shape, scheme.onSurface, style = Stroke(width = 2f))
        }

        if (!measure.isEmpty) {
            drawRect(
                color = scheme.error,
                topLeft = Offset(x(originX + measure.left * unit), baseline - measure.top * unit * scale),
                size = Size((measure.right - measure.left) * unit * scale, (measure.top - measure.bottom) * unit * scale),
                style = Stroke(width = 3f)
            )
        }

        drawCircle(scheme.surface, radius = 12f, center = Offset(x(originX), baseline))
        drawCircle(scheme.onSurface, radius = 12f, center = Offset(x(originX), baseline), style = Stroke(width = 4f))

        drawText(measurer, "advance", Offset(x(originX + advance) + 8f, 12f * scale), tag)
        drawText(measurer, "ascent", Offset(x(0f) + 8f, ASCENT_Y * scale - 36f), tag)
        drawText(measurer, "descent", Offset(x(0f) + 8f, DESCENT_Y * scale + 6f), tag)
        if (!measure.isEmpty) {
            drawText(
                measurer, "bounds",
                Offset(x(originX + measure.right * unit) + 8f, baseline - measure.top * unit * scale - 6f),
                boundsTag
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GlyphFigurePreview() {
    // A preview has no native library, so there is no outline.
    DemoTheme {
        GlyphFigure(
            measure = GlyphMeasure(advance = 964f, left = 73f, bottom = -173f, right = 868f, top = 1313f, isEmpty = false),
            ascent = 2570,
            descent = 900,
            path = null
        )
    }
}
