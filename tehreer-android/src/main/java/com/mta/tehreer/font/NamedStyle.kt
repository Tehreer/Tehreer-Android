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

package com.mta.tehreer.font

import androidx.annotation.Size

/**
 * Represents font named style.
 *
 * @property styleName The style name.
 * @property coordinates The variation coordinates, in the order of the variation axes.
 * @property postScriptName The post script name.
 *
 * @throws IllegalArgumentException if `coordinates` is empty.
 */
data class NamedStyle(
    val styleName: String,
    @Size(min = 1) val coordinates: List<Float>,
    val postScriptName: String?
) {
    init {
        require(coordinates.isNotEmpty()) { "The coordinates list is empty" }
    }
}
