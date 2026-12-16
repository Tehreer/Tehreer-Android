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
import android.graphics.Color as AndroidColor
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mta.tehreer.compose.ui.ScrollableText
import com.mta.tehreer.compose.ui.TextHighlight
import com.mta.tehreer.compose.ui.rememberScrollableTextState
import com.mta.tehreer.demo.Fonts
import com.mta.tehreer.demo.rememberTypeface
import com.mta.tehreer.demo.ui.DemoScaffold
import com.mta.tehreer.demo.ui.DemoTheme
import com.mta.tehreer.demo.ui.Loading
import com.mta.tehreer.demo.ui.LabeledSlider
import com.mta.tehreer.demo.ui.Section
import com.mta.tehreer.demo.ui.SectionInset
import androidx.compose.foundation.layout.fillMaxSize
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.layout.TextAlignment
import org.json.JSONArray

private const val MIN_TEXT_SIZE = 24f
private const val MAX_TEXT_SIZE = 64f
private const val DEFAULT_TEXT_SIZE = 36f

internal class Surah(val text: Spanned, val ranges: List<IntRange>)

/**
 * The verses one after another: a line break after the first verse and two spaces after the others,
 * with the colors of their words applied in order.
 */
private fun loadSurah(json: String): Surah {
    val ayahs = JSONArray(json)
    val surah = SpannableStringBuilder()
    val ranges = ArrayList<IntRange>()

    for (i in 0 until ayahs.length()) {
        val ayah = ayahs.getJSONObject(i)
        val offset = surah.length
        surah.append(ayah.getString("text"))
        ranges.add(offset until surah.length)

        val attributes = ayah.getJSONArray("attributes")
        for (j in 0 until attributes.length()) {
            val attribute = attributes.getJSONObject(j)
            surah.setSpan(
                ForegroundColorSpan(AndroidColor.parseColor("#" + attribute.getString("color"))),
                offset + attribute.getInt("start"),
                offset + attribute.getInt("end"),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        surah.append(if (i == 0) "\n" else "  ")
    }

    return Surah(surah, ranges)
}

@Composable
fun ScrollableTextScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val typeface by rememberTypeface(Fonts.quran)
    val surah = remember {
        loadSurah(context.assets.open("AlKahf.json").bufferedReader().use { it.readText() })
    }

    ScrollableTextContent(surah, typeface, onBack)
}

@Composable
internal fun ScrollableTextContent(surah: Surah, typeface: Typeface?, onBack: () -> Unit) {
    val state = rememberScrollableTextState()
    var size by remember { mutableFloatStateOf(DEFAULT_TEXT_SIZE) }
    var applied by remember { mutableFloatStateOf(DEFAULT_TEXT_SIZE) }
    var selected by remember { mutableStateOf<Int?>(null) }

    val highlights = remember(selected) {
        selected?.let { listOf(TextHighlight(surah.ranges[it].first, surah.ranges[it].last + 1)) } ?: emptyList()
    }

    DemoScaffold(title = "Scrollable Text", onBack = onBack, isScrollable = false) {
        Section(contentPadding = PaddingValues(vertical = 8.dp)) {
            // The verse is deselected when the slider is grabbed, and the text is resized when it
            // is released.
            LabeledSlider(
                title = "Text size",
                value = size,
                onValueChange = {
                    if (it != size) selected = null
                    size = it
                },
                onValueChangeFinished = { applied = size },
                valueRange = MIN_TEXT_SIZE..MAX_TEXT_SIZE,
                format = { "${it.toInt()} sp" }
            )
        }

        Section(
            modifier = Modifier.weight(1f),
            title = "Al Kahf",
            contentPadding = PaddingValues(0.dp),
            shape = RectangleShape
        ) {
            if (typeface == null) {
                Loading()
            } else {
                ScrollableText(
                    modifier = Modifier
                        .fillMaxSize()
                        .nonInteractiveScrollbar(state.scrollIndicatorState, Orientation.Vertical),
                    spanned = surah.text,
                    state = state,
                    typeface = typeface,
                    textSize = applied.sp,
                    textAlignment = TextAlignment.CENTER,
                    textColor = MaterialTheme.colorScheme.onSurface,
                    lineHeightMultiplier = 0.8f,
                    isJustificationEnabled = true,
                    separatorColor = MaterialTheme.colorScheme.outlineVariant,
                    contentPadding = PaddingValues(horizontal = SectionInset, vertical = 8.dp),
                    highlights = highlights,
                    highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                    onTap = { charIndex ->
                        val verse = charIndex?.let { index -> surah.ranges.indexOfFirst { index in it } } ?: -1
                        selected = if (verse < 0 || verse == selected) null else verse
                    }
                )
            }
        }
    }
}

@Preview
@Composable
private fun ScrollableTextPreview() {
    // A preview has no native library, so there is no typeface and the text waits for it.
    DemoTheme {
        ScrollableTextContent(Surah(SpannableStringBuilder(""), emptyList()), typeface = null, onBack = {})
    }
}
