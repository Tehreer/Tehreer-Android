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

package com.mta.tehreer.layout

import android.os.Build
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.text.style.LineBackgroundSpan
import android.text.style.LocaleSpan
import android.text.style.MetricAffectingSpan
import android.text.style.ReplacementSpan
import android.text.style.StrikethroughSpan
import android.text.style.TextAppearanceSpan
import android.text.style.URLSpan
import android.text.style.UnderlineSpan
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.layout.style.DecorationColorSpan
import com.mta.tehreer.layout.style.FontFeaturesSpan
import com.mta.tehreer.sfnt.ShapingEngine
import java.util.IdentityHashMap

/**
 * Sets the attributes of Core on a text, which has the string of a spanned text already. The spans
 * of the spanned text are resolved all together, as they apply one after the other on the ranges
 * where they overlap. Core merges the ranges that end up with the same attributes, so that they
 * are shaped together.
 */
internal class SpannedConverter(
    private val text: MutableTypesetter,
    private val spanned: Spanned,
    private val defaultAttributes: List<Attribute>
) {
    fun convert() {
        setRunAttributes(RunStyle.initial(defaultAttributes))
        setReplacementAttributes()
        setColorAttributes()
        setDecorationAttributes()
        setShapingAttributes()
        setParagraphAttributes()
        setUnknownSpanAttributes()
    }

    private fun setRunAttributes(initial: RunStyle) {
        // A span that others split is still one replacement, made with the metrics where it starts.
        val replacements = IdentityHashMap<ReplacementSpan, TextReplacement>()
        var start = 0

        while (start < spanned.length) {
            val end = spanned.nextSpanTransition(start, spanned.length, MetricAffectingSpan::class.java)
            val style = initial.with(spanned.getSpans(start, end, MetricAffectingSpan::class.java))

            val typeface = style.typeface
            require(typeface != null) { "No typeface is specified for range [$start, $end)" }

            if (style.hasTypeface) {
                set(Attribute.Typeface(typeface), start, end)
            }
            if (style.hasTypeSize) {
                set(Attribute.TypeSize(style.typeSize), start, end)
            }
            if (style.hasScaleX) {
                set(Attribute.ScaleX(style.scaleX), start, end)
            }
            if (style.hasBaselineShift) {
                set(Attribute.BaselineOffset(style.baselineShift), start, end)
            }

            style.replacement?.let { span ->
                val replacement = replacements.getOrPut(span) { createReplacement(span, typeface, style.typeSize) }
                set(Attribute.Replacement(replacement), start, end)
            }

            start = end
        }
    }

    private fun createReplacement(span: ReplacementSpan, typeface: Typeface, typeSize: Float): TextReplacement {
        val sizeByEm = typeSize / typeface.unitsPerEm
        val text = spanned.subSequence(spanned.getSpanStart(span), spanned.getSpanEnd(span)).toString()

        return SpanReplacement.of(
            span, text,
            typeface.ascent * sizeByEm, typeface.descent * sizeByEm, typeface.leading * sizeByEm
        )
    }

    private fun setReplacementAttributes() {
        for (replacement in spanned.getSpans(0, spanned.length, TextReplacement::class.java)) {
            forEachRange(replacement) { start, end -> set(Attribute.Replacement(replacement), start, end) }
        }
    }

    private fun set(attribute: Attribute, start: Int, end: Int) = text.setAttribute(attribute, start, end)

    // The color of a span replaces those that came before it where they overlap.
    private fun setColorAttributes() {
        for (span in spanned.getSpans(0, spanned.length, ForegroundColorSpan::class.java)) {
            forEachRange(span) { start, end -> set(Attribute.ForegroundColor(span.foregroundColor), start, end) }
        }
    }

    private fun setDecorationAttributes() {
        for (span in spanned.getSpans(0, spanned.length, BackgroundColorSpan::class.java)) {
            forEachRange(span) { start, end -> set(Attribute.BackgroundColor(span.backgroundColor), start, end) }
        }
        for (span in spanned.getSpans(0, spanned.length, UnderlineSpan::class.java)) {
            forEachRange(span) { start, end -> set(Attribute.Underline(true), start, end) }
        }
        for (span in spanned.getSpans(0, spanned.length, StrikethroughSpan::class.java)) {
            forEachRange(span) { start, end -> set(Attribute.Strikethrough(true), start, end) }
        }
        for (span in spanned.getSpans(0, spanned.length, DecorationColorSpan::class.java)) {
            forEachRange(span) { start, end -> set(Attribute.DecorationColor(span.color), start, end) }
        }
    }

    private fun setShapingAttributes() {
        for (span in spanned.getSpans(0, spanned.length, LocaleSpan::class.java)) {
            val locale = span.locale ?: continue
            val languageTag = ShapingEngine.getLanguageTag(locale.toLanguageTag())

            forEachRange(span) { start, end -> set(Attribute.Language(languageTag), start, end) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            for (span in spanned.getSpans(0, spanned.length, TextAppearanceSpan::class.java)) {
                val features = parseFontFeatureSettings(span.fontFeatureSettings ?: continue)
                if (features.isNotEmpty()) {
                    forEachRange(span) { start, end -> set(Attribute.FontFeatures(features), start, end) }
                }
            }
        }
        // After the above, so that the span of this library is kept where the two overlap.
        for (span in spanned.getSpans(0, spanned.length, FontFeaturesSpan::class.java)) {
            forEachRange(span) { start, end -> set(Attribute.FontFeatures(span.features), start, end) }
        }
    }

    private inline fun forEachRange(span: Any, action: (start: Int, end: Int) -> Unit) {
        val start = spanned.getSpanStart(span)
        val end = spanned.getSpanEnd(span)

        if (start < end) {
            action(start, end)
        }
    }

    private fun setParagraphAttributes() {
        for (paragraph in ParagraphInput.of(spanned)) {
            val start = paragraph.start
            val end = paragraph.end

            paragraph.alignment?.let { set(Attribute.TextAlignment(it), start, end) }

            if (paragraph.hasMargin) {
                set(Attribute.FirstLineHeadIndent(paragraph.firstMargin), start, end)
                set(Attribute.HeadIndent(paragraph.restMargin), start, end)
                set(Attribute.FirstIndentLineCount(paragraph.firstLineCount), start, end)
            }
            if (paragraph.paintedMargins.isNotEmpty()) {
                set(Attribute.LeadingMargin(paragraph.paintedMargins), start, end)
            }
        }
    }

    // The spans that Core does not know, which the frames and the text views look for. The margins
    // are set with the paragraphs.
    private fun setUnknownSpanAttributes() {
        // A subclass can do something else than opening its address.
        fun isLink(span: ClickableSpan) = span.javaClass == URLSpan::class.java

        for (span in spanned.getSpans(0, spanned.length, URLSpan::class.java)) {
            if (isLink(span)) {
                forEachRange(span) { start, end -> set(Attribute.Link(span.url ?: ""), start, end) }
            }
        }
        forEachOverlap(ClickableSpan::class.java) { spans, start, end ->
            val clickables = spans.filterNot { isLink(it) }
            if (clickables.isNotEmpty()) {
                set(Attribute.Clickable(clickables), start, end)
            }
        }
        forEachOverlap(LineBackgroundSpan::class.java) { spans, start, end ->
            set(Attribute.LineBackground(spans), start, end)
        }
    }

    /** Goes through the ranges that the same spans of a kind cover, with these spans. */
    private inline fun <T : Any> forEachOverlap(
        kind: Class<T>, action: (spans: List<T>, start: Int, end: Int) -> Unit
    ) {
        var start = 0

        while (start < spanned.length) {
            val end = spanned.nextSpanTransition(start, spanned.length, kind)
            // An empty span is found as well where the range begins.
            val spans = spanned.getSpans(start, end, kind).filter { spanned.getSpanEnd(it) > start }

            if (spans.isNotEmpty()) {
                action(spans, start, end)
            }

            start = end
        }
    }
}
