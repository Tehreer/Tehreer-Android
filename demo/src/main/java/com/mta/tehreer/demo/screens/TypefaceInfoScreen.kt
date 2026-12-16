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

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mta.tehreer.compose.ui.StyledText
import com.mta.tehreer.demo.FontOption
import com.mta.tehreer.demo.Fonts
import com.mta.tehreer.demo.rememberTypeface
import com.mta.tehreer.demo.ui.Definition
import com.mta.tehreer.demo.ui.DemoScaffold
import com.mta.tehreer.demo.ui.DemoTheme
import com.mta.tehreer.demo.ui.FontDropdown
import com.mta.tehreer.demo.ui.Loading
import com.mta.tehreer.demo.ui.Section
import com.mta.tehreer.demo.ui.RowMinHeight
import com.mta.tehreer.demo.ui.SectionInset
import com.mta.tehreer.demo.ui.Separated
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.layout.TextAlignment

private const val SPECIMEN = "زبان کو مختلف علامتوں اور رموز کے ذریعے لکھنے کو تحریر کہتے ہیں۔"

/** What the screen shows about a typeface, copied out of it. */
internal class TypefaceDetails(
    val family: String,
    val style: String,
    val fullName: String,
    val unitsPerEm: Int,
    val ascent: Int,
    val descent: Int,
    val leading: Int,
    val glyphCount: Int
)

private fun readDetails(typeface: Typeface) = TypefaceDetails(
    family = typeface.familyName,
    style = typeface.styleName,
    fullName = typeface.fullName,
    unitsPerEm = typeface.unitsPerEm,
    ascent = typeface.ascent,
    descent = typeface.descent,
    leading = typeface.leading,
    glyphCount = typeface.glyphCount
)

@Composable
fun TypefaceInfoScreen(onBack: () -> Unit) {
    var font by remember { mutableStateOf(Fonts.defaultText) }
    val typeface by rememberTypeface(font)
    val details = remember(typeface) { typeface?.let(::readDetails) }

    TypefaceInfoContent(font, { font = it }, typeface, details, onBack)
}

@Composable
internal fun TypefaceInfoContent(
    font: FontOption,
    onFontChange: (FontOption) -> Unit,
    typeface: Typeface?,
    details: TypefaceDetails?,
    onBack: () -> Unit
) {
    DemoScaffold(title = "Typeface Information", onBack = onBack) {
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
        }

        if (details == null) {
            Loading()
        } else {
            if (typeface != null) {
                Section(title = "Specimen", contentPadding = PaddingValues(0.dp)) {
                    // The text sits at the leading edge of a row, which is the right one for Urdu.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = RowMinHeight)
                            .padding(horizontal = SectionInset, vertical = 8.dp)
                    ) {
                        StyledText(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            text = SPECIMEN,
                            typeface = typeface,
                            textSize = MaterialTheme.typography.headlineMedium.fontSize,
                            textColor = MaterialTheme.colorScheme.onSurface,
                            textAlignment = TextAlignment.LEADING,
                            lineHeightMultiplier = 1.0f
                        )
                    }
                }
            }
            Section(title = "Names") {
                Separated(
                    listOf("Family" to details.family, "Style" to details.style, "Full name" to details.fullName)
                ) { (term, value) -> Definition(term, value) }
            }
            Section(title = "Metrics") {
                Separated(
                    listOf(
                        "Units per em" to details.unitsPerEm,
                        "Ascent" to details.ascent,
                        "Descent" to details.descent,
                        "Leading" to details.leading,
                        "Glyph count" to details.glyphCount
                    )
                ) { (term, value) -> Definition(term, value.toString(), isMono = true) }
            }
        }
    }
}

@Preview
@Composable
private fun TypefaceInfoPreview() {
    val details = TypefaceDetails(
        family = "AlQalam Taj Nastaleeq", style = "Regular", fullName = "AlQalam Taj Nastaleeq-Regular",
        unitsPerEm = 2048, ascent = 2570, descent = 900, leading = 0, glyphCount = 29833
    )

    // A preview has no native library, so the specimen is left out.
    DemoTheme {
        TypefaceInfoContent(Fonts.defaultText, {}, typeface = null, details = details, onBack = {})
    }
}
