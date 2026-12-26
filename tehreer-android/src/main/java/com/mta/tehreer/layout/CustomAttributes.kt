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

import com.mta.tehreer.internal.JniBridge

/**
 * The values of the attributes that the wrapper registers with Core: the string of a link, and the
 * spans that Core does not know. A value only refers to its spans weakly, as a span can refer back
 * to what shows the text; the typesetter keeps them.
 */
internal object CustomAttributes {
    init {
        JniBridge.loadLibrary()
    }

    /** These make a value, which the caller has to release after giving it to Core. */
    @JvmStatic external fun nCreateLink(url: String): Long
    @JvmStatic external fun nCreateSpans(spans: Array<Any>): Long
    @JvmStatic external fun nReleaseValue(handle: Long)
    @JvmStatic external fun nGetLink(handle: Long): String
}
