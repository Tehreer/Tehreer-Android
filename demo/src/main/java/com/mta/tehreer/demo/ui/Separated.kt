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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** The inset of a [Section]'s content from the edge of its card, which is also the inset of its title. */
val SectionInset = 16.dp

/** The least height of a row of a section that shows a single line, as in Material's one-line list items. */
val RowMinHeight = 56.dp

/** The items of a section one under another with a thin line between each two of them. */
@Composable
fun <T> Separated(
    items: List<T>,
    modifier: Modifier = Modifier,
    itemContent: @Composable (T) -> Unit
) {
    Column(modifier = modifier) {
        items.forEachIndexed { index, item ->
            if (index > 0) {
                // The line has the color of the page behind the card, so that it cuts the card in two.
                HorizontalDivider(
                    thickness = 2.dp,
                    color = MaterialTheme.colorScheme.surfaceContainer
                )
            }
            itemContent(item)
        }
    }
}

@Preview
@Composable
private fun SeparatedPreview() {
    DemoTheme {
        Section(title = "Names") {
            Separated(listOf("Family", "Style", "Full name")) { Text(it, modifier = Modifier.padding(SectionInset)) }
        }
    }
}
