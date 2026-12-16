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

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mta.tehreer.compose.ui.StyledText
import com.mta.tehreer.compose.ui.StyledTextState
import com.mta.tehreer.compose.ui.rememberStyledTextState
import com.mta.tehreer.demo.Fonts
import com.mta.tehreer.demo.rememberTypeface
import com.mta.tehreer.demo.ui.DemoScaffold
import com.mta.tehreer.demo.ui.DemoTheme
import com.mta.tehreer.demo.ui.Loading
import com.mta.tehreer.demo.ui.Section
import com.mta.tehreer.demo.ui.SectionInset
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.layout.TextAlignment
import org.json.JSONObject

private const val ARTICLE_REFERENCE = "https://ur.wikipedia.org/wiki/OpenType"

/** A part of the article that opens a page, with the characters that it covers. */
internal class Link(val from: Int, val to: Int, val href: String)

internal class Article(val title: String, val text: Spanned, val links: List<Link>)

/** The article with the colors and the links of its segments, from the bundled description. */
private fun loadArticle(context: Context): Article {
    val json = JSONObject(context.assets.open("article.json").bufferedReader().use { it.readText() })
    val segments = json.getJSONArray("segments")
    val builder = SpannableStringBuilder()
    val links = ArrayList<Link>()

    for (i in 0 until segments.length()) {
        val segment = segments.getJSONObject(i)
        val start = builder.length
        builder.append(segment.getString("text"))

        if (segment.has("color")) {
            builder.setSpan(
                ForegroundColorSpan(AndroidColor.parseColor(segment.getString("color"))),
                start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        if (segment.has("href")) {
            links.add(Link(start, builder.length, segment.getString("href")))
        }
    }

    return Article(json.getString("title"), builder, links)
}

private fun open(context: Context, href: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(href)))
    } catch (e: ActivityNotFoundException) {
        // There is no browser to show the page.
    }
}

@Composable
fun StyledTextScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val typeface by rememberTypeface(Fonts.defaultText)
    val article = remember { loadArticle(context) }

    StyledTextContent(article, typeface, onBack, onOpen = { open(context, it) })
}

@Composable
internal fun StyledTextContent(article: Article, typeface: Typeface?, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val state = rememberStyledTextState()

    DemoScaffold(title = "Styled Text", onBack = onBack) {
        Section(contentPadding = PaddingValues(SectionInset)) {
            Text(
                text = article.title,
                style = MaterialTheme.typography.headlineMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.primary
            )
            if (typeface == null) {
                Loading()
            } else {
                LinkedStyledText(article, typeface, state, onOpen)
            }
            TextButton(onClick = { onOpen(ARTICLE_REFERENCE) }) {
                Text("Read the full article", fontStyle = FontStyle.Italic)
            }
        }
    }
}

/** The article in a label, with a tint behind the link that is under the finger, and a tap that opens it. */
@Composable
private fun LinkedStyledText(article: Article, typeface: Typeface, state: StyledTextState, onOpen: (String) -> Unit) {
    var pressed by remember { mutableStateOf<Link?>(null) }
    val tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    val linkAt = { index: Int? -> index?.let { at -> article.links.firstOrNull { at >= it.from && at < it.to } } }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            // The label has a tap handler of its own, which takes the touch before a handler of this
            // box could see it in the main pass. So the press is followed in the initial pass, which
            // runs before the label's handler and consumes nothing.
            .pointerInput(article, state) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    pressed = linkAt(state.getCharIndexAtPosition(down.position.x, down.position.y))
                    waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    pressed = null
                }
            }
            .drawBehind {
                pressed?.let { link ->
                    for (rect in state.getSelectionRects(link.from, link.to)) {
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(rect.left, rect.top),
                            size = Size(rect.width(), rect.height()),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                }
            }
    ) {
        StyledText(
            modifier = Modifier.fillMaxWidth(),
            spanned = article.text,
            typeface = typeface,
            textSize = MaterialTheme.typography.headlineMedium.fontSize,
            textColor = MaterialTheme.colorScheme.onSurface,
            textAlignment = TextAlignment.RIGHT,
            lineHeightMultiplier = 1.3f,
            state = state,
            onTap = { index -> linkAt(index)?.let { onOpen(it.href) } }
        )
    }
}

@Preview
@Composable
private fun StyledTextPreview() {
    // A preview has no native library, so there is no typeface and the label waits for it.
    DemoTheme {
        StyledTextContent(Article("OpenType", SpannableStringBuilder(""), emptyList()), typeface = null, onBack = {}, onOpen = {})
    }
}
