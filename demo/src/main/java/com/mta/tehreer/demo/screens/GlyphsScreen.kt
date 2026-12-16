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

import androidx.compose.material3.nonInteractiveScrollbar
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mta.tehreer.demo.FontOption
import com.mta.tehreer.demo.Fonts
import com.mta.tehreer.demo.rememberTypeface
import com.mta.tehreer.demo.ui.Definition
import com.mta.tehreer.demo.ui.DemoScaffold
import com.mta.tehreer.demo.ui.DemoTheme
import com.mta.tehreer.demo.ui.FontDropdown
import com.mta.tehreer.demo.ui.GlyphImage
import com.mta.tehreer.demo.ui.Loading
import com.mta.tehreer.demo.ui.Section
import com.mta.tehreer.demo.ui.SectionInset
import com.mta.tehreer.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val COLUMNS = 4

private fun hex(value: Int) = "%04X".format(value)

@Composable
fun GlyphsScreen(onOpenGlyph: (FontOption, Int) -> Unit, onBack: () -> Unit) {
    // The font and the field survive the glyph screen, which is pushed over this one.
    var fontId by rememberSaveable { mutableStateOf(Fonts.defaultText.id) }
    val font = Fonts.text.first { it.id == fontId }
    val typeface by rememberTypeface(font)
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    GlyphsContent(
        font = font,
        onFontChange = {
            fontId = it.id
            scope.launch { gridState.scrollToItem(0) }
        },
        typeface = typeface,
        glyphCount = typeface?.glyphCount ?: 0,
        gridState = gridState,
        onOpenGlyph = { onOpenGlyph(font, it) },
        onBack = onBack
    )
}

@Composable
internal fun GlyphsContent(
    font: FontOption,
    onFontChange: (FontOption) -> Unit,
    typeface: Typeface?,
    glyphCount: Int,
    gridState: LazyGridState,
    onOpenGlyph: (Int) -> Unit,
    onBack: () -> Unit
) {
    var goTo by rememberSaveable { mutableStateOf("0000") }
    var problem by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    DemoScaffold(title = "Typeface Glyphs", onBack = onBack, isScrollable = false) {
        Section(contentPadding = PaddingValues(vertical = 16.dp)) {
            FontDropdown(
                fonts = Fonts.text,
                selected = font,
                onSelect = onFontChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SectionInset),
                enabled = typeface != null
            )
            val go = {
                val id = goTo.trim().takeIf { it.length in 1..8 }?.toLongOrNull(16)

                if (id == null) {
                    problem = "Write a valid glyph ID!"
                } else if (glyphCount > 0) {
                    val target = minOf(id, (glyphCount - 1).toLong()).toInt()
                    problem = if (id > target) "Write a glyph ID up to ${hex(target)}!" else null
                    goTo = hex(target)
                    scope.launch { gridState.scrollToItem(target) }
                }
            }

            // The button sits inside the field, so that it is always as high as the field is.
            OutlinedTextField(
                value = goTo,
                onValueChange = { goTo = it; problem = null },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = SectionInset, end = SectionInset, top = 8.dp),
                label = { Text("Go to glyph ID") },
                singleLine = true,
                isError = problem != null,
                supportingText = problem?.let { { Text(it) } },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { go() }),
                trailingIcon = { TextButton(onClick = go) { Text("Go") } }
            )
        }

        Section(
            modifier = Modifier.weight(1f),
            title = "All glyphs",
            meta = if (glyphCount > 0) "$glyphCount glyphs" else null,
            shape = RectangleShape
        ) {
            if (glyphCount == 0) {
                Loading()
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(COLUMNS),
                    state = gridState,
                    modifier = gridState.scrollIndicatorState?.let {
                        Modifier.nonInteractiveScrollbar(it, Orientation.Vertical)
                    } ?: Modifier,
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(count = glyphCount, key = { it }) { glyphId ->
                        GlyphCell(typeface, glyphId) { onOpenGlyph(glyphId) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlyphCell(typeface: Typeface?, glyphId: Int, onClick: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlyphImage(typeface = typeface, glyphId = glyphId, width = 64.dp, height = 44.dp, glyphSize = 28.dp)
            Text(
                text = hex(glyphId),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Preview
@Composable
private fun GlyphsPreview() {
    // A preview has no native library, so the cells stay empty.
    DemoTheme {
        GlyphsContent(
            Fonts.defaultText, {}, typeface = null, glyphCount = 64,
            gridState = rememberLazyGridState(), onOpenGlyph = {}, onBack = {}
        )
    }
}
