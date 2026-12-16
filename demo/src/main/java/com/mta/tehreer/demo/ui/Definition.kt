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

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** The size of the text of a definition, which is the size of the second line of a row of the home screen. */
val DefinitionTextStyle: TextStyle
    @Composable get() = MaterialTheme.typography.bodyLarge

/**
 * Gives [base] the font family, the weight and the letter spacing of the title of a text field, and keeps its size.
 */
@Composable
fun fieldTitleStyle(base: TextStyle): TextStyle {
    val label = MaterialTheme.typography.bodySmall
    return base.copy(
        fontFamily = label.fontFamily,
        fontWeight = label.fontWeight,
        letterSpacing = label.letterSpacing
    )
}

/**
 * A name on the left with its value on the right, and an optional figure after it. A compact one is
 * as high as its text needs; the others are as high as a list item.
 */
@Composable
fun Definition(
    term: String,
    value: String,
    modifier: Modifier = Modifier,
    isMono: Boolean = false,
    isTermMono: Boolean = false,
    isCompact: Boolean = false,
    textStyle: TextStyle = DefinitionTextStyle,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (isCompact) 0.dp else RowMinHeight)
            .padding(horizontal = SectionInset, vertical = if (isCompact) 4.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = term,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = if (isTermMono) FontFamily.Monospace else null,
            style = textStyle,
            softWrap = false
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            fontFamily = if (isMono) FontFamily.Monospace else null,
            style = textStyle
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DefinitionPreview() {
    DemoTheme {
        Definition("Glyph count", "29833", isMono = true)
    }
}
