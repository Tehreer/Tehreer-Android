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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mta.tehreer.graphics.Typeface

/** A glyph in a box with a red outline, which shows the cell that the glyph is laid in. */
@Composable
fun GlyphThumbnail(typeface: Typeface?, glyphId: Int, modifier: Modifier = Modifier) {
    GlyphImage(
        typeface = typeface,
        glyphId = glyphId,
        width = 58.dp,
        height = 42.dp,
        glyphSize = 26.dp,
        isInkCentered = true,
        modifier = modifier.border(BorderStroke(1.dp, MaterialTheme.colorScheme.error), MaterialTheme.shapes.extraSmall)
    )
}

@Preview(showBackground = true)
@Composable
private fun GlyphThumbnailPreview() {
    DemoTheme {
        GlyphThumbnail(typeface = null, glyphId = 4)
    }
}
