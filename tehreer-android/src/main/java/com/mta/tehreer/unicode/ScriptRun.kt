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

/**
 * A `ScriptRun` object represents a sequence of characters which have the same script.
 *
 * @property startIndex The index to the first character of this run in source text.
 * @property endIndex The index after the last character of this run in source text.
 * @property script The resolved script of this run, which is one of the constants of [Script].
 */
data class ScriptRun(
    val startIndex: Int,
    val endIndex: Int,
    val script: Int
)
