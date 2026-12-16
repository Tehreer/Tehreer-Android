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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mta.tehreer.demo.FontOption
import com.mta.tehreer.demo.Fonts
import com.mta.tehreer.demo.rememberTypeface
import com.mta.tehreer.demo.ui.DemoScaffold
import com.mta.tehreer.demo.ui.DemoTheme
import com.mta.tehreer.demo.ui.FontDropdown
import com.mta.tehreer.demo.ui.Definition
import com.mta.tehreer.demo.ui.DefinitionTextStyle
import com.mta.tehreer.demo.ui.GlyphThumbnail
import androidx.compose.foundation.layout.Column
import com.mta.tehreer.demo.ui.Loading
import com.mta.tehreer.demo.ui.Section
import com.mta.tehreer.demo.ui.Separated
import com.mta.tehreer.demo.ui.SectionInset
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.sfnt.SfntTag
import com.mta.tehreer.sfnt.ShapingEngine

private const val DEFAULT_TEXT = "زبان کو مختلف علامتوں اور رموز کے ذریعے لکھنے کو تحریر کہتے ہیں۔"

internal class Settings(val typeSize: Int, val script: String, val language: String, val text: String)

internal class GlyphInfo(val id: Int, val x: Int, val y: Int, val advance: Int)

internal class CharacterInfo(val shown: String, val code: String)

internal class Cluster(val characters: List<CharacterInfo>, val glyphs: List<GlyphInfo>)

private fun hex(value: Int) = "%04X".format(value)

private fun round(value: Float) = (value + 0.5f).toInt()

private fun isValidTag(tag: String) = try {
    SfntTag.make(tag)
    true
} catch (e: IllegalArgumentException) {
    false
}

private fun describe(codePoint: Int): CharacterInfo {
    val shown = when {
        codePoint == 0x20 -> "␣"
        codePoint < 0x20 || codePoint == 0x2029 -> "↵"
        else -> String(Character.toChars(codePoint))
    }
    return CharacterInfo(shown, hex(codePoint))
}

/** Shapes the text and groups its characters and glyphs by cluster. */
private fun shape(typeface: Typeface, settings: Settings): List<Cluster> {
    val scriptTag = SfntTag.make(settings.script)
    val engine = ShapingEngine()
    engine.typeface = typeface
    engine.typeSize = settings.typeSize.toFloat()
    engine.scriptTag = scriptTag
    engine.languageTag = SfntTag.make(settings.language)
    engine.writingDirection = ShapingEngine.getScriptDirection(scriptTag)

    val text = settings.text
    val result = engine.shapeText(text, 0, text.length)
    val clusterMap = result.clusterMap
    val glyphIds = result.glyphIds
    val offsets = result.glyphOffsets
    val advances = result.glyphAdvances

    val starts = (0 until clusterMap.size()).map { clusterMap[it] }.distinct().sorted()
    val clusters = ArrayList<Cluster>()
    var index = 0

    while (index < clusterMap.size()) {
        val glyphStart = clusterMap[index]
        var end = index
        while (end < clusterMap.size() && clusterMap[end] == glyphStart) {
            end++
        }
        val next = starts.getOrNull(starts.indexOf(glyphStart) + 1) ?: glyphIds.size()

        val characters = ArrayList<CharacterInfo>()
        var at = index
        while (at < end) {
            val codePoint = text.codePointAt(at)
            characters.add(describe(codePoint))
            at += Character.charCount(codePoint)
        }
        val glyphs = (glyphStart until next).map {
            GlyphInfo(glyphIds[it], round(offsets.getX(it)), round(offsets.getY(it)), round(advances[it]))
        }

        clusters.add(Cluster(characters, glyphs))
        index = end
    }

    return clusters
}

