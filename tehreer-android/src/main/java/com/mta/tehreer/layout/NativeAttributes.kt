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

import com.mta.tehreer.graphics.Typeface

/** The types of the attributes of Core, which are the values of its `TRAttribute*` constants. */
internal object AttributeType {
    const val TYPEFACE = 1
    const val TYPE_SIZE = 2
    const val SCALE_X = 3
    const val SCALE_Y = 4
    const val BASELINE_OFFSET = 5
    const val OBLIQUENESS = 6
    const val REPLACEMENT = 7
    const val LANGUAGE = 8
    const val FONT_FEATURES = 9
    const val FOREGROUND_COLOR = 10
    const val BACKGROUND_COLOR = 11
    const val UNDERLINE = 12
    const val STRIKETHROUGH = 13
    const val DECORATION_COLOR = 14
    const val TEXT_ALIGNMENT = 0x80
    const val FIRST_LINE_HEAD_INDENT = 0x81
    const val HEAD_INDENT = 0x82
    const val TAIL_INDENT = 0x83
    const val FIRST_INDENT_LINE_COUNT = 0x84
    const val PARAGRAPH_SPACING_BEFORE = 0x85
    const val PARAGRAPH_SPACING = 0x86
    const val LINE_HEIGHT_MULTIPLE = 0x87
    const val MINIMUM_LINE_HEIGHT = 0x88
    const val MAXIMUM_LINE_HEIGHT = 0x89
    const val LINE_SPACING = 0x8A

    // The attributes that the wrapper registers, in the order that it does.
    const val LINK = 0x100
    const val CLICKABLE = 0x101
    const val LEADING_MARGIN = 0x102
    const val LINE_BACKGROUND = 0x103
}

/** The values of `TRTextAlignment*` of Core, in the order of the constants. */
private val CORE_ALIGNMENTS = arrayOf(
    TextAlignment.LEFT, TextAlignment.CENTER, TextAlignment.RIGHT,
    TextAlignment.LEADING, TextAlignment.TRAILING
)

/** Returns the alignment of a value of Core, or `null` if it is not known. */
internal fun textAlignmentOf(value: Int): TextAlignment? = CORE_ALIGNMENTS.getOrNull(value)

/**
 * Hands attributes to an action as Core takes them: the type of each, and the 64 bits of its value,
 * which are the bits of a float, a number or a pointer. What is made of a value for this is
 * released after the action, as Core keeps its own reference to what it takes.
 *
 * Replacements are left out, as they are made and set on their own. The typefaces are added to
 * `typefaces`, so that the glyph runs can find them by their handles, and the spans to `spans`,
 * which has to keep them for as long as Core has their values.
 */
internal fun <T> withNativeAttributes(
    attributes: List<Attribute>,
    typefaces: MutableMap<Long, Typeface>,
    spans: MutableMap<Long, List<Any>>,
    action: (types: IntArray, values: LongArray) -> T
): T {
    val types = IntArray(attributes.size)
    val values = LongArray(attributes.size)
    val features = ArrayList<Long>()
    val customValues = ArrayList<Long>()
    var count = 0

    fun valueOf(objects: List<Any>): Long {
        val value = CustomAttributes.nCreateSpans(objects.toTypedArray())
        customValues.add(value)
        spans[value] = objects.toList()

        return value
    }

    try {
        for (attribute in attributes) {
            val value = when (attribute) {
                is Attribute.Typeface -> {
                    typefaces[attribute.typeface.nativeTypeface] = attribute.typeface
                    attribute.typeface.nativeTypeface
                }
                is Attribute.TypeSize -> bitsOf(attribute.size)
                is Attribute.ScaleX -> bitsOf(attribute.scale)
                is Attribute.ScaleY -> bitsOf(attribute.scale)
                is Attribute.BaselineOffset -> bitsOf(attribute.offset)
                is Attribute.Obliqueness -> bitsOf(attribute.obliqueness)
                is Attribute.Replacement -> continue
                is Attribute.ForegroundColor -> attribute.color.toLong()
                is Attribute.BackgroundColor -> attribute.color.toLong()
                is Attribute.Underline -> if (attribute.isDrawn) 1L else 0L
                is Attribute.Strikethrough -> if (attribute.isDrawn) 1L else 0L
                is Attribute.DecorationColor -> attribute.color.toLong()
                is Attribute.Language -> attribute.tag.toLong()
                is Attribute.FontFeatures -> Typesetter.nCreateFontFeatures(
                    attribute.features.map { it.tag() }.toIntArray(),
                    attribute.features.map { it.value() }.toIntArray()
                ).also { features.add(it) }
                is Attribute.TextAlignment -> CORE_ALIGNMENTS.indexOf(attribute.alignment).toLong()
                is Attribute.FirstLineHeadIndent -> bitsOf(attribute.indent)
                is Attribute.HeadIndent -> bitsOf(attribute.indent)
                is Attribute.TailIndent -> bitsOf(attribute.indent)
                is Attribute.FirstIndentLineCount -> maxOf(0, attribute.count).toLong()
                is Attribute.ParagraphSpacingBefore -> bitsOf(attribute.spacing)
                is Attribute.ParagraphSpacing -> bitsOf(attribute.spacing)
                is Attribute.LineHeightMultiple -> bitsOf(attribute.multiple)
                is Attribute.MinimumLineHeight -> bitsOf(attribute.height)
                is Attribute.MaximumLineHeight -> bitsOf(attribute.height)
                is Attribute.LineSpacing -> bitsOf(attribute.spacing)
                is Attribute.Link -> CustomAttributes.nCreateLink(attribute.url).also { customValues.add(it) }
                is Attribute.Clickable -> valueOf(attribute.spans)
                is Attribute.LeadingMargin -> valueOf(attribute.spans)
                is Attribute.LineBackground -> valueOf(attribute.spans)
            }

            types[count] = attribute.name.type
            values[count] = value
            count += 1
        }

        return action(types.copyOf(count), values.copyOf(count))
    } finally {
        features.forEach { Typesetter.nReleaseFontFeatures(it) }
        customValues.forEach { CustomAttributes.nReleaseValue(it) }
    }
}

private fun bitsOf(value: Float): Long = value.toRawBits().toLong()
