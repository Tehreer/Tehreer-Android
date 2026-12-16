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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mta.tehreer.collections.FloatList
import com.mta.tehreer.collections.IntList
import com.mta.tehreer.collections.PointList
import com.mta.tehreer.graphics.Renderer
import com.mta.tehreer.graphics.Typeface

private val ORIGIN = PointList.of(0f, 0f)
private val ADVANCE = FloatList.of(0f)

/** Makes a renderer that draws the glyphs of a typeface at a size, in a color. */
fun glyphRenderer(typeface: Typeface, sizePx: Float, color: Color): Renderer {
    val renderer = Renderer()
    renderer.typeface = typeface
    renderer.typeSize = sizePx
    renderer.foregroundColor = color.toArgb()
    return renderer
}

/**
 * A single glyph of a typeface, in a box of its own. The glyph is centered horizontally by its ink
 * and sits on a baseline that is common to every glyph of the font, so a row of them lines up. When
 * [isInkCentered] is set, the glyph is centered vertically by its ink as well.
 * Without a typeface the box stays empty.
 */
@Composable
fun GlyphImage(
    typeface: Typeface?,
    glyphId: Int,
    width: Dp,
    height: Dp,
    glyphSize: Dp,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    isInkCentered: Boolean = false
) {
    if (typeface == null) {
        Spacer(modifier.width(width).height(height))
        return
    }

    val sizePx = with(LocalDensity.current) { glyphSize.toPx() }
    val renderer = remember(typeface, sizePx, color) { glyphRenderer(typeface, sizePx, color) }
    val ids = remember(glyphId) { IntList.of(glyphId) }
    val inkBox = remember(renderer, glyphId) { renderer.computeInkBox(glyphId) }

    Canvas(modifier = modifier.width(width).height(height)) {
        val scale = sizePx / typeface.unitsPerEm
        val ascent = typeface.ascent * scale
        val descent = typeface.descent * scale
        val left = (size.width - inkBox.width()) / 2f - inkBox.left
        val top = if (isInkCentered) {
            (size.height - inkBox.height()) / 2f - inkBox.top
        } else {
            (size.height - (ascent + descent)) / 2f + ascent
        }

        val canvas = drawContext.canvas.nativeCanvas
        canvas.save()
        canvas.translate(left, top)
        renderer.drawGlyphs(canvas, ids, ORIGIN, ADVANCE)
        canvas.restore()
    }
}

@Preview(showBackground = true)
@Composable
private fun GlyphImagePreview() {
    // A preview has no native library, so it shows the empty box.
    DemoTheme {
        GlyphImage(typeface = null, glyphId = 4, width = 64.dp, height = 44.dp, glyphSize = 28.dp)
    }
}
