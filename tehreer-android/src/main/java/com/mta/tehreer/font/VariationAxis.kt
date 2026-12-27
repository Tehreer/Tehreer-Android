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

import androidx.annotation.IntDef

/**
 * Represents font variation axis.
 *
 * @property tag The tag identifying the design variation.
 * @property name The display name.
 * @property flags The axis qualifiers.
 * @property defaultValue The default coordinate value.
 * @property minValue The minimum coordinate value.
 * @property maxValue The maximum coordinate value.
 */
data class VariationAxis(
    val tag: Int,
    val name: String,
    @Flags val flags: Int,
    val defaultValue: Float,
    val minValue: Float,
    val maxValue: Float
) {
    @IntDef(flag = true, value = [FLAG_HIDDEN_AXIS])
    @Retention(AnnotationRetention.SOURCE)
    annotation class Flags

    companion object {
        /**
         * The axis should not be exposed directly in user interfaces.
         */
        const val FLAG_HIDDEN_AXIS = 0x0001
    }
}
