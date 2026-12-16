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

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** A run of a line in the order that it is drawn, with the direction of its embedding level. */
class VisualRun(val text: String, val isRtl: Boolean)

/** The color that marks a direction: the primary color for left to right, the tertiary one for right to left. */
@Composable
fun directionColor(isRtl: Boolean): Color =
    if (isRtl) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary

/** The runs of a line one after another, each underlined with the color of its direction, and the legend. */
@Composable
fun VisualRuns(runs: List<VisualRun>, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = SectionInset)
        ) {
            runs.forEach { run ->
                val color = directionColor(run.isRtl)

                Text(
                    text = run.text,
                    modifier = Modifier
                        .drawBehind {
                            drawRect(
                                color = color,
                                topLeft = Offset(0f, size.height - 3.dp.toPx()),
                                size = Size(size.width, 3.dp.toPx())
                            )
                        }
                        .padding(bottom = 4.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    softWrap = false
                )
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = SectionInset),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Legend("Level 0 · LTR", directionColor(false))
            Legend("Level 1 · RTL", directionColor(true))
        }
    }
}

@Composable
private fun Legend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .width(16.dp)
                .height(3.dp)
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Preview(showBackground = true)
@Composable
private fun VisualRunsPreview() {
    DemoTheme {
        VisualRuns(
            listOf(VisualRun("The word ", false), VisualRun("مرحبا", true), VisualRun(" means hello", false)),
            Modifier.padding(vertical = 8.dp)
        )
    }
}
