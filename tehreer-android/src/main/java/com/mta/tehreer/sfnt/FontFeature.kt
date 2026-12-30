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

package com.mta.tehreer.sfnt

/**
 * Represents an OpenType Layout feature.
 *
 * @property tag The tag of the feature that identifies its typographic function and effects. It can
 *           be made from a string with [SfntTag.make].
 * @property value The value of the feature that modifies its behaviour.
 */
data class FontFeature(val tag: Int, val value: Int) {
    override fun toString(): String {
        return "FontFeature(tag=${SfntTag.toString(tag)}, value=$value)"
    }
}

/** Makes the features that the natives hand as the tag and the value of each, one after the other. */
internal fun fontFeaturesOf(values: IntArray): Set<FontFeature> {
    return (0 until values.size step 2).mapTo(LinkedHashSet()) { FontFeature(values[it], values[it + 1]) }
}
