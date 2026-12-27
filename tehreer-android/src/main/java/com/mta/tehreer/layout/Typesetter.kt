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

import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.SpannedString
import android.text.style.AlignmentSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.LineBackgroundSpan
import android.text.style.ScaleXSpan
import android.text.style.StrikethroughSpan
import android.text.style.URLSpan
import android.text.style.UnderlineSpan
import com.mta.tehreer.JniBridge
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.layout.style.DecorationColorSpan
import com.mta.tehreer.layout.style.FontFeaturesSpan
import com.mta.tehreer.layout.style.TypeSizeSpan
import com.mta.tehreer.layout.style.TypefaceSpan
import com.mta.tehreer.sfnt.FontFeature

/**
 * The `Typesetter` class holds a text, which is UTF-16 characters along with the attributes of
 * their ranges (typeface, type size, colors, decorations, language, font features and so on), shapes
 * it, and creates lines from it. It can be used to create lines, perform line breaking, search for
 * boundaries, and do other contextual analysis based on the characters in the string. A
 * [FrameResolver] lays out the frames of a typesetter.
 *
 * Each paragraph of the text is shaped when the paragraph is made or changed, so lines can be made
 * over and over again for different ranges, extents and settings without shaping the text again.
 *
 * A typesetter does not change once it is created, so it can be shared between threads. Use
 * [MutableTypesetter] to edit a text.
 *
 * ### Spans and attributes
 *
 * A typesetter is read and edited through [Attribute]. A `Spanned` is a convenience to make one:
 * the attributes that its spans stand for are set on the ranges that they cover. [toSpanned] makes
 * spans from attributes again:
 *
 * | Attribute | Span |
 * |-----------|------|
 * | typeface | [TypefaceSpan] |
 * | type size | [TypeSizeSpan] |
 * | horizontal scale | `ScaleXSpan` |
 * | foreground color | `ForegroundColorSpan` |
 * | background color | `BackgroundColorSpan` |
 * | underline | `UnderlineSpan` |
 * | strikethrough | `StrikethroughSpan` |
 * | decoration color | [DecorationColorSpan] |
 * | font features | [FontFeaturesSpan], or the settings of a `TextAppearanceSpan` from Android 10 |
 * | replacement | the `ReplacementSpan` or [TextReplacement] that was set |
 * | text alignment (leading, center, trailing) | `AlignmentSpan.Standard` |
 * | first line and other indents | `LeadingMarginSpan.Standard` |
 * | link | `URLSpan` |
 * | clickable | the `ClickableSpan` that was set |
 * | leading margin | the `LeadingMarginSpan` that was set |
 * | line background | the `LineBackgroundSpan` that was set |
 *
 * The spans that depend on the text around them, such as `StyleSpan`, `RelativeSizeSpan` and
 * `SuperscriptSpan`, are resolved when the typesetter is made, so they come back as the typeface,
 * size or baseline offset that they resulted in. The other attributes have no span to come back as,
 * and the default attributes do not come back at all.
 */