@Composable
fun ShapingScreen(onBack: () -> Unit) {
    var font by remember { mutableStateOf(Fonts.defaultText) }
    val typeface by rememberTypeface(font)
    var applied by remember { mutableStateOf<Settings?>(Settings(2048, "arab", "dflt", DEFAULT_TEXT)) }

    val outcome = remember(applied, typeface) {
        val settings = applied
        val current = typeface

        if (settings == null || current == null) {
            null
        } else {
            try {
                Result.success(shape(current, settings))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    ShapingContent(font, { font = it }, typeface, outcome, { applied = it }, onBack)
}

@Composable
internal fun ShapingContent(
    font: FontOption,
    onFontChange: (FontOption) -> Unit,
    typeface: Typeface?,
    outcome: Result<List<Cluster>>?,
    onShape: (Settings) -> Unit,
    onBack: () -> Unit
) {
    var typeSize by remember { mutableStateOf("2048") }
    var script by remember { mutableStateOf("arab") }
    var language by remember { mutableStateOf("dflt") }
    var text by remember { mutableStateOf(DEFAULT_TEXT) }

    val problem = when {
        typeSize.toIntOrNull()?.let { it > 0 } != true -> "Write a valid type size!"
        !isValidTag(script) -> "Write a valid script tag!"
        !isValidTag(language) -> "Write a valid language tag!"
        text.isEmpty() -> "Please write something!"
        else -> null
    }

    DemoScaffold(title = "OpenType Shaping", onBack = onBack) {
        Section(contentPadding = PaddingValues(top = 16.dp)) {
            FontDropdown(
                fonts = Fonts.text,
                selected = font,
                onSelect = onFontChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SectionInset),
                enabled = typeface != null
            )
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = typeSize,
                    onValueChange = { typeSize = it.filter(Char::isDigit).take(4) },
                    modifier = Modifier.weight(1f),
                    label = { Text("Type size") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = script,
                    onValueChange = { script = it.take(4) },
                    modifier = Modifier.weight(1f),
                    label = { Text("Script") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = language,
                    onValueChange = { language = it.take(4) },
                    modifier = Modifier.weight(1f),
                    label = { Text("Language") },
                    singleLine = true
                )
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                label = { Text("Text") },
                minLines = 2,
                isError = problem != null,
                supportingText = problem?.let { { Text(it) } }
            )
            Button(
                onClick = { onShape(Settings(typeSize.toInt(), script, language, text)) },
                enabled = problem == null && typeface != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text("Shape")
            }
        }

        if (typeface == null) {
            Loading()
        }

        outcome?.exceptionOrNull()?.let {
            Text(
                text = "Could not shape the text: ${it.message}",
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.error
            )
        }

        outcome?.getOrNull()?.let { clusters ->
            Section(
                title = "Shaping Info",
                meta = "${clusters.size} cluster${if (clusters.size == 1) "" else "s"}"
            ) {
                Separated(clusters.withIndex().toList()) { (index, cluster) ->
                    ClusterItem(index + 1, cluster, typeface)
                }
            }
        }
    }
}

@Composable
private fun ClusterItem(number: Int, cluster: Cluster, typeface: Typeface?) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = "Cluster $number",
            modifier = Modifier.padding(horizontal = SectionInset, vertical = 4.dp),
            style = fieldTitleStyle(DefinitionTextStyle),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(modifier = Modifier.padding(start = SectionInset)) {
            // Only the first character of a cluster is named; the others show an ellipsis instead.
            cluster.characters.forEachIndexed { index, character ->
                ClusterRow(if (index == 0) "Character" else "...", "U+${character.code}  ${character.shown}")
            }
            cluster.glyphs.forEach { glyph ->
                ClusterRow("Glyph", "0x${hex(glyph.id)}", trailing = { GlyphThumbnail(typeface, glyph.id) })
                ClusterRow("Offset", "(${glyph.x}, ${glyph.y})")
                ClusterRow("Advance", glyph.advance.toString())
            }
        }
    }
}

@Composable
private fun ClusterRow(term: String, value: String, trailing: (@Composable () -> Unit)? = null) {
    // The details are set smaller than the heading of their cluster, so that the heading stands out.
    Definition(
        term, value,
        isMono = true,
        isTermMono = true,
        isCompact = true,
        textStyle = MaterialTheme.typography.bodySmall,
        trailing = trailing
    )
}

@Preview
@Composable
private fun ShapingPreview() {
    val clusters = listOf(
        Cluster(listOf(CharacterInfo("ز", "0632")), listOf(GlyphInfo(0xEF, 0, 0, 32))),
        Cluster(
            listOf(CharacterInfo("ب", "0628"), CharacterInfo("ا", "0627")),
            listOf(GlyphInfo(0x70F, 0, 0, 48))
        )
    )

    DemoTheme {
        ShapingContent(Fonts.defaultText, {}, typeface = null, outcome = Result.success(clusters), onShape = {}, onBack = {})
    }
}
