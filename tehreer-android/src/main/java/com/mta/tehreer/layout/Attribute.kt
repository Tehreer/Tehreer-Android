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

import android.text.style.ClickableSpan
import android.text.style.LeadingMarginSpan
import android.text.style.LineBackgroundSpan
import androidx.annotation.ColorInt
import com.mta.tehreer.sfnt.FontFeature
import com.mta.tehreer.graphics.Typeface as TehreerTypeface
import com.mta.tehreer.layout.TextAlignment as LineAlignment

/**
 * An attribute of a range of text, with its value. A [Typesetter] is given these, and hands them
 * back.
 *
 * Lengths are in pixels.
 *
 * @property name Which attribute it is.
 */
sealed class Attribute(val name: Name) {
    /** The typeface of the text. */
    data class Typeface(val typeface: TehreerTypeface) : Attribute(Name.TYPEFACE)

    /** The size of the em square. */
    data class TypeSize(val size: Float) : Attribute(Name.TYPE_SIZE)

    /** The horizontal scale of the glyphs, which is 1.0 by default. */
    data class ScaleX(val scale: Float) : Attribute(Name.SCALE_X)

    /** The vertical scale of the glyphs, which is 1.0 by default. */
    data class ScaleY(val scale: Float) : Attribute(Name.SCALE_Y)

    /** The distance that the text is raised above its baseline. */
    data class BaselineOffset(val offset: Float) : Attribute(Name.BASELINE_OFFSET)

    /** The slant of the glyphs: a positive value leans to the right, as italic text does. */
    data class Obliqueness(val obliqueness: Float) : Attribute(Name.OBLIQUENESS)

    /**
     * The content that is shown in place of the text. Set it on a single character, ideally the
     * object replacement character `U+FFFC`, as a line can break inside a longer range. A space or
     * a newline under it is still treated as one.
     */
    data class Replacement(val replacement: TextReplacement) : Attribute(Name.REPLACEMENT)

    /** The color that the text is painted with. */
    data class ForegroundColor(@ColorInt val color: Int) : Attribute(Name.FOREGROUND_COLOR)

    /** The color that is filled behind the text. */
    data class BackgroundColor(@ColorInt val color: Int) : Attribute(Name.BACKGROUND_COLOR)

    /** Whether a line is drawn below the text. `false` draws none, even where a default draws one. */
    data class Underline(val isDrawn: Boolean) : Attribute(Name.UNDERLINE)

    /** Whether a line is drawn through the text. `false` draws none, even where a default draws one. */
    data class Strikethrough(val isDrawn: Boolean) : Attribute(Name.STRIKETHROUGH)

    /** The color of the underline and of the strikethrough. */
    data class DecorationColor(@ColorInt val color: Int) : Attribute(Name.DECORATION_COLOR)

    /**
     * The OpenType language tag of the text, which
     * [ShapingEngine.getLanguageTag][com.mta.tehreer.sfnt.ShapingEngine.getLanguageTag] makes from a
     * name in the form of BCP 47.
     */
    data class Language(val tag: Int) : Attribute(Name.LANGUAGE)

    /**
     * The OpenType feature settings. A value of zero turns a feature off. If there are many values
     * for the same feature, the greatest one is used.
     */
    data class FontFeatures(val features: Set<FontFeature>) : Attribute(Name.FONT_FEATURES)

    /** The address that the text links to. */
    data class Link(val url: String) : Attribute(Name.LINK)

    /**
     * The spans of Android that are clicked, other than a plain link. The text views look them up in
     * the spans of the text; they change nothing in the layout.
     *
     * @property spans The spans that cover the range, in the order in which they were set.
     */
    data class Clickable(val spans: List<ClickableSpan>) : Attribute(Name.CLICKABLE) {
        constructor(span: ClickableSpan) : this(listOf(span))
    }

    /**
     * The spans of Android that paint a line background, such as the highlight of a range of lines.
     * A [ComposedFrame] paints them.
     *
     * @property spans The spans that cover the range, in the order in which they are painted.
     */
    data class LineBackground(val spans: List<LineBackgroundSpan>) : Attribute(Name.LINE_BACKGROUND) {
        constructor(span: LineBackgroundSpan) : this(listOf(span))
    }

    /**
     * The spans of Android that paint a leading margin, such as the stripe of a quote. A
     * [ComposedFrame] paints them. They do not indent the text, which [FirstLineHeadIndent] and
     * [HeadIndent] do. They apply to whole paragraphs, as do the attributes below.
     *
     * @property spans The spans of the paragraph, from its leading edge towards the text.
     */
    data class LeadingMargin(val spans: List<LeadingMarginSpan>) : Attribute(Name.LEADING_MARGIN) {
        constructor(span: LeadingMarginSpan) : this(listOf(span))
    }

