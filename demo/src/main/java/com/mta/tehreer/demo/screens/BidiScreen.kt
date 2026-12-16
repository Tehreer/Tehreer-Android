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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mta.tehreer.demo.ui.Definition
import com.mta.tehreer.demo.ui.DemoScaffold
import com.mta.tehreer.demo.ui.DemoTheme
import com.mta.tehreer.demo.ui.Section
import com.mta.tehreer.demo.ui.Separated
import com.mta.tehreer.demo.ui.VisualRun
import com.mta.tehreer.demo.ui.VisualRuns
import com.mta.tehreer.demo.ui.directionColor
import androidx.compose.material3.ListItemDefaults
import androidx.compose.ui.graphics.Color
import com.mta.tehreer.unicode.BaseDirection
import com.mta.tehreer.unicode.BidiAlgorithm
import com.mta.tehreer.unicode.BidiRun

private const val DEFAULT_TEXT = "The word مرحبا means hello"
private const val LRI = '⁦'
private const val RLI = '⁧'
private const val PDI = '⁩'

internal enum class Direction(val label: String, val base: BaseDirection) {
    Auto("Auto", BaseDirection.DEFAULT_LEFT_TO_RIGHT),
    Ltr("LTR", BaseDirection.LEFT_TO_RIGHT),
    Rtl("RTL", BaseDirection.RIGHT_TO_LEFT)
}

internal class RunInfo(val index: Int, val start: Int, val end: Int, val level: Int, val text: String) {
    val isRtl get() = level % 2 == 1
}

internal class MirrorInfo(val index: Int, val character: String, val mirror: String)

internal class ParagraphInfo(
    val level: Int,
    val start: Int,
    val end: Int,
    val text: String,
    val logical: List<RunInfo>,
    val visual: List<RunInfo>,
    val mirrors: List<MirrorInfo>
)

private fun printable(text: String) = text.replace(Regex("[\r\n ]"), "↵")

private fun isolate(text: String, isRtl: Boolean) =
    "“" + (if (isRtl) RLI else LRI) + printable(text) + PDI + "”"

private fun resolve(text: String, direction: Direction): List<ParagraphInfo> {
    val paragraphs = ArrayList<ParagraphInfo>()
    val algorithm = BidiAlgorithm(text)
    var start = 0

    while (start < text.length) {
        val paragraph = algorithm.createParagraph(start, text.length, direction.base)
        val toRun = { run: BidiRun, index: Int ->
            RunInfo(index, run.startIndex, run.endIndex, run.embeddingLevel.toInt(), text.substring(run.startIndex, run.endIndex))
        }

        val logical = ArrayList<RunInfo>()
        for (run in paragraph.logicalRuns) {
            logical.add(toRun(run, logical.size + 1))
        }
        val numbers = logical.associateBy { it.start }

        val line = paragraph.createLine(paragraph.startIndex, paragraph.endIndex)
        val visual = ArrayList<RunInfo>()
        for (run in line.visualRuns) {
            visual.add(numbers[run.startIndex] ?: toRun(run, 0))
        }
        val mirrors = ArrayList<MirrorInfo>()
        for (pair in line.mirroringPairs) {
            mirrors.add(
                MirrorInfo(
                    index = pair.charIndex,
                    character = String(Character.toChars(pair.actualCodePoint)),
                    mirror = String(Character.toChars(pair.pairingCodePoint))
                )
            )
        }

        paragraphs.add(
            ParagraphInfo(
                level = paragraph.baseLevel.toInt(),
                start = paragraph.startIndex,
                end = paragraph.endIndex,
                text = text.substring(paragraph.startIndex, paragraph.endIndex),
                logical = logical,
                visual = visual,
                mirrors = mirrors
            )
        )
        start = paragraph.endIndex
    }

    return paragraphs
}

@Composable
fun BidiScreen(onBack: () -> Unit) {
    var applied by remember { mutableStateOf(DEFAULT_TEXT to Direction.Auto) }
    val outcome = remember(applied) {
        try {
            Result.success(resolve(applied.first, applied.second))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    BidiContent(
        outcome = outcome,
        onResolve = { text, direction -> applied = text to direction },
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BidiContent(
    outcome: Result<List<ParagraphInfo>>,
    onResolve: (String, Direction) -> Unit,
    onBack: () -> Unit
) {
    var text by remember { mutableStateOf(DEFAULT_TEXT) }
    var direction by remember { mutableStateOf(Direction.Auto) }

    DemoScaffold(title = "Bidirectional Algorithm", onBack = onBack) {
        Section(contentPadding = PaddingValues(vertical = 16.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                label = { Text("Input text") },
                minLines = 2,
                isError = text.isEmpty(),
                supportingText = if (text.isEmpty()) ({ Text("Please write something!") }) else null
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Direction.entries.forEachIndexed { index, entry ->
                    SegmentedButton(
                        selected = entry == direction,
                        onClick = { direction = entry },
                        shape = SegmentedButtonDefaults.itemShape(index, Direction.entries.size),
                        label = { Text(entry.label) }
                    )
                }
            }
            Button(
                onClick = { onResolve(text, direction) },
                enabled = text.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text("Resolve")
            }
        }

        outcome.exceptionOrNull()?.let {
            Text(
                text = "Could not resolve the text: ${it.message}",
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.error
            )
        }

        outcome.getOrNull()?.forEachIndexed { index, paragraph ->
            val isMany = (outcome.getOrNull()?.size ?: 0) > 1

            Section(
                title = if (isMany) "Resolved runs · paragraph ${index + 1}" else "Resolved runs",
                meta = "Base ${paragraph.level} · ${if (paragraph.level % 2 == 1) "RTL" else "LTR"}"
            ) {
                Separated(paragraph.logical) { run ->
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        overlineContent = { Text("${run.start} – ${run.end - 1}  ·  level ${run.level}", fontFamily = FontFamily.Monospace) },
                        headlineContent = { Text(printable(run.text)) },
                        trailingContent = {
                            Text(
                                text = if (run.isRtl) "RTL" else "LTR",
                                style = MaterialTheme.typography.labelLarge,
                                color = directionColor(run.isRtl)
                            )
                        }
                    )
                }
            }
            Section(title = "Visual order") {
                VisualRuns(
                    runs = paragraph.visual.map { VisualRun(it.text.replace(Regex("[\r\n\u2029]"), ""), it.isRtl) },
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
        }
    }
}

@Preview
@Composable
private fun BidiPreview() {
    val paragraph = ParagraphInfo(
        level = 0, start = 0, end = 26, text = DEFAULT_TEXT,
        logical = listOf(
            RunInfo(1, 0, 9, 0, "The word "),
            RunInfo(2, 9, 14, 1, "مرحبا"),
            RunInfo(3, 14, 26, 0, " means hello")
        ),
        visual = listOf(
            RunInfo(1, 0, 9, 0, "The word "),
            RunInfo(2, 9, 14, 1, "مرحبا"),
            RunInfo(3, 14, 26, 0, " means hello")
        ),
        mirrors = emptyList()
    )

    DemoTheme {
        BidiContent(outcome = Result.success(listOf(paragraph)), onResolve = { _, _ -> }, onBack = {})
    }
}
