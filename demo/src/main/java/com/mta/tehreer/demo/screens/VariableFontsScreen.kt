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

import com.mta.tehreer.demo.ui.fieldTitleStyle
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import com.mta.tehreer.demo.ui.SectionInset
import com.mta.tehreer.demo.ui.Separated
import com.mta.tehreer.demo.ui.LabeledSlider
import com.mta.tehreer.layout.TextAlignment
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mta.tehreer.compose.ui.StyledText
import com.mta.tehreer.demo.Fonts
import com.mta.tehreer.demo.rememberFontFile
import com.mta.tehreer.demo.ui.DemoDropdown
import com.mta.tehreer.demo.ui.DemoScaffold
import com.mta.tehreer.demo.ui.DemoTheme
import com.mta.tehreer.demo.ui.Loading
import com.mta.tehreer.demo.ui.Section
import com.mta.tehreer.font.VariationAxis
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.sfnt.SfntTag

private val PREVIEW_LINES = listOf("ABCDEFGHIJK", "LMNOPQRSTU", "VWXYZ", "0123456789")

private fun hexColor(color: Int) = "%06X".format(color and 0xFFFFFF)

internal class AxisInfo(val index: Int, val name: String, val min: Float, val max: Float, val value: Float)

internal class PaletteInfo(val name: String, val colors: List<Int>)

@Composable
fun VariableFontsScreen(onBack: () -> Unit) {
    var fontIndex by remember { mutableIntStateOf(0) }
    val option = Fonts.variable[fontIndex]
    val file by rememberFontFile(option)

    var instanceIndex by remember(option) { mutableIntStateOf(0) }
    var paletteIndex by remember(option, instanceIndex) { mutableIntStateOf(0) }
    var edited by remember(option, instanceIndex) { mutableStateOf<FloatArray?>(null) }

    val base = remember(file, instanceIndex) { file?.typefaces?.getOrNull(instanceIndex) }
    val palettes = remember(base) {
        base?.predefinedPalettes.orEmpty().map { PaletteInfo(it.name, it.colors) }
    }
    val coordinates = edited ?: base?.variationCoordinates
    val axes = remember(base, coordinates) {
        base?.variationAxes.orEmpty().withIndex()
            .filter { (_, axis) -> axis.flags and VariationAxis.FLAG_HIDDEN_AXIS == 0 }
            .map { (index, axis) ->
                AxisInfo(
                    index = index,
                    name = axis.name.ifEmpty { SfntTag.toString(axis.tag) },
                    min = axis.minValue,
                    max = axis.maxValue,
                    value = coordinates?.getOrNull(index) ?: axis.defaultValue
                )
            }
    }

    // The instances that the sliders and the palette make are chained over the base typeface.
    val shown = remember(base, edited, paletteIndex) {
        var current: Typeface? = base
        if (current != null && edited != null) {
            current = current.getVariationInstance(edited!!) ?: current
        }
        if (current != null && paletteIndex > 0) {
            val colors = base!!.predefinedPalettes!![paletteIndex].colors
            current = current.getColorInstance(colors.toIntArray()) ?: current
        }
        current
    }

    VariableFontsContent(
        fontIndex = fontIndex,
        onFontChange = { fontIndex = it },
        instances = file?.typefaces.orEmpty().map { it.styleName },
        instanceIndex = instanceIndex,
        onInstanceChange = { instanceIndex = it },
        palettes = palettes,
        paletteIndex = paletteIndex,
        onPaletteChange = { paletteIndex = it },
        axes = axes,
        onAxisChange = { axis, value ->
            val next = (coordinates ?: return@VariableFontsContent).copyOf()
            next[axis.index] = value
            edited = next
        },
        typeface = shown,
        onBack = onBack
    )
}

@Composable
internal fun VariableFontsContent(
    fontIndex: Int,
    onFontChange: (Int) -> Unit,
    instances: List<String>,
    instanceIndex: Int,
    onInstanceChange: (Int) -> Unit,
    palettes: List<PaletteInfo>,
    paletteIndex: Int,
    onPaletteChange: (Int) -> Unit,
    axes: List<AxisInfo>,
    onAxisChange: (AxisInfo, Float) -> Unit,
    typeface: Typeface?,
    onBack: () -> Unit
) {
    DemoScaffold(title = "Variable Fonts", onBack = onBack) {
        Section(contentPadding = PaddingValues(vertical = 8.dp)) {
            Separated(buildList<@Composable () -> Unit> {
                add {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SectionInset, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DemoDropdown(
                            label = "Typeface",
                            options = Fonts.variable.indices.toList(),
                            selected = fontIndex,
                            onSelect = onFontChange,
                            optionLabel = { Fonts.variable[it].label },
                            modifier = Modifier.weight(1.4f)
                        )
                        DemoDropdown(
                            label = "Instance",
                            options = instances.indices.toList(),
                            selected = instanceIndex.takeIf { it < instances.size },
                            onSelect = onInstanceChange,
                            optionLabel = { instances[it] },
                            modifier = Modifier.weight(1f),
                            enabled = instances.size > 1
                        )
                    }
                }
                if (palettes.isNotEmpty()) {
                    add { PaletteBlock(palettes, paletteIndex, onPaletteChange) }
                }
                axes.forEach { axis ->
                    add {
                        LabeledSlider(
                            title = axis.name,
                            value = axis.value,
                            onValueChange = { onAxisChange(axis, it) },
                            valueRange = axis.min..axis.max
                        )
                    }
                }
            }) { block -> block() }
        }

        Section(title = "Preview", contentPadding = PaddingValues(vertical = 8.dp)) {
            if (typeface == null) {
                Loading()
            } else {
                // Each line is its own label, since a line break has no glyph in most fonts.
                PREVIEW_LINES.forEach { line ->
                    // A label as wide as its text is left where the column puts it. With a modifier that
                    // fills the width, it would be centered in the space.
                    StyledText(
                        modifier = Modifier.padding(horizontal = SectionInset),
                        text = line,
                        typeface = typeface,
                        textSize = MaterialTheme.typography.displayMedium.fontSize,
                        textAlignment = TextAlignment.LEFT,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        lineHeightMultiplier = 1.1f
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaletteBlock(palettes: List<PaletteInfo>, paletteIndex: Int, onPaletteChange: (Int) -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = SectionInset, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Palette",
            style = fieldTitleStyle(MaterialTheme.typography.titleSmall),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // A chip is as high as its text asks, not as high as a finger, so that the row stays close
        // to the colors and starts exactly at the left edge of the content.
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                palettes.forEachIndexed { index, palette ->
                    FilterChip(
                        selected = index == paletteIndex,
                        onClick = { onPaletteChange(index) },
                        label = { Text(palette.name.ifEmpty { "${index + 1}" }) }
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            palettes.getOrNull(paletteIndex)?.colors?.forEach { color ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(width = 60.dp, height = 36.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(Color(color or 0xFF000000.toInt()))
                    )
                    Text(
                        text = hexColor(color),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun VariableFontsPreview() {
    // A preview has no native library, so there is no typeface for the preview text.
    DemoTheme {
        VariableFontsContent(
            fontIndex = 0, onFontChange = {},
            instances = listOf("Regular"), instanceIndex = 0, onInstanceChange = {},
            palettes = listOf(PaletteInfo("", listOf(0xFF513D32.toInt(), 0xFFF5B944.toInt()))),
            paletteIndex = 0, onPaletteChange = {},
            axes = listOf(AxisInfo(0, "Bevel", 0f, 100f, 100f)), onAxisChange = { _, _ -> },
            typeface = null, onBack = {}
        )
    }
}
