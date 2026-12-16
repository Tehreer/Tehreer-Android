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

package com.mta.tehreer.demo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import com.mta.tehreer.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A character for each glyph that the character map of a typeface reaches in the Basic Multilingual Plane. */
object CharacterMaps {
    private val maps = HashMap<Typeface, Map<Int, Int>>()

    @Synchronized
    fun of(typeface: Typeface): Map<Int, Int> = maps.getOrPut(typeface) {
        val characters = HashMap<Int, Int>()

        for (codePoint in 0x20 until 0x10000) {
            if (codePoint in 0xD800..0xDFFF) {
                continue
            }
            val glyphId = typeface.getGlyphId(codePoint)
            if (glyphId > 0 && !characters.containsKey(glyphId)) {
                characters[glyphId] = codePoint
            }
        }

        characters
    }
}

/** The character map of the typeface, which is `null` until it is read. */
@Composable
fun rememberCharacters(typeface: Typeface?): State<Map<Int, Int>?> =
    produceState<Map<Int, Int>?>(null, typeface) {
        value = null
        value = typeface?.let { withContext(Dispatchers.Default) { CharacterMaps.of(it) } }
    }
