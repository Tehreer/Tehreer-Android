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

package com.mta.tehreer.demo.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mta.tehreer.demo.Fonts
import com.mta.tehreer.demo.GlyphInfo
import com.mta.tehreer.demo.rememberCharacters
import com.mta.tehreer.demo.rememberTypeface
import com.mta.tehreer.demo.ui.Definition
import com.mta.tehreer.demo.ui.DemoScaffold
import com.mta.tehreer.demo.ui.DemoTheme
import com.mta.tehreer.demo.ui.GlyphFigure
import com.mta.tehreer.demo.ui.GlyphMeasure
import com.mta.tehreer.demo.ui.Loading
import com.mta.tehreer.demo.ui.Section
import com.mta.tehreer.demo.ui.SectionInset
import com.mta.tehreer.demo.ui.Separated
import com.mta.tehreer.demo.ui.glyphRenderer
import com.mta.tehreer.graphics.Typeface
import androidx.compose.ui.graphics.Color

private fun hex(value: Int) = "%04X".format(value)

/** The numbers of the glyph in font units: one pixel of a renderer at the size of the em is one unit. */
private fun measure(typeface: Typeface, glyphId: Int): GlyphMeasure {
    val size = typeface.unitsPerEm.toFloat()
    val box = glyphRenderer(typeface, size, Color.Black).computeInkBox(glyphId)

    return GlyphMeasure(
        advance = typeface.getGlyphAdvance(glyphId, size, false),
        left = box.left,
        bottom = -box.bottom,
        right = box.right,
        top = -box.top,
        isEmpty = box.width() <= 0f || box.height() <= 0f
    )
}

/** The screen of a glyph that the grid opens: its outline against the metrics lines, and its numbers. */
@Composable
fun GlyphInfoScreen(info: GlyphInfo, onGlyph: (Int) -> Unit, onBack: () -> Unit) {
    val font = Fonts.text.first { it.id == info.fontId }
    val typeface by rememberTypeface(font)
    val characters by rememberCharacters(typeface)
    val current = typeface
    val measure = remember(current, info.glyphId) { current?.let { measure(it, info.glyphId) } }
    val path = remember(current, info.glyphId) {
        current?.getGlyphPath(info.glyphId, current.unitsPerEm.toFloat(), null)
    }

    GlyphInfoContent(
        glyphId = info.glyphId,
        glyphCount = current?.glyphCount ?: 0,
        codePoint = characters?.get(info.glyphId),
        measure = measure,
        ascent = current?.ascent ?: 0,
        descent = current?.descent ?: 0,
        path = path,
        onGlyph = onGlyph,
        onBack = onBack
    )
}

@Composable
internal fun GlyphInfoContent(
    glyphId: Int,
    glyphCount: Int,
    codePoint: Int?,
    measure: GlyphMeasure?,
    ascent: Int,
    descent: Int,
    path: android.graphics.Path?,
    onGlyph: (Int) -> Unit,
    onBack: () -> Unit
) {
    val last = glyphCount - 1

    DemoScaffold(title = "Glyph Info", onBack = onBack) {
        if (measure == null) {
            Loading()
        } else {
            Section(contentPadding = PaddingValues(vertical = 8.dp)) {
                GlyphFigure(
                    measure = measure,
                    ascent = ascent,
                    descent = descent,
                    path = path,
                    modifier = Modifier.padding(horizontal = SectionInset)
                )
            }
            Section(title = "Metrics") {
                Separated(
                    listOf(
                        "Glyph ID" to hex(glyphId),
                        "Unicode" to (codePoint?.let { "U+${hex(it)}" } ?: "None"),
                        "Advance" to measure.advance.toInt().toString(),
                        "Bounds" to if (measure.isEmpty) "Empty" else
                            "(${measure.left.toInt()}, ${measure.bottom.toInt()}, ${measure.right.toInt()}, ${measure.top.toInt()})",
                        "Ascent" to ascent.toString(),
                        "Descent" to descent.toString()
                    )
                ) { (term, value) -> Definition(term, value, isMono = true) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { onGlyph(glyphId - 1) },
                    enabled = glyphId > 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Glyph ${hex(maxOf(0, glyphId - 1))}")
                }
                OutlinedButton(
                    onClick = { onGlyph(glyphId + 1) },
                    enabled = glyphId < last,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Glyph ${hex(minOf(last, glyphId + 1))}")
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Preview
@Composable
private fun GlyphInfoPreview() {
    DemoTheme {
        GlyphInfoContent(
            glyphId = 7, glyphCount = 29833, codePoint = 0x24,
            measure = GlyphMeasure(964f, 73f, -173f, 868f, 1313f, false),
            ascent = 2570, descent = 900, path = null, onGlyph = {}, onBack = {}
        )
    }
}
