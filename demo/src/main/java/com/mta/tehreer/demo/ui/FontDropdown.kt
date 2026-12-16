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

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.mta.tehreer.demo.FontOption
import com.mta.tehreer.demo.Fonts

/** The drop-down of the fonts that a screen offers. */
@Composable
fun FontDropdown(
    fonts: List<FontOption>,
    selected: FontOption,
    onSelect: (FontOption) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    DemoDropdown(
        label = "Typeface",
        options = fonts,
        selected = selected,
        onSelect = onSelect,
        optionLabel = { it.label },
        modifier = modifier,
        enabled = enabled
    )
}

@Preview(showBackground = true)
@Composable
private fun FontDropdownPreview() {
    DemoTheme {
        FontDropdown(Fonts.text, Fonts.defaultText, onSelect = {})
    }
}
