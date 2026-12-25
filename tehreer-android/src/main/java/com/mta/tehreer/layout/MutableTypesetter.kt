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

import android.text.Spanned
import com.mta.tehreer.graphics.Typeface
import com.mta.tehreer.internal.util.StringUtils

/**
 * The `MutableTypesetter` class is a [Typesetter] that can be edited: its characters can be
 * appended, inserted, deleted and replaced, and the attributes of its ranges set and removed. It is not thread safe, so it must not be edited while another thread uses it.
 *
 * Core shapes each paragraph that an edit changes right away, unless the edit is in a group. Edits
 * can be grouped between [beginEditing] and [endEditing], which lets Core shape each changed
 * paragraph once for all of them; this is also how a text with many attributes is built. No line
 * can be made, no break can be suggested, no boundary can be searched for and no copy can be made
 * while the typesetter is in the middle of a group, so it must not be given to a [FrameResolver]
 * then.
 *
 * The lines and frames that are made from a mutable typesetter do not change when it is edited
 * afterwards. Use [copy] to get an immutable typesetter, which can be shared between threads.
 */
class MutableTypesetter : Typesetter {
    /**
     * Creates an empty typesetter.
     *
     * @param defaultAttributes The attributes that apply where the text does not set its own. A text
     *        replacement is not used as a default.
     */
    @JvmOverloads
    constructor(defaultAttributes: List<Attribute> = emptyList()) : this(defaultAttributes, HashMap())

    private constructor(defaultAttributes: List<Attribute>, typefaces: HashMap<Long, Typeface>) : super(
        withNativeAttributes(defaultAttributes, typefaces) { types, values -> nCreateMutable(types, values) },
        typefaces, HashMap(), defaultAttributes.toList(), null
    )

    /**
     * Creates a typesetter of the string, which has no attributes.
     *
     * @param string The string of the text.
     * @param defaultAttributes The attributes that apply where the text does not set its own. A text
     *        replacement is not used as a default.
     */
    @JvmOverloads
    constructor(string: String, defaultAttributes: List<Attribute> = emptyList()) : this(defaultAttributes) {
        append(string)
    }

    /**
     * Creates a typesetter of the spanned text. The attributes that its spans stand for are set on
     * the ranges that the spans cover, see the table in [Typesetter].
     *
     * @param spanned The spanned text.
     * @param defaultAttributes The attributes that apply where the text does not set its own. A text
     *        replacement is not used as a default.
     */
    @JvmOverloads
    constructor(spanned: Spanned, defaultAttributes: List<Attribute> = emptyList()) : this(defaultAttributes) {
        beginEditing()
        try {
            append(StringUtils.copyString(spanned))
            SpannedConverter(this, spanned, this.defaultAttributes).convert()
        } finally {
            endEditing()
        }
    }

    internal constructor(
        nativeTypesetter: Long, typefaces: HashMap<Long, Typeface>,
        holders: HashMap<Long, ReplacementHolder>, defaultAttributes: List<Attribute>
    ) : super(nativeTypesetter, typefaces, holders, defaultAttributes, null)

    private var isEditing = false

    override val isMutable: Boolean
        get() = true

    /**
     * The spanned text of this typesetter, which is made of its attributes each time, see
     * [toSpanned]. The spans that Core does not know are not in it.
     */
    override val spanned: Spanned
        get() = toSpanned()

    override val lineTypefaces: Map<Long, Typeface>
        get() = HashMap(typefaces)

    override val lineHolders: Map<Long, ReplacementHolder>
        get() = HashMap(holders)

    /**
     * Begins a batch of edits, which Core handles together when [endEditing] is called. Batches do
     * not nest.
     *
     * @throws IllegalStateException if this typesetter is already in a batch.
     */
    fun beginEditing() {
        // Core requires that the typesetter is not in a batch, and has no way to tell it.
        check(!isEditing) { "The typesetter is already in an editing batch." }

        nBeginEditing(nativeTypesetter)
        isEditing = true
    }

    /**
     * Ends a batch of edits.
     *
     * @throws IllegalStateException if this typesetter is not in a batch.
     */
    fun endEditing() {
        check(isEditing) { "The typesetter is not in an editing batch." }

        isEditing = false
        nEndEditing(nativeTypesetter)
    }

    /**
     * Appends the string to the end of this typesetter.
     *
     * @param string The string to append.
     */
    fun append(string: String) {
        check(nAppend(nativeTypesetter, string)) { "Could not append the string" }
    }

    /**
     * Inserts the string at an index of this typesetter.
     *
     * @param index The index at which to insert, which can be the length of this typesetter.
     * @param string The string to insert.
     *
     * @throws IllegalArgumentException if `index` is negative or greater than the length.
     */
    fun insert(index: Int, string: String) {
        require(index in 0..length) { "Index: $index, Text Length: $length" }

        check(nInsert(nativeTypesetter, index, string)) { "Could not insert the string" }
    }

    /**
     * Deletes a range of this typesetter.
     *
     * @param startIndex The index to the first character of the range.
     * @param endIndex The index after the last character of the range.
     *
     * @throws IllegalArgumentException if the range is not within this typesetter.
     */
    fun delete(startIndex: Int, endIndex: Int) {
        checkRange(startIndex, endIndex)

        check(nDelete(nativeTypesetter, startIndex, endIndex)) { "Could not delete the range" }
    }