open class Typesetter internal constructor(
    internal val nativeTypesetter: Long,
    /** The typefaces of the text, by the handles that Core knows them with. */
    internal val typefaces: HashMap<Long, Typeface>,
    /** The holders of the replacement spans, by the handles of their replacements in Core. */
    internal val holders: HashMap<Long, ReplacementHolder>,
    /** The spans that Core only refers to weakly, by the handles of the values that hold them. */
    internal val spans: HashMap<Long, List<Any>>,
    /**
     * The attributes that apply where the text does not set its own, as they were given when the
     * typesetter was created.
     */
    val defaultAttributes: List<Attribute>
) {
    private val spannedLock = Any()
    private var cachedSpanned: Spanned? = null

    private class Finalizer(private val nativeTypesetter: Long) {
        @Suppress("unused")
        protected fun finalize() {
            nDispose(nativeTypesetter)
        }
    }

    private val finalizer: Finalizer

    init {
        check(nativeTypesetter != 0L) { "Could not create the typesetter" }

        finalizer = Finalizer(nativeTypesetter)
    }

    /**
     * Constructs the typesetter object using a string that has no attributes. Lines can only be
     * made from it if a default attribute gives it a typeface; else it is for the queries that need
     * none, such as [findBoundary] and [getBoundaryRange].
     *
     * @param string The string of the text.
     * @param defaultAttributes The attributes that apply where the text does not set its own. A text
     *        replacement is not used as a default.
     */
    @JvmOverloads
    constructor(string: String, defaultAttributes: List<Attribute> = emptyList()) : this(
        string, defaultAttributes, HashMap(), HashMap()
    )

    private constructor(
        string: String, defaultAttributes: List<Attribute>, typefaces: HashMap<Long, Typeface>,
        spans: HashMap<Long, List<Any>>
    ) : this(
        withNativeAttributes(defaultAttributes, typefaces, spans) { types, values ->
            nCreate(string, types, values)
        },
        typefaces, HashMap(), spans, defaultAttributes.toList()
    )

    /**
     * Constructs the typesetter object using given text, typeface and type size.
     *
     * @param text The text to typeset.
     * @param typeface The typeface to use.
     * @param typeSize The type size to apply.
     *
     * @throws IllegalArgumentException if `text` is empty.
     */
    constructor(text: String, typeface: Typeface, typeSize: Float) : this(
        createSpanned(text, typeface, typeSize)
    )

    /**
     * Constructs the typesetter object using a spanned text. The attributes that its spans stand
     * for are set on the ranges that the spans cover, see the table in [Typesetter].
     *
     * @param spanned The spanned text to typeset.
     * @param defaultAttributes The attributes that apply where the text does not set its own. A text
     *        replacement is not used as a default.
     *
     * @throws IllegalArgumentException if `spanned` is empty, or a part of it has no typeface.
     */
    @JvmOverloads
    constructor(spanned: Spanned, defaultAttributes: List<Attribute> = emptyList()) : this(
        createMutable(spanned, defaultAttributes)
    )

    // The temporary typesetter shares the shaping of its paragraphs with the copy, and hands over
    // the typefaces, the replacements and the spans that it knows.
    private constructor(temporary: MutableTypesetter) : this(
        nCreateCopy(temporary.nativeTypesetter), temporary.typefaces, temporary.holders,
        temporary.spans, temporary.defaultAttributes
    )

    /**
     * Whether this typesetter can be edited.
     */
    open val isMutable: Boolean
        get() = false

    /**
     * The typefaces and the replacements that the lines made now keep. A mutable typesetter can be
     * edited afterwards, so it gives a snapshot.
     */
    internal open val lineTypefaces: Map<Long, Typeface>
        get() = typefaces

    internal open val lineHolders: Map<Long, ReplacementHolder>
        get() = holders

    /**
     * The spanned text that the frames made now paint from. It is made when a frame is first drawn,
     * as most frames are only drawn line by line.
     */
    internal open val frameSource: Lazy<Spanned>
        get() = lazy { toSpanned() }

    /**
     * The number of UTF-16 characters in this typesetter.
     */
    val length: Int
        get() = nGetLength(nativeTypesetter)

    /**
     * The string of this typesetter.
     */
    val string: String
        get() = getString(0, length)

    /**
     * Returns the string of a range of this typesetter.
     *
     * @param startIndex The index to the first character of the range.
     * @param endIndex The index after the last character of the range.
     * @return The string of the range.
     *
     * @throws IllegalArgumentException if the range is not within this typesetter.
     */
    fun getString(startIndex: Int, endIndex: Int): String {
        checkRange(startIndex, endIndex)

        return nGetString(nativeTypesetter, startIndex, endIndex) ?: ""
    }

    /**
     * Returns the attributes at an index, and how many characters they apply to.
     *
     * @param index The index of a character.
     * @return The attributes that the character has, along with the length of the run, starting at
     *         the index, over which they stay the same. It is `null` if the index is not within the
     *         text.
     */
    fun getAttributes(index: Int): AttributeRun? {
        if (index < 0 || index >= length) {
            return null
        }

        val runLength = IntArray(1)
        val items = nGetAttributes(nativeTypesetter, index, runLength) ?: return null
        val attributes = ArrayList<Attribute>(items.size / 2)

        for (i in 0 until items.size step 2) {
            createAttribute(items[i].toInt(), items[i + 1])?.let { attributes.add(it) }
        }

        return AttributeRun(attributes, runLength[0])
    }

    /**
     * Returns one attribute at an index.
     *
     * @param name The attribute to look for.
     * @param index The index of a character.
     * @return The attribute with its value, or `null` if the character does not have it.
     */
    fun getAttribute(name: Attribute.Name, index: Int): Attribute? {
        if (index < 0 || index >= length) {
            return null
        }

        val items = nGetAttributes(nativeTypesetter, index, IntArray(1)) ?: return null
        val item = (0 until items.size step 2).firstOrNull { items[it].toInt() == name.type } ?: return null

        return createAttribute(name.type, items[item + 1])
    }

    /**
     * Returns an immutable copy of this typesetter, which shares the shaping of the paragraphs, so
     * it costs little. This typesetter can be changed afterwards without changing the copy.
     *
     * @throws IllegalStateException if this typesetter is in the middle of a group of edits.
     */
    fun copy(): Typesetter {
        val nativeCopy = nCreateCopy(nativeTypesetter)
        check(nativeCopy != 0L) { "Could not copy the typesetter" }

        return Typesetter(nativeCopy, HashMap(typefaces), HashMap(holders), HashMap(spans), defaultAttributes)
            .also { it.cachedSpanned = synchronized(spannedLock) { cachedSpanned } }
    }

    /**
     * Returns a mutable copy of this typesetter. It can be edited while this typesetter remains
     * unchanged.
     *
     * @throws IllegalStateException if this typesetter is in the middle of a group of edits.
     */
    fun mutableCopy(): MutableTypesetter {
        val nativeCopy = nCreateMutableCopy(nativeTypesetter)
        check(nativeCopy != 0L) { "Could not copy the typesetter" }

        return MutableTypesetter(
            nativeCopy, HashMap(typefaces), HashMap(holders), HashMap(spans), defaultAttributes
        )
    }

    /**
     * Returns the text with the spans that its attributes stand for, see the table in [Typesetter]. A
     * span covers the ranges that follow each other with the same value. A span object can be in a text
     * only once, so one that was set on separate ranges is on the last of them.
     */
    fun toSpanned(): Spanned = synchronized(spannedLock) {
        cachedSpanned ?: createSpanned().also { cachedSpanned = it }
    }

    /** Forgets the spanned text, which an edit makes stale. */
    internal fun discardSpanned() = synchronized(spannedLock) { cachedSpanned = null }

    private fun createSpanned(): Spanned {
        val ranges = ArrayList<SpanRange>()
        var open = emptyMap<Any, SpanRange>()
        var index = 0

        while (index < length) {
            val run = getAttributes(index) ?: break
            val end = index + run.length
            val current = HashMap<Any, SpanRange>()

            // A span that the run before had as well goes on.
            for ((key, span) in createSpans(run.attributes)) {
                val range = open[key] ?: current[key] ?: SpanRange(span, index, end).also { ranges.add(it) }
                range.end = end
                current[key] = range
            }

            open = current
            index = end
        }

        // The order in which the spans start is that in which a frame paints them.
        val spanned = SpannableString(string)
        for (range in ranges) {
            spanned.setSpan(range.span, range.start, range.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        return SpannedString(spanned)
    }

    /**
     * Returns whether the other object is a typesetter of the same text, with the same attributes and
     * the same default attributes. A typeface, a text replacement and a span are equal only to
     * themselves. Whether a typesetter is mutable does not matter.
     */
    override fun equals(other: Any?): Boolean =
        this === other || other is Typesetter && nIsEqual(nativeTypesetter, other.nativeTypesetter)

    /** Returns a hash code of the length of the text, which editing changes. */
    override fun hashCode(): Int = length

    override fun toString(): String {
        return string
    }

    internal fun checkRange(startIndex: Int, endIndex: Int) {
        require(startIndex >= 0 && endIndex >= startIndex && endIndex <= length) {
            "Range: [$startIndex, $endIndex), Text Length: $length"
        }
    }

    private fun createAttribute(type: Int, value: Long): Attribute? {
        val number = Float.fromBits(value.toInt())

        return when (type) {
            AttributeType.TYPEFACE -> typefaces[value]?.let { Attribute.Typeface(it) }
            AttributeType.TYPE_SIZE -> Attribute.TypeSize(number)
            AttributeType.SCALE_X -> Attribute.ScaleX(number)
            AttributeType.SCALE_Y -> Attribute.ScaleY(number)
            AttributeType.BASELINE_OFFSET -> Attribute.BaselineOffset(number)
            AttributeType.OBLIQUENESS -> Attribute.Obliqueness(number)
            AttributeType.REPLACEMENT -> holders[value]?.let { Attribute.Replacement(it.replacement) }
            AttributeType.FOREGROUND_COLOR -> Attribute.ForegroundColor(value.toInt())
            AttributeType.BACKGROUND_COLOR -> Attribute.BackgroundColor(value.toInt())
            AttributeType.UNDERLINE -> Attribute.Underline(value != 0L)
            AttributeType.STRIKETHROUGH -> Attribute.Strikethrough(value != 0L)
            AttributeType.DECORATION_COLOR -> Attribute.DecorationColor(value.toInt())
            AttributeType.LANGUAGE -> Attribute.Language(value.toInt())
            AttributeType.FONT_FEATURES -> {
                val values = nGetFontFeatures(value)
                Attribute.FontFeatures(
                    (0 until values.size step 2).map { FontFeature(values[it], values[it + 1]) }.toSet()
                )
            }
            AttributeType.TEXT_ALIGNMENT -> textAlignmentOf(value.toInt())?.let { Attribute.TextAlignment(it) }
            AttributeType.FIRST_LINE_HEAD_INDENT -> Attribute.FirstLineHeadIndent(number)
            AttributeType.HEAD_INDENT -> Attribute.HeadIndent(number)
            AttributeType.TAIL_INDENT -> Attribute.TailIndent(number)
            AttributeType.FIRST_INDENT_LINE_COUNT -> Attribute.FirstIndentLineCount(value.toInt())
            AttributeType.PARAGRAPH_SPACING_BEFORE -> Attribute.ParagraphSpacingBefore(number)
            AttributeType.PARAGRAPH_SPACING -> Attribute.ParagraphSpacing(number)
            AttributeType.LINE_HEIGHT_MULTIPLE -> Attribute.LineHeightMultiple(number)
            AttributeType.MINIMUM_LINE_HEIGHT -> Attribute.MinimumLineHeight(number)
            AttributeType.MAXIMUM_LINE_HEIGHT -> Attribute.MaximumLineHeight(number)
            AttributeType.LINE_SPACING -> Attribute.LineSpacing(number)
            AttributeType.LINK -> Attribute.Link(CustomAttributes.nGetLink(value))
            AttributeType.CLICKABLE -> Attribute.Clickable(spansOf(value))
            AttributeType.LEADING_MARGIN -> Attribute.LeadingMargin(spansOf(value))
            AttributeType.LINE_BACKGROUND -> Attribute.LineBackground(spansOf(value))
            else -> null
        }
    }

    private inline fun <reified T> spansOf(value: Long): List<T> = spans.getValue(value).map { it as T }

    /**
     * Makes the spans of the attributes of a run, each with the key that tells its value. A span
     * object that was set is its own key, so that it is found again in the runs that follow.
     */
    private fun createSpans(attributes: List<Attribute>): List<Pair<Any, Any>> {
        val spans = ArrayList<Pair<Any, Any>>()
        var firstIndent = 0.0f
        var headIndent = 0.0f
        var margins = emptyList<LeadingMarginSpan>()

        fun addObjects(objects: List<Any>) = objects.forEach { spans.add(Pair(IdentityKey(it), it)) }

        for (attribute in attributes) {
            val span: Any? = when (attribute) {
                is Attribute.Typeface -> TypefaceSpan(attribute.typeface)
                is Attribute.TypeSize -> TypeSizeSpan(attribute.size)
                is Attribute.ScaleX -> ScaleXSpan(attribute.scale)
                is Attribute.ForegroundColor -> ForegroundColorSpan(attribute.color)
                is Attribute.BackgroundColor -> BackgroundColorSpan(attribute.color)
                is Attribute.Underline -> if (attribute.isDrawn) UnderlineSpan() else null
                is Attribute.Strikethrough -> if (attribute.isDrawn) StrikethroughSpan() else null
                is Attribute.DecorationColor -> DecorationColorSpan(attribute.color)
                is Attribute.FontFeatures -> FontFeaturesSpan(attribute.features)
                is Attribute.Replacement -> {
                    addObjects(listOf((attribute.replacement as? SpanReplacement)?.span ?: attribute.replacement))
                    null
                }
                is Attribute.Link -> URLSpan(attribute.url)
                is Attribute.Clickable -> {
                    addObjects(attribute.spans)
                    null
                }
                is Attribute.LineBackground -> {
                    addObjects(attribute.spans)
                    null
                }
                is Attribute.LeadingMargin -> {
                    margins = attribute.spans
                    addObjects(margins)
                    null
                }
                is Attribute.TextAlignment -> when (attribute.alignment) {
                    TextAlignment.LEADING -> AlignmentSpan.Standard(Layout.Alignment.ALIGN_NORMAL)
                    TextAlignment.CENTER -> AlignmentSpan.Standard(Layout.Alignment.ALIGN_CENTER)
                    TextAlignment.TRAILING -> AlignmentSpan.Standard(Layout.Alignment.ALIGN_OPPOSITE)
                    TextAlignment.LEFT, TextAlignment.RIGHT -> null
                }
                is Attribute.FirstLineHeadIndent -> {
                    firstIndent = attribute.indent
                    null
                }
                is Attribute.HeadIndent -> {
                    headIndent = attribute.indent
                    null
                }
                else -> null
            }

            if (span != null) {
                spans.add(Pair(attribute, span))
            }
        }

        // What the margin spans of the run do not indent by is left to a standard span, which comes
        // first so that the margin spans are painted after it.
        val firstRest = firstIndent - margins.sumOf { it.getLeadingMargin(true) }
        val headRest = headIndent - margins.sumOf { it.getLeadingMargin(false) }

        if (firstRest != 0.0f || headRest != 0.0f) {
            spans.add(0, Pair(
                Pair(firstRest, headRest),
                LeadingMarginSpan.Standard(firstRest.toInt(), headRest.toInt())
            ))
        }

        return spans
    }

    /**
     * Finds the boundary of a type that is next to an index, according to Unicode Standard Annex
     * #29 for graphemes and words, and the separators of the text for paragraphs. The start and
     * the end of the text are boundaries of every type. It needs no typeface, and it is not
     * available while a [MutableTypesetter] is in the middle of a group of edits.
     *
     * @param index The index to search from, which can be the length of the text.
     * @param type The type of the boundary.
     * @param direction The direction of the search: a forward search finds the first boundary
     *        after the index, and a backward search finds the last boundary before it.
     * @return The index of the boundary, or `null` if the index is not within `0..length`, there
     *         is nothing after it for a forward search or before it for a backward search, or the
     *         typesetter is in the middle of a group of edits.
     */
    fun findBoundary(index: Int, type: BoundaryType, direction: BoundaryDirection): Int? {
        if (index < 0 || index > length) {
            return null
        }

        val boundary = nFindBoundary(nativeTypesetter, index, type.ordinal, direction.ordinal)

        return if (boundary >= 0) boundary else null
    }

    /**
     * Gets the range of the segment of a type that contains an index, for example the word under
     * a caret.
     *
     * @param index The index that the segment contains, which can be the length of the text and
     *        has an empty segment.
     * @param type The type of the boundary.
     * @return The range of the segment, or `null` if the index is not within `0..length`, or the
     *         typesetter is in the middle of a group of edits.
     */
    fun getBoundaryRange(index: Int, type: BoundaryType): BoundaryRange? {
        if (index < 0 || index > length) {
            return null
        }

        val packed = nGetBoundaryRange(nativeTypesetter, index, type.ordinal)
        if (packed < 0) {
            return null
        }

        return BoundaryRange((packed ushr 32).toInt(), (packed and 0xFFFFFFFFL).toInt())
    }

    private fun checkSubRange(fromIndex: Int, toIndex: Int) {
        require(fromIndex >= 0) { "From Index: $fromIndex" }
        require(toIndex <= length) { "To Index: $toIndex, Text Length: $length" }
        require(toIndex > fromIndex) { "Bad Range: [$fromIndex, $toIndex)" }
    }

    /**
     * Suggests a forward break index based on the provided range and width. The measurement
     * proceeds from first character to last character. If there is still room after measuring all
     * characters, then last index is returned. Otherwise, break index is returned.
     *
     * @param fromIndex The index to the first character (inclusive) for break calculations.
     * @param toIndex The index to the last character (exclusive) for break calculations.
     * @param breakExtent The requested break extent.
     * @param breakMode The requested break mode.
     * @return The index (exclusive) that would cause the break.
     *
     * @throws IllegalArgumentException if `fromIndex` is negative, or `toIndex` is greater than the
     *         length of the text, or `fromIndex` is greater than or equal to `toIndex`
     */
    fun suggestForwardBreak(
        fromIndex: Int, toIndex: Int, breakExtent: Float, breakMode: BreakMode
    ): Int {
        checkSubRange(fromIndex, toIndex)

        return nSuggestForwardBreak(nativeTypesetter, fromIndex, toIndex, breakExtent, breakMode.ordinal)
    }

    /**
     * Suggests a backward break index based on the provided range and width. The measurement
     * proceeds from last character to first character. If there is still room after measuring all
     * characters, then first index is returned. Otherwise, break index is returned.
     *
     * @param fromIndex The index to the first character (inclusive) for break calculations.
     * @param toIndex The index to the last character (exclusive) for break calculations.
     * @param breakExtent The requested break extent.
     * @param breakMode The requested break mode.
     * @return The index (inclusive) that would cause the break.
     *
     * @throws IllegalArgumentException if `fromIndex` is negative, or `toIndex` is greater than the
     *         length of the text, or `fromIndex` is greater than or equal to `toIndex`
     */
    fun suggestBackwardBreak(
        fromIndex: Int, toIndex: Int, breakExtent: Float, breakMode: BreakMode
    ): Int {
        checkSubRange(fromIndex, toIndex)

        return nSuggestBackwardBreak(nativeTypesetter, fromIndex, toIndex, breakExtent, breakMode.ordinal)
    }

    /**
     * Creates a simple line of specified string range.
     *
     * @param fromIndex The index to first character of the line in source text.
     * @param toIndex The index after the last character of the line in source text.
     * @param layoutWidth The width of the frame that the line is made for, or zero if there is
     *                    none. The replacements that decide their room by the width of the frame,
     *                    such as a view that fills it, get it from here.
     * @return The new line object.
     *
     * @throws IllegalArgumentException if `fromIndex` is negative, or `toIndex` is greater than the
     *         length of the text, or `fromIndex` is greater than or equal to `toIndex`
     */
    @JvmOverloads
    fun createSimpleLine(fromIndex: Int, toIndex: Int, layoutWidth: Float = 0.0f): ComposedLine {
        checkSubRange(fromIndex, toIndex)

        return createLine(nCreateSimpleLine(nativeTypesetter, fromIndex, toIndex, layoutWidth))
    }

    /**
     * Creates a line of specified string range, truncating it with ellipsis character (U+2026) or
     * three dots if it overflows the max width.
     *
     * @param fromIndex The index to first character of the line in source text.
     * @param toIndex The index after the last character of the line in source text.
     * @param maxWidth The width at which truncation will begin.
     * @param breakMode The truncation mode to be used on the line.
     * @param truncationPlace The place of truncation for the line.
     * @return The new line which is truncated if it overflows the `maxWidth`.
     *
     * @throws IllegalArgumentException if any of the following is true:
     *  - `fromIndex` is negative
     *  - `toIndex` is greater than the length of the text
     *  - `fromIndex` is greater than or equal to `toIndex`
     */
    fun createTruncatedLine(
        fromIndex: Int, toIndex: Int, maxWidth: Float,
        breakMode: BreakMode, truncationPlace: TruncationPlace
    ): ComposedLine {
        checkSubRange(fromIndex, toIndex)

        val token = createLine(
            nCreateTruncationToken(nativeTypesetter, fromIndex, toIndex, truncationPlace.ordinal, null)
        )

        return createTruncated(fromIndex, toIndex, maxWidth, breakMode, truncationPlace, token)
    }

    /**
     * Creates a line of specified string range, truncating it if it overflows the max width.
     *
     * @param fromIndex The index to first character of the line in source text.
     * @param toIndex The index after the last character of the line in source text.
     * @param maxWidth The width at which truncation will begin.
     * @param breakMode The truncation mode to be used on the line.
     * @param truncationPlace The place of truncation for the line.
     * @param truncationToken The token to indicate the line truncation.
     * @return The new line which is truncated if it overflows the `maxWidth`.
     *
     * @throws IllegalArgumentException if any of the following is true:
     *  - `fromIndex` is negative
     *  - `toIndex` is greater than the length of the text
     *  - `fromIndex` is greater than or equal to `toIndex`
     *  - `truncationToken` is empty
     */
    fun createTruncatedLine(
        fromIndex: Int, toIndex: Int, maxWidth: Float,
        breakMode: BreakMode, truncationPlace: TruncationPlace, truncationToken: String
    ): ComposedLine {
        checkSubRange(fromIndex, toIndex)
        require(truncationToken.isNotEmpty()) { "Truncation token is empty" }

        val token = createLine(
            nCreateTruncationToken(
                nativeTypesetter, fromIndex, toIndex, truncationPlace.ordinal, truncationToken
            )
        )

        return createTruncated(fromIndex, toIndex, maxWidth, breakMode, truncationPlace, token)
    }

    /**
     * Creates a line of specified string range, truncating it if it overflows the max width.
     *
     * @param fromIndex The index to first character of the line in source text.
     * @param toIndex The index after the last character of the line in source text.
     * @param maxWidth The width at which truncation will begin.
     * @param breakMode The truncation mode to be used on the line.
     * @param truncationPlace The place of truncation for the line.
     * @param truncationToken The token to indicate the line truncation.
     * @return The new line which is truncated if it overflows the `maxWidth`.
     *
     * @throws IllegalArgumentException if any of the following is true:
     *  - `fromIndex` is negative
     *  - `toIndex` is greater than the length of the text
     *  - `fromIndex` is greater than or equal to `toIndex`
     */
    fun createTruncatedLine(
        fromIndex: Int, toIndex: Int, maxWidth: Float,
        breakMode: BreakMode, truncationPlace: TruncationPlace, truncationToken: ComposedLine
    ): ComposedLine {
        checkSubRange(fromIndex, toIndex)

        return createTruncated(fromIndex, toIndex, maxWidth, breakMode, truncationPlace, truncationToken)
    }

    /**
     * Creates a justified line of specified string range.
     *
     * @param fromIndex The index to first character of the line in source text.
     * @param toIndex The index after the last character of the line in source text.
     * @param justificationFactor The factor that specifies the full or partial justification. When
     *                            set to 1.0 or greater, full justification is performed. If this
     *                            parameter is set to less than 1.0, varying degrees of partial
     *                            justification are performed. If it is set to 0 or less, no
     *                            justification is performed.
     * @param justificationWidth The width at which the line should be justified. If it is less than
     *                           the actual width of the line, then negative justification is
     *                           performed (that is, words are squeezed together).
     * @return The new justified line.
     */
    fun createJustifiedLine(
        fromIndex: Int, toIndex: Int, justificationFactor: Float, justificationWidth: Float
    ): ComposedLine {
        checkSubRange(fromIndex, toIndex)

        return createLine(
            nCreateJustifiedLine(
                nativeTypesetter, fromIndex, toIndex, justificationFactor, justificationWidth
            )
        )
    }

    private fun createTruncated(
        fromIndex: Int, toIndex: Int, maxWidth: Float, breakMode: BreakMode,
        truncationPlace: TruncationPlace, token: ComposedLine
    ): ComposedLine {
        return createLine(
            nCreateTruncatedLine(
                nativeTypesetter, fromIndex, toIndex, maxWidth, breakMode.ordinal,
                truncationPlace.ordinal, token.nativeLine, token
            )
        )
    }

    private fun createLine(nativeLine: Long): ComposedLine {
        if (nativeLine == 0L) {
            throw RuntimeException(
                "Could not create the line: the range may have no typeface, or the typesetter is in " +
                    "the middle of a group of edits"
            )
        }

        return ComposedLine(nativeLine, lineTypefaces, lineHolders)
    }

    /**
     * Wraps a frame of Core, which is made from this typesetter.
     */
    internal fun createFrame(nativeFrame: Long): ComposedFrame {
        if (nativeFrame == 0L) {
            throw RuntimeException(
                "Could not create the frame: the range may have no typeface, or the typesetter is in " +
                    "the middle of a group of edits"
            )
        }

        return ComposedFrame(nativeFrame, frameSource, lineTypefaces, lineHolders)
    }

    /** Tells an object by its identity. */
    private class IdentityKey(private val value: Any) {
        override fun equals(other: Any?) = other is IdentityKey && value === other.value
        override fun hashCode() = System.identityHashCode(value)
    }

    /** A span of the text that is being made, with the range that it covers so far. */
    private class SpanRange(val span: Any, val start: Int, var end: Int)

    private external fun nGetLength(nativeTypesetter: Long): Int
    private external fun nIsEqual(nativeTypesetter: Long, otherTypesetter: Long): Boolean
    private external fun nGetString(nativeTypesetter: Long, startIndex: Int, endIndex: Int): String?
    private external fun nGetAttributes(nativeTypesetter: Long, index: Int, runLength: IntArray): LongArray?
    private external fun nFindBoundary(nativeTypesetter: Long, index: Int, type: Int, direction: Int): Int
    private external fun nGetBoundaryRange(nativeTypesetter: Long, index: Int, type: Int): Long

    private external fun nSuggestForwardBreak(
        nativeTypesetter: Long, fromIndex: Int, toIndex: Int, extent: Float, breakMode: Int
    ): Int
    private external fun nSuggestBackwardBreak(
        nativeTypesetter: Long, fromIndex: Int, toIndex: Int, extent: Float, breakMode: Int
    ): Int

    private external fun nCreateSimpleLine(
        nativeTypesetter: Long, fromIndex: Int, toIndex: Int, layoutWidth: Float
    ): Long
    private external fun nCreateTruncationToken(
        nativeTypesetter: Long, fromIndex: Int, toIndex: Int, place: Int, token: String?
    ): Long
    private external fun nCreateTruncatedLine(
        nativeTypesetter: Long, fromIndex: Int, toIndex: Int, extent: Float,
        breakMode: Int, place: Int, nativeToken: Long, token: Any
    ): Long
    private external fun nCreateJustifiedLine(
        nativeTypesetter: Long, fromIndex: Int, toIndex: Int, factor: Float, extent: Float
    ): Long

    internal companion object {
        init {
            JniBridge.loadLibrary()
        }

        private fun createSpanned(text: String, typeface: Typeface, typeSize: Float): Spanned {
            require(text.isNotEmpty()) { "Text is empty" }

            val spanned = SpannableString(text)
            spanned.setSpan(TypefaceSpan(typeface), 0, text.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
            spanned.setSpan(TypeSizeSpan(typeSize), 0, text.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)

            return spanned
        }

        private fun createMutable(spanned: Spanned, defaultAttributes: List<Attribute>): MutableTypesetter {
            require(spanned.isNotEmpty()) { "Text is empty" }

            return MutableTypesetter(spanned, defaultAttributes)
        }

        @JvmStatic external fun nCreate(string: String, types: IntArray, values: LongArray): Long
        @JvmStatic external fun nCreateCopy(nativeTypesetter: Long): Long
        @JvmStatic external fun nCreateMutableCopy(nativeTypesetter: Long): Long
        @JvmStatic external fun nGetFontFeatures(featuresHandle: Long): IntArray
        @JvmStatic external fun nDispose(nativeTypesetter: Long)
        @JvmStatic external fun nCreateFontFeatures(tags: IntArray, values: IntArray): Long
        @JvmStatic external fun nReleaseFontFeatures(featuresHandle: Long)
    }
}
