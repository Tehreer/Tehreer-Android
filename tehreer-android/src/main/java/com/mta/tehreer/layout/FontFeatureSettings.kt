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

import com.mta.tehreer.sfnt.OpenTypeFeature
import com.mta.tehreer.sfnt.SfntTag

// A tag of four characters, which can be quoted, with a value or a sign in front of it.
private val SETTING = Regex("""\s*([+-])?\s*(["']?)([A-Za-z0-9]{4})\2(?:(?:\s*=\s*|\s+)(\d+|on|off))?\s*""")

/**
 * Reads the font feature settings of Android, which are written as in CSS: `'smcp', 'liga' off`.
 * The shorter forms that Android also takes, such as `tnum`, `-liga` and `aalt=2`, are read too. A
 * setting that is not understood is skipped, and the last setting of a feature wins.
 */
internal fun parseFontFeatureSettings(settings: String): Set<OpenTypeFeature> {
    val features = LinkedHashMap<String, OpenTypeFeature>()

    for (entry in settings.split(',')) {
        val (sign, _, tag, text) = SETTING.matchEntire(entry)?.destructured ?: continue
        val value = when (text) {
            "" -> if (sign == "-") 0 else 1
            "on" -> 1
            "off" -> 0
            else -> text.toIntOrNull() ?: continue
        }

        features[tag] = OpenTypeFeature.of(SfntTag.make(tag), value)
    }

    return features.values.toSet()
}