    /** The alignment of the lines. This and the ones below apply to whole paragraphs. */
    data class TextAlignment(val alignment: LineAlignment) : Attribute(Name.TEXT_ALIGNMENT)

    /** The indent of the first lines at the leading edge. */
    data class FirstLineHeadIndent(val indent: Float) : Attribute(Name.FIRST_LINE_HEAD_INDENT)

    /** The indent of the other lines at the leading edge. */
    data class HeadIndent(val indent: Float) : Attribute(Name.HEAD_INDENT)

    /**
     * The indent at the trailing edge: if it is positive, the distance from the leading edge to the
     * trailing margin, and if it is zero or negative, the distance from the trailing edge without
     * its sign.
     */
    data class TailIndent(val indent: Float) : Attribute(Name.TAIL_INDENT)

    /** The number of lines that use the first line head indent. */
    data class FirstIndentLineCount(val count: Int) : Attribute(Name.FIRST_INDENT_LINE_COUNT)

    /** The space before the paragraph. */
    data class ParagraphSpacingBefore(val spacing: Float) : Attribute(Name.PARAGRAPH_SPACING_BEFORE)

    /** The space after the paragraph. */
    data class ParagraphSpacing(val spacing: Float) : Attribute(Name.PARAGRAPH_SPACING)

    /** The factor that scales the height of the lines. */
    data class LineHeightMultiple(val multiple: Float) : Attribute(Name.LINE_HEIGHT_MULTIPLE)

    /** The least height of a line. */
    data class MinimumLineHeight(val height: Float) : Attribute(Name.MINIMUM_LINE_HEIGHT)

    /** The greatest height of a line. */
    data class MaximumLineHeight(val height: Float) : Attribute(Name.MAXIMUM_LINE_HEIGHT)

    /** The extra space below each line. */
    data class LineSpacing(val spacing: Float) : Attribute(Name.LINE_SPACING)

    /** Which attribute it is, without a value, to read or to remove one. */
    enum class Name(internal val type: Int) {
        TYPEFACE(AttributeType.TYPEFACE),
        TYPE_SIZE(AttributeType.TYPE_SIZE),
        SCALE_X(AttributeType.SCALE_X),
        SCALE_Y(AttributeType.SCALE_Y),
        BASELINE_OFFSET(AttributeType.BASELINE_OFFSET),
        OBLIQUENESS(AttributeType.OBLIQUENESS),
        REPLACEMENT(AttributeType.REPLACEMENT),
        FOREGROUND_COLOR(AttributeType.FOREGROUND_COLOR),
        BACKGROUND_COLOR(AttributeType.BACKGROUND_COLOR),
        UNDERLINE(AttributeType.UNDERLINE),
        STRIKETHROUGH(AttributeType.STRIKETHROUGH),
        DECORATION_COLOR(AttributeType.DECORATION_COLOR),
        LANGUAGE(AttributeType.LANGUAGE),
        FONT_FEATURES(AttributeType.FONT_FEATURES),
        TEXT_ALIGNMENT(AttributeType.TEXT_ALIGNMENT),
        FIRST_LINE_HEAD_INDENT(AttributeType.FIRST_LINE_HEAD_INDENT),
        HEAD_INDENT(AttributeType.HEAD_INDENT),
        TAIL_INDENT(AttributeType.TAIL_INDENT),
        FIRST_INDENT_LINE_COUNT(AttributeType.FIRST_INDENT_LINE_COUNT),
        PARAGRAPH_SPACING_BEFORE(AttributeType.PARAGRAPH_SPACING_BEFORE),
        PARAGRAPH_SPACING(AttributeType.PARAGRAPH_SPACING),
        LINE_HEIGHT_MULTIPLE(AttributeType.LINE_HEIGHT_MULTIPLE),
        MINIMUM_LINE_HEIGHT(AttributeType.MINIMUM_LINE_HEIGHT),
        MAXIMUM_LINE_HEIGHT(AttributeType.MAXIMUM_LINE_HEIGHT),
        LINE_SPACING(AttributeType.LINE_SPACING),
        LINK(AttributeType.LINK),
        CLICKABLE(AttributeType.CLICKABLE),
        LEADING_MARGIN(AttributeType.LEADING_MARGIN),
        LINE_BACKGROUND(AttributeType.LINE_BACKGROUND)
    }
}

/**
 * The attributes that apply at an index of a [Typesetter], and how many characters they apply to.
 *
 * @property attributes The attributes that apply at the index.
 * @property length The number of characters, starting at the index, over which the attributes stay
 *           the same.
 */
class AttributeRun(val attributes: List<Attribute>, val length: Int)