    /**
     * Replaces a range of this typesetter with the string.
     *
     * @param startIndex The index to the first character of the range.
     * @param endIndex The index after the last character of the range.
     * @param string The string that takes the place of the range.
     *
     * @throws IllegalArgumentException if the range is not within this typesetter.
     */
    fun replace(startIndex: Int, endIndex: Int, string: String) {
        checkRange(startIndex, endIndex)

        check(nReplace(nativeTypesetter, startIndex, endIndex, string)) { "Could not replace the range" }
    }

    /**
     * Replaces the whole content of this typesetter with the string. The attributes are left to Core,
     * which handles it as replacing the range of the whole text.
     *
     * @param string The new string of the text.
     */
    fun setString(string: String) {
        check(nSetString(nativeTypesetter, string)) { "Could not set the string" }
    }

    /**
     * Sets an attribute on a range of this typesetter. It takes the place of the value that the
     * range had. A paragraph attribute applies to every paragraph that the range touches.
     *
     * @param attribute The attribute with its value.
     * @param startIndex The index to the first character of the range.
     * @param endIndex The index after the last character of the range.
     *
     * @throws IllegalArgumentException if the range is not within this typesetter.
     */
    fun setAttribute(attribute: Attribute, startIndex: Int, endIndex: Int) {
        checkRange(startIndex, endIndex)

        if (startIndex == endIndex) {
            return
        }

        if (attribute is Attribute.Replacement) {
            val replacement = createReplacement(ReplacementHolder(attribute.replacement))
            putReplacement(startIndex, endIndex, replacement)

            // The text holds the replacement now.
            releaseReplacement(replacement)
        } else {
            withNativeAttributes(listOf(attribute), typefaces) { types, values ->
                nSetAttribute(nativeTypesetter, startIndex, endIndex, types[0], values[0])
            }
        }
    }

    /**
     * Sets attributes on a range of this typesetter, as [setAttribute] does. They are handled
     * together, as in a batch of edits.
     *
     * @param attributes The attributes with their values.
     * @param startIndex The index to the first character of the range.
     * @param endIndex The index after the last character of the range.
     *
     * @throws IllegalArgumentException if the range is not within this typesetter.
     */
    fun setAttributes(attributes: List<Attribute>, startIndex: Int, endIndex: Int) {
        checkRange(startIndex, endIndex)

        val isGrouped = !isEditing
        if (isGrouped) {
            beginEditing()
        }

        try {
            attributes.forEach { setAttribute(it, startIndex, endIndex) }
        } finally {
            if (isGrouped) {
                endEditing()
            }
        }
    }

    /**
     * Removes an attribute from a range of this typesetter. A paragraph attribute is only removed
     * from the paragraphs that lie wholly within the range.
     *
     * @param name The attribute to remove.
     * @param startIndex The index to the first character of the range.
     * @param endIndex The index after the last character of the range.
     *
     * @throws IllegalArgumentException if the range is not within this typesetter.
     */
    fun removeAttribute(name: Attribute.Name, startIndex: Int, endIndex: Int) {
        checkRange(startIndex, endIndex)

        if (startIndex < endIndex) {
            nRemoveAttribute(nativeTypesetter, startIndex, endIndex, name.type)
        }
    }

    /** Makes the replacement of Core for a holder, which the caller has to release in the end. */
    internal fun createReplacement(holder: ReplacementHolder): Long {
        val replacement = nCreateReplacement(holder, holder.isBlock)
        check(replacement != 0L) { "Could not create the replacement" }

        holders[replacement] = holder

        return replacement
    }

    /** Sets a replacement that is made already, as many ranges as needed can share it. */
    internal fun putReplacement(start: Int, end: Int, replacement: Long) =
        nSetAttribute(nativeTypesetter, start, end, AttributeType.REPLACEMENT, replacement)

    internal fun releaseReplacement(replacement: Long) = nReleaseReplacement(replacement)

    private companion object {
        @JvmStatic external fun nCreateMutable(types: IntArray, values: LongArray): Long

        @JvmStatic external fun nBeginEditing(nativeTypesetter: Long)
        @JvmStatic external fun nEndEditing(nativeTypesetter: Long)
        @JvmStatic external fun nAppend(nativeTypesetter: Long, string: String): Boolean
        @JvmStatic external fun nInsert(nativeTypesetter: Long, index: Int, string: String): Boolean
        @JvmStatic external fun nDelete(nativeTypesetter: Long, start: Int, end: Int): Boolean
        @JvmStatic external fun nReplace(nativeTypesetter: Long, start: Int, end: Int, string: String): Boolean
        @JvmStatic external fun nSetString(nativeTypesetter: Long, string: String): Boolean
        @JvmStatic external fun nSetAttribute(nativeTypesetter: Long, start: Int, end: Int, type: Int, value: Long)
        @JvmStatic external fun nRemoveAttribute(nativeTypesetter: Long, start: Int, end: Int, type: Int): Boolean
        @JvmStatic external fun nCreateReplacement(holder: Any, isBlock: Boolean): Long
        @JvmStatic external fun nReleaseReplacement(replacement: Long)
    }
}
