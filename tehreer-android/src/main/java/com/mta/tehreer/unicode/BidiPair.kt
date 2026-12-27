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

package com.mta.tehreer.unicode

import androidx.annotation.Keep

/**
 * A `BidiPair` object represents a pair of a unicode code point at a specific index in source text.
 *
 * @property charIndex The index of actual character in source text.
 * @property actualCodePoint The code point of actual character in source text.
 * @property pairingCodePoint The code point of character forming a pair with actual character.
 */
data class BidiPair @Keep constructor(
    val charIndex: Int,
    val actualCodePoint: Int,
    val pairingCodePoint: Int
)
